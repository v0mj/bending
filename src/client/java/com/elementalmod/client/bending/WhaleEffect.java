package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.WhaleEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the whale. Its body is a skin of puffs around a spine that lies on the curve of the leap, so it bends
 * with it, rises out of the ground head first and dives back in the same way.
 */
public final class WhaleEffect {
	private static final int BODY_PUFFS = 560;
	private static final float GIRTH = 1.55f;
	/** Shares of the length, from the nose to the tail. */
	private static final float EYE = 0.17f;
	private static final float BLOWHOLE = 0.2f;
	private static final float FLIPPERS = 0.31f;
	private static final float BACK_FIN = 0.7f;
	private static final float TAIL = 0.97f;
	private static final int WAVE_PUFFS = 74;
	private static final float WAVE_TICKS = 15.0f;
	private static final double WAVE_REACH = 6.5;

	private static final RandomSource RANDOM = RandomSource.create();

	private WhaleEffect() {
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof WhaleEntity whale) {
				tick(client, whale);
			}
		}
	}

	private static void tick(Minecraft client, WhaleEntity whale) {
		int age = whale.tickCount;
		if (age < WhaleEntity.EMERGE_TICKS) {
			for (int i = 0; i < 6; i++) {
				Vec3 around = level(RANDOM.nextDouble() * Mth.TWO_PI).scale(0.4 + 1.6 * RANDOM.nextDouble());
				Vec3 at = whale.start().add(around);
				client.level.addParticle(ParticleTypes.SPLASH, at.x, at.y + 0.1, at.z, 0.0, 0.2, 0.0);
				WaterDrops.spray(at, new Vec3(0.0, 0.1 + 0.012 * age * RANDOM.nextDouble(), 0.0), 0.1f + 0.012f * age);
			}
		} else if (age == WhaleEntity.EMERGE_TICKS) {
			WaterDrops.burst(whale.start().add(0.0, 0.3, 0.0), 1.2, 80, 0.36, 0.42f);
		} else if (age == WhaleEntity.LAND_TICKS) {
			WaterDrops.burst(whale.end().add(0.0, 0.3, 0.0), 1.4, 130, 0.55, 0.55f);
		}
		if (age > WhaleEntity.EMERGE_TICKS && age < whale.endTicks()) {
			// Water runs off its sides and off the flukes.
			for (int i = 0; i < 4; i++) {
				float share = RANDOM.nextFloat();
				Body body = new Body(whale, share, age);
				double height = body.middle.y - (age < WhaleEntity.LAND_TICKS ? whale.start().y : whale.end().y);
				if (height > 0.0) {
					double angle = Math.PI + RANDOM.nextDouble() * Math.PI;
					WaterDrops.drip(body.skin(angle, 1.0), body.ahead.scale(0.25));
				}
			}
			Body hole = new Body(whale, BLOWHOLE, age);
			int since = age - WhaleEntity.EMERGE_TICKS;
			if (since > 8 && since < 20) {
				WaterDrops.spray(hole.skin(Math.PI / 2.0, 1.0), hole.up.scale(0.42 + 0.12 * RANDOM.nextDouble()).add(hole.ahead.scale(0.35)), 0.2f);
				WaterDrops.drip(hole.skin(Math.PI / 2.0, 1.1), hole.up.scale(0.45).add(hole.ahead.scale(0.35)));
			}
		}
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		boolean drawn = false;
		for (Entity entity : context.world().entitiesForRendering()) {
			if (entity instanceof WhaleEntity whale) {
				// The game draws whoever rides between the last tick and this one.
				float age = whale.tickCount - 1 + partialTick;
				Vec3 light = age < WhaleEntity.EMERGE_TICKS ? whale.start().add(0.0, 1.0, 0.0)
						: age > WhaleEntity.LAND_TICKS ? whale.end().add(0.0, 1.0, 0.0) : whale.position();
				WaterBlobs water = WaterBlobs.at(buffers, light);
				if (age < WhaleEntity.EMERGE_TICKS + 12) {
					drawPool(water, whale.start(), age);
				}
				if (age > WhaleEntity.EMERGE_TICKS - 1) {
					drawBody(water, whale, age);
				}
				if (age > WhaleEntity.LAND_TICKS && age < WhaleEntity.LAND_TICKS + WAVE_TICKS) {
					drawWave(water, whale.end(), (age - WhaleEntity.LAND_TICKS) / WAVE_TICKS);
				}
				drawn = true;
			}
		}
		if (drawn) {
			buffers.endBatch(WaterBlobs.RENDER_TYPE);
		}
	}

	/** The water that gathers and swirls where the whale is about to break out. */
	private static void drawPool(WaterBlobs water, Vec3 center, float age) {
		float grown = Mth.clamp(age / WhaleEntity.EMERGE_TICKS, 0.0f, 1.0f);
		float left = Mth.clamp((WhaleEntity.EMERGE_TICKS + 12 - age) / 8.0f, 0.0f, 1.0f);
		for (int i = 0; i < 56; i++) {
			double out = 2.3 * Math.sqrt((i + 0.5) / 56.0) * grown;
			double angle = i * 2.399963 + age * 0.22;
			double heave = 0.12 + 0.55 * grown * grown * Math.max(0.0, 1.0 - out / 1.6);
			Vec3 at = center.add(level(angle).scale(out)).add(0.0, heave, 0.0);
			float size = 0.34f * (0.4f + 0.6f * grown) * left;
			if (out > 1.75 * grown) {
				water.foam(at, size * 0.8f, i);
			} else {
				water.blob(at, size, i);
			}
		}
	}

	private static void drawBody(WaterBlobs water, WhaleEntity whale, float age) {
		water.alpha(235);
		for (int i = 0; i < BODY_PUFFS; i++) {
			// More of them where the body is thick.
			float share = (i + 0.5f) / BODY_PUFFS;
			share = 0.94f * (share - 0.055f * Mth.sin(Mth.TWO_PI * share));
			double angle = i * 2.399963;
			Body body = new Body(whale, share, age);
			Vec3 at = body.skin(angle, 1.0);
			float size = 0.14f + 0.24f * body.girth / GIRTH;
			double low = -Math.sin(angle);
			// Dark on the back, light at the sides, and a pale belly with the long furrows of a big whale.
			float light = 0.46f + 0.4f * (float) low + 0.34f * (WaterBlobs.random(i, 7) - 0.5f);
			if (low > 0.15 && share < 0.62f) {
				boolean furrow = Math.floorMod((int) Math.floor(angle / (Math.PI / 12.0)), 2) == 0;
				light = furrow ? 0.62f : 1.0f;
			}
			water.shaded(at, size, i, light);
		}

		for (int side = -1; side <= 1; side += 2) {
			drawFace(water, whale, age, side);
			drawFlipper(water, whale, age, side);
			drawFluke(water, whale, age, side);
		}
		for (int i = 0; i < 9; i++) {
			Body body = new Body(whale, BACK_FIN + 0.011f * i, age);
			float high = 0.62f * Mth.sin(Mth.PI * (0.15f + 0.8f * i / 8.0f));
			water.shaded(body.skin(Math.PI / 2.0, 1.0).add(body.up.scale(high * 0.6)), 0.22f, 4000 + i, 0.08f);
			water.shaded(body.skin(Math.PI / 2.0, 1.0).add(body.up.scale(high)), 0.15f, 4020 + i, 0.2f);
		}
		water.alpha(222);
	}

	/** An eye with a light rim, and the long line of the mouth below it. */
	private static void drawFace(WaterBlobs water, WhaleEntity whale, float age, int side) {
		double middle = side > 0 ? 0.0 : Math.PI;
		for (int i = 0; i < 13; i++) {
			Body body = new Body(whale, 0.015f + 0.0125f * i, age);
			double drop = 0.3 - 0.012 * i + (i > 10 ? 0.08 * (i - 10) : 0.0);
			water.deep(body.skin(middle - side * drop, 1.07), 0.12f, 5000 + i);
		}
		Body body = new Body(whale, EYE, age);
		Vec3 eye = body.skin(middle - side * 0.02, 1.08);
		water.foam(eye, 0.24f, 5050);
		water.deep(eye.add(body.side.scale(side * 0.12)), 0.17f, 5051);
		water.foam(eye.add(body.side.scale(side * 0.2)).add(body.up.scale(0.06)), 0.05f, 5052);
	}

	/** The long flippers beat once or twice, like wings. */
	private static void drawFlipper(WaterBlobs water, WhaleEntity whale, float age, int side) {
		Body body = new Body(whale, FLIPPERS, age);
		double beat = 0.45 * Math.sin(age * 0.24);
		Vec3 out = body.side.scale(side * Math.cos(beat)).add(body.up.scale(Math.sin(beat) - 0.12));
		Vec3 root = body.skin(side > 0 ? -0.45 : Math.PI + 0.45, 0.85);
		for (int i = 0; i < 16; i++) {
			float share = i / 15.0f;
			Vec3 middle = root.add(out.scale(3.1 * share)).add(body.ahead.scale(-1.5 * share * share))
					.add(body.up.scale(-0.35 * share * share));
			float wide = 0.62f * (1.0f - 0.7f * share);
			for (int row = -1; row <= 1; row++) {
				int seed = 6000 + side * 200 + i * 3 + row;
				Vec3 at = middle.add(body.ahead.scale(row * wide * 0.6));
				float size = 0.3f * (1.0f - 0.5f * share);
				// Light along the front edge.
				water.shaded(at, size, seed, row == 1 ? 0.75f : 0.3f + 0.15f * WaterBlobs.random(seed, 7));
			}
		}
	}

	/** One half of the tail. The body beats it up and down. */
	private static void drawFluke(WaterBlobs water, WhaleEntity whale, float age, int side) {
		Body body = new Body(whale, TAIL, age);
		double beat = 0.5 * Math.sin(age * 0.33 - 1.2);
		Vec3 back = body.ahead.scale(-Math.cos(beat)).add(body.up.scale(Math.sin(beat)));
		for (int i = 0; i < 14; i++) {
			float share = i / 13.0f;
			Vec3 middle = body.middle.add(body.side.scale(side * (0.1 + 2.05 * share))).add(back.scale(0.35 + 1.0 * share * share));
			float wide = 0.85f * (1.0f - 0.8f * share * share);
			for (int row = 0; row < 3; row++) {
				int seed = 7000 + side * 200 + i * 3 + row;
				Vec3 at = middle.add(back.scale(-(row - 0.6) * wide * 0.5));
				float size = 0.3f * (1.0f - 0.45f * share);
				water.shaded(at, row == 0 ? 0.7f * size : size, seed, row == 0 ? 0.8f : 0.15f + 0.2f * WaterBlobs.random(seed, 7));
			}
		}
	}

	/** The wall of water that runs outward from the landing. */
	private static void drawWave(WaterBlobs water, Vec3 center, float share) {
		double reach = 1.2 + WAVE_REACH * (1.0 - (1.0 - share) * (1.0 - share));
		double high = 1.9 * Math.sin(Math.PI * Math.min(1.0, 0.25 + 0.75 * share));
		float left = 1.0f - share * share;
		for (int i = 0; i < WAVE_PUFFS; i++) {
			double angle = (i + 0.7 * WaterBlobs.random(i, 7)) / WAVE_PUFFS * Mth.TWO_PI;
			for (int row = 0; row < 3; row++) {
				int seed = 8000 + i * 3 + row;
				Vec3 at = center.add(level(angle).scale(reach - 0.35 * row)).add(0.0, high * (row + 0.3 * WaterBlobs.random(seed, 8)) / 3.0, 0.0);
				float size = (0.5f - 0.09f * row) * (0.7f + 0.5f * WaterBlobs.random(seed, 9)) * left;
				if (row == 2) {
					water.foam(at, size, seed);
				} else {
					water.blob(at, size, seed);
				}
			}
		}
	}

	private static Vec3 level(double angle) {
		return new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
	}

	/** The body at one place of its length: where its middle is, how thick it is and which way it points. */
	private static final class Body {
		private final Vec3 middle;
		private final Vec3 ahead;
		private final Vec3 up;
		private final Vec3 side;
		private final float girth;

		private Body(WhaleEntity whale, float share, double age) {
			double behind = share * WhaleEntity.LENGTH;
			Vec3 way = whale.spine(behind - 0.2, age).subtract(whale.spine(behind + 0.2, age));
			ahead = way.normalize();
			Vec3 across = whale.end().subtract(whale.start()).multiply(1.0, 0.0, 1.0);
			across = across.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : across.normalize();
			side = new Vec3(-across.z, 0.0, across.x);
			up = side.cross(ahead);
			// The strokes of the tail run through the back half of the body.
			middle = whale.spine(behind, age).add(up.scale(0.45 * share * share * Math.sin(age * 0.33 - share * 2.2)));
			girth = GIRTH * (float) Math.pow(Math.sin(Math.PI * Math.pow(Mth.clamp(share, 0.004f, 0.985f), 0.62)), 0.72);
		}

		/** A place on the skin. The angle 0 is on its right side and a quarter turn on top. */
		private Vec3 skin(double angle, double out) {
			return middle.add(side.scale(Math.cos(angle) * girth * out)).add(up.scale(Math.sin(angle) * girth * 0.86 * out));
		}
	}
}
