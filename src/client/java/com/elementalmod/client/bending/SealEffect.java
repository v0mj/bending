package com.elementalmod.client.bending;

import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.entity.SealEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws the Red Seal: a mark that is painted stroke by stroke, tips over as it falls and stays on the ground. */
final class SealEffect {
	/** The mark, from left to right and from below to above, each from -1 to 1. A frame that is not quite closed, and a mountain over a wave. */
	private static final double[][][] STROKES = {
			{{-0.92, 0.9}, {-0.96, 0.3}, {-0.9, -0.4}, {-0.94, -0.95}},
			{{-0.95, 0.88}, {-0.3, 0.95}, {0.4, 0.89}, {0.93, 0.93}},
			{{0.92, 0.95}, {0.95, 0.3}, {0.89, -0.4}, {0.94, -0.92}},
			{{0.0, 0.66}, {0.03, 0.3}, {-0.02, 0.05}, {0.0, -0.22}},
			{{-0.52, 0.4}, {-0.56, 0.1}, {-0.5, -0.1}, {0.0, -0.2}},
			{{0.55, 0.42}, {0.58, 0.1}, {0.52, -0.12}, {-0.05, -0.2}},
			{{-0.68, -0.52}, {-0.3, -0.28}, {0.0, -0.78}, {0.66, -0.46}},
			{{-0.9, -0.93}, {-0.3, -0.88}, {0.4, -0.96}, {0.96, -0.9}}};
	private static final double[] WIDTHS = {0.26, 0.24, 0.26, 0.24, 0.2, 0.2, 0.2, 0.27};
	/** Strokes done when the key is only tapped. The size brings the others. */
	private static final double FIRST = 3.0;

	private SealEffect() {
	}

	/** Whether somebody is still painting one. */
	static boolean isGrowing(Player player) {
		return InkEffects.all(SealEntity.class).stream().anyMatch(seal -> seal.owner() == player && !seal.isFalling());
	}

	static void tick(SealEntity seal) {
		if (!seal.isFalling()) {
			double radius = SealEntity.radius(seal.size(1.0f));
			InkDrops.drop(seal.position().add(InkDrops.spread(radius), SealEntity.HEIGHT + InkDrops.spread(radius * 0.7), InkDrops.spread(radius)), Vec3.ZERO, 0.08f, InkBrush.RED);
		} else if (seal.fallTicks(0.0f) == SealEntity.FALL_TICKS) {
			double radius = SealEntity.radius(seal.size(1.0f));
			for (int i = 0; i < 70; i++) {
				double angle = Math.random() * Mth.TWO_PI;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				InkDrops.drop(seal.position().add(out.scale(radius * (0.7 + 0.4 * Math.random()))).add(0.0, 0.15, 0.0), out.scale(0.1 + 0.18 * Math.random()).add(0.0, 0.16 + 0.2 * Math.random(), 0.0), 0.11f, i % 4 == 0 ? InkBrush.INK : InkBrush.RED);
			}
		}
	}

	static void draw(InkBrush brush, SealEntity seal, float partialTick) {
		float size = seal.size(partialTick);
		double radius = SealEntity.radius(size);
		float ticks = seal.tickCount + partialTick;
		float fall = seal.fallTicks(partialTick);
		double done = seal.isFalling() ? STROKES.length : Math.min(FIRST, ticks * 0.4) + (STROKES.length - FIRST) * size;
		double dropped = fall < 0.0f ? 0.0 : Math.min(1.0, fall / SealEntity.FALL_TICKS);
		double tipped = InkBrush.smooth(dropped * 1.25);
		Vec3 ahead = Vec3.directionFromRotation(0.0f, seal.facing());
		Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
		// It hangs there leaning toward whoever paints it, and lies flat in the end.
		double lean = Mth.lerp(tipped, 0.45, 1.0) * Mth.HALF_PI;
		Vec3 above = ahead.scale(Math.sin(lean)).add(0.0, Math.cos(lean), 0.0);
		Vec3 normal = side.cross(above);
		normal = normal.y < 0.0 ? normal.scale(-1.0) : normal;
		Vec3 middle = seal.getPosition(partialTick).add(0.0, 0.05 + SealEntity.HEIGHT * (1.0 - dropped * dropped) + (fall < 0.0f ? 0.12 * Math.sin(ticks * 0.15) : 0.0), 0.0);
		if (fall > SealEntity.FALL_TICKS) {
			float after = fall - SealEntity.FALL_TICKS;
			brush.alpha(Math.min(1.0f, (SealEntity.STAY_TICKS - after) / 25.0f));
			shock(brush, middle, radius, after);
		} else {
			shadow(brush, seal.getPosition(partialTick), radius, ticks);
		}
		for (int i = 0; i < STROKES.length && i < done; i++) {
			double share = Math.min(1.0, done - i);
			Vec3[] full = InkBrush.curve(at(middle, side, above, radius, STROKES[i][0]), at(middle, side, above, radius, STROKES[i][1]), at(middle, side, above, radius, STROKES[i][2]),
					at(middle, side, above, radius, STROKES[i][3]), 16);
			int count = Math.max(2, (int) Math.ceil(share * full.length));
			Vec3[] way = java.util.Arrays.copyOf(full, count);
			double[] widths = new double[count];
			double[] edge = new double[count];
			for (int k = 0; k < count; k++) {
				widths[k] = 0.5 * WIDTHS[i] * radius * (0.75 + 0.25 * InkBrush.press(k / 15.0, i));
				edge[k] = widths[k] + 0.05;
			}
			brush.flat(way, normal, edge, InkBrush.PAPER, 0.7f, false, 0);
			brush.flat(lift(way, normal, 0.006), normal, widths, InkBrush.RED, 1.0f, false, 1);
			for (int k = 0; k < count; k++) {
				widths[k] *= 0.8;
			}
			brush.flat(lift(way, normal, 0.012), normal, widths, InkBrush.DARK_RED, 0.55f, true, 2);
		}
	}

	private static Vec3 at(Vec3 middle, Vec3 side, Vec3 above, double radius, double[] place) {
		return middle.add(side.scale(place[0] * radius)).add(above.scale(place[1] * radius));
	}

	private static Vec3[] lift(Vec3[] way, Vec3 normal, double high) {
		Vec3[] lifted = new Vec3[way.length];
		for (int i = 0; i < way.length; i++) {
			lifted[i] = way[i].add(normal.scale(high));
		}
		return lifted;
	}

	/** Shows where it will come down. */
	private static void shadow(InkBrush brush, Vec3 place, double radius, float ticks) {
		ring(brush, place.add(0.0, 0.06, 0.0), radius * 1.1, 0.07, InkBrush.RED, 0.45f + 0.2f * Mth.sin(ticks * 0.4f));
	}

	private static void shock(InkBrush brush, Vec3 middle, double radius, float after) {
		if (after < 7.0f) {
			double share = after / 7.0;
			ring(brush, middle.add(0.0, 0.1, 0.0), radius * (1.0 + 0.9 * share), 0.45 * (1.0 - share), InkBrush.INK, 1.0f);
		}
	}

	static void ring(InkBrush brush, Vec3 middle, double radius, double width, int color, float share) {
		Vec3[] way = new Vec3[41];
		double[] widths = new double[way.length];
		for (int i = 0; i < way.length; i++) {
			double angle = i * Mth.TWO_PI / 40.0;
			way[i] = middle.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
			widths[i] = width;
		}
		brush.flat(way, new Vec3(0.0, 1.0, 0.0), widths, color, share, true, 0);
	}
}
