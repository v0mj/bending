package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.Ink;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A drawing that flies back out of the Paper Screen. */
public class InkShotEntity extends ThrowableProjectile implements BentInk {
	private static final double AIM_RANGE = 40.0;
	private static final float SPEED = 1.7f;
	private static final int LIFETIME_TICKS = 50;
	private static final float DAMAGE = 4.0f;

	public InkShotEntity(EntityType<? extends InkShotEntity> type, Level level) {
		super(type, level);
	}

	public InkShotEntity(ServerPlayer owner, Vec3 place) {
		super(ModEntities.INK_SHOT, owner, owner.level());
		setPos(place);
		Vec3 eye = owner.getEyePosition();
		LivingEntity target = Targeting.aimedAt(owner, AIM_RANGE);
		Vec3 aim = target != null ? target.getBoundingBox().getCenter() : level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		Vec3 way = aim.distanceTo(eye) < 3.5 ? owner.getLookAngle() : aim.subtract(position()).normalize();
		shoot(way.x, way.y + 0.0035 * aim.distanceTo(eye), way.z, SPEED, 2.0f);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && !isPassenger() && tickCount > LIFETIME_TICKS) {
			discard();
		}
	}

	@Override
	protected boolean canHitEntity(Entity target) {
		return super.canHitEntity(target) && !(target instanceof InkShotEntity)
				&& !(getOwner() instanceof LivingEntity owner && target instanceof LivingEntity living && !Targeting.canHurt(owner, living));
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		super.onHitEntity(result);
		if (!level().isClientSide && result.getEntity() instanceof LivingEntity target && getOwner() instanceof LivingEntity owner) {
			Ink.strike(this, owner, target, DAMAGE);
		}
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (!level().isClientSide) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.BRUSH_HIT, SoundSource.PLAYERS, 0.7f, 1.1f + 0.2f * random.nextFloat());
			discard();
		}
	}

	@Override
	protected double getDefaultGravity() {
		return 0.015;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}
}
