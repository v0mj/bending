package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.WaterPrisonEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws water prisons. The water spirals up from the ground and closes from the bottom to the top. The
 * side toward the camera stays thin, so the prisoner can be seen. It is drawn after all entities,
 * because water drawn before the prisoner would hide it.
 */
public final class WaterPrisonEffect {
	private static final int SHELL_PUFFS = 130;
	private static final int CURRENTS = 3;
	private static final int CURRENT_PUFFS = 24;
	private static final int COLUMN_PUFFS = 26;
	private static final int ALPHA_BACK = 215;
	private static final int ALPHA_FRONT = 42;
	private static final double RING_ON_GROUND = 2.1;

	private static final RandomSource RANDOM = RandomSource.create();

	private WaterPrisonEffect() {
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof WaterPrisonEntity prison) {
				double angle = RANDOM.nextDouble() * Mth.TWO_PI;
				Vec3 around = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				Vec3 ground = prison.position().add(around.scale(0.4 + RANDOM.nextDouble()));
				client.level.addParticle(ParticleTypes.SPLASH, ground.x, ground.y + 0.1, ground.z, 0.0, 0.0, 0.0);
				if (prison.tickCount > WaterPrisonEntity.CLOSE_TICKS) {
					float radius = radius(prison);
					WaterDrops.drip(center(prison, 1.0f).add(around.scale(0.6 * radius)).add(0.0, -0.75 * radius, 0.0), Vec3.ZERO);
				}
			}
		}
	}

	public static void onRemoved(WaterPrisonEntity prison) {
		float radius = radius(prison);
		WaterDrops.burst(center(prison, 1.0f), 0.8 * radius, 90, 0.1 + 0.08 * radius, 0.3f * radius);
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		Vec3 camera = context.camera().getPosition();
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		boolean drawn = false;
		for (Entity entity : context.world().entitiesForRendering()) {
			if (entity instanceof WaterPrisonEntity prison) {
				Vec3 center = center(prison, partialTick);
				draw(WaterBlobs.at(buffers, center), prison, center, camera, prison.tickCount + partialTick);
				drawn = true;
			}
		}
		if (drawn) {
			buffers.endBatch(WaterBlobs.RENDER_TYPE);
		}
	}

	private static float radius(WaterPrisonEntity prison) {
		LivingEntity target = prison.target();
		return target == null ? 1.3f : 0.42f + 0.5f * Math.max(target.getBbHeight(), target.getBbWidth() * 1.3f);
	}

	/** First where the target stood, then around the target. */
	private static Vec3 center(WaterPrisonEntity prison, float partialTick) {
		LivingEntity target = prison.target();
		double half = target == null ? 0.9 : target.getBbHeight() * 0.5;
		Vec3 start = prison.position().add(0.0, half, 0.0);
		if (target == null) {
			return start;
		}
		float closed = Mth.clamp((prison.tickCount + partialTick - WaterPrisonEntity.CLOSE_TICKS) / 3.0f, 0.0f, 1.0f);
		return start.lerp(target.getPosition(partialTick).add(0.0, half, 0.0), closed);
	}

	private static void draw(WaterBlobs water, WaterPrisonEntity prison, Vec3 center, Vec3 camera, float age) {
		float radius = radius(prison);
		float time = age / 20.0f;
		float closing = age / WaterPrisonEntity.CLOSE_TICKS;
		Vec3 ground = prison.position();
		Vec3 toCamera = camera.subtract(center);
		// From the inside, all of it is thin.
		boolean inside = toCamera.length() < radius * 1.15;
		Vec3 facing = toCamera.normalize();

		for (int i = 0; i < SHELL_PUFFS; i++) {
			// The lowest puffs join first.
			float order = 1.0f - i / (float) SHELL_PUFFS;
			float joined = Mth.clamp((closing - 0.6f * order) / 0.4f, 0.0f, 1.0f);
			if (joined == 0.0f) {
				continue;
			}
			float rest = 1.0f - joined;
			Vec3 side = WaterBlobs.onBall(i, SHELL_PUFFS).yRot(time * 1.1f);
			double wobble = 1.0 + 0.05 * Mth.sin(time * 5.0f + i * 1.9f);
			Vec3 place = center.add(side.scale(radius * wobble));
			if (rest > 0.0f) {
				float angle = i * 2.4f + time * 9.0f;
				Vec3 start = ground.add(Mth.cos(angle) * RING_ON_GROUND, 0.1, Mth.sin(angle) * RING_ON_GROUND);
				place = place.lerp(start, rest * rest);
			}
			float front = inside ? 0.8f : (float) Mth.clamp(side.dot(facing) * 1.5 + 0.1, 0.0, 1.0);
			water.alpha(Math.round(Mth.lerp(front * joined, ALPHA_BACK, ALPHA_FRONT)));
			water.blob(place, radius * (0.24f + 0.12f * WaterBlobs.random(i, 9)) * Math.min(1.0f, joined * 3.0f), i * 13 + 7);
		}
		water.alpha(ALPHA_BACK);

		// Currents that race around the ball, thick at the head and thin at the tail.
		float strength = Mth.clamp(closing * 1.5f - 0.5f, 0.0f, 1.0f);
		for (int current = 0; current < CURRENTS && strength > 0.0f; current++) {
			float tilt = 0.5f - 0.5f * current;
			for (int i = 0; i < CURRENT_PUFFS; i++) {
				float share = i / (float) CURRENT_PUFFS;
				float angle = -time * (5.0f + current) + share * 2.3f + current * 2.1f;
				Vec3 side = new Vec3(Mth.cos(angle), 0.0, Mth.sin(angle)).zRot(tilt).yRot(current * 1.3f + time * 0.4f);
				water.blob(center.add(side.scale(radius * 1.12)), radius * 0.15f * (1.0f - 0.85f * share) * strength, current * 100 + i + 900);
			}
		}

		// A twisting column keeps the ball up.
		double height = center.y - radius * 0.85 - ground.y;
		if (height > 0.05) {
			for (int i = 0; i < COLUMN_PUFFS; i++) {
				float share = (i / (float) COLUMN_PUFFS + time * 0.8f) % 1.0f;
				float angle = i * 2.4f + time * 6.0f;
				double wide = radius * Mth.lerp(share, 0.6f, 0.3f);
				Vec3 place = ground.add(Mth.cos(angle) * wide, share * height, Mth.sin(angle) * wide);
				water.blob(place, radius * 0.16f * Mth.sin(Mth.PI * (0.15f + 0.85f * share)), i + 1500);
			}
		}
	}
}
