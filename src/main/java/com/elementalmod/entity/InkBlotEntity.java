package com.elementalmod.entity;

import com.elementalmod.bending.Ink;
import com.elementalmod.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The ink in the eyes of somebody. It only shows what is going on, Ink does the rest. */
public class InkBlotEntity extends InkEntity {
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(InkBlotEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TICKS = SynchedEntityData.defineId(InkBlotEntity.class, EntityDataSerializers.INT);

	public InkBlotEntity(EntityType<? extends InkBlotEntity> type, Level level) {
		super(type, level);
	}

	public InkBlotEntity(LivingEntity owner, LivingEntity target, int ticks) {
		super(ModEntities.INK_BLOT, owner, target.getEyePosition());
		entityData.set(TARGET, target.getId());
		entityData.set(TICKS, ticks);
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	/** What is left of it, 1 to 0. */
	public float left(float partialTick) {
		return Mth.clamp(1.0f - (tickCount + partialTick) / entityData.get(TICKS), 0.0f, 1.0f);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity target = target();
		if (target == null || !target.isAlive() || tickCount > entityData.get(TICKS)) {
			discard();
			return;
		}
		setPos(target.getEyePosition());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(TICKS, 1);
	}
}
