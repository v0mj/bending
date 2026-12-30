package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Skill;
import com.elementalmod.bending.Time;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The face of a clock on the ground. Its hand races around, cuts whoever it crosses, and strikes twelve. */
public class ClockFaceEntity extends TimeEntity {
	public static final int GROW_TICKS = 8;
	public static final int RUN_TICKS = 62;
	public static final int FADE_TICKS = 14;
	private static final double TURNS = 4.0;
	private static final double RADIUS = 5.0;
	private static final double RADIUS_WIDE = 7.0;
	private static final double HIGH = 2.6;
	private static final float DAMAGE = 3.0f;
	private static final float DAMAGE_TWELVE = 10.0f;
	private static final EntityDataAccessor<Boolean> WIDE = SynchedEntityData.defineId(ClockFaceEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(ClockFaceEntity.class, EntityDataSerializers.FLOAT);

	public ClockFaceEntity(EntityType<? extends ClockFaceEntity> type, Level level) {
		super(type, level);
	}

	public ClockFaceEntity(LivingEntity owner, Vec3 place) {
		super(ModEntities.CLOCK_FACE, owner, place);
		entityData.set(WIDE, BendingManager.has(owner, Skill.LONG_SWEEP));
		entityData.set(FACING, owner.getYRot());
	}

	public double radius() {
		return entityData.get(WIDE) ? RADIUS_WIDE : RADIUS;
	}

	/** Which way twelve is, in degrees. */
	public float facing() {
		return entityData.get(FACING);
	}

	/** How far the hand has turned from twelve, in radians, clockwise from above. */
	public static double angle(float ticks) {
		double share = Mth.clamp((ticks - GROW_TICKS) / RUN_TICKS, 0.0, 1.0);
		return TURNS * Mth.TWO_PI * Math.pow(share, 1.8);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || tickCount > GROW_TICKS + RUN_TICKS + FADE_TICKS) {
			discard();
			return;
		}
		int run = tickCount - GROW_TICKS;
		if (run <= 0 || run > RUN_TICKS) {
			return;
		}
		double before = angle(tickCount - 1);
		double now = angle(tickCount);
		if ((int) (before / (Mth.TWO_PI / 4.0)) != (int) (now / (Mth.TWO_PI / 4.0))) {
			play(ModSounds.TICK, 0.9f, 0.8f + 0.6f * run / RUN_TICKS);
		}
		boolean twelve = run == RUN_TICKS;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius(), HIGH, radius()), other -> canHurt(owner, other))) {
			Vec3 way = other.position().subtract(position());
			if (way.horizontalDistance() > radius() + other.getBbWidth() / 2.0 || way.y < -1.5 || way.y > HIGH) {
				continue;
			}
			if (twelve) {
				if (Time.strike(this, owner, other, DAMAGE_TWELVE)) {
					Ink.push(other, position(), 0.3, 0.62);
				}
				continue;
			}
			double there = Math.atan2(-way.x, way.z) - facing() * Mth.DEG_TO_RAD;
			double from = Mth.positiveModulo(there - before, (double) Mth.TWO_PI);
			if (from <= now - before && Time.strike(this, owner, other, DAMAGE)) {
				// The hand must not throw anybody off the clock before it strikes twelve.
				other.setDeltaMovement(way.multiply(-0.06, 0.0, -0.06));
				other.hurtMarked = true;
				level().playSound(null, other.getX(), other.getY(0.5), other.getZ(), ModSounds.HAND_HIT, SoundSource.PLAYERS, 0.8f, 1.1f);
			}
		}
		if (twelve) {
			play(ModSounds.STRIKE_TWELVE, 1.8f, 1.0f);
			Time.spark((ServerLevel) level(), position().add(0.0, 0.4, 0.0), 80, radius() * 0.4, 0.2);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(8.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(WIDE, false);
		builder.define(FACING, 0.0f);
	}
}
