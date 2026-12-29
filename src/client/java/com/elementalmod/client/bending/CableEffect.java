package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Steel;
import com.elementalmod.client.render.SteelBits;
import com.elementalmod.entity.CableEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Draws Cables: a twisted steel cable with a hook on its end. Hangs the body of the rider into it, and takes the keys. */
public final class CableEffect {
	private static final int POINTS = 26;
	private static final double WIDTH = 0.04;
	/** How far the hand that holds it is beside the head. */
	private static final float SIDE = 0.32f;

	private static final Map<CableEntity, Ride> RIDES = new HashMap<>();

	private CableEffect() {
	}

	public static void reset() {
		RIDES.clear();
	}

	static boolean isSwinging(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof CableEntity cable && !cable.isPulling();
	}

	static boolean isPulled(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof CableEntity cable && cable.isPulling();
	}

	static boolean isHanging(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof CableEntity;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		if (client.player.getVehicle() instanceof CableEntity cable) {
			cable.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, client.player.input.jumping);
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof CableEntity cable) {
				RIDES.computeIfAbsent(cable, Ride::new).tick();
			}
		}
	}

	/** The cable falls apart into bits. */
	public static void onRemoved(CableEntity cable) {
		Ride ride = RIDES.remove(cable);
		if (ride == null || Minecraft.getInstance().level == null) {
			return;
		}
		Vec3 hand = cable.position().add(0.0, CableEntity.GRIP, 0.0);
		Vec3 anchor = cable.anchor(1.0f);
		int bits = Mth.clamp((int) (hand.distanceTo(anchor) * 2.0), 6, 46);
		for (int i = 0; i < bits; i++) {
			SteelBits.piece(hand.lerp(anchor, SteelBits.chance()), SteelBits.spread(0.07), 0.05f, 0.3f, 0.0f, 12 + (int) (12 * SteelBits.chance()), 0.0f);
		}
		if (cable.isPulling()) {
			SteelBits.sparks(anchor, 26, 0.34);
		}
	}

	public static void render(WorldRenderContext context) {
		if (RIDES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		Steel steel = Steel.in(buffers);
		RIDES.values().forEach(ride -> ride.draw(steel, partialTick));
		buffers.endBatch(Steel.RENDER_TYPE);
	}

	/** Turns the body into the line of the cable, around the hand that holds it. */
	public static void turnBody(Entity rider, PoseStack pose, float bodyYaw, float partialTick) {
		Ride ride = rideOf(rider);
		if (ride == null || ride.cable.isPulling()) {
			return;
		}
		Quaternionf lean = new Quaternionf(ride.oldLean).slerp(ride.lean, partialTick);
		// The pose has already been turned to the way the body faces.
		Quaternionf facing = new Quaternionf().rotationY((180.0f - bodyYaw) * Mth.DEG_TO_RAD);
		pose.translate(0.0, CableEntity.GRIP, 0.0);
		pose.mulPose(new Quaternionf(facing).conjugate().mul(lean).mul(facing));
		pose.translate(0.0, -CableEntity.GRIP, 0.0);
	}

	/** How much wider the view gets at speed. */
	public static float fieldOfView(Entity rider) {
		Ride ride = rideOf(rider);
		return ride == null ? 1.0f : 1.0f + 0.2f * ride.speed;
	}

	@Nullable
	private static Ride rideOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof CableEntity cable && !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? RIDES.get(cable) : null;
	}

	private static final class Ride {
		private final CableEntity cable;
		private Quaternionf lean = new Quaternionf();
		private Quaternionf oldLean = new Quaternionf();
		private float speed;

		private Ride(CableEntity cable) {
			this.cable = cable;
		}

		private void tick() {
			oldLean = lean;
			Vec3 anchor = cable.anchor(1.0f);
			Vec3 hand = cable.position().add(0.0, CableEntity.GRIP, 0.0);
			Vec3 way = anchor.subtract(hand).normalize();
			// Not all the way: nobody hangs like a stick.
			Vec3 up = new Vec3(way.x * 0.75, Math.max(0.35, way.y), way.z * 0.75).normalize();
			lean = new Quaternionf(lean).slerp(new Quaternionf().rotationTo(0.0f, 1.0f, 0.0f, (float) up.x, (float) up.y, (float) up.z), 0.3f);
			speed = Mth.lerp(0.25f, speed, Math.min(1.0f, (float) cable.motion().length() / 1.6f));
			if (cable.tickCount == CableEntity.SHOOT_TICKS) {
				SteelBits.sparks(anchor, 18, 0.26);
				SteelBits.splinters(anchor, 5, 0.1, 0.2, 0.16f, 0.4f);
			}
		}

		private void draw(Steel steel, float partialTick) {
			if (!(cable.getFirstPassenger() instanceof LivingEntity rider)) {
				return;
			}
			float ticks = cable.tickCount + partialTick;
			boolean ownView = Bolts.isOwnView(rider);
			Vec3 hand = hand(rider, ownView, partialTick);
			Vec3 anchor = cable.anchor(partialTick);
			float shot = Mth.clamp(ticks / CableEntity.SHOOT_TICKS, 0.0f, 1.0f);
			Vec3 end = hand.lerp(anchor, shot);
			Vec3 way = anchor.subtract(hand).normalize();
			Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = side.cross(way);
			// It flies in coils, and then it is tight and only hums.
			double loose = 0.5 * (1.0 - shot) + 0.05 * Math.exp(-0.25 * (ticks - CableEntity.SHOOT_TICKS));
			Vec3[] places = new Vec3[POINTS];
			for (int i = 0; i < POINTS; i++) {
				double share = i / (POINTS - 1.0);
				double middle = Math.sin(share * Math.PI) * loose;
				double wave = share * 24.0 - ticks * 1.8;
				places[i] = hand.lerp(end, share).add(side.scale(middle * Math.sin(wave))).add(up.scale(middle * Math.cos(wave)));
			}
			steel.lit(rider.getEyePosition(partialTick)).heat(0.0f).cable(places, WIDTH);
			hook(steel, end, way);
			if (!ownView) {
				// What hangs down below the hand.
				Vec3 last = hand;
				Vec3[] rest = new Vec3[6];
				for (int i = 0; i < rest.length; i++) {
					rest[i] = last;
					last = last.add(cable.motion().scale(-0.08 * i)).add(0.05 * Math.sin(ticks * 0.3 + i), -0.13, 0.05 * Math.cos(ticks * 0.24 + i));
				}
				steel.cable(rest, 0.8 * WIDTH);
			}
		}

		/** Where the right hand is in the clips cable_swing and cable_pull. */
		private Vec3 hand(LivingEntity rider, boolean ownView, float partialTick) {
			if (ownView) {
				return Bolts.inView(rider, 0.42, -0.3, 0.7, partialTick);
			}
			if (cable.isPulling()) {
				return Bolts.beside(rider, 0.16, 1.42, 0.68, partialTick);
			}
			double facing = Mth.rotLerp(partialTick, rider.yBodyRotO, rider.yBodyRot) * Mth.DEG_TO_RAD;
			Vector3f right = new Quaternionf(oldLean).slerp(lean, partialTick).transform(new Vector3f((float) (-SIDE * Math.cos(facing)), 0.0f, (float) (-SIDE * Math.sin(facing))));
			return cable.getPosition(partialTick).add(right.x, CableEntity.GRIP + right.y, right.z);
		}

		private static void hook(Steel steel, Vec3 place, Vec3 way) {
			PoseStack pose = new PoseStack();
			steel.moveTo(pose, place);
			pose.mulPose(new Quaternionf().rotationTo(0.0f, 1.0f, 0.0f, (float) way.x, (float) way.y, (float) way.z));
			steel.loft(pose, new float[][] {{-0.34f, 0.045f, 0.045f}, {-0.1f, 0.085f, 0.085f}, {0.12f, 0.0f, 0.0f}}, Steel.PLAIN);
			for (int prong = 0; prong < 3; prong++) {
				pose.pushPose();
				pose.mulPose(Axis.YP.rotationDegrees(120.0f * prong));
				pose.translate(0.0f, -0.06f, 0.06f);
				pose.mulPose(Axis.XP.rotationDegrees(128.0f));
				pose.translate(0.0f, 0.13f, 0.0f);
				steel.splinter(pose, 0.32f, 0.1f);
				pose.popPose();
			}
		}
	}
}
