package com.elementalmod.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Bent metal that belongs to somebody. */
public abstract class MetalEntity extends BentEntity implements BentMetal {
	protected MetalEntity(EntityType<? extends MetalEntity> type, Level level) {
		super(type, level);
	}

	protected MetalEntity(EntityType<? extends MetalEntity> type, LivingEntity owner) {
		this(type, owner.level());
		setOwner(owner);
		setPos(owner.position());
	}
}
