package com.elementalmod.client.bending;

import com.elementalmod.bending.Ground;
import com.elementalmod.client.render.EarthBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/** Loose pieces of ground. Some fly, tumble and bounce, others are pushed up out of the ground and sink back. */
public final class Rubble {
	private static final int MAX_PIECES = 700;
	private static final double GRAVITY = 0.052;
	private static final double DRAG = 0.985;
	private static final double BOUNCE = 0.34;
	private static final double SEEN_FROM = 72.0;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Piece> PIECES = new ArrayList<>();

	private Rubble() {
	}

	public static void reset() {
		PIECES.clear();
	}

	/** One piece that flies. */
	public static void fling(BlockState state, Vec3 place, Vec3 velocity, float size) {
		add(new Piece(state, place, velocity, size, 26 + RANDOM.nextInt(16), false));
	}

	/** A piece of the surface that is pushed up, stays a while and sinks back. */
	public static void heave(BlockState state, Vec3 surface, float size, int ticks) {
		add(new Piece(state, surface, Vec3.ZERO, size, ticks, true));
	}

	private static void add(Piece piece) {
		if (PIECES.size() < MAX_PIECES) {
			PIECES.add(piece);
		}
	}

	/** Something of earth breaks into pieces that fly to all sides. */
	public static void burst(ClientLevel level, BlockState ground, Vec3 center, int count, double wide, double speed, float size) {
		BlockState inside = Ground.inside(ground);
		for (int i = 0; i < count; i++) {
			Vec3 way = new Vec3(spread(1.0), 0.25 + 0.9 * RANDOM.nextDouble(), spread(1.0)).normalize();
			fling(RANDOM.nextInt(3) == 0 ? ground : inside, center.add(way.scale(wide * RANDOM.nextDouble())), way.scale(speed * (0.45 + 0.75 * RANDOM.nextDouble())),
					size * (0.45f + 0.8f * RANDOM.nextFloat()));
		}
		crumbs(level, ground, center, count * 2, wide, speed);
	}

	/** Broken pieces of the ground in a ring, the way a blow leaves them. */
	public static void crater(BlockState ground, Vec3 center, double radius, float size, int ticks) {
		int count = Mth.ceil(radius * 6.0);
		for (int i = 0; i < count; i++) {
			double angle = (i + 0.7 * RANDOM.nextDouble()) * Mth.TWO_PI / count;
			double far = radius * (0.8 + 0.35 * RANDOM.nextDouble());
			heave(ground, center.add(Math.cos(angle) * far, 0.0, Math.sin(angle) * far), size * (0.7f + 0.6f * RANDOM.nextFloat()), ticks + RANDOM.nextInt(14));
		}
	}

	/** The game's own bits of a broken block. They start above the center, because inside the ground they would be black. */
	public static void crumbs(ClientLevel level, BlockState ground, Vec3 center, int count, double wide, double speed) {
		BlockParticleOption bits = new BlockParticleOption(ParticleTypes.BLOCK, ground);
		for (int i = 0; i < count; i++) {
			level.addParticle(bits, center.x + spread(wide), center.y + 0.1 + wide * 0.6 * RANDOM.nextDouble(), center.z + spread(wide), spread(speed), speed * RANDOM.nextDouble(), spread(speed));
		}
	}

	/** A puff of the game, in a pale tone of what is below the surface. */
	public static void dust(ClientLevel level, BlockState ground, Vec3 place, Vec3 velocity) {
		Particle puff = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.POOF, place.x, place.y, place.z, velocity.x, velocity.y, velocity.z);
		if (puff != null) {
			Vec3 color = Vec3.fromRGB24(Ground.dustColor(level, ground)).scale(0.88 + 0.24 * RANDOM.nextDouble());
			puff.setColor((float) Math.min(1.0, color.x), (float) Math.min(1.0, color.y), (float) Math.min(1.0, color.z));
		}
	}

	/** Between minus and plus this number. */
	static double spread(double width) {
		return width * (2.0 * RANDOM.nextDouble() - 1.0);
	}

	static float chance() {
		return RANDOM.nextFloat();
	}

	public static void tick(Minecraft client) {
		if (client.level != null && !client.isPaused()) {
			PIECES.removeIf(piece -> !piece.tick(client.level));
		}
	}

	public static void render(WorldRenderContext context) {
		if (PIECES.isEmpty()) {
			return;
		}
		Vec3 camera = context.camera().getPosition();
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		PoseStack pose = new PoseStack();
		for (Piece piece : PIECES) {
			if (piece.place.distanceToSqr(camera) < SEEN_FROM * SEEN_FROM) {
				piece.draw(pose, buffers, camera, partialTick);
			}
		}
		buffers.endBatch(EarthBlocks.RENDER_TYPE);
	}

	private static final class Piece {
		private final BlockState state;
		private final float size;
		private final int life;
		/** Whether it only comes up and goes down again. */
		private final boolean heaved;
		private final Quaternionf start;
		private final Vec3 axis;
		private float spin;
		private float turned;
		private float oldTurned;
		private Vec3 place;
		private Vec3 oldPlace;
		private Vec3 velocity;
		private int age;

		private Piece(BlockState state, Vec3 place, Vec3 velocity, float size, int life, boolean heaved) {
			this.state = state;
			this.place = place;
			this.velocity = velocity;
			this.size = size;
			this.life = life;
			this.heaved = heaved;
			oldPlace = place;
			float tilt = heaved ? 0.5f : Mth.PI;
			start = new Quaternionf().rotationYXZ(RANDOM.nextFloat() * Mth.TWO_PI, tilt * (RANDOM.nextFloat() - 0.5f) * 2.0f, tilt * (RANDOM.nextFloat() - 0.5f) * 2.0f);
			axis = new Vec3(spread(1.0), spread(0.3), spread(1.0) + 0.01).normalize();
			spin = heaved ? 0.0f : 0.2f + 0.35f * RANDOM.nextFloat();
		}

		private boolean tick(ClientLevel level) {
			oldPlace = place;
			oldTurned = turned;
			if (!heaved) {
				velocity = velocity.scale(DRAG).subtract(0.0, GRAVITY, 0.0);
				turned += spin;
				Vec3 next = place.add(velocity);
				BlockPos pos = BlockPos.containing(next.x, next.y - size * 0.4, next.z);
				if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
					// It bounces off the ground and soon lies still. Walls only stop it.
					boolean falls = velocity.y < 0.0;
					velocity = new Vec3(velocity.x * 0.6, falls ? -velocity.y * BOUNCE : velocity.y, velocity.z * 0.6);
					if (velocity.y < 0.06) {
						velocity = new Vec3(velocity.x * 0.5, 0.0, velocity.z * 0.5);
						spin *= 0.35f;
					}
					next = falls ? new Vec3(place.x + velocity.x, Math.max(next.y, pos.getY() + 1.0 + size * 0.4), place.z + velocity.z) : place;
				}
				place = next;
			}
			return ++age < life;
		}

		private void draw(PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partialTick) {
			float ticks = age + partialTick;
			// Flying pieces shrink away at the end, the others go back into the ground.
			float left = Mth.clamp((life - ticks) / 8.0f, 0.0f, 1.0f);
			Vec3 at = oldPlace.lerp(place, partialTick);
			if (heaved) {
				float up = Math.min(EarthBlocks.overshoot(ticks / 4.0f), left);
				at = at.add(0.0, size * (0.6 * up - 0.52), 0.0);
				left = 1.0f;
			}
			pose.pushPose();
			pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
			pose.mulPose(new Quaternionf().rotationAxis(Mth.lerp(partialTick, oldTurned, turned), (float) axis.x, (float) axis.y, (float) axis.z).mul(start));
			EarthBlocks.at(pose, buffers, at).box(state, size * left, size * left, size * left);
			pose.popPose();
		}
	}
}
