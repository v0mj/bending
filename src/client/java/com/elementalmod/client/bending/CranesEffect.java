package com.elementalmod.client.bending;

import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkCreatures;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.CranesEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws the painted cranes. Each has a way of its own around the middle of the flock. */
final class CranesEffect {
	private static final double SIZE = 0.95;

	private CranesEffect() {
	}

	static void tick(CranesEntity flock) {
		if (flock.diveTicks(0.0f) == CranesEntity.DIVE_TICKS) {
			InkDrops.burst(flock.position().add(0.0, 0.3, 0.0), 60, 0.34, 0.1f, InkBrush.INK);
			InkDrops.burst(flock.position().add(0.0, 0.3, 0.0), 20, 0.26, 0.09f, InkBrush.PAPER);
		}
		if (flock.tickCount < CranesEntity.RISE_TICKS || flock.tickCount % 2 == 0) {
			InkDrops.drip(place(flock, flock.tickCount % flock.birds(), 0.0f), 0.05f);
		}
	}

	/** Where one of them is. They circle in waves, one half of them the other way. */
	private static Vec3 place(CranesEntity flock, int bird, float partialTick) {
		float ticks = flock.tickCount + partialTick;
		int seed = 77 + bird * 31;
		double turn = bird % 2 == 0 ? 1.0 : -1.0;
		double angle = turn * ticks * (0.12 + 0.05 * WaterBlobs.random(seed, 1)) + bird * Mth.TWO_PI / flock.birds() * 1.6;
		double out = 1.5 + 1.0 * WaterBlobs.random(seed, 2) + 0.4 * Math.sin(ticks * 0.11 + bird);
		double high = 0.7 * Math.sin(ticks * 0.09 + 2.0 * bird) + 0.9 * (WaterBlobs.random(seed, 3) - 0.3);
		double close = 1.0;
		float dive = flock.diveTicks(partialTick);
		if (dive >= 0.0f) {
			// All of them come together, and strike one after another.
			close = 1.0 - 0.75 * InkBrush.smooth(dive / CranesEntity.DIVE_TICKS);
			high += 0.35 * bird * (1.0 - Math.min(1.0, dive / CranesEntity.DIVE_TICKS));
		} else if (ticks < CranesEntity.RISE_TICKS) {
			close = 0.25 + 0.75 * InkBrush.smooth(ticks / CranesEntity.RISE_TICKS);
		}
		return flock.getPosition(partialTick).add(Math.cos(angle) * out * close, high * close, Math.sin(angle) * out * close);
	}

	static void draw(InkBrush brush, CranesEntity flock, float partialTick) {
		float dive = flock.diveTicks(partialTick);
		if (dive > CranesEntity.DIVE_TICKS + 2.0f) {
			return;
		}
		float ticks = flock.tickCount + partialTick;
		for (int bird = 0; bird < flock.birds(); bird++) {
			float age = ticks - bird * 0.8f;
			if (age <= 0.0f) {
				continue;
			}
			Vec3 now = place(flock, bird, partialTick);
			Vec3 way = place(flock, bird, partialTick + 1.0f).subtract(now).add(flock.getDeltaMovement());
			double folded = 0.0;
			if (dive >= 0.0f) {
				way = new Vec3(way.x * 0.3, -1.0, way.z * 0.3);
				folded = Math.min(1.0, dive / 3.0);
			}
			float yaw = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
			float pitch = (float) (Mth.atan2(way.y, Math.max(0.02, way.horizontalDistance())) * Mth.RAD_TO_DEG);
			double lean = dive >= 0.0f ? 0.0 : (bird % 2 == 0 ? 1.0 : -1.0) * 0.45;
			double grown = SIZE * Math.min(1.0, age / 6.0) * (0.85 + 0.3 * WaterBlobs.random(bird, 7));
			InkCreatures.crane(brush, InkCreatures.Frame.of(now, yaw, Mth.clamp(pitch, -80.0f, 35.0f), grown).banked(lean), ticks * (0.55 + 0.12 * WaterBlobs.random(bird, 8)) + bird * 1.7, folded);
		}
	}
}
