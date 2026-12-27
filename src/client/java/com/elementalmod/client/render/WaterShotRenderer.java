package com.elementalmod.client.render;

import com.elementalmod.entity.WaterShotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A churning ball of puffs with a tail that thins out behind it. Both grow with the charge. */
public class WaterShotRenderer extends EntityRenderer<WaterShotEntity> {
	private static final int HEART_PUFFS = 14;
	private static final float HAND_TICKS = 4.0f;

	public WaterShotRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public void render(WaterShotEntity shot, float yaw, float partialTick, PoseStack poseStack,
			MultiBufferSource buffers, int light) {
		float charge = shot.charge();
		float age = shot.tickCount + partialTick;
		// It is drawn at its starting point until the end of its first tick.
		float flown = Math.max(0.0f, age - 1.0f);
		Vec3 center = shot.getPosition(partialTick).add(0.0, shot.getBbHeight() * 0.5, 0.0).add(fromHand(shot, flown));
		WaterBlobs water = WaterBlobs.at(buffers, center);
		float radius = Mth.lerp(charge, 0.2f, 0.62f) * Math.min(1.0f, 0.55f + flown * 0.12f);

		for (int i = 0; i < HEART_PUFFS; i++) {
			Vec3 offset = WaterBlobs.onBall(i, HEART_PUFFS).yRot(age * 0.3f).scale(0.42 * radius);
			water.blob(center.add(offset), radius * 0.55f, shot.getId() + i + 50);
		}
		int ball = 26 + Math.round(54 * charge);
		float puff = Mth.lerp(charge, 0.6f, 0.33f);
		for (int i = 0; i < ball; i++) {
			Vec3 offset = WaterBlobs.onBall(i, ball).yRot(age * 0.35f).xRot(age * 0.25f).scale(radius);
			water.blob(center.add(offset), radius * puff * (0.75f + 0.4f * WaterBlobs.random(i, 6)), shot.getId() + i);
		}

		if (shot.isPassenger()) {
			// Wind carries it around somebody. StormEyeEffect draws the tail, which is bent then.
			return;
		}
		Vec3 back = shot.getDeltaMovement().scale(-1.0);
		int tail = 26 + Math.round(34 * charge);
		float width = Mth.lerp(charge, 1.0f, 2.6f);
		for (int i = 0; i < tail; i++) {
			float share = (i + 1) / (float) tail;
			// The tail cannot be longer than the way flown so far, and stays clear of the shooter's eyes.
			Vec3 along = back.scale(Math.min(share * 2.0, Math.max(0.0f, flown - 0.7f)));
			int seed = shot.getId() * 31 + i;
			Vec3 offset = WaterBlobs.onBall(i, tail).yRot(age * 0.2f).scale(0.13 * width * (1.0 - 0.4 * share));
			float size = (0.12f + 0.06f * WaterBlobs.random(seed, 5)) * Mth.lerp(charge, 1.0f, 1.8f);
			water.blob(center.add(along).add(offset), size * (1.0f - 0.8f * share), seed);
		}
	}

	/** The shot flies from the eyes, but it starts where the ball in the hand was, ahead and to the side. */
	private static Vec3 fromHand(WaterShotEntity shot, float flown) {
		float left = 1.0f - flown / HAND_TICKS;
		if (left <= 0.0f || shot.isPassenger() || !(shot.getOwner() instanceof LivingEntity owner)) {
			return Vec3.ZERO;
		}
		Vec3 way = shot.getDeltaMovement();
		Vec3 right = new Vec3(-way.z, 0.0, way.x).normalize();
		float charge = shot.charge();
		return right.scale((owner.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0) * Mth.lerp(charge, 0.66, 1.0))
				.add(way.normalize().scale(Mth.lerp(charge, 0.85, 1.7))).add(0.0, -0.33, 0.0).scale(left * left);
	}

	@Override
	public ResourceLocation getTextureLocation(WaterShotEntity shot) {
		return WaterBlobs.TEXTURE;
	}
}
