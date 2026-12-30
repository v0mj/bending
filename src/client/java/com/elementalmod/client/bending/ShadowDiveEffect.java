package com.elementalmod.client.bending;

import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.ShadowDiveEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws who dives: a flat shadow with two eyes that races over the ground and up the walls. */
public final class ShadowDiveEffect {
	private static final int TRAIL_TICKS = 16;
	private static final double SIZE = 1.0;
	private static final double EYES_IN_DIVE = 0.55;
	private static final Map<ShadowDiveEntity, Dive> DIVES = new HashMap<>();

	private ShadowDiveEffect() {
	}

	static void reset() {
		DIVES.clear();
	}

	static void tick(Minecraft client) {
		if (client.player.getVehicle() instanceof ShadowDiveEntity dive) {
			dive.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping);
		}
		for (ShadowDiveEntity dive : ShadowEffects.all(ShadowDiveEntity.class)) {
			DIVES.computeIfAbsent(dive, Dive::new);
		}
		DIVES.values().removeIf(dive -> !dive.tick());
	}

	static void draw(PictureBrush brush, float partialTick) {
		DIVES.values().forEach(dive -> dive.draw(brush, partialTick));
	}

	/** Whoever sinks goes down into their own shadow. */
	public static void sinkBody(Entity entity, PoseStack pose, float partialTick) {
		if (entity.getVehicle() instanceof ShadowDiveEntity dive) {
			float share = Mth.clamp((dive.tickCount + partialTick) / ShadowDiveEntity.SINK_TICKS, 0.0f, 1.0f);
			pose.translate(0.0, -2.0 * share * share, 0.0);
		}
	}

	/** The eyes of a shadow are close to the ground. */
	public static float eyeHeight(Entity entity, float height) {
		return entity.getVehicle() instanceof ShadowDiveEntity ? height * (float) EYES_IN_DIVE : height;
	}

	public static float fieldOfView(Entity entity) {
		return entity.getVehicle() instanceof ShadowDiveEntity dive ? 1.0f + 0.16f * Math.min(1.0f, dive.tickCount / 8.0f) : 1.0f;
	}

	/** One place of the trail, and which way the ground faces there. */
	private record Mark(Vec3 place, Vec3 normal, int born) {
	}

	private static final class Dive {
		private final ShadowDiveEntity dive;
		private final List<Mark> marks = new ArrayList<>();
		private int age;
		private float heading;
		private float oldHeading;
		private Vec3 place;
		private Vec3 oldPlace;
		private Vec3 normal = new Vec3(0.0, 1.0, 0.0);

		private Dive(ShadowDiveEntity dive) {
			this.dive = dive;
			heading = dive.getYRot();
			oldHeading = heading;
			place = dive.position();
			oldPlace = place;
		}

		private boolean tick() {
			age++;
			marks.removeIf(mark -> age - mark.born > TRAIL_TICKS);
			if (dive.isRemoved()) {
				return !marks.isEmpty();
			}
			Vec3 motion = dive.motion();
			oldHeading = heading;
			oldPlace = place;
			if (motion.horizontalDistance() > 0.08) {
				heading += Mth.wrapDegrees((float) (Mth.atan2(-motion.x, motion.z) * Mth.RAD_TO_DEG) - heading) * 0.5f;
			} else if (dive.getFirstPassenger() != null) {
				heading += Mth.wrapDegrees(dive.getFirstPassenger().getYRot() - heading) * 0.4f;
			}
			Vec3 ahead = Vec3.directionFromRotation(0.0f, heading);
			boolean climbs = motion.y > 0.22 && motion.horizontalDistance() < 0.3;
			normal = climbs ? ahead.scale(-1.0) : new Vec3(0.0, 1.0, 0.0);
			ShadowDiveEntity.Surface below = climbs ? null : dive.surfaceBelow(dive.position());
			place = climbs ? dive.position().add(ahead.scale(0.26)).add(0.0, 0.9, 0.0)
					: new Vec3(dive.getX(), below != null && dive.getY() - below.y() < 0.7 ? below.y() + 0.05 : dive.getY() + 0.05, dive.getZ());
			marks.add(new Mark(place, normal, age));
			if (motion.length() > 0.15) {
				Motes.SHADE.add(place.add(Motes.spread(0.5), 0.1, Motes.spread(0.5)), motion.scale(0.25).add(0.0, 0.03, 0.0), 0.2, 14);
			}
			return true;
		}

		private void draw(PictureBrush brush, float partialTick) {
			float now = age + partialTick;
			for (int i = 1; i < marks.size(); i++) {
				Mark last = marks.get(i - 1);
				Mark mark = marks.get(i);
				if (last.place.distanceTo(mark.place) > 3.0) {
					continue;
				}
				float share = Mth.clamp(1.0f - (now - mark.born) / TRAIL_TICKS, 0.0f, 1.0f);
				float before = Mth.clamp(1.0f - (now - last.born) / TRAIL_TICKS, 0.0f, 1.0f);
				Vec3[] way = {last.place, mark.place};
				brush.glow();
				brush.ribbon(way, new double[] {0.95 * before, 0.95 * share}, index -> mark.normal, PictureBrush.LINE, 0.0f, 0.1f, ShadowEffects.VIOLET, 0.5f * before, 0.5f * share);
				brush.solid();
				brush.ribbon(way, new double[] {0.75 * before, 0.75 * share}, index -> mark.normal, PictureBrush.SMOKE, last.born * 0.06f, mark.born * 0.06f, ShadowEffects.DARK, before, share);
			}
			if (dive.isRemoved()) {
				return;
			}
			Vec3 middle = oldPlace.lerp(place, partialTick).add(normal.scale(0.03));
			Vec3 flat = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, oldHeading, heading));
			Vec3 ahead = normal.y > 0.5 ? flat : new Vec3(0.0, 1.0, 0.0);
			Vec3 side = ahead.cross(normal);
			float grown = PictureBrush.pop((now) / ShadowDiveEntity.SINK_TICKS);
			double wave = 0.05 * Math.sin(now * 0.8);
			double wide = SIZE * grown * (0.92 + wave);
			double long1 = SIZE * grown * (1.25 - wave);
			brush.glow();
			brush.plate(middle, side.scale(wide * 1.2), ahead.scale(long1 * 1.2), PictureBrush.POOL, ShadowEffects.VIOLET, 0.8f);
			brush.solid();
			brush.plate(middle.add(normal.scale(0.015)), side.scale(wide), ahead.scale(long1), PictureBrush.POOL, ShadowEffects.DARK, 1.0f);
			brush.glow();
			Vec3 face = middle.add(normal.scale(0.03)).add(ahead.scale(0.42 * long1));
			for (int hand = -1; hand <= 1; hand += 2) {
				Vec3 at = face.add(side.scale(0.27 * hand));
				brush.plate(at, side.scale(0.42), ahead.scale(0.42), PictureBrush.GLOW, ShadowEffects.VIOLET, 0.8f);
				brush.plate(at, side.scale(-0.2 * hand), ahead.scale(0.2), PictureBrush.EYE, 0xF4E4FF, 1.0f);
			}
		}
	}
}
