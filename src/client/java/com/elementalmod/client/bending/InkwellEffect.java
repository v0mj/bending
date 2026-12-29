package com.elementalmod.client.bending;

import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.InkwellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws the Inkwell: a black pool with slow rings, the ink that climbs around whoever sinks, and the crown when they come out. */
public final class InkwellEffect {
	private static final int CROWN = 13;
	private static final double DEPTH = 2.1;

	private InkwellEffect() {
	}

	static void tick(InkwellEntity well) {
		Vec3 middle = well.position().add(0.0, 0.1, 0.0);
		if (well.splashTicks(0.0f) == 1.0f) {
			InkDrops.burst(middle.add(0.0, 0.5, 0.0), 70, 0.4, 0.11f, InkBrush.INK);
		} else if (well.isSinking()) {
			for (int i = 0; i < 4; i++) {
				double angle = Math.random() * Mth.TWO_PI;
				InkDrops.drop(middle.add(Math.cos(angle) * 0.8, 0.0, Math.sin(angle) * 0.8), new Vec3(-Math.cos(angle) * 0.05, 0.22, -Math.sin(angle) * 0.05), 0.07f, InkBrush.INK);
			}
		} else if (well.tickCount % 9 == 0 && !well.isClosing()) {
			InkDrops.drop(middle.add(InkDrops.spread(0.9), 0.0, InkDrops.spread(0.9)), new Vec3(0.0, 0.16, 0.0), 0.06f, InkBrush.INK);
		}
	}

	private static double radius(InkwellEntity well, float partialTick) {
		double open = InkBrush.smooth((well.tickCount + partialTick) / (well.isSinking() ? 4.0 : InkwellEntity.OPEN_TICKS));
		float closing = well.closeTicks(partialTick);
		if (closing >= 0.0f) {
			open *= 1.0 - InkBrush.smooth((closing - (well.splashTicks(partialTick) >= 0.0f ? 8.0f : 0.0f)) / InkwellEntity.CLOSE_TICKS);
		}
		return InkwellEntity.RADIUS * open;
	}

	static void draw(InkBrush brush, InkwellEntity well, float partialTick) {
		float ticks = well.tickCount + partialTick;
		double radius = radius(well, partialTick);
		if (radius < 0.02) {
			return;
		}
		Vec3 place = well.position().add(0.0, 0.025, 0.0);
		int seed = well.getId();
		// Splats that make an uneven edge, and the pool.
		for (int i = 0; i < 7; i++) {
			double angle = i * Mth.TWO_PI / 7.0 + seed;
			double out = radius * (0.72 + 0.12 * Math.sin(ticks * 0.05 + i * 2.0));
			brush.puddle(place.add(Math.cos(angle) * out, 0.004 + 0.001 * i, Math.sin(angle) * out), radius * (0.32 + 0.16 * WaterBlobs.random(seed + i, 1)), angle * 3.0, InkBrush.INK, 1.0f, false);
		}
		brush.puddle(place.add(0.0, 0.014, 0.0), radius, ticks * 0.01, InkBrush.INK, 1.0f, true);
		for (int ring = 0; ring < 2; ring++) {
			float run = Mth.frac(ticks * 0.022f + ring * 0.5f);
			Vec3[] way = new Vec3[25];
			for (int i = 0; i < way.length; i++) {
				double angle = i * Mth.TWO_PI / 24.0;
				way[i] = place.add(Math.cos(angle) * radius * 0.9 * run, 0.022, Math.sin(angle) * radius * 0.9 * run);
			}
			double[] widths = new double[way.length];
			java.util.Arrays.fill(widths, 0.035);
			brush.flat(way, new Vec3(0.0, 1.0, 0.0), widths, InkBrush.PALE, 0.7f * (1.0f - run), true, 0);
		}
		if (well.isSinking()) {
			climb(brush, place, ticks, seed);
		}
		float splash = well.splashTicks(partialTick);
		if (splash >= 0.0f) {
			crown(brush, place, radius, splash, seed);
		}
	}

	/** Ribbons that wind up around somebody and pull them down. */
	private static void climb(InkBrush brush, Vec3 place, float ticks, int seed) {
		double share = Math.min(1.0, ticks / InkwellEntity.SINK_TICKS);
		for (int arm = 0; arm < 4; arm++) {
			Vec3[] way = new Vec3[16];
			for (int i = 0; i < way.length; i++) {
				double t = i / 15.0;
				double angle = arm * Mth.HALF_PI + t * 3.6 + ticks * 0.3;
				double out = Mth.lerp(t, 1.05, 0.42) * (1.0 - 0.3 * share);
				way[i] = place.add(Math.cos(angle) * out, t * 2.2 * Math.sin(Math.PI * Math.min(1.0, 0.25 + 0.75 * share)), Math.sin(angle) * out);
			}
			brush.stroke(way, 0.3, seed + arm);
		}
	}

	/** Tongues that shoot up around whoever comes out, and fall over. */
	private static void crown(InkBrush brush, Vec3 place, double radius, float ticks, int seed) {
		double up = Math.sin(Math.min(1.0, ticks / 13.0) * Math.PI);
		if (up <= 0.02) {
			return;
		}
		for (int i = 0; i < CROWN; i++) {
			double angle = i * Mth.TWO_PI / CROWN + 0.2 * WaterBlobs.random(seed + i, 1);
			double high = (1.5 + 1.4 * WaterBlobs.random(seed + i, 2)) * up;
			double wide = 1.0 + 0.07 * ticks;
			Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
			brush.stroke(InkBrush.curve(place.add(out.scale(0.7)), place.add(out.scale(0.8)).add(0.0, high * 0.7, 0.0), place.add(out.scale(wide)).add(0.0, high * 1.1, 0.0),
					place.add(out.scale(wide + 0.55)).add(0.0, high * 0.75, 0.0), 10), 0.42, seed + i);
		}
	}

	/** Whoever sinks goes down into the pool, and is not there when it ends. */
	public static void turnBody(LivingEntity entity, PoseStack pose, float partialTick) {
		for (InkwellEntity well : InkEffects.all(InkwellEntity.class)) {
			if (well.isSinking() && well.owner() == entity) {
				double share = Math.min(1.0, (well.tickCount + partialTick) / InkwellEntity.SINK_TICKS);
				pose.translate(0.0, -DEPTH * share * share, 0.0);
			}
		}
	}
}
