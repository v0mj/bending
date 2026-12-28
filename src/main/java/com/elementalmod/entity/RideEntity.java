package com.elementalmod.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Something bent that carries one player. The player rides it like a boat: their client moves it, the
 * server checks the way and takes the water for it, if it is made of water. It has the size of a player, so the rider
 * never ends up inside a wall.
 */
public abstract class RideEntity extends Entity {
	private static final double BACKWARD_SHARE = 0.4;
	private static final double SURFACE_SEARCH = 12.0;

	private float forward;
	private float left;
	private boolean rising;

	/** Where the entity was one tick ago, and how far it came since then. */
	private Vec3 lastPosition;
	private Vec3 motion = Vec3.ZERO;
	/** The motion of the last few ticks. The rider's client reports unevenly, so a single tick says little. */
	private Vec3 momentum = Vec3.ZERO;

	private int lerpSteps;
	private Vec3 lerpTarget = Vec3.ZERO;

	protected RideEntity(EntityType<? extends RideEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	protected RideEntity(EntityType<? extends RideEntity> type, Level level, LivingEntity rider) {
		this(type, level);
		moveTo(rider.getX(), rider.getY(), rider.getZ(), rider.getYRot(), 0.0f);
	}

	/** The way it moves in the next tick. Asked on the rider's client only. */
	protected abstract Vec3 glide(LivingEntity rider);

	/** Called every tick on the server. Returns false when the rider cannot keep the ride going. */
	protected boolean pay(ServerPlayer rider) {
		return true;
	}

	protected abstract SoundEvent endSound();

	/** What the rider's keys say. Called by the rider's client each tick. */
	public void steer(float newForward, float newLeft, boolean newRising) {
		forward = newForward;
		left = newLeft;
		rising = newRising;
	}

	/** How much the rider steers ahead, from -1 to 1. */
	protected float ahead() {
		return forward;
	}

	/** How much the rider steers to the left, from -1 to 1. */
	protected float leftward() {
		return left;
	}

	/** Whether the rider holds jump. */
	protected boolean isRising() {
		return rising;
	}

	/** How far it moved in the last tick. */
	public Vec3 motion() {
		return motion;
	}

	/** Its motion on average over the last few ticks. */
	protected Vec3 momentum() {
		return momentum;
	}

	@Override
	public void tick() {
		super.tick();
		motion = lastPosition == null ? Vec3.ZERO : position().subtract(lastPosition);
		lastPosition = position();
		momentum = momentum.lerp(motion, 0.35);

		if (level().isClientSide) {
			if (isControlledByLocalInstance() && getControllingPassenger() != null) {
				lerpSteps = 0;
				syncPacketPositionCodec(getX(), getY(), getZ());
				setDeltaMovement(glide(getControllingPassenger()));
				move(MoverType.SELF, getDeltaMovement());
			} else if (lerpSteps > 0) {
				setPos(position().lerp(lerpTarget, 1.0 / lerpSteps--));
			}
			return;
		}
		if (!(getFirstPassenger() instanceof ServerPlayer rider) || !rider.isAlive() || !pay(rider)) {
			ejectPassengers();
			level().playSound(null, getX(), getY(), getZ(), endSound(), SoundSource.PLAYERS, 0.8f, 1.0f);
			// The client lets it burst when the entity goes away.
			discard();
		}
	}

	/** The level part of the way: it follows the keys, and glides on for a while when none is held. */
	protected Vec3 steered(LivingEntity rider, double speed, double grip, double drag) {
		Vec3 look = Vec3.directionFromRotation(0.0f, rider.getYRot());
		Vec3 leftward = new Vec3(look.z, 0.0, -look.x);
		Vec3 wish = look.scale(forward < 0.0f ? forward * BACKWARD_SHARE : forward).add(leftward.scale(left));
		if (wish.lengthSqr() > 1.0) {
			wish = wish.normalize();
		}
		return getDeltaMovement().multiply(1.0, 0.0, 1.0).lerp(wish.scale(speed), wish.lengthSqr() > 0.0 ? grip : drag);
	}

	/** The water or ground under a place, or null if it is too far down. Inside of water it is the place itself. */
	@Nullable
	public Surface surfaceBelow(Vec3 place) {
		Vec3 from = place.add(0.0, 0.5, 0.0);
		BlockHitResult hit = level().clip(new ClipContext(from, from.subtract(0.0, SURFACE_SEARCH, 0.0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
		if (hit.getType() == HitResult.Type.MISS) {
			return null;
		}
		BlockPos pos = hit.getBlockPos();
		return new Surface(hit.getLocation().y, level().getFluidState(pos).is(FluidTags.WATER));
	}

	@Override
	@Nullable
	public LivingEntity getControllingPassenger() {
		return getFirstPassenger() instanceof LivingEntity rider ? rider : null;
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		moveFunction.accept(passenger, getX(), getY(), getZ());
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return position();
	}

	/** Whether the rider steers against the way it goes. */
	protected boolean isBraking() {
		return forward < 0.0f;
	}

	/** Goes on from a place with a speed. Called by the rider's client when they get on. */
	public void takeOver(Vec3 place, Vec3 velocity) {
		setPos(place);
		setDeltaMovement(velocity);
		lerpSteps = 0;
	}

	/** Whoever gets off keeps the momentum. RideMomentum lets their client carry it on. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (!level().isClientSide) {
			passenger.setDeltaMovement(momentum.x, Math.max(0.0, momentum.y) + 0.25, momentum.z);
			passenger.hurtMarked = true;
			releaseKeys(passenger);
		}
	}

	/**
	 * The client only tells which keys are held while it rides. Whoever gets off with jump held would jump
	 * on for the server forever, and get hungry from it.
	 */
	static void releaseKeys(Entity passenger) {
		if (passenger instanceof LivingEntity rider) {
			rider.setJumping(false);
			rider.xxa = 0.0f;
			rider.zza = 0.0f;
		}
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		lerpTarget = new Vec3(x, y, z);
		lerpSteps = steps;
	}

	@Override
	public float maxUpStep() {
		return 1.0f;
	}

	/** Water and air soften every landing. Otherwise the fall would hurt whoever rides. */
	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}

	public record Surface(double y, boolean water) {
	}
}