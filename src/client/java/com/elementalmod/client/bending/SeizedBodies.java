package com.elementalmod.client.bending;

import com.elementalmod.client.mixin.QuadrupedModelAccessor;
import com.elementalmod.client.render.BendableLimb;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.EarwormEntity;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Poses whoever a blood bender holds: floating and limp as a puppet that is dragged by the chest, or arched back around a heart that somebody clutches. Whoever has an Earworm sways to it. */
public final class SeizedBodies {
	private static final float ELBOW = 4.0f;
	private static final float KNEE = 6.0f;
	private static final float FADE = 0.2f;
	/** A puppet hangs quite still, and then cramps for a moment. */
	private static final float CRAMP_TICKS = 27.0f;
	private static final float CRAMP_LENGTH = 5.0f;
	/** The speed at which a puppet lies fully in the pull, in blocks a tick. */
	private static final double FULL_DRAG = 0.34;
	/** How far apart the puffs of a thread around a limb are, in pixels. */
	private static final float THREAD_STEP = 0.75f;
	private static final float THREAD_RISE = 9.0f;
	private static final RandomSource FIRST_CUBE = RandomSource.create(0);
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
			LivingEntity target = entity instanceof PuppetEntity puppet ? puppet.target() : entity instanceof HeartstopEntity heart ? heart.target()
					: entity instanceof EarwormEntity tune && !tune.hasBurst() ? tune.target() : null;
			if (target != null) {
				Grip grip = GRIPS.computeIfAbsent(target, one -> new Grip());
				grip.held = true;
				grip.holder = entity;
			}
		}
		GRIPS.forEach((target, grip) -> {
			grip.oldShare = grip.share;
			grip.share = Mth.clamp(grip.share + (grip.held ? FADE : -FADE), 0.0f, 1.0f);
			Vec3 moved = target.position().subtract(target.xo, target.yo, target.zo);
			Vec3 ahead = Vec3.directionFromRotation(0.0f, target.yBodyRot);
			grip.oldDrag = grip.drag;
			grip.oldSway = grip.sway;
			grip.drag = Mth.lerp(0.28f, grip.drag, Mth.clamp((float) (moved.dot(ahead) / FULL_DRAG), -1.0f, 1.0f));
			grip.sway = Mth.lerp(0.28f, grip.sway, Mth.clamp((float) ((moved.z * ahead.x - moved.x * ahead.z) / FULL_DRAG), -1.0f, 1.0f));
		});
		GRIPS.entrySet().removeIf(entry -> entry.getKey().isRemoved() || !entry.getValue().held && entry.getValue().oldShare == 0.0f);
	}

	/** From 0 to 1 and back within a few ticks, while a cramp runs through a puppet. */
	private static float cramp(int seed, float ticks) {
		float at = (ticks + 11.0f * WaterBlobs.random(seed, 3)) % CRAMP_TICKS;
		return at > CRAMP_LENGTH ? 0.0f : Mth.sin(Mth.PI * Mth.sqrt(at / CRAMP_LENGTH));
	}

	/** Which way this cramp pulls something, from -1 to 1. */
	private static float cramped(int seed, float ticks, int channel) {
		int count = (int) ((ticks + 11.0f * WaterBlobs.random(seed, 3)) / CRAMP_TICKS);
		return cramp(seed, ticks) * (2.0f * WaterBlobs.random(seed + count, channel) - 1.0f);
	}

	/** 1 as the blood takes hold and tears the body up, then 0. */
	private static float seized(float ticks) {
		return 1.0f - BendingClip.smooth((ticks - 7.0f) / 8.0f);
	}

	/** From 0 over 1 back to 0: how far the whole body is thrown into a blow. */
	private static float thrown(float attack) {
		return attack < 0.5f ? BendingClip.smooth(attack / 0.5f) : 1.0f - BendingClip.smooth((attack - 0.5f) / 0.5f);
	}
	/** Runs after the game has turned the body, while up still is up. */
	public static void turnBody(LivingEntity entity, PoseStack pose, float partialTick) {
		Grip grip = GRIPS.get(entity);
		if (grip == null) {
			return;
		}
		float share = grip.share(partialTick);
		float ticks = grip.holder.tickCount + partialTick;
		if (grip.holder instanceof EarwormEntity) {
			// From the feet, once to each side in two notes, and down a little on each of them.
			pose.mulPose(Axis.ZP.rotationDegrees(share * (isTall(entity) ? 8.0f : 5.0f) * EarwormEffect.sway(ticks)));
			pose.scale(1.0f, 1.0f - 0.05f * share * EarwormEffect.beat(ticks), 1.0f);
			return;
		}
		float middle = entity.getBbHeight() * 0.5f;
		pose.translate(0.0f, middle, 0.0f);
		if (grip.holder instanceof HeartstopEntity) {
			float beat = HeartstopEntity.beat(ticks);
			pose.mulPose(Axis.XP.rotationDegrees(share * (24.0f + 16.0f * beat)));
			pose.mulPose(Axis.ZP.rotationDegrees(share * 4.0f * Mth.sin(ticks * 0.21f)));
			float wide = 1.0f + 0.09f * beat * share;
			pose.scale(wide, wide, wide);
		} else {
			// The pull is on the chest: standing it bends back a little, moving it goes first and all the rest trails.
			int seed = entity.getId();
			float drag = Mth.lerp(partialTick, grip.oldDrag, grip.drag);
			float sway = Mth.lerp(partialTick, grip.oldSway, grip.sway);
			float seized = seized(ticks);
			float still = 1.0f - Math.abs(drag);
			float pitch = 8.0f * still - 40.0f * drag + 24.0f * seized + 12.0f * cramped(seed, ticks, 1) - 26.0f * thrown(entity.getAttackAnim(partialTick));
			pose.translate(0.0f, 0.05f * Mth.sin(ticks * 0.13f) * share, 0.0f);
			pose.mulPose(Axis.ZP.rotationDegrees(share * (3.0f * Mth.sin(ticks * 0.09f) * still - 16.0f * sway + 13.0f * cramped(seed, ticks, 2))));
			pose.mulPose(Axis.XP.rotationDegrees(share * (isTall(entity) ? pitch : 16.0f + 0.5f * pitch)));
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
		Hang hang = new Hang(share, heart, grip.holder instanceof EarwormEntity, beat, seed, ticks, Mth.lerp(partialTick, grip.oldDrag, grip.drag), entity.getAttackAnim(partialTick));
		if (model instanceof HumanoidModel<?> human) {
			head(human.head, hang);
			head(human.hat, hang);
			arm(human.rightArm, 1.0f, hang);
			arm(human.leftArm, -1.0f, hang);
			leg(human.rightLeg, 1.0f, hang);
			leg(human.leftLeg, -1.0f, hang);
			if (human instanceof PlayerModel<?> player) {
				copy(player.rightSleeve, player.rightArm);
				copy(player.leftSleeve, player.leftArm);
				copy(player.rightPants, player.rightLeg);
				copy(player.leftPants, player.leftLeg);
			}
		} else if (model instanceof QuadrupedModel<?>) {
			QuadrupedModelAccessor animal = (QuadrupedModelAccessor) model;
			dangle(animal.elementalmod$rightFrontLeg(), heart ? 0.9f : -0.25f, hang);
			dangle(animal.elementalmod$leftFrontLeg(), heart ? 0.7f : -0.05f, hang);
			dangle(animal.elementalmod$rightHindLeg(), heart ? 0.7f : 0.35f, hang);
			dangle(animal.elementalmod$leftHindLeg(), heart ? 0.9f : 0.15f, hang);
		} else if (model instanceof HierarchicalModel<?> other) {
			other.getAnyDescendantWithName("head").ifPresent(head -> head(head, hang));
			other.getAnyDescendantWithName("right_leg").ifPresent(leg -> leg(leg, 1.0f, hang));
			other.getAnyDescendantWithName("left_leg").ifPresent(leg -> leg(leg, -1.0f, hang));
			// Villagers have both arms folded in one piece. They stay in front of the chest.
			other.getAnyDescendantWithName("arms").ifPresent(arms -> dangle(arms, heart ? -0.2f : -0.75f, hang));
			other.getAnyDescendantWithName("right_arm").ifPresent(arm -> arm(arm, 1.0f, hang));
			other.getAnyDescendantWithName("left_arm").ifPresent(arm -> arm(arm, -1.0f, hang));
		}
	}

	/** Finds where the threads of blood lie on the body of a puppet, on the limbs just as they are drawn. */
	public static void wind(LivingEntity entity, EntityModel<?> model, PoseStack pose, float partialTick) {
		Grip grip = GRIPS.get(entity);
		if (grip == null || !(grip.holder instanceof PuppetEntity)) {
			return;
		}
		Vec3 feet = entity.getPosition(partialTick).subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
		grip.threads.clear();
		grip.ends.clear();
		float ticks = grip.holder.tickCount + partialTick;
		if (model instanceof HumanoidModel<?> human) {
			// Nothing lies over the face, only an end leaves the back of the head.
			end(grip, pose, feet, human.head);
			thread(grip, pose, feet, human.body, false, ticks);
			thread(grip, pose, feet, human.rightArm, true, ticks);
			thread(grip, pose, feet, human.leftArm, true, ticks);
			thread(grip, pose, feet, human.rightLeg, false, ticks);
			thread(grip, pose, feet, human.leftLeg, false, ticks);
		} else if (model instanceof QuadrupedModel<?>) {
			QuadrupedModelAccessor animal = (QuadrupedModelAccessor) model;
			thread(grip, pose, feet, animal.elementalmod$body(), true, ticks);
			thread(grip, pose, feet, animal.elementalmod$rightFrontLeg(), true, ticks);
			thread(grip, pose, feet, animal.elementalmod$leftFrontLeg(), true, ticks);
			thread(grip, pose, feet, animal.elementalmod$rightHindLeg(), false, ticks);
			thread(grip, pose, feet, animal.elementalmod$leftHindLeg(), false, ticks);
		} else if (model instanceof HierarchicalModel<?> other) {
			for (String name : new String[] {"head", "body", "right_leg", "left_leg", "arms", "right_arm", "left_arm"}) {
				other.getAnyDescendantWithName(name).ifPresent(part -> thread(grip, pose, feet, part, !name.endsWith("leg"), ticks));
			}
		}
	}

	/** One thread, wound around a box from one end to the other. It creeps on slowly. */
	private static void thread(Grip grip, PoseStack pose, Vec3 feet, ModelPart part, boolean isPulled, float ticks) {
		if (part.isEmpty() || !part.visible) {
			return;
		}
		ModelPart.Cube box = part.getRandomCube(FIRST_CUBE);
		float halfX = (box.maxX - box.minX) / 2.0f + 0.4f;
		float halfZ = (box.maxZ - box.minZ) / 2.0f + 0.4f;
		float tall = box.maxY - box.minY;
		float turns = Math.max(1.0f, tall / THREAD_RISE);
		int puffs = Mth.clamp((int) (turns * 4.0f * (halfX + halfZ) / THREAD_STEP), 8, 70);
		pose.pushPose();
		part.translateAndRotate(pose);
		for (int i = 0; i <= puffs; i++) {
			float share = i / (float) puffs;
			float angle = share * turns * Mth.TWO_PI + ticks * 0.05f;
			float x = Mth.cos(angle);
			float z = Mth.sin(angle);
			// From a circle out to the sides of the box.
			float out = 1.0f / Math.max(Math.abs(x) / halfX, Math.abs(z) / halfZ);
			grip.threads.add(place(pose, part, (box.minX + box.maxX) / 2.0f + x * out, box.minY + tall * (0.08f + 0.84f * share), (box.minZ + box.maxZ) / 2.0f + z * out).subtract(feet));
		}
		pose.popPose();
		if (isPulled) {
			end(grip, pose, feet, part);
		}
	}

	private static void end(Grip grip, PoseStack pose, Vec3 feet, ModelPart part) {
		if (part.isEmpty() || !part.visible) {
			return;
		}
		ModelPart.Cube box = part.getRandomCube(FIRST_CUBE);
		pose.pushPose();
		part.translateAndRotate(pose);
		grip.ends.add(place(pose, part, (box.minX + box.maxX) / 2.0f, Mth.lerp(0.8f, box.minY, box.maxY), (box.minZ + box.maxZ) / 2.0f).subtract(feet));
		pose.popPose();
	}

	private static Vec3 place(PoseStack pose, ModelPart part, float x, float y, float z) {
		pose.pushPose();
		if (y > ELBOW) {
			BendableLimb.follow(part, pose);
		}
		Vector3f place = pose.last().pose().transformPosition(x / 16.0f, y / 16.0f, z / 16.0f, new Vector3f());
		pose.popPose();
		return new Vec3(place);
	}

	/** The threads on the body, measured from its feet. Empty as long as it was not drawn. */
	static List<Vec3> threads(LivingEntity entity) {
		Grip grip = GRIPS.get(entity);
		return grip == null ? List.of() : grip.threads;
	}

	/** Where threads leave the body toward whoever pulls on them. */
	static List<Vec3> ends(LivingEntity entity) {
		Grip grip = GRIPS.get(entity);
		return grip == null ? List.of() : grip.ends;
	}

	public static void loosen() {
		CHANGED.forEach(Before::restore);
		CHANGED.clear();
	}

	private static void head(ModelPart head, Hang hang) {
		if (hang.heart) {
			turn(head, hang.share, -0.75f - 0.25f * hang.beat, 0.0f, 0.12f * Mth.sin(hang.ticks * 0.3f));
			return;
		}
		if (hang.tune) {
			// The head goes along further than the body and nods on every note.
			turn(head, hang.share, -0.12f + 0.3f * EarwormEffect.beat(hang.ticks), 0.18f * EarwormEffect.sway(hang.ticks), 0.34f * EarwormEffect.sway(hang.ticks));
			return;
		}
		// The chin lies on the chest. When they are dragged, or torn up at first, the head falls back.
		float back = Math.max(Math.max(hang.drag, 0.0f), seized(hang.ticks));
		turn(head, hang.share, Mth.lerp(back, 0.6f, -0.75f) + 0.5f * hang.cramped(3), 0.6f * hang.cramped(4), 0.28f * (1.0f - back) + 0.7f * hang.cramped(5));
	}

	/** The side is 1 for the right arm. */
	private static void arm(ModelPart arm, float side, Hang hang) {
		if (hang.heart) {
			turn(arm, hang.share, 0.55f + 0.35f * hang.beat, 0.0f, side * (0.75f + 0.35f * hang.beat));
			BendableLimb.set(arm, -0.5f * hang.share * (1.0f - hang.beat), ELBOW);
			return;
		}
		if (hang.tune) {
			// Loose, and swinging a moment behind the body.
			float late = EarwormEffect.sway(hang.ticks - 2.0f);
			turn(arm, hang.share, -0.3f - 0.25f * side * late, 0.0f, side * 0.28f + 0.3f * late);
			BendableLimb.set(arm, -0.55f * hang.share, ELBOW);
			return;
		}
		if (hang.attack > 0.0f) {
			// Both arms are flung up and come down like clubs, the left one a moment later.
			float at = Math.max(0.0f, hang.attack - (side < 0.0f ? 0.08f : 0.0f));
			float pitch = at < 0.22f ? Mth.lerp(BendingClip.smooth(at / 0.22f), -0.4f, -2.9f) : Mth.lerp(BendingClip.smooth((at - 0.22f) / 0.28f), -2.9f, -0.45f);
			turn(arm, hang.share, pitch, 0.0f, side * 0.18f);
			BendableLimb.set(arm, -0.3f * hang.share, ELBOW);
			return;
		}
		int channel = side > 0.0f ? 6 : 8;
		float seized = seized(hang.ticks);
		float drag = Math.max(hang.drag, 0.0f);
		// They hang down without any strength, and stream back when the body is dragged.
		float pitch = Mth.lerp(drag, 0.12f, 0.85f + 0.12f * side) + 0.05f * Mth.sin(hang.ticks * 0.11f + side) + 0.8f * hang.cramped(channel);
		float out = 0.2f + 0.16f * drag + 1.1f * seized + 0.6f * Math.abs(hang.cramped(channel + 1));
		turn(arm, hang.share, Mth.lerp(seized, pitch, 0.5f), 0.0f, side * out);
		BendableLimb.set(arm, (-0.22f - 0.25f * (1.0f - drag) - 1.0f * Math.abs(hang.cramped(channel))) * hang.share, ELBOW);
	}

	private static void leg(ModelPart leg, float side, Hang hang) {
		if (hang.heart) {
			turn(leg, hang.share, 0.35f + 0.1f * side + 0.2f * hang.beat, 0.0f, side * 0.1f);
			BendableLimb.set(leg, (0.7f - 0.4f * hang.beat) * hang.share, KNEE);
			return;
		}
		if (hang.tune) {
			// The weight goes from one foot to the other.
			float free = Math.max(0.0f, -side * EarwormEffect.sway(hang.ticks));
			turn(leg, hang.share, -0.25f * free, 0.0f, side * 0.07f);
			BendableLimb.set(leg, 0.5f * free * hang.share, KNEE);
			return;
		}
		// No steps at all: they dangle close together, and trail behind.
		float drag = Math.max(hang.drag, 0.0f);
		turn(leg, hang.share, Mth.lerp(drag, 0.02f + 0.1f * side, 0.42f + 0.12f * side) + 0.05f * Mth.sin(hang.ticks * 0.1f + 1.5f * side) + 0.35f * hang.cramped(10 + (int) side),
				0.0f, side * 0.04f);
		BendableLimb.set(leg, (0.3f + 0.16f * side + 0.2f * drag) * hang.share, KNEE);
	}

	private static void dangle(ModelPart part, float pitch, Hang hang) {
		if (hang.tune) {
			turn(part, hang.share, part.xRot, part.yRot, part.zRot + 0.12f * EarwormEffect.sway(hang.ticks));
			return;
		}
		float trailing = hang.heart ? 0.0f : 0.5f * Math.max(hang.drag, 0.0f) + 0.4f * hang.cramped(11);
		turn(part, hang.share, pitch + trailing + 0.06f * Mth.sin(hang.ticks * 0.12f + 5.0f * pitch), part.yRot, part.zRot);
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
		/** How fast the body is moved ahead and to its right, 1 at full speed. */
		private float drag;
		private float oldDrag;
		private float sway;
		private float oldSway;
		private final List<Vec3> threads = new ArrayList<>();
		private final List<Vec3> ends = new ArrayList<>();

		private float share(float partialTick) {
			return BendingClip.smooth(Mth.lerp(partialTick, oldShare, share));
		}
	}

	/** What a held body does right now. */
	private record Hang(float share, boolean heart, boolean tune, float beat, int seed, float ticks, float drag, float attack) {
		private float cramped(int channel) {
			return SeizedBodies.cramped(seed, ticks, channel);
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
