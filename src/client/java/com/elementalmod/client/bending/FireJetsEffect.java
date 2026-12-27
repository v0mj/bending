package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.entity.FireJetsEntity;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** Draws Fire Jets: a flame out of each hand and foot. Also lays the body into the flight, headfirst. */
public final class FireJetsEffect {
	/** The body turns around its middle, so high above the feet. */
	private static final double MIDDLE = 0.95;
	/** Where the flames come out in jets_stance, seen from the feet: to the right, up and ahead, in blocks. */
	private static final double[][] NOZZLES = {{0.6, 0.62, 0.02}, {-0.6, 0.62, 0.02}, {0.17, 0.0, -0.05}, {-0.17, 0.0, -0.05}};
	/** How much of the way the body turns toward the flight at full speed. */
	private static final double LAY = 0.86;
	private static final float MOST_LEAN = 115.0f;
	private static final float HEAD_LIFT = 78.0f;
	private static final float MOST_ROLL = 38.0f;
	private static final int JET_PUFFS = 9;
	private static final int TRAIL_PUFFS = 3;
	private static final int SOUND_INTERVAL_TICKS = 9;

	private static final Map<FireJetsEntity, Ride> RIDES = new HashMap<>();

	private FireJetsEffect() {
	}

	public static void reset() {
		RIDES.clear();
	}

	public static boolean isFlying(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof FireJetsEntity;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		if (client.player.getVehicle() instanceof FireJetsEntity jets) {
			jets.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping);
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof FireJetsEntity jets) {
				RIDES.computeIfAbsent(jets, Ride::new).tick(client);
			}
		}
	}

	public static void onRemoved(FireJetsEntity jets) {
		if (RIDES.remove(jets) != null && Minecraft.getInstance().level != null) {
			for (int i = 0; i < 12; i++) {
				Flames.smoke(jets.position().add(Flames.spread(0.8), 0.3 + Flames.spread(0.6), Flames.spread(0.8)), new Vec3(0.0, 0.03, 0.0), 0.22f);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (RIDES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		RIDES.values().forEach(ride -> ride.draw(fire, partialTick));
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	/** Lays the body into the flight, and into curves. */
	public static void turnBody(Entity rider, PoseStack pose, float partialTick) {
		Ride ride = rideOf(rider);
		if (ride != null) {
			pose.translate(0.0, MIDDLE, 0.0);
			pose.mulPose(Axis.XP.rotationDegrees(-ride.lean(partialTick)));
			pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, ride.oldRoll, ride.roll)));
			pose.translate(0.0, -MIDDLE, 0.0);
		}
	}

	/** Lifts the head again, so that it looks ahead. */
	static Quaternionf headLevel(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? new Quaternionf() : new Quaternionf().rotationX(-Mth.clamp(ride.lean, -HEAD_LIFT, HEAD_LIFT) * Mth.DEG_TO_RAD);
	}

	/** How much wider the view gets at speed. */
	public static float fieldOfView(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? 1.0f : 1.0f + 0.2f * ride.speed;
	}

	@Nullable
	private static Ride rideOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof FireJetsEntity jets
				&& !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? RIDES.get(jets) : null;
	}

	private static final class Ride {
		private final FireJetsEntity jets;
		private int age;
		/** Degrees from upright to headfirst. */
		private float lean;
		private float oldLean;
		private float roll;
		private float oldRoll;
		private float speed;
		private float lastYaw;

		private Ride(FireJetsEntity jets) {
			this.jets = jets;
			lastYaw = jets.getYRot();
		}

		private float lean(float partialTick) {
			return Mth.lerp(partialTick, oldLean, lean);
		}

		private void tick(Minecraft client) {
			age++;
			oldLean = lean;
			oldRoll = roll;
			if (!(jets.getFirstPassenger() instanceof LivingEntity rider)) {
				return;
			}
			Vec3 motion = jets.motion();
			speed += (Math.min(1.0f, (float) (motion.length() / FireJetsEntity.SPEED)) - speed) * 0.3f;
			Vec3 ahead = Vec3.directionFromRotation(0.0f, rider.getYRot());
			double share = LAY * speed;
			double along = share * motion.normalize().dot(ahead);
			double up = 1.0 - share + share * motion.normalize().y;
			float target = Mth.clamp((float) (Mth.atan2(along, up) * Mth.RAD_TO_DEG), -30.0f, MOST_LEAN);
			lean += (target - lean) * 0.22f;
			float turn = Mth.wrapDegrees(rider.getYRot() - lastYaw);
			lastYaw = rider.getYRot();
			roll += (Mth.clamp(turn * 4.0f, -MOST_ROLL, MOST_ROLL) - roll) * 0.18f;

			boolean on = isOn();
			Vec3 down = down(rider, 1.0f);
			for (int i = 0; i < NOZZLES.length && on; i++) {
				Vec3 nozzle = nozzle(client, rider, i, 1.0f);
				boolean foot = i >= 2;
				// Spread over the way of this tick, or the trail falls apart at full speed.
				for (int k = 0; k < TRAIL_PUFFS; k++) {
					Flames.flame(nozzle.add(down.scale(0.4 + 0.3 * Flames.chance())).subtract(motion.scale((k + Flames.chance()) / TRAIL_PUFFS)),
							motion.scale(0.15).add(down.scale(0.16)).add(Flames.spread3(0.04)), (foot ? 0.13f : 0.09f) + 0.08f * Flames.chance(),
							6 + (int) (7 * Flames.chance()), jets.isBlue());
				}
				if (Flames.chance() < 0.25f) {
					Flames.spark(nozzle.add(down.scale(0.3)), motion.scale(0.3).add(down.scale(0.3)).add(Flames.spread3(0.15)), jets.isBlue());
				}
			}
			if (age % 3 == 0 || !on) {
				Flames.smoke(jets.position().add(0.0, MIDDLE, 0.0).add(down.scale(1.6)).add(Flames.spread3(0.4)), motion.scale(0.1), 0.24f);
			}
			if (age % SOUND_INTERVAL_TICKS == 1 && on) {
				jets.level().playLocalSound(jets.getX(), jets.getY(), jets.getZ(), ModSounds.FIRE_JETS_FLY, SoundSource.PLAYERS,
						0.7f + 0.5f * speed, 0.8f + 0.4f * speed, false);
			}
		}

		/** When the fuel runs out, the flames fail again and again. */
		private boolean isOn() {
			return !jets.isSputtering() || age % 7 < 4;
		}

		/** Where the flames point. */
		private Vec3 down(LivingEntity rider, float partialTick) {
			float angle = lean(partialTick) * Mth.DEG_TO_RAD;
			Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, rider.yBodyRotO, rider.yBodyRot));
			return ahead.scale(-Mth.sin(angle)).add(0.0, -Mth.cos(angle), 0.0);
		}

		private Vec3 nozzle(Minecraft client, LivingEntity rider, int index, float partialTick) {
			double[] at = NOZZLES[index];
			Camera camera = client.gameRenderer.getMainCamera();
			if (rider == client.player && !camera.isDetached() && index < 2) {
				// One's own hands, at the lower edge of the view.
				return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(0.85)).add(new Vec3(camera.getLeftVector()).scale(-1.25 * at[0]))
						.add(new Vec3(camera.getUpVector()).scale(-0.42));
			}
			float angle = lean(partialTick) * Mth.DEG_TO_RAD;
			Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, rider.yBodyRotO, rider.yBodyRot));
			Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
			double above = at[1] - MIDDLE;
			return jets.getPosition(partialTick).add(right.scale(at[0])).add(ahead.scale(at[2] * Mth.cos(angle) + above * Mth.sin(angle)))
					.add(0.0, MIDDLE + above * Mth.cos(angle) - at[2] * Mth.sin(angle), 0.0);
		}

		private void draw(FirePuffs fire, float partialTick) {
			if (!(jets.getFirstPassenger() instanceof LivingEntity rider) || !isOn()) {
				return;
			}
			float ticks = age + partialTick;
			Vec3 down = down(rider, partialTick);
			fire.blue(jets.isBlue()).alpha(1.0f);
			for (int i = 0; i < NOZZLES.length; i++) {
				Vec3 nozzle = nozzle(Minecraft.getInstance(), rider, i, partialTick);
				float thick = i >= 2 ? 0.17f : 0.13f;
				double length = (i >= 2 ? 0.95 : 0.7) * (0.7 + 0.5 * speed) * (1.0 + 0.15 * Mth.sin(ticks * 2.1f + i * 1.7f));
				int seed = jets.getId() * 97 + i * 31 + (int) (ticks * 0.9f) * 7;
				for (int k = 0; k < JET_PUFFS; k++) {
					float share = k / (float) JET_PUFFS;
					fire.flame(nozzle.add(down.scale(0.06 + length * share)), thick * (0.75f + 0.9f * share) * (1.0f - share * share), 1.0f - 0.6f * share, seed + k);
				}
			}
		}
	}
}
