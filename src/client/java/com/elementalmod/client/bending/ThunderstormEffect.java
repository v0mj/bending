package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.ThunderstormEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Draws Thunderstorm: a flat, dark cloud that turns slowly, lit from inside now and then. */
public final class ThunderstormEffect {
	private static final int PUFFS = 230;
	private static final double RADIUS = 6.8;
	private static final double THICKNESS = 1.3;
	private static final int DARK = 0x1C1D2B;
	private static final int LIT = 0x9FB4FF;
	/** The sky while it lasts. */
	private static final int SKY = 0x1E2130;
	private static final float SKY_STRENGTH = 0.8f;
	private static final int FLICKER_TICKS = 3;

	private static final Set<ThunderstormEntity> STORMS = new HashSet<>();

	private ThunderstormEffect() {
	}

	public static void reset() {
		STORMS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		STORMS.removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof ThunderstormEntity storm) {
				STORMS.add(storm);
				SkyMood.add(storm.position(), SKY, SKY_STRENGTH * gathered(storm, 1.0f));
			}
		}
	}

	/** How much of the cloud is there, 0 to 1. */
	private static float gathered(ThunderstormEntity storm, float partialTick) {
		float leaving = storm.isLeaving() ? (storm.leaveTicks() + partialTick) / ThunderstormEntity.LEAVE_TICKS : 0.0f;
		return BendingClip.smooth((storm.tickCount + partialTick) / ThunderstormEntity.GATHER_TICKS) * (1.0f - BendingClip.smooth(leaving));
	}

	public static void render(WorldRenderContext context) {
		if (STORMS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		for (ThunderstormEntity storm : STORMS) {
			draw(buffers, storm, partialTick);
		}
		buffers.endBatch(WindPuffs.RENDER_TYPE);
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void draw(MultiBufferSource buffers, ThunderstormEntity storm, float partialTick) {
		float ticks = storm.tickCount + partialTick;
		float there = gathered(storm, partialTick);
		if (there == 0.0f) {
			return;
		}
		Vec3 middle = storm.getPosition(partialTick);
		int id = storm.getId() * 53;
		int moment = storm.tickCount / FLICKER_TICKS * 59 + id;
		// Every now and then a part of it lights up from inside.
		boolean flash = WaterBlobs.random(moment, 1) < 0.35f;
		double flashAngle = Mth.TWO_PI * WaterBlobs.random(moment, 2);
		Vec3 lit = middle.add(4.0 * Math.cos(flashAngle), 0.0, 4.0 * Math.sin(flashAngle));
		WindPuffs cloud = WindPuffs.at(buffers, middle);
		for (int i = 0; i < PUFFS; i++) {
			// It gathers from all sides and drifts apart again.
			double out = Math.sqrt(WaterBlobs.random(id + i, 3));
			double angle = Mth.TWO_PI * WaterBlobs.random(id + i, 4) + ticks * 0.012 * (1.4 - out);
			double wide = RADIUS * out * (1.0 + 0.9 * (1.0 - there));
			double high = THICKNESS * (2.0 * WaterBlobs.random(id + i, 5) - 1.0) * Math.sqrt(1.0 - 0.8 * out * out);
			Vec3 place = middle.add(wide * Math.cos(angle), high + 0.12 * Mth.sin(ticks * 0.06f + i), wide * Math.sin(angle));
			float glow = flash ? Math.max(0.0f, 1.0f - (float) place.distanceTo(lit) / 3.4f) : 0.0f;
			// Lighter on top, nearly black below.
			float dark = 0.93f - 0.16f * (float) Math.max(0.0, high / THICKNESS);
			cloud.alpha(1.35f * there);
			if (glow > 0.15f) {
				cloud.tint(LIT, 0.5f + 0.3f * glow);
			} else {
				cloud.tint(DARK, dark);
			}
			cloud.puff(place, (1.1f + 0.8f * WaterBlobs.random(id + i, 6)) * (0.4f + 0.6f * there), id + i);
		}
		if (flash && there > 0.6f) {
			FirePuffs light = FirePuffs.in(buffers).electric(true);
			for (int i = 0; i < 2; i++) {
				Vec3 from = lit.add(Bolts.jitter(moment + 5 * i, 1.6)).subtract(0.0, THICKNESS, 0.0);
				Bolts.arc(light, from, from.add(Bolts.jitter(moment + 5 * i + 3, 2.2)), moment + i, 0.03, 0.4);
			}
		}
	}
}
