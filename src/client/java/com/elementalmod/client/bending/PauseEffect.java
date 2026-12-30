package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.PauseEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws a Pause: a clock behind the target whose hand runs around once, and two rings that stand still around them. */
final class PauseEffect {
	private PauseEffect() {
	}

	static void tick(PauseEntity pause) {
		LivingEntity target = pause.target();
		if (target != null && Motes.chance() < 0.5f) {
			Motes.GOLD.add(target.getBoundingBox().getCenter().add(Motes.spread(target.getBbWidth()), Motes.spread(0.6 * target.getBbHeight()), Motes.spread(target.getBbWidth())), Vec3.ZERO, 0.05, 16);
		}
	}

	static void draw(PictureBrush brush, PauseEntity pause, float partialTick) {
		LivingEntity target = pause.target();
		if (target == null) {
			return;
		}
		float ticks = pause.tickCount + partialTick;
		float grown = PictureBrush.pop(ticks / 6.0f);
		Vec3 middle = target.getPosition(partialTick).add(0.0, 0.5 * target.getBbHeight(), 0.0);
		double radius = 0.35 + 0.62 * Math.max(target.getBbHeight(), target.getBbWidth());
		Vec3 away = middle.subtract(brush.camera()).normalize();
		// Whole ticks of the clock, like a real one.
		double run = Mth.TWO_PI * Math.floor(12.0 * Math.min(1.0f, ticks / pause.ticks())) / 12.0;
		if (!Bolts.isOwnView(target)) {
			TimeEffects.clock(brush, middle.add(away.scale(0.75 * target.getBbWidth() + 0.2)), brush.right().scale(radius * grown), brush.up().scale(radius * grown), 0.0, run, 0.95f);
			BodyCopy body = BodyCopy.of(target, partialTick);
			if (body != null) {
				BodyCopy.Look look = BodyCopy.Look.at(body.place());
				body.draw(brush.buffers(), brush.camera(), look.thicker(0.03), TimeEffects.GOLD, 0.4f, true);
				body.draw(brush.buffers(), brush.camera(), look.thicker(0.006), TimeEffects.GOLD, 0.3f, true);
			}
		}
		double ring = (0.55 + 0.75 * target.getBbWidth()) * grown;
		Vec3 low = target.getPosition(partialTick);
		brush.solid();
		brush.flat(low.add(0.0, 0.06, 0.0), ring * 1.25, 0.0f, PictureBrush.HALO, PictureBrush.WHITE, 1.0f);
		brush.flat(low.add(0.0, 0.55 * target.getBbHeight(), 0.0), ring, 0.0f, PictureBrush.HALO, PictureBrush.WHITE, 0.85f);
	}
}
