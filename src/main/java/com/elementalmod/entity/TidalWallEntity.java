package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * A wave that stands still before its owner. It swallows what is shot at them and keeps enemies out. Sent
 * off, it rolls ahead over the ground and carries everyone with it. Server and clients each move it.
 */
public class TidalWallEntity extends Entity {
	public static final double HALF_WIDTH = 3.5;
	public static final double HEIGHT = 3.2;
	/** Until it has risen. Before that it cannot be sent off, so a double press does not waste it. */
	public static final int RISE_TICKS = 8;
	public static final int ROLL_TICKS = 20;
	private static final int STAND_TICKS = 160;
	/** The owner may walk this far away from it. */
	private static final double LEASH = 32.0;

	private static final float DAMAGE = 7.0f;
	private static final float DAMAGE_PLAYER = 4.0f;
	private static final double PUSH = 0.38;
	/** How far before the wall it carries someone. Clients see mobs a few ticks late, so those have to be further ahead. */
	private static final double CARRY_AHEAD = 1.0;
	private static final double CARRY_MOB_AHEAD = 2.8;
	/** Fast projectiles fly several blocks in a tick. */
	private static final double PROJECTILE_SEARCH = HALF_WIDTH + 4.0;
	private static final double HALF_THICKNESS = 0.6;
	private static final double SLOWEST_SHOT = 0.3;
	/** What it can roll up in one tick, and how far it looks down for the ground. */
	private static final double STEP_UP = 1.1;
	private static final double STEP_DOWN = 4.0;

	private static final EntityDataAccessor<Float> FACING =
			SynchedEntityData.defineId(TidalWallEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> ROLLING =
			SynchedEntityData.defineId(TidalWallEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> OWNER =
			SynchedEntityData.defineId(TidalWallEntity.class, EntityDataSerializers.INT);

	@Nullable
	private ServerPlayer owner;
	private int rollTicks;
	private final Set<Entity> swept = new HashSet<>();

	public TidalWallEntity(EntityType<? extends TidalWallEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	public TidalWallEntity(ServerPlayer owner, Vec3 place, float facing) {
		this(ModEntities.TIDAL_WALL, owner.level());
		this.owner = owner;
		entityData.set(OWNER, owner.getId());
		entityData.set(FACING, facing);
		setPos(place.x, groundAt(owner, place), place.z);
	}

	/** The wall a player has raised, or null. */
	@Nullable
	public static TidalWallEntity of(ServerPlayer player) {
		return player.level().getEntitiesOfClass(TidalWallEntity.class, player.getBoundingBox().inflate(LEASH + ROLL_TICKS),
				wall -> wall.owner == player && !wall.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isOwnedBy(Entity entity) {
		return entityData.get(OWNER) == entity.getId();
	}

	public boolean isRolling() {
		return entityData.get(ROLLING);
	}

	public int rollTicks() {
		return rollTicks;
	}

	/** Level, away from the owner. */
	public Vec3 ahead() {
		return Vec3.directionFromRotation(0.0f, entityData.get(FACING));
	}

	public Vec3 side() {
		Vec3 ahead = ahead();
		return new Vec3(-ahead.z, 0.0, ahead.x);
	}

	/** Its ends bend back around the owner. How far ahead the wall is at so many blocks beside its middle. */
	public static double bow(double beside) {
		return -0.05 * beside * beside;
	}

	/** Sends it off. Returns whether it was ready for that. */
	public boolean roll() {
		if (isRolling() || tickCount < RISE_TICKS) {
			return false;
		}
		entityData.set(ROLLING, true);
		play(ModSounds.TIDAL_WALL_ROLL, 1.4f, 0.7f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		boolean goesOn = isRolling() ? advance() : tickCount < STAND_TICKS;
		if (level().isClientSide) {
			return;
		}
		if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level() || !goesOn || distanceTo(owner) > LEASH) {
			end();
			return;
		}
		swallowShots();
		meetEnemies();
	}

	/** One tick ahead over the ground. Returns false when it has run out or hits something it cannot roll up. */
	private boolean advance() {
		if (++rollTicks > ROLL_TICKS) {
			return false;
		}
		Vec3 next = position().add(ahead().scale(speed()));
		double ground = groundAt(this, next);
		if (ground > getY() + STEP_UP) {
			return false;
		}
		setPos(next.x, ground, next.z);
		return true;
	}

	private double speed() {
		return Math.min(0.85, 0.25 + 0.1 * rollTicks);
	}

	/** Water counts as ground too. Over a deep drop it sinks slowly. */
	private static double groundAt(Entity entity, Vec3 at) {
		HitResult hit = entity.level().clip(new ClipContext(at.add(0.0, STEP_UP + 0.15, 0.0), at.subtract(0.0, STEP_DOWN, 0.0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
		return hit.getType() == HitResult.Type.MISS ? at.y - 0.3 : hit.getLocation().y;
	}

	private void swallowShots() {
		for (Projectile shot : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(PROJECTILE_SEARCH), this::isForeign)) {
			Vec3 place = meets(shot);
			if (place == null) {
				continue;
			}
			((ServerLevel) level()).sendParticles(ParticleTypes.SPLASH, place.x, place.y, place.z, 24, 0.25, 0.25, 0.25, 0.2);
			play(ModSounds.WATER_HIT, 0.8f, 1.2f);
			if (shot instanceof AbstractHurtingProjectile) {
				// Fireballs and the like would speed up again.
				level().playSound(null, place.x, place.y, place.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6f, 1.2f);
				shot.discard();
			} else if (shot instanceof WaterShotEntity) {
				shot.discard();
			} else {
				// It sinks to the ground inside of the wave.
				shot.setPos(place);
				shot.setDeltaMovement(shot.getDeltaMovement().scale(0.04));
				shot.hasImpulse = true;
				if (shot instanceof AbstractArrow arrow) {
					// Even the slowest arrow would still hurt whoever walks into it.
					arrow.setBaseDamage(0.0);
				}
			}
		}
	}

	private boolean isForeign(Projectile shot) {
		Entity shooter = shot.getOwner();
		return !shot.isRemoved() && !shot.isPassenger() && shooter != owner && !(shooter != null && owner.isAlliedTo(shooter))
				&& !(shot instanceof FishingHook) && !(shot instanceof AbstractArrow arrow && arrow.isNoPhysics())
				// Arrows that stick in the ground.
				&& !(shot.tickCount > 1 && shot.position().distanceToSqr(shot.xo, shot.yo, shot.zo) < 1.0e-6);
	}

	/** Where a shot flies into the wall in the coming tick, or null. */
	@Nullable
	private Vec3 meets(Projectile shot) {
		Vec3 way = shot.getDeltaMovement();
		if (way.length() < SLOWEST_SHOT) {
			return null;
		}
		int steps = Mth.ceil(way.length() * 3.0);
		for (int step = 0; step <= steps; step++) {
			Vec3 place = shot.position().add(way.scale(step / (double) steps));
			if (isInside(place, HALF_THICKNESS, HALF_THICKNESS)) {
				return place;
			}
		}
		return null;
	}

	/** Whether a place is in the wall, or so many blocks before or behind its middle. */
	private boolean isInside(Vec3 place, double before, double behind) {
		Vec3 from = place.subtract(position());
		double beside = from.dot(side());
		double far = ahead(place);
		return Math.abs(beside) < HALF_WIDTH + 0.3 && from.y > -1.0 && from.y < HEIGHT && far < before && far > -behind;
	}

	/** How far before the wall a place is, in blocks. Less than 0 is behind it. */
	private double ahead(Vec3 place) {
		Vec3 from = place.subtract(position());
		return from.dot(ahead()) - bow(from.dot(side()));
	}

	/** Pushes them out while it stands, and takes them along while it rolls. */
	private void meetEnemies() {
		boolean rolling = isRolling();
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(HALF_WIDTH + 2.0),
				other -> Targeting.canHurt(owner, other)
						&& isInside(other.position(), !rolling ? 0.9 : swept.contains(other) ? CARRY_MOB_AHEAD + 1.0 : 1.5, rolling ? 0.9 : 0.5))) {
			if (rolling && swept.add(other)) {
				other.clearFire();
				other.hurt(damageSources().thrown(this, owner), other instanceof Player ? DAMAGE_PLAYER : DAMAGE);
			}
			if (other.getType().is(ConventionalEntityTypeTags.BOSSES) || Targeting.isHeld(other)) {
				continue;
			}
			double lift = other.getY() < getY() + 0.8 ? 0.14 : 0.0;
			// Whoever falls behind catches up, so they stay at the face of the wave.
			double catchUp = 0.3 * Mth.clamp((other instanceof Player ? CARRY_AHEAD : CARRY_MOB_AHEAD) - ahead(other.position()), 0.0, 2.0);
			move(other, ahead().scale(rolling ? speed() + catchUp : PUSH).add(0.0, lift, 0.0));
		}
	}

	private static void move(LivingEntity other, Vec3 velocity) {
		other.setDeltaMovement(velocity);
		other.hasImpulse = true;
		other.hurtMarked = other instanceof ServerPlayer;
	}

	/** It breaks. A rolling one throws whoever it carries. The cooldown starts now. */
	private void end() {
		if (isRolling()) {
			for (Entity entity : swept) {
				if (entity instanceof LivingEntity other && other.isAlive() && isInside(other.position(), CARRY_MOB_AHEAD + 1.0, 1.0)
						&& !other.getType().is(ConventionalEntityTypeTags.BOSSES) && !Targeting.isHeld(other)) {
					move(other, ahead().scale(0.6).add(0.0, 0.42, 0.0));
				}
			}
		}
		if (owner != null && !owner.isRemoved()) {
			BendingManager.startCooldown(owner, Abilities.TIDAL_WALL);
		}
		play(ModSounds.WATER_HIT, 1.2f, 0.6f);
		discard();
	}

	private void play(SoundEvent sound, float volume, float pitch) {
		level().playSound(null, getX(), getY() + 1.0, getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(HALF_WIDTH + 1.0);
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		// Its way is known on every side.
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(FACING, 0.0f);
		builder.define(ROLLING, false);
		builder.define(OWNER, -1);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
