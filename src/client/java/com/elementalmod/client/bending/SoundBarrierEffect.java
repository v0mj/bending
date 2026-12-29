package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.SoundRings;
import com.elementalmod.client.render.SoundRings.Tone;
import com.elementalmod.client.render.SoundWaves;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.entity.SoundBarrierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** Draws Sound Barrier: the cone of rings that piles up before a runner, the bang, and the rings behind them. Leans the body too. */
public final class SoundBarrierEffect {
	private static final double MIDDLE = 0.95;
	private static final int CONE_RINGS = 5;
	private static final float MOST_LEAN = 9.0f;
	private static final float MOST_ROLL = 24.0f;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	private static final Map<SoundBarrierEntity, Ride> RIDES = new HashMap<>();

	private SoundBarrierEffect() {
	}

	public static void reset() {
		RIDES.clear();
	}

	public static boolean isRunning(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof SoundBarrierEntity;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		if (client.player.getVehicle() instanceof SoundBarrierEntity run) {
			run.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping);
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof SoundBarrierEntity run) {
				RIDES.computeIfAbsent(run, Ride::new).tick(client);
			}
		}
	}

	public static void onRemoved(SoundBarrierEntity run) {
		Ride ride = RIDES.remove(run);
		if (ride != null && Minecraft.getInstance().level != null) {
			ride.lookForBoom(Minecraft.getInstance());
			SoundWaves.ring(run.position().add(0.0, 0.15, 0.0), UP, 0.4, 2.2, 9, 0.04, 0, Tone.ROSE);
		}
	}

	public static void render(WorldRenderContext context) {
		if (RIDES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		SoundRings sound = SoundRings.in(buffers);
		RIDES.values().forEach(ride -> ride.draw(sound, partialTick));
		buffers.endBatch(SoundRings.RENDER_TYPE);
	}

	/** Leans the runner ahead and into curves. */
	public static void turnBody(Entity rider, PoseStack pose, float partialTick) {
		Ride ride = rideOf(rider);
		if (ride != null) {
			pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, ride.oldLean, ride.lean)));
			pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, ride.oldRoll, ride.roll)));
		}
	}

	/** Lifts the head again, so that it looks ahead. */
	static Quaternionf headLevel(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? new Quaternionf() : new Quaternionf().rotationX(-ride.lean * Mth.DEG_TO_RAD);
	}

	/** Where the legs are in their run. They turn faster with the speed. */
	static float stride(Entity rider, float partialTick) {
		Ride ride = rider.getVehicle() instanceof SoundBarrierEntity run ? RIDES.get(run) : null;
		return ride == null ? 0.0f : Mth.lerp(partialTick, ride.oldStride, ride.stride);
	}

	/** How much wider the view gets at speed. */
	public static float fieldOfView(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? 1.0f : 1.0f + 0.22f * ride.speed + 0.12f * ride.shock;
	}

	@Nullable
	private static Ride rideOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof SoundBarrierEntity run
				&& !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? RIDES.get(run) : null;
	}

	private static final class Ride {
		private final SoundBarrierEntity run;
		private int booms;
		private float speed;
		/** 1 at the bang, and then it fades. */
		private float shock;
		private float lean;
		private float oldLean;
		private float roll;
		private float oldRoll;
		private float stride;
		private float oldStride;
		private float lastYaw;

		private Ride(SoundBarrierEntity run) {
			this.run = run;
			this.lastYaw = run.getYRot();
		}

		private void tick(Minecraft client) {
			oldLean = lean;
			oldRoll = roll;
			oldStride = stride;
			shock = Math.max(0.0f, shock - 0.12f);
			lookForBoom(client);
			if (!(run.getFirstPassenger() instanceof LivingEntity rider)) {
				return;
			}
			Vec3 motion = run.motion();
			speed = Mth.lerp(0.3f, speed, Math.min(1.0f, (float) (motion.horizontalDistance() / SoundBarrierEntity.TOP_SPEED)));
			lean = Mth.lerp(0.25f, lean, MOST_LEAN * Math.min(1.0f, 0.35f + speed));
			float turn = Mth.wrapDegrees(rider.getYRot() - lastYaw);
			lastYaw = rider.getYRot();
			roll = Mth.lerp(0.2f, roll, Mth.clamp(turn * 3.0f, -MOST_ROLL, MOST_ROLL) * speed);
			stride += 0.55f + 0.85f * speed;
			if (speed < 0.15f) {
				return;
			}
			Vec3 feet = run.position();
			for (int i = 0; i < 1 + 3 * speed; i++) {
				WindFlecks.lift(client.level, feet.subtract(motion.scale(WindFlecks.chance())).add(WindFlecks.spread(0.3), 0.1, WindFlecks.spread(0.3)),
						motion.scale(-0.12).add(WindFlecks.spread(0.1), 0.1 + 0.12 * speed, WindFlecks.spread(0.1)));
			}
			if (booms > 0 && run.tickCount % 2 == 0) {
				SoundWaves.ring(feet.add(0.0, MIDDLE, 0.0).subtract(motion.scale(0.8)), motion, 0.45, 1.9, 11, 0.04, 0, run.tickCount % 4 == 0 ? Tone.ROSE : Tone.DEEP);
			}
		}

		private void lookForBoom(Minecraft client) {
			if (run.booms() <= booms) {
				return;
			}
			booms = run.booms();
			shock = 1.0f;
			Vec3 middle = run.position().add(0.0, MIDDLE, 0.0);
			Vec3 way = run.motion().horizontalDistance() > 0.05 ? run.motion().normalize() : Vec3.directionFromRotation(0.0f, run.getYRot());
			SoundWaves.ring(run.position().add(0.0, 0.2, 0.0), UP, 0.6, 7.5, 13, 0.11, 36, Tone.ROSE);
			SoundWaves.ring(run.position().add(0.0, 0.5, 0.0), UP, 0.4, 5.2, 15, 0.06, 0, Tone.DEEP);
			SoundWaves.ring(middle, way, 0.6, 4.6, 11, 0.1, 26, Tone.ROSE);
			SoundWaves.ring(middle.subtract(way.scale(1.2)), way, 0.4, 3.0, 13, 0.06, 0, Tone.GOLD);
			WindFlecks.burst(client.level, run.position().add(0.0, 0.3, 0.0), UP, 44, 0.55, 3.0f);
		}

		/** The air piles up before the runner. The rings get narrower and closer until it breaks. */
		private void draw(SoundRings sound, float partialTick) {
			if (!(run.getFirstPassenger() instanceof LivingEntity rider) || speed < 0.12f) {
				return;
			}
			boolean ownView = Bolts.isOwnView(rider);
			Vec3 motion = run.motion();
			Vec3 way = motion.lengthSqr() > 1.0e-4 ? motion.normalize() : rider.getViewVector(partialTick);
			Vec3 middle = run.getPosition(partialTick).add(0.0, MIDDLE, 0.0);
			float ticks = run.tickCount + partialTick;
			float strain = booms > 0 ? 0.75f : run.strain();
			for (int i = 0; i < CONE_RINGS; i++) {
				double along = 1.15 - i * (0.62 - 0.2 * strain);
				if (ownView && along < 0.9) {
					// Only what is ahead can be seen, and wide enough to look through.
					break;
				}
				double radius = (ownView ? 1.25 : 0.32) + i * (0.36 - 0.1 * strain);
				double shaking = 0.02 + 0.09 * strain * strain;
				sound.tone(i % 2 == 0 ? Tone.ROSE : Tone.DEEP).alpha((ownView ? 0.55f : 0.95f) * strain * (1.0f - 0.15f * i));
				sound.ring(middle.add(0.0, ownView ? 0.6 : 0.0, 0.0).add(way.scale(ownView ? 2.2 : along)), way, radius, 0.03 + 0.02 * strain, shaking, ticks * 2.1f + i);
				if (i == 0 && strain > 0.6f) {
					sound.bars(middle.add(0.0, ownView ? 0.6 : 0.0, 0.0).add(way.scale(ownView ? 2.2 : along)), way, radius, 14, 0.45 * strain, 0.03, ticks, run.getId(), -0.7);
				}
			}
		}
	}
}
