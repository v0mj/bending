package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.FrostEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Draws the ring of frost that runs outward: cold mist close to the ground, snow crystals and chips of ice. */
public final class FrostEffect {
	private static final int CRYSTALS_PER_TICK = 34;
	private static final int MIST_ROWS = 3;
	private static final float FADE_TICKS = 5.0f;

	private static final RandomSource RANDOM = RandomSource.create();

	private FrostEffect() {
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof FrostEntity frost)) {
				continue;
			}
			double radius = FrostEntity.radius(frost.tickCount);
			if (radius <= 0.0 || radius > FrostEntity.RADIUS) {
				continue;
			}
			for (int i = 0; i < CRYSTALS_PER_TICK; i++) {
				double angle = RANDOM.nextDouble() * Mth.TWO_PI;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				Vec3 at = frost.position().add(out.scale(radius - RANDOM.nextDouble())).add(0.0, 0.1 + 0.5 * RANDOM.nextDouble(), 0.0);
				client.level.addParticle(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, out.x * 0.22, 0.08 + 0.06 * RANDOM.nextDouble(), out.z * 0.22);
				if (i % 4 == 0) {
					client.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
							at.x, at.y, at.z, out.x * 2.0, 1.5, out.z * 2.0);
				}
			}
		}
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		boolean drawn = false;
		for (Entity entity : context.world().entitiesForRendering()) {
			if (entity instanceof FrostEntity frost) {
				float age = frost.tickCount + partialTick;
				double radius = FrostEntity.radius(age);
				if (radius > 0.0 && radius < FrostEntity.RADIUS + FADE_TICKS) {
					drawMist(WaterBlobs.at(buffers, frost.position().add(0.0, 0.5, 0.0)), frost.position(), radius, age);
					drawn = true;
				}
			}
		}
		if (drawn) {
			buffers.endBatch(WaterBlobs.RENDER_TYPE);
		}
	}

	private static void drawMist(WaterBlobs mist, Vec3 center, double radius, float age) {
		float left = Mth.clamp((float) (FrostEntity.RADIUS + FADE_TICKS - radius) / FADE_TICKS, 0.0f, 1.0f);
		double reached = Math.min(radius, FrostEntity.RADIUS + 0.3 * (radius - FrostEntity.RADIUS));
		int count = 14 + (int) (reached * 7.0);
		for (int row = 0; row < MIST_ROWS; row++) {
			mist.alpha(Math.round((190 - 55 * row) * left));
			for (int i = 0; i < count; i++) {
				int seed = row * 200 + i;
				double angle = (i + WaterBlobs.random(seed, 3)) / count * Mth.TWO_PI;
				double out = Math.max(0.2, reached - row * 0.75 - 0.5 * WaterBlobs.random(seed, 4));
				double up = 0.12 + 0.3 * WaterBlobs.random(seed, 5) + 0.12 * Mth.sin(age * 0.6f + i);
				mist.foam(center.add(Math.cos(angle) * out, up, Math.sin(angle) * out),
						(0.3f - 0.06f * row) * (0.6f + 0.6f * WaterBlobs.random(seed, 6)) * left, seed);
			}
		}
	}
}
