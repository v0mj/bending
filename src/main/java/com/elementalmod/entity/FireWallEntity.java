package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Heat;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Flames that stand in a bow around the place where they were raised. They burn up what is shot at the
 * owner and whoever walks into them. Sent off, they burst outward. The Corona of Little Sun is a closed
 * ring of the same flames.
 */
public class FireWallEntity extends FireEntity {
	/** The flames run from the middle to both ends in this time. */
	public static final int RISE_TICKS = 8;
	public static final int BURST_TICKS = 10;
	private static final double RADIUS = 3.4;
	/** Degrees from the middle to each end. */
	private static final float HALF_ARC = 75.0f;
	private static final float HALF_ARC_WIDE = 100.0f;
	private static final double HEIGHT = 3.2;
	private static final double CORONA_HEIGHT = 1.7;
	private static final int STAND_TICKS = 160;
	private static final int STAND_TICKS_LONG = 240;
	private static final double BURST_REACH = 4.0;
	private static final double LEASH = 40.0;

	private static final float DAMAGE = 4.0f;
	private static final float DAMAGE_BURST = 7.0f;
	private static final float PLAYER_SHARE = 0.6f;
	private static final int HIT_INTERVAL_TICKS = 15;
	private static final double HALF_THICKNESS = 0.6;
	private static final double PROJECTILE_SEARCH = 4.0;
	private static final double SLOWEST_SHOT = 0.3;

	private static final EntityDataAccessor<Float> FACING =
			SynchedEntityData.defineId(FireWallEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> ARC =
			SynchedEntityData.defineId(FireWallEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> WIDTH =
			SynchedEntityData.defineId(FireWallEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> BURSTING =
			SynchedEntityData.defineId(FireWallEntity.class, EntityDataSerializers.BOOLEAN);

	private int standTicks = STAND_TICKS;
	private int burstTicks;
	/** Who was burnt, and in which tick. */
	private final Map<Integer, Integer> burnt = new HashMap<>();

	public FireWallEntity(EntityType<? extends FireWallEntity> type, Level level) {
		super(type, level);
	}

	private FireWallEntity(LivingEntity owner, Vec3 middle, float arc, double radius) {
		super(ModEntities.FIRE_WALL, owner);
		entityData.set(FACING, owner.getYRot());
		entityData.set(ARC, arc);
		entityData.set(WIDTH, (float) radius);
		setPos(middle);
	}

	/** A bow of flames ahead of the owner. */
	public static FireWallEntity shield(LivingEntity owner) {
		boolean wide = BendingManager.has(owner, Skill.WIDE_FLAMES);
		FireWallEntity wall = new FireWallEntity(owner, owner.position(), wide ? HALF_ARC_WIDE : HALF_ARC, RADIUS);
		wall.standTicks = wide ? STAND_TICKS_LONG : STAND_TICKS;
		return wall;
	}

	/** A low ring of flames that burns by itself. */
	public static FireWallEntity corona(LivingEntity owner, Vec3 middle, double radius, int ticks) {
		FireWallEntity ring = new FireWallEntity(owner, middle, 180.0f, radius);
		ring.standTicks = ticks;
		return ring;
	}

	/** The shield a player has raised, or null. */
	@Nullable
	public static FireWallEntity of(Player player) {
		return player.level().getEntitiesOfClass(FireWallEntity.class, player.getBoundingBox().inflate(LEASH),
				wall -> !wall.isCorona() && wall.owner() == player && !wall.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isCorona() {
		return halfArc() >= 180.0f;
	}

	public float halfArc() {
		return entityData.get(ARC);
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public boolean isBursting() {
		return entityData.get(BURSTING);
	}

	/** How far it has burst, 0 to 1. */
	public float burstShare(float partialTick) {
		return isBursting() ? Math.min(1.0f, (burstTicks + partialTick) / BURST_TICKS) : 0.0f;
	}

	public double radius(float partialTick) {
		float rest = 1.0f - burstShare(partialTick);
		return entityData.get(WIDTH) + BURST_REACH * (1.0f - rest * rest);
	}

	public double height() {
		return isCorona() ? CORONA_HEIGHT : HEIGHT;
	}

	/** Where the flames stand at an angle from the middle of the bow, in degrees. */
	public Vec3 foot(float angle, double radius) {
		Vec3 place = position().add(Vec3.directionFromRotation(0.0f, facing() + angle).scale(radius));
		HitResult ground = level().clip(new ClipContext(place.add(0.0, 2.2, 0.0), place.subtract(0.0, 4.0, 0.0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
		return ground.getType() == HitResult.Type.MISS ? place : ground.getLocation();
	}

	/** Lets the flames burst outward. Returns whether they had risen already. */
	public boolean burst() {
		if (isBursting() || tickCount < RISE_TICKS) {
			return false;
		}
		entityData.set(BURSTING, true);
		play(ModSounds.FIRE_WALL_BURST, 1.2f, 0.9f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (isBursting()) {
			burstTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		if (owner == null || !owner.isAlive() || burstTicks > BURST_TICKS || tickCount > standTicks && !isBursting() || distanceTo(owner) > LEASH) {
			end();
			return;
		}
		if (tickCount % 20 == 5) {
			play(ModSounds.FIRE_WALL_BURN, isCorona() ? 0.6f : 0.9f, 0.9f);
		}
		burnShots(owner);
		burn(owner);
	}

	private void end() {
		if (!isCorona() && owner() instanceof ServerPlayer player) {
			BendingManager.startCooldown(player, Abilities.FIRE_WALL);
		}
		discard();
	}

	private void burnShots(LivingEntity owner) {
		for (Projectile shot : level().getEntitiesOfClass(Projectile.class, area().inflate(PROJECTILE_SEARCH), shot -> isForeign(owner, shot))) {
			Vec3 place = meets(shot);
			if (place == null) {
				continue;
			}
			ServerLevel level = (ServerLevel) level();
			level.sendParticles(isBlue() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, place.x, place.y, place.z, 10, 0.15, 0.15, 0.15, 0.05);
			level.sendParticles(shot instanceof WaterShotEntity ? ParticleTypes.CLOUD : ParticleTypes.LARGE_SMOKE, place.x, place.y, place.z, 8, 0.2, 0.2, 0.2, 0.02);
			level.playSound(null, place.x, place.y, place.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.4f);
			if (shot instanceof ThrownTrident) {
				// Nobody should lose one of those. It drops to the ground instead.
				shot.setPos(place);
				shot.setDeltaMovement(shot.getDeltaMovement().scale(-0.05));
				shot.hasImpulse = true;
			} else {
				shot.discard();
			}
		}
	}

	private AABB area() {
		double radius = radius(0.0f) + 1.0;
		return new AABB(position(), position()).inflate(radius, height() + 1.0, radius);
	}

	private boolean isForeign(LivingEntity owner, Projectile shot) {
		Entity shooter = shot.getOwner();
		return !shot.isRemoved() && !shot.isPassenger() && shooter != owner && !(shooter != null && owner.isAlliedTo(shooter))
				&& !(shot instanceof FishingHook) && !(shot instanceof AbstractArrow arrow && arrow.isNoPhysics())
				// Arrows that stick in the ground.
				&& !(shot.tickCount > 1 && shot.position().distanceToSqr(shot.xo, shot.yo, shot.zo) < 1.0e-6);
	}

	/** Where a shot flies into the flames in the coming tick, or null. */
	@Nullable
	private Vec3 meets(Projectile shot) {
		Vec3 way = shot.getDeltaMovement();
		if (way.length() < SLOWEST_SHOT) {
			return null;
		}
		int steps = Mth.ceil(way.length() * 3.0);
		for (int step = 0; step <= steps; step++) {
			Vec3 place = shot.position().add(way.scale(step / (double) steps));
			if (isInside(place, 0.0)) {
				return place;
			}
		}
		return null;
	}

	/** Whether a place is in the flames, or so many blocks beside them. They have to have got there already. */
	private boolean isInside(Vec3 place, double beside) {
		Vec3 out = place.subtract(position());
		float angle = Mth.wrapDegrees((float) (Mth.atan2(-out.x, out.z) * Mth.RAD_TO_DEG) - facing());
		float risen = Math.min(1.0f, tickCount / (float) RISE_TICKS);
		return Math.abs(out.horizontalDistance() - radius(0.0f)) < HALF_THICKNESS + beside && Math.abs(angle) <= halfArc() * risen + 4.0f
				&& out.y > -2.0 && out.y < height() + 0.5;
	}

	private void burn(LivingEntity owner) {
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, area(), other -> canHurt(owner, other)
				&& isInside(other.position(), other.getBbWidth() / 2.0) && tickCount - burnt.getOrDefault(other.getId(), -HIT_INTERVAL_TICKS) >= HIT_INTERVAL_TICKS)) {
			burnt.put(other.getId(), tickCount);
			if (!Heat.strike(this, owner, other, isBursting() ? DAMAGE_BURST : DAMAGE, PLAYER_SHARE, 4.0f)) {
				continue;
			}
			double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			if (kept > 0.0 && !Targeting.isHeld(other)) {
				// Back to the side they came from. A burst takes everyone along.
				Vec3 out = other.position().subtract(position()).multiply(1.0, 0.0, 1.0);
				double way = isBursting() ? 0.95 : out.length() < radius(0.0f) && isCorona() ? -0.3 : 0.45;
				push(other, out.normalize().scale(way * kept).add(0.0, (isBursting() ? 0.4 : 0.2) * kept, 0.0));
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return area();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FACING, 0.0f);
		builder.define(ARC, HALF_ARC);
		builder.define(WIDTH, (float) RADIUS);
		builder.define(BURSTING, false);
	}
}
