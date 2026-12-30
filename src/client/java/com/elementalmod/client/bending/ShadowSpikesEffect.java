package com.elementalmod.client.bending;

import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.ShadowSpikesEntity;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Draws Shadow Spikes: a crack of shadow that runs ahead, and thorns that shoot out of it. */
final class ShadowSpikesEffect {
	private static final int SIDES = 5;

	private ShadowSpikesEffect() {
	}

	static void tick(ShadowSpikesEntity spikes) {
		int index = spikes.tickCount - ShadowSpikesEntity.FIRST_TICK;
		if (index >= 0 && index < spikes.places().size()) {
			Motes.SHADE.burst(spikes.places().get(index).add(0.0, 0.3, 0.0), 7, 0.16, 0.24);
		}
	}

	static void draw(PictureBrush brush, ShadowSpikesEntity spikes, float partialTick) {
		float ticks = spikes.tickCount + partialTick - ShadowSpikesEntity.FIRST_TICK;
		List<Vec3> places = spikes.places();
		float left = Mth.clamp((places.size() + ShadowSpikesEntity.STAY_TICKS - ticks) / 6.0f, 0.0f, 1.0f);
		for (int i = 0; i < places.size(); i++) {
			float age = ticks - i + 1.5f;
			if (age > 0.0f) {
				ShadowEffects.pool(brush, places.get(i), (0.95 + 0.25 * WaterBlobs.random(i, 1)) * (0.6 + 0.4 * spikes.width()) * PictureBrush.pop(age / 3.0f), 47.0f * i, left * Mth.clamp((ShadowSpikesEntity.STAY_TICKS + 3.0f - age) / 5.0f, 0.0f, 1.0f));
			}
		}
		Vec3 way = Vec3.directionFromRotation(0.0f, spikes.getYRot());
		Vec3 side = new Vec3(-way.z, 0.0, way.x);
		// Those far away first, as nothing here is sorted.
		boolean back = !places.isEmpty() && places.getLast().distanceToSqr(brush.camera()) > spikes.position().distanceToSqr(brush.camera());
		for (int k = 0; k < places.size(); k++) {
			int i = back ? places.size() - 1 - k : k;
			float age = ticks - i;
			if (age <= 0.0f || age > ShadowSpikesEntity.STAY_TICKS) {
				continue;
			}
			double risen = PictureBrush.pop(age / 3.0f) * (1.0 - PictureBrush.smooth((age - ShadowSpikesEntity.STAY_TICKS + 5.0f) / 5.0f));
			int seed = spikes.getId() * 31 + i;
			int beside = spikes.width() > 1.0 ? 2 : 1;
			for (int hand = -beside; hand <= beside; hand++) {
				if (hand == 0) {
					continue;
				}
				double lean = 0.3 + 0.35 * WaterBlobs.random(seed, 20 + hand);
				Vec3 foot = places.get(i).add(side.scale(hand * 0.52)).add(way.scale(0.35 * (WaterBlobs.random(seed, 30 + hand) - 0.5)));
				thorn(brush, foot, side.scale(Math.signum(hand) * lean).add(way.scale(0.15)).add(0.0, 1.0, 0.0), risen * (1.0 + 0.5 * WaterBlobs.random(seed, 40 + hand)), 0.2, seed + hand);
			}
			thorn(brush, places.get(i), way.scale(0.26).add(side.scale(0.24 * (WaterBlobs.random(seed, 3) - 0.5))).add(0.0, 1.0, 0.0), risen * (2.1 + 0.8 * WaterBlobs.random(seed, 4)), 0.34, seed);
		}
	}

	/** One pointed thorn with flat sides. */
	private static void thorn(PictureBrush brush, Vec3 foot, Vec3 up, double high, double thick, int seed) {
		if (high < 0.05) {
			return;
		}
		Vec3 low = foot.subtract(0.0, 0.1, 0.0);
		Vec3 tip = low.add(up.normalize().scale(high));
		brush.glow();
		brush.ribbon(new Vec3[] {low, low.lerp(tip, 0.5), tip.add(up.scale(0.12))}, new double[] {thick * 2.4, thick * 1.5, thick * 0.35}, PictureBrush.LINE, 0.0f, 1.0f, ShadowEffects.VIOLET, 0.8f, 1.0f);
		brush.solid();
		Vec3 toCamera = brush.camera().subtract(low).normalize();
		for (int pass = 0; pass < 2; pass++) {
			for (int i = 0; i < SIDES; i++) {
				Vec3 out = corner(i + 0.5, seed);
				// The sides away from the camera first.
				if (out.dot(toCamera) > 0.0 != (pass == 1)) {
					continue;
				}
				int tone = FastColor.ARGB32.lerp(0.5f + 0.5f * (float) out.dot(new Vec3(0.6, 0.0, 0.8)), 0xFF07030F, 0xFF1C0E38);
				brush.face(low.add(corner(i, seed).scale(thick)), low.add(corner(i + 1, seed).scale(thick)), tip, tip, tone, 1.0f, ShadowEffects.DUSK, 1.0f);
			}
		}
	}

	private static Vec3 corner(double index, int seed) {
		double angle = Mth.TWO_PI * index / SIDES + seed;
		return new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
	}
}
