package com.elementalmod.client.render;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Loose water, blood or lava that falls: drips from streams, and the puffs and drops of a splash. */
public final class WaterDrops {
	private static final int MAX_DROPS = 500;
	private static final double GRAVITY = 0.045;
	private static final double DRAG = 0.96;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Drop> DROPS = new ArrayList<>();

	private WaterDrops() {
	}

	public static void reset() {
		DROPS.clear();
	}

	public static void drip(Vec3 position, Vec3 velocity) {
		add(new Drop(position, velocity.add(spread(0.05)), 0.018f + RANDOM.nextFloat() * 0.022f, false));
	}

	/** The same with blood. */
	public static void bleed(Vec3 position, Vec3 velocity) {
		Drop drop = new Drop(position, velocity.add(spread(0.05)), 0.022f + RANDOM.nextFloat() * 0.026f, false);
		drop.kind = Kind.BLOOD;
		add(drop);
	}

	/** The same with lava. */
	public static void dripLava(Vec3 position, Vec3 velocity, float size) {
		Drop drop = new Drop(position, velocity.add(spread(0.04)), size * (0.7f + 0.6f * RANDOM.nextFloat()), false);
		drop.kind = Kind.LAVA;
		add(drop);
	}

	/** One loose puff of lava, like spray. */
	public static void sprayLava(Vec3 position, Vec3 velocity, float size) {
		Drop drop = new Drop(position, velocity, size, true);
		drop.kind = Kind.LAVA;
		add(drop);
	}

	/** Lava bursting outward from a point, like burst. */
	public static void burstLava(Vec3 center, int puffs, double speed, float size) {
		int before = DROPS.size();
		burst(center, puffs, speed, size);
		DROPS.subList(before, DROPS.size()).forEach(drop -> drop.kind = Kind.LAVA);
	}

	/** Blood bursting outward from a point, like burst. */
	public static void burstBlood(Vec3 center, int puffs, double speed, float size) {
		int before = DROPS.size();
		burst(center, puffs, speed, size);
		DROPS.subList(before, DROPS.size()).forEach(drop -> drop.kind = Kind.BLOOD);
	}

	/** One loose puff. The size is its radius in blocks. */
	public static void spray(Vec3 position, Vec3 velocity, float size) {
		add(new Drop(position, velocity, size, true));
	}

	/** Water bursting outward from a point. The size is the radius of its largest puffs, in blocks. */
	public static void burst(Vec3 center, int puffs, double speed, float size) {
		burst(center, 0.0, puffs, speed, size);
	}

	/** The same, but from the skin of a ball with the given radius. */
	public static void burst(Vec3 middle, double radius, int puffs, double speed, float size) {
		for (int i = 0; i < puffs; i++) {
			Vec3 center = middle.add(WaterBlobs.onBall(i, puffs).scale(radius));
			Vec3 away = WaterBlobs.onBall(i, puffs).scale(speed * (0.5 + 0.5 * RANDOM.nextDouble()));
			add(new Drop(center.add(away), away.add(0.0, speed * 0.5, 0.0), size * (0.5f + 0.5f * RANDOM.nextFloat()), true));
			for (int drop = 0; drop < 2; drop++) {
				add(new Drop(center.add(away), away.scale(1.4).add(spread(speed)).add(0.0, speed * 0.7, 0.0),
						size * 0.15f + RANDOM.nextFloat() * size * 0.12f, false));
			}
		}
	}

	public static void tick(Minecraft client) {
		if (client.level != null && !client.isPaused()) {
			DROPS.removeIf(drop -> !drop.move(client.level));
		}
	}

	public static void render(WorldRenderContext context) {
		if (DROPS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		WaterBlobs water = WaterBlobs.at(buffers, DROPS.getFirst().start);
		WaterBlobs blood = WaterBlobs.blood(buffers, DROPS.getFirst().start);
		WaterBlobs lava = WaterBlobs.lava(buffers);
		DROPS.forEach(drop -> drop.draw(switch (drop.kind) {
			case WATER -> water;
			case BLOOD -> blood;
			case LAVA -> lava;
		}, partialTick));
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	private static void add(Drop drop) {
		if (DROPS.size() < MAX_DROPS) {
			DROPS.add(drop);
		}
	}

	private static Vec3 spread(double width) {
		return new Vec3(RANDOM.nextDouble() - 0.5, RANDOM.nextDouble() - 0.5, RANDOM.nextDouble() - 0.5).scale(width);
	}

	private enum Kind {
		WATER, BLOOD, LAVA
	}

	private static final class Drop {
		private final float size;
		private final boolean puff;
		private final int seed = RANDOM.nextInt();
		private final int lifetime;
		/** Gives the light. Later on the drop may be below the ground, where it is dark. */
		private final Vec3 start;
		private Vec3 position;
		private Vec3 previous;
		private Vec3 velocity;
		private int age;
		private Kind kind = Kind.WATER;

		private Drop(Vec3 position, Vec3 velocity, float size, boolean puff) {
			this.start = position;
			this.position = position;
			this.previous = position;
			this.velocity = velocity;
			this.size = size;
			this.puff = puff;
			this.lifetime = (puff ? 9 : 22) + RANDOM.nextInt(8);
		}

		private boolean move(ClientLevel level) {
			previous = position;
			position = position.add(velocity);
			velocity = velocity.scale(DRAG).add(0.0, -GRAVITY, 0.0);
			BlockPos block = BlockPos.containing(position);
			boolean landed = !puff && level.getBlockState(block).isCollisionShapeFullBlock(level, block);
			return ++age < lifetime && !landed;
		}

		private void draw(WaterBlobs water, float partialTick) {
			float left = 1.0f - (age + partialTick) / lifetime;
			Vec3 center = previous.lerp(position, partialTick);
			if (puff) {
				if (kind == Kind.LAVA) {
					// It cools on its way.
					water.shaded(center, size * Mth.sqrt(Math.max(0.0f, left)), seed, 0.25f + 0.75f * left - 0.25f * WaterBlobs.random(seed, 8));
					return;
				}
				water.blob(center, size * Mth.sqrt(Math.max(0.0f, left)), seed);
			} else {
				water.drop(center, size * Math.min(1.0f, Math.max(0.0f, left) * 4.0f), seed);
			}
		}
	}
}
