package com.elementalmod.client.bending;

import com.elementalmod.client.mixin.QuadrupedModelAccessor;
import com.elementalmod.client.render.BendableLimb;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.HeartstopEntity;
import com.elementalmod.entity.PuppetEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Poses whoever a blood bender holds: jerked up by the wrists as a puppet, or arched back around a heart that somebody clutches. */
public final class SeizedBodies {
	private static final float ELBOW = 4.0f;
	private static final float KNEE = 6.0f;
	private static final float FADE = 0.2f;
	/** A puppet moves in jerks, one every few ticks. */
	private static final float JERK_TICKS = 5.0f;

	private static final Map<LivingEntity, Grip> GRIPS = new HashMap<>();
	private static final List<Before> CHANGED = new ArrayList<>();

	private SeizedBodies() {
	}

	public static void reset() {
		GRIPS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		GRIPS.values().forEach(grip -> grip.held = false);
		for (Entity entity : client.level.entitiesForRendering()) {
			LivingEntity target = entity instanceof PuppetEntity puppet ? puppet.target() : entity instanceof HeartstopEntity heart ? heart.target() : null;
			if (target != null) {
				Grip grip = GRIPS.computeIfAbsent(target, one -> new Grip());
				grip.held = true;
				grip.holder = entity;
			}
		}
		GRIPS.forEach((target, grip) -> {
			grip.oldShare = grip.share;
			grip.share = Mth.clamp(grip.share + (grip.held ? FADE : -FADE), 0.0f, 1.0f);
		});
		GRIPS.entrySet().removeIf(entry -> entry.getKey().isRemoved() || !entry.getValue().held && entry.getValue().oldShare == 0.0f);
	}

	/** A steady value from -1 to 1 that stands still, and then snaps to the next one. */
	static float jerk(int seed, float ticks, int channel) {
		float steps = ticks / JERK_TICKS + channel * 0.37f;
		int step = Mth.floor(steps);
		float moved = BendingClip.smooth((steps - step) * 2.6f);
		return 2.0f * Mth.lerp(moved, WaterBlobs.random(seed + step, channel), WaterBlobs.random(seed + step + 1, channel)) - 1.0f;
	}

	/** Runs after the game has turned the body, while up still is up. */
	public static void turnBody(LivingEntity entity, PoseStack pose, float partialTick) {
		Grip grip = GRIPS.get(entity);
		if (grip == null) {
			return;
		}
		float share = grip.share(partialTick);
		float ticks = grip.holder.tickCount + partialTick;
		float middle = entity.getBbHeight() * 0.5f;
		pose.translate(0.0f, middle, 0.0f);
		if (grip.holder instanceof HeartstopEntity) {
			float beat = HeartstopEntity.beat(ticks);
			pose.mulPose(Axis.XP.rotationDegrees(share * (24.0f + 16.0f * beat)));
			pose.mulPose(Axis.ZP.rotationDegrees(share * 4.0f * Mth.sin(ticks * 0.21f)));
			float wide = 1.0f + 0.09f * beat * share;
			pose.scale(wide, wide, wide);
		} else {
			// Hangs a little to one side, then to the other. Four legs are pulled up at the front.
			pose.mulPose(Axis.ZP.rotationDegrees(share * 9.0f * jerk(entity.getId(), ticks, 1)));
			pose.mulPose(Axis.XP.rotationDegrees(share * (isTall(entity) ? 5.0f * jerk(entity.getId(), ticks, 2) : 26.0f + 8.0f * jerk(entity.getId(), ticks, 2))));
		}
		pose.translate(0.0f, -middle, 0.0f);
	}

	static boolean isTall(LivingEntity entity) {
		return entity.getBbHeight() > 1.4f * entity.getBbWidth();
	}

	/** Right before the body is drawn. Models are shared, so loosen has to follow. */
	public static void pose(LivingEntity entity, EntityModel<?> model, float partialTick) {
		Grip grip = GRIPS.get(entity);
		if (grip == null) {
			return;
		}
		float share = grip.share(partialTick);
		float ticks = grip.holder.tickCount + partialTick;
		boolean heart = grip.holder instanceof HeartstopEntity;
		float beat = heart ? HeartstopEntity.beat(ticks) : 0.0f;
		int seed = entity.getId();
		if (model instanceof HumanoidModel<?> human) {
			head(human.head, share, heart, beat, seed, ticks);
			head(human.hat, share, heart, beat, seed, ticks);
			arm(human.rightArm, 1.0f, share, heart, beat, seed, ticks, entity.getAttackAnim(partialTick));
			arm(human.leftArm, -1.0f, share, heart, beat, seed + 50, ticks, 0.0f);
			leg(human.rightLeg, 1.0f, share, heart, beat, seed + 100, ticks);
			leg(human.leftLeg, -1.0f, share, heart, beat, seed + 150, ticks);
			if (human instanceof PlayerModel<?> player) {
				copy(player.rightSleeve, player.rightArm);
				copy(player.leftSleeve, player.leftArm);
				copy(player.rightPants, player.rightLeg);
				copy(player.leftPants, player.leftLeg);
			}
		} else if (model instanceof QuadrupedModel<?>) {
			QuadrupedModelAccessor animal = (QuadrupedModelAccessor) model;
			dangle(animal.elementalmod$rightFrontLeg(), share, heart ? 0.9f : -0.9f, seed, ticks);
			dangle(animal.elementalmod$leftFrontLeg(), share, heart ? 0.7f : -0.7f, seed + 50, ticks);
			dangle(animal.elementalmod$rightHindLeg(), share, heart ? 0.7f : 0.3f, seed + 100, ticks);
			dangle(animal.elementalmod$leftHindLeg(), share, heart ? 0.9f : 0.2f, seed + 150, ticks);
		} else if (model instanceof HierarchicalModel<?> other) {
			other.getAnyDescendantWithName("head").ifPresent(head -> head(head, share, heart, beat, seed, ticks));
			other.getAnyDescendantWithName("right_leg").ifPresent(leg -> leg(leg, 1.0f, share, heart, beat, seed + 100, ticks));
			other.getAnyDescendantWithName("left_leg").ifPresent(leg -> leg(leg, -1.0f, share, heart, beat, seed + 150, ticks));
			// Villagers have both arms folded in one piece. They are pulled up ahead of the face.
			other.getAnyDescendantWithName("arms").ifPresent(arms -> dangle(arms, share, heart ? -0.2f : -1.7f, seed, ticks));
			other.getAnyDescendantWithName("right_arm").ifPresent(arm -> arm(arm, 1.0f, share, heart, beat, seed, ticks, entity.getAttackAnim(partialTick)));
			other.getAnyDescendantWithName("left_arm").ifPresent(arm -> arm(arm, -1.0f, share, heart, beat, seed + 50, ticks, 0.0f));
		}
	}

	public static void loosen() {
		CHANGED.forEach(Before::restore);
		CHANGED.clear();
	}

	private static void head(ModelPart head, float share, boolean heart, float beat, int seed, float ticks) {
		if (heart) {
			turn(head, share, -0.75f - 0.25f * beat, 0.0f, 0.12f * Mth.sin(ticks * 0.3f));
		} else {
			turn(head, share, 0.35f + 0.25f * jerk(seed, ticks, 3), 0.3f * jerk(seed, ticks, 4), 0.45f * jerk(seed, ticks, 5));
		}
	}

	/** The side is 1 for the right arm. As a puppet the elbow hangs below the wrist, on which the string pulls. */
	private static void arm(ModelPart arm, float side, float share, boolean heart, float beat, int seed, float ticks, float attack) {
		if (heart) {
			turn(arm, share, 0.55f + 0.35f * beat, 0.0f, side * (0.75f + 0.35f * beat));
			BendableLimb.set(arm, -0.5f * share * (1.0f - beat), ELBOW);
		} else if (attack > 0.0f) {
			// The string lets go for the blow, and the whole arm comes down.
			turn(arm, share, Mth.lerp(BendingClip.smooth(attack * 1.6f), -2.7f, -0.5f), 0.0f, side * 0.15f);
			BendableLimb.set(arm, -0.2f * share, ELBOW);
		} else {
			turn(arm, share, 0.15f * jerk(seed, ticks, 6), side * Mth.HALF_PI, side * (1.3f + 0.35f * jerk(seed, ticks, 7)));
			BendableLimb.set(arm, (-1.35f + 0.35f * jerk(seed, ticks, 8)) * share, ELBOW);
		}
	}

	private static void leg(ModelPart leg, float side, float share, boolean heart, float beat, int seed, float ticks) {
		if (heart) {
			turn(leg, share, 0.35f + 0.1f * side + 0.2f * beat, 0.0f, side * 0.1f);
			BendableLimb.set(leg, (0.7f - 0.4f * beat) * share, KNEE);
		} else {
			// They run on tiptoe, with loose knees.
			remember(leg);
			leg.xRot = Mth.lerp(share, leg.xRot, 0.7f * leg.xRot - 0.3f + 0.2f * jerk(seed, ticks, 9));
			leg.zRot += side * 0.1f * share;
			BendableLimb.set(leg, (0.6f + 0.35f * jerk(seed, ticks, 10)) * share, KNEE);
		}
	}

	private static void dangle(ModelPart part, float share, float pitch, int seed, float ticks) {
		turn(part, share, pitch + 0.3f * jerk(seed, ticks, 11), part.yRot, part.zRot);
	}

	private static void turn(ModelPart part, float share, float x, float y, float z) {
		remember(part);
		part.setRotation(Mth.lerp(share, part.xRot, x), Mth.lerp(share, part.yRot, y), Mth.lerp(share, part.zRot, z));
	}

	private static void copy(ModelPart clothing, ModelPart limb) {
		remember(clothing);
		clothing.copyFrom(limb);
	}

	private static void remember(ModelPart part) {
		CHANGED.add(new Before(part, part.x, part.y, part.z, part.xRot, part.yRot, part.zRot));
	}

	private static final class Grip {
		private Entity holder;
		private boolean held;
		private float share;
		private float oldShare;

		private float share(float partialTick) {
			return BendingClip.smooth(Mth.lerp(partialTick, oldShare, share));
		}
	}

	private record Before(ModelPart part, float x, float y, float z, float xRot, float yRot, float zRot) {
		private void restore() {
			part.setPos(x, y, z);
			part.setRotation(xRot, yRot, zRot);
			BendableLimb.set(part, 0.0f, ELBOW);
		}
	}
}
