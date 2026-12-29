package com.elementalmod.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What lasts and is painted with ink. */
public abstract class InkEntity extends BentEntity implements BentInk {
	protected InkEntity(EntityType<? extends InkEntity> type, Level level) {
		super(type, level);
	}

	protected InkEntity(EntityType<? extends InkEntity> type, LivingEntity owner, Vec3 place) {
		this(type, owner.level());
		setOwner(owner);
		setPos(place);
	}

	/** Whether the one who painted it can no longer hold it together. */
	protected boolean isAbandoned(double leash) {
		LivingEntity owner = owner();
		return owner == null || !owner.isAlive() || owner.isSpectator() || distanceTo(owner) > leash;
	}
}
