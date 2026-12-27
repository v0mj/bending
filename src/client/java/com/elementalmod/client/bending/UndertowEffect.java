package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.VineGrabEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** The water around the vines: it bursts open when they rise and when the target goes under, then bubbles. */
public final class UndertowEffect {
	private static final RandomSource RANDOM = RandomSource.create();
	/** Grabs whose target has already hit the water. */
	private static final Set<Integer> SPLASHED = new HashSet<>();

	private UndertowEffect() {
	}

	public static void reset() {
		SPLASHED.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof VineGrabEntity grab && !grab.isReleased()) {
				tick(client.level, grab);
			}
		}
	}

	public static void onRemoved(VineGrabEntity grab) {
		SPLASHED.remove(grab.getId());
	}

	private static void tick(ClientLevel level, VineGrabEntity grab) {
		LivingEntity target = grab.target();
		if (target == null) {
			return;
		}
		boolean inWater = target.isInWater();
		if (grab.tickCount == 1) {
			if (inWater) {
				SPLASHED.add(grab.getId());
			}
		} else if (grab.tickCount == 3 && !inWater) {
			// The vines break through the surface on their way to the shore.
			WaterDrops.burst(new Vec3(grab.getX(), grab.surfaceY(), grab.getZ()), 40, 0.2, 0.3f);
		}
		if (inWater && grab.tickCount > VineGrabEntity.REACH_TICKS && SPLASHED.add(grab.getId())) {
			WaterDrops.burst(new Vec3(target.getX(), grab.surfaceY(), target.getZ()), 60, 0.3, 0.36f);
		}

		for (int i = 0; i < 2; i++) {
			Vec3 root = grab.position().add(WaterBlobs.onBall(RANDOM.nextInt(20), 20).multiply(2.2, 0.0, 2.2));
			level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, root.x, root.y + 0.1, root.z, 0.0, 0.1, 0.0);
		}
		if (target.isUnderWater()) {
			level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, target.getRandomX(0.6), target.getEyeY() + 0.1,
					target.getRandomZ(0.6), 0.0, 0.15, 0.0);
		}
	}
}
