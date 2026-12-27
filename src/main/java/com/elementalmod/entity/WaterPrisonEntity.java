package com.elementalmod.entity;

import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A ball of water that closes around one target and holds it in the air. The entity stands where the
 * target stood when it was cast. The server moves the target; the client draws the water.
 */
public class WaterPrisonEntity extends Entity implements Holder {
	/** Ticks until the water closes. */
	public static final int CLOSE_TICKS = 10;

	private static final int HOLD_TICKS = 80;
	private static final int HOLD_TICKS_PLAYER = 50;
	private static final double LIFT = 1.1;
	private static final double LIFT_SPEED = 0.22;
	/** Who is farther from the starting spot than this when the water closes has escaped. */
	private static final double CATCH_DISTANCE = 1.8;
	private static final double MAX_OWNER_DISTANCE = 32.0;
	private static final int CHOKE_INTERVAL_TICKS = 20;
	private static final float CLOSE_DAMAGE = 2.0f;
	private static final float CHOKE_DAMAGE = 1.5f;
	private static final float CHOKE_DAMAGE_PLAYER = 1.0f;
	/** Outside of real water the game gives back 4 air each tick, so the target loses 6. */
	private static final int AIR_LOSS = 10;

	private static final EntityDataAccessor<Integer> TARGET =
			SynchedEntityData.defineId(WaterPrisonEntity.class, EntityDataSerializers.INT);

	@Nullable
	private LivingEntity owner;

	public WaterPrisonEntity(EntityType<? extends WaterPrisonEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public WaterPrisonEntity(Level level, LivingEntity owner, LivingEntity target) {
		this(ModEntities.WATER_PRISON, level);
		this.owner = owner;
		setPos(target.position());
		entityData.set(TARGET, target.getId());
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return target() == target;
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide || tickCount < CLOSE_TICKS) {
			return;
		}
		LivingEntity target = target();
		int held = tickCount - CLOSE_TICKS;
		boolean isPlayer = target instanceof Player;
		if (target == null || !canHold(target) || held >= (isPlayer ? HOLD_TICKS_PLAYER : HOLD_TICKS)) {
			play(ModSounds.WATER_HIT, 0.8f);
			// The client lets the ball burst when the entity goes away.
			discard();
			return;
		}
		if (held == 0) {
			target.stopRiding();
			target.clearFire();
			target.hurt(damageSources().thrown(this, owner), CLOSE_DAMAGE);
			play(ModSounds.PRISON_CLOSE, 1.0f);
		} else if (held % CHOKE_INTERVAL_TICKS == 0) {
			target.hurt(damageSources().thrown(this, owner), isPlayer ? CHOKE_DAMAGE_PLAYER : CHOKE_DAMAGE);
		}
		hold(target);
		if (!target.canBreatheUnderwater() && !MobEffectUtil.hasWaterBreathing(target)) {
			target.setAirSupply(Math.max(Math.min(0, target.getAirSupply()), target.getAirSupply() - AIR_LOSS));
		}
	}

	private boolean canHold(LivingEntity target) {
		return target.isAlive() && !target.isSpectator()
				&& owner != null && owner.isAlive() && owner.level() == level() && owner.distanceTo(this) < MAX_OWNER_DISTANCE
				&& (tickCount > CLOSE_TICKS || target.distanceToSqr(this) < CATCH_DISTANCE * CATCH_DISTANCE);
	}

	private void hold(LivingEntity target) {
		double bob = 0.12 * Math.sin(tickCount * 0.16);
		Vec3 way = position().add(0.0, LIFT + bob, 0.0).subtract(target.position());
		target.setDeltaMovement(way.normalize().scale(Math.min(LIFT_SPEED, way.length() * 0.6)));
		target.resetFallDistance();
		// Players move themselves, so they need to be told.
		target.hurtMarked = target instanceof ServerPlayer;
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
	}

	private void play(SoundEvent sound, float pitch) {
		level().playSound(null, getX(), getY() + 1.0, getZ(), sound, SoundSource.PLAYERS, 1.0f, pitch);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(TARGET, 0);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
