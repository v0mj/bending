package com.elementalmod.client.bending;

import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.entity.InkSlideEntity;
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

/** Draws Ink Slide: the stroke that runs ahead of the rider, bends with them and stays in the air behind. Leans the body too. */
public final class InkSlideEffect {
	/** So long the stroke stays, and the last part of that it falls apart. */
	private static final int STAY_TICKS = 64;
	private static final float FADE_TICKS = 22.0f;
	/** How far the brush is ahead of the feet, in ticks of the ride. */
	private static final double AHEAD_TICKS = 3.2;
	private static final double HALF_WIDTH = 0.4;
	private static final float MOST_ROLL = 38.0f;

	private static final Map<InkSlideEntity, Ride> RIDES = new HashMap<>();
	/** Strokes whose ride is over. */
	private static final List<Ride> LEFT = new ArrayList<>();

	private InkSlideEffect() {
	}

	static void reset() {
		RIDES.clear();
		LEFT.clear();
	}

	public static boolean isSliding(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof InkSlideEntity;
	}

	static void tick(Minecraft client) {
		if (client.player.getVehicle() instanceof InkSlideEntity slide) {
			slide.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping);
		}
		for (InkSlideEntity slide : InkEffects.all(InkSlideEntity.class)) {
			RIDES.computeIfAbsent(slide, Ride::new).tick();
		}
		LEFT.forEach(Ride::age);
		LEFT.removeIf(ride -> ride.marks.isEmpty());
	}

	public static void onRemoved(InkSlideEntity slide) {
		Ride ride = RIDES.remove(slide);
		if (ride != null) {
			LEFT.add(ride);
			InkDrops.burst(slide.position(), 20, 0.2, 0.07f, InkBrush.INK);
		}
	}

	static void draw(InkBrush brush, float partialTick) {
		RIDES.values().forEach(ride -> ride.draw(brush, partialTick, true));
		LEFT.forEach(ride -> ride.draw(brush, partialTick, false));
	}

	/** The rider leans into the turns, and forward when it goes down. */
	public static void turnBody(Entity rider, PoseStack pose, float bodyYaw, float partialTick) {
		Ride ride = rideOf(rider);
		if (ride != null) {
			pose.mulPose(Axis.YP.rotationDegrees(Mth.wrapDegrees(bodyYaw - Mth.rotLerp(partialTick, ride.oldHeading, ride.heading))));
			pose.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, ride.oldRoll, ride.roll)));
			pose.mulPose(Axis.XP.rotationDegrees(0.6f * Mth.lerp(partialTick, ride.oldPitch, ride.pitch)));
		}
	}

	/** How much wider the view gets at speed. */
	public static float fieldOfView(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? 1.0f : 1.0f + 0.2f * ride.speed;
	}

	@Nullable
	private static Ride rideOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof InkSlideEntity slide
				&& !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? RIDES.get(slide) : null;
	}

	/** One place of the stroke, which way its upper side faces there, and how long the stroke is up to it. */
	private record Mark(Vec3 place, Vec3 up, int born, boolean thin, double far) {
	}

	private static final class Ride {
		private final InkSlideEntity slide;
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

		private Ride(InkSlideEntity slide) {
			this.slide = slide;
			heading = slide.getYRot();
			oldHeading = heading;
		}

		private void age() {
			age++;
			marks.removeIf(mark -> age - mark.born > STAY_TICKS);
			for (Mark mark : marks) {
				if (age - mark.born > STAY_TICKS - FADE_TICKS && Math.random() < 0.07) {
					InkDrops.drip(mark.place.add(InkDrops.spread(0.3), 0.0, InkDrops.spread(0.3)), 0.06f);
				}
			}
		}

		private void tick() {
			age();
			oldHeading = heading;
			oldRoll = roll;
			oldPitch = pitch;
			Vec3 motion = slide.motion();
			speed = Mth.lerp(0.2f, speed, Math.min(1.0f, (float) (motion.length() / InkSlideEntity.FASTEST)));
			Entity rider = slide.getFirstPassenger();
			float goal = motion.horizontalDistance() > 0.1 ? (float) (Mth.atan2(-motion.x, motion.z) * Mth.RAD_TO_DEG) : rider == null ? heading : rider.getYRot();
			float turn = Mth.wrapDegrees(goal - heading);
			heading += turn * 0.45f;
			roll = Mth.lerp(0.25f, roll, Mth.clamp(turn * 3.2f, -MOST_ROLL, MOST_ROLL) * Math.min(1.0f, 1.5f * speed));
			pitch = Mth.lerp(0.3f, pitch, (float) (Mth.atan2(motion.y, Math.max(0.2, motion.horizontalDistance())) * Mth.RAD_TO_DEG));
			Vec3 place = slide.position().add(0.0, -0.1, 0.0);
			marks.add(new Mark(place, up(1.0f), age, slide.isThin(), marks.isEmpty() ? 0.0 : marks.getLast().far + place.distanceTo(marks.getLast().place)));
			if (speed > 0.4f) {
				InkDrops.drop(slide.position().add(motion.scale(2.0)).add(InkDrops.spread(0.4), 0.0, InkDrops.spread(0.4)), motion.scale(0.3).add(InkDrops.spread(0.06), 0.05, InkDrops.spread(0.06)), 0.05f, InkBrush.INK);
			}
		}

		private Vec3 up(float partialTick) {
			Lean frame = new Lean(Mth.rotLerp(partialTick, oldHeading, heading), Mth.lerp(partialTick, oldPitch, pitch), Mth.lerp(partialTick, oldRoll, roll));
			return frame.up();
		}

		private void draw(InkBrush brush, float partialTick, boolean rides) {
			List<Vec3> way = new ArrayList<>();
			List<Vec3> ups = new ArrayList<>();
			List<Double> widths = new ArrayList<>();
			List<Float> solid = new ArrayList<>();
			for (Mark mark : marks) {
				float old = age - mark.born + partialTick;
				float left = Mth.clamp((STAY_TICKS - old) / FADE_TICKS, 0.0f, 1.0f);
				way.add(mark.place);
				ups.add(mark.up);
				widths.add((mark.thin ? 0.5 : 1.0) * HALF_WIDTH * (0.45 + 0.55 * left) * (0.92 + 0.08 * Math.sin(mark.born * 0.7)));
				solid.add(left);
			}
			if (rides && !way.isEmpty()) {
				// What was marked last is where the rider will be at the end of this tick.
				way.removeLast();
				ups.removeLast();
				widths.removeLast();
				solid.removeLast();
				Vec3 now = slide.getPosition(partialTick).add(0.0, -0.1, 0.0);
				Vec3 motion = slide.motion();
				Vec3 up = up(partialTick);
				for (int i = 0; i <= 6; i++) {
					double share = i / 6.0;
					way.add(now.add(motion.scale(AHEAD_TICKS * share)).add(up.scale(0.5 * share * share)));
					ups.add(up);
					widths.add((slide.isThin() ? 0.6 : 1.0) * HALF_WIDTH * (1.0 - 0.9 * share * share));
					solid.add(1.0f);
				}
			}
			if (way.size() < 3) {
				return;
			}
			int count = way.size();
			double[] far = new double[count];
			far[0] = marks.getFirst().far;
			for (int i = 1; i < count; i++) {
				far[i] = far[i - 1] + way.get(i).distanceTo(way.get(i - 1));
			}
			Vec3[] places = way.toArray(Vec3[]::new);
			Vec3[] normals = ups.toArray(Vec3[]::new);
			double[] half = new double[count];
			double[] edge = new double[count];
			float[] wet = new float[count];
			float[] dry = new float[count];
			float[] shine = new float[count];
			float[] hairs = new float[count];
			for (int i = 0; i < count; i++) {
				float left = solid.get(i);
				half[i] = widths.get(i);
				edge[i] = half[i] + 0.03 + 0.04 * brush.gloom();
				// The wet ink goes first, and what its hairs left behind stays a little longer.
				wet[i] = Mth.clamp(2.0f * left - 1.0f, 0.0f, 1.0f);
				dry[i] = Mth.clamp(2.0f * left, 0.0f, 1.0f);
				shine[i] = 0.8f * brush.gloom() * wet[i];
				hairs[i] = 0.45f * wet[i];
			}
			double width = 2.0 * HALF_WIDTH;
			brush.track(lifted(places, normals, -0.03), normals, edge, shine, far, width, InkBrush.PAPER, false, 0);
			brush.track(places, normals, half, dry, far, width, InkBrush.INK, true, 1);
			brush.track(lifted(places, normals, 0.008), normals, half, wet, far, width, InkBrush.INK, false, 2);
			brush.track(lifted(places, normals, 0.016), normals, half, hairs, far, width, InkBrush.GRAY, true, 3);
		}

		private static Vec3[] lifted(Vec3[] places, Vec3[] ups, double higher) {
			Vec3[] lifted = new Vec3[places.length];
			for (int i = 0; i < places.length; i++) {
				lifted[i] = places[i].add(ups[i].scale(higher));
			}
			return lifted;
		}
	}
	/** Which way is up for whoever leans. All in degrees. */
	private record Lean(float heading, float pitch, float roll) {
		private Vec3 up() {
			Vec3 flat = Vec3.directionFromRotation(0.0f, heading);
			Vec3 side = new Vec3(-flat.z, 0.0, flat.x);
			Vec3 up = side.cross(Vec3.directionFromRotation(-pitch, heading));
			double lean = roll * Mth.DEG_TO_RAD;
			return up.scale(Math.cos(lean)).add(side.scale(Math.sin(lean)));
		}
	}
}
