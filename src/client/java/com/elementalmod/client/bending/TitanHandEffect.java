package com.elementalmod.client.bending;

import com.elementalmod.bending.Ground;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.TitanHandEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws Titan's Hand: an arm of rock with a palm, four fingers and a thumb. It breaks out of the ground open,
 * moves its fingers while it waits, spreads them as it draws back, and slaps down ahead on its target.
 */
public final class TitanHandEffect {
	/** All lengths are for a hand of size 1. A grown one is this much larger. */
	private static final float FULL_SCALE = 1.75f;
	private static final float ARM = 2.5f;
	private static final float ARM_THICK = 1.15f;
	private static final float PALM_WIDTH = 1.8f;
	private static final float PALM_HEIGHT = 1.45f;
	private static final float PALM_DEPTH = 0.78f;
	private static final float[] FINGER = {0.74f, 0.62f, 0.48f};
	/** How long each finger is, from the little one to the index finger. */
	private static final float[] FINGER_SHARE = {0.78f, 0.98f, 1.08f, 0.96f};
	private static final float HEIGHT = ARM + PALM_HEIGHT + 1.9f;

	/** When it has drawn back all the way, in ticks of a blow. */
	private static final float BACK_TICKS = 4.5f;
	private static final float BACK_LEAN = -26.0f;
	/** How far the fingers are closed as it falls, and how far they dig into the ground after the blow. */
	private static final float FALL_CURL = 0.2f;
	private static final float GRIP_CURL = 0.36f;

	private static final Map<TitanHandEntity, Blow> BLOWS = new HashMap<>();

	private TitanHandEffect() {
	}

	public static void reset() {
		BLOWS.clear();
	}

	public static boolean isGrowing(Player player) {
		return TitanHandEntity.of(player) != null;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof TitanHandEntity hand) {
				tick(client.level, hand, BLOWS.computeIfAbsent(hand, Blow::new));
			}
		}
	}

	private static void tick(ClientLevel level, TitanHandEntity hand, Blow blow) {
		float size = hand.size(1.0f);
		float scale = scale(size);
		float slam = hand.slamTicks(0.0f);
		if (slam >= 0.0f && slam < blow.ticks || blow.ticks < 0.0f && slam >= 0.0f) {
			// A new blow. It begins where the hand is now.
			blow.fromLean = blow.ticks < 0.0f ? 0.0f : blow.lean;
			blow.fromYaw = blow.ticks < 0.0f ? hand.facing() : blow.yaw;
			blow.fromArm = blow.ticks < 0.0f ? ARM * scale : blow.arm;
			blow.fromCurl = blow.ticks < 0.0f ? 0.1f : GRIP_CURL;
			Vec3 way = hand.aim().subtract(hand.position());
			double far = way.horizontalDistance();
			blow.yaw = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
			// The palm ends a bit above the ground.
			double high = way.y + 0.42 * scale;
			blow.lean = 90.0f - (float) (Mth.atan2(high, far) * Mth.RAD_TO_DEG);
			blow.arm = (float) Math.max(0.5 * scale, Math.sqrt(far * far + high * high) - 0.8 * scale);
		}
		blow.ticks = slam;
		if (hand.tickCount <= TitanHandEntity.RISE_TICKS && hand.tickCount % 3 == 1) {
			Rubble.burst(level, hand.ground(), hand.position(), 9, 0.9, 0.3, 0.34f);
		}
		if (hand.isHeld() && Rubble.chance() < 0.6f) {
			// It grows by what it draws out of the ground.
			Rubble.fling(hand.ground(), hand.position().add(Rubble.spread(1.3 * scale), 0.1, Rubble.spread(1.3 * scale)), new Vec3(0.0, 0.24 + 0.16 * Rubble.chance(), 0.0), 0.16f + 0.2f * Rubble.chance());
		}
		if (slam == TitanHandEntity.SLAM_TICKS) {
			double radius = TitanHandEntity.radius(size);
			Rubble.burst(level, hand.ground(), hand.aim(), 34 + Math.round(40 * size), 0.8 * scale, 0.4 + 0.12 * size, 0.36f + 0.2f * size);
			Rubble.crater(hand.ground(), hand.aim(), radius * 0.5, 0.62f + 0.3f * size, 50);
			Rubble.crater(hand.ground(), hand.aim(), radius * 0.88, 0.46f + 0.2f * size, 38);
			for (int i = 0; i < 26; i++) {
				double angle = i * Mth.TWO_PI / 26.0;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				Rubble.dust(level, hand.ground(), hand.aim().add(out.scale(0.8 * scale)).add(0.0, 0.2, 0.0), out.scale(0.28 + 0.12 * size));
			}
		}
	}

	public static void onRemoved(TitanHandEntity hand) {
		Blow blow = BLOWS.remove(hand);
		ClientLevel level = Minecraft.getInstance().level;
		if (level != null && (blow == null || blow.ticks < 0.0f)) {
			// Its owner is gone, so it falls apart.
			Rubble.burst(level, hand.ground(), hand.position().add(0.0, 2.0, 0.0), 26, 1.2, 0.2, 0.5f);
		}
	}

	private static float scale(float size) {
		return Mth.lerp(size, 1.0f, FULL_SCALE);
	}

	public static void draw(TitanHandEntity hand, EarthBlocks blocks, PoseStack pose, float partialTick) {
		float ticks = hand.tickCount + partialTick;
		float scale = scale(hand.size(partialTick));
		float risen = BendingClip.smooth(ticks / TitanHandEntity.RISE_TICKS);
		blocks.rim(hand.ground(), 0.95f * scale, 0.62f * scale, 9, risen, hand.getId());

		Blow blow = BLOWS.get(hand);
		float lean = 2.5f * Mth.sin(ticks * 0.09f);
		float yaw = hand.facing();
		float arm = ARM * scale;
		// While it breaks out the fingers claw upward, and then it opens.
		float curl = 0.1f + 0.5f * (1.0f - risen);
		float sunk = 1.0f - risen;
		boolean waits = blow == null || blow.ticks < 0.0f;
		if (!waits) {
			float slam = blow.ticks + partialTick;
			float back = BendingClip.smooth(slam / BACK_TICKS);
			float fall = Mth.clamp((slam - BACK_TICKS) / (TitanHandEntity.SLAM_TICKS - BACK_TICKS), 0.0f, 1.0f);
			fall *= fall;
			lean = Mth.lerp(fall, Mth.lerp(back, blow.fromLean, BACK_LEAN), blow.lean);
			yaw = Mth.rotLerp(back, blow.fromYaw, blow.yaw);
			arm = Mth.lerp(fall, Mth.lerp(back, blow.fromArm, ARM * scale), blow.arm);
			float over = slam - TitanHandEntity.SLAM_TICKS;
			curl = Mth.lerp(BendingClip.smooth(over / 3.0f), Mth.lerp(fall, Mth.lerp(back, blow.fromCurl, -0.12f), FALL_CURL), GRIP_CURL);
			if (over > 0.0f) {
				// The blow makes it bounce a little.
				lean -= 9.0f * (float) Math.exp(-0.45 * over) * Math.abs(Mth.sin(over * 1.1f));
				if (hand.isLast()) {
					sunk = BendingClip.smooth((over - TitanHandEntity.REST_TICKS) / TitanHandEntity.SINK_TICKS) * 0.42f;
				}
			}
		}
		pose.translate(0.0f, -HEIGHT * scale * sunk, 0.0f);
		pose.mulPose(Axis.YP.rotationDegrees(-yaw));
		pose.mulPose(Axis.XP.rotationDegrees(lean));
		drawArm(hand, blocks, pose, arm, scale);
		pose.translate(0.0f, arm, 0.0f);
		// The wrist holds back a little, so that the hand does not look like a stamp.
		if (waits) {
			pose.mulPose(Axis.XP.rotationDegrees(-6.0f + 4.0f * Mth.sin(ticks * 0.13f)));
			pose.mulPose(Axis.ZP.rotationDegrees(4.0f * Mth.sin(ticks * 0.07f)));
		}
		drawHand(hand, blocks, pose, scale, curl, waits ? ticks : 0.0f);
	}

	private static BlockState stone(TitanHandEntity hand, int seed) {
		return WaterBlobs.random(seed, 9) < 0.24f ? hand.ground() : Ground.inside(hand.ground());
	}

	/** Thick at the ground and thinner at the wrist. It reaches below the surface, so that no gap shows. */
	private static void drawArm(TitanHandEntity hand, EarthBlocks blocks, PoseStack pose, float arm, float scale) {
		int rows = Math.max(2, Math.round((arm + 0.8f * scale) / (0.72f * scale)));
		float tall = (arm + 0.8f * scale) / rows;
		for (int row = 0; row < rows; row++) {
			int seed = hand.getId() * 23 + row;
			float share = row / (float) (rows - 1);
			float thick = ARM_THICK * scale * (1.22f - 0.36f * share + 0.12f * WaterBlobs.random(seed, 1));
			pose.pushPose();
			pose.translate(0.08f * scale * (WaterBlobs.random(seed, 2) - 0.5f), (row + 0.5f) * tall - 0.8f * scale, 0.08f * scale * (WaterBlobs.random(seed, 3) - 0.5f));
			pose.mulPose(Axis.YP.rotationDegrees(26.0f * (WaterBlobs.random(seed, 4) - 0.5f)));
			blocks.box(stone(hand, seed), thick, tall * 1.08f, thick * 0.88f);
			pose.popPose();
			for (int lump = 0; lump < 3; lump++) {
				int own = seed * 5 + lump;
				double angle = (lump + WaterBlobs.random(own, 1)) * Mth.TWO_PI / 3.0;
				blocks.piece(stone(hand, own), Math.cos(angle) * thick * 0.46, (row + WaterBlobs.random(own, 2)) * tall - 0.8 * scale, Math.sin(angle) * thick * 0.4,
						scale * (0.34f + 0.2f * WaterBlobs.random(own, 3)), 30.0f, own);
			}
		}
	}

	/** The palm looks ahead, and the fingers close toward it. */
	private static void drawHand(TitanHandEntity hand, EarthBlocks blocks, PoseStack pose, float scale, float curl, float ticks) {
		float half = PALM_WIDTH / 2.0f * scale;
		for (int column = 0; column < 2; column++) {
			for (int row = 0; row < 2; row++) {
				int seed = hand.getId() * 29 + column * 2 + row;
				float width = half * (row == 0 ? 0.9f : 1.04f);
				pose.pushPose();
				pose.translate((column - 0.5f) * width, (row + 0.5f) * PALM_HEIGHT / 2.0f * scale, 0.05f * scale * (WaterBlobs.random(seed, 1) - 0.5f));
				pose.mulPose(Axis.YP.rotationDegrees((column == 0 ? 7.0f : -7.0f)));
				blocks.box(stone(hand, seed), width * 1.02f, PALM_HEIGHT / 2.0f * scale * 1.05f, PALM_DEPTH * scale * (0.94f + 0.14f * WaterBlobs.random(seed, 2)));
				pose.popPose();
			}
		}
		for (int finger = 0; finger < 4; finger++) {
			float place = (finger - 1.5f) / 4.0f;
			// They move one after another while the hand waits.
			float own = Mth.clamp(curl + (ticks > 0.0f ? 0.1f * Mth.sin(ticks * 0.16f + finger * 0.9f) : 0.0f), -0.15f, 1.0f);
			pose.pushPose();
			pose.translate(place * PALM_WIDTH * scale * 1.12f, PALM_HEIGHT * scale * (0.96f - 0.14f * place * place * 4.0f), 0.0f);
			pose.mulPose(Axis.ZP.rotationDegrees(-46.0f * place * (1.0f - own)));
			drawFinger(hand, blocks, pose, scale * FINGER_SHARE[finger], 0.44f * scale, own, 3, hand.getId() * 37 + finger * 4);
			pose.popPose();
		}
		// The thumb, on the side of the index finger. In a fist it lies across the fingers.
		pose.pushPose();
		pose.translate(half * 0.92f, PALM_HEIGHT * 0.26f * scale, 0.1f * scale);
		pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(curl, -58.0f, -8.0f)));
		pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(curl, -20.0f, -62.0f)));
		drawFinger(hand, blocks, pose, scale, 0.46f * scale, curl * 0.66f, 2, hand.getId() * 37 + 17);
		pose.popPose();
	}

	private static void drawFinger(TitanHandEntity hand, EarthBlocks blocks, PoseStack pose, float scale, float thick, float curl, int joints, int seed) {
		for (int joint = 0; joint < joints; joint++) {
			float length = FINGER[joint] * scale;
			float own = thick * (1.0f - 0.1f * joint);
			pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(curl, 9.0f, joint == 0 ? 82.0f : 92.0f)));
			pose.pushPose();
			pose.translate(0.0f, length * 0.5f, 0.0f);
			blocks.box(stone(hand, seed + joint), own, length * 1.1f, own);
			pose.popPose();
			// A knuckle.
			blocks.piece(stone(hand, seed * 3 + joint), 0.0, 0.0, -0.06 * scale, own * 1.08f, 12.0f, seed * 3 + joint);
			pose.translate(0.0f, length, 0.0f);
		}
	}

	private static final class Blow {
		/** Ticks since the present blow began, or less than 0 before the first one. */
		private float ticks = -1.0f;
		private float fromLean;
		private float fromYaw;
		private float fromArm;
		private float fromCurl;
		private float lean;
		private float yaw;
		private float arm;

		private Blow(TitanHandEntity hand) {
			yaw = hand.facing();
		}
	}
}
