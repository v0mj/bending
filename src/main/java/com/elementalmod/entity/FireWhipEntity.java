package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Heat;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The whip of Fire Whip. It sweeps through everybody ahead of its owner. Then it wraps around whoever is
 * closest to where they looked and yanks them over.
 */
public class FireWhipEntity extends FireEntity implements Holder {
	public static final double RANGE = 10.0;
	/** When the hand begins and ends its sweep. The tip is late by LAG_TICKS. */
	private static final float SWEEP_START = 1.0f;
	private static final float SWEEP_END = 7.0f;
	private static final float LAG_TICKS = 2.5f;
	/** How far to each side it reaches, in radians. */
	public static final float WIDEST = 1.6f;
	/** Added to what it crossed since the last tick, for those who move against it. In radians. */
	private static final float WAKE = 0.2f;
	public static final int CATCH_TICK = 10;
	public static final int YANK_TICK = 13;
	private static final int LONGEST_YANK = 18;
	/** Without a catch it burns out here. */
	private static final int END_TICK = 13;
	/** How far above and below the whip somebody may be, besides their own height. */
	private static final double THICKNESS = 0.7;
	private static final double ARRIVED = 2.1;
	private static final double YANK_SPEED = 1.35;
	private static final float SWEEP_DAMAGE = 5.0f;
	private static final float YANK_DAMAGE = 5.0f;
	private static final float PLAYER_SHARE = 0.6f;
	/** Corona: a ring of flames around whoever it yanked over, just small enough to end before its owner. */
	private static final double CORONA_RADIUS = 1.5;
	private static final int CORONA_TICKS = 100;

	private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(FireWhipEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(FireWhipEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(FireWhipEntity.class, EntityDataSerializers.INT);

	/** Everybody it hit, and how far beside the aim they were. */
	private final Map<LivingEntity, Double> hit = new LinkedHashMap<>();

	public FireWhipEntity(EntityType<? extends FireWhipEntity> type, Level level) {
		super(type, level);
	}

	public FireWhipEntity(LivingEntity owner) {
		super(ModEntities.FIRE_WHIP, owner);
		setPos(owner.position());
		entityData.set(YAW, owner.getYRot());
		entityData.set(PITCH, owner.getXRot());
	}

	/** Where the whip points, at a share of its length: positive to the right of the aim, in radians. */
	public static float angle(float ticks, float share) {
		float swept = Mth.clamp((ticks - LAG_TICKS * share - SWEEP_START) / (SWEEP_END - SWEEP_START), 0.0f, 1.0f);
		return WIDEST * (1.0f - 2.0f * swept * swept * (3.0f - 2.0f * swept));
	}

	public Vec3 ahead() {
		return Vec3.directionFromRotation(entityData.get(PITCH), entityData.get(YAW));
	}

	public Vec3 right() {
		Vec3 flat = Vec3.directionFromRotation(0.0f, entityData.get(YAW));
		return new Vec3(-flat.z, 0.0, flat.x);
	}

	/** Whoever it is wrapped around. */
	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return target() == target;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		if (owner == null || !owner.isAlive() || owner.isSpectator()) {
			discard();
			return;
		}
		setPos(owner.position());
		if (tickCount < CATCH_TICK) {
			sweep(owner);
			return;
		}
		if (tickCount == CATCH_TICK) {
			grab(owner);
		}
		LivingEntity target = target();
		if (target != null) {
			haul(owner, target);
		} else if (tickCount >= END_TICK || entityData.get(TARGET) != 0) {
			discard();
		}
	}

	private void sweep(LivingEntity owner) {
		Vec3 from = owner.getEyePosition().add(0.0, -0.35, 0.0);
		Vec3 ahead = ahead();
		Vec3 right = right();
		Vec3 up = right.cross(ahead);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(RANGE + 1.0), other -> !hit.containsKey(other) && canHurt(owner, other))) {
			Vec3 way = other.getBoundingBox().getCenter().subtract(from);
			double distance = Math.hypot(way.dot(ahead), way.dot(right));
			if (distance > RANGE + other.getBbWidth() / 2.0 || Math.abs(way.dot(up)) > THICKNESS + other.getBbHeight() / 2.0) {
				continue;
			}
			double beside = Math.atan2(way.dot(right), way.dot(ahead));
			float share = (float) Math.min(1.0, distance / RANGE);
			if (beside > WIDEST || beside < angle(tickCount, share) || beside > angle(tickCount - 1, share) + WAKE || !owner.hasLineOfSight(other)) {
				continue;
			}
			hit.put(other, Math.abs(beside) + 0.02 * distance);
			Heat.strike(this, owner, other, SWEEP_DAMAGE, PLAYER_SHARE, 3.0f);
			level().playSound(null, other.getX(), other.getY(), other.getZ(), ModSounds.FIRE_WHIP_HIT, owner.getSoundSource(), 0.8f, 0.95f + 0.1f * random.nextFloat());
		}
	}

	private void grab(LivingEntity owner) {
		if (!(owner instanceof ServerPlayer player)) {
			return;
		}
		hit.entrySet().stream().filter(entry -> Targeting.canHold(player, entry.getKey())).min(Comparator.comparingDouble(Map.Entry::getValue)).ifPresent(entry -> {
			entry.getKey().stopRiding();
			entityData.set(TARGET, entry.getKey().getId());
			BendingMotion.FIRE_WHIP_YANK.play(player);
		});
	}

	private void haul(LivingEntity owner, LivingEntity target) {
		if (!target.isAlive() || target.isSpectator()) {
			discard();
			return;
		}
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
		target.resetFallDistance();
		if (tickCount < YANK_TICK) {
			push(target, Vec3.ZERO);
			return;
		}
		if (tickCount == YANK_TICK) {
			play(ModSounds.FIRE_WHIP_YANK, 1.0f, 1.0f);
		}
		Vec3 way = owner.position().subtract(target.position());
		double left = way.length() - ARRIVED;
		if (left > 0.3 && tickCount < YANK_TICK + LONGEST_YANK) {
			// A small bow at first, so steps in the ground do not stop them.
			push(target, way.normalize().scale(Math.min(YANK_SPEED, left)).add(0.0, left > 4.0 ? 0.16 : 0.0, 0.0));
			return;
		}
		target.invulnerableTime = 0;
		Heat.strike(this, owner, target, YANK_DAMAGE, PLAYER_SHARE, 3.0f);
		// They stay where they are, or the force of the blow would throw them away again.
		push(target, Vec3.ZERO);
		if (left <= 0.3 && BendingManager.has(owner, Skill.CORONA)) {
			level().addFreshEntity(FireWallEntity.corona(owner, target.position(), CORONA_RADIUS, CORONA_TICKS));
		}
		level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.FIRE_WHIP_CRACK, owner.getSoundSource(), 1.0f, 1.0f);
		discard();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(YAW, 0.0f);
		builder.define(PITCH, 0.0f);
		builder.define(TARGET, 0);
	}
}
