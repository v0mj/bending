package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Lava;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a splash of lava leaves on the ground. It burns whoever steps into it until it has turned to stone. */
public class LavaPuddleEntity extends LavaEntity {
	private static final int BURN_INTERVAL_TICKS = 10;
	private static final float DAMAGE = 2.0f;

	private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(LavaPuddleEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(LavaPuddleEntity.class, EntityDataSerializers.INT);

	public LavaPuddleEntity(EntityType<? extends LavaPuddleEntity> type, Level level) {
		super(type, level);
	}

	public LavaPuddleEntity(LivingEntity owner, Vec3 place, float radius, int ticks) {
		super(ModEntities.LAVA_PUDDLE, owner, place);
		entityData.set(RADIUS, radius);
		entityData.set(LIFE, BendingManager.has(owner, Skill.STICKY_LAVA) ? 2 * ticks : ticks);
	}

	public float radius() {
		return entityData.get(RADIUS);
	}

	public int life() {
		return entityData.get(LIFE);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		if (owner == null || tickCount > life()) {
			discard();
			return;
		}
		// The splash itself has just hurt everybody, so it starts a little later.
		if (tickCount % BURN_INTERVAL_TICKS == 0) {
			level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position(), 2.0 * radius() + 1.0, 4.0, 2.0 * radius() + 1.0),
					other -> canHurt(owner, other) && Lava.covers(position(), radius(), other)).forEach(other -> Lava.strike(this, owner, other, DAMAGE));
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(radius() + 1.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(RADIUS, 1.0f);
		builder.define(LIFE, 60);
	}
}
