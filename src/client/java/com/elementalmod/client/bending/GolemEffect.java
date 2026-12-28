package com.elementalmod.client.bending;

import com.elementalmod.bending.Ground;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.GolemEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the Golem: short legs, a broad chest, arms that almost reach the ground and a small head with glowing
 * eyes between its shoulders. The surface of the ground still lies on its back and shoulders.
 */
public final class GolemEffect {
	/** All lengths are for a golem of size 1. */
	private static final float HIPS = 1.2f;
	private static final float HEIGHT = 3.5f;

	private static final Map<GolemEntity, Body> BODIES = new HashMap<>();

	private GolemEffect() {
	}

	public static void reset() {
		BODIES.clear();
	}

	static boolean isGrowing(Player player) {
		return BODIES.keySet().stream().anyMatch(golem -> player.getUUID().equals(golem.getOwnerUUID()) && golem.isHeld() && !golem.isRemoved());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof GolemEntity golem) {
				tick(client.level, golem, BODIES.computeIfAbsent(golem, Body::new));
			}
		}
	}

	private static void tick(ClientLevel level, GolemEntity golem, Body body) {
		body.oldScale = body.scale;
		body.scale += (golem.getScale() - body.scale) * 0.4f;
		float scale = body.scale;
		Vec3 foot = golem.position();
		if (golem.tickCount == 2) {
			Rubble.crater(golem.ground(), foot, 1.5, 0.8f, 70);
			Rubble.crater(golem.ground(), foot, 2.3, 0.5f, 56);
		}
		if (golem.tickCount < GolemEntity.RISE_TICKS || golem.isHeld()) {
			// It draws earth out of the ground as long as it grows.
			for (int i = 0; i < 2; i++) {
				Rubble.fling(golem.ground(), foot.add(Rubble.spread(1.5 * scale), 0.1, Rubble.spread(1.5 * scale)), new Vec3(Rubble.spread(0.05), 0.2 + 0.26 * Rubble.chance(), Rubble.spread(0.05)),
						0.16f + 0.24f * Rubble.chance());
			}
			Rubble.crumbs(level, golem.ground(), foot, 4, 1.3 * scale, 0.2);
			Rubble.dust(level, golem.ground(), foot.add(Rubble.spread(1.6 * scale), 0.2, Rubble.spread(1.6 * scale)), new Vec3(0.0, 0.05, 0.0));
		}
		// Every step throws up some dust.
		float step = golem.walkAnimation.position(1.0f) * 0.6f;
		if (golem.onGround() && golem.walkAnimation.speed() > 0.15f && Mth.floor(step / Mth.PI + 0.5f) != Mth.floor(body.step / Mth.PI + 0.5f)) {
			Rubble.crumbs(level, golem.ground(), foot, 12, 0.8 * scale, 0.12);
			for (int i = 0; i < 5; i++) {
				Rubble.dust(level, golem.ground(), foot.add(Rubble.spread(0.9 * scale), 0.15, Rubble.spread(0.9 * scale)), new Vec3(Rubble.spread(0.08), 0.03, Rubble.spread(0.08)));
			}
		}
		body.step = step;
		float blow = golem.blowTicks(0.0f);
		if (golem.blow() == GolemEntity.Blow.SLAM && blow >= GolemEntity.SLAM_HIT_TICK && body.blow < GolemEntity.SLAM_HIT_TICK) {
			Vec3 place = foot.add(Vec3.directionFromRotation(0.0f, golem.yBodyRot).scale(1.7 * scale));
			Rubble.burst(level, golem.ground(), place, 44, 0.9 * scale, 0.5, 0.46f * scale);
			Rubble.crater(golem.ground(), place, 1.8 * scale, 0.7f * scale, 50);
			Rubble.crater(golem.ground(), place, 3.2 * scale, 0.5f * scale, 38);
			for (int i = 0; i < 30; i++) {
				double angle = i * Mth.TWO_PI / 30.0;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				Rubble.dust(level, golem.ground(), place.add(out.scale(scale)).add(0.0, 0.2, 0.0), out.scale(0.34));
			}
		} else if (golem.blow() != GolemEntity.Blow.SLAM && blow >= GolemEntity.SWING_HIT_TICK && body.blow < GolemEntity.SWING_HIT_TICK) {
			Vec3 place = foot.add(Vec3.directionFromRotation(0.0f, golem.yBodyRot).scale(1.9 * scale)).add(0.0, 1.5 * scale, 0.0);
			Rubble.burst(level, golem.ground(), place, 9, 0.4 * scale, 0.28, 0.24f);
		}
		body.blow = blow;
		if (golem.hurtTime == golem.hurtDuration - 1 && golem.hurtTime > 0) {
			Rubble.burst(level, golem.ground(), foot.add(0.0, 1.9 * scale, 0.0), 6, 0.9 * scale, 0.2, 0.22f);
		}
	}

	public static void onRemoved(GolemEntity golem) {
		Body body = BODIES.remove(golem);
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || body == null) {
			return;
		}
		// It falls apart from top to bottom.
		for (int i = 0; i < 7; i++) {
			Rubble.burst(level, golem.ground(), golem.position().add(0.0, (0.3 + 0.45 * i) * body.scale, 0.0), 9, 0.8 * body.scale, 0.14 + 0.02 * i, 0.62f * body.scale);
		}
		for (int i = 0; i < 24; i++) {
			Rubble.dust(level, golem.ground(), golem.position().add(Rubble.spread(1.3), 2.6 * Rubble.chance() * body.scale, Rubble.spread(1.3)), new Vec3(Rubble.spread(0.1), 0.02, Rubble.spread(0.1)));
		}
	}

	public static void draw(GolemEntity golem, EarthBlocks blocks, PoseStack pose, float partialTick) {
		Body body = BODIES.get(golem);
		float ticks = golem.tickCount + partialTick;
		float scale = body == null ? golem.getScale() : Mth.lerp(partialTick, body.oldScale, body.scale);
		float risen = golem.risen(partialTick);
		float up = BendingClip.smooth(risen * 1.1f);
		float swing = Mth.sin(golem.walkAnimation.position(partialTick) * 0.6f) * Math.min(1.0f, golem.walkAnimation.speed(partialTick) * 1.7f);
		float yaw = Mth.rotLerp(partialTick, golem.yBodyRotO, golem.yBodyRot);
		int seed = golem.getId() * 41;

		pose.scale(scale, scale, scale);
		pose.mulPose(Axis.YP.rotationDegrees(-yaw));
		pose.translate(0.0f, -HEIGHT * (1.0f - up) + 0.07f * Math.abs(swing), 0.0f);
		if (golem.hurtTime > 0) {
			pose.mulPose(Axis.ZP.rotationDegrees(3.0f * Mth.sin((golem.hurtTime - partialTick) * 1.6f)));
		}

		// While it climbs out, both arms come first and then press against the ground.
		float climbs = 1.0f - BendingClip.smooth((risen - 0.45f) / 0.55f);
		float lean = 4.0f + 16.0f * climbs * up + 1.2f * Mth.sin(ticks * 0.08f);
		float twist = 9.0f * swing;
		float[] arm = {Mth.lerp(climbs, -10.0f - 34.0f * swing, -150.0f), Mth.lerp(climbs, -10.0f + 34.0f * swing, -165.0f)};
		float[] elbow = {-24.0f, -24.0f};
		float[] out = {9.0f + 2.0f * Mth.sin(ticks * 0.08f), 9.0f + 2.0f * Mth.sin(ticks * 0.08f)};
		float crouch = 0.0f;
		float blow = golem.blowTicks(partialTick);
		if (blow >= 0.0f && golem.blow() == GolemEntity.Blow.SLAM) {
			float wind = BendingClip.smooth(blow / 7.0f);
			float hit = square((blow - 7.0f) / (GolemEntity.SLAM_HIT_TICK - 7.0f));
			float rest = BendingClip.smooth((blow - 15.0f) / (GolemEntity.SLAM_TICKS - 15.0f));
			lean = way(lean, -16.0f, 42.0f, wind, hit, rest);
			crouch = way(0.0f, 0.0f, 0.34f, wind, hit, rest);
			twist *= rest;
			for (int side = 0; side < 2; side++) {
				arm[side] = way(arm[side], -178.0f, -74.0f, wind, hit, rest);
				elbow[side] = way(elbow[side], -34.0f, -4.0f, wind, hit, rest);
				out[side] = way(out[side], -4.0f, -7.0f, wind, hit, rest);
			}
		} else if (blow >= 0.0f) {
			int fist = golem.blow() == GolemEntity.Blow.RIGHT ? 0 : 1;
			int turn = fist == 0 ? 1 : -1;
			float wind = BendingClip.smooth(blow / 4.5f);
			float hit = square((blow - 4.5f) / (GolemEntity.SWING_HIT_TICK - 4.5f));
			float rest = BendingClip.smooth((blow - 9.5f) / (GolemEntity.SWING_TICKS - 9.5f));
			lean = way(lean, -5.0f, 19.0f, wind, hit, rest);
			twist = way(twist, -34.0f * turn, 40.0f * turn, wind, hit, rest);
			arm[fist] = way(arm[fist], 38.0f, -98.0f, wind, hit, rest);
			elbow[fist] = way(elbow[fist], -92.0f, -5.0f, wind, hit, rest);
			out[fist] = way(out[fist], 34.0f, -8.0f, wind, hit, rest);
			arm[1 - fist] = way(arm[1 - fist], -52.0f, 24.0f, wind, hit, rest);
		}

		Painter paint = new Painter(golem, blocks, pose);
		drawLeg(paint, pose, -1, swing, crouch, seed + 100);
		drawLeg(paint, pose, 1, -swing, crouch, seed + 200);

		pose.translate(0.0f, HIPS - crouch, 0.0f);
		pose.mulPose(Axis.YP.rotationDegrees(twist));
		pose.mulPose(Axis.XP.rotationDegrees(lean));
		drawChest(paint, seed);
		for (int side = 0; side < 2; side++) {
			// Its right side is where x is below 0.
			int toSide = side == 0 ? -1 : 1;
			pose.pushPose();
			pose.translate(toSide * 1.0f, 1.24f, 0.0f);
			drawArm(paint, pose, toSide, arm[side], elbow[side], out[side], seed + 300 + side * 40);
			pose.popPose();
		}
		pose.translate(0.0f, 1.42f, 0.24f);
		pose.mulPose(Axis.XP.rotationDegrees(-lean * 0.75f + Mth.clamp(golem.getViewXRot(partialTick), -25.0f, 25.0f)));
		pose.mulPose(Axis.YP.rotationDegrees(Mth.clamp(Mth.wrapDegrees(yaw - golem.getViewYRot(partialTick)), -40.0f, 40.0f) - twist * 0.6f));
		drawHead(paint, blocks, ticks, risen, seed + 500);
	}

	/** From rest over the wind-up into the blow and back. */
	private static float way(float rest, float wind, float hit, float toWind, float toHit, float toRest) {
		return Mth.lerp(toRest, Mth.lerp(toHit, Mth.lerp(toWind, rest, wind), hit), rest);
	}

	private static float square(float share) {
		float clamped = Mth.clamp(share, 0.0f, 1.0f);
		return clamped * clamped;
	}

	private static void drawLeg(Painter paint, PoseStack pose, int side, float swing, float crouch, int seed) {
		pose.pushPose();
		pose.translate(side * 0.45f, HIPS - crouch, 0.0f);
		float bend = 100.0f * crouch;
		pose.mulPose(Axis.XP.rotationDegrees(-swing * 30.0f - bend * 0.5f));
		paint.rock(0.0f, -0.28f, 0.0f, 0.62f, 0.64f, 0.66f, 8.0f, seed);
		paint.rock(side * 0.2f, -0.22f, 0.12f, 0.36f, 0.42f, 0.4f, 24.0f, seed + 1);
		pose.translate(0.0f, -0.56f, 0.0f);
		// The knee only gives way backward.
		pose.mulPose(Axis.XP.rotationDegrees(Math.max(0.0f, swing) * 24.0f + bend));
		paint.rock(0.0f, -0.24f, 0.0f, 0.68f, 0.52f, 0.7f, 6.0f, seed + 2);
		paint.rock(0.0f, -0.5f, 0.1f, 0.82f, 0.28f, 1.0f, 3.0f, seed + 3);
		paint.rock(side * -0.18f, -0.5f, 0.52f, 0.34f, 0.26f, 0.3f, 14.0f, seed + 4);
		paint.rock(side * 0.18f, -0.5f, 0.5f, 0.34f, 0.24f, 0.3f, 14.0f, seed + 5);
		pose.popPose();
	}

	private static void drawChest(Painter paint, int seed) {
		paint.rock(0.0f, 0.12f, 0.0f, 1.12f, 0.6f, 0.78f, 4.0f, seed);
		paint.rock(0.0f, 0.82f, 0.02f, 1.24f, 1.0f, 1.0f, 3.0f, seed + 1);
		paint.rock(-0.56f, 0.88f, 0.04f, 0.68f, 0.84f, 0.92f, 9.0f, seed + 2);
		paint.rock(0.56f, 0.86f, 0.04f, 0.68f, 0.88f, 0.92f, 9.0f, seed + 3);
		// Two plates in front, like muscles.
		paint.rock(-0.36f, 0.94f, 0.46f, 0.62f, 0.52f, 0.28f, 8.0f, seed + 4);
		paint.rock(0.36f, 0.92f, 0.46f, 0.62f, 0.54f, 0.28f, 8.0f, seed + 5);
		paint.rock(-0.2f, 0.42f, 0.4f, 0.36f, 0.32f, 0.24f, 14.0f, seed + 6);
		paint.rock(0.22f, 0.4f, 0.4f, 0.38f, 0.32f, 0.24f, 14.0f, seed + 7);
		// The hump, with the ground on it.
		paint.turf(0.0f, 1.24f, -0.3f, 1.2f, 0.44f, 0.72f, 7.0f, seed + 8);
		paint.turf(-0.42f, 1.0f, -0.52f, 0.52f, 0.5f, 0.4f, 20.0f, seed + 9);
		paint.turf(0.4f, 1.04f, -0.5f, 0.5f, 0.46f, 0.42f, 20.0f, seed + 10);
	}

	private static void drawArm(Painter paint, PoseStack pose, int side, float turn, float elbow, float out, int seed) {
		pose.mulPose(Axis.ZP.rotationDegrees(side * out));
		pose.pushPose();
		// The shoulder goes along only a little.
		pose.mulPose(Axis.XP.rotationDegrees(turn * 0.2f));
		paint.rock(side * 0.08f, 0.0f, 0.0f, 0.84f, 0.74f, 0.88f, 8.0f, seed);
		paint.turf(side * 0.1f, 0.34f, 0.0f, 0.82f, 0.3f, 0.84f, 7.0f, seed + 1);
		pose.popPose();
		pose.mulPose(Axis.XP.rotationDegrees(turn));
		paint.rock(side * 0.08f, -0.52f, 0.0f, 0.5f, 0.72f, 0.54f, 6.0f, seed + 2);
		pose.translate(side * 0.08f, -0.86f, 0.0f);
		pose.mulPose(Axis.XP.rotationDegrees(elbow));
		paint.rock(0.0f, 0.0f, 0.0f, 0.48f, 0.42f, 0.5f, 22.0f, seed + 3);
		paint.rock(0.0f, -0.38f, 0.0f, 0.66f, 0.62f, 0.7f, 6.0f, seed + 4);
		paint.rock(side * 0.26f, -0.32f, 0.0f, 0.3f, 0.52f, 0.44f, 16.0f, seed + 5);
		// A fist with four knuckles.
		paint.rock(0.0f, -0.88f, 0.02f, 0.84f, 0.58f, 0.86f, 5.0f, seed + 6);
		for (int i = 0; i < 4; i++) {
			paint.rock(-0.3f + 0.2f * i, -1.1f, 0.2f, 0.21f, 0.28f, 0.46f, 10.0f, seed + 7 + i);
		}
	}

	private static void drawHead(Painter paint, EarthBlocks blocks, float ticks, float risen, int seed) {
		paint.rock(0.0f, 0.2f, 0.0f, 0.72f, 0.5f, 0.64f, 4.0f, seed);
		paint.turf(0.0f, 0.46f, -0.04f, 0.7f, 0.2f, 0.62f, 6.0f, seed + 1);
		// A heavy brow and a jaw that sticks out.
		paint.rock(0.0f, 0.36f, 0.3f, 0.8f, 0.17f, 0.24f, 3.0f, seed + 2);
		paint.rock(0.0f, 0.02f, 0.18f, 0.62f, 0.26f, 0.5f, 5.0f, seed + 3);
		if (risen > 0.6f && ticks % 90.0f > 4.0f) {
			blocks.bright();
			paint.eye(-0.18f, 0.22f, 0.325f);
			paint.eye(0.18f, 0.22f, 0.325f);
			blocks.dim(1.0f);
		}
	}

	private record Painter(GolemEntity golem, EarthBlocks blocks, PoseStack pose) {
		private void rock(float x, float y, float z, float width, float height, float depth, float turn, int seed) {
			box(WaterBlobs.random(seed, 9) < 0.16f ? golem.ground() : Ground.inside(golem.ground()), x, y, z, width, height, depth, turn, seed);
		}

		/** A piece with the surface of the ground on it. */
		private void turf(float x, float y, float z, float width, float height, float depth, float turn, int seed) {
			box(golem.ground(), x, y, z, width, height, depth, turn, seed);
		}

		private void eye(float x, float y, float z) {
			box(Blocks.SHROOMLIGHT.defaultBlockState(), x, y, z, 0.19f, 0.1f, 0.06f, 0.0f, 0);
		}

		private void box(BlockState state, float x, float y, float z, float width, float height, float depth, float turn, int seed) {
			pose.pushPose();
			pose.translate(x, y, z);
			pose.mulPose(Axis.YP.rotationDegrees(2.0f * turn * (WaterBlobs.random(seed, 5) - 0.5f)));
			pose.mulPose(Axis.XP.rotationDegrees(turn * (WaterBlobs.random(seed, 6) - 0.5f)));
			pose.mulPose(Axis.ZP.rotationDegrees(turn * (WaterBlobs.random(seed, 7) - 0.5f)));
			blocks.box(state, width, height, depth);
			pose.popPose();
		}
	}

	private static final class Body {
		private float scale;
		private float oldScale;
		private float step;
		private float blow = -1.0f;

		private Body(GolemEntity golem) {
			scale = golem.getScale();
			oldScale = scale;
		}
	}
}
