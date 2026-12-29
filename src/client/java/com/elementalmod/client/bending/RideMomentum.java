package com.elementalmod.client.bending;

import com.elementalmod.entity.CableEntity;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.entity.RideEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/**
 * Keeps the speed of the player when they get on a ride and off it. The ride appears where the server last
 * saw them, and getting off sets them back there. Both would be a jerk and a stop, so this undoes it.
 * Afterwards it lets them fly on, because on their own players slow down very quickly.
 */
public final class RideMomentum {
	private static final int LONGEST_TICKS = 40;
	/** The server also sends a speed when somebody gets off, but only a rough one. It arrives within this time. */
	private static final int SERVER_SPEED_TICKS = 3;
	/** What is left of the speed after each tick. */
	private static final double KEPT_IN_AIR = 0.98;
	private static final double KEPT_WITHOUT_KEYS = 0.95;
	private static final double KEPT_ON_GROUND = 0.88;
	/** About as fast as a sprint. From there on the player runs by themselves. */
	private static final double ENOUGH = 0.26;
	private static final double TURN_PER_TICK = 0.12;

	/** Places of the last ticks that are remembered. The server is late by the time a message takes both ways. */
	private static final int REMEMBERED_TICKS = 20;
	private static final double SAME_PLACE = 0.8;
	/** Nobody moves this far in a tick, so it was a teleport, and the way there is no speed. */
	private static final double TELEPORT_DISTANCE = 4.0;
	/** The most anybody brings onto a ride, about the speed of an elytra. */
	private static final double FASTEST_START = 1.7;

	/** Where the player was at the end of the last ticks, the newest first. */
	private static final Deque<Vec3> PLACES = new ArrayDeque<>();

	/** Level speed in blocks per tick. */
	private static Vec3 carried = Vec3.ZERO;
	private static boolean riding;
	private static int ticksLeft;

	private RideMomentum() {
	}

	public static void reset() {
		riding = false;
		ticksLeft = 0;
		PLACES.clear();
	}

	/** Before anything moves in a tick, but after the messages of the server. */
	public static void beforeTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.isPaused() || PLACES.isEmpty()) {
			return;
		}
		RideEntity ride = player.getVehicle() instanceof RideEntity entity ? entity : null;
		if (riding == (ride != null)) {
			if (ticksLeft > LONGEST_TICKS - SERVER_SPEED_TICKS) {
				carry(player);
			}
			return;
		}
		// A place they have just been at is only old news. Any other is a real teleport.
		Vec3 set = player.position();
		if (!player.isAlive() || PLACES.stream().noneMatch(place -> place.closerThan(set, SAME_PLACE))) {
			PLACES.clear();
			return;
		}
		Iterator<Vec3> places = PLACES.iterator();
		Vec3 place = places.next();
		player.setPos(place);
		if (ride != null) {
			Vec3 velocity = places.hasNext() ? place.subtract(places.next()) : Vec3.ZERO;
			ride.takeOver(place, velocity.length() > FASTEST_START ? velocity.normalize().scale(FASTEST_START) : velocity);
		} else {
			carry(player);
		}
	}

	private static void carry(LocalPlayer player) {
		player.setDeltaMovement(carried.x, player.getDeltaMovement().y, carried.z);
	}

	public static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.isPaused()) {
			return;
		}
		if (!PLACES.isEmpty() && !PLACES.getFirst().closerThan(player.position(), TELEPORT_DISTANCE)) {
			PLACES.clear();
		}
		// A mole gets out above the place where its feet are.
		PLACES.addFirst(player.getVehicle() instanceof MoleEntity mole ? mole.position() : player.position());
		if (PLACES.size() > REMEMBERED_TICKS) {
			PLACES.removeLast();
		}
		if (player.getVehicle() instanceof RideEntity ride) {
			// Whoever kicks somebody at the end of a cable bounces off them.
			carried = ride.getDeltaMovement().multiply(1.0, 0.0, 1.0).scale(ride instanceof CableEntity cable && cable.isKicking() ? -0.2 : 1.0);
			riding = true;
			ticksLeft = 0;
			return;
		}
		if (riding) {
			riding = false;
			ticksLeft = LONGEST_TICKS;
		}
		if (ticksLeft == 0) {
			return;
		}
		ticksLeft--;

		Vec3 look = Vec3.directionFromRotation(0.0f, player.getYRot());
		Vec3 wish = look.scale(player.input.forwardImpulse).add(new Vec3(look.z, 0.0, -look.x).scale(player.input.leftImpulse));
		boolean steers = wish.lengthSqr() > 0.01;
		double speed = carried.length();
		if (speed < ENOUGH || player.isPassenger() || !player.isAlive() || player.horizontalCollision || player.isInWater()
				|| player.isFallFlying() || player.getAbilities().flying || steers && wish.normalize().dot(carried.scale(1.0 / speed)) < -0.3) {
			ticksLeft = 0;
			return;
		}
		if (steers) {
			carried = carried.lerp(wish.normalize().scale(speed), TURN_PER_TICK).normalize().scale(speed);
		}
		carry(player);
		carried = carried.scale(player.onGround() ? KEPT_ON_GROUND : steers ? KEPT_IN_AIR : KEPT_WITHOUT_KEYS);
	}
}
