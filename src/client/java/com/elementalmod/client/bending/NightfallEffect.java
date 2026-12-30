package com.elementalmod.client.bending;

import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.NightfallEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.IntFunction;

/** Draws Nightfall: a dome of darkness with smoke on it, and eyes that open in the dark. */
final class NightfallEffect {
	private static final int ROWS = 9;
	private static final int COLUMNS = 32;
	private static final int CLOUDS = 70;
	private static final int EYES = 12;
	private static final int EYE_TICKS = 46;

	private NightfallEffect() {
	}

	private static float there(NightfallEntity night, float partialTick) {
		float gone = night.fadeTicks() == 0 ? 0.0f : (night.fadeTicks() + partialTick) / NightfallEntity.FADE_TICKS;
		return PictureBrush.smooth((night.tickCount + partialTick) / NightfallEntity.GROW_TICKS) * (1.0f - PictureBrush.smooth(gone));
	}

	static void tick(NightfallEntity night) {
		float there = there(night, 1.0f);
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		if (camera.distanceTo(night.position()) < night.radius() * there) {
			SkyMood.add(camera, 0x05020B, 0.96f * there);
		}
		for (int i = 0; i < 4; i++) {
			double angle = Mth.TWO_PI * Motes.chance();
			Motes.SHADE.add(night.position().add(Math.cos(angle) * night.radius() * there, 0.3, Math.sin(angle) * night.radius() * there), new Vec3(0.0, 0.05, 0.0), 0.5, 22);
		}
	}

	static void draw(PictureBrush brush, NightfallEntity night, float partialTick) {
		float there = there(night, partialTick);
		double radius = night.radius() * there;
		if (radius < 0.2) {
			return;
		}
		Vec3 middle = night.getPosition(partialTick);
		float ticks = night.tickCount + partialTick;
		boolean inside = brush.camera().distanceTo(middle) < radius;
		ground(brush, middle, radius, ticks);
		brush.solid();
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				// A little violet at its foot, and black above.
				brush.face(shell(middle, radius, row, column), shell(middle, radius, row, column + 1), shell(middle, radius, row + 1, column + 1), shell(middle, radius, row + 1, column),
						row == 0 ? 0x1D0C3A : ShadowEffects.DARK, inside ? 0.86f : 0.93f, ShadowEffects.DARK, inside ? 0.92f : 0.96f);
			}
		}
		clouds(brush, middle, radius, ticks, inside);
		if (inside) {
			eyes(brush, middle, radius, ticks, night.getId());
		}
	}

	/** The rows go from a little below the ground to the top. */
	private static Vec3 shell(Vec3 middle, double radius, double row, double column) {
		double up = -0.12 + (Math.PI / 2.0 + 0.12) * row / ROWS;
		double angle = Mth.TWO_PI * column / COLUMNS;
		return middle.add(Math.cos(angle) * Math.cos(up) * radius, Math.sin(up) * radius, Math.sin(angle) * Math.cos(up) * radius);
	}

	private static void ground(PictureBrush brush, Vec3 middle, double radius, float ticks) {
		Vec3[] ring = new Vec3[COLUMNS * 2 + 1];
		for (int i = 0; i < ring.length; i++) {
			double angle = Mth.TWO_PI * i / (ring.length - 1.0);
			ring[i] = middle.add(Math.cos(angle) * radius, 0.25, Math.sin(angle) * radius);
		}
		IntFunction<Vec3> outward = i -> ring[i].subtract(middle).multiply(1.0, 0.0, 1.0);
		brush.glow();
		brush.ribbon(ring, PictureBrush.wide(ring.length, 0.9), outward, PictureBrush.LINE, 0.0f, 1.0f, ShadowEffects.VIOLET, 0.9f, 0.9f);
		brush.ribbon(ring, PictureBrush.wide(ring.length, 1.5), outward, PictureBrush.SMOKE, ticks * 0.004f, ticks * 0.004f + 3.0f, ShadowEffects.VIOLET, 0.6f, 0.6f);
	}

	private static void clouds(PictureBrush brush, Vec3 middle, double radius, float ticks, boolean inside) {
		for (int i = 0; i < CLOUDS; i++) {
			double row = ROWS * (0.03 + 0.85 * WaterBlobs.random(i, 1));
			double column = COLUMNS * WaterBlobs.random(i, 2) + ticks * (0.02 + 0.03 * WaterBlobs.random(i, 3));
			Vec3 place = shell(middle, radius * (inside ? 0.96 : 1.01), row, column);
			double size = radius * (0.17 + 0.13 * WaterBlobs.random(i, 4));
			boolean light = i % 3 == 0;
			if (light) {
				brush.glow();
			} else {
				brush.solid();
			}
			brush.sprite(place, size, i + ticks * 0.006, i % 2 == 0 ? PictureBrush.WISP : 8, light ? 0x4A1FA0 : ShadowEffects.DARK, light ? 0.3f : 0.85f);
		}
	}

	/** Pairs of eyes that open somewhere in the dark, look for a while, and close again. */
	private static void eyes(PictureBrush brush, Vec3 middle, double radius, float ticks, int id) {
		brush.glow();
		for (int i = 0; i < EYES; i++) {
			float time = ticks / EYE_TICKS + WaterBlobs.random(id, i);
			int seed = id * 31 + i * 7 + Mth.floor(time) * 101;
			float open = Mth.clamp(Mth.sin((time - Mth.floor(time)) * Mth.PI) * 2.2f - 0.4f, 0.0f, 1.0f);
			if (open == 0.0f) {
				continue;
			}
			Vec3 place = shell(middle, radius * (0.86 + 0.08 * WaterBlobs.random(seed, 1)), ROWS * (0.12 + 0.4 * WaterBlobs.random(seed, 2)), COLUMNS * WaterBlobs.random(seed, 3));
			double size = 0.24 + 0.24 * WaterBlobs.random(seed, 4);
			for (int hand = -1; hand <= 1; hand += 2) {
				Vec3 at = place.add(brush.right().scale(hand * size * 1.25));
				brush.sprite(at, size * 2.0, 0.0, PictureBrush.GLOW, ShadowEffects.VIOLET, 0.6f * open);
				brush.plate(at, brush.right().scale(-hand * size), brush.up().scale(size * open), PictureBrush.EYE, 0xEBD2FF, open);
			}
		}
	}
}
