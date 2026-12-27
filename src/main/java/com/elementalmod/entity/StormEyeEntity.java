package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wind that whirls around a player and drags along whatever is shot at them. Everything it catches rides
 * on this entity and circles until the owner flings it where they look. That works
 * for every Projectile, of the game, of this mod and of others.
 */
public class StormEyeEntity extends WindEntity {
	/** Of the wind around the player, whose middle is this far above the feet. */
	public static final double RADIUS = 2.0;
	public static final double MIDDLE = 0.95;
	/** Radians per tick that the wind and all it carries go around. */
	public static final double TURN = 0.34;

	private static final double THROW_TURN = 0.55;
	/** What it has flung carries this tag, for Second Wind. */
	public static final String FLUNG_TAG = "elementalmod.flung";

	private static final double CATCH_RADIUS = 2.9;
	private static final double WIDE_CATCH_RADIUS = 3.9;
	private static final double SLINGSHOT_SPEED = 1.4;
	/** Storm Wall: enemies this close are thrown back. Each gets a chance to strike before it happens again. */
	private static final double WALL_RADIUS = 2.8;
	private static final int WALL_INTERVAL_TICKS = 40;
	/** Fast projectiles are looked for this far away, because they fly several blocks in a tick. */
	private static final double SEARCH = 8.0;
	private static final int MOST_CAUGHT = 16;
	/** Within one turn everything has passed the place from where it flies ahead. */
	private static final int LONGEST_THROW_TICKS = 16;
	private static final double AIM_RANGE = 48.0;
	private static final double NEAREST_AIM = 5.0;
	private static final double SLOWEST_THROW = 1.4;

	private static final EntityDataAccessor<Boolean> THROWING =
			SynchedEntityData.defineId(StormEyeEntity.class, EntityDataSerializers.BOOLEAN);

	private final Map<Entity, Orbit> orbits = new HashMap<>();
	private int throwTicks;
	/** Who was thrown back, and in which tick. */
	private final Map<Integer, Integer> thrownBack = new HashMap<>();

	public StormEyeEntity(EntityType<? extends StormEyeEntity> type, Level level) {
		super(type, level);
	}

	public StormEyeEntity(Level level, LivingEntity owner) {
		this(ModEntities.STORM_EYE, level);
		setOwner(owner);
		setPos(owner.position());
	}

	/** The wind around this player, or null if there is none. */
	@Nullable
	public static StormEyeEntity around(Player player) {
		return player.level().getEntitiesOfClass(StormEyeEntity.class, player.getBoundingBox().inflate(8.0),
				eye -> eye.owner() == player && !eye.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isThrowing() {
		return entityData.get(THROWING);
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		double turn = isThrowing() ? THROW_TURN : TURN;
		orbits.values().forEach(orbit -> orbit.advance(turn));
		if (level().isClientSide) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator() || player.isSleeping()) {
			end();
		} else if (isThrowing()) {
			throwAll(player);
		} else {
			catchAll(player);
		}
		if (!isRemoved() && owner instanceof ServerPlayer player && BendingManager.has(player, Skill.STORM_WALL)) {
			throwBack(player);
		}
	}

	/** Flings what it carries where the owner looks. Returns whether there was anything. */
	public boolean fling() {
		if (getPassengers().isEmpty()) {
			end();
			return false;
		}
		entityData.set(THROWING, true);
		return true;
	}

	/** The wind dies down and lets go of everything. The cooldown starts now. */
	private void end() {
		for (Entity caught : List.copyOf(getPassengers())) {
			Vec3 way = orbits.get(caught).way(0.0);
			caught.stopRiding();
			send(caught, way.scale(0.4));
		}
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.STORM_EYE);
		}
		play(ModSounds.STORM_EYE_END, 0.8f, 1.0f);
		discard();
	}

	private void catchAll(ServerPlayer owner) {
		for (Projectile projectile : level().getEntitiesOfClass(Projectile.class, owner.getBoundingBox().inflate(SEARCH))) {
			Vec3 place = isCatchable(owner, projectile) ? entry(projectile, BendingManager.has(owner, Skill.WIDE_EYE) ? WIDE_CATCH_RADIUS : CATCH_RADIUS) : null;
			if (place == null) {
				continue;
			}
			projectile.setPos(place);
			// A rocket would go off right beside the player.
			if (projectile instanceof FireworkRocketEntity || getPassengers().size() >= MOST_CAUGHT) {
				projectile.deflect(ProjectileDeflection.REVERSE, owner, owner, true);
			} else {
				if (projectile instanceof AbstractArrow arrow) {
					// So it does not stick in a wall it brushes.
					arrow.setNoPhysics(true);
				}
				projectile.startRiding(this, true);
			}
			play(ModSounds.STORM_EYE_CATCH, 0.8f, 1.1f);
		}
	}

	/** Animals and villagers are left alone. */
	private void throwBack(ServerPlayer owner) {
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(WALL_RADIUS), other ->
				(other instanceof Enemy || other instanceof Player || other instanceof Mob mob && mob.getTarget() == owner)
						&& canHurt(owner, other) && !other.getType().is(ConventionalEntityTypeTags.BOSSES) && !Targeting.isHeld(other)
						&& other.distanceTo(owner) < WALL_RADIUS && owner.hasLineOfSight(other)
						&& tickCount - thrownBack.getOrDefault(other.getId(), -WALL_INTERVAL_TICKS) >= WALL_INTERVAL_TICKS)) {
			thrownBack.put(other.getId(), tickCount);
			Vec3 out = other.position().subtract(owner.position()).multiply(1.0, 0.0, 1.0);
			out = out.length() < 0.05 ? owner.getLookAngle().multiply(1.0, 0.0, 1.0) : out;
			blowAway(other, out.normalize().add(0.0, 0.38, 0.0));
			play(ModSounds.STORM_EYE_THROW, 0.8f, 0.8f);
		}
	}

	private static boolean isCatchable(ServerPlayer owner, Projectile projectile) {
		return !projectile.isRemoved() && !projectile.isPassenger() && projectile.getOwner() != owner && !(projectile instanceof FishingHook)
				// Tridents on their way back.
				&& !(projectile instanceof AbstractArrow arrow && arrow.isNoPhysics())
				// Arrows that stick in the ground.
				&& !(projectile.tickCount > 1 && projectile.position().distanceToSqr(projectile.xo, projectile.yo, projectile.zo) < 1.0e-6);
	}

	/** Where the projectile meets the wind in the coming tick, or null if it does not or something is in between. */
	@Nullable
	private Vec3 entry(Projectile projectile, double radius) {
		Vec3 start = projectile.position();
		Vec3 way = projectile.getDeltaMovement();
		Vec3 middle = middle();
		if (way.dot(middle.subtract(start)) <= 0.0) {
			return null;
		}
		int steps = Mth.ceil(way.length() * 3.0);
		for (int step = 0; step <= steps; step++) {
			Vec3 place = start.add(way.scale(step / (double) Math.max(1, steps)));
			if (place.distanceTo(middle) < radius) {
				return level().clip(new ClipContext(start, place, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile))
						.getType() == HitResult.Type.MISS ? place : null;
			}
		}
		return null;
	}

	/** Like a sling: each one flies off where its circle points ahead. */
	private void throwAll(ServerPlayer owner) {
		throwTicks++;
		Vec3 aim = aim(owner);
		for (Entity caught : List.copyOf(getPassengers())) {
			Orbit orbit = orbits.get(caught);
			Vec3 place = middle().add(orbit.at(0.0));
			Vec3 way = aim.subtract(place).normalize();
			if (orbit.way(0.0).multiply(1.0, 0.0, 1.0).normalize().dot(way.multiply(1.0, 0.0, 1.0).normalize()) < 0.85
					&& throwTicks < LONGEST_THROW_TICKS) {
				continue;
			}
			caught.stopRiding();
			caught.setPos(place);
			// Whoever throws a pearl of somebody else must not travel with it.
			if (caught instanceof Projectile projectile && !(caught instanceof ThrownEnderpearl)) {
				projectile.setOwner(owner);
			}
			caught.addTag(FLUNG_TAG);
			send(caught, way.scale(Math.max(orbit.speed, SLOWEST_THROW) * (BendingManager.has(owner, Skill.SLINGSHOT) ? SLINGSHOT_SPEED : 1.0)));
			if (caught instanceof ShulkerBullet bullet) {
				// It would only turn around and look for its old target again.
				bullet.hurt(damageSources().playerAttack(owner), 1.0f);
			}
			play(ModSounds.STORM_EYE_THROW, 0.8f, 1.1f);
		}
		if (getPassengers().isEmpty()) {
			end();
		}
	}

	private static Vec3 aim(ServerPlayer owner) {
		Vec3 eye = owner.getEyePosition();
		Vec3 end = owner.pick(AIM_RANGE, 1.0f, false).getLocation();
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(owner.level(), owner, eye, end, new AABB(eye, end).inflate(1.0),
				other -> other instanceof LivingEntity && other.isPickable() && other != owner.getVehicle(), 0.5f);
		Vec3 aim = hit == null ? end : hit.getEntity().getBoundingBox().getCenter();
		return aim.distanceTo(eye) < NEAREST_AIM ? eye.add(owner.getLookAngle().scale(NEAREST_AIM)) : aim;
	}

	private static void send(Entity caught, Vec3 velocity) {
		caught.setDeltaMovement(velocity);
		caught.hasImpulse = true;
		face(caught, velocity, velocity);
	}

	private Vec3 middle() {
		return position().add(0.0, MIDDLE, 0.0);
	}

	/** Where something it carries was some ticks ago, seen from the middle. Null if it is not carried. */
	@Nullable
	public Vec3 trail(Entity caught, double ticksAgo) {
		Orbit orbit = orbits.get(caught);
		return orbit == null ? null : orbit.at(Math.min(ticksAgo, orbit.age));
	}

	/**
	 * For the client, after everybody has moved: puts all that is carried where it belongs around the owner
	 * and turns it along its way.
	 */
	public void carry() {
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		orbits.forEach((caught, orbit) -> {
			caught.setPos(middle().add(orbit.at(0.0)));
			face(caught, orbit.way(0.0), orbit.way(1.0));
		});
	}

	/** Turns something the way arrows are turned. */
	private static void face(Entity caught, Vec3 way, Vec3 before) {
		caught.setYRot((float) (Mth.atan2(way.x, way.z) * Mth.RAD_TO_DEG));
		caught.setXRot((float) (Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
		caught.yRotO = caught.getYRot() + Mth.wrapDegrees((float) (Mth.atan2(before.x, before.z) * Mth.RAD_TO_DEG) - caught.getYRot());
		caught.xRotO = (float) (Mth.atan2(before.y, before.horizontalDistance()) * Mth.RAD_TO_DEG);
	}

	@Override
	protected void positionRider(Entity caught, MoveFunction move) {
		Orbit orbit = orbits.get(caught);
		if (orbit != null) {
			Vec3 place = middle().add(orbit.at(0.0));
			move.accept(caught, place.x, place.y, place.z);
		}
	}

	@Override
	protected void addPassenger(Entity caught) {
		orbits.put(caught, new Orbit(caught, middle()));
		super.addPassenger(caught);
	}

	@Override
	protected void removePassenger(Entity caught) {
		super.removePassenger(caught);
		orbits.remove(caught);
		if (!level().isClientSide && caught instanceof AbstractArrow arrow) {
			arrow.setNoPhysics(false);
		}
	}

	@Override
	protected boolean canAddPassenger(Entity caught) {
		return caught instanceof Projectile;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(THROWING, false);
	}

	/** The way of one thing around the middle. It starts where the thing was caught. Server and client keep their own. */
	private static final class Orbit {
		private final double ownRadius;
		private final double ownHeight;
		private final double phase;
		/** Blocks per tick before it was caught. */
		private final double speed;
		private double angle;
		private double radius;
		private double height;
		private double turn;
		private int age;

		private Orbit(Entity caught, Vec3 middle) {
			Vec3 place = caught.position().subtract(middle);
			angle = Math.atan2(place.z, place.x);
			radius = Math.max(0.8, place.horizontalDistance());
			height = place.y;
			speed = caught.getDeltaMovement().length();
			turn = Mth.clamp(0.5 * speed / radius, TURN, 0.8);
			// Differs from one to the next, so they do not fly through each other.
			phase = caught.getId() * 2.399963;
			ownRadius = RADIUS - 0.25 + 0.4 * Mth.frac(caught.getId() * 0.618034);
			ownHeight = -0.3 + 0.8 * Mth.frac(caught.getId() * 0.381966);
		}

		private void advance(double steadyTurn) {
			age++;
			turn = Mth.lerp(0.2, turn, steadyTurn);
			angle += turn;
			radius = Mth.lerp(0.25, radius, ownRadius);
			height = Mth.lerp(0.2, height, ownHeight);
		}

		private Vec3 at(double ticksAgo) {
			double then = angle - turn * ticksAgo;
			return new Vec3(Math.cos(then) * radius, height + 0.35 * Math.sin(then + phase), Math.sin(then) * radius);
		}

		/** Which way it was going, in blocks per tick. */
		private Vec3 way(double ticksAgo) {
			double then = angle - turn * ticksAgo;
			return new Vec3(-Math.sin(then) * radius, 0.35 * Math.cos(then + phase), Math.cos(then) * radius).scale(turn);
		}
	}
}
