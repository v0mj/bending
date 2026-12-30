package com.elementalmod.client.bending;

import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.ShadowHandsEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws Shadow Hands: a pool below the target, and long arms that come out of it and close around them. */
final class ShadowHandsEffect {
	private static final int ARMS = 7;
	private static final int PLACES = 12;

	private ShadowHandsEffect() {
	}

	static void tick(ShadowHandsEntity hands) {
		if (Motes.chance() < 0.6f) {
			Motes.SHADE.add(hands.position().add(Motes.spread(1.1), 0.1, Motes.spread(1.1)), new Vec3(0.0, 0.05, 0.0), 0.18, 16);
		}
	}

	static void draw(PictureBrush brush, ShadowHandsEntity hands, float partialTick) {
		float ticks = hands.tickCount + partialTick;
		float gone = hands.fadeTicks() == 0 ? 0.0f : Mth.clamp((hands.fadeTicks() + partialTick) / ShadowHandsEntity.FADE_TICKS, 0.0f, 1.0f);
		LivingEntity target = hands.target();
		double wide = target == null ? 0.6 : target.getBbWidth();
		double high = target == null ? 1.8 : target.getBbHeight();
		Vec3 ground = hands.getPosition(partialTick);
		Vec3 middle = target == null ? ground : target.getPosition(partialTick);
		ShadowEffects.pool(brush, ground, (1.0 + 0.7 * wide) * PictureBrush.pop(ticks / 5.0f) * (1.0 - gone), ticks * 1.2f, 1.0f);
		float held = ticks - ShadowHandsEntity.GRAB_TICKS;
		// Every squeeze goes through all of them.
		double squeeze = held > 0.0f ? Math.exp(-(held % 20.0f) * 0.3) : 0.0;
		for (int i = 0; i < ARMS; i++) {
			int seed = hands.getId() * 17 + i;
			float out = PictureBrush.pop((ticks - 0.5f * i) / 4.0f) * (1.0f - PictureBrush.smooth(gone * 1.2f));
			if (out <= 0.02f) {
				continue;
			}
			float grab = PictureBrush.smooth((ticks - 3.0f - 0.35f * i) / 4.0f) * (1.0f - gone);
			double angle = Mth.TWO_PI * (i + 0.35 * WaterBlobs.random(seed, 1)) / ARMS;
			Vec3 outward = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
			Vec3 around = new Vec3(-outward.z, 0.0, outward.x);
			double sway = 0.12 * Math.sin(ticks * 0.35 + i * 2.0);
			Vec3 root = ground.add(outward.scale(0.45 + 0.7 * wide)).add(0.0, -0.1, 0.0);
			Vec3 waving = root.add(outward.scale(0.35)).add(around.scale(sway * 2.0)).add(0.0, high * (0.9 + 0.3 * WaterBlobs.random(seed, 2)), 0.0);
			double level = high * (0.25 + 0.6 * i / (ARMS - 1.0));
			Vec3 grip = middle.add(outward.scale(0.5 * wide * (0.92 - 0.12 * squeeze))).add(around.scale(0.28 * wide)).add(0.0, level, 0.0);
			Vec3 end = root.lerp(waving.lerp(grip, grab), out);
			Vec3 bow = root.lerp(end, 0.5).add(outward.scale((0.55 + 0.25 * wide) * out)).add(around.scale(sway));
			Vec3[] arm = PictureBrush.curve(root, root.lerp(bow, 0.8).add(0.0, 0.2 * out, 0.0), bow.lerp(end, 0.45).add(0.0, 0.25 * out, 0.0), end, PLACES);
			double[] thick = new double[PLACES];
			double[] shine = new double[PLACES];
			for (int j = 0; j < PLACES; j++) {
				thick[j] = 0.13 - 0.07 * j / (PLACES - 1.0);
				shine[j] = thick[j] * 2.6;
			}
			brush.glow();
			brush.ribbon(arm, shine, PictureBrush.LINE, 0.0f, 1.0f, ShadowEffects.VIOLET, 0.8f, 0.9f);
			Vec3 along = end.subtract(arm[PLACES - 3]).normalize();
			// Once it has hold, the hand lies around the body.
			along = along.lerp(outward.scale(-0.35).add(around.scale(-0.9)).add(0.0, 0.25, 0.0), 0.7 * grab).normalize();
			Vec3 across = along.cross(end.subtract(brush.camera())).normalize();
			double size = (0.34 + 0.08 * wide) * out;
			Vec3 palm = end.add(along.scale(0.55 * size)).add(brush.camera().subtract(end).normalize().scale(0.12));
			brush.plate(palm, across.scale(size * 1.16), along.scale(size * 1.16), PictureBrush.HAND, ShadowEffects.VIOLET, 0.9f);
			brush.solid();
			brush.ribbon(arm, thick, PictureBrush.PLAIN, 0.0f, 1.0f, ShadowEffects.DARK, 1.0f, 1.0f);
			brush.plate(palm.add(brush.camera().subtract(palm).normalize().scale(0.02)), across.scale(size), along.scale(size), PictureBrush.HAND, ShadowEffects.DARK, 1.0f);
		}
	}
}
