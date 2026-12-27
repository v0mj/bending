package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.WaterSurfEntity;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the water a surfer rides on: a broad crest under the feet that narrows into a tail. The tail
 * follows the way the surfer came, so it stands upright at rest and sweeps out behind at speed. Also
 * turns the surfer side-on. Their stance itself is a clip of BendingAnimations.
 */
public final class WaterSurfEffect {
	/** How many ticks the end of the tail is behind the rider. */
	private static final int TAIL_TICKS = 9;
	private static final int TAIL_PUFFS = 210;
	private static final int CREST_PUFFS = 64;
	private static final int BOW_PUFFS = 20;
	private static final int FOAM_FLECKS = 70;
	private static final float FORM_TICKS = 11.0f;
	/** Lets puffs close to the rider's own eyes stay large enough to touch each other. */
	private static final float CLOSE_LIMIT = 0.17f;
	/** Degrees the body turns out of the riding direction. */
	private static final float STANCE_TURN = 55.0f;
	/** Degrees the whole body leans, at most: ahead at full speed, and into curves. The stance adds its own. */
	private static final float FORWARD_LEAN = 4.0f;
	private static final float CURVE_LEAN = 12.0f;
	private static final int SOUND_INTERVAL_TICKS = 18;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final Map<WaterSurfEntity, Ride> RIDES = new HashMap<>();

	private WaterSurfEffect() {
	}

	public static void reset() {
		RIDES.clear();
	}

	public static boolean isSurfing(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof WaterSurfEntity;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		if (client.player.getVehicle() instanceof WaterSurfEntity surf) {
			surf.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping);
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof WaterSurfEntity surf) {
				RIDES.computeIfAbsent(surf, Ride::new).tick();
			}
		}
	}

	public static void onRemoved(WaterSurfEntity surf) {
		Ride ride = RIDES.remove(surf);
		if (ride != null) {
			for (int i = 0; i < 5; i++) {
				float share = i / 4.0f;
				WaterDrops.burst(ride.spine(share, 1.0f), 0.6 * width(share), 18, 0.13, 0.34f * width(share));
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (RIDES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		RIDES.values().forEach(ride -> ride.draw(buffers, partialTick));
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	/** Turns the body side-on to the way it rides, and leans it into curves. */
	public static void turnBody(Entity rider, PoseStack pose, float bodyYaw, float partialTick) {
		Ride ride = rideOf(rider);
		if (ride == null) {
			return;
		}
		float toHeading = Mth.wrapDegrees(bodyYaw - Mth.rotLerp(partialTick, ride.oldHeading, ride.heading));
		Quaternionf turn = Axis.YP.rotationDegrees(toHeading)
				.mul(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, ride.oldLean, ride.lean)))
				.mul(Axis.XP.rotationDegrees(-FORWARD_LEAN * ride.speed))
				.mul(Axis.YP.rotationDegrees(STANCE_TURN));
		pose.mulPose(turn);
		ride.headTurn = toHeading + STANCE_TURN;
		// What the lean adds to the turn, taken back. The model is upside down, which flips two of the axes.
		Quaternionf level = turn.invert().mul(Axis.YP.rotationDegrees(ride.headTurn));
		ride.level.set(-level.x, -level.y, level.z, level.w);
	}

	/** The eyes stay on the way ahead while the body stands side-on. */
	public static void turnHead(Entity rider, HumanoidModel<?> model) {
		Ride ride = rideOf(rider);
		if (ride == null) {
			return;
		}
		float headYaw = Mth.wrapDegrees(model.head.yRot * Mth.RAD_TO_DEG + ride.headTurn);
		model.head.yRot = Mth.clamp(headYaw, -85.0f, 85.0f) * Mth.DEG_TO_RAD;
		model.hat.copyFrom(model.head);
	}

	/** Turns the head of a surfer upright again, however far the body leans. */
	static Quaternionf headLevel(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? new Quaternionf() : new Quaternionf(ride.level);
	}

	/** Where the body faces as it is drawn, surfing or not. */
	public static float bodyYaw(LivingEntity rider, float partialTick) {
		Ride ride = rideOf(rider);
		return ride == null ? Mth.rotLerp(partialTick, rider.yBodyRotO, rider.yBodyRot)
				: Mth.rotLerp(partialTick, ride.oldHeading, ride.heading) - STANCE_TURN;
	}

	/** How much wider the view gets at speed. */
	public static float fieldOfView(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? 1.0f : 1.0f + 0.14f * ride.speed;
	}

	@Nullable
	private static Ride rideOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof WaterSurfEntity surf
				&& !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? RIDES.get(surf) : null;
	}

	/** Radius of the water from the crest, 0, to the end of the tail, 1. */
	private static float width(float share) {
		return Mth.lerp((float) Math.pow(share, 0.75), 0.98f, 0.3f) + 0.22f * (float) Math.exp((share - 1.0f) * 9.0f);
	}

	private static double spread(double width) {
		return (RANDOM.nextDouble() - 0.5) * width;
	}

	/** Where the rider was at one tick, and the height of the surface under them. */
	private record Trace(Vec3 feet, double ground) {
	}

	private static final class Ride {
		private final WaterSurfEntity surf;
		/** The newest first. */
		private final List<Trace> way = new ArrayList<>();
		private int age;
		private float heading;
		private float oldHeading;
		private float lean;
		private float oldLean;
		/** 0 at rest, 1 at full speed on water. */
		private float speed;
		private float headTurn;
		private final Quaternionf level = new Quaternionf();

		private Ride(WaterSurfEntity surf) {
			this.surf = surf;
			heading = surf.getYRot();
			oldHeading = heading;
		}

		private void tick() {
			age++;
			Vec3 feet = surf.position();
			WaterSurfEntity.Surface below = surf.surfaceBelow(feet);
			double ground = below == null ? feet.y - 4.0 : below.y();
			if (!way.isEmpty()) {
				// Steps in the ground must not make the tail jump.
				ground = Mth.lerp(0.4, way.getFirst().ground, ground);
			}
			way.addFirst(new Trace(feet, ground));
			if (way.size() > TAIL_TICKS + 2) {
				way.removeLast();
			}

			Vec3 motion = surf.motion();
			float pace = (float) (motion.horizontalDistance() / WaterSurfEntity.SPEED_ON_WATER);
			speed += (Math.min(1.0f, pace) - speed) * 0.25f;
			Entity rider = surf.getFirstPassenger();
			float target = rider == null ? heading : rider.getYRot();
			if (pace > 0.15f && motion.dot(Vec3.directionFromRotation(0.0f, target)) > -0.05) {
				target = (float) (Mth.atan2(-motion.x, motion.z) * Mth.RAD_TO_DEG);
			}
			float turn = Mth.wrapDegrees(target - heading);
			oldHeading = heading;
			heading += turn * 0.25f;
			oldLean = lean;
			lean += (Mth.clamp(turn * 0.6f, -CURVE_LEAN, CURVE_LEAN) * speed - lean) * 0.3f;

			spray(below != null && below.water());
			if (age % SOUND_INTERVAL_TICKS == 1) {
				surf.level().playLocalSound(feet.x, feet.y, feet.z, ModSounds.SURF_RIDE, SoundSource.PLAYERS,
						0.3f + 0.6f * speed, 0.85f + 0.35f * speed + (float) spread(0.1), false);
			}
		}

		/** Water torn off the tail, and the wake where it runs over the surface. */
		private void spray(boolean onWater) {
			Vec3 drag = surf.motion().scale(0.35);
			for (int i = 0; i < 2 + Math.round(3 * speed); i++) {
				float share = RANDOM.nextFloat();
				double wide = 2.0 * width(share);
				WaterDrops.drip(spine(share, 1.0f).add(spread(wide), spread(wide), spread(wide)), drag.add(0.0, 0.05, 0.0));
			}
			Vec3 base = spine(1.0f, 1.0f);
			Vec3 ahead = Vec3.directionFromRotation(0.0f, heading);
			Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
			if (speed > 0.2f) {
				for (int way = -1; way <= 1; way += 2) {
					Vec3 out = side.scale(way * (0.07 + 0.09 * speed));
					WaterDrops.spray(base.add(side.scale(0.35 * way)).add(ahead.scale(spread(0.8))),
							out.add(0.0, 0.1 + 0.08 * RANDOM.nextDouble(), 0.0), 0.14f + 0.14f * speed * RANDOM.nextFloat());
				}
			}
			if (onWater) {
				for (int i = 0; i < 3; i++) {
					surf.level().addParticle(ParticleTypes.SPLASH, base.x + spread(1.2), base.y + 0.1, base.z + spread(1.2), 0.0, 0.0, 0.0);
				}
			}
		}

		/** The rider's trace some ticks ago. */
		private Trace trace(float ticksAgo, float partialTick) {
			float index = Mth.clamp(ticksAgo + 1.0f - partialTick, 0.0f, way.size() - 1.0f);
			Trace newer = way.get(Mth.floor(index));
			Trace older = way.get(Mth.ceil(index));
			float between = index - Mth.floor(index);
			return new Trace(newer.feet.lerp(older.feet, between), Mth.lerp(between, newer.ground, older.ground));
		}

		/** The middle of the water, from the crest, 0, to the end of the tail, 1. */
		private Vec3 spine(float share, float partialTick) {
			Trace now = trace(0.0f, partialTick);
			Trace then = trace(TAIL_TICKS * (float) Math.pow(share, 1.35), partialTick);
			double y = Mth.lerp(Math.pow(share, 1.1), now.feet.y - 0.45, Math.min(then.ground + 0.1, now.feet.y - 0.45));
			return new Vec3(then.feet.x, y, then.feet.z);
		}

		private void draw(MultiBufferSource buffers, float partialTick) {
			if (way.isEmpty()) {
				return;
			}
			float ticks = age + partialTick;
			float time = ticks / 20.0f;
			Trace now = trace(0.0f, partialTick);
			WaterBlobs water = WaterBlobs.at(buffers, now.feet);
			water.closeLimit(CLOSE_LIMIT);

			// Puffs climb from the end of the tail to the crest. Each keeps its number, and with it its shade.
			float flow = time * TAIL_PUFFS * 0.75f;
			int passed = Mth.floor(flow);
			for (int slot = 0; slot < TAIL_PUFFS; slot++) {
				float share = 1.0f - (slot + flow - passed) / TAIL_PUFFS;
				int seed = slot - passed;
				float wide = width(share);
				double tall = WaterBlobs.random(seed, 3) * 2.0 - 1.0;
				double ring = Math.sqrt(1.0 - tall * tall);
				float angle = Mth.TWO_PI * WaterBlobs.random(seed, 4) + time * 3.4f;
				double out = wide * (0.35 + 0.65 * Math.sqrt(WaterBlobs.random(seed, 5)));
				Vec3 place = spine(share, partialTick).add(Mth.cos(angle) * ring * out, tall * out * 0.75, Mth.sin(angle) * ring * out);
				float size = wide * (0.26f + 0.2f * WaterBlobs.random(seed, 6)) * Math.min(1.0f, Math.min((1.0f - share) * 9.0f, share * 14.0f));
				form(water, now, place, size, ticks, seed);
			}

			float yaw = Mth.rotLerp(partialTick, oldHeading, heading);
			Vec3 ahead = Vec3.directionFromRotation(0.0f, yaw);
			Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
			Vec3 middle = now.feet.add(0.0, -0.22, 0.0);
			for (int i = 0; i < CREST_PUFFS; i++) {
				Vec3 ball = WaterBlobs.onBall(i, CREST_PUFFS).yRot(time * 1.6f);
				// The front stretches out like the nose of a board.
				double along = ball.z * (1.05 + (ball.z > 0.0 ? 0.85 * speed : 0.0));
				double bob = 0.05 * Mth.sin(time * 5.0f + i * 1.9f);
				Vec3 place = middle.add(ahead.scale(along)).add(side.scale(ball.x * 1.0)).add(0.0, ball.y * 0.3 + bob, 0.0);
				form(water, now, place, 0.25f + 0.12f * WaterBlobs.random(i, 7), ticks, i * 7 + 3000);
			}

			// The bow wave curls up around the front.
			for (int i = 0; i < BOW_PUFFS && speed > 0.05f; i++) {
				float angle = (i / (BOW_PUFFS - 1.0f) - 0.5f) * 2.7f;
				double front = Mth.cos(angle);
				double reach = 1.15 + 0.95 * speed * front;
				double lift = speed * (0.2 + 0.16 * front + 0.07 * Mth.sin(time * 7.0f + i * 1.3f));
				Vec3 out = ahead.scale(front * reach).add(side.scale(Mth.sin(angle) * 1.2));
				water.blob(now.feet.add(out).add(0.0, lift - 0.22, 0.0), 0.27f * speed, i * 5 + 4000);
			}
			// Its edge breaks into small flecks of foam that run back along both sides and fade.
			for (int i = 0; i < FOAM_FLECKS && speed > 0.05f; i++) {
				float run = WaterBlobs.random(i, 11) + time * (0.9f + 0.7f * WaterBlobs.random(i, 12));
				int seed = i + 100 * Mth.floor(run) + 5000;
				float gone = run - Mth.floor(run);
				float angle = (i % 2 == 0 ? 1.0f : -1.0f) * (0.35f * WaterBlobs.random(seed, 13) + 1.3f * gone);
				double front = Mth.cos(angle);
				double reach = 1.2 + 0.95 * speed * front + 0.22 * WaterBlobs.random(seed, 14);
				double lift = speed * (0.14 + 0.18 * front) + 0.16 * (WaterBlobs.random(seed, 15) - 0.6);
				Vec3 out = ahead.scale(front * reach).add(side.scale(Mth.sin(angle) * (1.22 + 0.2 * WaterBlobs.random(seed, 14))));
				float size = (0.04f + 0.08f * WaterBlobs.random(seed, 16)) * speed * Mth.sin(Mth.PI * Math.min(1.0f, 0.2f + 0.8f * gone));
				water.foam(now.feet.add(out).add(0.0, lift, 0.0), size, seed);
			}
		}

		/** At first the puffs spiral in from a wide ring on the ground. */
		private void form(WaterBlobs water, Trace now, Vec3 place, float size, float ticks, int seed) {
			float joined = Mth.clamp(ticks / FORM_TICKS * 1.7f - 0.7f * WaterBlobs.random(seed, 9), 0.0f, 1.0f);
			if (joined < 1.0f) {
				float rest = 1.0f - joined;
				float angle = Mth.TWO_PI * WaterBlobs.random(seed, 10) + ticks * 0.35f;
				Vec3 start = new Vec3(now.feet.x + Mth.cos(angle) * 2.3, now.ground + 0.1, now.feet.z + Mth.sin(angle) * 2.3);
				place = place.lerp(start, rest * rest);
				size *= Math.min(1.0f, joined * 3.0f);
			}
			water.blob(place, size, seed);
		}
	}
}
