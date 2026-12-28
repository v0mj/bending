package com.elementalmod.client.bending;

import com.elementalmod.bending.Ground;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.StoneJawsEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/** Draws Stone Jaws: two halves with teeth that lie open beside the target and snap shut around it. */
public final class StoneJawsEffect {
	private static final float RISE_TICKS = 5.0f;
	/** From here to the bite they fly shut. */
	private static final float SNAP_START = StoneJawsEntity.BITE_TICKS - 2.5f;
	private static final float OPEN = 68.0f;
	private static final float SHUT = 4.0f;
	private static final int TEETH = 4;

	/** The tick at which a pair began to sink. */
	private static final Map<StoneJawsEntity, Integer> SINKING = new HashMap<>();

	private StoneJawsEffect() {
	}

	public static void reset() {
		SINKING.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof StoneJawsEntity jaws)) {
				continue;
			}
			if (jaws.isSinking()) {
				SINKING.putIfAbsent(jaws, jaws.tickCount);
			}
			if (jaws.tickCount == 1) {
				Rubble.burst(client.level, jaws.ground(), jaws.position(), 10, 0.8, 0.22, 0.2f);
				Rubble.crater(jaws.ground(), jaws.position(), 1.0 + jaws.width() / 2.0, 0.42f, 60);
			} else if (jaws.tickCount == StoneJawsEntity.BITE_TICKS) {
				Rubble.burst(client.level, jaws.ground(), jaws.position().add(0.0, jaws.height() * 0.5, 0.0), 16, 0.5, 0.24, 0.17f);
			}
		}
	}

	public static void onRemoved(StoneJawsEntity jaws) {
		SINKING.remove(jaws);
	}

	public static void draw(StoneJawsEntity jaws, EarthBlocks blocks, PoseStack pose, float partialTick) {
		float ticks = jaws.tickCount + partialTick;
		float up = EarthBlocks.overshoot(ticks / RISE_TICKS);
		float shut = Mth.clamp((ticks - SNAP_START) / (StoneJawsEntity.BITE_TICKS - SNAP_START), 0.0f, 1.0f);
		// Faster and faster, and the blow shakes them.
		shut *= shut;
		float shake = shut >= 1.0f ? 5.0f * (float) Math.exp(-0.5 * (ticks - StoneJawsEntity.BITE_TICKS)) * Mth.sin(ticks * 3.4f) : 0.0f;
		Integer since = SINKING.get(jaws);
		float sunk = since == null ? 0.0f : Mth.clamp((ticks - since) / StoneJawsEntity.SINK_TICKS, 0.0f, 1.0f);
		float width = jaws.width();
		float low = Mth.clamp(jaws.height() * 0.42f, 0.45f, 1.7f);
		float high = low * 0.75f;
		pose.mulPose(Axis.YP.rotationDegrees(-jaws.facing()));
		pose.translate(0.0f, -(low + high) * (1.0f - up) - (low + high + 0.4f) * sunk * sunk, 0.0f);
		for (int side = -1; side <= 1; side += 2) {
			pose.pushPose();
			if (side < 0) {
				pose.mulPose(Axis.YP.rotationDegrees(180.0f));
			}
			half(jaws, blocks, pose, width, low, high, Mth.lerp(shut, OPEN, SHUT) + shake + 30.0f * sunk, jaws.getId() * 5 + side);
			pose.popPose();
		}
	}

	/** One half stands to the right and bends over the target in its upper part. The teeth sit on its tip. */
	private static void half(StoneJawsEntity jaws, EarthBlocks blocks, PoseStack pose, float width, float low, float high, float open, int seed) {
		BlockState ground = jaws.ground();
		BlockState inside = Ground.inside(ground);
		float wide = Math.max(1.05f, width + 0.65f);
		float thick = 0.34f;
		pose.translate(width / 2.0f + 0.32f, -0.12f, 0.0f);
		pose.mulPose(Axis.ZP.rotationDegrees(-open));
		for (int part = -1; part <= 1; part++) {
			pose.pushPose();
			pose.translate(0.05f * Math.abs(part) - 0.05f, 0.0f, part * wide / 3.0f);
			pose.mulPose(Axis.YP.rotationDegrees(90.0f + 9.0f * part));
			blocks.slab(inside, wide / 3.0f * 1.12f, low * (1.0f + 0.1f * WaterBlobs.random(seed + part, 1)), thick, seed * 3 + part);
			pose.popPose();
		}
		pose.translate(0.0f, low * 0.95f, 0.0f);
		pose.mulPose(Axis.ZP.rotationDegrees(34.0f));
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(90.0f));
		blocks.slab(ground, wide * 0.94f, high, thick * 0.95f, seed * 3 + 5);
		pose.popPose();
		pose.translate(0.0f, high * 0.94f, 0.0f);
		pose.mulPose(Axis.ZP.rotationDegrees(38.0f));
		for (int tooth = 0; tooth < TEETH; tooth++) {
			// The teeth of the other half fall into the gaps, because it is turned around.
			float along = (tooth + 0.28f) / TEETH - 0.5f;
			float tall = 0.4f + 0.16f * WaterBlobs.random(seed * 7 + tooth, 2);
			pose.pushPose();
			pose.translate(0.0f, 0.0f, along * wide * 0.95f);
			pose.mulPose(Axis.YP.rotationDegrees(45.0f));
			for (int step = 0; step < 3; step++) {
				float thin = 0.24f * (1.0f - 0.3f * step);
				pose.pushPose();
				pose.translate(0.0f, tall * (step + 0.4f) / 3.0f, 0.0f);
				blocks.box(inside, thin, tall / 3.0f * 1.1f, thin);
				pose.popPose();
			}
			pose.popPose();
		}
	}
}
