package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Shadow;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Hands that reach out of a pool of shadow, take hold of one target and drag on it. */
public class ShadowHandsEntity extends ShadowEntity implements Holder {
	public static final int GRAB_TICKS = 6;
	public static final int FADE_TICKS = 8;
	private static final int HOLD_TICKS = 60;
	private static final int HOLD_TICKS_PLAYER = 34;
	private static final int MORE_TICKS = 24;
	private static final int SQUEEZE_TICKS = 20;
	private static final float DAMAGE = 3.0f;
	private static final double CATCH_DISTANCE = 2.2;
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(ShadowHandsEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> FADING = SynchedEntityData.defineId(ShadowHandsEntity.class, EntityDataSerializers.BOOLEAN);
	private int fadeTicks;

	public ShadowHandsEntity(EntityType<? extends ShadowHandsEntity> type, Level level) {
		super(type, level);
	}

	public ShadowHandsEntity(LivingEntity owner, LivingEntity target) {
		super(ModEntities.SHADOW_HANDS, owner, target.position());
		setPos(Ground.surface(this, target.position(), 0.4, 8.0));
		entityData.set(TARGET, target.getId());
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return !entityData.get(FADING) && target() == target;
	}

	/** Ticks since they let go, or 0. */
	public int fadeTicks() {
		return fadeTicks;
	}

	@Override
	public void tick() {
		super.tick();
		if (entityData.get(FADING)) {
			if (++fadeTicks > FADE_TICKS && !level().isClientSide) {
				discard();
			}
			return;
		}
		if (level().isClientSide) {
			return;
		}
		LivingEntity target = target();
		if (isAbandoned(48.0) || target == null || !target.isAlive() || target.isSpectator() || !(owner() instanceof ServerPlayer owner)) {
			entityData.set(FADING, true);
			return;
		}
		boolean more = BendingManager.has(owner, Skill.MORE_HANDS);
		int held = tickCount - GRAB_TICKS;
		if (held == 0 && target.position().distanceTo(position()) > CATCH_DISTANCE + 2.0 || held > (target instanceof Player ? HOLD_TICKS_PLAYER : HOLD_TICKS) + (more ? MORE_TICKS : 0)) {
			entityData.set(FADING, true);
			play(ModSounds.HANDS_END, 0.8f, 1.0f);
			return;
		}
		Vec3 way = position().subtract(target.position());
		if (held >= 0) {
			target.stopRiding();
			push(target, new Vec3(way.x * 0.5, Math.max(-0.7, way.y * 0.6), way.z * 0.5));
			target.resetFallDistance();
			if (target instanceof Mob mob) {
				mob.getNavigation().stop();
			}
			if (held % SQUEEZE_TICKS == 0) {
				Shadow.strike(this, owner, target, DAMAGE);
				play(ModSounds.HANDS_GRAB, 0.9f, 0.9f);
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(4.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(FADING, false);
	}
}
