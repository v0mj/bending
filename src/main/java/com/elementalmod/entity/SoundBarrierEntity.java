package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Resonance;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A run that gets faster and faster until it is faster than sound. Then the air bangs, and everybody close is thrown away.
 * At that speed water carries the runner too.
 */
public class SoundBarrierEntity extends RideEntity implements BentSound {
	/** Blocks per tick. */
	private static final double FIRST_SPEED = 0.34;
	private static final double LAST_SPEED = 0.98;
	/** Beyond the barrier. */
	public static final double TOP_SPEED = 1.3;
	private static final int BREAK_TICKS = 46;
	private static final int QUICK_BREAK_TICKS = 30;
	/** How long the run goes on after the bang. */
	private static final int AFTER_TICKS = 44;
	private static final int LONGEST_TICKS = 170;
	/** Slower than this it is no run, for example against a wall. */
	private static final double LEAST_SPEED = 0.16;
	private static final int PATIENCE_TICKS = 12;
	private static final double RADIUS = 6.5;
	private static final double WIDE_RADIUS = 9.5;
	private static final float DAMAGE = 11.0f;
	/** Of the second bang. */
	private static final float ENCORE_SHARE = 0.6f;
	private static final double GRIP = 0.2;
	private static final double SIDEWAYS_SHARE = 0.3;
	private static final double BRAKING_SPEED = 0.15;
	private static final double EXTRA_SPEED_KEPT = 0.985;
	private static final double GRAVITY = 0.08;
	private static final double JUMP = 0.52;
	private static final double MAX_FALL_SPEED = 1.6;
	/** From this speed on it goes over water. */
	private static final double WATER_SPEED = 0.45;

	/** What the rider has learned decides this. Their client moves them, so it has to know. */
	private static final EntityDataAccessor<Integer> BREAKS_AT = SynchedEntityData.defineId(SoundBarrierEntity.class, EntityDataSerializers.INT);
	/** How many times it has banged. */
	private static final EntityDataAccessor<Integer> BOOMS = SynchedEntityData.defineId(SoundBarrierEntity.class, EntityDataSerializers.INT);

	/** Ticks of running, on the server for the bang and on the rider's client for the speed. */
	private int run;
	private int slowTicks;
	private int brokenAt = -1;

	public SoundBarrierEntity(EntityType<? extends SoundBarrierEntity> type, Level level) {
		super(type, level);
	}

	public SoundBarrierEntity(LivingEntity rider) {
		super(ModEntities.SOUND_BARRIER, rider.level(), rider);
		entityData.set(BREAKS_AT, BendingManager.has(rider, Skill.QUICK_STEP) ? QUICK_BREAK_TICKS : BREAK_TICKS);
	}

	public int booms() {
		return entityData.get(BOOMS);
	}

	/** How close it is to the barrier, 0 to 1. */
	public float strain() {
		return booms() > 0 ? 1.0f : Mth.clamp(tickCount / (float) entityData.get(BREAKS_AT), 0.0f, 1.0f);
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.BARRIER_END;
	}

	/** It runs by itself where the rider looks. */
	@Override
	protected Vec3 glide(LivingEntity rider) {
		Vec3 before = getDeltaMovement();
		double fast = before.horizontalDistance();
		run = horizontalCollision && fast < LEAST_SPEED ? Math.max(0, run - 4) : run + 1;
		double share = Mth.clamp(run / (double) entityData.get(BREAKS_AT), 0.0, 1.0);
		double speed = isBraking() ? BRAKING_SPEED : booms() > 0 ? TOP_SPEED : Mth.lerp(share * share, FIRST_SPEED, LAST_SPEED);
		Vec3 look = Vec3.directionFromRotation(0.0f, rider.getYRot());
		Vec3 wish = look.add(new Vec3(look.z, 0.0, -look.x).scale(leftward() * SIDEWAYS_SHARE)).normalize().scale(speed);
		Vec3 flat = before.multiply(1.0, 0.0, 1.0).lerp(wish, GRIP);
		// Whoever comes in faster stays fast for a while.
		if (fast > speed && !isBraking() && !horizontalCollision && flat.lengthSqr() > 0.0) {
			flat = flat.normalize().scale(Math.max(speed, fast * EXTRA_SPEED_KEPT));
		}
		double upward = before.y - GRAVITY;
		boolean stands = onGround();
		Surface surface = surfaceBelow(position());
		if (surface != null && surface.water() && flat.horizontalDistance() > WATER_SPEED && getY() + upward < surface.y() + 0.05) {
			upward = Mth.clamp(surface.y() + 0.02 - getY(), -0.5, 0.5);
			stands = true;
		}
		if (stands && isRising()) {
			upward = JUMP;
		}
		return new Vec3(flat.x, Math.max(upward, -MAX_FALL_SPEED), flat.z);
	}

	@Override
	protected boolean pay(ServerPlayer rider) {
		// The first ticks are slow for everybody who starts from a stand.
		boolean runs = momentum().horizontalDistance() > LEAST_SPEED || tickCount < PATIENCE_TICKS;
		slowTicks = runs ? 0 : slowTicks + 1;
		run += runs ? 1 : -2;
		if (brokenAt < 0 && run >= entityData.get(BREAKS_AT)) {
			brokenAt = tickCount;
			boom(rider, 1.0f);
		}
		if (tickCount % 5 == 0 && brokenAt < 0) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.BARRIER_RUN, SoundSource.PLAYERS, 0.4f + 0.6f * strain(), 0.6f + strain());
		}
		return slowTicks < PATIENCE_TICKS && tickCount < LONGEST_TICKS && (brokenAt < 0 || tickCount < brokenAt + AFTER_TICKS);
	}

	private void boom(ServerPlayer rider, float share) {
		entityData.set(BOOMS, booms() + 1);
		double radius = BendingManager.has(rider, Skill.WIDE_BOOM) ? WIDE_RADIUS : RADIUS;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), other -> WindEntity.canHurt(rider, other)
				&& other.distanceTo(this) < radius + other.getBbWidth() / 2.0 && rider.hasLineOfSight(other))) {
			float near = 1.0f - 0.4f * Math.min(1.0f, (float) (other.distanceTo(this) / radius));
			if (Resonance.strike(this, rider, other, DAMAGE * near * share)) {
				Resonance.push(other, position(), 1.5 * near * share, 0.5);
			}
		}
		level().playSound(null, getX(), getY(), getZ(), ModSounds.BARRIER_BOOM, SoundSource.PLAYERS, 2.2f, 1.0f);
	}

	/** Encore: a second bang where the run ends. Nobody is hurt by a fall after it, and the cooldown starts now. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer rider && rider.isAlive()) {
			if (booms() == 1 && BendingManager.has(rider, Skill.ENCORE)) {
				boom(rider, ENCORE_SHARE);
			}
			rider.resetFallDistance();
			rider.currentImpulseImpactPos = new Vec3(rider.getX(), level().getMinBuildHeight() - 1.0, rider.getZ());
			rider.setIgnoreFallDamageFromCurrentImpulse(true);
			BendingManager.startCooldown(rider, Abilities.SOUND_BARRIER);
		}
	}

	@Override
	public float maxUpStep() {
		return 1.3f;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(BREAKS_AT, BREAK_TICKS);
		builder.define(BOOMS, 0);
	}
}
