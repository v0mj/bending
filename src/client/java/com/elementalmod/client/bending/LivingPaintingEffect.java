package com.elementalmod.client.bending;

import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.client.render.WorldFilter;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.InkPeakEntity;
import com.elementalmod.entity.LivingPaintingEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Draws the Living Painting: mountains around it, those that spring up below enemies, and the last stroke. WorldFilter turns the rest of the view into ink. */
public final class LivingPaintingEffect {
	private static final int AROUND = 13;
	private static final int STROKE_PLACES = 64;
	/** Beyond this distance from the middle the world is its old self again. */
	private static final double FAR = 1.7 * LivingPaintingEntity.RADIUS;

	private static float strength;
	private static float oldStrength;

	private LivingPaintingEffect() {
	}

	static void reset() {
		strength = 0.0f;
		oldStrength = 0.0f;
	}

	static void tick(Minecraft client) {
		Vec3 camera = client.gameRenderer.getMainCamera().getPosition();
		float wanted = 0.0f;
		for (LivingPaintingEntity painting : InkEffects.all(LivingPaintingEntity.class)) {
			float near = 1.0f - (float) InkBrush.smooth((painting.position().distanceTo(camera) - LivingPaintingEntity.RADIUS) / (FAR - LivingPaintingEntity.RADIUS));
			wanted = Math.max(wanted, near * there(painting, 1.0f));
			float end = painting.endTicks(0.0f);
			if (end > LivingPaintingEntity.STROKE_TICKS + 6 && end < LivingPaintingEntity.STROKE_TICKS + 20) {
				InkDrops.shed(circle(painting, 1.0), 16, 0.12f, InkBrush.INK);
			}
		}
		oldStrength = strength;
		strength += Mth.clamp(wanted - strength, -0.08f, 0.06f);
	}

	/** How much of it is there, 0 to 1. */
	private static float there(LivingPaintingEntity painting, float partialTick) {
		float end = painting.endTicks(partialTick);
		float spread = Mth.clamp((painting.tickCount + partialTick) / LivingPaintingEntity.SPREAD_TICKS, 0.0f, 1.0f);
		return end < 0.0f ? spread : spread * Mth.clamp((LivingPaintingEntity.END_TICKS - end) / 14.0f, 0.0f, 1.0f);
	}

	/** How much of the view is a picture, 0 to 1. */
	public static float strength(float partialTick) {
		return Mth.lerp(partialTick, oldStrength, strength);
	}

	public static void renderScreen(float partialTick) {
		WorldFilter.INK.render(strength(partialTick), partialTick);
	}

	static void tick(InkPeakEntity peak) {
		if (peak.tickCount == 2) {
			InkDrops.burst(peak.position().add(0.0, 0.4, 0.0), 24, 0.26, 0.09f, InkBrush.INK);
		}
	}

	static void draw(InkBrush brush, InkPeakEntity peak, float partialTick) {
		float ticks = peak.tickCount + partialTick;
		double risen = Math.min(1.0, ticks / InkPeakEntity.RISE_TICKS);
		risen = risen < 1.0 ? 1.12 * Math.sin(risen * Mth.HALF_PI) : 1.0 + 0.12 * Math.exp(-(ticks - InkPeakEntity.RISE_TICKS) * 0.5);
		float fade = Mth.clamp((ticks - InkPeakEntity.STAY_TICKS) / InkPeakEntity.FADE_TICKS, 0.0f, 1.0f);
		brush.alpha(1.0f - fade);
		mountain(brush, peak.position(), 2.1, 4.4 * risen * (1.0 - 0.4 * fade), peak.getId(), 1.0f);
		brush.alpha(1.0f);
	}

	static void draw(InkBrush brush, LivingPaintingEntity painting, float partialTick) {
		float there = there(painting, partialTick);
		int seed = painting.getId();
		for (int i = 0; i < AROUND; i++) {
			// One after another, around the whole picture.
			double risen = InkBrush.smooth(there * 2.2 - 1.2 * i / AROUND);
			if (risen <= 0.0) {
				continue;
			}
			double angle = i * Mth.TWO_PI / AROUND + 0.25 * WaterBlobs.random(seed + i, 1);
			double out = LivingPaintingEntity.RADIUS + 1.5 + 3.5 * WaterBlobs.random(seed + i, 2);
			Vec3 foot = painting.position().add(Math.cos(angle) * out, -1.5, Math.sin(angle) * out);
			mountain(brush, foot, 4.2 + 2.5 * WaterBlobs.random(seed + i, 3), (6.5 + 6.0 * WaterBlobs.random(seed + i, 4)) * risen, seed + i * 5, 0.75f);
		}
		float end = painting.endTicks(partialTick);
		if (end > 0.0f) {
			double share = InkBrush.smooth(end / LivingPaintingEntity.STROKE_TICKS);
			brush.alpha(Mth.clamp((LivingPaintingEntity.STROKE_TICKS + 20 - end) / 12.0f, 0.0f, 1.0f));
			if (share > 0.03) {
				Vec3[] way = circle(painting, share);
				brush.stroke(way, 2.6, seed);
				for (int hair = 0; hair < 2; hair++) {
					Vec3[] thin = new Vec3[way.length - 8];
					for (int i = 0; i < thin.length; i++) {
						thin[i] = way[i + 5].add(0.0, hair == 0 ? 1.6 : -1.45, 0.0);
					}
					brush.stroke(thin, 0.22, seed + hair);
				}
				brush.splat(way[0], 1.5, InkBrush.INK, seed, 1);
			}
			brush.alpha(1.0f);
		}
	}

	/** One round stroke around the whole fight that does not quite close, like the circles that calligraphers draw. */
	private static Vec3[] circle(LivingPaintingEntity painting, double share) {
		Vec3[] way = new Vec3[STROKE_PLACES];
		double start = painting.facing() * Mth.DEG_TO_RAD + Mth.PI * 1.35;
		for (int i = 0; i < STROKE_PLACES; i++) {
			double t = share * i / (STROKE_PLACES - 1.0);
			double angle = start + t * 5.9;
			double out = 0.55 * LivingPaintingEntity.RADIUS * (1.0 - 0.06 * t);
			way[i] = painting.position().add(Math.cos(angle) * out, 2.2 + 1.1 * Math.sin(angle * 1.0 + 0.5) + 0.8 * t, Math.sin(angle) * out);
		}
		return way;
	}

	/** A painted mountain that always shows its front: dark at the top, lost in mist at the foot. */
	private static void mountain(InkBrush brush, Vec3 foot, double half, double high, int seed, float share) {
		Vec3 toCamera = brush.camera().subtract(foot).multiply(1.0, 0.0, 1.0);
		if (toCamera.lengthSqr() < 0.01) {
			return;
		}
		Vec3 side = new Vec3(toCamera.z, 0.0, -toCamera.x).normalize();
		Vec3 front = toCamera.normalize();
		int steps = 14;
		Vec3[] ridge = new Vec3[steps + 1];
		double[] line = new double[steps + 1];
		for (int i = 0; i <= steps; i++) {
			double x = 2.0 * i / steps - 1.0;
			ridge[i] = foot.add(side.scale(x * half)).add(0.0, high * height(x, seed), 0.0);
			line[i] = Math.min(0.16, half * 0.05) * (0.45 + 0.55 * WaterBlobs.random(seed + i, 5)) * (1.0 - 0.7 * Math.abs(x));
		}
		for (int i = 0; i < steps; i++) {
			Vec3 low = foot.add(side.scale((2.0 * i / steps - 1.0) * half));
			Vec3 next = foot.add(side.scale((2.0 * (i + 1) / steps - 1.0) * half));
			brush.wash(low, next, ridge[i + 1], ridge[i], InkBrush.PAPER, 0.0f, 0.95f * share, i / 8.0f, (i + 1) / 8.0f, 0);
			brush.wash(low.lerp(ridge[i], 0.25), next.lerp(ridge[i + 1], 0.25), ridge[i + 1], ridge[i], InkBrush.INK, 0.0f, 0.8f * share, i / 8.0f, (i + 1) / 8.0f, 1);
		}
		brush.ribbon(ridge, line, 0.0, InkBrush.INK, 1.0f, 0, 2);
		// Folds that run down from the ridge.
		for (int i = 0; i < 5; i++) {
			int at = 3 + i * 2;
			Vec3 top = ridge[at];
			double long_ = high * (0.2 + 0.25 * WaterBlobs.random(seed + i, 6)) * height(2.0 * at / steps - 1.0, seed);
			double drift = (at - steps / 2.0) * 0.05 * half;
			brush.ribbon(new Vec3[] {top, top.add(side.scale(drift * 0.4)).subtract(0.0, long_ * 0.5, 0.0).add(front.scale(0.02)), top.add(side.scale(drift)).subtract(0.0, long_, 0.0).add(front.scale(0.04))},
					new double[] {half * 0.035, half * 0.045, 0.005}, 0.0, InkBrush.INK, 0.8f, 1, 3);
		}
	}

	private static double height(double x, int seed) {
		double lean = 0.25 * (WaterBlobs.random(seed, 7) - 0.5);
		double steep = Math.max(0.0, 1.0 - Math.abs(x - lean) / (1.0 + Math.abs(lean)));
		return Math.pow(steep, 1.25) * (0.86 + 0.14 * Math.sin(x * 7.0 + seed)) + 0.16 * steep * (1.0 - steep) * Math.sin(x * 15.0 + 2.0 * seed);
	}
}
