package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.Metal;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Something that a Magnet has shot off: a splinter of steel, an arrow or a weapon. */
public class SteelShotEntity extends ThrowableProjectile implements BentMetal {
	private static final double AIM_RANGE = 44.0;
	private static final float SPEED = 2.1f;
	private static final int LIFETIME_TICKS = 50;
	private static final double GRAVITY = 0.012;
	private static final float DAMAGE = 4.0f;
	private static final float WEAPON_DAMAGE = 9.0f;

	private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(SteelShotEntity.class, EntityDataSerializers.ITEM_STACK);

	public SteelShotEntity(EntityType<? extends SteelShotEntity> type, Level level) {
		super(type, level);
	}

	public SteelShotEntity(ServerPlayer owner, ItemStack item, Vec3 place) {
		super(ModEntities.STEEL_SHOT, owner, owner.level());
		entityData.set(ITEM, item);
		setPos(place);
		Vec3 eye = owner.getEyePosition();
		LivingEntity target = Targeting.aimedAt(owner, AIM_RANGE);
		Vec3 aim = target != null ? target.getBoundingBox().getCenter() : level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		Vec3 way = aim.distanceTo(eye) < 3.0 ? owner.getLookAngle() : aim.subtract(place).normalize();
		// A little higher the further it is, against the fall.
		shoot(way.x, way.y + 0.5 * GRAVITY * aim.distanceTo(eye) / (SPEED * SPEED), way.z, SPEED, 1.0f);
	}

	public ItemStack item() {
		return entityData.get(ITEM);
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
		return super.canHitEntity(target) && !(target instanceof SteelShotEntity)
				&& !(getOwner() instanceof LivingEntity owner && target instanceof LivingEntity living && !Targeting.canHurt(owner, living));
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		super.onHitEntity(result);
		if (!level().isClientSide && result.getEntity() instanceof LivingEntity target && getOwner() instanceof LivingEntity owner) {
			boolean isWeapon = !item().is(Items.IRON_NUGGET) && !item().is(Items.ARROW);
			Metal.strike(this, owner, target, isWeapon ? WEAPON_DAMAGE : DAMAGE);
		}
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (!level().isClientSide) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.STEEL_HIT, SoundSource.PLAYERS, 0.9f, 0.9f + 0.3f * random.nextFloat());
			discard();
		}
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ITEM, ItemStack.EMPTY);
	}
}
