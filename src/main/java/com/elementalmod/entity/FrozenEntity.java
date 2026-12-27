package com.elementalmod.entity;

import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The ice around one target, which cannot move in it. The next blow shatters it and hurts a lot. */
public class FrozenEntity extends Entity implements Holder {
	private static final int HOLD_TICKS = 100;
	private static final int HOLD_TICKS_PLAYER = 40;
	private static final float SHATTER_DAMAGE = 14.0f;
	private static final float SHATTER_DAMAGE_PLAYER = 7.0f;

	private static final EntityDataAccessor<Integer> TARGET =
			SynchedEntityData.defineId(FrozenEntity.class, EntityDataSerializers.INT);

	public FrozenEntity(EntityType<? extends FrozenEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public FrozenEntity(Level level, LivingEntity target) {
		this(ModEntities.FROZEN, level);
		setPos(target.position());
		entityData.set(TARGET, target.getId());
	}

	/** Somebody was hurt by somebody. If there is ice around them, it shatters. */
	public static void onBlow(LivingEntity target, Entity attacker) {
		if (((Freezable) target).elementalmod$isFrozen()) {
			target.level().getEntitiesOfClass(FrozenEntity.class, target.getBoundingBox().inflate(4.0),
					ice -> ice.isHolding(target) && !ice.isRemoved()).forEach(ice -> ice.shatter(target, attacker));
		}
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return target() == target;
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity target = target();
		if (target != null) {
			((Freezable) target).elementalmod$keepFrozen();
			setPos(target.position());
		}
		if (level().isClientSide) {
			return;
		}
		if (target == null || target.isRemoved() || target.isSpectator()) {
			discard();
		} else if (!target.isAlive()) {
			breakApart(target);
		} else if (tickCount >= (target instanceof Player ? HOLD_TICKS_PLAYER : HOLD_TICKS)) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.WATER_HIT, SoundSource.PLAYERS, 0.6f, 1.4f);
			discard();
		} else {
			// It still falls, but does not slide.
			target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
			target.clearFire();
			if (target instanceof Mob mob) {
				mob.getNavigation().stop();
			}
		}
	}

	private void shatter(LivingEntity target, Entity attacker) {
		// First, or this blow would shatter it again.
		breakApart(target);
		target.invulnerableTime = 0;
		target.hurt(damageSources().thrown(this, attacker), target instanceof Player ? SHATTER_DAMAGE_PLAYER : SHATTER_DAMAGE);
	}

	private void breakApart(LivingEntity target) {
		discard();
		level().playSound(null, getX(), getY(), getZ(), ModSounds.FREEZE_SHATTER, SoundSource.PLAYERS, 1.2f, 0.7f);
		if (level() instanceof ServerLevel server) {
			Vec3 middle = target.getBoundingBox().getCenter();
			double wide = target.getBbWidth() * 0.5;
			double high = target.getBbHeight() * 0.35;
			for (Block block : new Block[] {Blocks.ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE}) {
				server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()),
						middle.x, middle.y, middle.z, 45, wide, high, wide, 0.35);
			}
			server.sendParticles(ParticleTypes.SNOWFLAKE, middle.x, middle.y, middle.z, 40, wide, high, wide, 0.22);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(3.0);
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		// It follows its target by itself.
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
