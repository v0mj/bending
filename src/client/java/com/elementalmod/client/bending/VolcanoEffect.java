package com.elementalmod.client.bending;

import com.elementalmod.bending.Ground;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.VolcanoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws the Volcano: a cone of the ground it broke out of and of black rock, with streams of lava, a fountain and smoke. */
public final class VolcanoEffect {
	private static final int LAYERS = 8;
	private static final int STREAMS = 5;
	private static final int STREAM_PUFFS = 22;
	private static final int CRATER_PUFFS = 26;
	private static final BlockState BLACK = Blocks.BLACKSTONE.defaultBlockState();
	private static final BlockState GRAY = Blocks.BASALT.defaultBlockState();
	private static final BlockState MAGMA = Blocks.MAGMA_BLOCK.defaultBlockState();

	/** How many bombs of each have been seen. */
	private static final Map<VolcanoEntity, Integer> SPAT = new HashMap<>();

	private VolcanoEffect() {
	}

	public static void reset() {
		SPAT.clear();
	}

	public static boolean isGrowing(Player player) {
		VolcanoEntity volcano = VolcanoEntity.of(player);
		return volcano != null;
	}

	/** How far it is out of the ground, 0 to a little more than 1. */
	private static float risen(VolcanoEntity volcano, float partialTick) {
		float sinks = volcano.sinkTicks(partialTick);
		float up = EarthBlocks.overshoot((volcano.tickCount + partialTick) / VolcanoEntity.RISE_TICKS);
		return sinks < 0.0f ? up : up * (1.0f - BendingClip.smooth(sinks / VolcanoEntity.SINK_TICKS));
	}

	/** The slope is steep near the top, like that of a real one. */
	private static double radiusAt(double share, float size) {
		double out = 1.0 - share;
		return VolcanoEntity.crater(size) + (VolcanoEntity.radius(size) - VolcanoEntity.crater(size)) * (0.42 * out + 0.58 * out * out);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof VolcanoEntity volcano) {
				tick(client.level, volcano);
			}
		}
	}

	private static void tick(ClientLevel level, VolcanoEntity volcano) {
		float size = volcano.size(1.0f);
		double radius = VolcanoEntity.radius(size);
		Vec3 foot = volcano.position();
		Vec3 mouth = foot.add(0.0, VolcanoEntity.height(size) * risen(volcano, 1.0f), 0.0);
		BlockState ground = volcano.ground();
		boolean moves = volcano.tickCount <= VolcanoEntity.RISE_TICKS || !volcano.isErupting() || volcano.sinkTicks(0.0f) >= 0.0f;
		if (volcano.tickCount == 1) {
			Rubble.crater(ground, foot, radius * 0.8, 0.7f, 60);
			Rubble.burst(level, ground, foot, 26, 1.4, 0.42, 0.42f);
		}
		if (moves && volcano.tickCount % 2 == 0) {
			for (int i = 0; i < 4; i++) {
				double angle = Rubble.chance() * Mth.TWO_PI;
				Vec3 edge = foot.add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius);
				Rubble.dust(level, ground, edge, new Vec3(Math.cos(angle) * 0.08, 0.05, Math.sin(angle) * 0.08));
				Rubble.fling(ground, edge, new Vec3(Math.cos(angle) * 0.1, 0.2 + 0.1 * Rubble.chance(), Math.sin(angle) * 0.1), 0.16f + 0.18f * Rubble.chance());
			}
		}
		if (volcano.tickCount > 4) {
			GhostLights.put(volcano, BlockPos.containing(mouth.add(0.0, 1.2, 0.0)), 15);
		}
		if (volcano.sinkTicks(0.0f) >= 0.0f) {
			Molten.steam(level, mouth, radius * 0.4, 2);
			return;
		}
		double crater = VolcanoEntity.crater(size);
		if (!volcano.isErupting()) {
			if (volcano.tickCount > 5) {
				Flames.smoke(mouth.add(Rubble.spread(crater * 0.6), 0.2, Rubble.spread(crater * 0.6)), new Vec3(0.0, 0.14, 0.0), 0.4f + 0.3f * size);
				WaterDrops.dripLava(mouth, new Vec3(Rubble.spread(0.12), 0.32, Rubble.spread(0.12)), 0.1f);
			}
			return;
		}
		if (volcano.eruptTicks(0.0f) <= 1.0f) {
			Molten.splash(level, mouth.add(0.0, 0.4, 0.0), 1.5f + size);
			Rubble.burst(level, BLACK, mouth, 30, crater, 0.62, 0.42f);
			Flames.ring(mouth.add(0.0, 0.4, 0.0), new Vec3(0.0, 1.0, 0.0), 4.0f + 4.0f * size, 46);
		}
		// The fountain. It is highest right after the bang, and with each bomb.
		int spat = volcano.spat();
		boolean spits = SPAT.getOrDefault(volcano, 0) != spat;
		SPAT.put(volcano, spat);
		double force = 0.34 + 0.16 * size + (volcano.eruptTicks(0.0f) < 16.0f ? 0.2 : 0.0) + (spits ? 0.12 : 0.0);
		for (int i = 0; i < (spits ? 16 : 6); i++) {
			Vec3 up = new Vec3(Rubble.spread(0.13), force * (0.6 + 0.6 * Rubble.chance()), Rubble.spread(0.13));
			Vec3 from = mouth.add(Rubble.spread(crater * 0.5), 0.1, Rubble.spread(crater * 0.5));
			WaterDrops.sprayLava(from, up, 0.24f + 0.16f * size);
			if (i % 2 == 0) {
				WaterDrops.dripLava(from, up.multiply(1.6, 1.25, 1.6), 0.09f);
			}
		}
		Flames.flame(mouth.add(Rubble.spread(crater * 0.6), 0.3, Rubble.spread(crater * 0.6)), new Vec3(0.0, 0.16, 0.0), 0.5f, 14);
		Flames.smoke(mouth.add(Rubble.spread(crater * 0.7), 0.6, Rubble.spread(crater * 0.7)), new Vec3(Rubble.spread(0.03), 0.3, Rubble.spread(0.03)), 0.6f + 0.5f * size);
		if (volcano.tickCount % 3 == 0) {
			level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, mouth.x + Rubble.spread(crater * 0.5), mouth.y + 0.8, mouth.z + Rubble.spread(crater * 0.5), 0.0, 0.11, 0.0);
			level.addParticle(ParticleTypes.LAVA, mouth.x, mouth.y + 0.4, mouth.z, 0.0, 0.0, 0.0);
		}
	}

	public static void onRemoved(VolcanoEntity volcano) {
		SPAT.remove(volcano);
		GhostLights.remove(volcano);
	}

	public static void render(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		Vec3 camera = context.camera().getPosition();
		MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof VolcanoEntity volcano) {
				cone(volcano, buffers, camera, partialTick);
				buffers.endBatch(EarthBlocks.RENDER_TYPE);
				streams(volcano, WaterBlobs.lava(buffers), partialTick);
				buffers.endBatch(WaterBlobs.RENDER_TYPE);
			}
		}
	}

	private static void cone(VolcanoEntity volcano, MultiBufferSource buffers, Vec3 camera, float partialTick) {
		float size = volcano.size(partialTick);
		double height = VolcanoEntity.height(size);
		float block = (float) (VolcanoEntity.radius(size) * 0.42);
		Vec3 foot = volcano.getPosition(partialTick);
		// It trembles before it erupts.
		double shaking = volcano.isErupting() ? 0.012 : 0.035;
		float ticks = volcano.tickCount + partialTick;
		PoseStack pose = new PoseStack();
		pose.translate(foot.x - camera.x + shaking * Math.sin(ticks * 2.9), foot.y - camera.y + height * (risen(volcano, partialTick) - 1.0), foot.z - camera.z + shaking * Math.cos(ticks * 3.3));
		EarthBlocks rock = EarthBlocks.at(pose, buffers, foot.add(0.0, 1.0, 0.0));
		EarthBlocks glow = EarthBlocks.at(pose, buffers, foot.add(0.0, 1.0, 0.0));
		glow.bright();
		BlockState inside = Ground.inside(volcano.ground());
		for (int layer = 0; layer < LAYERS; layer++) {
			double share = layer / (LAYERS - 1.0);
			double radius = radiusAt(share, size);
			// The counts do not depend on the size, or blocks would come and go while it grows.
			int count = Math.max(6, (int) Math.round(Mth.TWO_PI * radiusAt(share, 0.0f) / (VolcanoEntity.radius(0.0f) * 0.42 * 0.82)));
			for (int i = 0; i < count; i++) {
				int own = volcano.getId() * 53 + layer * 101 + i;
				float wide = block * (0.92f + 0.3f * WaterBlobs.random(own, 1)) * (1.0f - 0.32f * (float) share);
				double out = radius - wide * 0.42 + 0.16 * block * (WaterBlobs.random(own, 2) - 0.5);
				boolean hot = WaterBlobs.random(own, 3) < 0.07f + 0.13f * share;
				BlockState state = hot ? MAGMA : WaterBlobs.random(own, 4) > share * 2.6 ? layer == 0 ? volcano.ground() : inside : WaterBlobs.random(own, 5) < 0.4f ? GRAY : BLACK;
				pose.pushPose();
				pose.mulPose(Axis.YP.rotationDegrees((i + 0.5f * (layer % 2) + 0.3f * WaterBlobs.random(own, 6)) * 360.0f / count));
				pose.translate(0.0, share * height - wide * 0.45 + 0.1 * block * (WaterBlobs.random(own, 7) - 0.5), out);
				pose.mulPose(Axis.XP.rotationDegrees(-22.0f - 16.0f * WaterBlobs.random(own, 8)));
				pose.mulPose(Axis.ZP.rotationDegrees(26.0f * (WaterBlobs.random(own, 9) - 0.5f)));
				(hot ? glow : rock).box(state, wide, wide * 1.15f, wide);
				pose.popPose();
			}
		}
	}

	private static void streams(VolcanoEntity volcano, WaterBlobs lava, float partialTick) {
		float size = volcano.size(partialTick);
		double height = VolcanoEntity.height(size);
		float ticks = volcano.tickCount + partialTick;
		Vec3 foot = volcano.getPosition(partialTick).add(0.0, height * (risen(volcano, partialTick) - 1.0), 0.0);
		double crater = VolcanoEntity.crater(size);
		lava.closeLimit(0.3f);
		for (int i = 0; i < CRATER_PUFFS; i++) {
			double angle = i * 2.4;
			double far = crater * 0.78 * Math.sqrt((i + 0.5) / CRATER_PUFFS);
			double boil = 0.12 * Math.sin(ticks * 0.3 + i * 1.7);
			lava.shaded(foot.add(Math.cos(angle) * far, height + 0.02 + boil, Math.sin(angle) * far), (float) crater * (0.32f + 0.12f * WaterBlobs.random(i, 1)), i * 17, 0.6f + 0.4f * WaterBlobs.random(i, 2));
		}
		// They only run down once it is out, and get longer.
		float reach = Mth.clamp((ticks - 6.0f) / 22.0f, 0.0f, 1.0f);
		for (int stream = 0; stream < STREAMS; stream++) {
			int seed = volcano.getId() * 7 + stream;
			double around = (stream + 0.6 * WaterBlobs.random(seed, 1)) * Mth.TWO_PI / STREAMS;
			for (int i = 0; i < STREAM_PUFFS; i++) {
				float run = (i + ticks * 0.16f) % STREAM_PUFFS / STREAM_PUFFS;
				if (run > reach) {
					continue;
				}
				int own = seed * 61 + i;
				double share = 1.0 - run;
				double angle = around + 0.32 * Math.sin(run * 5.0 + seed) + 0.1 * (WaterBlobs.random(own, 2) - 0.5);
				double out = radiusAt(share, size) + 0.06 + 0.08 * WaterBlobs.random(own, 3);
				float radius = (0.24f + 0.1f * WaterBlobs.random(own, 4)) * (0.9f + 0.55f * size) * (0.8f + 0.5f * run);
				Vec3 place = foot.add(Math.cos(angle) * out, share * height + 0.1, Math.sin(angle) * out);
				if (foot.y + share * height > volcano.getY() - 0.2) {
					lava.shaded(place, radius, own, 1.0f - 0.55f * run - 0.25f * WaterBlobs.random(own, 5));
				}
			}
		}
	}
}
