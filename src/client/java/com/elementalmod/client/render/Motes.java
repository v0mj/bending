package com.elementalmod.client.render;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Small loose things that fly around for a moment: scraps of shadow, and sparks of time. */
public final class Motes {
	public static final Motes SHADE = new Motes(false);
	public static final Motes GOLD = new Motes(true);
	private static final int MOST = 1400;
	private static final RandomSource RANDOM = RandomSource.create();

	private final List<Mote> motes = new ArrayList<>();
	private final boolean golden;

	private Motes(boolean golden) {
		this.golden = golden;
	}

	public void reset() {
		motes.clear();
	}

	public static double spread(double width) {
		return (RANDOM.nextDouble() - 0.5) * 2.0 * width;
	}

	public static Vec3 spread3(double width) {
		return new Vec3(spread(width), spread(width), spread(width));
	}

	public static float chance() {
		return RANDOM.nextFloat();
	}

	public void add(Vec3 place, Vec3 motion, double size, int life) {
		if (motes.size() < MOST) {
			motes.add(new Mote(place, motion, size, Math.max(3, life), RANDOM.nextInt(1 << 20)));
		}
	}

	public void burst(Vec3 place, int count, double speed, double size) {
		for (int i = 0; i < count; i++) {
			Vec3 way = spread3(1.0);
			add(place.add(way.scale(0.15)), way.scale(speed), size * (0.6 + 0.8 * chance()), 10 + RANDOM.nextInt(14));
		}
	}

	public void tick() {
		motes.removeIf(mote -> !mote.tick(golden));
	}

	public void draw(PictureBrush brush, float partialTick) {
		if (motes.isEmpty()) {
			return;
		}
		if (golden) {
			brush.glow();
			for (Mote mote : motes) {
				float share = mote.share(partialTick);
				Vec3 place = mote.at(partialTick);
				double twinkle = 0.65 + 0.35 * Math.sin(mote.age * 1.3 + mote.seed);
				brush.sprite(place, mote.size * 2.4, 0.0, PictureBrush.LIGHT, 0xFFB23C, 0.5f * share);
				brush.sprite(place, mote.size * 3.0 * twinkle, 0.0, PictureBrush.STAR, 0xFFF0B8, share);
			}
			return;
		}
		brush.glow();
		for (Mote mote : motes) {
			brush.sprite(mote.at(partialTick), mote.size * 1.7, mote.turn(partialTick), PictureBrush.WISP, 0x7A35E8, 0.4f * mote.share(partialTick));
		}
		brush.solid();
		for (Mote mote : motes) {
			brush.sprite(mote.at(partialTick), mote.size * 1.25, mote.turn(partialTick), mote.seed % 2 == 0 ? PictureBrush.WISP : 8, 0x0B0615, 0.92f * mote.share(partialTick));
		}
	}

	private static final class Mote {
		private final double size;
		private final int life;
		private final int seed;
		private Vec3 place;
		private Vec3 before;
		private Vec3 motion;
		private int age;

		private Mote(Vec3 place, Vec3 motion, double size, int life, int seed) {
			this.place = place;
			this.before = place;
			this.motion = motion;
			this.size = size;
			this.life = life;
			this.seed = seed;
		}

		private boolean tick(boolean golden) {
			before = place;
			place = place.add(motion);
			motion = golden ? motion.scale(0.9).add(0.0, -0.004, 0.0) : motion.scale(0.86).add(0.0, 0.006, 0.0);
			return ++age < life;
		}

		private Vec3 at(float partialTick) {
			return before.lerp(place, partialTick);
		}

		private float share(float partialTick) {
			float share = (age + partialTick) / life;
			return Mth.clamp(Math.min(share * 6.0f, (1.0f - share) * 1.8f), 0.0f, 1.0f);
		}

		private double turn(float partialTick) {
			return seed + (age + partialTick) * (seed % 3 - 1) * 0.05;
		}
	}
}
