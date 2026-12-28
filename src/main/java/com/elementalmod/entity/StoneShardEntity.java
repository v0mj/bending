package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.Ground;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** One rock of Stone Armor that was shot off. */
public class StoneShardEntity extends ThrowableProjectile implements BentEarth {
	private static final double AIM_RANGE = 40.0;
	private static final float SPEED = 1.9f;
	private static final int LIFETIME_TICKS = 50;
	private static final float DAMAGE = 3.0f;
	private static final float PLAYER_SHARE = 0.55f;

	private static final EntityDataAccessor<BlockState> GROUND = SynchedEntityData.defineId(StoneShardEntity.class, EntityDataSerializers.BLOCK_STATE);

	public StoneShardEntity(EntityType<? extends StoneShardEntity> type, Level level) {
		super(type, level);
	}

	public StoneShardEntity(ServerPlayer owner, BlockState ground, int piece) {
		super(ModEntities.STONE_SHARD, owner, owner.level());
		entityData.set(GROUND, ground);
		setPos(StoneArmorEntity.place(owner, piece));
		Vec3 eye = owner.getEyePosition();
		LivingEntity target = Targeting.aimedAt(owner, AIM_RANGE);
		Vec3 aim = target != null ? target.getBoundingBox().getCenter() : level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		Vec3 way = aim.distanceTo(eye) < 3.0 ? owner.getLookAngle() : aim.subtract(position()).normalize();
		shoot(way.x, way.y + 0.004 * aim.distanceTo(eye) * getDefaultGravity() / 0.02, way.z, SPEED, 1.5f);
	}

	@Override
	public BlockState ground() {
		return entityData.get(GROUND);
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
		return super.canHitEntity(target) && !(target instanceof StoneShardEntity)
				&& !(getOwner() instanceof LivingEntity owner && target instanceof LivingEntity living && !Targeting.canHurt(owner, living));
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		super.onHitEntity(result);
		if (!level().isClientSide && result.getEntity() instanceof LivingEntity target && getOwner() instanceof LivingEntity owner) {
			// They come faster than the game lets the same creature be hurt.
			target.invulnerableTime = 0;
			Ground.strike(this, owner, target, DAMAGE, PLAYER_SHARE);
		}
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (!level().isClientSide) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.ARMOR_HIT, SoundSource.PLAYERS, 0.8f, 0.9f + 0.3f * random.nextFloat());
			discard();
		}
	}

	@Override
	protected double getDefaultGravity() {
		return 0.02;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(GROUND, Blocks.DIRT.defaultBlockState());
	}
}
