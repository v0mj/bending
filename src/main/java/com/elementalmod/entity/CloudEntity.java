package com.elementalmod.entity;

import com.elementalmod.registry.ModEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** A small cloud that carries everybody for a while. It can be jumped through from below, and nobody lands on it hard. */
public class CloudEntity extends WindEntity {
	public static final float WIDTH = 1.9f;
	public static final float HEIGHT = 0.35f;
	public static final int LIFETIME_TICKS = 120;
	/** Whoever falls toward it is caught from this far above. */
	private static final double SOFT_ABOVE = 5.0;

	public CloudEntity(EntityType<? extends CloudEntity> type, Level level) {
		super(type, level);
	}

	/** Its top is at the given height. */
	public CloudEntity(LivingEntity owner, double x, double top, double z) {
		this(ModEntities.CLOUD, owner.level());
		setOwner(owner);
		setPos(x, top - HEIGHT, z);
	}

	/** Whether somebody is above it, and not below or inside of it. */
	public boolean carries(Entity entity) {
		return entity.getY() >= getY() + HEIGHT - 0.05;
	}

	@Override
	public boolean canBeCollidedWith() {
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (tickCount > LIFETIME_TICKS) {
			discard();
			return;
		}
		level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(0.0, SOFT_ABOVE, 0.0), this::carries)
				.forEach(Entity::resetFallDistance);
	}
}
