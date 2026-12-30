package com.elementalmod.client.bending;

import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.SlowZoneEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws a Slow Zone: a clear bubble with the rims of clocks around it, that turn very slowly. */
final class SlowZoneEffect {
	private static final int PLACES = 72;
	private static final double[] LEVELS = {-0.42, 0.0, 0.5};
	private static final int ROWS = 8;
	private static final int COLUMNS = 24;

	private SlowZoneEffect() {
	}

	static void tick(SlowZoneEntity zone) {
		for (int i = 0; i < 2; i++) {
			Vec3 place = zone.position().add(Motes.spread3(0.75 * zone.radius()));
			Motes.GOLD.add(place, new Vec3(0.0, 0.004, 0.0), 0.045, 40);
		}
	}

	static void draw(PictureBrush brush, SlowZoneEntity zone, float partialTick) {
		float ticks = zone.tickCount + partialTick;
		double radius = zone.radius() * PictureBrush.pop(ticks / SlowZoneEntity.GROW_TICKS);
		float share = Mth.clamp((zone.ticks() - ticks) / 14.0f, 0.0f, 1.0f);
		Vec3 middle = zone.getPosition(partialTick);
		double distance = brush.camera().distanceTo(middle);
		boolean inside = distance < radius;
		brush.glow().alpha(share);
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				brush.face(shell(middle, radius, row, column), shell(middle, radius, row, column + 1), shell(middle, radius, row + 1, column + 1), shell(middle, radius, row + 1, column),
						TimeEffects.TEAL, inside ? 0.05f : 0.085f, TimeEffects.TEAL, inside ? 0.05f : 0.085f);
			}
		}
		if (!inside) {
			// The edge of the ball as the eye sees it.
			double size = radius / 0.9 * distance / Math.sqrt(distance * distance - radius * radius + 0.4);
			brush.sprite(middle, Math.min(size, 2.0 * radius), 0.0, PictureBrush.RING, TimeEffects.TEAL, 0.9f);
			brush.sprite(middle, Math.min(size, 2.0 * radius) * 0.985, 0.0, PictureBrush.RING, TimeEffects.LIGHT, 0.45f);
		}
		brush.solid();
		for (int level = 0; level < LEVELS.length; level++) {
			double around = Math.sqrt(1.0 - LEVELS[level] * LEVELS[level]) * radius;
			double turn = ticks * (level == 1 ? 0.007 : -0.011);
			Vec3 center = middle.add(0.0, LEVELS[level] * radius, 0.0);
			Vec3[] ring = new Vec3[PLACES + 1];
			for (int i = 0; i <= PLACES; i++) {
				double angle = Mth.TWO_PI * i / PLACES + turn;
				ring[i] = center.add(Math.cos(angle) * around, 0.0, Math.sin(angle) * around);
			}
			brush.ribbon(ring, PictureBrush.wide(ring.length, level == 1 ? 0.34 : 0.24), i -> ring[i].subtract(center), PictureBrush.TICKS, 0.0f, Math.round(around * 0.75), PictureBrush.WHITE,
					inside ? 0.6f : 0.9f, inside ? 0.6f : 0.9f);
		}
		brush.alpha(1.0f);
	}

	private static Vec3 shell(Vec3 middle, double radius, int row, int column) {
		double up = Math.PI * (row / (double) ROWS - 0.5);
		double angle = Mth.TWO_PI * column / COLUMNS;
		return middle.add(Math.cos(angle) * Math.cos(up) * radius, Math.sin(up) * radius, Math.sin(angle) * Math.cos(up) * radius);
	}
}
