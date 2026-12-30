package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Time stands still around the player, for everything but themself. What they throw hangs in the air until it runs on. */
public class TimeStopEntity extends TimeEntity {
	/** The wave that stops everything takes so long to reach its edge. */
	public static final int SPREAD_TICKS = 10;
	public static final int FADE_TICKS = 12;
	public static final double RADIUS = 22.0;
	private static final int TICKS = 120;
	private static final int TICKS_LONG = 170;
	private static final int TICKS_PLAYER = 56;
	/** A shot of the player flies this long before it stops too. */
	private static final int SHOT_TICKS = 5;
	private static final EntityDataAccessor<Boolean> FADING = SynchedEntityData.defineId(TimeStopEntity.class, EntityDataSerializers.BOOLEAN);
	private int fadeTicks;

	public TimeStopEntity(EntityType<? extends TimeStopEntity> type, Level level) {
		super(type, level);
	}

	public TimeStopEntity(LivingEntity owner) {
		super(ModEntities.TIME_STOP, owner, owner.position().add(0.0, 1.0, 0.0));
	}

	@Override
	public boolean isEnding() {
		return entityData.get(FADING);
	}

	public int fadeTicks() {
		return fadeTicks;
	}

	/** How far it reaches right now. */
	public double radius(float partialTick) {
		return RADIUS * Math.min(1.0, (tickCount + partialTick) / SPREAD_TICKS);
	}

	public void end() {
		if (!isEnding()) {
			entityData.set(FADING, true);
			play(ModSounds.TIME_RESUME, 1.8f, 1.0f);
			if (owner() instanceof ServerPlayer owner) {
				BendingMotion.TIME_RESUME.play(owner);
				BendingManager.startCooldown(owner, Abilities.TIME_STOP);
			}
		}
	}

	private boolean stops(LivingEntity owner, Entity other) {
		if (other == owner || other.getVehicle() == owner || other.hasPassenger(owner) || other.getBoundingBox().getCenter().distanceTo(position()) > radius(0.0f)) {
			return false;
		}
		return switch (other) {
			case Player player -> tickCount < TICKS_PLAYER && canHurt(owner, player);
			case LivingEntity living -> canHurt(owner, living);
			case Projectile shot -> shot.getOwner() != owner || shot.tickCount >= SHOT_TICKS;
			case BentEntity bent -> bent.owner() != owner;
			case RideEntity ride -> false;
			default -> !(other instanceof BentTime);
		};
	}

	@Override
	public void tick() {
		super.tick();
		if (isEnding()) {
			if (++fadeTicks > FADE_TICKS && !level().isClientSide) {
				discard();
			}
			return;
		}
		LivingEntity owner = owner();
		if (!level().isClientSide && (isAbandoned(48.0) || tickCount > (BendingManager.has(owner, Skill.LONG_STOP) ? TICKS_LONG : TICKS))) {
			end();
			return;
		}
		if (owner == null) {
			return;
		}
		level().getEntities(this, getBoundingBox().inflate(RADIUS + 1.0), other -> stops(owner, other)).forEach(Stoppable::stop);
		if (!level().isClientSide && tickCount % 20 == 0) {
			play(ModSounds.TICK, 1.0f, tickCount % 40 == 0 ? 0.7f : 0.8f);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(RADIUS);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FADING, false);
	}
}
