package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Heat;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Flames out of both hands and feet that carry somebody through the air, where they look, until the fuel is gone. */
public class FireJetsEntity extends RideEntity implements BentFire {
	/** Blocks per tick. */
	public static final double SPEED = 0.78;
	private static final double AFTERBURNER_SPEED = 0.94;
	private static final double FIERCE_SPEED_SHARE = 1.15;
	private static final double SIDEWAYS_SHARE = 0.55;
	private static final double CLIMB = 0.5;
	private static final double LIFT_OFF = 0.62;
	private static final double GRIP = 0.11;
	private static final double DRAG = 0.07;
	private static final int FUEL_TICKS = 200;
	private static final int MORE_FUEL_TICKS = 300;
	/** From here on they sputter, so that nobody falls out of the sky without a warning. */
	private static final int SPUTTER_TICKS = 40;

	private static final EntityDataAccessor<Boolean> FIERCE = SynchedEntityData.defineId(FireJetsEntity.class, EntityDataSerializers.BOOLEAN);
	/** What the rider has learned. Their client moves the jets, so it has to know. */
	private static final EntityDataAccessor<Boolean> FASTER = SynchedEntityData.defineId(FireJetsEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> SPUTTERING = SynchedEntityData.defineId(FireJetsEntity.class, EntityDataSerializers.BOOLEAN);

	private boolean liftedOff;

	public FireJetsEntity(EntityType<? extends FireJetsEntity> type, Level level) {
		super(type, level);
	}

	public FireJetsEntity(LivingEntity rider) {
		super(ModEntities.FIRE_JETS, rider.level(), rider);
		entityData.set(FASTER, BendingManager.has(rider, Skill.AFTERBURNER));
		entityData.set(FIERCE, Heat.isFierce(rider));
	}

	@Override
	public boolean isFierce() {
		return entityData.get(FIERCE);
	}

	/** Whether the fuel is almost gone. */
	public boolean isSputtering() {
		return entityData.get(SPUTTERING);
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.FIRE_JETS_END;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		double speed = (entityData.get(FASTER) ? AFTERBURNER_SPEED : SPEED) * (isFierce() ? FIERCE_SPEED_SHARE : 1.0);
		Vec3 look = rider.getLookAngle();
		Vec3 flat = Vec3.directionFromRotation(0.0f, rider.getYRot());
		Vec3 wish = ahead() >= 0.0f ? look.scale(ahead() * speed) : flat.scale(ahead() * speed * 0.35);
		wish = wish.add(new Vec3(flat.z, 0.0, -flat.x).scale(leftward() * speed * SIDEWAYS_SHARE));
		boolean steers = wish.lengthSqr() > 1.0e-4 || isRising();
		if (isRising()) {
			wish = wish.add(0.0, CLIMB, 0.0);
		}
		if (wish.length() > speed) {
			wish = wish.normalize().scale(speed);
		}
		if (!steers) {
			// They hover, but never quite still.
			wish = new Vec3(0.0, 0.03 * Math.sin(tickCount * 0.2), 0.0);
		}
		Vec3 before = getDeltaMovement();
		if (!liftedOff) {
			liftedOff = true;
			return new Vec3(before.x, Math.max(before.y, LIFT_OFF), before.z);
		}
		// Somebody who comes in faster stays fast for a while.
		return before.lerp(wish, steers ? GRIP : DRAG);
	}

	@Override
	protected boolean pay(ServerPlayer rider) {
		int fuel = BendingManager.has(rider, Skill.MORE_FUEL) ? MORE_FUEL_TICKS : FUEL_TICKS;
		entityData.set(FIERCE, Heat.isFierce(rider));
		entityData.set(SPUTTERING, tickCount > fuel - SPUTTER_TICKS);
		return tickCount < fuel && !isInWater();
	}

	/** Nobody is hurt by the fall that follows. The cooldown starts now. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer rider && rider.isAlive()) {
			rider.resetFallDistance();
			rider.currentImpulseImpactPos = new Vec3(rider.getX(), level().getMinBuildHeight() - 1.0, rider.getZ());
			rider.setIgnoreFallDamageFromCurrentImpulse(true);
			BendingManager.startCooldown(rider, Abilities.FIRE_JETS);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FIERCE, false);
		builder.define(FASTER, false);
		builder.define(SPUTTERING, false);
	}
}
