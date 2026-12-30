package com.elementalmod.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What lasts and is made of shadow. */
public abstract class ShadowEntity extends BentEntity implements BentShadow {
	protected ShadowEntity(EntityType<? extends ShadowEntity> type, Level level) {
		super(type, level);
	}

	protected ShadowEntity(EntityType<? extends ShadowEntity> type, LivingEntity owner, Vec3 place) {
		this(type, owner.level());
		setOwner(owner);
		setPos(place);
	}

	/** Whether the one it belongs to can no longer hold it together. */
	protected boolean isAbandoned(double leash) {
		LivingEntity owner = owner();
		return owner == null || !owner.isAlive() || owner.isSpectator() || distanceTo(owner) > leash;
	}
}
