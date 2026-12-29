package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Metal;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A steel cable from the hand of its rider to a wall, or to somebody. On a wall they swing from it like a pendulum. Somebody
 * else it pulls them over to, for a kick.
 */
public class CableEntity extends RideEntity implements BentMetal {
	/** So long the hook flies. */
	public static final int SHOOT_TICKS = 3;
	private static final int LONGEST_TICKS = 200;
	private static final int LONGEST_PULL_TICKS = 45;
	/** The hand that holds it, above the feet. */
	public static final double GRIP = 1.95;
	private static final double GRAVITY = 0.068;
	private static final double KEPT = 0.997;
	private static final double STEERING = 0.026;
	/** The first tug: along the cable and where the rider looks. */
	private static final double TUG = 0.42;
	private static final double TUG_AHEAD = 0.3;
	private static final double REEL = 0.045;
	private static final double FAST_REEL = 0.26;
	/** So far above the ground the lowest point of the swing is, if the hook is high enough. */
	private static final double CLEARANCE = 1.3;
	private static final double DEEPEST = 48.0;
	private static final double SHORTEST = 2.4;
	private static final double TOP_SPEED = 1.75;
	private static final double PULL_SPEED = 1.35;
	private static final double ARRIVED = 2.0;
	private static final float KICK_DAMAGE = 7.0f;
	/** What letting go adds to the way up. */
	private static final double LEAP = 0.2;
	/** On the ground for so long nobody swings any more. */
	private static final int STANDING_TICKS = 14;

	private static final EntityDataAccessor<Vector3f> ANCHOR = SynchedEntityData.defineId(CableEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(CableEntity.class, EntityDataSerializers.INT);

	/** Known to the rider's client only. */
	private double length;
	private double clear;
	private int standing;
	private boolean kicked;
	@Nullable
	private BlockPos hold;

	public CableEntity(EntityType<? extends CableEntity> type, Level level) {
		super(type, level);
	}

	public CableEntity(LivingEntity rider, Vec3 anchor, @Nullable BlockPos hold, @Nullable LivingEntity target) {
		super(ModEntities.CABLE, rider.level(), rider);
		this.hold = hold;
		entityData.set(ANCHOR, anchor.toVector3f());
		entityData.set(TARGET, target == null ? 0 : target.getId());
	}

	/** Whether it is hooked into somebody and not into a wall. */
	public boolean isPulling() {
		return entityData.get(TARGET) != 0;
	}

	@Nullable
	public LivingEntity target() {
		return isPulling() && level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	/** Whether it has almost pulled its rider over to somebody. */
	public boolean isKicking() {
		LivingEntity target = target();
		return target != null && target.distanceTo(this) < ARRIVED + 1.6 + target.getBbWidth() / 2.0;
	}

	public Vec3 anchor(float partialTick) {
		LivingEntity target = target();
		return target == null ? new Vec3(entityData.get(ANCHOR)) : target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.6, 0.0);
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.CABLE_LOOSE;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		Vec3 before = getDeltaMovement();
		Vec3 hand = position().add(0.0, GRIP, 0.0);
		Vec3 way = anchor(1.0f).subtract(isPulling() ? position().add(0.0, 1.0, 0.0) : hand);
		if (tickCount <= SHOOT_TICKS) {
			length = way.length();
			clear = isPulling() ? 0.0 : clearLength();
			return before.add(0.0, -0.4 * GRAVITY, 0.0);
		}
		if (isPulling()) {
			return before.lerp(way.normalize().scale(PULL_SPEED), 0.4);
		}
		Vec3 look = Vec3.directionFromRotation(0.0f, rider.getYRot());
		Vec3 velocity = before.scale(KEPT).add(0.0, -GRAVITY, 0.0)
				.add(look.scale(ahead() * STEERING)).add(new Vec3(look.z, 0.0, -look.x).scale(leftward() * STEERING));
		if (tickCount == SHOOT_TICKS + 1) {
			velocity = velocity.add(way.normalize().scale(TUG)).add(look.scale(TUG_AHEAD));
		}
		length = Math.max(SHORTEST, length - (isRising() || length > clear ? FAST_REEL : REEL));
		if (velocity.length() > TOP_SPEED) {
			velocity = velocity.normalize().scale(TOP_SPEED);
		}
		// Never further from the hook than the cable is long. What is left of the way is the swing.
		Vec3 next = hand.add(velocity).subtract(anchor(1.0f));
		if (next.length() > length) {
			velocity = anchor(1.0f).add(next.normalize().scale(length)).subtract(hand);
			if (velocity.length() > TOP_SPEED) {
				velocity = velocity.normalize().scale(TOP_SPEED);
			}
		}
		return velocity;
	}

	/** So long the cable may be without dragging its rider over the ground below the hook. */
	private double clearLength() {
		Vec3 anchor = anchor(1.0f);
		Vec3 from = anchor.add(position().subtract(anchor).multiply(1.0, 0.0, 1.0).normalize().scale(0.6));
		BlockHitResult ground = level().clip(new ClipContext(from, from.add(0.0, -DEEPEST, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		return ground.getType() == HitResult.Type.MISS ? DEEPEST : from.y - ground.getLocation().y - GRIP - CLEARANCE;
	}

	@Override
	protected boolean pay(ServerPlayer rider) {
		if (tickCount == SHOOT_TICKS) {
			Vec3 anchor = anchor(1.0f);
			level().playSound(null, anchor.x, anchor.y, anchor.z, ModSounds.CABLE_HOOK, SoundSource.PLAYERS, 1.0f, 1.0f);
		}
		if (isPulling()) {
			LivingEntity target = target();
			if (target == null || !target.isAlive() || tickCount > LONGEST_PULL_TICKS) {
				return false;
			}
			if (tickCount > SHOOT_TICKS && target.distanceTo(this) < ARRIVED + target.getBbWidth() / 2.0) {
				kick(rider, target);
				return false;
			}
			return true;
		}
		standing = onRideGround() ? standing + 1 : 0;
		return tickCount < LONGEST_TICKS && standing < STANDING_TICKS && (hold == null || !level().getBlockState(hold).getCollisionShape(level(), hold).isEmpty());
	}

	/** The server does not move it, so it has to look for the ground itself. The first ticks are for getting off it. */
	private boolean onRideGround() {
		return tickCount > 20 && !level().noCollision(this, getBoundingBox().move(0.0, -0.12, 0.0)) && momentum().horizontalDistance() < 0.12;
	}

	private void kick(ServerPlayer rider, LivingEntity target) {
		kicked = true;
		BendingMotion.CABLE_KICK.play(rider);
		level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.CABLE_KICK, SoundSource.PLAYERS, 1.1f, 1.0f);
		if (Metal.strike(this, rider, target, KICK_DAMAGE)) {
			Metal.push(target, rider.position(), 0.9, 0.32);
		}
	}

	/** Nobody is hurt by the fall that follows. The cooldown starts now. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (!(passenger instanceof ServerPlayer rider) || !rider.isAlive()) {
			return;
		}
		Vec3 flown = momentum();
		// After a kick they hop back a little instead of flying on through whoever they kicked.
		rider.setDeltaMovement(kicked ? new Vec3(-0.25 * flown.x, 0.42, -0.25 * flown.z) : new Vec3(flown.x, Math.max(0.0, flown.y) * 1.1 + LEAP, flown.z));
		rider.hurtMarked = true;
		rider.resetFallDistance();
		rider.currentImpulseImpactPos = new Vec3(rider.getX(), level().getMinBuildHeight() - 1.0, rider.getZ());
		rider.setIgnoreFallDamageFromCurrentImpulse(true);
		BendingManager.startCooldown(rider, Abilities.CABLES);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ANCHOR, new Vector3f());
		builder.define(TARGET, 0);
	}
}
