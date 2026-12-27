package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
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
 * A crest of water that carries one player above water or land. The player rides it like a boat: their
 * client moves it, the server checks the way and takes the water for it. It has the size of a player,
 * so the rider never ends up inside a wall.
 */
public class WaterSurfEntity extends Entity {
	/** Blocks per tick. */
	public static final double SPEED_ON_WATER = 0.62;
	private static final double SPEED_ON_LAND = 0.44;
	private static final double BACKWARD_SHARE = 0.4;
	/** Height of the rider above the surface, normally and while jump is held. */
	private static final double HEIGHT = 1.7;
	private static final double MAX_HEIGHT = 4.5;
	private static final double SURFACE_SEARCH = 12.0;
	/** Looks this many ticks ahead, to rise before a hill instead of bumping into it. */
	private static final double LOOK_AHEAD_TICKS = 5.0;
	private static final double FALL_ACCELERATION = 0.06;
	private static final double MAX_FALL_SPEED = 0.9;

	private static final int LAND_COST_INTERVAL_TICKS = 10;
	private static final int LAND_COST = 3;

	private float forward;
	private float left;
	private boolean rising;
	private double height = HEIGHT;

	/** Where the entity was one tick ago, and how far it came since then. */
	private Vec3 lastPosition;
	private Vec3 motion = Vec3.ZERO;

	private int lerpSteps;
	private Vec3 lerpTarget = Vec3.ZERO;

	public WaterSurfEntity(EntityType<? extends WaterSurfEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	public WaterSurfEntity(Level level, LivingEntity rider) {
		this(ModEntities.WATER_SURF, level);
		moveTo(rider.getX(), rider.getY(), rider.getZ(), rider.getYRot(), 0.0f);
	}

	/** What the rider's keys say. Called by the rider's client each tick. */
	public void steer(float newForward, float newLeft, boolean newRising) {
		forward = newForward;
		left = newLeft;
		rising = newRising;
	}

	/** How far it moved in the last tick. */
	public Vec3 motion() {
		return motion;
	}

	@Override
	public void tick() {
		super.tick();
		motion = lastPosition == null ? Vec3.ZERO : position().subtract(lastPosition);
		lastPosition = position();

		if (level().isClientSide) {
			if (isControlledByLocalInstance() && getControllingPassenger() != null) {
				lerpSteps = 0;
				syncPacketPositionCodec(getX(), getY(), getZ());
				glide(getControllingPassenger());
			} else if (lerpSteps > 0) {
				setPos(position().lerp(lerpTarget, 1.0 / lerpSteps--));
			}
			return;
		}
		if (!(getFirstPassenger() instanceof ServerPlayer rider) || !rider.isAlive() || !payForLand(rider)) {
			ejectPassengers();
			level().playSound(null, getX(), getY(), getZ(), ModSounds.WATER_HIT, SoundSource.PLAYERS, 0.8f, 1.0f);
			// The client lets the crest burst when the entity goes away.
			discard();
		}
	}

	/** Riding on water is free. On land it uses up the rider's own. Returns false when that is gone. */
	private boolean payForLand(ServerPlayer rider) {
		if (tickCount % LAND_COST_INTERVAL_TICKS != 0) {
			return true;
		}
		Surface below = surfaceBelow(position());
		return below != null && below.water || BendingManager.payUpkeep(rider, LAND_COST, Skill.GLIDE);
	}

	private void glide(LivingEntity rider) {
		Surface below = surfaceBelow(position());
		Vec3 look = Vec3.directionFromRotation(0.0f, rider.getYRot());
		Vec3 leftward = new Vec3(look.z, 0.0, -look.x);
		Vec3 wish = look.scale(forward < 0.0f ? forward * BACKWARD_SHARE : forward).add(leftward.scale(left));
		if (wish.lengthSqr() > 1.0) {
			wish = wish.normalize();
		}
		double speed = below != null && below.water ? SPEED_ON_WATER : SPEED_ON_LAND;
		// It keeps gliding for a while when no key is held.
		Vec3 flat = getDeltaMovement().multiply(1.0, 0.0, 1.0).lerp(wish.scale(speed), wish.lengthSqr() > 0.0 ? 0.09 : 0.045);

		double upward = getDeltaMovement().y;
		height += ((rising ? MAX_HEIGHT : HEIGHT) - height) * 0.08;
		if (below == null) {
			upward = Math.max(upward - FALL_ACCELERATION, -MAX_FALL_SPEED);
		} else {
			double surface = below.y;
			Surface ahead = surfaceBelow(position().add(flat.scale(LOOK_AHEAD_TICKS)).add(0.0, 1.0, 0.0));
			if (ahead != null) {
				surface = Math.max(surface, ahead.y);
			}
			double swell = 0.1 * Math.sin(tickCount * 0.13);
			upward = Mth.clamp((upward + (surface + height + swell - getY()) * 0.09) * 0.72, -MAX_FALL_SPEED, 0.42);
		}
		setDeltaMovement(flat.x, upward, flat.z);
		move(MoverType.SELF, getDeltaMovement());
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

	/** Whoever gets off keeps the momentum. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (!level().isClientSide) {
			passenger.setDeltaMovement(motion.x, Math.max(0.0, motion.y) + 0.25, motion.z);
			passenger.hurtMarked = true;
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
