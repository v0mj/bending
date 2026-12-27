package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.WhirlballEntity;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the ball of air somebody rides on: a small cloud of puffs that rolls and whirls, is squashed when
 * it lands and leaves puffs behind. Also leans the rider into the ride.
 */
public final class WhirlballEffect {
	private static final float RADIUS = 0.7f;
	/** The flattest the ball gets, as height. */
	private static final double MIN_HEIGHT = 0.55;
	private static final int PUFFS = 56;
	/** How solid each puff is. Several lie over each other, and together they let about a quarter of the world through. */
	private static final float PUFF_ALPHA = 0.54f;
	private static final float FORM_TICKS = 8.0f;
	/** Degrees the rider leans, at most: ahead at full speed, and into curves. */
	private static final float FORWARD_LEAN = 11.0f;
	private static final float CURVE_LEAN = 20.0f;
	private static final int SOUND_INTERVAL_TICKS = 22;

	private static final Map<WhirlballEntity, Ride> RIDES = new HashMap<>();

	private WhirlballEffect() {
	}

	public static void reset() {
		RIDES.clear();
	}

	public static boolean isRiding(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof WhirlballEntity;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		if (client.player.getVehicle() instanceof WhirlballEntity ball) {
			// A quick tap can be over before the tick looks at the key. Presses from before the ride do not count.
			boolean tapped = false;
			while (client.options.keyJump.consumeClick()) {
				tapped = RIDES.containsKey(ball);
			}
			ball.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping || tapped);
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof WhirlballEntity ball) {
				RIDES.computeIfAbsent(ball, Ride::new).tick(client);
			}
		}
	}

	public static void onRemoved(WhirlballEntity ball) {
		if (RIDES.remove(ball) != null && Minecraft.getInstance().level != null) {
			WindFlecks.burst(Minecraft.getInstance().level, ball.position().add(0.0, -RADIUS, 0.0), new Vec3(0.0, 1.0, 0.0), 26, 0.26, 2.2f);
		}
	}

	public static void render(WorldRenderContext context) {
		if (RIDES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		RIDES.values().forEach(ride -> ride.draw(buffers, partialTick));
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	/** Leans the rider around the middle of the ball, ahead and into curves. */
	public static void turnBody(Entity rider, PoseStack pose, float partialTick) {
		Ride ride = rideOf(rider);
		if (ride != null) {
			pose.translate(0.0f, -RADIUS, 0.0f);
			pose.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, ride.oldLean, ride.lean)));
			pose.mulPose(Axis.XP.rotationDegrees(-FORWARD_LEAN * Mth.lerp(partialTick, ride.oldSpeed, ride.speed)));
			pose.translate(0.0f, RADIUS, 0.0f);
		}
	}

	/** How much wider the view gets at speed. */
	public static float fieldOfView(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? 1.0f : 1.0f + 0.16f * Math.abs(ride.speed);
	}

	@Nullable
	private static Ride rideOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof WhirlballEntity ball
				&& !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? RIDES.get(ball) : null;
	}

	private static final class Ride {
		private final WhirlballEntity ball;
		private int age;
		private float heading;
		private float oldHeading;
		private float lean;
		private float oldLean;
		/** 1 at full speed ahead, negative on the way back. */
		private float speed;
		private float oldSpeed;
		/** How far the ball has rolled, in radians. */
		private float roll;
		private float oldRoll;
		/** Room between the rider and the ground. */
		private double room = RADIUS;
		private double oldRoom = RADIUS;

		private Ride(WhirlballEntity ball) {
			this.ball = ball;
			heading = ball.getYRot();
			oldHeading = heading;
		}

		private void tick(Minecraft client) {
			age++;
			Vec3 feet = ball.position();
			Vec3 motion = ball.motion();
			oldHeading = heading;
			oldLean = lean;
			oldSpeed = speed;
			oldRoll = roll;
			oldRoom = room;
			Entity rider = ball.getFirstPassenger();
			float turn = rider == null ? 0.0f : Mth.wrapDegrees(rider.getYRot() - heading);
			heading += turn * 0.5f;
			Vec3 ahead = Vec3.directionFromRotation(0.0f, heading);
			Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
			speed += ((float) (motion.dot(ahead) / WhirlballEntity.SPEED) - speed) * 0.3f;
			float drift = (float) (motion.dot(side) / WhirlballEntity.SPEED);
			lean += (Mth.clamp(turn * 1.1f * Math.abs(speed) + drift * CURVE_LEAN, -CURVE_LEAN, CURVE_LEAN) - lean) * 0.25f;
			roll += 0.1f + (float) motion.dot(ahead) * 0.8f;
			WhirlballEntity.Surface below = ball.surfaceBelow(feet);
			room = below == null ? 12.0 : feet.y - below.y();

			Vec3 middle = feet.add(0.0, -RADIUS, 0.0);
			if (room < 2.0) {
				Vec3 ground = feet.add(WindFlecks.spread(1.4), 0.12 - room, WindFlecks.spread(1.4));
				WindFlecks.puff(ground, ground.subtract(feet).multiply(0.1, 0.0, 0.1).add(0.0, 0.02, 0.0), 0.07f);
				if (oldRoom - room > 0.45) {
					// It comes down hard and blows the air out from under it.
					WindFlecks.burst(client.level, feet.add(0.0, 0.2 - room, 0.0), new Vec3(0.0, 1.0, 0.0), 12, 0.2, 2.0f);
				}
			}
			if (Math.abs(speed) > 0.25f) {
				if (WindFlecks.spread(1.0) > 0.0) {
					client.level.addParticle(ParticleTypes.SMALL_GUST, middle.x + WindFlecks.spread(1.6), middle.y + WindFlecks.spread(1.4), middle.z + WindFlecks.spread(1.6), 0.0, 0.0, 0.0);
				}
				for (int i = 0; i < 2; i++) {
					WindFlecks.puff(middle.subtract(ahead.scale(0.5)).add(WindFlecks.spread(1.0), WindFlecks.spread(0.9), WindFlecks.spread(1.0)), motion.scale(0.25), 0.15f);
				}
			}
			if (age % SOUND_INTERVAL_TICKS == 1) {
				ball.level().playLocalSound(feet.x, feet.y, feet.z, ModSounds.WHIRLBALL_RIDE, SoundSource.PLAYERS,
						0.35f + 0.35f * Math.abs(speed), 0.9f + 0.3f * Math.abs(speed), false);
			}
		}

		private void draw(MultiBufferSource buffers, float partialTick) {
			float ticks = age + partialTick;
			float time = ticks / 20.0f;
			float formed = BendingClip.smooth(ticks / FORM_TICKS);
			Vec3 feet = ball.getPosition(partialTick);
			double gap = Mth.lerp(partialTick, oldRoom, room);
			// Squashed between the rider and the ground, and wider for it.
			double height = Mth.clamp(gap, MIN_HEIGHT, 2.0 * RADIUS);
			double wide = RADIUS * (1.0 + 0.6 * (1.0 - height / (2.0 * RADIUS))) * formed;
			double tall = height * 0.5 * formed;
			Vec3 center = feet.add(0.0, -height * 0.5, 0.0);
			Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, oldHeading, heading));
			Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
			Skin skin = new Skin(center, side, ahead, wide, tall, Mth.lerp(partialTick, oldRoll, roll));
			int seed = ball.getId() * 401;
			WindPuffs wind = WindPuffs.at(buffers, feet);

			// Puffs roll on its skin and make the uneven edge of a cloud. Those on the far side fade out, or the
			// ball would be too thick to look through.
			Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(center).normalize();
			for (int i = 0; i < PUFFS; i++) {
				int id = seed + 100 + i;
				double out = 0.7 + 0.16 * WaterBlobs.random(id, 12) + 0.05 * Mth.sin(time * 5.0f + i * 1.9f);
				// Every third whirls around instead, even while the ball stands still.
				Vec3 place = WaterBlobs.onBall(i, PUFFS).yRot(i % 3 == 0 ? time * 7.0f : 0.0f).scale(out);
				Vec3 puff = i % 3 == 0 ? skin.still(place) : skin.rolled(place);
				float facing = (float) puff.subtract(center).normalize().dot(toCamera);
				wind.alpha(PUFF_ALPHA * BendingClip.smooth((facing + 0.4f) / 0.6f)).puff(puff, (0.2f + 0.16f * WaterBlobs.random(id, 13)) * formed, id);
			}

			// The draft that carries it runs outward over the ground.
			if (gap < 2.2) {
				float strength = (float) Mth.clamp((2.2 - gap) * 2.0, 0.0, 1.0) * formed;
				float phase = Mth.frac(time * 1.6f);
				float reach = 0.6f + 1.0f * phase;
				wind.alpha(0.8f * strength).strand(share -> feet.add(Mth.cos(share * Mth.TWO_PI) * reach, 0.1 - gap, Mth.sin(share * Mth.TWO_PI) * reach),
						0.0f, 1.0f, 14, 0.12f * (1.0f - phase), 0.0f, seed + 20000 + Mth.floor(time * 1.6f) * 50);
			}
		}
	}

	/** Places points of a ball of size 1 on the ball as it is drawn. */
	private record Skin(Vec3 center, Vec3 side, Vec3 ahead, double wide, double tall, float roll) {
		private Vec3 still(Vec3 point) {
			return center.add(side.scale(point.x * wide)).add(ahead.scale(point.z * wide)).add(0.0, point.y * tall, 0.0);
		}

		/** The top moves ahead as it rolls. */
		private Vec3 rolled(Vec3 point) {
			float cos = Mth.cos(roll);
			float sin = Mth.sin(roll);
			return still(new Vec3(point.x, point.y * cos - point.z * sin, point.y * sin + point.z * cos));
		}
	}
}