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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/** The shadow of somebody, torn off the ground. It stands up and beats whoever it belonged to, and then others. */
public class StolenShadowEntity extends ShadowEntity {
	public static final int RISE_TICKS = 12;
	public static final int FADE_TICKS = 10;
	private static final int TICKS = 200;
	private static final int TICKS_LONG = 320;
	private static final double SPEED = 0.34;
	private static final int HIT_TICKS = 15;
	private static final float DAMAGE = 4.0f;
	private static final double NEXT_RANGE = 14.0;
	private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(StolenShadowEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> BLOWS = SynchedEntityData.defineId(StolenShadowEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(StolenShadowEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> FADING = SynchedEntityData.defineId(StolenShadowEntity.class, EntityDataSerializers.BOOLEAN);
	private LivingEntity target;
	private int nextHit = RISE_TICKS + 4;
	private int fadeTicks;
	private int sinceBlow = 100;

	public StolenShadowEntity(EntityType<? extends StolenShadowEntity> type, Level level) {
		super(type, level);
	}

	public StolenShadowEntity(LivingEntity owner, LivingEntity victim) {
		super(ModEntities.STOLEN_SHADOW, owner, victim.position());
		Vec3 aside = victim.position().subtract(owner.position()).multiply(1.0, 0.0, 1.0).normalize();
		setPos(Ground.surface(this, victim.position().add(aside.scale(0.5 + victim.getBbWidth())), 1.2, 4.0));
		entityData.set(VICTIM, victim.getId());
		entityData.set(FACING, victim.getYRot());
		target = victim;
	}

	/** Whose shadow it is. */
	@Nullable
	public LivingEntity victim() {
		return level().getEntity(entityData.get(VICTIM)) instanceof LivingEntity living ? living : null;
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public int fadeTicks() {
		return fadeTicks;
	}

	/** Ticks since its last blow. */
	public int sinceBlow() {
		return sinceBlow;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (BLOWS.equals(key)) {
			sinceBlow = 0;
		}
	}

	@Override
	public void tick() {
		super.tick();
		sinceBlow++;
		if (entityData.get(FADING)) {
			if (++fadeTicks > FADE_TICKS && !level().isClientSide) {
				discard();
			}
			return;
		}
		if (level().isClientSide || tickCount < RISE_TICKS) {
			return;
		}
		if (isAbandoned(60.0) || !(owner() instanceof ServerPlayer owner) || tickCount > (BendingManager.has(owner, Skill.LONG_SHADOW) ? TICKS_LONG : TICKS)) {
			entityData.set(FADING, true);
			play(ModSounds.HANDS_END, 0.8f, 0.8f);
			return;
		}
		if (target == null || !target.isAlive() || target.isRemoved() || !canHurt(owner, target)) {
			target = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(NEXT_RANGE), other -> canHurt(owner, other) && (other instanceof Enemy || other == owner.getLastHurtByMob() || other == owner.getLastHurtMob()))
					.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
			return;
		}
		Vec3 way = target.position().subtract(position());
		float goal = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
		entityData.set(FACING, facing() + Mth.wrapDegrees(goal - facing()) * 0.4f);
		double near = 0.9 + target.getBbWidth() / 2.0;
		if (way.horizontalDistance() > near) {
			Vec3 next = position().add(way.multiply(1.0, 0.0, 1.0).normalize().scale(Math.min(SPEED, way.horizontalDistance() - near + 0.05)));
			Vec3 ground = Ground.surface(this, next.add(0.0, Mth.clamp(way.y, -0.5, 0.5), 0.0), 1.6, 3.0);
			setPos(next.x, Mth.lerp(0.5, getY(), ground.y), next.z);
		}
		if (tickCount >= nextHit && way.horizontalDistance() < near + 0.7 && Math.abs(way.y) < 2.5) {
			nextHit = tickCount + HIT_TICKS;
			entityData.set(BLOWS, entityData.get(BLOWS) + 1);
			if (Shadow.strike(this, owner, target, DAMAGE)) {
				target.knockback(0.25, -way.x, -way.z);
				play(ModSounds.CLAWS_HIT, 0.8f, 0.8f);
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
		builder.define(VICTIM, 0);
		builder.define(BLOWS, 0);
		builder.define(FACING, 0.0f);
		builder.define(FADING, false);
	}
}
