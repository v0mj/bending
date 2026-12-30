package com.elementalmod.client.bending;

import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.ClockFaceEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws a Clock Face: a clock as large as a room on the ground, whose hand pulls a sheet of light around with it. */
final class ClockFaceEffect {
	private static final int FAN = 16;

	private ClockFaceEffect() {
	}

	static void tick(ClockFaceEntity face) {
		int run = face.tickCount - ClockFaceEntity.GROW_TICKS;
		if (run > 0 && run <= ClockFaceEntity.RUN_TICKS) {
			Vec3 tip = tip(face, face.tickCount, 0.95);
			for (int i = 0; i < 3; i++) {
				Motes.GOLD.add(face.position().lerp(tip, 0.3 + 0.7 * Motes.chance()).add(0.0, 0.25, 0.0), new Vec3(Motes.spread(0.04), 0.06, Motes.spread(0.04)), 0.07, 14);
			}
		}
	}

	private static Vec3 tip(ClockFaceEntity face, float ticks, double share) {
		Vec3 way = Vec3.directionFromRotation(0.0f, face.facing() + (float) ClockFaceEntity.angle(ticks) * Mth.RAD_TO_DEG);
		return face.position().add(way.scale(share * face.radius()));
	}

	static void draw(PictureBrush brush, ClockFaceEntity face, float partialTick) {
		float ticks = face.tickCount + partialTick;
		float ended = ticks - ClockFaceEntity.GROW_TICKS - ClockFaceEntity.RUN_TICKS;
		float share = 1.0f - PictureBrush.smooth(ended / ClockFaceEntity.FADE_TICKS);
		double radius = face.radius() * PictureBrush.pop(ticks / ClockFaceEntity.GROW_TICKS);
		Vec3 middle = face.position().add(0.0, 0.12, 0.0);
		float yaw = face.facing();
		brush.glow();
		brush.flat(middle.subtract(0.0, 0.03, 0.0), radius * 1.3, yaw, PictureBrush.LIGHT, TimeEffects.GOLD, 0.45f * share);
		brush.solid();
		brush.flat(middle, radius, yaw, PictureBrush.DIAL, PictureBrush.WHITE, share);
		brush.flat(middle.add(0.0, 0.1, 0.0), radius * 1.02, yaw, PictureBrush.HALO, PictureBrush.WHITE, share);
		double angle = ClockFaceEntity.angle(ticks);
		double speed = angle - ClockFaceEntity.angle(ticks - 1.0f);
		if (ended < 0.0f && speed > 0.0) {
			// Behind the hand its light hangs in the air for a moment.
			brush.glow();
			double back = Math.min(2.4, 0.25 + 3.2 * speed);
			for (int i = 0; i < FAN; i++) {
				float near = 1.0f - i / (float) FAN;
				Vec3 first = arm(yaw, angle - back * i / FAN).scale(0.93 * radius);
				Vec3 second = arm(yaw, angle - back * (i + 1) / FAN).scale(0.93 * radius);
				Vec3 low = middle.add(0.0, 0.06, 0.0);
				brush.face(low, low, low.add(second), low.add(first), TimeEffects.GOLD, 0.1f * near, TimeEffects.GOLD, 0.5f * near * near);
			}
		}
		Vec3 above = arm(yaw, angle).scale(0.97 * radius);
		Vec3 side = new Vec3(-above.z, 0.0, above.x);
		if (ended < 0.0f) {
			// A low wall of light stands on the hand, so that everybody sees where it cuts.
			brush.glow();
			Vec3 low = middle.add(0.0, 0.08, 0.0);
			Vec3 high = new Vec3(0.0, 0.9, 0.0);
			brush.face(low, low.add(above), low.add(above).add(high), low.add(high.scale(0.4)), TimeEffects.LIGHT, 0.55f, TimeEffects.GOLD, 0.0f);
		}
		brush.solid();
		brush.plate(middle.add(0.0, 0.13, 0.0), side, above, PictureBrush.SECOND, 0x8A5A20, share);
		brush.plate(middle.add(0.0, 0.2, 0.0), side, above, PictureBrush.SECOND, PictureBrush.WHITE, share);
		if (ended >= 0.0f) {
			float flash = PictureBrush.smooth(1.0f - ended / 9.0f);
			brush.glow();
			brush.flat(middle.add(0.0, 0.25, 0.0), radius * (0.4 + 0.13 * ended), yaw, PictureBrush.RING, TimeEffects.LIGHT, flash);
			brush.flat(middle.add(0.0, 0.25, 0.0), radius * 1.5, yaw, PictureBrush.LIGHT, TimeEffects.GOLD, flash);
			brush.ribbon(new Vec3[] {middle, middle.add(0.0, 4.5, 0.0), middle.add(0.0, 9.0, 0.0)}, new double[] {1.8 * flash, 1.4 * flash, 0.4}, PictureBrush.LINE, 0.0f, 1.0f, TimeEffects.LIGHT, flash, 0.0f);
		}
	}

	private static Vec3 arm(float yaw, double angle) {
		return Vec3.directionFromRotation(0.0f, yaw + (float) angle * Mth.RAD_TO_DEG);
	}
}
