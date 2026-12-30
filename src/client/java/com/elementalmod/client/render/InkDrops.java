package com.elementalmod.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Loose drops of ink. They fall, and leave small blots where they land. */
public final class InkDrops {
	private static final int MOST = 900;
	private static final double GRAVITY = 0.035;
	private static final int FALLING_TICKS = 50;
	private static final int BLOT_TICKS = 40;

	private static final List<Drop> DROPS = new ArrayList<>();

	private InkDrops() {
	}

	public static void reset() {
		DROPS.clear();
	}

	public static void drop(Vec3 place, Vec3 velocity, float size, int color) {
		if (DROPS.size() < MOST) {
			DROPS.add(new Drop(place, velocity, size, color));
		}
	}

	public static void drip(Vec3 place, float size) {
		drop(place, new Vec3(spread(0.015), -0.01, spread(0.015)), size, InkBrush.INK);
	}

	/** Bursts to all sides. */
	public static void burst(Vec3 center, int count, double speed, float size, int color) {
		for (int i = 0; i < count; i++) {
			Vec3 way = new Vec3(spread(1.0), spread(1.0) + 0.5, spread(1.0)).scale(speed * (0.4 + 0.6 * Math.random()));
			drop(center.add(way.scale(0.8)), way, size * (0.4f + 0.8f * (float) Math.random()), color);
		}
	}

	/** Everything along a stroke falls down as drops. */
	public static void shed(Vec3[] way, int count, float size, int color) {
		for (int i = 0; i < count; i++) {
			Vec3 place = way[(int) (Math.random() * way.length)];
			drop(place.add(spread(0.15), spread(0.15), spread(0.15)), new Vec3(spread(0.03), spread(0.03), spread(0.03)), size * (0.4f + 0.8f * (float) Math.random()), color);
		}
	}

	public static double spread(double width) {
		return (Math.random() - 0.5) * 2.0 * width;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Iterator<Drop> all = DROPS.iterator(); all.hasNext(); ) {
			if (!all.next().tick(client.level)) {
				all.remove();
			}
		}
	}

	public static void draw(InkBrush brush, float partialTick) {
		for (Drop drop : DROPS) {
			drop.draw(brush, partialTick);
		}
		brush.alpha(1.0f);
	}

	private static final class Drop {
		private Vec3 place;
		private Vec3 before;
		private Vec3 velocity;
		private final float size;
		private final int color;
		private final double turn = Math.random() * Mth.TWO_PI;
		private int age;
		private int landedAt = -1;

		private Drop(Vec3 place, Vec3 velocity, float size, int color) {
			this.place = place;
			this.before = place;
			this.velocity = velocity;
			this.size = size;
			this.color = color;
		}

		private boolean tick(ClientLevel level) {
			age++;
			before = place;
			if (landedAt >= 0) {
				return age < landedAt + BLOT_TICKS;
			}
			velocity = velocity.scale(0.97).add(0.0, -GRAVITY, 0.0);
			Vec3 next = place.add(velocity);
			BlockPos pos = BlockPos.containing(next);
			var shape = level.getBlockState(pos).getCollisionShape(level, pos);
			if (!shape.isEmpty() && next.y < pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y)) {
				if (velocity.y > 0.0) {
					return false;
				}
				landedAt = age;
				place = new Vec3(next.x, pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y) + 0.012 + 0.012 * (turn / Mth.TWO_PI), next.z);
				before = place;
				return true;
			}
			place = next;
			return age < FALLING_TICKS;
		}

		private void draw(InkBrush brush, float partialTick) {
			Vec3 now = before.lerp(place, partialTick);
			if (landedAt >= 0) {
				float left = 1.0f - (age - landedAt + partialTick) / BLOT_TICKS;
				brush.puddle(now, size * (2.4 - 0.5 * left), turn, color, 0.85f * Math.min(1.0f, 2.0f * left), false);
			} else {
				double speed = velocity.length();
				if (speed < 0.06) {
					brush.drop(now, size, color);
				} else {
					// Pulled long by its flight, with the round end ahead.
					brush.leaf(now.add(velocity.scale(size / speed)), now.subtract(velocity.scale((size + 0.5 * Math.min(0.3, speed)) / speed)), 1.5 * size, color, 0);
				}
			}
		}
	}
}
