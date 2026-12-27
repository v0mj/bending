package com.elementalmod.entity;

import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Vines that rise from the floor of a lake, coil around one target, drag it down and hold it under.
 * The entity itself stands on the floor. The server moves the target; the client draws the vines.
 */
public class VineGrabEntity extends Entity implements Holder {
	/** Ticks until the vines reach the target. */
	public static final int REACH_TICKS = 8;
	/** Ticks the vines take to sink back. */
	public static final int RETRACT_TICKS = 12;

	private static final int HOLD_TICKS = 80;
	private static final int HOLD_TICKS_PLAYER = 50;
	private static final int SQUEEZE_INTERVAL_TICKS = 20;
	private static final float GRAB_DAMAGE = 2.0f;
	private static final float SQUEEZE_DAMAGE = 1.5f;
	private static final float SQUEEZE_DAMAGE_PLAYER = 1.0f;
	/** On top of the one unit of air that everything loses under water each tick. */
	private static final int EXTRA_AIR_LOSS = 4;
	private static final double PULL_SPEED = 0.55;
	private static final double MAX_CATCH_DISTANCE = 12.0;
	private static final double MAX_OWNER_DISTANCE = 40.0;
	private static final int MAX_WATER_DEPTH = 32;

	private static final EntityDataAccessor<Integer> TARGET =
			SynchedEntityData.defineId(VineGrabEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> RELEASED =
			SynchedEntityData.defineId(VineGrabEntity.class, EntityDataSerializers.BOOLEAN);

	@Nullable
	private LivingEntity owner;
	private int releasedTicks;

	public VineGrabEntity(EntityType<? extends VineGrabEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public VineGrabEntity(Level level, LivingEntity owner, LivingEntity target, Vec3 floor) {
		this(ModEntities.VINE_GRAB, level);
		this.owner = owner;
		setPos(floor);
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

	public boolean isReleased() {
		return entityData.get(RELEASED);
	}

	public int releasedTicks() {
		return releasedTicks;
	}

	/** Height of the water's surface above the vines' roots. */
	public double surfaceY() {
		BlockPos.MutableBlockPos pos = blockPosition().mutable();
		for (int i = 0; i < MAX_WATER_DEPTH && level().getFluidState(pos.above()).is(FluidTags.WATER); i++) {
			pos.move(0, 1, 0);
		}
		return pos.getY() + level().getFluidState(pos).getHeight(level(), pos);
	}

	@Override
	public void tick() {
		super.tick();
		if (isReleased()) {
			if (++releasedTicks >= RETRACT_TICKS && !level().isClientSide) {
				discard();
			}
			return;
		}
		if (level().isClientSide || tickCount < REACH_TICKS) {
			return;
		}

		LivingEntity target = target();
		if (target == null || !canHold(target)) {
			entityData.set(RELEASED, true);
			return;
		}
		int held = tickCount - REACH_TICKS;
		boolean isPlayer = target instanceof Player;
		if (held == 0) {
			target.stopRiding();
			target.hurt(damageSources().thrown(this, owner), GRAB_DAMAGE);
			play(target, ModSounds.VINE_GRAB);
		} else if (held % SQUEEZE_INTERVAL_TICKS == 0) {
			target.hurt(damageSources().thrown(this, owner), isPlayer ? SQUEEZE_DAMAGE_PLAYER : SQUEEZE_DAMAGE);
		}
		if (held >= (isPlayer ? HOLD_TICKS_PLAYER : HOLD_TICKS)) {
			entityData.set(RELEASED, true);
			return;
		}
		pull(target);
		drainAir(target);
	}

	private boolean canHold(LivingEntity target) {
		return target.isAlive() && !target.isSpectator()
				&& owner != null && owner.isAlive() && owner.level() == level() && owner.distanceTo(this) < MAX_OWNER_DISTANCE
				// Too far away when the vines arrive means they missed. Afterwards they hold on.
				&& (tickCount > REACH_TICKS || target.distanceToSqr(getX(), surfaceY(), getZ()) < MAX_CATCH_DISTANCE * MAX_CATCH_DISTANCE);
	}

	/** Off the shore first, then straight down to just above the floor. */
	private void pull(LivingEntity target) {
		double surface = surfaceY();
		Vec3 feet = target.position();
		double sideways = Math.hypot(getX() - feet.x, getZ() - feet.z);
		Vec3 goal;
		if (!target.isInWater() && sideways > 0.3) {
			// Just high enough to clear the edge.
			goal = new Vec3(getX(), surface + 0.5, getZ());
		} else {
			// High enough to see the vines, low enough to keep the head under.
			double lift = Mth.clamp(surface - getY() - target.getBbHeight() - 0.5, 0.05, 1.5);
			goal = position().add(0.0, lift, 0.0);
		}
		Vec3 way = goal.subtract(feet);
		double speed = Math.min(PULL_SPEED, way.length());
		target.setDeltaMovement(way.normalize().scale(speed));
		target.resetFallDistance();
		// Players move themselves, so they need to be told.
		target.hurtMarked = target instanceof ServerPlayer;
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
	}

	private static void drainAir(LivingEntity target) {
		if (target.isEyeInFluid(FluidTags.WATER) && !target.canBreatheUnderwater() && !MobEffectUtil.hasWaterBreathing(target)) {
			target.setAirSupply(Math.max(Math.min(0, target.getAirSupply()), target.getAirSupply() - EXTRA_AIR_LOSS));
		}
	}

	private void play(Entity at, SoundEvent sound) {
		level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 1.0f, 0.8f + random.nextFloat() * 0.2f);
	}

	/** The vines reach far beyond the entity's own small box. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(MAX_CATCH_DISTANCE);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(TARGET, 0);
		builder.define(RELEASED, false);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
