package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.Heat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Fire that flies. It is a Projectile, so shields of every kind can deal with it. Water puts it out. */
public abstract class FireShotEntity extends ThrowableProjectile implements BentFire {
	private static final EntityDataAccessor<Boolean> FIERCE =
			SynchedEntityData.defineId(FireShotEntity.class, EntityDataSerializers.BOOLEAN);

	/** Time in which wind carries it around somebody does not count. */
	private int flownTicks;

	protected FireShotEntity(EntityType<? extends FireShotEntity> type, Level level) {
		super(type, level);
	}

	protected FireShotEntity(EntityType<? extends FireShotEntity> type, LivingEntity owner) {
		super(type, owner, owner.level());
		entityData.set(FIERCE, Heat.isFierce(owner));
	}

	@Override
	public boolean isFierce() {
		return entityData.get(FIERCE);
	}

	/** How far beside its path it hits, in blocks. */
	protected abstract float reach();

	protected abstract int lifetime();

	@Override
	public void tick() {
		if (!level().isClientSide && !isPassenger()) {
			if (level().getFluidState(blockPosition()).is(FluidTags.WATER)) {
				quench();
			} else {
				hitBeside();
			}
			if (isRemoved()) {
				return;
			}
		}
		super.tick();
		if (!level().isClientSide && !isPassenger() && ++flownTicks > lifetime()) {
			discard();
		}
	}

	/** It has flown into water. */
	protected void quench() {
		((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 14, 0.3, 0.2, 0.3, 0.04);
		level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6f, 1.2f);
		discard();
	}

	/** The game only looks along a thin line. This also hits what its sides touch, but not through walls. */
	private void hitBeside() {
		Vec3 start = position();
		Vec3 way = getDeltaMovement();
		Vec3 end = level().clip(new ClipContext(start, start.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, start, end,
				getBoundingBox().expandTowards(way).inflate(reach() + 0.5), this::canHitEntity, reach());
		if (hit != null) {
			hitTargetOrDeflectSelf(hit);
		}
	}

	/** It passes through teammates and the owner's own pets and reflection. */
	@Override
	protected boolean canHitEntity(Entity target) {
		return super.canHitEntity(target) && !(getOwner() instanceof LivingEntity owner && target instanceof LivingEntity living && !Targeting.canHurt(owner, living));
	}

	@Override
	protected double getDefaultGravity() {
		return 0.0;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(FIERCE, false);
	}
}
