package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Four tentacles of water that grow out of a player's back. Each can grab one target, which is then
 * carried in front of the player until it is thrown. The server moves the targets; the client draws.
 */
public class TentaclesEntity extends Entity implements Holder {
	public static final int COUNT = 4;
	/** Ticks a tentacle needs to get to its target. */
	public static final int GRAB_TICKS = 5;

	private static final double RANGE = 12.0;
	private static final double MAX_DISTANCE = 16.0;
	private static final float MAX_WIDTH = 2.5f;
	private static final float MAX_HEIGHT = 3.5f;
	private static final int GRAB_COST = 8;
	private static final int UPKEEP_INTERVAL_TICKS = 10;
	private static final int UPKEEP = 1;

	private static final int HOLD_TICKS = 140;
	private static final int HOLD_TICKS_PLAYER = 50;
	/** How long someone who got free is safe from being grabbed again. */
	private static final int REST_TICKS = 15;
	private static final int REST_TICKS_PLAYER = 70;
	/** Even tentacles are on the right. Targets hang in this order, so that the tentacles do not cross. */
	private static final int[] LEFT_TO_RIGHT = {3, 1, 0, 2};
	private static final double CARRY_DISTANCE = 4.5;
	private static final double CARRY_SPREAD = 1.9;
	private static final double CARRY_SPEED = 0.65;
	private static final double THROW_SPEED = 1.7;
	private static final double THROW_SPEED_PLAYER = 1.15;

	private static final float GRAB_DAMAGE = 2.0f;
	private static final int SQUEEZE_INTERVAL_TICKS = 20;
	private static final float SQUEEZE_DAMAGE = 1.0f;
	private static final float IMPACT_DAMAGE = 5.0f;
	private static final float IMPACT_DAMAGE_PLAYER = 3.0f;
	private static final int FLIGHT_TICKS = 60;

	private static final EntityDataAccessor<Integer> OWNER =
			SynchedEntityData.defineId(TentaclesEntity.class, EntityDataSerializers.INT);
	/** The entity id each tentacle reaches for or holds, 0 for none. */
	private static final List<EntityDataAccessor<Integer>> TARGETS = List.of(
			SynchedEntityData.defineId(TentaclesEntity.class, EntityDataSerializers.INT),
			SynchedEntityData.defineId(TentaclesEntity.class, EntityDataSerializers.INT),
			SynchedEntityData.defineId(TentaclesEntity.class, EntityDataSerializers.INT),
			SynchedEntityData.defineId(TentaclesEntity.class, EntityDataSerializers.INT));

	private final int[] grabbedAt = new int[COUNT];
	/** Target id to the tick from which it may be grabbed again. */
	private final Map<Integer, Integer> restUntil = new HashMap<>();
	private final List<Flight> flights = new ArrayList<>();

	public TentaclesEntity(EntityType<? extends TentaclesEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public TentaclesEntity(Level level, LivingEntity owner) {
		this(ModEntities.TENTACLES, level);
		setPos(owner.position());
		entityData.set(OWNER, owner.getId());
	}

	/** The tentacles of this player, or null if there are none. */
	@Nullable
	public static TentaclesEntity of(Player player) {
		return player.level().getEntitiesOfClass(TentaclesEntity.class, player.getBoundingBox().inflate(8.0),
				tentacles -> tentacles.owner() == player).stream().findFirst().orElse(null);
	}

	@Nullable
	public LivingEntity owner() {
		return level().getEntity(entityData.get(OWNER)) instanceof LivingEntity living ? living : null;
	}

	@Nullable
	public LivingEntity target(int tentacle) {
		int id = entityData.get(TARGETS.get(tentacle));
		return id != 0 && level().getEntity(id) instanceof LivingEntity living ? living : null;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return TARGETS.stream().anyMatch(slot -> entityData.get(slot) == target.getId());
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator() || !payUpkeep(owner)) {
			collapse();
			return;
		}
		setPos(owner.position());
		int carried = 0;
		int holding = (int) TARGETS.stream().filter(slot -> entityData.get(slot) != 0).count();
		for (int i : LEFT_TO_RIGHT) {
			if (entityData.get(TARGETS.get(i)) != 0) {
				hold(owner, i, carried++ - (holding - 1) / 2.0);
			}
		}
		flights.removeIf(flight -> !fly(owner, flight));
	}

	/** Each target it holds costs as much as the tentacles themselves. */
	private boolean payUpkeep(ServerPlayer owner) {
		if (tickCount % UPKEEP_INTERVAL_TICKS != 0) {
			return true;
		}
		int holding = (int) TARGETS.stream().filter(slot -> entityData.get(slot) != 0).count();
		return BendingManager.payUpkeep(owner, UPKEEP * (1 + holding), Skill.LONG_EMBRACE);
	}

	/** Sends a free tentacle after whoever the owner looks at. */
	public void grab(ServerPlayer owner) {
		int free = 0;
		while (free < COUNT && entityData.get(TARGETS.get(free)) != 0) {
			free++;
		}
		if (free == COUNT) {
			Targeting.refuse(owner, "tentacles.busy");
			return;
		}
		LivingEntity target = Targeting.find(owner, RANGE);
		if (target == null || restUntil.getOrDefault(target.getId(), 0) > tickCount) {
			Targeting.refuse(owner, "no_target");
			return;
		}
		if (target.getBbWidth() > MAX_WIDTH || target.getBbHeight() > MAX_HEIGHT) {
			Targeting.refuse(owner, "too_big");
			return;
		}
		if (!BendingManager.pay(owner, GRAB_COST)) {
			Targeting.refuse(owner, "tentacles.no_water");
			return;
		}
		// The side on which the target stands reaches out, if it can.
		Vec3 look = Vec3.directionFromRotation(0.0f, owner.getYRot());
		boolean onRight = target.position().subtract(owner.position()).dot(new Vec3(-look.z, 0.0, look.x)) > 0.0;
		for (int i = 0; i < COUNT; i++) {
			if (entityData.get(TARGETS.get(i)) == 0 && (i % 2 == 0) == onRight) {
				free = i;
				break;
			}
		}
		grabbedAt[free] = tickCount;
		entityData.set(TARGETS.get(free), target.getId());
		BendingMotion.GRAB.play(owner);
		play(owner, ModSounds.OCTOPUS_LASH, 1.0f);
	}

	private void hold(ServerPlayer owner, int tentacle, double place) {
		LivingEntity target = target(tentacle);
		int held = tickCount - grabbedAt[tentacle] - GRAB_TICKS;
		boolean isPlayer = target instanceof Player;
		if (target == null || !target.isAlive() || target.isSpectator() || target.distanceTo(owner) > MAX_DISTANCE
				|| held >= (isPlayer ? HOLD_TICKS_PLAYER : HOLD_TICKS)) {
			letGo(tentacle);
			return;
		}
		if (held < 0) {
			return;
		}
		if (held == 0) {
			target.stopRiding();
			target.clearFire();
			target.hurt(damageSources().thrown(this, owner), GRAB_DAMAGE);
			play(target, ModSounds.PRISON_CLOSE, 1.3f);
		} else if (held % SQUEEZE_INTERVAL_TICKS == 0) {
			target.hurt(damageSources().thrown(this, owner), SQUEEZE_DAMAGE);
		}

		Vec3 look = owner.getLookAngle();
		Vec3 flat = Vec3.directionFromRotation(0.0f, owner.getYRot());
		Vec3 goal = owner.getEyePosition().add(look.scale(CARRY_DISTANCE))
				.add(new Vec3(-flat.z, 0.0, flat.x).scale(CARRY_SPREAD * place))
				.add(0.0, -0.5 * target.getBbHeight() + 0.1 * Math.sin(tickCount * 0.2 + tentacle), 0.0);
		// Looking down does not press the target into the ground.
		goal = new Vec3(goal.x, Math.max(goal.y, owner.getY() + 0.7), goal.z);
		Vec3 way = goal.subtract(target.position());
		target.setDeltaMovement(way.normalize().scale(Math.min(CARRY_SPEED, way.length() * 0.45)));
		target.resetFallDistance();
		// Players move themselves, so they need to be told.
		target.hurtMarked = target instanceof ServerPlayer;
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
	}

	private void letGo(int tentacle) {
		LivingEntity target = target(tentacle);
		if (target != null) {
			restUntil.values().removeIf(tick -> tick <= tickCount);
			restUntil.put(target.getId(), tickCount + (target instanceof Player ? REST_TICKS_PLAYER : REST_TICKS));
		}
		entityData.set(TARGETS.get(tentacle), 0);
	}

	/** Throws everyone who is held in the direction the owner looks. */
	public void throwAll(ServerPlayer owner) {
		boolean thrown = false;
		for (int i = 0; i < COUNT; i++) {
			LivingEntity target = target(i);
			if (target == null || tickCount - grabbedAt[i] < GRAB_TICKS) {
				continue;
			}
			double speed = target instanceof Player ? THROW_SPEED_PLAYER : THROW_SPEED;
			target.setDeltaMovement(owner.getLookAngle().scale(speed).add(0.0, 0.2, 0.0));
			target.hurtMarked = true;
			flights.add(new Flight(target, tickCount));
			letGo(i);
			thrown = true;
		}
		if (thrown) {
			BendingMotion.THROW.play(owner);
			play(owner, ModSounds.OCTOPUS_LASH, 0.75f);
		}
	}

	/** Follows a thrown target until it hits something, which hurts. Returns false when that is over. */
	private boolean fly(ServerPlayer owner, Flight flight) {
		LivingEntity target = flight.target;
		int age = tickCount - flight.start;
		if (!target.isAlive() || age > FLIGHT_TICKS || target.isPassenger()) {
			return false;
		}
		if (age < 3 || !target.horizontalCollision && !target.onGround()) {
			return true;
		}
		target.hurt(damageSources().thrown(this, owner), target instanceof Player ? IMPACT_DAMAGE_PLAYER : IMPACT_DAMAGE);
		play(target, ModSounds.WATER_HIT, 0.8f);
		if (level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY(0.4), target.getZ(), 60, 0.4, 0.4, 0.4, 0.2);
		}
		return false;
	}

	/** Lets go of everyone and lets the water fall. The cooldown starts now. */
	public void collapse() {
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.TENTACLES);
		}
		play(this, ModSounds.WATER_HIT, 0.9f);
		discard();
	}

	private void play(Entity at, SoundEvent sound, float pitch) {
		level().playSound(null, at.getX(), at.getY(0.5), at.getZ(), sound, SoundSource.PLAYERS, 0.8f, pitch);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OWNER, 0);
		TARGETS.forEach(slot -> builder.define(slot, 0));
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}

	private record Flight(LivingEntity target, int start) {
	}
}
