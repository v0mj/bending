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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * A ball of whirling air that somebody sits on. It rushes over land and water alike, bounces, hops when
 * the rider jumps, floats down while they hold jump and rolls up walls it is steered against.
 */
public class WhirlballEntity extends RideEntity {
	/** Blocks per tick. */
	public static final double SPEED = 0.66;
	/** Height of the rider above the ground. The ball is in between. */
	public static final double HEIGHT = 1.4;
	/** Further than this above its place it falls freely, below that it is a spring. */
	private static final double SPRING_REACH = 0.3;
	private static final double HOP = 0.74;
	private static final double TAILWIND_SPEED = 0.8;
	private static final double HIGH_HOP = 0.9;
	private static final double SKY_STEP = 0.72;
	/** A press of jump this long before it lands still counts, and so does one this long after it left the ground. */
	private static final int HOP_PATIENCE_TICKS = 6;
	private static final int FEATHER_FALL_TICKS = 100;
	private static final double FEATHER_FALL_HEIGHT = 4.0;
	/** What is left after a tick of any speed above its own, so that whoever comes in fast stays fast for a while. */
	private static final double EXTRA_SPEED_KEPT = 0.985;
	/** Bowl Over: from this speed on it knocks away whoever is in its way, but each of them only so often. */
	private static final double BOWL_SPEED = 0.35;
	private static final int BOWL_INTERVAL_TICKS = 20;
	private static final double GRAVITY = 0.075;
	private static final double MAX_FALL_SPEED = 1.1;
	private static final double FLOAT_SPEED = 0.17;
	/** Also how fast it rolls up a wall. */
	private static final double MAX_CLIMB_SPEED = 0.42;
	private static final double LOOK_AHEAD_TICKS = 3.0;

	/** What the rider has learned. Their client moves the ball, so it has to know. */
	private static final EntityDataAccessor<Boolean> FASTER = SynchedEntityData.defineId(WhirlballEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> HIGHER = SynchedEntityData.defineId(WhirlballEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> STEPS_ON_AIR = SynchedEntityData.defineId(WhirlballEntity.class, EntityDataSerializers.BOOLEAN);

	/** Whom it has knocked away, and in which tick. */
	private final Map<Integer, Integer> bowledOver = new HashMap<>();

	private boolean wasRising;
	/** On the way up from a hop. Until it is over, rising ground does not catch the ball. */
	private boolean hopping;
	private int ticksSincePress = HOP_PATIENCE_TICKS + 1;
	private int ticksSinceGround;
	/** Whether it has already hopped off the air since it last touched ground. */
	private boolean stepped;

	public WhirlballEntity(EntityType<? extends WhirlballEntity> type, Level level) {
		super(type, level);
	}

	public WhirlballEntity(Level level, LivingEntity rider) {
		super(ModEntities.WHIRLBALL, level, rider);
		entityData.set(FASTER, BendingManager.has(rider, Skill.TAILWIND));
		entityData.set(HIGHER, BendingManager.has(rider, Skill.HIGH_HOP));
		entityData.set(STEPS_ON_AIR, BendingManager.has(rider, Skill.SKY_STEP));
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.WHIRLBALL_END;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		double speed = entityData.get(FASTER) ? TAILWIND_SPEED : SPEED;
		double before = getDeltaMovement().horizontalDistance();
		Vec3 flat = steered(rider, speed, 0.13, 0.05);
		if (before > speed && !isBraking() && !horizontalCollision && flat.lengthSqr() > 0.0) {
			flat = flat.normalize().scale(Math.max(flat.length(), Math.max(speed, before * EXTRA_SPEED_KEPT)));
		}
		boolean pressed = isRising() && !wasRising;
		wasRising = isRising();
		ticksSincePress = pressed ? 0 : ticksSincePress + 1;
		double upward = getDeltaMovement().y;
		hopping &= upward > 0.0;
		double above = getY() - HEIGHT - Math.max(heightOf(surfaceBelow(position())),
				heightOf(surfaceBelow(position().add(flat.scale(LOOK_AHEAD_TICKS)).add(0.0, 1.0, 0.0))));
		// Over hills it hardly ever sits still on the ground, so being close to it is enough.
		if (!hopping && above < SPRING_REACH) {
			ticksSinceGround = 0;
			stepped = false;
		} else {
			ticksSinceGround++;
		}
		if (!hopping && ticksSinceGround <= HOP_PATIENCE_TICKS && (isRising() || ticksSincePress <= HOP_PATIENCE_TICKS)) {
			upward = entityData.get(HIGHER) ? HIGH_HOP : HOP;
			hopping = true;
			// Under a ceiling the hop ends at once, and it has to come down before the next one.
			ticksSinceGround = HOP_PATIENCE_TICKS + 1;
			ticksSincePress = HOP_PATIENCE_TICKS + 1;
		} else if (pressed && !stepped && entityData.get(STEPS_ON_AIR)) {
			upward = SKY_STEP;
			hopping = true;
			stepped = true;
			ticksSincePress = HOP_PATIENCE_TICKS + 1;
			level().addParticle(ParticleTypes.GUST, getX(), getY() - HEIGHT, getZ(), 0.0, 0.0, 0.0);
			level().playLocalSound(this, ModSounds.WHIRLBALL_START, SoundSource.PLAYERS, 0.7f, 1.4f);
		} else if (hopping || above > SPRING_REACH) {
			upward = Math.max(upward - GRAVITY, -MAX_FALL_SPEED);
			if (isRising() && upward < -FLOAT_SPEED) {
				upward = Mth.lerp(0.35, upward, -FLOAT_SPEED);
			}
		} else {
			double sway = 0.05 * Math.sin(tickCount * 0.17);
			upward = Mth.clamp((upward + (sway - above) * 0.17) * 0.76, -MAX_FALL_SPEED, MAX_CLIMB_SPEED);
		}
		return new Vec3(flat.x, upward, flat.z);
	}

	/** The ride costs nothing. This is only the place that runs every tick on the server. */
	@Override
	protected boolean pay(ServerPlayer rider) {
		Vec3 way = momentum().multiply(1.0, 0.0, 1.0);
		if (way.length() > BOWL_SPEED && BendingManager.has(rider, Skill.BOWL_OVER)) {
			bowlOver(rider, way);
		}
		return true;
	}

	private void bowlOver(ServerPlayer rider, Vec3 way) {
		Vec3 ahead = way.normalize();
		// The ball itself is below the rider, and by the time a client sees it, it is a bit further on.
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class,
				getBoundingBox().expandTowards(0.0, -HEIGHT, 0.0).inflate(0.6, 0.0, 0.6).expandTowards(way.scale(2.0)),
				other -> WindEntity.canHurt(rider, other) && !(other instanceof ArmorStand) && !Targeting.isHeld(other)
						&& tickCount - bowledOver.getOrDefault(other.getId(), -BOWL_INTERVAL_TICKS) >= BOWL_INTERVAL_TICKS)) {
			bowledOver.put(other.getId(), tickCount);
			// To the side they are standing on, so that the way is free.
			Vec3 beside = other.position().subtract(position()).multiply(1.0, 0.0, 1.0);
			beside = beside.subtract(ahead.scale(beside.dot(ahead)));
			beside = beside.length() < 0.05 ? new Vec3(-ahead.z, 0.0, ahead.x) : beside.normalize();
			WindEntity.blowAway(other, ahead.scale(0.9).add(beside.scale(0.7)).add(0.0, 0.5, 0.0));
			level().playSound(null, other.getX(), other.getY(), other.getZ(), ModSounds.BALLOON_BUMP, SoundSource.PLAYERS, 1.0f, 0.8f + 0.2f * random.nextFloat());
		}
	}

	/** Feather Fall: whoever gets off high up comes down slowly. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer rider && rider.isAlive() && BendingManager.has(rider, Skill.FEATHER_FALL)
				&& getY() - heightOf(surfaceBelow(position())) > FEATHER_FALL_HEIGHT) {
			rider.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FEATHER_FALL_TICKS, 0, false, false, true));
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FASTER, false);
		builder.define(HIGHER, false);
		builder.define(STEPS_ON_AIR, false);
	}

	private static double heightOf(Surface surface) {
		return surface == null ? Double.NEGATIVE_INFINITY : surface.y();
	}
}