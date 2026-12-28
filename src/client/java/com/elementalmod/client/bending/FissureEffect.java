package com.elementalmod.client.bending;

import com.elementalmod.bending.Ground;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.FissureEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Draws the Fissure. The world itself has no hole, so a strip lies on the ground that is dim at its sides and
 * black in the middle. Pieces of the surface are lifted along both edges and hide where it ends.
 */
public final class FissureEffect {
	private static final float WIDTH = 1.5f;

	private FissureEffect() {
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof FissureEntity crack) {
				tick(client.level, crack);
			}
		}
	}

	private static void tick(ClientLevel level, FissureEntity crack) {
		List<FissureEntity.Node> nodes = crack.nodes();
		if (crack.tickCount == FissureEntity.STOMP_TICK) {
			Rubble.burst(level, crack.ground(), crack.position(), 14, 0.6, 0.26, 0.26f);
			for (int i = 0; i < 14; i++) {
				double angle = i * Mth.TWO_PI / 14.0;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				Rubble.dust(level, crack.ground(), crack.position().add(out.scale(0.5)).add(0.0, 0.15, 0.0), out.scale(0.18));
			}
		}
		for (int i = (int) crack.front(-1.0f); i < (int) crack.front(0.0f); i++) {
			FissureEntity.Node node = nodes.get(i);
			Rubble.burst(level, node.ground(), node.place(), 8, 0.6, 0.36, 0.3f);
			Rubble.dust(level, node.ground(), node.place().add(Rubble.spread(0.6), 0.3, Rubble.spread(0.6)), new Vec3(Rubble.spread(0.06), 0.1, Rubble.spread(0.06)));
		}
		if (crack.shutTicks(0.0f) == FissureEntity.SHUT_TICKS) {
			for (int i = 0; i < (int) crack.front(0.0f); i++) {
				FissureEntity.Node node = nodes.get(i);
				Rubble.burst(level, node.ground(), node.place().add(0.0, 0.2, 0.0), 9, 0.4, 0.5, 0.36f);
				for (int puff = 0; puff < 3; puff++) {
					Rubble.dust(level, node.ground(), node.place().add(Rubble.spread(0.5), 0.3, Rubble.spread(0.5)), new Vec3(Rubble.spread(0.22), 0.12, Rubble.spread(0.22)));
				}
			}
		} else if (!crack.isShutting() && crack.front(0.0f) > 2.0f && crack.tickCount % 3 == 0) {
			// Crumbs trickle over the edge.
			FissureEntity.Node node = nodes.get((int) (Rubble.chance() * (int) crack.front(0.0f)));
			Rubble.crumbs(level, node.ground(), node.place(), 3, 0.7, 0.04);
		}
	}

	public static void draw(FissureEntity crack, EarthBlocks blocks, PoseStack pose, float partialTick) {
		List<FissureEntity.Node> nodes = crack.nodes();
		float front = crack.front(partialTick);
		float shut = crack.shutTicks(partialTick);
		float closed = shut < 0.0f ? 0.0f : Mth.clamp(shut / FissureEntity.SHUT_TICKS, 0.0f, 1.0f);
		// After the blow the seam stands up, and then it sinks back.
		float seam = shut < FissureEntity.SHUT_TICKS ? 1.0f : 1.0f - BendingClip.smooth((shut - FissureEntity.SHUT_TICKS - 4.0f) / 9.0f);
		Vec3 origin = crack.getPosition(partialTick);
		for (int i = 0; i < front; i++) {
			int seed = crack.getId() * 19 + i;
			Vec3 place = nodes.get(i).place();
			Vec3 way = nodes.get(Math.min(i + 1, nodes.size() - 1)).place().subtract(nodes.get(Math.max(i - 1, 0)).place());
			float grown = BendingClip.smooth((front - i) / 2.6f);
			float narrow = Math.min(1.0f, Math.min((i + 1.4f) / 3.0f, (nodes.size() - i + 0.3f) / 3.4f));
			float open = WIDTH * narrow * grown * (1.0f - closed * closed) * (0.82f + 0.36f * WaterBlobs.random(seed, 1));
			pose.pushPose();
			pose.translate(place.x - origin.x, place.y - origin.y, place.z - origin.z);
			pose.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
			if (open > 0.05f) {
				// Neighbors overlap, so each lies a hair higher than the one before.
				float step = (i % 2) * 0.004f;
				blocks.dim(0.42f);
				box(blocks, pose, Ground.inside(nodes.get(i).ground()), 0.0f, 0.012f + step, open, 0.02f, 1.24f);
				blocks.dim(0.14f);
				box(blocks, pose, Ground.inside(nodes.get(i).ground()), 0.0f, 0.022f + step, open * 0.78f, 0.02f, 1.24f);
				blocks.dim(0.0f);
				box(blocks, pose, Blocks.BLACK_CONCRETE.defaultBlockState(), 0.0f, 0.032f + step, open * 0.56f, 0.02f, 1.24f);
				blocks.dim(1.0f);
			}
			for (int piece = 0; piece < 4; piece++) {
				int own = seed * 5 + piece;
				int side = piece % 2 == 0 ? 1 : -1;
				float size = (0.4f + 0.3f * WaterBlobs.random(own, 1)) * (0.6f + 0.4f * narrow);
				float lift = grown * seam * (0.7f + 0.6f * WaterBlobs.random(own, 2)) * (1.0f + 0.5f * closed);
				pose.pushPose();
				pose.translate(side * (open * 0.5f + size * 0.3f), size * (0.52f * lift - 0.42f), (piece < 2 ? -0.27f : 0.27f) + 0.14f * (WaterBlobs.random(own, 3) - 0.5f));
				pose.mulPose(Axis.ZP.rotationDegrees(-side * (16.0f + 24.0f * WaterBlobs.random(own, 4)) * lift));
				pose.mulPose(Axis.YP.rotationDegrees(36.0f * (WaterBlobs.random(own, 5) - 0.5f)));
				blocks.box(nodes.get(i).ground(), size, size * 0.8f, size * 1.25f);
				pose.popPose();
			}
			pose.popPose();
		}
	}

	private static void box(EarthBlocks blocks, PoseStack pose, BlockState state, float x, float y, float width, float height, float depth) {
		pose.pushPose();
		pose.translate(x, y, 0.0f);
		blocks.box(state, width, height, depth);
		pose.popPose();
	}
}
