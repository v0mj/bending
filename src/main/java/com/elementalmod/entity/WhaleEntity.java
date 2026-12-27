package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A whale of water that leaps out of the ground, over the player and onto a place. Its way is a curve that
 * only depends on the time, so the server and every client move it by themselves. Its body follows the head
 * along the same curve. The caster can climb on its back while it flies.
 */
public class WhaleEntity extends Entity {
	/** When the head breaks out of the ground, and how long it then flies. */
	public static final int EMERGE_TICKS = 14;
	public static final int FLIGHT_TICKS = 34;
	public static final int LAND_TICKS = EMERGE_TICKS + FLIGHT_TICKS;
	public static final double LENGTH = 9.0;
	/** Who rides sits this far behind the head, this far outside of the middle of the body, and sinks in this much. */
	private static final double SEAT_BEHIND = 3.2;
	private static final double SEAT_HEIGHT = 1.55;
	private static final double SEAT_DEPTH = 0.4;

	private static final double RADIUS = 6.0;
	private static final float DAMAGE = 16.0f;
	private static final float DAMAGE_PLAYER = 9.0f;
	/** What is left of the damage at the edge. */
	private static final float EDGE_SHARE = 0.5f;
	/** From here on it is too late to climb on. */
	private static final int LAST_BOARDING = LAND_TICKS - 8;

	private static final EntityDataAccessor<Vector3f> START =
			SynchedEntityData.defineId(WhaleEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Vector3f> END =
			SynchedEntityData.defineId(WhaleEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Float> PEAK =
			SynchedEntityData.defineId(WhaleEntity.class, EntityDataSerializers.FLOAT);

	@Nullable
	private ServerPlayer owner;
	/** Until it breaks out, it follows whom it is meant for. */
	@Nullable
	private LivingEntity target;
	/** The last place on its back that had room for the rider. */
	private Vec3 lastRoom = Vec3.ZERO;

	public WhaleEntity(EntityType<? extends WhaleEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	public WhaleEntity(Level level, ServerPlayer owner, @Nullable LivingEntity target, Vec3 start, Vec3 end, double peak) {
		this(ModEntities.WHALE, level);
		this.owner = owner;
		this.target = target;
		entityData.set(START, start.toVector3f());
		entityData.set(END, end.toVector3f());
		entityData.set(PEAK, (float) peak);
		setPos(start);
	}

	/** The whale a player has called and that has not landed yet, or null. */
	@Nullable
	public static WhaleEntity of(ServerPlayer player) {
		return player.level().getEntitiesOfClass(WhaleEntity.class, player.getBoundingBox().inflate(48.0),
				whale -> whale.owner == player && whale.tickCount < LAND_TICKS).stream().findFirst().orElse(null);
	}

	/** Lets the player climb on, if it has broken out and there is still time. */
	public void board(ServerPlayer player) {
		if (tickCount >= EMERGE_TICKS && tickCount <= LAST_BOARDING && !isVehicle()) {
			lastRoom = player.position();
			player.startRiding(this, true);
		}
	}

	public Vec3 start() {
		return new Vec3(entityData.get(START));
	}

	public Vec3 end() {
		return new Vec3(entityData.get(END));
	}

	/** Where the middle of the body is at a time, so many blocks behind the head. Before and after the leap it is below the ground. */
	public Vec3 spine(double behind, double tick) {
		double share = (tick - behind / speed() - EMERGE_TICKS) / FLIGHT_TICKS;
		return start().lerp(end(), share).add(0.0, 4.0 * entityData.get(PEAK) * share * (1.0 - share), 0.0);
	}

	/** On its back, which tilts with the body. */
	private Vec3 seat() {
		Vec3 ahead = spine(SEAT_BEHIND - 0.2, tickCount).subtract(spine(SEAT_BEHIND + 0.2, tickCount)).normalize();
		Vec3 level = end().subtract(start()).multiply(1.0, 0.0, 1.0).normalize();
		Vec3 up = new Vec3(-level.z, 0.0, level.x).cross(ahead);
		return spine(SEAT_BEHIND, tickCount).add(up.scale(SEAT_HEIGHT)).subtract(0.0, SEAT_DEPTH, 0.0);
	}

	/** Blocks per tick, on average over the leap. */
	private double speed() {
		double wide = start().distanceTo(end());
		double high = 2.0 * entityData.get(PEAK);
		return Math.max(0.35, Math.sqrt(wide * wide + high * high) * 1.05 / FLIGHT_TICKS);
	}

	/** When the tail has gone into the ground too. */
	public int endTicks() {
		return LAND_TICKS + (int) Math.ceil(LENGTH / speed()) + 4;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && tickCount <= EMERGE_TICKS && target != null && target.isAlive() && target.onGround()) {
			entityData.set(END, target.position().toVector3f());
		}
		setPos(seat());
		if (level().isClientSide) {
			return;
		}
		if (tickCount == EMERGE_TICKS) {
			play(ModSounds.WHALE_RISE, start(), 1.5f, 0.7f);
			play(ModSounds.WHALE_SONG, start(), 2.0f, 1.0f);
		} else if (tickCount == LAND_TICKS) {
			land();
		}
		if (getFirstPassenger() instanceof ServerPlayer rider) {
			AABB room = rider.getDimensions(rider.getPose()).makeBoundingBox(position()).deflate(0.05);
			if (tickCount > LAND_TICKS + 1 || !level().noCollision(rider, room)) {
				ejectPassengers();
			} else {
				lastRoom = position();
			}
		}
		if (tickCount >= endTicks()) {
			discard();
		}
	}

	private void land() {
		Vec3 place = end();
		play(ModSounds.WHALE_LAND, place, 2.0f, 0.6f);
		if (owner == null) {
			return;
		}
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, new AABB(place, place).inflate(RADIUS),
				other -> other.position().distanceTo(place) < RADIUS && Targeting.canHurt(owner, other))) {
			Vec3 out = other.position().subtract(place).multiply(1.0, 0.0, 1.0);
			float share = 1.0f - (1.0f - EDGE_SHARE) * (float) (out.length() / RADIUS);
			other.clearFire();
			other.hurt(damageSources().thrown(this, owner), share * (other instanceof Player ? DAMAGE_PLAYER : DAMAGE));
			if (!Targeting.isHeld(other)) {
				Vec3 away = out.length() < 0.05 ? Vec3.ZERO : out.normalize().scale(0.55);
				other.setDeltaMovement(away.x, 0.65, away.z);
				other.hasImpulse = true;
				other.hurtMarked = other instanceof ServerPlayer;
			}
		}
	}

	private void play(SoundEvent sound, Vec3 at, float volume, float pitch) {
		level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		moveFunction.accept(passenger, getX(), getY(), getZ());
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return level().isClientSide ? position() : lastRoom;
	}

	/** Whoever gets off is thrown on a little, and the fall from its back does not hurt. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer player) {
			Vec3 way = end().subtract(start()).multiply(1.0, 0.0, 1.0).normalize().scale(0.5);
			player.setDeltaMovement(way.x, 0.35, way.z);
			player.hurtMarked = true;
			player.resetFallDistance();
			// The game only counts what somebody falls below this place, so it has to be below the landing.
			player.currentImpulseImpactPos = new Vec3(player.getX(), Math.min(start().y, end().y) - 1.0, player.getZ());
			player.setIgnoreFallDamageFromCurrentImpulse(true);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(LENGTH);
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		// Its way is known on every side.
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(START, new Vector3f());
		builder.define(END, new Vector3f());
		builder.define(PEAK, 1.0f);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
