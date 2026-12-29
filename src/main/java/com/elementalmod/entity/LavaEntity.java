package com.elementalmod.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bent lava that stays in one place or goes with its owner. */
public abstract class LavaEntity extends BentEntity implements BentLava {
	protected LavaEntity(EntityType<? extends LavaEntity> type, Level level) {
		super(type, level);
	}

	protected LavaEntity(EntityType<? extends LavaEntity> type, LivingEntity owner, Vec3 place) {
		this(type, owner.level());
		setOwner(owner);
		setPos(place);
	}
}
