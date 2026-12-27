package com.elementalmod.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bent wind. */
public abstract class WindEntity extends BentEntity {
	protected WindEntity(EntityType<? extends WindEntity> type, Level level) {
		super(type, level);
	}

	/** Throws someone away with a gust. Whoever is hard to knock back flies less far. */
	protected static void blowAway(Entity target, Vec3 velocity) {
		double share = target instanceof LivingEntity living ? 1.0 - living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 1.0;
		if (share <= 0.0) {
			return;
		}
		push(target, velocity.scale(share));
		if (target.level() instanceof ServerLevel level) {
			Vec3 middle = target.getBoundingBox().getCenter();
			level.sendParticles(ParticleTypes.GUST, middle.x, middle.y, middle.z, 1, 0.0, 0.0, 0.0, 0.0);
			level.sendParticles(ParticleTypes.SMALL_GUST, middle.x, middle.y, middle.z, 6, 0.5, 0.5, 0.5, 0.0);
		}
	}
}
