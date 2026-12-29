package com.elementalmod.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Bent sound that belongs to somebody. */
public abstract class SoundEntity extends WindEntity implements BentSound {
	protected SoundEntity(EntityType<? extends SoundEntity> type, Level level) {
		super(type, level);
	}

	protected SoundEntity(EntityType<? extends SoundEntity> type, LivingEntity owner) {
		this(type, owner.level());
		setOwner(owner);
		setPos(owner.position());
	}
}
