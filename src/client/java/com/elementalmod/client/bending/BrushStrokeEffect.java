package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.BrushStrokeEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws Brush Stroke: the ink that winds around the hand, the line, and the wide stroke with loose hairs beside it. */
final class BrushStrokeEffect {
	private static final int LINE_PLACES = 26;
	private static final int SWEEP_PLACES = 36;
	/** When the ink in the air begins to go. */
	private static final float FALL = 6.0f;

	private BrushStrokeEffect() {
	}

	/** Whether somebody holds the brush back for a wide stroke. */
	static boolean isGathering(Player player) {
		return InkEffects.all(BrushStrokeEntity.class).stream().anyMatch(stroke -> stroke.owner() == player && !stroke.isPainted() && stroke.tickCount > 2);
	}

	static void tick(BrushStrokeEntity stroke) {
		if (!stroke.isPainted()) {
			return;
		}
		int ticks = stroke.paintedTicks();
		if (stroke.isWide()) {
			fall(stroke, ticks, false);
			if (stroke.isDoubled()) {
				fall(stroke, ticks - BrushStrokeEntity.SECOND_TICK, true);
			}
			return;
		}
		double end = stroke.length();
		double front = ticks * BrushStrokeEntity.LINE_SPEED;
		if (front >= end && front - BrushStrokeEntity.LINE_SPEED < end) {
			InkDrops.burst(stroke.start().add(stroke.way().scale(end)), 16, 0.22, 0.07f, InkBrush.INK);
		}
		if (front - end > BrushStrokeEntity.LINE_SPEED * FALL && front - end < BrushStrokeEntity.LINE_SPEED * (FALL + 6.0f)) {
			InkDrops.shed(line(stroke, end), 5, 0.045f, InkBrush.INK);
		}
	}

	private static void fall(BrushStrokeEntity stroke, int ticks, boolean second) {
		if (ticks < 0) {
			return;
		}
		if (ticks <= BrushStrokeEntity.SWEEP_TICKS) {
			Vec3 tip = stroke.onSweep(ticks / (double) BrushStrokeEntity.SWEEP_TICKS, second);
			Vec3 before = stroke.onSweep(Math.max(0.0, (ticks - 1.0) / BrushStrokeEntity.SWEEP_TICKS), second);
			for (int i = 0; i < 8; i++) {
				InkDrops.drop(before.lerp(tip, Math.random()), tip.subtract(before).scale(0.12).add(InkDrops.spread(0.08), 0.06 + InkDrops.spread(0.08), InkDrops.spread(0.08)), 0.05f + 0.06f * (float) Math.random(), InkBrush.INK);
			}
		} else if (ticks > BrushStrokeEntity.SWEEP_TICKS + FALL) {
			InkDrops.shed(sweep(stroke, 1.0, second), 7, 0.07f, InkBrush.INK);
		}
	}

	private static Vec3[] line(BrushStrokeEntity stroke, double length) {
		Vec3 start = stroke.start();
		Vec3 way = stroke.way();
		Vec3 side = new Vec3(-way.z, 0.0, way.x);
		side = side.lengthSqr() < 1.0e-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
		Vec3 up = side.cross(way);
		int seed = stroke.getId();
		Vec3[] places = new Vec3[LINE_PLACES];
		for (int i = 0; i < LINE_PLACES; i++) {
			double far = length * i / (LINE_PLACES - 1.0);
			// A hand never draws quite straight.
			double loose = 0.34 * Math.min(1.0, far * 0.4) * Math.min(1.0, (stroke.length() - far) * 0.5);
			places[i] = start.add(way.scale(far)).add(side.scale(loose * Math.sin(far * 0.9 + seed))).add(up.scale(loose * Math.sin(far * 0.65 + 2.0 * seed)));
		}
		return places;
	}

	private static Vec3[] sweep(BrushStrokeEntity stroke, double share, boolean second) {
		Vec3[] places = new Vec3[SWEEP_PLACES];
		for (int i = 0; i < SWEEP_PLACES; i++) {
			places[i] = stroke.onSweep(share * i / (SWEEP_PLACES - 1.0), second);
		}
		return places;
	}

	static void draw(InkBrush brush, BrushStrokeEntity stroke, float partialTick) {
		if (!stroke.isPainted()) {
			gather(brush, stroke, partialTick);
			return;
		}
		float ticks = stroke.paintedTicks() + partialTick;
		if (stroke.isWide()) {
			drawSweep(brush, stroke, ticks, false);
			if (stroke.isDoubled()) {
				drawSweep(brush, stroke, ticks - BrushStrokeEntity.SECOND_TICK, true);
			}
			return;
		}
		double front = Math.min(stroke.length(), ticks * BrushStrokeEntity.LINE_SPEED);
		float dried = (float) (ticks - stroke.length() / BrushStrokeEntity.LINE_SPEED);
		brush.alpha(1.0f - (dried - FALL) / (BrushStrokeEntity.DRY_TICKS - FALL));
		if (front > 0.2) {
			Vec3[] way = line(stroke, front);
			brush.stroke(way, 0.62, stroke.getId());
			// Two hairs that wind around it.
			for (int hair = -1; hair <= 1; hair += 2) {
				Vec3[] thin = new Vec3[way.length];
				for (int i = 0; i < way.length; i++) {
					double turn = i * 0.55 + stroke.getId() + (hair > 0 ? Math.PI : 0.0);
					double out = 0.42 * Math.min(1.0, i * 0.2);
					thin[i] = way[i].add(brush.right().scale(out * Math.cos(turn))).add(0.0, out * Math.sin(turn), 0.0);
				}
				brush.stroke(thin, 0.12, stroke.getId() + hair);
			}
			if (dried > 0.0f) {
				brush.splat(way[way.length - 1], 0.95 * Math.min(1.0f, 0.5f + dried * 0.25f), InkBrush.INK, stroke.getId(), 3);
			}
		}
	}

	private static void drawSweep(InkBrush brush, BrushStrokeEntity stroke, float ticks, boolean second) {
		if (ticks <= 0.0f) {
			return;
		}
		double share = InkBrush.smooth(ticks / BrushStrokeEntity.SWEEP_TICKS);
		float dried = ticks - BrushStrokeEntity.SWEEP_TICKS;
		brush.alpha(1.0f - (dried - FALL) / (BrushStrokeEntity.DRY_TICKS - FALL));
		if (share < 0.05) {
			return;
		}
		double width = 0.7 + 1.0 * stroke.size();
		Vec3[] way = sweep(stroke, share, second);
		brush.stroke(way, width, stroke.getId() + (second ? 7 : 0));
		// Hairs of the brush that go their own way.
		for (int hair = 0; hair < 3; hair++) {
			double off = width * (hair == 0 ? 0.62 : hair == 1 ? -0.58 : 0.74);
			int from = 4 + 5 * hair;
			Vec3[] thin = new Vec3[way.length - from - 2];
			for (int i = 0; i < thin.length; i++) {
				thin[i] = way[i + from].add(0.0, off * (0.75 + 0.5 * i / thin.length), 0.0);
			}
			brush.stroke(thin, 0.1 + 0.05 * hair, stroke.getId() + hair);
		}
		brush.splat(way[0], width * 0.42, InkBrush.INK, stroke.getId() + 3, 1);
	}

	/** Ink that winds around the hand, more and more of it. */
	private static void gather(InkBrush brush, BrushStrokeEntity stroke, float partialTick) {
		LivingEntity owner = stroke.owner();
		if (owner == null || stroke.tickCount < 2) {
			return;
		}
		float ticks = stroke.tickCount + partialTick;
		float size = stroke.size();
		boolean own = Bolts.isOwnView(owner);
		Vec3 hand = own ? Bolts.inView(owner, 0.42, -0.26, 0.9, partialTick) : Bolts.beside(owner, 0.62, 1.15, -0.1, partialTick);
		double wide = (own ? 0.1 : 0.18) + (own ? 0.12 : 0.5) * size;
		brush.rim(0.3f);
		for (int ring = 0; ring < 3; ring++) {
			Vec3[] way = new Vec3[18];
			double tilt = ring * 1.05 + 0.3;
			for (int i = 0; i < way.length; i++) {
				double angle = ticks * (0.42 + 0.06 * ring) + ring * 2.1 + i * 0.24;
				double out = wide * (0.7 + 0.18 * ring);
				double x = Math.cos(angle) * out;
				double y = Math.sin(angle) * out;
				way[i] = hand.add(x * Math.cos(tilt), y * 0.8 + 0.2 * x * Math.sin(tilt), x * Math.sin(tilt) + 0.2 * y);
			}
			brush.stroke(way, (own ? 0.05 : 0.1) + (own ? 0.05 : 0.2) * size, ring);
		}
		brush.rim(InkBrush.USUAL_RIM);
		brush.splat(hand, wide * (0.85 + 0.08 * Mth.sin(ticks * 0.6f)), InkBrush.INK, 5, 1);
		for (int i = 0; i < 4; i++) {
			float run = Mth.frac(ticks * 0.05f + WaterBlobs.random(i, 2));
			brush.drop(hand.add((WaterBlobs.random(i, 3) - 0.5) * wide, -run * run * 0.9 * wide * 3.0, (WaterBlobs.random(i, 4) - 0.5) * wide), 0.03 * (own ? 0.6 : 1.4), InkBrush.INK);
		}
	}
}
