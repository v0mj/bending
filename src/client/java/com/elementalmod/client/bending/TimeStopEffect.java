package com.elementalmod.client.bending;

import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.TimeStopEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws a Time Stop: a wave that takes the colors away, and a clock in the sky that stands still. */
final class TimeStopEffect {
	private static final double SKY = 15.0;
	private static final double CLOCK = 12.0;

	private TimeStopEffect() {
	}

	/** How much of the world stands still for the eye, 0 to 1. */
	static float strength(float partialTick) {
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		float most = 0.0f;
		for (TimeStopEntity stop : TimeEffects.all(TimeStopEntity.class)) {
			if (stop.position().distanceTo(camera) < TimeStopEntity.RADIUS + 14.0) {
				most = Math.max(most, there(stop, partialTick));
			}
		}
		return most;
	}

	private static float there(TimeStopEntity stop, float partialTick) {
		return stop.isEnding() ? 1.0f - Mth.clamp((stop.fadeTicks() + partialTick) / TimeStopEntity.FADE_TICKS, 0.0f, 1.0f) : Math.min(1.0f, (stop.tickCount + partialTick) / (TimeStopEntity.SPREAD_TICKS + 4.0f));
	}

	static void tick(TimeStopEntity stop) {
		if (stop.tickCount == 2) {
			Motes.GOLD.burst(stop.position(), 60, 0.5, 0.09);
		}
		// Dust that hangs in the air and does not fall.
		if (!stop.isEnding()) {
			for (int i = 0; i < 4; i++) {
				Motes.GOLD.add(stop.position().add(Motes.spread(13.0), 1.0 + Motes.spread(3.0), Motes.spread(13.0)), Vec3.ZERO, 0.045, 50);
			}
		}
	}

	static void draw(PictureBrush brush, TimeStopEntity stop, float partialTick) {
		float ticks = stop.tickCount + partialTick;
		float share = PictureBrush.smooth(there(stop, partialTick));
		Vec3 middle = stop.getPosition(partialTick);
		if (ticks < TimeStopEntity.SPREAD_TICKS + 3.0f && !stop.isEnding()) {
			double wave = stop.radius(partialTick);
			float left = 1.0f - ticks / (TimeStopEntity.SPREAD_TICKS + 3.0f);
			brush.glow();
			brush.flat(middle.add(0.0, -0.7, 0.0), wave / 0.9, 0.0f, PictureBrush.RING, TimeEffects.LIGHT, left);
			brush.flat(middle.add(0.0, -0.8, 0.0), wave, 0.0f, PictureBrush.HALO, PictureBrush.WHITE, left);
		}
		LivingEntity owner = stop.owner();
		float yaw = owner == null ? 0.0f : 180.0f;
		Vec3 above = Vec3.directionFromRotation(0.0f, yaw).scale(CLOCK * (0.7 + 0.3 * share));
		// Seen from below, so its right side is on the other side.
		Vec3 side = new Vec3(above.z, 0.0, -above.x);
		// The hand wants to go on, but it cannot.
		double stuck = 0.03 * Math.exp(-(ticks % 20.0f) * 0.35) * Math.sin(ticks * 2.2);
		TimeEffects.clock(brush, middle.add(0.0, SKY, 0.0), side, above, -0.52, stuck, 0.9f * share);
	}
}
