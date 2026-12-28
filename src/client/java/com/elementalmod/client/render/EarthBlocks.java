package com.elementalmod.client.render;

import com.elementalmod.bending.Ground;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Draws bent earth. It is made of the game's own blocks, in the colors of the place, broken into pieces of
 * any size that are turned a little against each other. That is what makes them look torn out and not placed.
 */
public final class EarthBlocks {
	/** Solid, also for ice and the like, so that all pieces can go into one batch. */
	public static final RenderType RENDER_TYPE = Sheets.cutoutBlockSheet();

	private final BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
	private final PoseStack pose;
	private final VertexConsumer out;
	private final BlockPos place;
	/** The light of the place, and the one to draw with. */
	private final int daylight;
	private int light;

	private EarthBlocks(PoseStack pose, MultiBufferSource buffers, BlockPos place) {
		this.pose = pose;
		this.place = place;
		out = buffers.getBuffer(RENDER_TYPE);
		daylight = lightAt(place);
		light = daylight;
	}

	public static EarthBlocks at(PoseStack pose, MultiBufferSource buffers, Vec3 place) {
		return new EarthBlocks(pose, buffers, BlockPos.containing(place));
	}

	/** Everything after this shines by itself. */
	public void bright() {
		light = LightTexture.FULL_BRIGHT;
	}

	/** Everything after this gets only this share of the light, like something deep in the ground. */
	public void dim(float share) {
		light = LightTexture.pack((int) (LightTexture.block(daylight) * share), (int) (LightTexture.sky(daylight) * share));
	}

	/** Pieces often stick in the ground, where it is dark, so the light above counts too. */
	private static int lightAt(BlockPos place) {
		Minecraft client = Minecraft.getInstance();
		int light = LevelRenderer.getLightColor(client.level, place);
		int above = LevelRenderer.getLightColor(client.level, place.above());
		return LightTexture.pack(Math.max(LightTexture.block(light), LightTexture.block(above)), Math.max(LightTexture.sky(light), LightTexture.sky(above)));
	}

	/** A block of any size around the current place. */
	public void box(BlockState state, float width, float height, float depth) {
		int color = Minecraft.getInstance().getBlockColors().getColor(state, Minecraft.getInstance().level, place, 0);
		pose.pushPose();
		pose.scale(width, height, depth);
		pose.translate(-0.5f, -0.5f, -0.5f);
		dispatcher.getModelRenderer().renderModel(pose.last(), out, state, dispatcher.getBlockModel(state),
				(color >> 16 & 255) / 255.0f, (color >> 8 & 255) / 255.0f, (color & 255) / 255.0f, light, OverlayTexture.NO_OVERLAY);
		pose.popPose();
	}

	/** A piece turned by up to so many degrees around every axis. */
	public void piece(BlockState state, double x, double y, double z, float size, float turn, int seed) {
		pose.pushPose();
		pose.translate(x, y, z);
		jitter(turn, seed);
		box(state, size, size, size);
		pose.popPose();
	}

	private void jitter(float turn, int seed) {
		pose.mulPose(Axis.YP.rotationDegrees(turn * 2.0f * (WaterBlobs.random(seed, 5) - 0.5f)));
		pose.mulPose(Axis.XP.rotationDegrees(turn * 2.0f * (WaterBlobs.random(seed, 6) - 0.5f)));
		pose.mulPose(Axis.ZP.rotationDegrees(turn * 2.0f * (WaterBlobs.random(seed, 7) - 0.5f)));
	}

	/**
	 * A slab of ground that stands on the current place: rows of blocks that do not quite fit together, with the
	 * surface of the ground on top.
	 */
	public void slab(BlockState ground, float width, float height, float depth, int seed) {
		BlockState inside = Ground.inside(ground);
		int rows = Math.max(1, Math.round(height / 0.85f));
		float tall = height / rows;
		for (int row = 0; row < rows; row++) {
			int own = seed * 13 + row;
			pose.pushPose();
			pose.translate(0.09f * width * (WaterBlobs.random(own, 1) - 0.5f), (row + 0.5f) * tall, 0.16f * depth * (WaterBlobs.random(own, 2) - 0.5f));
			jitter(3.5f, own);
			box(row == rows - 1 ? ground : inside, width * (0.95f + 0.12f * WaterBlobs.random(own, 3)), tall * 1.06f, depth * (0.9f + 0.22f * WaterBlobs.random(own, 4)));
			pose.popPose();
			// Lumps that stick out of both faces.
			for (int face = -1; face <= 1; face += 2) {
				int lump = own * 7 + face;
				float size = Math.min(width, tall) * (0.36f + 0.24f * WaterBlobs.random(lump, 3));
				piece(WaterBlobs.random(lump, 4) < 0.3f ? ground : inside, width * 0.66f * (WaterBlobs.random(lump, 1) - 0.5f), (row + WaterBlobs.random(lump, 2)) * tall,
						face * depth * 0.4f, size, 24.0f, lump);
			}
		}
	}

	/** A rough ball of ground around the current place. The surface of the ground is on its upper side. */
	public void ball(BlockState ground, float radius, int pieces, int seed) {
		BlockState inside = Ground.inside(ground);
		box(inside, radius * 1.24f, radius * 1.24f, radius * 1.24f);
		for (int i = 0; i < pieces; i++) {
			int own = seed * 31 + i;
			Vec3 way = WaterBlobs.onBall(i, pieces).scale(radius * (0.5 + 0.1 * WaterBlobs.random(own, 1)));
			boolean isTop = way.y > radius * 0.24;
			piece(isTop || WaterBlobs.random(own, 2) < 0.2f ? ground : inside, way.x, way.y, way.z,
					radius * (0.72f + 0.26f * WaterBlobs.random(own, 3)), isTop ? 14.0f : 38.0f, own);
		}
	}

	/** Pieces of the surface that something has pushed up from below, tilted away from the middle. */
	public void rim(BlockState ground, float radius, float size, int count, float out, int seed) {
		for (int i = 0; i < count; i++) {
			int own = seed * 17 + i;
			float grown = Mth.clamp(out * 1.6f - 0.6f * WaterBlobs.random(own, 1), 0.0f, 1.0f);
			if (grown <= 0.0f) {
				continue;
			}
			float thick = size * (0.7f + 0.5f * WaterBlobs.random(own, 2));
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees((i + 0.5f * WaterBlobs.random(own, 3)) * 360.0f / count));
			pose.translate(0.0f, thick * (0.62f * grown - 0.55f), radius * (0.92f + 0.2f * WaterBlobs.random(own, 4)));
			pose.mulPose(Axis.XP.rotationDegrees(-26.0f - 22.0f * WaterBlobs.random(own, 5)));
			box(ground, thick * 1.15f, thick, thick * 0.8f);
			pose.popPose();
		}
	}

	/** From 0 to 1, a little too far on the way. */
	public static float overshoot(float share) {
		float t = Mth.clamp(share, 0.0f, 1.0f) - 1.0f;
		return Math.max(0.0f, 1.0f + 2.7f * t * t * t + 1.7f * t * t);
	}
}
