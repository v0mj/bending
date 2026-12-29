package com.elementalmod.client.bending;

import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.LavaSheet;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.LavaPuddleEntity;
import com.elementalmod.entity.MagmaBombEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws Magma Bombs, those of a volcano too, and the puddles they leave. */
public final class MagmaBombEffect {
	private static final int TAIL_PUFFS = 9;
	private static final Map<LavaPuddleEntity, LavaSheet> PUDDLES = new HashMap<>();

	private MagmaBombEffect() {
	}

	public static void reset() {
		PUDDLES.clear();
	}

	public static boolean isGrowing(Player player) {
		MagmaBombEntity bomb = MagmaBombEntity.of(player);
		return bomb != null && bomb.isHeld();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof MagmaBombEntity bomb) {
				tick(client.level, bomb);
			} else if (entity instanceof LavaPuddleEntity puddle) {
				tick(client.level, puddle);
			}
		}
	}

	private static void tick(ClientLevel level, MagmaBombEntity bomb) {
		float size = bomb.size(1.0f);
		float radius = MagmaBombEntity.radius(size);
		Vec3 place = bomb.position();
		if (size >= 0.0f) {
			GhostLights.put(bomb, BlockPos.containing(place), 12);
		}
		if (bomb.isCarried()) {
			if (bomb.tickCount < MagmaBombEntity.READY_TICK + 1) {
				// It leaves the ground as a jet.
				for (int i = 0; i < 4; i++) {
					WaterDrops.sprayLava(place.add(Rubble.spread(0.15), -0.3 * i, Rubble.spread(0.15)), new Vec3(Rubble.spread(0.03), 0.12, Rubble.spread(0.03)), 0.18f);
				}
			} else if (bomb.isHeld()) {
				// More of it flies up to it.
				double angle = Rubble.chance() * Mth.TWO_PI;
				double far = radius + 0.5 + 0.5 * Rubble.chance();
				Vec3 from = new Vec3(place.x + Math.cos(angle) * far, place.y - 1.1 - radius, place.z + Math.sin(angle) * far);
				WaterDrops.dripLava(from, place.subtract(from).scale(0.13).add(0.0, 0.2, 0.0), 0.08f + 0.06f * size);
			}
			if (Rubble.chance() < 0.5f) {
				WaterDrops.dripLava(place.add(Rubble.spread(radius * 0.6), -radius * 0.7, Rubble.spread(radius * 0.6)), Vec3.ZERO, 0.05f);
			}
			return;
		}
		Vec3 way = bomb.getDeltaMovement();
		for (int i = 0; i < (size < 0.0f ? 1 : 2 + Math.round(2 * size)); i++) {
			Vec3 behind = place.subtract(way.scale(Rubble.chance())).add(Rubble.spread(radius * 0.5), Rubble.spread(radius * 0.5), Rubble.spread(radius * 0.5));
			WaterDrops.dripLava(behind, way.scale(0.3), 0.045f + 0.05f * Math.max(0.0f, size));
			if (size >= 0.0f) {
				Flames.flame(behind, way.scale(0.15), 0.12f + 0.16f * size, 9);
			}
		}
		if (size >= 0.0f && bomb.tickCount % 2 == 0) {
			Flames.smoke(place.subtract(way), way.scale(0.05).add(0.0, 0.02, 0.0), 0.16f + 0.18f * size);
		}
	}

	private static void tick(ClientLevel level, LavaPuddleEntity puddle) {
		LavaSheet sheet = PUDDLES.computeIfAbsent(puddle, one -> new LavaSheet());
		if (puddle.tickCount <= 4) {
			sheet.pour(level, puddle.position(), puddle.radius() * Math.min(1.0f, 0.4f + 0.15f * puddle.tickCount), 0.0f);
		}
		if (puddle.tickCount < puddle.life() - 30) {
			Molten.simmer(level, sheet, 0.12f * puddle.radius());
		}
		if (puddle.radius() > 1.0f && puddle.tickCount == 2) {
			GhostLights.put(puddle, BlockPos.containing(puddle.position().add(0.0, 0.5, 0.0)), 11);
		}
		if (puddle.tickCount == puddle.life() - 24) {
			GhostLights.remove(puddle);
			Molten.steam(level, puddle.position(), puddle.radius() * 0.6, 3);
		}
	}

	public static void onRemoved(MagmaBombEntity bomb) {
		GhostLights.remove(bomb);
		ClientLevel level = Minecraft.getInstance().level;
		if (level != null) {
			Molten.splash(level, bomb.position(), bomb.size(1.0f) < 0.0f ? 0.05f : MagmaBombEntity.radius(bomb.size(1.0f)));
		}
	}

	public static void onRemoved(LavaPuddleEntity puddle) {
		PUDDLES.remove(puddle);
		GhostLights.remove(puddle);
	}

	public static void render(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
		if (!PUDDLES.isEmpty()) {
			VertexConsumer out = LavaSheet.in(buffers);
			PUDDLES.forEach((puddle, sheet) -> {
				float age = puddle.tickCount + partialTick;
				float heat = Molten.cooling(age, puddle.life());
				sheet.draw(out, context.camera().getPosition(), age, cell -> heat);
			});
			buffers.endBatch(LavaSheet.RENDER_TYPE);
		}
		WaterBlobs lava = null;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof MagmaBombEntity bomb) {
				lava = lava == null ? WaterBlobs.lava(buffers) : lava;
				draw(lava, bomb, partialTick);
			}
		}
		if (lava != null) {
			buffers.endBatch(WaterBlobs.RENDER_TYPE);
		}
	}

	private static void draw(WaterBlobs lava, MagmaBombEntity bomb, float partialTick) {
		float ticks = bomb.tickCount + partialTick;
		float radius = MagmaBombEntity.radius(bomb.size(partialTick));
		Vec3 center = bomb.getPosition(partialTick);
		lava.closeLimit(0.4f);
		if (!bomb.isCarried()) {
			// It draws a tail behind it that gets thinner and colder.
			Vec3 way = bomb.getDeltaMovement();
			for (int i = 0; i < TAIL_PUFFS; i++) {
				float share = (i + 1.0f) / TAIL_PUFFS;
				double wobble = radius * 0.3 * Math.sin(ticks * 0.9 + i);
				lava.shaded(center.subtract(way.scale(share * 1.5)).add(wobble, wobble * 0.6, -wobble), radius * (0.72f - 0.55f * share), bomb.getId() * 11 + i, 0.8f - 0.55f * share);
			}
		}
		Molten.ball(lava, center, radius * Math.min(1.0f, 0.3f + ticks * 0.14f), ticks, bomb.getId());
	}
}
