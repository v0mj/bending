package com.elementalmod.client.render;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * What wind leaves behind: puffs that fall apart, bits of the ground that fly up in the ground's own
 * color, and rings that race outward from where it hits.
 */
public final class WindFlecks {
	private static final int MAX_FLECKS = 600;
	private static final int GROUND_SEARCH = 5;
	private static final double DRAG = 0.93;
	private static final double GRAVITY = 0.012;
	/** A blow with a ring this wide also shows the burst of a wind charge. */
	private static final float HARD_BLOW = 2.5f;
	/** For wind too high above the ground to pick anything up. */
	private static final int NOTHING = 0xF4FAFF;
	/** Instead of a color, for puffs of the wind itself. */
	private static final int AIR = -1;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Fleck> FLECKS = new ArrayList<>();
	private static final List<Ring> RINGS = new ArrayList<>();

	private WindFlecks() {
	}

	public static void reset() {
		FLECKS.clear();
		RINGS.clear();
	}

	/** One bit of the ground below a place. */
	public static void lift(ClientLevel level, Vec3 place, Vec3 velocity) {
		if (FLECKS.size() < MAX_FLECKS) {
			FLECKS.add(new Fleck(place, velocity, groundColor(level, place), 0.025f + RANDOM.nextFloat() * 0.04f));
		}
	}

	/** One puff that drifts off and falls apart. */
	public static void puff(Vec3 place, Vec3 velocity, float radius) {
		if (FLECKS.size() < MAX_FLECKS) {
			FLECKS.add(new Fleck(place, velocity, AIR, radius * (0.7f + 0.6f * RANDOM.nextFloat())));
		}
	}

	/** Bits and puffs that fly off to all sides and a ring that runs along with them. The way is what the ring faces. */
	public static void burst(ClientLevel level, Vec3 center, Vec3 way, int flecks, double speed, float radius) {
		for (int i = 0; i < flecks; i++) {
			Vec3 out = WaterBlobs.onBall(i, flecks);
			lift(level, center.add(out.scale(0.2)), out.scale(speed * (0.4 + 0.6 * RANDOM.nextDouble())).add(0.0, speed * 0.4, 0.0));
			puff(center.add(out.scale(0.3)), out.scale(speed * (0.5 + 0.7 * RANDOM.nextDouble())), 0.1f + 0.03f * radius);
		}
		ring(center, way, radius, 9);
		if (radius > HARD_BLOW) {
			level.addParticle(ParticleTypes.GUST, center.x, center.y + 0.6, center.z, 0.0, 0.0, 0.0);
		}
	}

	public static void ring(Vec3 center, Vec3 way, float radius, int ticks) {
		RINGS.add(new Ring(center, way.normalize(), radius, ticks));
	}

	public static double spread(double width) {
		return (RANDOM.nextDouble() - 0.5) * width;
	}

	public static float chance() {
		return RANDOM.nextFloat();
	}

	public static void tick(Minecraft client) {
		if (client.level != null && !client.isPaused()) {
			FLECKS.removeIf(fleck -> !fleck.move());
			RINGS.removeIf(ring -> ++ring.age >= ring.ticks);
		}
	}

	public static void render(WorldRenderContext context) {
		if (FLECKS.isEmpty() && RINGS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		if (!RINGS.isEmpty()) {
			WindPuffs wind = WindPuffs.at(buffers, RINGS.getFirst().center);
			RINGS.forEach(ring -> ring.draw(wind, partialTick));
		}
		if (!FLECKS.isEmpty()) {
			WindPuffs wind = WindPuffs.at(buffers, FLECKS.getFirst().start);
			FLECKS.forEach(fleck -> fleck.draw(wind, partialTick));
		}
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	private static int groundColor(ClientLevel level, Vec3 place) {
		BlockPos.MutableBlockPos pos = BlockPos.containing(place).mutable();
		for (int i = 0; i < GROUND_SEARCH; i++, pos.move(0, -1, 0)) {
			if (level.getFluidState(pos).is(FluidTags.WATER)) {
				return BiomeColors.getAverageWaterColor(level, pos);
			}
			int color = level.getBlockState(pos).getMapColor(level, pos).col;
			if (color != 0) {
				return color;
			}
		}
		return NOTHING;
	}

	private static final class Fleck {
		private final int color;
		private final float size;
		private final int seed = RANDOM.nextInt(100000);
		private final float phase = RANDOM.nextFloat() * Mth.TWO_PI;
		private final int lifetime = 16 + RANDOM.nextInt(14);
		private final Vec3 start;
		private Vec3 position;
		private Vec3 previous;
		private Vec3 velocity;
		private int age;

		private Fleck(Vec3 position, Vec3 velocity, int color, float size) {
			this.size = size;
			this.start = position;
			this.position = position;
			this.previous = position;
			this.velocity = velocity;
			// Two bits of the same ground are not alike.
			float tone = 0.8f + 0.3f * RANDOM.nextFloat();
			this.color = color == AIR ? AIR : tone(color >> 16 & 255, tone) << 16 | tone(color >> 8 & 255, tone) << 8 | tone(color & 255, tone);
		}

		private static int tone(int channel, float tone) {
			return Math.min(255, Math.round(channel * tone));
		}

		private boolean move() {
			previous = position;
			// Light things swirl on their way.
			position = position.add(velocity).add(0.03 * Mth.cos(age * 0.6f + phase), 0.0, 0.03 * Mth.sin(age * 0.6f + phase));
			velocity = velocity.scale(DRAG).add(0.0, color == AIR ? 0.0 : -GRAVITY, 0.0);
			return ++age < lifetime;
		}

		private void draw(WindPuffs wind, float partialTick) {
			float left = 1.0f - (age + partialTick) / lifetime;
			if (color == AIR) {
				wind.alpha(1.0f).puff(previous.lerp(position, partialTick), size * Math.min(1.0f, left * 2.0f), seed);
				return;
			}
			// They tumble, so they look thinner and thicker in turn.
			float turned = 0.6f + 0.4f * Mth.sin((age + partialTick) * 0.9f + phase);
			wind.alpha(1.0f).fleck(previous.lerp(position, partialTick), size * turned * Math.min(1.0f, left * 3.0f), color);
		}
	}

	private static final class Ring {
		private final Vec3 center;
		private final Vec3 u;
		private final Vec3 v;
		private final float radius;
		private final int ticks;
		private final int seed = RANDOM.nextInt(10000);
		private int age;

		private Ring(Vec3 center, Vec3 way, float radius, int ticks) {
			this.center = center;
			this.u = way.cross(Math.abs(way.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
			this.v = way.cross(u);
			this.radius = radius;
			this.ticks = ticks;
		}

		private void draw(WindPuffs wind, float partialTick) {
			float share = Math.min(1.0f, (age + partialTick) / ticks);
			float rest = 1.0f - share;
			float reach = radius * (1.0f - rest * rest * rest);
			float size = Math.min(0.3f, 0.05f + 0.06f * radius) * (0.35f + 0.65f * rest);
			wind.alpha(1.0f);
			for (int band = 0; band < 2; band++) {
				float out = reach * (1.0f - 0.3f * band);
				float turn = (band == 0 ? 0.9f : -0.7f) * share;
				wind.strand(round -> {
					float angle = round * Mth.TWO_PI + turn;
					return center.add(u.scale(Mth.cos(angle) * out)).add(v.scale(Mth.sin(angle) * out));
				}, 0.0f, 1.0f, 10 + Math.round(5 * radius) - 4 * band, size * (1.0f - 0.35f * band), 0.0f, seed + band * 977);
			}
		}
	}
}
