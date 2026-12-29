package com.elementalmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/** Loose metal: sparks that fly, hop and cool down, broken plates and splinters that tumble, and rings of heat on the ground. */
public final class SteelBits {
	private static final int MOST = 900;
	private static final double GRAVITY = 0.045;
	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Bit> BITS = new ArrayList<>();
	private static final List<Ring> RINGS = new ArrayList<>();

	private SteelBits() {
	}

	public static void reset() {
		BITS.clear();
		RINGS.clear();
	}

	public static float chance() {
		return RANDOM.nextFloat();
	}

	public static Vec3 spread(double wide) {
		return new Vec3(RANDOM.nextDouble() - 0.5, RANDOM.nextDouble() - 0.5, RANDOM.nextDouble() - 0.5).scale(2.0 * wide);
	}

	public static void spark(Vec3 place, Vec3 velocity, float size, int ticks) {
		add(new Bit(place, velocity, size, 0.0f, 0.0f, ticks, 1.0f));
	}

	/** Sparks to all sides. */
	public static void sparks(Vec3 place, int count, double speed) {
		for (int i = 0; i < count; i++) {
			Vec3 way = spread(1.0).add(0.0, 0.35, 0.0).normalize();
			spark(place, way.scale(speed * (0.35 + 0.9 * RANDOM.nextDouble())), 0.018f + 0.014f * RANDOM.nextFloat(), 9 + RANDOM.nextInt(12));
		}
	}

	/** A plate or a splinter that tumbles away. */
	public static void piece(Vec3 place, Vec3 velocity, float width, float height, float thick, int ticks, float heat) {
		add(new Bit(place, velocity, width, height, thick, ticks, heat));
	}

	/** Splinters of something that breaks. */
	public static void splinters(Vec3 place, int count, double wide, double speed, float size, float heat) {
		for (int i = 0; i < count; i++) {
			Vec3 way = spread(1.0).add(0.0, 0.4, 0.0).normalize();
			piece(place.add(way.scale(wide * RANDOM.nextDouble())), way.scale(speed * (0.4 + 0.8 * RANDOM.nextDouble())), size * (0.3f + 0.4f * RANDOM.nextFloat()),
					size * (0.8f + 0.9f * RANDOM.nextFloat()), 0.0f, 16 + RANDOM.nextInt(12), heat * (0.6f + 0.5f * RANDOM.nextFloat()));
		}
	}

	/** A ring of heat that runs outward over the ground. */
	public static void ring(Vec3 center, double from, double to, int ticks, double width) {
		RINGS.add(new Ring(center, from, to, ticks, width));
	}

	private static void add(Bit bit) {
		if (BITS.size() < MOST) {
			BITS.add(bit);
		}
	}

	public static void tick(Minecraft client) {
		if (client.level != null && !client.isPaused()) {
			BITS.removeIf(bit -> !bit.tick(client.level));
			RINGS.removeIf(ring -> ++ring.age >= ring.ticks);
		}
	}

	public static void render(WorldRenderContext context) {
		if (BITS.isEmpty() && RINGS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		Steel steel = Steel.in(buffers);
		PoseStack pose = new PoseStack();
		BITS.forEach(bit -> bit.draw(steel, pose, partialTick));
		buffers.endBatch(Steel.RENDER_TYPE);
		if (!RINGS.isEmpty()) {
			Steel glow = Steel.fading(buffers);
			RINGS.forEach(ring -> ring.draw(glow, partialTick));
			buffers.endBatch(Steel.FADING_TYPE);
		}
	}

	private static final class Ring {
		private static final int SEGMENTS = 72;
		private final Vec3 center;
		private final double from;
		private final double to;
		private final int ticks;
		private final double width;
		private int age;

		private Ring(Vec3 center, double from, double to, int ticks, double width) {
			this.center = center;
			this.from = from;
			this.to = to;
			this.ticks = ticks;
			this.width = width;
		}

		/** A thin, glowing line with a faint sheet behind it. It gets thinner and cooler as it runs out. */
		private void draw(Steel steel, float partialTick) {
			float share = Mth.clamp((age + partialTick) / ticks, 0.0f, 1.0f);
			float left = 1.0f - share;
			double radius = Mth.lerp(1.0f - left * left, from, to);
			Vec3[] places = new Vec3[SEGMENTS + 1];
			Vec3[] across = new Vec3[SEGMENTS + 1];
			for (int layer = 0; layer < 3; layer++) {
				double wide = width * (0.25 + 0.75 * left) * (layer == 0 ? 1.3 : layer == 1 ? 0.6 : 0.2);
				steel.heat(0.4f + 0.6f * left - 0.15f * (2 - layer)).alpha(Math.min(1.0f, 1.6f * left) * (layer == 0 ? 0.22f : layer == 1 ? 0.4f : 1.0f));
				for (int i = 0; i <= SEGMENTS; i++) {
					double angle = Mth.TWO_PI * i / SEGMENTS;
					Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
					// All of them end at the same edge.
					places[i] = center.add(out.scale(radius - wide)).add(0.0, 0.012 * layer, 0.0);
					across[i] = out.scale(wide).add(0.0, 0.3 * wide * left, 0.0);
				}
				steel.band(places, across, Steel.WHITE);
			}
		}
	}

	private static final class Bit {
		private final float width;
		/** 0 for a spark. */
		private final float height;
		/** 0 for a splinter. */
		private final float thick;
		private final int life;
		private final float heat;
		private final Quaternionf start = new Quaternionf().rotationXYZ(RANDOM.nextFloat() * 6.0f, RANDOM.nextFloat() * 6.0f, RANDOM.nextFloat() * 6.0f);
		private final Vec3 axis = spread(1.0).add(0.01, 0.0, 0.0).normalize();
		private float spin = 0.25f + 0.4f * RANDOM.nextFloat();
		private float turned;
		private float oldTurned;
		private Vec3 place;
		private Vec3 before;
		private Vec3 velocity;
		private int age;

		private Bit(Vec3 place, Vec3 velocity, float width, float height, float thick, int life, float heat) {
			this.place = place;
			this.before = place;
			this.velocity = velocity;
			this.width = width;
			this.height = height;
			this.thick = thick;
			this.life = life;
			this.heat = heat;
		}

		private boolean tick(ClientLevel level) {
			before = place;
			oldTurned = turned;
			turned += spin;
			velocity = velocity.scale(0.97).subtract(0.0, height == 0.0f ? 0.7 * GRAVITY : GRAVITY, 0.0);
			Vec3 next = place.add(velocity);
			BlockPos pos = BlockPos.containing(next);
			if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
				boolean falls = velocity.y < 0.0;
				velocity = new Vec3(velocity.x * 0.55, falls ? -velocity.y * 0.4 : velocity.y, velocity.z * 0.55);
				spin *= 0.6f;
				next = falls ? new Vec3(place.x, Math.max(place.y, pos.getY() + 1.02), place.z) : place;
			}
			place = next;
			return ++age < life;
		}

		private void draw(Steel steel, PoseStack pose, float partialTick) {
			float over = Mth.clamp((age + partialTick) / life, 0.0f, 1.0f);
			Vec3 at = before.lerp(place, partialTick);
			if (height == 0.0f) {
				steel.heat(Mth.lerp(over, 1.0f, 0.35f));
				Vec3 tail = velocity.lengthSqr() < 0.0016 ? new Vec3(0.0, 0.03, 0.0) : velocity.scale(0.9);
				steel.streak(at.subtract(tail), at, width * (1.0f - 0.7f * over));
				return;
			}
			float left = Math.min(1.0f, 4.0f * (1.0f - over));
			steel.heat(heat * (1.0f - over)).lit(at);
			pose.pushPose();
			steel.moveTo(pose, at);
			pose.mulPose(new Quaternionf().rotationAxis(Mth.lerp(partialTick, oldTurned, turned), (float) axis.x, (float) axis.y, (float) axis.z).mul(start));
			if (thick == 0.0f) {
				steel.splinter(pose, height * left, width * left);
			} else {
				steel.box(pose, width * left, height * left, thick * left, Steel.RIVETED);
			}
			pose.popPose();
		}
	}
}
