package com.elementalmod.client.bending;

import com.elementalmod.client.mixin.QuadrupedModelAccessor;
import com.elementalmod.client.render.SwellingBody;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.BalloonEntity;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Makes somebody look like a balloon: the belly swells with every pump and pushes the arms and legs aside.
 * When the air rushes out they tumble through the air ahead of a jet of puffs and shrink back.
 */
public final class BalloonEffect {
	/** Ticks that a blast of air takes from the hands to the target. */
	private static final float BLAST_TICKS = 4.0f;
	private static final int BLAST_PUFFS = 14;
	private static final int WHISTLE_INTERVAL_TICKS = 5;

	/** Everybody who is swollen, even while they shrink after the balloon is gone. */
	private static final Map<LivingEntity, Swelling> SWELLINGS = new HashMap<>();
	/** The parts of the model that is being drawn, as they were before. */
	private static final List<Before> CHANGED = new ArrayList<>();

	private BalloonEffect() {
	}

	public static void reset() {
		SWELLINGS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof BalloonEntity balloon && balloon.target() != null) {
				SWELLINGS.computeIfAbsent(balloon.target(), Swelling::new).balloon = balloon;
			}
		}
		SWELLINGS.values().removeIf(swelling -> !swelling.tick(client));
	}

	public static void onRemoved(BalloonEntity balloon) {
		LivingEntity target = balloon.target();
		if (target == null || Minecraft.getInstance().level == null) {
			return;
		}
		Vec3 up = new Vec3(0.0, 1.0, 0.0);
		if (balloon.isPricked()) {
			WindFlecks.burst(Minecraft.getInstance().level, target.position().add(0.0, 0.15, 0.0), up, 36, 0.36, 3.4f);
		} else {
			WindFlecks.burst(Minecraft.getInstance().level, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), up, 12, 0.12, 1.5f);
		}
	}

	/** Runs after the game has turned the body, while up still is up. */
	public static void turnBody(LivingEntity entity, PoseStack pose, float partialTick) {
		Swelling swelling = SWELLINGS.get(entity);
		if (swelling == null) {
			return;
		}
		float middle = entity.getBbHeight() * 0.5f;
		float size = Mth.lerp(partialTick, swelling.oldSize, swelling.size);
		float ticks = entity.tickCount + partialTick;
		float flown = swelling.flownTicks == 0 ? 0.0f : BendingClip.smooth((swelling.flownTicks - 1 + partialTick) / BalloonEntity.FLIGHT_TICKS);
		float rock = swelling.flownTicks == 0 ? 11.0f * size : 0.0f;
		pose.translate(0.0f, middle, 0.0f);
		// Whole turns, so the target comes out of it upright.
		pose.mulPose(Axis.XP.rotationDegrees(flown * 360.0f * 4.0f + rock * Mth.sin(ticks * 0.11f)));
		pose.mulPose(Axis.ZP.rotationDegrees(flown * 360.0f * 2.0f + rock * Mth.sin(ticks * 0.14f + 1.0f)));
		float wide = 1.0f + 0.1f * size;
		pose.scale(wide, wide, wide);
		pose.translate(0.0f, -middle, 0.0f);
	}

	/** Blows up the model right before it is drawn. Models are shared, so deflate has to follow. */
	public static void inflate(LivingEntity entity, EntityModel<?> model, PoseStack pose, float partialTick) {
		Swelling swelling = SWELLINGS.get(entity);
		if (swelling == null) {
			return;
		}
		float size = Mth.lerp(partialTick, swelling.oldSize, swelling.size);
		if (model instanceof HumanoidModel<?> human) {
			swell(human.body, size, 9.0f, 5.0f, 12.0f);
			raise(human.head, size);
			raise(human.hat, size);
			spread(human.rightArm, human.leftArm, size, 3.6f, 1.2f);
			spread(human.rightLeg, human.leftLeg, size, 1.6f, 0.4f);
			if (human instanceof PlayerModel<?> player) {
				copy(player.jacket, player.body);
				copy(player.rightSleeve, player.rightArm);
				copy(player.leftSleeve, player.leftArm);
				copy(player.rightPants, player.rightLeg);
				copy(player.leftPants, player.leftLeg);
			}
		} else if (model instanceof QuadrupedModel<?> && !(model instanceof SheepModel<?>)) {
			QuadrupedModelAccessor animal = (QuadrupedModelAccessor) model;
			// Its body lies on its belly, so tall is its length here.
			swell(animal.elementalmod$body(), size, 8.0f, 3.0f, 8.0f);
			spread(animal.elementalmod$rightHindLeg(), animal.elementalmod$leftHindLeg(), size, 2.0f, 0.55f);
			spread(animal.elementalmod$rightFrontLeg(), animal.elementalmod$leftFrontLeg(), size, 2.0f, 0.55f);
		} else if (model instanceof HierarchicalModel<?> other && other.getAnyDescendantWithName("body").isPresent()
				&& other.getAnyDescendantWithName("right_leg").isPresent() && other.getAnyDescendantWithName("left_leg").isPresent()) {
			swell(other.getAnyDescendantWithName("body").get(), size, 9.0f, 5.0f, 10.0f);
			// The long robe of villagers.
			other.getAnyDescendantWithName("jacket").ifPresent(robe -> swell(robe, size, 9.5f, 0.0f, 11.0f));
			other.getAnyDescendantWithName("head").ifPresent(head -> raise(head, size));
			spread(other.getAnyDescendantWithName("right_leg").get(), other.getAnyDescendantWithName("left_leg").get(), size, 1.6f, 0.4f);
			// Villagers have both arms folded in one piece.
			other.getAnyDescendantWithName("arms").ifPresent(arms -> {
				remember(arms);
				arms.z -= 5.0f * size;
			});
			if (other.getAnyDescendantWithName("right_arm").isPresent() && other.getAnyDescendantWithName("left_arm").isPresent()) {
				spread(other.getAnyDescendantWithName("right_arm").get(), other.getAnyDescendantWithName("left_arm").get(), size, 3.6f, 1.2f);
			}
		} else {
			// Whatever has no belly to blow up swells as a whole, around its middle.
			float middle = 1.501f - entity.getBbHeight() * 0.5f;
			pose.translate(0.0f, middle, 0.0f);
			pose.scale(1.0f + 0.6f * size, 1.0f + 0.35f * size, 1.0f + 0.5f * size);
			pose.translate(0.0f, -middle, 0.0f);
		}
	}

	public static void deflate() {
		CHANGED.forEach(Before::restore);
		CHANGED.clear();
	}

	private static void remember(ModelPart part) {
		CHANGED.add(new Before(part, part.x, part.y, part.z, part.xRot, part.yRot, part.zRot));
	}

	private static void swell(ModelPart part, float size, float wide, float tall, float deep) {
		remember(part);
		SwellingBody.set(part, size < 0.02f ? null : new SwellingBody.Swell(size, wide, tall, deep));
	}

	private static void raise(ModelPart head, float size) {
		remember(head);
		head.y -= 1.8f * size;
	}

	/** Moves two limbs apart and lifts them to the sides. */
	private static void spread(ModelPart right, ModelPart left, float size, float apart, float lift) {
		remember(right);
		remember(left);
		right.x -= apart * size;
		left.x += apart * size;
		right.zRot += lift * size;
		left.zRot -= lift * size;
	}

	private static void copy(ModelPart clothing, ModelPart limb) {
		remember(clothing);
		clothing.copyFrom(limb);
	}

	public static void render(WorldRenderContext context) {
		if (SWELLINGS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		for (Swelling swelling : SWELLINGS.values()) {
			BalloonEntity balloon = swelling.balloon;
			if (!balloon.isRemoved() && !balloon.isPricked() && balloon.owner() != null) {
				drawBlasts(buffers, swelling, context.camera(), balloon.tickCount + partialTick, partialTick);
			}
		}
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	/** One blast of air for each pump, from the hands into the target, with a tail behind it. */
	private static void drawBlasts(MultiBufferSource buffers, Swelling swelling, Camera camera, float ticks, float partialTick) {
		LivingEntity target = swelling.target;
		Vec3 body = target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.5, 0.0);
		Vec3 hands = hands(swelling.balloon.owner(), camera, partialTick);
		WindPuffs wind = WindPuffs.at(buffers, body);
		for (int pump = 0; pump < BalloonEntity.PUMPS; pump++) {
			float share = (ticks - BalloonEntity.FIRST_PUMP - pump * BalloonEntity.PUMP_INTERVAL) / BLAST_TICKS;
			if (share <= 0.0f || share >= 1.35f) {
				continue;
			}
			int seed = swelling.balloon.getId() * 97 + pump * 200;
			Vec3 head = hands.lerp(body, Math.min(1.0f, share));
			for (int i = 0; share < 1.0f && i < BLAST_PUFFS; i++) {
				wind.pale().alpha(1.0f).puff(head.add(WaterBlobs.onBall(i, BLAST_PUFFS).yRot(ticks * 0.8f).scale(0.3)), 0.24f, seed + i);
			}
			float from = Math.max(0.0f, share - 0.55f);
			wind.mixed().alpha(0.9f).strand(along -> {
				float angle = along * 14.0f - ticks * 1.2f;
				Vec3 side = body.subtract(hands).cross(new Vec3(0.0, 1.0, 0.0)).normalize();
				return hands.lerp(body, along).add(side.scale(0.16 * Mth.cos(angle))).add(0.0, 0.16 * Mth.sin(angle), 0.0);
			}, from, Math.min(1.0f, share), Mth.clamp((int) (hands.distanceTo(body) * 5.0), 12, 70), 0.14f, 0.0f, seed + 50);
		}
	}

	private static Vec3 hands(LivingEntity owner, Camera camera, float partialTick) {
		if (owner == Minecraft.getInstance().player && !camera.isDetached()) {
			return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(0.9)).add(new Vec3(camera.getUpVector()).scale(-0.35));
		}
		return owner.getEyePosition(partialTick).add(owner.getViewVector(partialTick).scale(0.8)).add(0.0, -0.4, 0.0);
	}

	private static final class Swelling {
		private final LivingEntity target;
		private BalloonEntity balloon;
		/** 1 when it is full. Swings a little past it, like rubber. */
		private float size;
		private float oldSize;
		private float growth;
		private int flownTicks;

		private Swelling(LivingEntity target) {
			this.target = target;
		}

		/** Returns false when the target looks normal again. */
		private boolean tick(Minecraft client) {
			oldSize = size;
			boolean there = !balloon.isRemoved();
			float full = 0.0f;
			if (there && !balloon.isPricked()) {
				flownTicks = 0;
				int arrived = Mth.floor((balloon.tickCount - BalloonEntity.FIRST_PUMP - BLAST_TICKS) / BalloonEntity.PUMP_INTERVAL) + 1;
				full = Mth.clamp(arrived, 0, BalloonEntity.PUMPS) / (float) BalloonEntity.PUMPS;
				if (balloon.tickCount > BalloonEntity.INFLATE_TICKS && balloon.tickCount % 4 == 0) {
					// A little air under them keeps them up.
					WindFlecks.puff(target.position().add(WindFlecks.spread(0.9), -0.1, WindFlecks.spread(0.9)), new Vec3(0.0, -0.05, 0.0), 0.12f);
				}
			} else if (there) {
				flownTicks = Math.min(flownTicks + 1, BalloonEntity.FLIGHT_TICKS + 1);
				// It sputters on the way out.
				full = (1.0f - flownTicks / (float) BalloonEntity.FLIGHT_TICKS) * (0.9f + 0.25f * Mth.sin(flownTicks * 2.1f));
				if (flownTicks <= BalloonEntity.FLIGHT_TICKS) {
					jet(client);
				}
			} else {
				flownTicks = 0;
			}
			growth = (growth + (full - size) * 0.4f) * 0.62f;
			size = Math.max(0.0f, size + growth);
			return !target.isRemoved() && (there || size > 0.01f || oldSize > 0.01f);
		}

		private void jet(Minecraft client) {
			Vec3 now = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
			Vec3 motion = target.position().subtract(target.xo, target.yo, target.zo);
			Vec3 way = motion.lengthSqr() < 1.0e-4 ? new Vec3(0.0, 1.0, 0.0) : motion.normalize();
			for (int i = 0; i < 7; i++) {
				Vec3 place = now.subtract(motion.scale(i / 7.0)).subtract(way.scale(0.5));
				WindFlecks.puff(place.add(WindFlecks.spread(0.35), WindFlecks.spread(0.35), WindFlecks.spread(0.35)),
						way.scale(-0.1).add(WindFlecks.spread(0.08), WindFlecks.spread(0.08), WindFlecks.spread(0.08)), 0.2f);
			}
			if (flownTicks % 3 == 1) {
				WindFlecks.ring(now.subtract(way.scale(0.6)), way, 0.9f, 7);
				client.level.addParticle(ParticleTypes.SMALL_GUST, now.x, now.y, now.z, 0.0, 0.0, 0.0);
			}
			if (flownTicks % WHISTLE_INTERVAL_TICKS == 1) {
				client.level.playLocalSound(now.x, now.y, now.z, ModSounds.BALLOON_FLY, SoundSource.PLAYERS, 0.8f,
						1.2f + 0.7f * flownTicks / BalloonEntity.FLIGHT_TICKS, false);
			}
		}
	}

	private record Before(ModelPart part, float x, float y, float z, float xRot, float yRot, float zRot) {
		private void restore() {
			part.setPos(x, y, z);
			part.setRotation(xRot, yRot, zRot);
			SwellingBody.set(part, null);
		}
	}
}
