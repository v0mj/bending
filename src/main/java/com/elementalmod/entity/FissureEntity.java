package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A crack that runs ahead over the ground and opens. Whoever is on it falls in and sticks there, as a
 * passenger, because then walls do not push them out. Then it slams shut. Server and clients both find its
 * way over the ground by themselves.
 */
public class FissureEntity extends EarthEntity implements Holder {
	/** The foot comes down. */
	public static final int STOMP_TICK = 4;
	private static final int LENGTH = 16;
	/** Blocks a tick. */
	private static final float SPEED = 1.3f;
	/** How long it stays open after it has run all the way. */
	private static final int OPEN_TICKS = 34;
	/** Players are held for this long at most. */
	private static final int HOLD_TICKS_PLAYER = 32;
	public static final int SHUT_TICKS = 3;
	private static final int REST_TICKS = 14;
	private static final double WIDTH = 0.95;
	private static final float DAMAGE = 13.0f;
	private static final float PLAYER_SHARE = 0.55f;
	/** How much of a body is below the ground. The eyes stay above, or it would suffocate. */
	private static final double SUNK_SHARE = 0.58;
	private static final float FALL_TICKS = 5.0f;

	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(FissureEntity.class, EntityDataSerializers.FLOAT);
	/** The tick at which it began to close, or 0. */
	private static final EntityDataAccessor<Integer> SHUT_START = SynchedEntityData.defineId(FissureEntity.class, EntityDataSerializers.INT);

	/** Its way, a place on the ground for every block. */
	@Nullable
	private List<Node> nodes;
	/** Since which tick somebody is in it. */
	private final Map<Integer, Integer> fallen = new HashMap<>();

	public FissureEntity(EntityType<? extends FissureEntity> type, Level level) {
		super(type, level);
	}

	public FissureEntity(LivingEntity owner, Vec3 place, BlockState ground) {
		super(ModEntities.FISSURE, owner, place, ground);
		entityData.set(FACING, owner.getYRot());
	}

	/** The crack of a player that is still open, or null. */
	@Nullable
	public static FissureEntity of(Player player) {
		return player.level().getEntitiesOfClass(FissureEntity.class, player.getBoundingBox().inflate(48.0),
				crack -> crack.owner() == player && !crack.isShutting() && !crack.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isShutting() {
		return entityData.get(SHUT_START) > 0;
	}

	/** Ticks since it began to close, or a negative number before that. */
	public float shutTicks(float partialTick) {
		return isShutting() ? tickCount + partialTick - entityData.get(SHUT_START) : -1.0f;
	}

	/** How many places of its way it has reached, and a share of the next one. */
	public float front(float partialTick) {
		return Mth.clamp((tickCount + partialTick - STOMP_TICK) * SPEED, 0.0f, nodes().size());
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public List<Node> nodes() {
		if (nodes == null) {
			nodes = new ArrayList<>();
			Vec3 ahead = Vec3.directionFromRotation(0.0f, facing());
			Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
			double y = getY();
			for (int i = 0; i < LENGTH; i++) {
				// A crack is never straight.
				double aside = 0.34 * Math.sin(i * 1.9 + getId()) + 0.2 * Math.sin(i * 0.7 + getId() * 2.0);
				Vec3 place = position().add(ahead.scale(1.3 + i)).add(right.scale(aside));
				Vec3 surface = Ground.surface(this, new Vec3(place.x, y, place.z), 1.15, 3.2);
				BlockState ground = Ground.under(level(), surface);
				// Walls and cliffs stop it, and so does everything that is no ground.
				if (surface.y > y + 1.05 || ground == null || level().getBlockState(net.minecraft.core.BlockPos.containing(surface.x, surface.y - 0.3, surface.z)).isAir()) {
					break;
				}
				nodes.add(new Node(surface, ground));
				y = surface.y;
			}
		}
		return nodes;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return hasPassenger(target);
	}

	/** Closes it, if it is open far enough. Returns whether it did. */
	public boolean shut() {
		if (isShutting() || front(0.0f) < Math.min(5, nodes().size())) {
			return false;
		}
		entityData.set(SHUT_START, tickCount);
		if (owner() instanceof ServerPlayer owner) {
			BendingMotion.FISSURE_SHUT.play(owner);
		}
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || nodes().isEmpty()) {
			ejectPassengers();
			discard();
			return;
		}
		if (tickCount == STOMP_TICK) {
			play(ModSounds.FISSURE_OPEN, 1.4f, 0.8f);
		}
		float since = shutTicks(0.0f);
		if (since < 0.0f) {
			catchThose(owner);
			boolean tooLong = getPassengers().stream().anyMatch(one -> one instanceof Player && tickCount - fallen.getOrDefault(one.getId(), tickCount) >= HOLD_TICKS_PLAYER);
			if (tooLong || !owner.isAlive() || tickCount >= STOMP_TICK + nodes().size() / SPEED + OPEN_TICKS) {
				shut();
			}
		} else if (since == SHUT_TICKS) {
			slam(owner);
		} else if (since > SHUT_TICKS + REST_TICKS) {
			discard();
		}
	}

	private void catchThose(ServerPlayer owner) {
		int reached = (int) front(0.0f);
		for (int i = 0; i < reached; i++) {
			Vec3 place = nodes().get(i).place();
			AABB area = new AABB(place, place).inflate(WIDTH, 0.0, WIDTH).expandTowards(0.0, 1.0, 0.0);
			for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, area, other -> other.getVehicle() != this && Targeting.canHold(owner, other)
					&& canHurt(owner, other))) {
				fallen.put(other.getId(), tickCount);
				other.stopRiding();
				other.startRiding(this, true);
				level().playSound(null, place.x, place.y, place.z, ModSounds.FISSURE_FALL, SoundSource.PLAYERS, 0.9f, 1.0f);
			}
		}
		// Whoever wants to climb out slides back in.
		for (int id : fallen.keySet()) {
			if (level().getEntity(id) instanceof LivingEntity other && other.isAlive() && other.getVehicle() != this && other.distanceTo(this) < LENGTH + 4.0) {
				other.startRiding(this, true);
			}
		}
		for (Entity passenger : getPassengers()) {
			passenger.resetFallDistance();
			if (passenger instanceof Mob mob) {
				mob.getNavigation().stop();
			}
		}
	}

	private void slam(ServerPlayer owner) {
		List<Entity> caught = List.copyOf(getPassengers());
		ejectPassengers();
		for (Entity one : caught) {
			if (one instanceof LivingEntity other && other.isAlive()) {
				Ground.strike(this, owner, other, DAMAGE, PLAYER_SHARE);
				push(other, new Vec3(0.0, 0.62, 0.0));
			}
		}
		for (int i = 0; i < Math.min(nodes().size(), (int) front(0.0f)); i += 2) {
			Ground.spray((ServerLevel) level(), nodes().get(i).ground(), nodes().get(i).place(), 9, 0.5, 0.5, 0.2);
		}
		Vec3 middle = nodes().get(nodes().size() / 2).place();
		level().playSound(null, middle.x, middle.y, middle.z, ModSounds.FISSURE_SHUT, SoundSource.PLAYERS, 1.8f, 0.9f);
	}

	private Node closest(Vec3 place) {
		Node closest = nodes().getFirst();
		for (Node node : nodes()) {
			if (node.place().subtract(place).horizontalDistanceSqr() < closest.place().subtract(place).horizontalDistanceSqr()) {
				closest = node;
			}
		}
		return closest;
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		if (nodes().isEmpty()) {
			return;
		}
		Vec3 place = closest(passenger.position()).place();
		int since = tickCount - fallen.computeIfAbsent(passenger.getId(), id -> tickCount);
		float down = Mth.clamp(since / FALL_TICKS, 0.0f, 1.0f);
		// They slide toward the middle while they fall.
		moveFunction.accept(passenger, Mth.lerp(0.35, passenger.getX(), place.x), place.y - SUNK_SHARE * passenger.getBbHeight() * down * down, Mth.lerp(0.35, passenger.getZ(), place.z));
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return nodes().isEmpty() ? passenger.position() : new Vec3(passenger.getX(), closest(passenger.position()).place().y + 0.05, passenger.getZ());
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(LENGTH + 2.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FACING, 0.0f);
		builder.define(SHUT_START, 0);
	}

	/** One place of its way, and what the ground is there. */
	public record Node(Vec3 place, BlockState ground) {
	}
}
