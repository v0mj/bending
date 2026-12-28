package com.elementalmod.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Bent earth that stays in one place or moves by itself. */
public abstract class EarthEntity extends BentEntity implements BentEarth {
	private static final EntityDataAccessor<BlockState> GROUND =
			SynchedEntityData.defineId(EarthEntity.class, EntityDataSerializers.BLOCK_STATE);

	protected EarthEntity(EntityType<? extends EarthEntity> type, Level level) {
		super(type, level);
	}

	protected EarthEntity(EntityType<? extends EarthEntity> type, LivingEntity owner, Vec3 place, BlockState ground) {
		this(type, owner.level());
		setOwner(owner);
		setPos(place);
		entityData.set(GROUND, ground);
	}

	@Override
	public BlockState ground() {
		return entityData.get(GROUND);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(GROUND, Blocks.DIRT.defaultBlockState());
	}
}
