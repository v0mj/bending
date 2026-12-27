package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A crest of water that carries one player above water or land. */
public class WaterSurfEntity extends RideEntity {
	/** Blocks per tick. */
	public static final double SPEED_ON_WATER = 0.62;
	private static final double SPEED_ON_LAND = 0.44;
	private static final double RIP_CURRENT_SHARE = 1.25;
	/** Height of the rider above the surface, normally and while jump is held. */
	private static final double HEIGHT = 1.7;
	private static final double MAX_HEIGHT = 4.5;
	/** Looks this many ticks ahead, to rise before a hill instead of bumping into it. */
	private static final double LOOK_AHEAD_TICKS = 5.0;
	private static final double FALL_ACCELERATION = 0.06;
	private static final double MAX_FALL_SPEED = 0.9;

	private static final int LAND_COST_INTERVAL_TICKS = 10;
	private static final int LAND_COST = 3;

	/** Whether the rider has learned Rip Current. Their client moves the wave, so it has to know. */
	private static final EntityDataAccessor<Boolean> FASTER = SynchedEntityData.defineId(WaterSurfEntity.class, EntityDataSerializers.BOOLEAN);

	private double height = HEIGHT;

	public WaterSurfEntity(EntityType<? extends WaterSurfEntity> type, Level level) {
		super(type, level);
	}

	public WaterSurfEntity(Level level, LivingEntity rider) {
		super(ModEntities.WATER_SURF, level, rider);
		entityData.set(FASTER, BendingManager.has(rider, Skill.RIP_CURRENT));
	}

	/** Riding on water is free. On land it uses up the rider's own. */
	@Override
	protected boolean pay(ServerPlayer rider) {
		if (tickCount % LAND_COST_INTERVAL_TICKS != 0) {
			return true;
		}
		Surface below = surfaceBelow(position());
		return below != null && below.water() || BendingManager.payUpkeep(rider, LAND_COST, Skill.GLIDE);
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.WATER_HIT;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		Surface below = surfaceBelow(position());
		double speed = below != null && below.water() ? SPEED_ON_WATER : SPEED_ON_LAND;
		Vec3 flat = steered(rider, entityData.get(FASTER) ? speed * RIP_CURRENT_SHARE : speed, 0.09, 0.045);
		double upward = getDeltaMovement().y;
		height += ((isRising() ? MAX_HEIGHT : HEIGHT) - height) * 0.08;
		if (below == null) {
			upward = Math.max(upward - FALL_ACCELERATION, -MAX_FALL_SPEED);
		} else {
			double surface = below.y();
			Surface ahead = surfaceBelow(position().add(flat.scale(LOOK_AHEAD_TICKS)).add(0.0, 1.0, 0.0));
			if (ahead != null) {
				surface = Math.max(surface, ahead.y());
			}
			double swell = 0.1 * Math.sin(tickCount * 0.13);
			upward = Mth.clamp((upward + (surface + height + swell - getY()) * 0.09) * 0.72, -MAX_FALL_SPEED, 0.42);
		}
		return new Vec3(flat.x, upward, flat.z);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FASTER, false);
	}
}