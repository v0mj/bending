package com.elementalmod.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws lightning out of straight, jagged bars. A new seed gives a bolt another way, so it has to change every other tick. */
public final class Bolts {
	private static final double SEGMENT = 0.8;
	private static final int MOST_SEGMENTS = 46;
	private static final int ARC_SEGMENTS = 5;

	private Bolts() {
	}

	/** A glow, a bright bar and a white core, all along the same corners. */
	public static void bolt(FirePuffs light, Vec3 from, Vec3 to, int seed, double width, double rough) {
		int count = segments(from, to);
		for (int layer = 0; layer < 3; layer++) {
			Vec3 last = from;
			light.alpha(layer == 0 ? 0.32f : 1.0f);
			double thick = width * (layer == 0 ? 3.2 : layer == 1 ? 1.3 : 0.55);
			for (int i = 1; i <= count; i++) {
				Vec3 next = corner(from, to, seed, rough, i, count);
				// A little longer on both ends, so the corners close.
				Vec3 over = next.subtract(last).normalize().scale(thick * 0.5);
				light.streak(last.subtract(over), next.add(over), thick, layer == 0 ? 0.3f : layer == 1 ? 0.6f : 0.99f);
				last = next;
			}
		}
		light.alpha(1.0f);
	}

	/** A bolt with thinner ones that leave it. */
	public static void forked(FirePuffs light, Vec3 from, Vec3 to, int seed, double width, double rough) {
		bolt(light, from, to, seed, width, rough);
		int branches = 1 + (int) (from.distanceTo(to) / 4.0);
		Vec3 way = to.subtract(from).normalize();
		for (int i = 0; i < branches; i++) {
			int own = seed + 600 + i;
			int count = segments(from, to);
			Vec3 root = corner(from, to, seed, rough, Mth.clamp(Math.round((0.15f + 0.65f * WaterBlobs.random(own, 1)) * count), 0, count), count);
			double length = Math.min(2.6, 0.22 * from.distanceTo(to)) * (0.6 + 0.8 * WaterBlobs.random(own, 2));
			bolt(light, root, root.add(way.add(jitter(own, 0.9)).normalize().scale(length)), own * 3, width * 0.42, 0.6 * rough);
		}
	}

	/** A short, thin one between two places that are close to each other. */
	public static void arc(FirePuffs light, Vec3 from, Vec3 to, int seed, double width, double rough) {
		Vec3 last = from;
		for (int i = 1; i <= ARC_SEGMENTS; i++) {
			Vec3 next = corner(from, to, seed, rough, i, ARC_SEGMENTS);
			light.streak(last, next, width * 1.7, 0.55f);
			light.streak(last, next, width * 0.7, 0.99f);
			last = next;
		}
	}

	private static int segments(Vec3 from, Vec3 to) {
		return Mth.clamp((int) Math.round(from.distanceTo(to) / SEGMENT), 3, MOST_SEGMENTS);
	}

	/** Close to its start it stays straight, or it would seem to begin beside the hand. */
	private static Vec3 corner(Vec3 from, Vec3 to, int seed, double rough, int index, int count) {
		Vec3 straight = from.lerp(to, index / (double) count);
		return index == 0 || index == count ? straight : straight.add(jitter(seed + index * 7, rough * Math.min(1.0, 0.3 * index)));
	}

	public static Vec3 jitter(int seed, double wide) {
		return new Vec3(WaterBlobs.random(seed, 11) - 0.5, WaterBlobs.random(seed, 12) - 0.5, WaterBlobs.random(seed, 13) - 0.5).scale(2.0 * wide);
	}

	public static boolean isOwnView(LivingEntity owner) {
		Minecraft client = Minecraft.getInstance();
		return owner == client.player && !client.gameRenderer.getMainCamera().isDetached() && client.getCameraEntity() == owner;
	}

	/** A place on or near a body, turned with it. Everything in blocks. */
	public static Vec3 beside(LivingEntity owner, double right, double up, double ahead, float partialTick) {
		Vec3 front = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot));
		return owner.getPosition(partialTick).add(front.scale(ahead)).add(new Vec3(-front.z, 0.0, front.x).scale(right)).add(0.0, up, 0.0);
	}

	/** A place in the own view of somebody, measured from their eyes. */
	public static Vec3 inView(LivingEntity owner, double right, double up, double ahead, float partialTick) {
		Vec3 look = owner.getViewVector(partialTick);
		Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
		return owner.getEyePosition(partialTick).add(look.scale(ahead)).add(side.scale(right)).add(side.cross(look).scale(up));
	}
}
