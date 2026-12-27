package com.elementalmod.entity;

import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class WaterShotEntity extends ThrowableProjectile {
	private static final EntityDataAccessor<Float> CHARGE =
			SynchedEntityData.defineId(WaterShotEntity.class, EntityDataSerializers.FLOAT);
	private static final float DAMAGE = 4.0f;
	private static final float DAMAGE_FULL = 12.0f;
	private static final float DAMAGE_FULL_PLAYER = 8.0f;
	/** How far beside its path the ball hits, in blocks: for a tap, as every projectile, and fully grown. */
	private static final float REACH = 0.3f;
	private static final float REACH_FULL = 0.8f;
	private static final double KNOCKBACK_FULL = 1.0;
	private static final int LIFETIME_TICKS = 60;

	/** Time in which wind carries it around somebody does not count. */
	private int flownTicks;

	public WaterShotEntity(EntityType<? extends WaterShotEntity> type, Level level) {
		super(type, level);
	}

	public WaterShotEntity(Level level, LivingEntity owner, float charge) {
		super(ModEntities.WATER_SHOT, owner, level);
		entityData.set(CHARGE, charge);
	}

	/** How far the ball has grown, from 0 for a tap to 1. */
	public float charge() {
		return entityData.get(CHARGE);
	}

	@Override
	public void tick() {
		if (!level().isClientSide && charge() > 0.0f && !isPassenger()) {
			hitBeside();
			if (isRemoved()) {
				return;
			}
		}
		super.tick();
		if (level().isClientSide) {
			level().addParticle(ParticleTypes.SPLASH, getX(), getY(0.5), getZ(), 0.0, 0.0, 0.0);
		} else if (!isPassenger() && ++flownTicks > LIFETIME_TICKS) {
			discard();
		}
	}

	/** The game only looks along a thin line. A grown ball also hits what its sides touch. */
	private void hitBeside() {
		Vec3 start = position();
		Vec3 way = getDeltaMovement();
		// Not through walls.
		Vec3 end = level().clip(new ClipContext(start, start.add(way), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, this)).getLocation();
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, start, end,
				getBoundingBox().expandTowards(way).inflate(1.0), this::canHitEntity, Mth.lerp(charge(), REACH, REACH_FULL));
		if (hit != null) {
			hitTargetOrDeflectSelf(hit);
		}
	}

	/** The player's own reflection lets their shots through. */
	@Override
	protected boolean canHitEntity(Entity target) {
		return super.canHitEntity(target) && !MirrorEntity.isOwn(getOwner(), target);
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		super.onHitEntity(result);
		Entity target = result.getEntity();
		if (!level().isClientSide) {
			target.clearFire();
			float full = target instanceof Player ? DAMAGE_FULL_PLAYER : DAMAGE_FULL;
			boolean hurt = target.hurt(damageSources().thrown(this, getOwner()), Mth.lerp(charge(), DAMAGE, full));
			if (hurt && charge() > 0.0f && target instanceof LivingEntity living) {
				Vec3 way = getDeltaMovement();
				living.knockback(KNOCKBACK_FULL * charge(), -way.x, -way.z);
			}
		}
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (level() instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(ParticleTypes.SPLASH, getX(), getY(0.5), getZ(), 30 + Math.round(60 * charge()), 0.3, 0.3, 0.3, 0.2);
			serverLevel.playSound(null, getX(), getY(), getZ(), ModSounds.WATER_HIT, SoundSource.PLAYERS, 0.7f + 0.5f * charge(), 1.1f - 0.4f * charge());
			discard();
		}
	}

	@Override
	protected double getDefaultGravity() {
		return 0.015;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(CHARGE, 0.0f);
	}
}
