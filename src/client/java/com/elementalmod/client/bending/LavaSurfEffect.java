package com.elementalmod.client.bending;

import com.elementalmod.bending.Ground;
import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.LavaSheet;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.LavaSurfEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws Lava Surf: the slab, the wave of lava that carries it and the river it leaves. Leans the body too. */
public final class LavaSurfEffect {
	private static final int WAVE_PUFFS = 64;
	private static final int CURL_PUFFS = 34;
	private static final float MOST_ROLL = 22.0f;
	/** How long the river still glows after the ride. */
	private static final float LEFT_TICKS = 30.0f;

	private static final Map<LavaSurfEntity, Ride> RIDES = new HashMap<>();
	/** Rivers whose ride is over. */
	private static final List<Ride> LEFT = new ArrayList<>();

	private LavaSurfEffect() {
	}

	public static void reset() {
		RIDES.clear();
		LEFT.clear();
	}

	public static boolean isSurfing(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof LavaSurfEntity;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		if (client.player.getVehicle() instanceof LavaSurfEntity surf) {
			surf.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping);
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof LavaSurfEntity surf) {
				RIDES.computeIfAbsent(surf, Ride::new).tick(client.level);
			}
		}
		LEFT.removeIf(ride -> ++ride.age - ride.endedAt > LEFT_TICKS);
	}

	public static void onRemoved(LavaSurfEntity surf) {
		GhostLights.remove(surf);
		Ride ride = RIDES.remove(surf);
		ClientLevel level = Minecraft.getInstance().level;
		if (ride != null && level != null) {
			ride.endedAt = ride.age;
			LEFT.add(ride);
			Rubble.burst(level, surf.ground(), surf.position().add(0.0, -0.2, 0.0), 12, 0.7, 0.24, 0.3f);
			WaterDrops.burstLava(surf.position().add(0.0, -0.4, 0.0), 22, 0.16, 0.24f);
		}
	}

	public static void render(WorldRenderContext context) {
		if (RIDES.isEmpty() && LEFT.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		Vec3 camera = context.camera().getPosition();
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		VertexConsumer out = LavaSheet.in(buffers);
		RIDES.values().forEach(ride -> ride.drawRiver(out, camera, partialTick));
		LEFT.forEach(ride -> ride.drawRiver(out, camera, partialTick));
		buffers.endBatch(LavaSheet.RENDER_TYPE);
		if (RIDES.isEmpty()) {
			return;
		}
		PoseStack pose = new PoseStack();
		RIDES.values().forEach(ride -> ride.drawSlab(pose, buffers, camera, partialTick));
		buffers.endBatch(EarthBlocks.RENDER_TYPE);
		WaterBlobs lava = WaterBlobs.lava(buffers);
		RIDES.values().forEach(ride -> ride.drawWave(lava, partialTick));
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	/** The rider leans with the slab. */
	public static void turnBody(Entity rider, PoseStack pose, float bodyYaw, float partialTick) {
		Ride ride = rideOf(rider);
		if (ride != null) {
			pose.mulPose(Axis.YP.rotationDegrees(Mth.wrapDegrees(bodyYaw - Mth.rotLerp(partialTick, ride.oldHeading, ride.heading))));
			pose.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, ride.oldRoll, ride.roll)));
			pose.mulPose(Axis.XP.rotationDegrees(0.5f * Mth.lerp(partialTick, ride.oldPitch, ride.pitch)));
		}
	}

	/** How much wider the view gets at speed. */
	public static float fieldOfView(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? 1.0f : 1.0f + 0.13f * ride.speed;
	}

	@Nullable
	private static Ride rideOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof LavaSurfEntity surf
				&& !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? RIDES.get(surf) : null;
	}

	private static final class Ride {
		private final LavaSurfEntity surf;
		private final LavaSheet river = new LavaSheet();
		private int age;
		private int endedAt = -1;
		private Vec3 lastBed;
		private float speed;
		private float heading;
		private float oldHeading;
		private float roll;
		private float oldRoll;
		/** Degrees the front is up. */
		private float pitch;
		private float oldPitch;

		private Ride(LavaSurfEntity surf) {
			this.surf = surf;
			heading = surf.getYRot();
			oldHeading = heading;
		}

		private void tick(ClientLevel level) {
			age++;
			oldHeading = heading;
			oldRoll = roll;
			oldPitch = pitch;
			Vec3 motion = surf.motion();
			float pace = (float) motion.horizontalDistance();
			speed = Mth.lerp(0.25f, speed, Math.min(1.0f, (float) (pace / LavaSurfEntity.SPEED)));
			Entity rider = surf.getFirstPassenger();
			float goal = rider == null ? heading : rider.getYRot();
			if (pace > 0.1f && motion.dot(Vec3.directionFromRotation(0.0f, goal)) > -0.05) {
				goal = (float) (Mth.atan2(-motion.x, motion.z) * Mth.RAD_TO_DEG);
			}
			float turn = Mth.wrapDegrees(goal - heading);
			heading += turn * 0.3f;
			roll = Mth.lerp(0.3f, roll, Mth.clamp(turn * 1.1f, -MOST_ROLL, MOST_ROLL) * speed);
			pitch = Mth.lerp(0.25f, pitch, 5.0f * speed + Mth.clamp((float) motion.y * 60.0f, -24.0f, 26.0f));

			LavaSurfEntity.Surface below = surf.surfaceBelow(surf.position());
			boolean onGround = below != null && surf.getY() - below.y() < LavaSurfEntity.HEIGHT + 0.6;
			if (onGround) {
				Vec3 bed = new Vec3(surf.getX(), below.y(), surf.getZ());
				// Between two ticks it goes further than one stamp is wide at its narrow places.
				int steps = lastBed == null || lastBed.distanceTo(bed) > 4.0 ? 1 : 1 + Mth.floor(lastBed.distanceTo(bed) / 0.35);
				for (int i = 1; i <= steps; i++) {
					river.pour(level, steps == 1 ? bed : lastBed.lerp(bed, i / (double) steps), LavaSurfEntity.RIVER_RADIUS, age);
				}
				lastBed = bed;
			} else {
				lastBed = null;
			}
			river.dropOlder(age - surf.riverTicks());
			Molten.simmer(level, river, 0.5f);
			GhostLights.put(surf, BlockPos.containing(surf.position().add(0.0, 0.3, 0.0)), 12);
			spray(onGround);
		}

		private void spray(boolean onGround) {
			Vec3 ahead = Vec3.directionFromRotation(0.0f, heading);
			Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
			Vec3 middle = surf.position().add(0.0, -0.4, 0.0);
			if (!onGround) {
				WaterDrops.dripLava(middle.add(side.scale(Rubble.spread(0.6))).add(ahead.scale(Rubble.spread(0.8))), surf.motion().scale(0.5), 0.08f);
				return;
			}
			for (int hand = -1; hand <= 1; hand += 2) {
				if (Rubble.chance() < 0.25f + 0.75f * speed) {
					// Both sides throw it up like the bow of a boat.
					WaterDrops.sprayLava(middle.add(ahead.scale(0.75)).add(side.scale(0.55 * hand)), side.scale(hand * (0.08 + 0.08 * speed)).add(surf.motion().scale(0.55)).add(0.0, 0.1 + 0.12 * speed * Rubble.chance(), 0.0),
							0.11f + 0.12f * speed);
					WaterDrops.dripLava(middle.add(ahead.scale(0.6)).add(side.scale(0.7 * hand)), side.scale(hand * 0.15).add(surf.motion().scale(0.5)).add(0.0, 0.2 * speed + 0.05, 0.0), 0.05f);
				}
			}
			if (speed > 0.3f && age % 2 == 0) {
				Flames.flame(middle.subtract(ahead.scale(0.9)).add(side.scale(Rubble.spread(0.6))), new Vec3(0.0, 0.05, 0.0), 0.2f, 12);
			}
		}

		private void drawRiver(VertexConsumer out, Vec3 camera, float partialTick) {
			float now = age + partialTick;
			float ended = endedAt < 0 ? 0.0f : (now - endedAt) / LEFT_TICKS;
			river.draw(out, camera, now, cell -> {
				float heat = Molten.cooling(now - cell.born(), surf.riverTicks());
				return ended <= 0.0f ? heat : Math.min(heat, Molten.cooling(ended * 50.0f, 50.0f));
			});
		}

		/** How far it has come out of the ground, 0 to 1. */
		private float risen(float partialTick) {
			return EarthBlocks.overshoot((age + partialTick) / 7.0f);
		}

		private void drawSlab(PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partialTick) {
			Vec3 at = surf.getPosition(partialTick);
			BlockState ground = surf.ground();
			BlockState inside = Ground.inside(ground);
			int seed = surf.getId();
			float up = risen(partialTick);
			pose.pushPose();
			pose.translate(at.x - camera.x, at.y - camera.y - 0.6f * (1.0f - up), at.z - camera.z);
			pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, oldHeading, heading)));
			pose.mulPose(new Quaternionf().rotationZYX(Mth.lerp(partialTick, oldRoll, roll) * Mth.DEG_TO_RAD, 0.0f, -Mth.lerp(partialTick, oldPitch, pitch) * Mth.DEG_TO_RAD));
			EarthBlocks blocks = EarthBlocks.at(pose, buffers, at.add(0.0, 0.4, 0.0));
			// The deck: wide in the middle, with a nose. Its top is where the feet are.
			deck(blocks, pose, ground, 0.0, 0.0f, 1.24f, 0.3f, 1.06f);
			deck(blocks, pose, ground, 0.84, -0.015f, 0.96f, 0.27f, 0.74f);
			deck(blocks, pose, ground, 1.28, 0.02f, 0.56f, 0.22f, 0.42f);
			deck(blocks, pose, ground, -0.8, -0.02f, 1.02f, 0.27f, 0.66f);
			for (int i = 0; i < 16; i++) {
				int own = seed * 23 + i;
				double along = -1.0 + 2.1 * i / 15.0;
				double wide = 0.56 * Math.sqrt(Math.max(0.12, 1.0 - 0.62 * along * along));
				blocks.piece(WaterBlobs.random(own, 1) < 0.35f ? ground : inside, (i % 2 == 0 ? wide : -wide), -0.24 - 0.1 * WaterBlobs.random(own, 2), along, 0.26f + 0.14f * WaterBlobs.random(own, 3), 30.0f, own);
			}
			// Its belly glows.
			blocks.bright();
			for (int i = 0; i < 7; i++) {
				blocks.piece(Blocks.MAGMA_BLOCK.defaultBlockState(), 0.34 * (i % 2 == 0 ? 1 : -1), -0.36, -0.9 + 0.3 * i, 0.4f, 14.0f, seed * 29 + i);
			}
			pose.popPose();
		}

		private static void deck(EarthBlocks blocks, PoseStack pose, BlockState state, double along, float higher, float width, float height, float length) {
			pose.pushPose();
			pose.translate(0.0, -height / 2.0 + higher, along);
			blocks.box(state, width, height, length);
			pose.popPose();
		}

		private void drawWave(WaterBlobs lava, float partialTick) {
			float ticks = age + partialTick;
			float up = Math.min(1.0f, ticks / 7.0f);
			Vec3 at = surf.getPosition(partialTick).add(0.0, -0.44, 0.0);
			Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, oldHeading, heading));
			Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
			boolean ownView = surf.getFirstPassenger() instanceof LivingEntity rider && Bolts.isOwnView(rider);
			lava.closeLimit(0.2f);
			// A bed of lava under it that rolls backward.
			for (int i = 0; i < WAVE_PUFFS; i++) {
				float run = (WaterBlobs.random(i, 1) + ticks * 0.035f * (0.5f + speed)) % 1.0f;
				double along = 1.25 - 2.9 * run;
				double wide = 0.8 * (WaterBlobs.random(i, 2) * 2.0 - 1.0) * Math.min(1.0, 0.55 + run);
				double high = 0.12 * WaterBlobs.random(i, 3) + 0.05 * Math.sin(ticks * 0.4 + i);
				lava.shaded(at.add(ahead.scale(along)).add(side.scale(wide)).add(0.0, high - 0.05, 0.0), (0.2f + 0.12f * WaterBlobs.random(i, 4)) * up * Math.min(1.0f, 4.0f * (1.0f - run)), i * 7,
						0.95f - 0.6f * run - 0.3f * WaterBlobs.random(i, 5));
			}
			// Along both sides of the nose it curls up and outward.
			for (int i = 0; i < CURL_PUFFS; i++) {
				int hand = i % 2 == 0 ? 1 : -1;
				float run = (WaterBlobs.random(i, 6) + ticks * 0.06f) % 1.0f;
				double lift = Math.sin(run * Mth.PI) * (0.18 + 0.5 * speed);
				Vec3 place = at.add(ahead.scale(1.35 - 1.9 * run)).add(side.scale(hand * (0.42 + 0.75 * run * (0.5 + 0.5 * speed)))).add(0.0, lift * (ownView ? 0.7 : 1.0), 0.0);
				lava.shaded(place, (0.12f + 0.14f * (1.0f - run)) * up * (0.4f + 0.6f * speed), i * 13 + 500, 1.0f - 0.75f * run);
			}
		}
	}
}
