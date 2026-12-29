package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A painted mountain that springs up below somebody and throws them into the air. */
public class InkPeakEntity extends InkEntity {
	public static final int RISE_TICKS = 5;
	public static final int STAY_TICKS = 46;
	public static final int FADE_TICKS = 10;
	public static final float RADIUS = 1.9f;
	private static final int HIT_TICK = 3;
	private static final float DAMAGE = 5.0f;
	private static final float DAMAGE_STEEP = 7.0f;

	public InkPeakEntity(EntityType<? extends InkPeakEntity> type, Level level) {
		super(type, level);
	}

	public InkPeakEntity(LivingEntity owner, Vec3 place) {
		super(ModEntities.INK_PEAK, owner, place);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (tickCount == 1) {
			play(ModSounds.PAINTING_PEAK, 1.0f, 0.9f + 0.2f * random.nextFloat());
		}
		if (tickCount == HIT_TICK && owner() instanceof ServerPlayer owner) {
			for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS, 1.5, RADIUS), other -> canHurt(owner, other)
					&& other.position().subtract(position()).horizontalDistance() < RADIUS)) {
				if (Ink.strike(this, owner, other, BendingManager.has(owner, Skill.STEEP_PEAKS) ? DAMAGE_STEEP : DAMAGE)) {
					Ink.push(other, position(), 0.18, 0.85);
				}
			}
		}
		if (tickCount > STAY_TICKS + FADE_TICKS) {
			discard();
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(5.0, 7.0, 5.0);
	}
}
