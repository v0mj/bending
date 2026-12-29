package com.elementalmod.client.bending;

import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkCreatures;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.entity.InkTigerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws the painted tiger, and lays whoever it holds on their back. */
public final class InkTigerEffect {
	private static final double SIZE = 1.25;
	private static final double FALL_TICKS = 4.0;

	private InkTigerEffect() {
	}

	static void tick(InkTigerEntity tiger) {
		Vec3 middle = tiger.position().add(0.0, 1.0, 0.0);
		switch (tiger.state()) {
			case PAINTED -> InkDrops.burst(middle, 2, 0.08, 0.05f, InkBrush.INK);
			case RUNNING -> {
				Vec3 ahead = Vec3.directionFromRotation(0.0f, tiger.facing());
				InkDrops.drop(tiger.position().add(InkDrops.spread(0.2), 0.1, InkDrops.spread(0.2)), ahead.scale(-0.1).add(InkDrops.spread(0.04), 0.12, InkDrops.spread(0.04)), 0.06f, InkBrush.INK);
			}
			case PINNING -> {
				if (tiger.stateTicks() == 1) {
					InkDrops.burst(tiger.position().add(0.0, 0.4, 0.0), 26, 0.24, 0.08f, InkBrush.INK);
				}
			}
			case FADING -> {
				for (int i = 0; i < 6; i++) {
					InkDrops.drop(middle.add(InkDrops.spread(0.9), InkDrops.spread(0.4), InkDrops.spread(0.9)), new Vec3(InkDrops.spread(0.04), 0.02, InkDrops.spread(0.04)), 0.09f, i % 3 == 0 ? InkBrush.PAPER : InkBrush.INK);
				}
			}
			default -> {
			}
		}
	}

	static void draw(InkBrush brush, InkTigerEntity tiger, float partialTick) {
		InkTigerEntity.State state = tiger.state();
		float ticks = tiger.stateTicks() + partialTick;
		float all = tiger.tickCount + partialTick;
		double stretch = 0.0;
		double crouch = 0.0;
		float pitch = 0.0f;
		float painted = 1.0f;
		Vec3 place = tiger.getPosition(partialTick);
		switch (state) {
			case PAINTED -> {
				painted = Mth.clamp(ticks / InkTigerEntity.PAINT_TICKS, 0.0f, 1.0f);
				crouch = 0.6;
			}
			case LEAPING -> {
				double share = Mth.clamp(ticks / InkTigerEntity.LEAP_TICKS, 0.0, 1.0);
				stretch = Math.min(1.0, share * 3.0);
				pitch = (float) (28.0 - 62.0 * share);
			}
			case PINNING, FADING -> {
				crouch = 0.75 + 0.12 * Math.sin(all * 0.5);
				// With its front paws on the chest of whoever lies there.
				place = place.add(Vec3.directionFromRotation(0.0f, tiger.facing()).scale(0.25)).add(0.0, 0.1, 0.0);
				pitch = -6.0f;
				if (state == InkTigerEntity.State.FADING) {
					brush.alpha(1.0f - ticks / InkTigerEntity.FADE_TICKS);
				}
			}
			default -> {
			}
		}
		InkCreatures.Frame frame = InkCreatures.Frame.of(place, tiger.facing(), pitch, SIZE);
		InkCreatures.tiger(brush, frame, state == InkTigerEntity.State.RUNNING ? all * 0.85 : 0.9, stretch, crouch, painted, tiger.getId());
		if (state == InkTigerEntity.State.RUNNING) {
			// It smears behind itself while it runs.
			for (int i = 0; i < 3; i++) {
				double high = 0.55 + 0.32 * i;
				Vec3[] smear = InkBrush.curve(frame.at(0.05 * i, high, -0.7), frame.at(0.1, high + 0.08 * Math.sin(all + i), -1.2), frame.at(-0.1, high - 0.05, -1.7), frame.at(0.0, high, -2.2 - 0.3 * i), 8);
				brush.alpha(0.55f);
				brush.stroke(smear, 0.12, InkBrush.GRAY, i, 0);
			}
		}
	}

	/** Lays whoever is held on the back, with the feet toward the tiger. */
	public static void turnBody(LivingEntity entity, PoseStack pose, float partialTick) {
		for (InkTigerEntity tiger : InkEffects.all(InkTigerEntity.class)) {
			if (tiger.isHolding(entity)) {
				float share = (float) InkBrush.smooth((tiger.stateTicks() + partialTick) / FALL_TICKS);
				float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
				pose.mulPose(Axis.YP.rotationDegrees(share * Mth.wrapDegrees(yaw - tiger.facing() - 180.0f)));
				pose.translate(0.0, 0.16 * share, 0.35 * share);
				pose.mulPose(Axis.XP.rotationDegrees(88.0f * share));
			}
		}
	}
}
