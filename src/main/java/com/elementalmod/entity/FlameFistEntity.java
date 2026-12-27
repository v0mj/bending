package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Heat;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The burst of flames that a punch throws ahead, or the wide crescent of a kick. */
public class FlameFistEntity extends FireShotEntity {
	private static final float DAMAGE = 3.0f;
	private static final float DAMAGE_KICK = 6.0f;
	private static final float PLAYER_SHARE = 0.6f;
	private static final double SPEED = 1.5;
	private static final int LIFETIME_TICKS = 9;
	private static final int LONG_REACH_TICKS = 13;
	private static final double BURST_RADIUS = 3.0;

	private static final EntityDataAccessor<Boolean> KICK =
			SynchedEntityData.defineId(FlameFistEntity.class, EntityDataSerializers.BOOLEAN);

	public FlameFistEntity(EntityType<? extends FlameFistEntity> type, Level level) {
		super(type, level);
	}

	/** Leaves from the given place and flies to where the owner looks. */
	public FlameFistEntity(LivingEntity owner, Vec3 from, Vec3 aim, boolean kick) {
		super(ModEntities.FLAME_FIST, owner);
		entityData.set(KICK, kick);
		setPos(from);
		Vec3 way = aim.subtract(from).normalize().scale(SPEED);
		setDeltaMovement(way);
		hasImpulse = true;
	}

	public boolean isKick() {
		return entityData.get(KICK);
	}

	@Override
	protected float reach() {
		return isKick() ? 0.9f : 0.4f;
	}

	@Override
	protected int lifetime() {
		return getOwner() instanceof LivingEntity owner && BendingManager.has(owner, Skill.LONG_REACH) ? LONG_REACH_TICKS : LIFETIME_TICKS;
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		super.onHitEntity(result);
		if (!level().isClientSide && result.getEntity() instanceof LivingEntity target && getOwner() instanceof LivingEntity owner) {
			hit(owner, target, isKick() ? DAMAGE_KICK : DAMAGE);
		}
	}

	private void hit(LivingEntity owner, LivingEntity target, float damage) {
		// The punches come faster than the game lets somebody be hurt.
		target.invulnerableTime = 0;
		if (Heat.strike(this, owner, target, damage, PLAYER_SHARE, 2.0f) && !Targeting.isHeld(target)) {
			Vec3 way = getDeltaMovement();
			target.knockback(isKick() ? 0.9 : 0.25, -way.x, -way.z);
		}
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (level().isClientSide) {
			return;
		}
		if (isKick() && getOwner() instanceof LivingEntity owner && BendingManager.has(owner, Skill.POWDER_KICK)) {
			LivingEntity struck = result instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living ? living : null;
			level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BURST_RADIUS), other -> other != struck
					&& Targeting.canHurt(owner, other) && other.distanceTo(this) < BURST_RADIUS && other.hasLineOfSight(this))
					.forEach(other -> hit(owner, other, DAMAGE_KICK * 0.7f));
			level().playSound(null, getX(), getY(), getZ(), ModSounds.LITTLE_SUN_BURST, SoundSource.PLAYERS, 0.6f, 1.5f);
		}
		level().playSound(null, getX(), getY(), getZ(), ModSounds.FLAME_FIST_HIT, SoundSource.PLAYERS, isKick() ? 1.0f : 0.7f, isKick() ? 0.8f : 1.2f);
		discard();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(KICK, false);
	}
}
