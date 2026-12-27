package com.elementalmod.entity;

import net.minecraft.world.entity.LivingEntity;

/** An entity that holds one or more targets in place. A target can only be held by one at a time. */
public interface Holder {
	boolean isHolding(LivingEntity target);
}
