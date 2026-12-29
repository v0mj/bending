package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Ink;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The mark of its owner, painted into the sky in red, one stroke after another while the key is held. Let go it falls flat on
 * the ground, crushes whoever is below it, and stays there for a while.
 */
public class SealEntity extends InkEntity {
	/** It cannot fall before the first stroke is done. */
	private static final int READY_TICKS = 8;
	public static final int FALL_TICKS = 5;
	public static final int STAY_TICKS = 90;
	public static final double HEIGHT = 7.0;
	private static final double AIM_RANGE = 26.0;
	private static final double RADIUS = 2.4;
	private static final double RADIUS_FULL = 4.8;
	private static final float DAMAGE = 9.0f;
	private static final float DAMAGE_FULL = 20.0f;
	private static final float EDGE_SHARE = 0.6f;
	private static final double LEASH = 56.0;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SealEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(SealEntity.class, EntityDataSerializers.FLOAT);
	/** The age at which it began to fall, or 0. */
	private static final EntityDataAccessor<Integer> FALL_START = SynchedEntityData.defineId(SealEntity.class, EntityDataSerializers.INT);

	private boolean letGo;
	private float shownSize;
	private float oldSize;

	public SealEntity(EntityType<? extends SealEntity> type, Level level) {
		super(type, level);
	}

	public SealEntity(ServerPlayer owner) {
		super(ModEntities.SEAL, owner, Ground.lookedAt(owner, AIM_RANGE));
		entityData.set(FACING, owner.getYRot());
	}

	/** The one a player is still painting, or null. */
	@Nullable
	public static SealEntity of(Player player) {
		return player.level().getEntitiesOfClass(SealEntity.class, player.getBoundingBox().inflate(LEASH),
				seal -> seal.owner() == player && !seal.isFalling() && !seal.isRemoved()).stream().findFirst().orElse(null);
	}

	/** Its place is where it will land. */
	public static double radius(float size) {
		return Mth.lerp(size, RADIUS, RADIUS_FULL);
	}

	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public boolean isFalling() {
		return entityData.get(FALL_START) > 0;
	}

	/** Ticks since it began to fall, or a negative number. */
	public float fallTicks(float partialTick) {
		return isFalling() ? tickCount - entityData.get(FALL_START) + partialTick : -1.0f;
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	public void letGo() {
		letGo = true;
	}

	@Override
	public void tick() {
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (isAbandoned(LEASH) || !(owner() instanceof ServerPlayer owner)) {
			discard();
			return;
		}
		if (!isFalling()) {
			Vec3 goal = Ground.lookedAt(owner, AIM_RANGE);
			if (goal.distanceTo(position()) < 12.0) {
				setPos(position().lerp(goal, 0.35));
			} else {
				setPos(goal);
			}
			if (!letGo && tickCount > 1 && !BendingManager.isHolding(owner, Abilities.SEAL)) {
				letGo();
			}
			if (letGo && tickCount >= READY_TICKS) {
				setPos(Ground.surface(this, position(), 1.5, 5.0));
				entityData.set(FALL_START, tickCount);
				BendingMotion.SEAL_SLAM.play(owner);
				play(ModSounds.SEAL_FALL, 1.2f, 1.0f);
			}
			return;
		}
		float since = fallTicks(0.0f);
		if (since == FALL_TICKS) {
			land(owner);
		} else if (since > FALL_TICKS + STAY_TICKS) {
			discard();
		} else if (since > FALL_TICKS && tickCount % 5 == 0) {
			victims(owner).forEach(other -> {
				other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 1, false, false), owner);
				Ink.stain(owner, other);
			});
		}
	}

	private List<LivingEntity> victims(LivingEntity owner) {
		double radius = radius(entityData.get(SIZE));
		return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position(), 2.0 * radius, 3.0, 2.0 * radius), other -> canHurt(owner, other)
				&& other.position().subtract(position()).horizontalDistance() < radius * 1.15);
	}

	private void land(ServerPlayer owner) {
		float size = entityData.get(SIZE);
		double radius = radius(size);
		for (LivingEntity other : victims(owner)) {
			float edge = (float) Mth.clamp(other.position().subtract(position()).horizontalDistance() / radius, 0.0, 1.0);
			Ink.strike(this, owner, other, Mth.lerp(size, DAMAGE, DAMAGE_FULL) * Mth.lerp(edge * edge, 1.0f, EDGE_SHARE));
			if (!Targeting.isHeld(other)) {
				push(other, new Vec3(0.0, -0.6, 0.0));
			}
		}
		play(ModSounds.SEAL_LAND, 1.5f + size, 1.0f - 0.25f * size);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(6.0, HEIGHT + 4.0, 6.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(FACING, 0.0f);
		builder.define(FALL_START, 0);
	}
}
