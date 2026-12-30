package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Shadow;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Somebody who sank into their own shadow. It runs over ground, water and up walls, faster than anybody can walk. Nobody can
 * hit a shadow, and where it stops they burst out of it.
 */
public class ShadowDiveEntity extends RideEntity implements BentShadow {
	public static final int SINK_TICKS = 5;
	public static final int SOONEST_TICKS = 8;
	public static final double SPEED = 0.74;
	private static final double SPEED_DEEP = 0.95;
	private static final double CLIMB = 0.5;
	private static final int TICKS = 160;
	private static final int TICKS_DEEP = 260;
	private static final double RADIUS = 3.6;
	private static final float DAMAGE = 8.0f;
	private static final double LEAP = 0.85;
	private static final EntityDataAccessor<Boolean> DEEP = SynchedEntityData.defineId(ShadowDiveEntity.class, EntityDataSerializers.BOOLEAN);

	public ShadowDiveEntity(EntityType<? extends ShadowDiveEntity> type, Level level) {
		super(type, level);
	}

	public ShadowDiveEntity(LivingEntity rider) {
		super(ModEntities.SHADOW_DIVE, rider.level(), rider);
		entityData.set(DEEP, BendingManager.has(rider, Skill.DEEP_DIVE));
	}

	public static boolean isDiving(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof ShadowDiveEntity dive && dive.tickCount >= SINK_TICKS;
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.DIVE_BURST;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		Vec3 before = getDeltaMovement();
		Vec3 flat = steered(rider, entityData.get(DEEP) ? SPEED_DEEP : SPEED, 0.3, 0.3);
		if (horizontalCollision && ahead() > 0.0f) {
			// Up the wall. It keeps pressing against it, or it would lose it.
			return new Vec3(flat.x, CLIMB, flat.z);
		}
		Surface below = surfaceBelow(position());
		if (below != null && below.water() && getY() < below.y() + 0.35) {
			return flat.add(0.0, Mth.clamp(below.y() + 0.02 - getY(), -0.4, 0.4), 0.0);
		}
		return flat.add(0.0, onGround() ? -0.35 : Math.max(-1.6, Math.min(before.y, 0.1) - 0.12), 0.0);
	}

	@Override
	protected boolean pay(ServerPlayer rider) {
		if (tickCount == SINK_TICKS) {
			Shadow.loseSight(rider);
		}
		rider.clearFire();
		if (tickCount % 9 == 1) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.DIVE_RUN, SoundSource.PLAYERS, 0.5f, 0.7f + 0.2f * random.nextFloat());
		}
		return tickCount < (BendingManager.has(rider, Skill.DEEP_DIVE) ? TICKS_DEEP : TICKS);
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (!(passenger instanceof ServerPlayer rider) || !rider.isAlive()) {
			return;
		}
		Shadow.surfaced(rider);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), other -> Targeting.canHurt(rider, other) && other.distanceTo(this) < RADIUS)) {
			if (Shadow.strike(this, rider, other, DAMAGE)) {
				Ink.push(other, position(), 0.5, 0.5);
			}
		}
		Shadow.spray((ServerLevel) level(), position().add(0.0, 0.5, 0.0), 40, 0.5, 0.14);
		BendingMotion.SHADOW_RISE.play(rider);
		rider.setDeltaMovement(momentum().x, LEAP, momentum().z);
		rider.hurtMarked = true;
		rider.resetFallDistance();
		rider.currentImpulseImpactPos = new Vec3(rider.getX(), level().getMinBuildHeight() - 1.0, rider.getZ());
		rider.setIgnoreFallDamageFromCurrentImpulse(true);
		BendingManager.startCooldown(rider, Abilities.SHADOW_DIVE);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(3.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DEEP, false);
	}
}
