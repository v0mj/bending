package com.elementalmod.client.bending;

import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.LavaSheet;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What all moves of lava have in common: blobs, splashes and bubbles. */
final class Molten {
	/** Fresh lava. A few plates already swim on it. */
	static final float HOT = 0.8f;

	private Molten() {
	}

	/** A blob of lava that rolls in itself: a glowing core that shows between darker puffs. */
	static void ball(WaterBlobs lava, Vec3 center, float radius, float ticks, int seed) {
		int puffs = 20 + Math.round(46.0f * Mth.clamp(radius, 0.0f, 1.0f));
		lava.foam(center, radius * 0.72f, seed);
		for (int i = 0; i < puffs; i++) {
			int own = seed * 37 + i;
			Vec3 out = WaterBlobs.onBall(i, puffs).xRot(ticks * 0.11f).yRot(ticks * 0.15f);
			float bulge = 0.72f + 0.1f * Mth.sin(ticks * 0.35f + 6.0f * WaterBlobs.random(own, 1));
			float heat = 0.15f + 0.85f * WaterBlobs.random(own, 2);
			lava.shaded(center.add(out.scale(radius * bulge)), radius * (0.3f + 0.16f * WaterBlobs.random(own, 3)), own, heat);
		}
	}

	/** Lava that hits something: a crown of it, flames, and the sparks of the game. */
	static void splash(ClientLevel level, Vec3 place, float radius) {
		WaterDrops.burstLava(place, 10 + Math.round(26.0f * radius), 0.13 + 0.13 * radius, 0.16f + 0.24f * radius);
		int crown = 8 + Math.round(10.0f * radius);
		for (int i = 0; i < crown; i++) {
			double angle = i * Mth.TWO_PI / crown;
			Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
			WaterDrops.sprayLava(place.add(out.scale(0.4 * radius)), out.scale(0.12 + 0.1 * radius).add(0.0, 0.2 + 0.18 * radius * Rubble.chance(), 0.0), 0.12f + 0.16f * radius);
		}
		Flames.burst(level, place, 6 + Math.round(16.0f * radius), 0.8f + radius);
		for (int i = 0; i < 3 + 6 * radius; i++) {
			level.addParticle(ParticleTypes.LAVA, place.x + Rubble.spread(radius * 0.5), place.y + 0.1, place.z + Rubble.spread(radius * 0.5), 0.0, 0.0, 0.0);
		}
	}

	/** Bubbles that burst, sparks and a little smoke somewhere on lava that lies on the ground. */
	static void simmer(ClientLevel level, LavaSheet sheet, float often) {
		if (Rubble.chance() > often) {
			return;
		}
		LavaSheet.Cell cell = sheet.any(Rubble.chance());
		if (cell == null) {
			return;
		}
		Vec3 place = cell.place();
		float what = Rubble.chance();
		if (what < 0.16f) {
			level.addParticle(ParticleTypes.LAVA, place.x, place.y + 0.05, place.z, 0.0, 0.0, 0.0);
		} else if (what < 0.6f) {
			for (int i = 0; i < 4; i++) {
				WaterDrops.dripLava(place, new Vec3(Rubble.spread(0.07), 0.12 + 0.1 * Rubble.chance(), Rubble.spread(0.07)), 0.045f);
			}
			WaterDrops.sprayLava(place, new Vec3(0.0, 0.07, 0.0), 0.15f);
		} else if (what < 0.8f) {
			Flames.flame(place, new Vec3(0.0, 0.03, 0.0), 0.13f, 14);
		} else {
			level.addParticle(ParticleTypes.SMOKE, place.x, place.y + 0.1, place.z, 0.0, 0.05, 0.0);
		}
	}

	/** Steam, where lava turns to stone. */
	static void steam(ClientLevel level, Vec3 place, double wide, int count) {
		for (int i = 0; i < count; i++) {
			level.addParticle(ParticleTypes.CLOUD, place.x + Rubble.spread(wide), place.y + 0.15 + 0.2 * Rubble.chance(), place.z + Rubble.spread(wide), Rubble.spread(0.02), 0.05 + 0.06 * Rubble.chance(), Rubble.spread(0.02));
		}
	}

	/** How hot lava is that was poured so many ticks ago and is gone after its life. */
	static float cooling(float age, float life) {
		float stone = life - 12.0f;
		float cools = Math.min(34.0f, life * 0.55f);
		if (age > stone) {
			return -Math.min(1.0f, (age - stone) / 12.0f);
		}
		return HOT * Mth.clamp((stone - age) / cools, 0.0f, 1.0f);
	}
}
