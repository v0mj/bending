package com.elementalmod.client.bending;

import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.ClockRideEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws the Clock Ride: a clock under the feet that leans into every turn, and two trails of light behind it. Leans the body too. */
public final class ClockRideEffect {
	private static final int TRAIL_TICKS = 18;
	private static final double RADIUS = 1.05;
	private static final float MOST_ROLL = 36.0f;
	private static final Map<ClockRideEntity, Ride> RIDES = new HashMap<>();

	private ClockRideEffect() {
	}

	static void reset() {
		RIDES.clear();
	}

	public static boolean isRiding(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof ClockRideEntity;
	}

	static void tick(Minecraft client) {
		if (client.player.getVehicle() instanceof ClockRideEntity ride) {
			ride.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping);
		}
		for (ClockRideEntity ride : TimeEffects.all(ClockRideEntity.class)) {
			RIDES.computeIfAbsent(ride, Ride::new);
		}
		RIDES.values().removeIf(ride -> !ride.tick());
	}

	static void draw(PictureBrush brush, float partialTick) {
		RIDES.values().forEach(ride -> ride.draw(brush, partialTick));
	}

	/** The rider leans with the clock. */
	public static void turnBody(Entity rider, PoseStack pose, float bodyYaw, float partialTick) {
		Ride ride = rideOf(rider);
		if (ride != null) {
			pose.mulPose(Axis.YP.rotationDegrees(Mth.wrapDegrees(bodyYaw - Mth.rotLerp(partialTick, ride.oldHeading, ride.heading))));
			pose.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, ride.oldRoll, ride.roll)));
			pose.mulPose(Axis.XP.rotationDegrees(0.7f * Mth.lerp(partialTick, ride.oldPitch, ride.pitch)));
		}
	}

	/** How much wider the view gets at speed. */
	public static float fieldOfView(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? 1.0f : 1.0f + 0.18f * ride.speed;
	}

	@Nullable
	private static Ride rideOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof ClockRideEntity clock
				&& !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? RIDES.get(clock) : null;
	}

	/** Where both edges of the clock were. */
	private record Mark(Vec3 left, Vec3 right, int born) {
	}

	private static final class Ride {
		private final ClockRideEntity clock;
		private final List<Mark> marks = new ArrayList<>();
		private int age;
		private float speed;
		private float heading;
		private float oldHeading;
		private float roll;
		private float oldRoll;
		/** Degrees the front is up. */
		private float pitch;
		private float oldPitch;

		private Ride(ClockRideEntity clock) {
			this.clock = clock;
			heading = clock.getYRot();
			oldHeading = heading;
		}

		private boolean tick() {
			age++;
			marks.removeIf(mark -> age - mark.born > TRAIL_TICKS);
			if (clock.isRemoved()) {
				return !marks.isEmpty();
			}
			oldHeading = heading;
			oldRoll = roll;
			oldPitch = pitch;
			Vec3 motion = clock.motion();
			speed = Mth.lerp(0.2f, speed, Math.min(1.0f, (float) (motion.length() / ClockRideEntity.SPEED)));
			Entity rider = clock.getFirstPassenger();
			float goal = motion.horizontalDistance() > 0.1 ? (float) (Mth.atan2(-motion.x, motion.z) * Mth.RAD_TO_DEG) : rider == null ? heading : rider.getYRot();
			float turn = Mth.wrapDegrees(goal - heading);
			heading += turn * 0.4f;
			roll = Mth.lerp(0.25f, roll, Mth.clamp(turn * 3.0f, -MOST_ROLL, MOST_ROLL) * Math.min(1.0f, 1.5f * speed));
			pitch = Mth.lerp(0.25f, pitch, 6.0f * speed + Mth.clamp((float) motion.y * 50.0f, -26.0f, 30.0f));
			Vec3[] frame = frame(1.0f);
			Vec3 middle = clock.position().add(0.0, -0.06, 0.0);
			marks.add(new Mark(middle.subtract(frame[0].scale(0.92)), middle.add(frame[0].scale(0.92)), age));
			if (speed > 0.2f) {
				Motes.GOLD.add(middle.add(frame[0].scale(Motes.spread(1.0))).subtract(frame[1].scale(0.7)), motion.scale(0.3).add(Motes.spread3(0.03)), 0.06, 14);
			}
			return true;
		}

		/** To the right and ahead on the clock, as long as its radius, and which way is up. */
		private Vec3[] frame(float partialTick) {
			float yaw = Mth.rotLerp(partialTick, oldHeading, heading);
			Vec3 flat = Vec3.directionFromRotation(0.0f, yaw);
			Vec3 side = new Vec3(-flat.z, 0.0, flat.x);
			Vec3 ahead = Vec3.directionFromRotation(-Mth.lerp(partialTick, oldPitch, pitch), yaw);
			Vec3 up = side.cross(ahead);
			double lean = Mth.lerp(partialTick, oldRoll, roll) * Mth.DEG_TO_RAD;
			Vec3 leaned = side.scale(Math.cos(lean)).subtract(up.scale(Math.sin(lean)));
			return new Vec3[] {leaned.scale(RADIUS), ahead.scale(RADIUS), leaned.cross(ahead).normalize()};
		}

		private void draw(PictureBrush brush, float partialTick) {
			float now = age + partialTick;
			brush.glow();
			for (int side = 0; side < 2 && marks.size() > 2; side++) {
				Vec3[] way = new Vec3[marks.size()];
				double[] half = new double[marks.size()];
				for (int i = 0; i < way.length; i++) {
					Mark mark = marks.get(i);
					way[i] = side == 0 ? mark.left : mark.right;
					half[i] = 0.16 * Mth.clamp(1.0f - (now - mark.born) / TRAIL_TICKS, 0.0f, 1.0f);
				}
				brush.ribbon(way, half, PictureBrush.LINE, 0.0f, 1.0f, TimeEffects.GOLD, 0.0f, 1.0f);
				for (int i = 0; i < half.length; i++) {
					half[i] *= 0.35;
				}
				brush.ribbon(way, half, PictureBrush.LINE, 0.0f, 1.0f, TimeEffects.LIGHT, 0.0f, 1.0f);
			}
			if (clock.isRemoved()) {
				return;
			}
			float ticks = clock.tickCount + partialTick;
			Vec3[] frame = frame(partialTick);
			double grown = PictureBrush.pop(ticks / 6.0f);
			Vec3 middle = clock.getPosition(partialTick).add(0.0, -0.05, 0.0);
			Vec3 side = frame[0].scale(grown);
			Vec3 ahead = frame[1].scale(grown);
			Vec3 up = frame[2];
			brush.glow();
			brush.plate(middle.subtract(up.scale(0.25)), side.scale(1.7), ahead.scale(1.7), PictureBrush.LIGHT, TimeEffects.GOLD, 0.6f);
			boolean below = brush.camera().subtract(middle).dot(up) < 0.0;
			if (!below) {
				gears(brush, middle, side, ahead, up, ticks);
			}
			brush.solid();
			// It is as thick as a real plate.
			for (int i = below ? 4 : 0; below ? i >= 0 : i <= 4; i += below ? -1 : 1) {
				brush.plate(middle.subtract(up.scale(0.09 - 0.0225 * i)), side, ahead, i == 4 ? PictureBrush.DIAL : PictureBrush.HALO, i == 4 ? PictureBrush.WHITE : 0xA87430, 1.0f);
			}
			// The long hand shows how much time is left, the short one only runs.
			brush.turned(middle.add(up.scale(0.015)), side, ahead, Mth.TWO_PI * clock.share(partialTick), PictureBrush.MINUTE, PictureBrush.WHITE, 1.0f);
			brush.turned(middle.add(up.scale(0.02)), side.scale(1.15), ahead.scale(1.15), ticks * 0.25, PictureBrush.HOUR, PictureBrush.WHITE, 1.0f);
			if (below) {
				gears(brush, middle, side, ahead, up, ticks);
			}
		}

		private void gears(PictureBrush brush, Vec3 middle, Vec3 side, Vec3 ahead, Vec3 up, float ticks) {
			double spin = ticks * (0.12 + 0.2 * speed);
			brush.solid();
			for (int layer = 0; layer < 2; layer++) {
				int tone = layer == 0 ? 0x8A5A20 : 0xE8C890;
				Vec3 low = middle.subtract(up.scale(0.2 - 0.03 * layer));
				brush.turned(low.add(ahead.scale(0.28)), side.scale(0.6), ahead.scale(0.6), spin, PictureBrush.GEAR, tone, 1.0f);
				brush.turned(low.subtract(ahead.scale(0.5)).add(side.scale(0.2)), side.scale(0.38), ahead.scale(0.38), -spin * 1.6, PictureBrush.COG, tone, 1.0f);
			}
		}
	}
}
