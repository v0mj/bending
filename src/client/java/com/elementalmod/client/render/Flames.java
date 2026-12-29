package com.elementalmod.client.render;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.List;

/** Loose flames that rise, cool down from yellow to red and end as smoke, and the sparks that fly from them. */
public final class Flames {
	private static final int MAX_FLAMES = 1500;
	private static final double DRAG = 0.9;
	private static final double STREAM_DRAG = 0.95;
	private static final double RISE = 0.007;
	private static final double SPARK_GRAVITY = 0.022;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Flame> FLAMES = new ArrayList<>();

	private Flames() {
	}

	public static void reset() {
		FLAMES.clear();
	}

	/** One flame that burns out on its way up. */
	public static void flame(Vec3 place, Vec3 velocity, float radius, int ticks) {
		add(new Flame(Kind.FLAME, place, velocity, radius, ticks));
	}

	/** One flame of a jet: it flies far, grows on its way and spreads over whatever it meets. */
	public static void stream(Vec3 place, Vec3 velocity, float radius, int ticks) {
		add(new Flame(Kind.STREAM, place, velocity, radius, ticks));
	}

	public static void smoke(Vec3 place, Vec3 velocity, float radius) {
		add(new Flame(Kind.SMOKE, place, velocity, radius, 22 + RANDOM.nextInt(14)));
	}

	public static void spark(Vec3 place, Vec3 velocity) {
		add(new Flame(Kind.SPARK, place, velocity, 0.03f + 0.03f * RANDOM.nextFloat(), 12 + RANDOM.nextInt(16)));
	}

	/** A spark of lightning. */
	public static void electricSpark(Vec3 place, Vec3 velocity) {
		Flame spark = new Flame(Kind.SPARK, place, velocity, 0.025f + 0.025f * RANDOM.nextFloat(), 6 + RANDOM.nextInt(12));
		spark.electric = true;
		add(spark);
	}

	/** Where lightning strikes: a flash that is gone at once, and sparks to all sides. */
	public static void electricBurst(Vec3 center, int count, float radius) {
		for (int i = 0; i < count; i++) {
			Vec3 out = WaterBlobs.onBall(i, count);
			double speed = radius * (1.0 - DRAG) * (0.6 + 0.9 * RANDOM.nextDouble());
			if (i % 2 == 0) {
				Flame flash = new Flame(Kind.FLAME, center.add(out.scale(0.2 * radius)), out.scale(speed), radius * (0.12f + 0.1f * RANDOM.nextFloat()), 4 + RANDOM.nextInt(5));
				flash.electric = true;
				add(flash);
			}
			electricSpark(center, out.scale(speed * 2.6).add(0.0, 0.08, 0.0));
		}
	}

	private static void add(Flame flame) {
		if (FLAMES.size() < MAX_FLAMES) {
			FLAMES.add(flame);
		}
	}

	/** Flames, sparks and smoke that fly off to all sides, about as far as the radius. */
	public static void burst(ClientLevel level, Vec3 center, int count, float radius) {
		for (int i = 0; i < count; i++) {
			Vec3 out = WaterBlobs.onBall(i, count);
			double speed = radius * (1.0 - DRAG) * (0.5 + 0.7 * RANDOM.nextDouble());
			flame(center.add(out.scale(0.15 * radius)), out.scale(speed), radius * (0.13f + 0.12f * RANDOM.nextFloat()), 9 + RANDOM.nextInt(9));
			if (i % 2 == 0) {
				spark(center, out.scale(speed * 1.6).add(0.0, 0.08, 0.0));
			}
			if (i % 5 == 0) {
				smoke(center.add(out.scale(0.3 * radius)), out.scale(speed * 0.5).add(0.0, 0.03, 0.0), radius * 0.14f);
			}
		}
		for (int i = 0; i < Math.min(12, count / 4); i++) {
			level.addParticle(ParticleTypes.FLAME, center.x, center.y, center.z,
					spread(0.25), spread(0.25) + 0.05, spread(0.25));
		}
	}

	/** Flames that race outward in a ring. The way is what the ring faces. */
	public static void ring(Vec3 center, Vec3 way, float radius, int count) {
		Vec3 u = way.cross(Math.abs(way.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
		Vec3 v = way.cross(u);
		for (int i = 0; i < count; i++) {
			float angle = i * Mth.TWO_PI / count;
			Vec3 out = u.scale(Mth.cos(angle)).add(v.scale(Mth.sin(angle)));
			flame(center.add(out.scale(0.1 * radius)), out.scale(radius * (1.0 - DRAG) * (1.15 + 0.15 * RANDOM.nextDouble())),
					0.1f + 0.08f * radius, 10 + RANDOM.nextInt(4));
		}
	}

	public static double spread(double width) {
		return (RANDOM.nextDouble() - 0.5) * width;
	}

	public static Vec3 spread3(double width) {
		return new Vec3(spread(width), spread(width), spread(width));
	}

	public static float chance() {
		return RANDOM.nextFloat();
	}

	public static void tick(Minecraft client) {
		if (client.level != null && !client.isPaused()) {
			FLAMES.removeIf(flame -> !flame.move(client.level));
		}
	}

	public static void render(WorldRenderContext context) {
		if (FLAMES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		FLAMES.forEach(flame -> flame.draw(fire, partialTick));
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private enum Kind {
		FLAME, STREAM, SMOKE, SPARK
	}

	private static final class Flame {
		private final Kind kind;
		private final float radius;
		private final int ticks;
		private final int seed = RANDOM.nextInt(1000000);
		private Vec3 position;
		private Vec3 previous;
		private Vec3 velocity;
		private int age;
		private boolean electric;

		private Flame(Kind kind, Vec3 position, Vec3 velocity, float radius, int ticks) {
			this.kind = kind;
			this.position = position;
			this.previous = position;
			this.velocity = velocity;
			this.radius = radius;
			this.ticks = ticks;
		}

		private boolean move(ClientLevel level) {
			previous = position;
			Vec3 next = position.add(velocity);
			if (kind == Kind.STREAM && velocity.lengthSqr() > 0.01) {
				BlockHitResult hit = level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
				if (hit.getType() != HitResult.Type.MISS) {
					// It licks along the wall to all sides.
					Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
					next = hit.getLocation().add(normal.scale(0.12));
					velocity = velocity.subtract(normal.scale(velocity.dot(normal))).scale(0.4).add(spread3(0.35)).add(normal.scale(0.04));
				}
			}
			position = next;
			velocity = switch (kind) {
				case FLAME -> velocity.scale(DRAG).add(0.0, RISE, 0.0);
				case STREAM -> velocity.scale(STREAM_DRAG).add(0.0, RISE * 0.7, 0.0);
				case SMOKE -> velocity.scale(DRAG).add(0.0, RISE * 0.6, 0.0);
				case SPARK -> velocity.scale(0.96).subtract(0.0, SPARK_GRAVITY, 0.0);
			};
			return ++age < ticks;
		}

		private void draw(FirePuffs fire, float partialTick) {
			float share = (age + partialTick) / ticks;
			Vec3 place = previous.lerp(position, partialTick);
			fire.electric(electric).alpha(1.0f);
			switch (kind) {
				case FLAME -> fire.flame(place, radius * Math.min(1.0f, 0.55f + 2.0f * share) * Math.min(1.0f, 1.9f * (1.0f - share)), 0.95f - 0.75f * share, seed);
				case STREAM -> fire.flame(place, radius * (0.22f + 0.95f * share) * Math.min(1.0f, 4.0f * (1.0f - share)), 1.0f - 0.68f * share * share - 0.1f * share, seed);
				case SMOKE -> fire.alpha(0.5f * (1.0f - share)).puff(place, radius * (0.6f + 0.8f * share), 0.0f, seed);
				case SPARK -> fire.spark(place, radius * (1.0f - 0.6f * share), 0.95f - 0.5f * share);
			}
		}
	}
}
