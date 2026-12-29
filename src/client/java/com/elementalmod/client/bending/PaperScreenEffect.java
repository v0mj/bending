package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.InkShotEntity;
import com.elementalmod.entity.PaperScreenEntity;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws the Paper Screen with its landscape and what it caught, and the drawings that fly back. */
final class PaperScreenEffect {
	/** Its owner sees the fight through it. */
	private static final float OWN_VIEW = 0.42f;

	private PaperScreenEffect() {
	}

	static void tick(PaperScreenEntity screen) {
		if (screen.isFolding() && screen.foldTicks() < 6) {
			for (int i = 0; i <= screen.count(); i++) {
				InkDrops.drop(screen.fold(i, 0.9).add(0.0, 2.4 * Math.random(), 0.0), new Vec3(InkDrops.spread(0.08), 0.06, InkDrops.spread(0.08)), 0.09f, i % 2 == 0 ? InkBrush.PAPER : InkBrush.INK);
			}
		}
	}

	static void tick(InkShotEntity shot) {
		InkDrops.drip(shot.position(), 0.05f);
	}

	static void draw(InkBrush brush, PaperScreenEntity screen, float partialTick) {
		LivingEntity owner = screen.owner();
		boolean own = owner != null && Bolts.isOwnView(owner);
		float ticks = screen.tickCount + partialTick;
		double open = InkBrush.smooth(ticks / PaperScreenEntity.OPEN_TICKS);
		if (screen.isFolding()) {
			open = 1.0 - InkBrush.smooth((screen.foldTicks() + partialTick) / PaperScreenEntity.FOLD_TICKS);
		}
		if (open < 0.02) {
			return;
		}
		double high = PaperScreenEntity.HEIGHT * Math.min(1.0, 0.35 + open);
		Vec3 up = new Vec3(0.0, high, 0.0);
		int count = screen.count();
		int seed = screen.getId();
		for (int panel = 0; panel < count; panel++) {
			Vec3 left = screen.fold(panel, open);
			Vec3 right = screen.fold(panel + 1, open);
			Vec3 normal = right.subtract(left).cross(up).normalize();
			// Every drawing is a hair before the paper, on the side of the one who looks.
			Vec3 lift = normal.scale(normal.dot(brush.camera().subtract(left)) > 0.0 ? 0.014 : -0.014);
			brush.alpha(own ? OWN_VIEW : 1.0f);
			int tone = panel % 2 == 0 ? InkBrush.PAPER : 0xE9DFC8;
			brush.face(left, right, right.add(up), left.add(up), tone, 1.0f);
			Panel paper = new Panel(left.add(lift), right.add(lift), high);
			if (!own) {
				mountains(brush, paper, tone, panel, seed);
			}
			brush.alpha(own ? 0.75f : 1.0f);
			landscape(brush, paper, normal, panel, count, seed);
			for (int one = panel; one < screen.caught(); one += count) {
				arrow(brush, paper, normal, seed * 17 + one);
			}
			brush.alpha(own ? 0.85f : 1.0f);
			frame(brush, paper, normal);
		}
	}

	/** A panel as a sheet of paper, 0 to 1 each way. */
	private record Panel(Vec3 left, Vec3 right, double high) {
		private Vec3 at(double x, double y) {
			return left.lerp(right, x).add(0.0, y * high, 0.0);
		}
	}

	private static void frame(InkBrush brush, Panel paper, Vec3 normal) {
		Vec3[][] sides = {{paper.at(0.0, 0.0), paper.at(0.0, 0.5), paper.at(0.0, 1.03)}, {paper.at(1.0, 0.0), paper.at(1.0, 0.5), paper.at(1.0, 1.03)},
				{paper.at(-0.04, 0.02), paper.at(0.5, 0.03), paper.at(1.04, 0.02)}, {paper.at(-0.04, 0.99), paper.at(0.5, 0.98), paper.at(1.04, 0.99)}};
		for (Vec3[] side : sides) {
			brush.flat(side, normal, new double[] {0.045, 0.036, 0.045}, InkBrush.INK, 1.0f, false, 2);
		}
	}

	/** The slopes below the ridges, which fade into mist. Solid, or the paper behind them would be missing in places. */
	private static void mountains(InkBrush brush, Panel paper, int tone, int panel, int seed) {
		int steps = 8;
		for (int range = 0; range < 2; range++) {
			double foot = range == 0 ? 0.3 : 0.05;
			int top = FastColor.ARGB32.lerp(range == 0 ? 0.6f : 0.75f, tone, range == 0 ? InkBrush.PALE : 0x77747C) & 0xFFFFFF;
			for (int i = 0; i < steps; i++) {
				double from = i / (double) steps;
				double to = (i + 1.0) / steps;
				brush.blend(paper.at(from, foot), paper.at(to, foot), paper.at(to, ridge(panel + to, range, seed)), paper.at(from, ridge(panel + from, range, seed)), tone, top, range);
			}
		}
	}

	/** Mountains with mist that go on from one panel to the next, a red sun, and a branch. */
	private static void landscape(InkBrush brush, Panel paper, Vec3 normal, int panel, int count, int seed) {
		for (int range = 0; range < 2; range++) {
			int steps = 8;
			Vec3[] ridge = new Vec3[steps + 1];
			for (int i = 0; i <= steps; i++) {
				double x = panel + i / (double) steps;
				ridge[i] = paper.at(i / (double) steps, ridge(x, range, seed));
			}
			double[] widths = new double[ridge.length];
			java.util.Arrays.fill(widths, range == 0 ? 0.018 : 0.03);
			brush.flat(ridge, normal, widths, range == 0 ? InkBrush.GRAY : InkBrush.INK, 1.0f, range == 0, range + 1);
		}
		if (panel == count - 2) {
			Vec3 sun = paper.at(0.45, 0.8);
			brush.flat(new Vec3[] {sun.subtract(0.0, 0.17, 0.0), sun.subtract(0.0, 0.09, 0.0), sun.add(0.0, 0.09, 0.0), sun.add(0.0, 0.17, 0.0)}, normal, new double[] {0.07, 0.16, 0.16, 0.07}, InkBrush.RED, 1.0f, false, 1);
		}
		if (panel == 0) {
			Vec3[] branch = InkBrush.curve(paper.at(0.0, 0.95), paper.at(0.3, 0.92), paper.at(0.5, 0.75), paper.at(0.95, 0.72), 9);
			brush.flat(branch, normal, 0.1, InkBrush.INK, 1.0f, false, seed, 2);
			for (int i = 2; i < 9; i += 2) {
				Vec3 bloom = branch[i].add(0.0, i % 4 == 0 ? 0.07 : -0.06, 0.0);
				brush.flat(new Vec3[] {bloom.subtract(0.0, 0.05, 0.0), bloom, bloom.add(0.0, 0.05, 0.0)}, normal, new double[] {0.03, 0.06, 0.03}, InkBrush.RED, 1.0f, false, 3);
			}
		}
	}

	private static double ridge(double x, int range, int seed) {
		return (range == 0 ? 0.56 : 0.3) + 0.12 * Math.sin(x * (range == 0 ? 2.3 : 1.7) + seed) + 0.07 * Math.sin(x * 5.1 + 2.0 * seed + range) + 0.02 * Math.sin(x * 13.0 + seed);
	}

	/** What was caught, as a drawing of an arrow with a blot around it. */
	private static void arrow(InkBrush brush, Panel paper, Vec3 normal, int seed) {
		double x = 0.25 + 0.5 * WaterBlobs.random(seed, 1);
		double y = 0.3 + 0.45 * WaterBlobs.random(seed, 2);
		double turn = (WaterBlobs.random(seed, 3) - 0.5) * 1.2;
		double dx = 0.3 * Math.cos(turn);
		double dy = 0.3 * Math.sin(turn) * 0.42;
		Vec3 tail = paper.at(x - dx, y - dy);
		Vec3 tip = paper.at(x + dx, y + dy);
		brush.flat(new Vec3[] {tail, tail.lerp(tip, 0.5), tip}, normal, new double[] {0.02, 0.026, 0.02}, InkBrush.INK, 1.0f, false, 4);
		Vec3 back = tail.subtract(tip).normalize();
		for (int hand = -1; hand <= 1; hand += 2) {
			Vec3 barb = tip.add(back.scale(0.13)).add(0.0, 0.08 * hand, 0.0);
			brush.flat(new Vec3[] {tip, tip.lerp(barb, 0.5), barb}, normal, new double[] {0.024, 0.02, 0.008}, InkBrush.INK, 1.0f, false, 4);
			Vec3 feather = tail.add(back.scale(0.06)).add(0.0, 0.07 * hand, 0.0);
			brush.flat(new Vec3[] {tail, tail.lerp(feather, 0.5), feather}, normal, new double[] {0.02, 0.024, 0.01}, InkBrush.RED, 1.0f, false, 4);
		}
	}

	static void draw(InkBrush brush, InkShotEntity shot, float partialTick) {
		Vec3 place = shot.getPosition(partialTick);
		Vec3 way = shot.getDeltaMovement();
		if (way.lengthSqr() < 1.0e-4) {
			return;
		}
		Vec3 ahead = way.normalize();
		Vec3 up = ahead.cross(brush.camera().subtract(place)).normalize();
		float ticks = shot.tickCount + partialTick;
		Vec3 tail = place.subtract(ahead.scale(Math.min(1.3, 0.3 + way.length() * 0.6)));
		brush.stroke(new Vec3[] {place, place.lerp(tail, 0.3).add(up.scale(0.04 * Mth.sin(ticks))), place.lerp(tail, 0.7).subtract(up.scale(0.05 * Mth.sin(ticks))), tail}, 0.2, shot.getId());
		for (int hand = -1; hand <= 1; hand += 2) {
			brush.leaf(place.add(ahead.scale(0.12)), place.subtract(ahead.scale(0.22)).add(up.scale(0.2 * hand)), 0.11, InkBrush.INK, 2);
			brush.leaf(tail.add(ahead.scale(0.2)), tail.subtract(ahead.scale(0.05)).add(up.scale(0.14 * hand)), 0.09, InkBrush.RED, 2);
		}
	}
}
