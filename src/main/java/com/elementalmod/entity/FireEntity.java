package com.elementalmod.entity;

import com.elementalmod.bending.Heat;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Bent fire that lasts for a while. It turns blue together with its owner. */
public abstract class FireEntity extends BentEntity implements BentFire {
	private static final EntityDataAccessor<Boolean> BLUE =
			SynchedEntityData.defineId(FireEntity.class, EntityDataSerializers.BOOLEAN);

	protected FireEntity(EntityType<? extends FireEntity> type, Level level) {
		super(type, level);
	}

	protected FireEntity(EntityType<? extends FireEntity> type, LivingEntity owner) {
		this(type, owner.level());
		setOwner(owner);
		entityData.set(BLUE, Heat.isBlue(owner));
	}

	@Override
	public boolean isBlue() {
		return entityData.get(BLUE);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide) {
			entityData.set(BLUE, Heat.isBlue(owner()));
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(BLUE, false);
	}
}
