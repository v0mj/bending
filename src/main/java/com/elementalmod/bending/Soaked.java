package com.elementalmod.bending;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** Remembers on the server who was hit by bent water. They drip for a while, and Freeze can turn them to ice. */
public final class Soaked {
	private static final int SOAKED_TICKS = 160;
	private static final int DRIP_INTERVAL_TICKS = 4;

	/** The game time until which somebody stays wet. */
	private static final Map<LivingEntity, Long> UNTIL = new WeakHashMap<>();

	private Soaked() {
	}

	public static void soak(LivingEntity target) {
		UNTIL.put(target, target.level().getGameTime() + SOAKED_TICKS);
	}

	/** Whether somebody is wet, from bending, in water or in rain. */
	public static boolean isWet(LivingEntity target) {
		return target.isInWaterRainOrBubble() || UNTIL.getOrDefault(target, 0L) > target.level().getGameTime();
	}

	static void tick(int serverTick) {
		UNTIL.entrySet().removeIf(entry -> entry.getKey().isRemoved() || !entry.getKey().isAlive()
				|| entry.getValue() <= entry.getKey().level().getGameTime());
		if (serverTick % DRIP_INTERVAL_TICKS != 0) {
			return;
		}
		for (LivingEntity wet : UNTIL.keySet()) {
			if (wet.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.FALLING_WATER, wet.getX(), wet.getY(0.6), wet.getZ(), 3,
						wet.getBbWidth() * 0.35, wet.getBbHeight() * 0.25, wet.getBbWidth() * 0.35, 0.0);
			}
		}
	}

	static void reset() {
		UNTIL.clear();
	}
}
