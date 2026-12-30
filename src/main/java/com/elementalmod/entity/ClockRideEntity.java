package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Skill;
import com.elementalmod.bending.Time;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** The face of a clock to stand on. It hovers over everything, and climbs while jump is held. */
public class ClockRideEntity extends RideEntity implements BentTime {
	public static final double SPEED = 0.8;
	private static final double SPEED_FAST = 1.02;
	private static final double HOVER = 0.55;
	private static final double CLIMB = 0.42;
	private static final double SINK = 0.2;
	private static final int TICKS = 280;
	private static final int TICKS_LONG = 440;
	private static final float DAMAGE = 5.0f;
	private static final int RAM_WAIT = 16;
	private static final EntityDataAccessor<Boolean> FAST = SynchedEntityData.defineId(ClockRideEntity.class, EntityDataSerializers.BOOLEAN);
	private final Map<Entity, Integer> rammed = new HashMap<>();

	public ClockRideEntity(EntityType<? extends ClockRideEntity> type, Level level) {
		super(type, level);
	}

	public ClockRideEntity(LivingEntity rider) {
		super(ModEntities.CLOCK_RIDE, rider.level(), rider);
		entityData.set(FAST, BendingManager.has(rider, Skill.FAST_CLOCK));
	}

	/** How much of its time is over, 0 to 1. */
	public float share(float partialTick) {
		return Mth.clamp((tickCount + partialTick) / (entityData.get(FAST) ? TICKS_LONG : TICKS), 0.0f, 1.0f);
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.CLOCK_RIDE_END;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		Vec3 flat = steered(rider, entityData.get(FAST) ? SPEED_FAST : SPEED, 0.2, 0.08);
		Surface below = surfaceBelow(position());
		double high = below == null ? 99.0 : getY() - below.y();
		double goal = isRising() && below != null ? CLIMB : high > HOVER + 0.3 ? -SINK : Mth.clamp((HOVER - high) * 0.4, -0.2, 0.45);
		return flat.add(0.0, Mth.lerp(0.25, getDeltaMovement().y, goal), 0.0);
	}

	@Override
	protected boolean pay(ServerPlayer rider) {
		rammed.values().removeIf(until -> until < tickCount);
		if (momentum().length() > 0.3) {
			for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.9, 0.5, 0.9), other -> Targeting.canHurt(rider, other) && !rammed.containsKey(other))) {
				rammed.put(other, tickCount + RAM_WAIT);
				if (Time.strike(this, rider, other, DAMAGE)) {
					Ink.push(other, position(), 0.7, 0.35);
					level().playSound(null, other.getX(), other.getY(0.5), other.getZ(), ModSounds.HAND_HIT, SoundSource.PLAYERS, 0.9f, 0.8f);
				}
			}
		}
		if (tickCount % 20 == 10) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.TICK, SoundSource.PLAYERS, 0.35f, tickCount % 40 == 10 ? 1.0f : 1.2f);
		}
		return tickCount < (BendingManager.has(rider, Skill.FAST_CLOCK) ? TICKS_LONG : TICKS);
	}

	/** Nobody is hurt by the fall that follows. The cooldown starts now. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer rider && rider.isAlive()) {
			rider.resetFallDistance();
			rider.currentImpulseImpactPos = new Vec3(rider.getX(), level().getMinBuildHeight() - 1.0, rider.getZ());
			rider.setIgnoreFallDamageFromCurrentImpulse(true);
			BendingManager.startCooldown(rider, Abilities.CLOCK_RIDE);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(4.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FAST, false);
	}
}
