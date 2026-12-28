package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.entity.FireWhipEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws Fire Whip: a lash of flames whose tip lags behind the hand, and then a tight line with coils around whoever it caught. */
public final class FireWhipEffect {
	private static final int PUFFS = 96;
	private static final int POINTS = 28;
	private static final float UNROLL_TICKS = 3.5f;
	private static final float WRAP_TICKS = 2.0f;
	/** Shares of its length that lie around the target. */
	private static final float COILED = 0.4f;
	private static final float TURNS = 2.5f;
	/** The glow it leaves in the air behind it: how many and how many ticks apart. */
	private static final int ECHOES = 12;
	private static final float ECHO_TICKS = 0.2f;
	/** In how many directions it looks for walls. */
	private static final int SECTORS = 33;

	private static final Map<FireWhipEntity, Seen> WHIPS = new HashMap<>();

	private FireWhipEffect() {
	}

	public static void reset() {
		WHIPS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof FireWhipEntity whip) || whip.owner() == null) {
				continue;
			}
			double[] reach = reach(whip);
			Shape shape = Shape.of(whip, reach, 1.0f, client.gameRenderer.getMainCamera());
			Vec3[] points = new Vec3[POINTS];
			for (int i = 0; i < POINTS; i++) {
				points[i] = shape.at(i / (POINTS - 1.0f), 0.0f);
			}
			Seen last = WHIPS.put(whip, new Seen(points, reach));
			if (last == null) {
				continue;
			}
			Vec3[] before = last.points;
			for (int i = 0; i < 16; i++) {
				// More of them at the end, and none right before the eyes.
				int point = Math.min(POINTS - 1, 4 + (int) ((POINTS - 4) * Math.sqrt(Flames.chance())));
				Vec3 moved = points[point].subtract(before[point]);
				Flames.flame(points[point].subtract(moved.scale(Flames.chance())).add(Flames.spread3(0.12)), moved.scale(0.12).add(Flames.spread3(0.04)),
						0.1f + 0.12f * Flames.chance(), 6 + (int) (6 * Flames.chance()));
				if (i % 4 == 0) {
					Flames.spark(points[point], moved.scale(0.3).add(Flames.spread3(0.16)));
				}
			}
		}
	}

	/** How far it gets in each direction, from right to left, before it meets a wall or the ground. */
	private static double[] reach(FireWhipEntity whip) {
		double[] reach = new double[SECTORS];
		Vec3 origin = Shape.origin(whip.owner(), 1.0f);
		for (int i = 0; i < SECTORS; i++) {
			float angle = FireWhipEntity.WIDEST * (1.0f - 2.0f * i / (SECTORS - 1));
			Vec3 way = whip.ahead().scale(Mth.cos(angle)).add(whip.right().scale(Mth.sin(angle)));
			reach[i] = whip.level().clip(new ClipContext(origin, origin.add(way.scale(FireWhipEntity.RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, whip))
					.getLocation().distanceTo(origin) - 0.15;
		}
		return reach;
	}

	/** It falls apart into loose flames. */
	public static void onRemoved(FireWhipEntity whip) {
		Seen last = WHIPS.remove(whip);
		if (last == null || Minecraft.getInstance().level == null) {
			return;
		}
		Vec3[] points = last.points;
		for (int i = 3; i < POINTS; i++) {
			for (int k = 0; k < 2; k++) {
				Vec3 place = points[i].lerp(points[i - 1], Flames.chance());
				Flames.flame(place.add(Flames.spread3(0.1)), Flames.spread3(0.07).add(0.0, 0.02, 0.0), 0.13f + 0.12f * Flames.chance(), 8 + (int) (8 * Flames.chance()));
			}
		}
		LivingEntity target = whip.target();
		if (target != null) {
			Vec3 middle = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
			Flames.burst(Minecraft.getInstance().level, middle, 36, 1.7f);
			Flames.ring(middle, new Vec3(0.0, 1.0, 0.0), 1.8f, 16);
		} else {
			// The crack at the tip.
			Flames.burst(Minecraft.getInstance().level, points[POINTS - 1], 14, 0.9f);
		}
	}

	public static void render(WorldRenderContext context) {
		if (WHIPS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		WHIPS.forEach((whip, seen) -> {
			if (whip.owner() != null) {
				draw(fire, whip, Shape.of(whip, seen.reach, partialTick, context.camera()));
			}
		});
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void draw(FirePuffs fire, FireWhipEntity whip, Shape shape) {
		int seed = whip.getId() * 131;
		if (shape.wrapped < 1.0f) {
			for (int echo = ECHOES; echo > 0; echo--) {
				float age = echo / (float) ECHOES;
				fire.alpha((1.0f - 0.75f * age) * (1.0f - shape.wrapped));
				for (int i = 8; i < PUFFS / 3; i++) {
					float share = 3.0f * i / PUFFS;
					fire.puff(shape.at(share, echo * ECHO_TICKS), 0.23f * (1.0f - 0.45f * age), 0.6f - 0.42f * age, seed + 500 * echo + i);
				}
			}
		}
		int flicker = (int) (shape.ticks * 0.9f) * 17;
		fire.alpha(1.0f);
		for (int i = 0; i < PUFFS; i++) {
			float share = i / (PUFFS - 1.0f);
			// Thin at the grip, thickest a little further on, and a tapering end.
			float thick = share < 0.2f ? Mth.lerp(share / 0.2f, 0.06f, 0.16f) : Mth.lerp((share - 0.2f) / 0.8f, 0.16f, 0.09f);
			// Beats of heat run from the hand to the tip.
			float beat = Mth.sin(share * 26.0f - shape.ticks * 1.9f);
			fire.flame(shape.at(share, 0.0f), thick * (1.0f + 0.22f * beat), 0.65f + 0.12f * beat, seed + flicker + i);
		}
		if (shape.wrapped == 0.0f) {
			// The tip is the hottest.
			fire.flame(shape.at(1.0f, 0.0f), 0.24f, 0.95f, seed + flicker);
		}
	}

	/** Where a whip was at the last tick, for the flames it leaves behind, and how far it got. */
	private record Seen(Vec3[] points, double[] reach) {
	}

	/** How the whip lies in the air at one moment. */
	private record Shape(FireWhipEntity whip, double[] reach, float ticks, float partialTick, Vec3 hand, Vec3 origin, Vec3 ahead, Vec3 right, float wrapped) {
		static Shape of(FireWhipEntity whip, double[] reach, float partialTick, Camera camera) {
			LivingEntity owner = whip.owner();
			float ticks = whip.tickCount + partialTick;
			float wrapped = whip.target() == null ? 0.0f : BendingClip.smooth((ticks - FireWhipEntity.CATCH_TICK) / WRAP_TICKS);
			return new Shape(whip, reach, ticks, partialTick, hand(owner, camera, ticks, partialTick, wrapped), origin(owner, partialTick), whip.ahead(), whip.right(), wrapped);
		}

		private static Vec3 origin(LivingEntity owner, float partialTick) {
			return owner.getEyePosition(partialTick).add(0.0, -0.35, 0.0);
		}

		/** Where the right hand is in the clips fire_whip and fire_whip_yank. */
		private static Vec3 hand(LivingEntity owner, Camera camera, float ticks, float partialTick, float wrapped) {
			float angle = FireWhipEntity.angle(ticks, 0.0f);
			float pulled = wrapped * BendingClip.smooth((ticks - FireWhipEntity.YANK_TICK) / 1.5f);
			if (owner == camera.getEntity() && !camera.isDetached()) {
				// The arm on the screen is a little later, and the yank takes it out of sight.
				float seen = FireWhipEntity.angle(ticks - 1.2f, 0.0f);
				return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(0.9))
						.add(new Vec3(camera.getLeftVector()).scale(-Mth.lerp(wrapped, 0.1 + 0.6 * Mth.sin(seen), Mth.lerp(pulled, 0.1, 0.5))))
						.add(new Vec3(camera.getUpVector()).scale(-0.36 - 0.6 * pulled));
			}
			Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot));
			Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
			Vec3 swinging = right.scale(0.15 + 0.6 * Mth.sin(angle)).add(ahead.scale(0.15 + 0.55 * Mth.cos(angle))).add(0.0, 1.32, 0.0);
			Vec3 hauling = right.scale(Mth.lerp(pulled, 0.15, 0.5)).add(ahead.scale(Mth.lerp(pulled, 0.75, 0.05))).add(0.0, Mth.lerp(pulled, 1.3, 0.95), 0.0);
			return owner.getPosition(partialTick).add(swinging.lerp(hauling, wrapped));
		}

		/** A point of the whip, as it was some ticks ago. */
		private Vec3 at(float share, float ago) {
			if (wrapped >= 1.0f) {
				return caught(share);
			}
			Vec3 free = swinging(share, ticks - ago);
			return wrapped <= 0.0f ? free : free.lerp(caught(share), wrapped);
		}

		private Vec3 swinging(float share, float when) {
			float angle = FireWhipEntity.angle(when, share);
			Vec3 way = ahead.scale(Mth.cos(angle)).add(right.scale(Mth.sin(angle)));
			double length = FireWhipEntity.RANGE * Mth.lerp(BendingClip.smooth(when / UNROLL_TICKS), 0.12f, 1.0f);
			Vec3 up = right.cross(ahead);
			double wave = 0.32 * share * Mth.sin(share * 9.0f - when * 0.9f);
			// It does not go through walls, and lies on the ground instead of in it.
			int sector = Mth.clamp(Math.round((1.0f - angle / FireWhipEntity.WIDEST) * 0.5f * (SECTORS - 1)), 0, SECTORS - 1);
			Vec3 place = origin.add(way.scale(Math.min(length * share, reach[sector]))).add(up.scale(wave));
			return hand.lerp(place, Math.min(1.0f, share * 4.0f));
		}

		private Vec3 caught(float share) {
			LivingEntity target = whip.target();
			if (target == null) {
				return swinging(share, ticks);
			}
			Vec3 feet = target.getPosition(partialTick);
			double around = target.getBbWidth() * 0.62 + 0.14;
			Vec3 toHand = hand.subtract(feet).multiply(1.0, 0.0, 1.0).normalize();
			if (share > 1.0f - COILED) {
				float coil = (share - 1.0f + COILED) / COILED;
				return feet.add(toHand.yRot(coil * TURNS * Mth.TWO_PI + ticks * 0.12f * coil).scale(around)).add(0.0, target.getBbHeight() * (0.68 - 0.36 * coil), 0.0);
			}
			float along = share / (1.0f - COILED);
			Vec3 end = feet.add(toHand.scale(around)).add(0.0, target.getBbHeight() * 0.68, 0.0);
			// It hangs in waves until the yank pulls it tight.
			float loose = 1.0f - 0.85f * BendingClip.smooth((ticks - FireWhipEntity.YANK_TICK + 1.0f) / 1.5f);
			double wave = 0.35 * loose * Mth.sin(along * Mth.PI) * Mth.sin(along * 11.0f - ticks * 1.1f);
			return hand.lerp(end, along).add(0.0, wave, 0.0);
		}
	}
}
