package com.elementalmod.client.bending;

import com.elementalmod.ElementalMod;
import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.BlackoutEntity;
import com.elementalmod.entity.InkBlotEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws Blackout: the ink that flies, the blot on a face, and the one on the screen of somebody who was hit. */
public final class BlackoutEffect {
	private static final ResourceLocation SCREEN_BLOT = ElementalMod.id("hud/ink_blot");
	private static final int TONGUES = 13;
	private static final int SCREEN_BLOTS = 9;

	private BlackoutEffect() {
	}

	static void tick(BlackoutEntity splash) {
		double front = splash.front(1.0f);
		if (front > 0.0 && front < splash.range()) {
			for (int i = 0; i < 14; i++) {
				Vec3 way = tongue(splash, (int) (Math.random() * TONGUES));
				InkDrops.drop(splash.position().add(way.scale(front * (0.5 + 0.5 * Math.random()))), way.scale(0.4).add(InkDrops.spread(0.08), 0.08, InkDrops.spread(0.08)), 0.05f + 0.1f * (float) Math.random(), InkBrush.INK);
			}
		}
	}

	static void tick(InkBlotEntity blot) {
		LivingEntity target = blot.target();
		if (target != null && blot.tickCount % 3 == 0) {
			InkDrops.drip(target.getEyePosition().add(target.getLookAngle().scale(target.getBbWidth() * 0.6)).add(InkDrops.spread(0.15), 0.0, InkDrops.spread(0.15)), 0.045f);
		}
	}

	/** Where one of the tongues of ink goes. */
	private static Vec3 tongue(BlackoutEntity splash, int index) {
		Vec3 way = splash.way();
		Vec3 side = way.cross(Math.abs(way.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
		Vec3 up = side.cross(way);
		double angle = index * 2.4 + splash.getId();
		double out = BlackoutEntity.SPREAD * Math.sqrt((index + 0.3) / TONGUES);
		return way.add(side.scale(out * Math.cos(angle))).add(up.scale(out * 0.7 * Math.sin(angle) + 0.06)).normalize();
	}

	static void draw(InkBrush brush, BlackoutEntity splash, float partialTick) {
		double front = splash.front(partialTick);
		if (front <= 0.05) {
			return;
		}
		float after = (float) (splash.tickCount + partialTick - BlackoutEntity.THROW_TICK - splash.range() / BlackoutEntity.SPEED);
		brush.alpha(1.0f - after / (BlackoutEntity.FADE_TICKS - 3.0f));
		// The end follows the front, so that it is one body of ink that flies.
		double back = Math.max(0.0, front - 4.6 - Math.max(0.0f, after) * 0.5);
		for (int i = 0; i < TONGUES; i++) {
			Vec3 way = tongue(splash, i);
			double reach = front * (0.78 + 0.22 * WaterBlobs.random(splash.getId() + i, 1));
			double fall = 0.012;
			Vec3[] stroke = new Vec3[12];
			for (int k = 0; k < stroke.length; k++) {
				double far = Mth.lerp(k / 11.0, Math.max(back, 0.35), Math.max(back + 0.4, reach));
				stroke[k] = splash.position().add(way.scale(far)).add(0.0, -fall * far * far + 0.1 * Math.sin(far * 1.4 + i), 0.0);
			}
			double[] widths = new double[stroke.length];
			for (int k = 0; k < widths.length; k++) {
				double t = k / 11.0;
				// Thin at its end and heavy at its head.
				widths[k] = (0.1 + 0.3 * WaterBlobs.random(splash.getId() + i, 2)) * Math.sqrt(t) * (0.7 + 0.12 * front / 3.0);
			}
			brush.ribbon(stroke, widths, 0.04, InkBrush.PAPER, 0.8f * brush.gloom(), 0, 0);
			brush.ribbon(stroke, widths, 0.0, InkBrush.INK, 1.0f, 0, 1);
			brush.splat(stroke[11], 0.2 + 0.09 * front * (0.5 + WaterBlobs.random(splash.getId() + i, 4)), InkBrush.INK, splash.getId() + i, 2);
		}
	}

	static void draw(InkBrush brush, InkBlotEntity blot, float partialTick) {
		LivingEntity target = blot.target();
		if (target == null || target == Minecraft.getInstance().player && !Minecraft.getInstance().gameRenderer.getMainCamera().isDetached()) {
			return;
		}
		float left = blot.left(partialTick);
		float ticks = blot.tickCount + partialTick;
		double wide = Math.max(0.3, target.getBbWidth() * 0.62);
		float yaw = Mth.rotLerp(partialTick, target.yHeadRotO, target.yHeadRot);
		Vec3 ahead = Vec3.directionFromRotation(0.0f, yaw);
		Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
		Vec3 face = target.getEyePosition(partialTick).add(ahead.scale(wide * 0.95));
		brush.alpha(Math.min(1.0f, left * 4.0f));
		brush.rim(0.0f);
		double size = wide * Math.min(1.0, 0.4 + ticks * 0.15);
		brush.splat(face, size, InkBrush.INK, blot.getId(), 1);
		// It runs down the face, further and further.
		for (int i = 0; i < 4; i++) {
			double long_ = wide * (0.5 + 1.5 * WaterBlobs.random(blot.getId() + i, 1)) * Math.min(1.0, ticks / 30.0);
			Vec3 top = face.add(side.scale(wide * (i - 1.5) * 0.42));
			brush.stroke(new Vec3[] {top, top.subtract(0.0, long_ * 0.5, 0.0), top.subtract(0.0, long_, 0.0)}, wide * 0.26, InkBrush.INK, i, 1);
			brush.dot(top.subtract(0.0, long_ * 0.72, 0.0), wide * 0.1, InkBrush.INK, 2);
		}
	}

	/** Ink that runs down the screen of whoever was hit. */
	public static void renderScreen(GuiGraphics graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || !client.options.getCameraType().isFirstPerson()) {
			return;
		}
		float partialTick = delta.getGameTimeDeltaPartialTick(true);
		for (InkBlotEntity blot : InkEffects.all(InkBlotEntity.class)) {
			if (blot.target() != client.player) {
				continue;
			}
			float left = blot.left(partialTick);
			RenderSystem.enableBlend();
			for (int i = 0; i < SCREEN_BLOTS; i++) {
				int seed = blot.getId() * 13 + i;
				float grown = Math.min(1.0f, 0.35f + (blot.tickCount + partialTick - i * 0.5f) * 0.2f);
				if (grown <= 0.35f) {
					continue;
				}
				int size = Math.round(graphics.guiHeight() * (0.3f + 0.35f * WaterBlobs.random(seed, 1)) * grown);
				int x = Math.round(graphics.guiWidth() * WaterBlobs.random(seed, 2)) - size / 2;
				int y = Math.round(graphics.guiHeight() * (WaterBlobs.random(seed, 3) + 0.25f * (1.0f - left))) - size / 2;
				graphics.setColor(1.0f, 1.0f, 1.0f, Math.min(1.0f, left * 3.0f));
				graphics.blitSprite(SCREEN_BLOT, x, y, size, size);
			}
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		}
	}
}
