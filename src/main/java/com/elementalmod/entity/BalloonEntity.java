package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Pumps somebody up like a balloon until they float. Any blow makes them whiz around wildly while the air
 * rushes out of them, and then they drop. Left alone they come down gently.
 */
public class BalloonEntity extends WindEntity implements Holder {
	public static final int PUMPS = 3;
	public static final int FIRST_PUMP = 2;
	public static final int PUMP_INTERVAL = 5;
	public static final int INFLATE_TICKS = 18;
	public static final int FLIGHT_TICKS = 30;

	private static final int FLOAT_TICKS = 120;
	private static final int FLOAT_TICKS_PLAYER = 50;
	private static final float HOT_AIR_SHARE = 1.4f;
	private static final double FLOAT_HEIGHT = 2.4;
	private static final double FLOAT_SPEED = 0.22;
	private static final double MAX_OWNER_DISTANCE = 32.0;
	private static final double FLIGHT_SPEED = 0.95;
	/** The flight stays about this close to where it started. */
	private static final double FLIGHT_DISTANCE = 6.0;
	private static final double FLIGHT_HEIGHT = 3.5;
	private static final int BUMP_INTERVAL_TICKS = 5;
	private static final int LONGEST_FALL_TICKS = 40;
	private static final double FALL_SPEED = 0.9;
	/** Clients see the target about this much later, so the blow waits until it has landed there too. */
	private static final int IMPACT_DELAY = 4;
	private static final float BUMP_DAMAGE = 2.0f;
	private static final float LAND_DAMAGE = 7.0f;
	private static final float LAND_DAMAGE_PLAYER = 4.0f;
	/** Crash Landing: who is this close to the landing takes a share of it. */
	private static final double CRASH_RADIUS = 3.0;
	private static final float CRASH_SHARE = 0.5f;

	private static final EntityDataAccessor<Integer> TARGET =
			SynchedEntityData.defineId(BalloonEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> PRICKED =
			SynchedEntityData.defineId(BalloonEntity.class, EntityDataSerializers.BOOLEAN);

	private Vec3 start = Vec3.ZERO;
	private int lastHurtTime;
	private int flightTicks;
	private int landedTicks;
	private int lastBump;
	/** Where it flies, in radians. */
	private double heading;

	public BalloonEntity(EntityType<? extends BalloonEntity> type, Level level) {
		super(type, level);
	}

	public BalloonEntity(Level level, LivingEntity owner, LivingEntity target) {
		this(ModEntities.BALLOON, level);
		setOwner(owner);
		setPos(target.position());
		start = target.position();
		lastHurtTime = target.hurtTime;
		entityData.set(TARGET, target.getId());
	}

	/** The balloon a player has blown up and nobody has pricked yet, or null. */
	@Nullable
	public static BalloonEntity of(Player player) {
		return player.level().getEntitiesOfClass(BalloonEntity.class, player.getBoundingBox().inflate(MAX_OWNER_DISTANCE + 4.0),
				balloon -> balloon.owner() == player && !balloon.isPricked() && !balloon.isRemoved()).stream().findFirst().orElse(null);
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	/** Whether the air is rushing out. */
	public boolean isPricked() {
		return entityData.get(PRICKED);
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return target() == target;
	}

	/** Lets the air out. The target flies off away from the given place. Returns false while it is not full yet. */
	public boolean prick(Vec3 from) {
		LivingEntity target = target();
		if (target == null || tickCount < INFLATE_TICKS || isPricked()) {
			return false;
		}
		Vec3 away = target.position().subtract(from);
		heading = Math.atan2(away.z, away.x);
		entityData.set(PRICKED, true);
		play(ModSounds.BALLOON_PRICK, 1.0f, 1.0f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		LivingEntity target = target();
		if (owner == null || !owner.isAlive() || target == null || !target.isAlive() || target.isSpectator()
				|| target.level() != level() || owner.distanceTo(target) > MAX_OWNER_DISTANCE
				|| !isPricked() && tickCount >= INFLATE_TICKS + floatTicks(owner, target)) {
			if (target != null) {
				target.resetFallDistance();
			}
			discard();
			return;
		}
		if (tickCount == 1) {
			target.stopRiding();
		}
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
		if (target.hurtTime > lastHurtTime) {
			prick(target.getLastHurtByMob() == null ? owner.position() : target.getLastHurtByMob().position());
		}
		lastHurtTime = target.hurtTime;

		target.resetFallDistance();
		if (!isPricked()) {
			floatUp(target);
		} else if (++flightTicks <= FLIGHT_TICKS) {
			whizAround(owner, target);
		} else {
			drop(owner, target);
		}
		setPos(target.position());
	}

	private static int floatTicks(LivingEntity owner, LivingEntity target) {
		int ticks = target instanceof Player ? FLOAT_TICKS_PLAYER : FLOAT_TICKS;
		return BendingManager.has(owner, Skill.HOT_AIR) ? Math.round(ticks * HOT_AIR_SHARE) : ticks;
	}

	private void floatUp(LivingEntity target) {
		int pumped = tickCount - FIRST_PUMP;
		if (pumped >= 0 && pumped % PUMP_INTERVAL == 0 && pumped / PUMP_INTERVAL < PUMPS) {
			play(ModSounds.BALLOON_PUMP, 1.0f, 0.8f + 0.25f * (pumped / PUMP_INTERVAL));
		}
		double risen = Math.clamp((tickCount - FIRST_PUMP - PUMP_INTERVAL) / 26.0, 0.0, 1.0);
		Vec3 place = start.add(0.3 * Math.sin(tickCount * 0.07) * risen,
				(FLOAT_HEIGHT + 0.2 * Math.sin(tickCount * 0.13)) * risen, 0.3 * Math.cos(tickCount * 0.05) * risen);
		Vec3 way = place.subtract(target.position());
		push(target, way.normalize().scale(Math.min(FLOAT_SPEED, way.length() * 0.3)));
	}

	/** In wild curves, up and down, and off every wall. */
	private void whizAround(LivingEntity owner, LivingEntity target) {
		Vec3 fromStart = target.position().subtract(start);
		if (target.horizontalCollision && flightTicks - lastBump > BUMP_INTERVAL_TICKS) {
			lastBump = flightTicks;
			heading += Math.PI + (random.nextDouble() - 0.5);
			target.hurt(damageSources().thrown(this, owner), BUMP_DAMAGE);
			lastHurtTime = target.hurtTime;
			play(ModSounds.BALLOON_BUMP, 0.8f, 1.2f);
		} else if (fromStart.horizontalDistance() > FLIGHT_DISTANCE) {
			double back = Math.atan2(-fromStart.z, -fromStart.x);
			heading += 0.5 * Math.atan2(Math.sin(back - heading), Math.cos(back - heading));
		} else {
			// Tight curls to one side, then to the other.
			heading += 0.62 * Math.sin(flightTicks * 0.42 + getId()) + (random.nextDouble() - 0.5) * 0.5;
		}
		double upward = 0.55 * Math.sin(flightTicks * 0.75 + 1.0) + 0.25 * (FLIGHT_HEIGHT - fromStart.y) / FLIGHT_HEIGHT;
		double speed = FLIGHT_SPEED * (1.0 - 0.35 * flightTicks / FLIGHT_TICKS);
		push(target, new Vec3(Math.cos(heading) * speed, upward * speed, Math.sin(heading) * speed));
	}

	private void drop(LivingEntity owner, LivingEntity target) {
		boolean landed = target.onGround() || target.isInWater();
		if (landedTicks == 0 && !landed && flightTicks < FLIGHT_TICKS + LONGEST_FALL_TICKS) {
			push(target, new Vec3(target.getDeltaMovement().x * 0.8, -FALL_SPEED, target.getDeltaMovement().z * 0.8));
			return;
		}
		if (landedTicks++ >= IMPACT_DELAY) {
			if (landed) {
				// The last bump must not soften it.
				target.invulnerableTime = 0;
				target.hurt(damageSources().thrown(this, owner), target instanceof Player ? LAND_DAMAGE_PLAYER : LAND_DAMAGE);
				play(ModSounds.BALLOON_LAND, 0.8f, 0.9f);
				if (BendingManager.has(owner, Skill.CRASH_LANDING)) {
					crash(owner, target);
				}
			}
			discard();
		}
	}

	/** Everyone around the landing is hurt and thrown outward. */
	private void crash(LivingEntity owner, LivingEntity target) {
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(CRASH_RADIUS),
				other -> other != target && other.distanceTo(target) < CRASH_RADIUS && canHurt(owner, other) && !Targeting.isHeld(other))) {
			other.hurt(damageSources().thrown(this, owner), CRASH_SHARE * (other instanceof Player ? LAND_DAMAGE_PLAYER : LAND_DAMAGE));
			Vec3 out = other.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
			blowAway(other, (out.length() < 0.05 ? new Vec3(1.0, 0.0, 0.0) : out.normalize()).scale(0.75).add(0.0, 0.4, 0.0));
		}
		if (level() instanceof ServerLevel server) {
			server.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, target.getX(), target.getY() + 0.5, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(PRICKED, false);
	}
}
