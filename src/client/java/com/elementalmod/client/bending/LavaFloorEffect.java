package com.elementalmod.client.bending;

import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.LavaSheet;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.LavaFloorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws The Floor Is Lava: the lake that melts open, its bubbles, the stone it turns into, and everybody sunk into it. */
public final class LavaFloorEffect {
	private static final int BUBBLES = 9;
	private static final float BUBBLE_TICKS = 26.0f;
	private static final float HARDEN_TICKS = 9.0f;
	private static final double DEEPEST = 0.6;
	private static final BlockState STONE = Blocks.BLACKSTONE.defaultBlockState();

	private static final Map<LavaFloorEntity, LavaSheet> LAKES = new HashMap<>();
	private static final Map<LivingEntity, Sunk> SUNK = new HashMap<>();

	private LavaFloorEffect() {
	}

	public static void reset() {
		LAKES.clear();
		SUNK.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		SUNK.values().forEach(sunk -> sunk.inside = false);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof LavaFloorEntity floor) {
				tick(client.level, floor, LAKES.computeIfAbsent(floor, one -> new LavaSheet()));
			} else if (entity instanceof LivingEntity living && !LAKES.isEmpty() && LAKES.keySet().stream().anyMatch(floor -> !floor.isRemoved() && floor.swallows(living))) {
				SUNK.computeIfAbsent(living, one -> new Sunk()).inside = true;
			}
		}
		SUNK.values().forEach(sunk -> {
			sunk.oldShare = sunk.share;
			sunk.share = Mth.clamp(sunk.share + (sunk.inside ? 0.09f : -0.2f), 0.0f, 1.0f);
		});
		SUNK.entrySet().removeIf(entry -> entry.getKey().isRemoved() || !entry.getValue().inside && entry.getValue().oldShare == 0.0f);
	}

	private static void tick(ClientLevel level, LavaFloorEntity floor, LavaSheet lake) {
		Vec3 middle = floor.position();
		float radius = floor.radius(1.0f);
		if (floor.tickCount <= LavaFloorEntity.MELT_TICKS + 1) {
			lake.pour(level, middle, radius, 0.0f);
			// The edge eats its way outward.
			for (int i = 0; i < 7; i++) {
				double angle = Rubble.chance() * Mth.TWO_PI;
				Vec3 edge = middle.add(Math.cos(angle) * radius, 0.15, Math.sin(angle) * radius);
				Flames.flame(edge, new Vec3(0.0, 0.05, 0.0), 0.2f, 12);
				WaterDrops.sprayLava(edge, new Vec3(Rubble.spread(0.05), 0.14, Rubble.spread(0.05)), 0.18f);
			}
		}
		if (!floor.isHard()) {
			for (int i = 0; i < 3; i++) {
				Molten.simmer(level, lake, 0.6f);
			}
			if (floor.tickCount == 4) {
				GhostLights.put(floor, BlockPos.containing(middle.add(0.0, 1.0, 0.0)), 14);
			}
			return;
		}
		float hard = floor.hardTicks(0.0f);
		if (hard <= 1.0f) {
			GhostLights.remove(floor);
		}
		if (hard < HARDEN_TICKS) {
			Molten.steam(level, middle, radius * 0.75, 7);
		}
		if (hard == 3.0f) {
			// The stone closes around whoever is in it.
			SUNK.forEach((target, sunk) -> {
				if (sunk.inside && floor.swallows(target)) {
					Rubble.crater(STONE, target.position().add(0.0, 0.05, 0.0), 0.35 + target.getBbWidth() * 0.6, 0.34f, 34);
				}
			});
		}
		if (floor.brokenTicks(0.0f) == 0.0f) {
			for (int i = 0; i < 16 + 6 * radius; i++) {
				LavaSheet.Cell cell = lake.any(Rubble.chance());
				if (cell != null) {
					Rubble.fling(STONE, cell.place(), new Vec3(Rubble.spread(0.1), 0.14 + 0.16 * Rubble.chance(), Rubble.spread(0.1)), 0.14f + 0.2f * Rubble.chance());
				}
			}
			Rubble.crumbs(level, STONE, middle, 40, radius * 0.7, 0.2);
		}
	}

	public static void onRemoved(LavaFloorEntity floor) {
		LAKES.remove(floor);
		GhostLights.remove(floor);
	}

	/** Lowers whoever has sunk in. Runs while up still is up. */
	public static void sinkBody(LivingEntity entity, PoseStack pose, float partialTick) {
		Sunk sunk = SUNK.get(entity);
		if (sunk != null) {
			float share = BendingClip.smooth(Mth.lerp(partialTick, sunk.oldShare, sunk.share));
			pose.translate(0.0, -share * Math.min(DEEPEST, 0.42 * entity.getBbHeight()), 0.0);
		}
	}

	public static void render(WorldRenderContext context) {
		if (LAKES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		VertexConsumer out = LavaSheet.in(buffers);
		LAKES.forEach((floor, lake) -> {
			float hard = floor.hardTicks(partialTick);
			float broken = floor.brokenTicks(partialTick);
			float heat = broken >= 0.0f ? -Math.min(1.0f, broken / LavaFloorEntity.CRUMBLE_TICKS) : hard >= 0.0f ? Molten.HOT * Math.max(0.0f, 1.0f - hard / HARDEN_TICKS) : Molten.HOT;
			lake.draw(out, context.camera().getPosition(), floor.tickCount + partialTick, cell -> heat);
		});
		buffers.endBatch(LavaSheet.RENDER_TYPE);
		WaterBlobs lava = WaterBlobs.lava(buffers);
		LAKES.keySet().stream().filter(floor -> !floor.isHard()).forEach(floor -> bubbles(lava, floor, partialTick));
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	/** Bubbles that swell for a while. When one bursts, the next comes somewhere else. */
	private static void bubbles(WaterBlobs lava, LavaFloorEntity floor, float partialTick) {
		float ticks = floor.tickCount + partialTick;
		for (int i = 0; i < BUBBLES; i++) {
			float run = ticks / BUBBLE_TICKS + WaterBlobs.random(floor.getId() + i, 1);
			int seed = floor.getId() * 31 + i * 97 + Mth.floor(run) * 7;
			float share = run - Mth.floor(run);
			double far = floor.radius(partialTick) * 0.72 * Math.sqrt(WaterBlobs.random(seed, 2));
			double angle = Mth.TWO_PI * WaterBlobs.random(seed, 3);
			float size = (0.16f + 0.2f * WaterBlobs.random(seed, 4)) * Mth.sin(Mth.HALF_PI * share);
			Vec3 place = floor.position().add(Math.cos(angle) * far, 0.05, Math.sin(angle) * far);
			lava.shaded(place, size, seed, 0.62f);
			lava.shaded(place.add(0.0, size * 0.3, 0.0), size * 0.6f, seed + 1, 0.95f);
		}
	}

	private static final class Sunk {
		private boolean inside;
		private float share;
		private float oldShare;
	}
}
