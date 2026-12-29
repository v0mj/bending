package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Ink;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * A tiger that is painted beside its owner, comes alive, runs at somebody and leaps on them. It pins them to the ground for a
 * moment, and is only ink again.
 */
public class InkTigerEntity extends InkEntity implements Holder {
	public static final int PAINT_TICKS = 9;
	public static final int LEAP_TICKS = 6;
	public static final int FADE_TICKS = 10;
	private static final int LONGEST_RUN = 90;
	private static final double SPEED = 0.62;
	private static final double SWIFT_SPEED = 0.85;
	private static final double LEAP_RANGE = 4.6;
	private static final double CATCH_DISTANCE = 2.6;
	private static final float DAMAGE = 8.0f;
	private static final int PIN_TICKS = 40;
	private static final int PIN_TICKS_PLAYER = 24;
	/** What Sharp Claws adds. */
	private static final float SHARP_DAMAGE = 3.0f;
	private static final int SHARP_TICKS = 16;
	/** It scratches again this often while it holds somebody. */
	private static final int SCRATCH_TICKS = 12;
	private static final float SCRATCH_DAMAGE = 1.5f;
	private static final double LEASH = 60.0;
	/** Tiger Twins: how far from the first target the second one may be. */
	private static final double TWIN_RANGE = 12.0;

	/** What it is doing. */
	public enum State {
		PAINTED, RUNNING, LEAPING, PINNING, FADING
	}

	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(InkTigerEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(InkTigerEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(InkTigerEntity.class, EntityDataSerializers.FLOAT);

	private int stateTicks;
	private Vec3 leapFrom = Vec3.ZERO;

	public InkTigerEntity(EntityType<? extends InkTigerEntity> type, Level level) {
		super(type, level);
	}

	public InkTigerEntity(LivingEntity owner, LivingEntity target, double side) {
		super(ModEntities.INK_TIGER, owner, owner.position());
		Vec3 ahead = Vec3.directionFromRotation(0.0f, owner.getYRot());
		setPos(Ground.surface(this, owner.position().add(ahead.scale(1.6)).add(new Vec3(-ahead.z, 0.0, ahead.x).scale(side)), 1.5, 3.0));
		entityData.set(TARGET, target.getId());
		entityData.set(FACING, owner.getYRot());
	}

	/** Lets one go for somebody, and with Tiger Twins a second one for whoever is closest to them. */
	public static void paint(ServerPlayer owner, LivingEntity target) {
		owner.level().addFreshEntity(new InkTigerEntity(owner, target, 1.3));
		if (BendingManager.has(owner, Skill.TIGER_TWINS)) {
			owner.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(TWIN_RANGE), other -> other != target && Targeting.canHold(owner, other)
							&& canHurt(owner, other)).stream().min(Comparator.comparingDouble(target::distanceToSqr))
					.ifPresent(other -> owner.level().addFreshEntity(new InkTigerEntity(owner, other, -1.3)));
		}
	}

	public State state() {
		return State.values()[entityData.get(STATE)];
	}

	/** Ticks since it began to do that. Each side counts for itself. */
	public int stateTicks() {
		return stateTicks;
	}

	public float facing() {
		return entityData.get(FACING);
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return state() == State.PINNING && target() == target;
	}

	private void change(State state) {
		entityData.set(STATE, state.ordinal());
		stateTicks = 0;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (STATE.equals(key) && level().isClientSide) {
			stateTicks = 0;
		}
	}

	@Override
	public void tick() {
		super.tick();
		stateTicks++;
		if (level().isClientSide) {
			return;
		}
		LivingEntity target = target();
		if (state() == State.FADING) {
			if (stateTicks > FADE_TICKS) {
				discard();
			}
			return;
		}
		if (isAbandoned(LEASH) || target == null || !target.isAlive() || target.isSpectator() || !(owner() instanceof ServerPlayer owner)) {
			fade();
			return;
		}
		switch (state()) {
			case PAINTED -> {
				turnTo(target, 0.3f);
				if (stateTicks >= PAINT_TICKS) {
					change(State.RUNNING);
					play(ModSounds.TIGER_ROAR, 1.1f, 1.0f);
				}
			}
			case RUNNING -> run(owner, target);
			case LEAPING -> leap(owner, target);
			case PINNING -> pin(owner, target);
			default -> {
			}
		}
	}

	private void turnTo(LivingEntity target, float share) {
		Vec3 way = target.position().subtract(position());
		if (way.horizontalDistance() > 0.2) {
			float goal = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
			entityData.set(FACING, facing() + Mth.wrapDegrees(goal - facing()) * share);
		}
	}

	private void run(ServerPlayer owner, LivingEntity target) {
		turnTo(target, 0.5f);
		Vec3 way = target.position().subtract(position());
		if (way.length() < LEAP_RANGE) {
			leapFrom = position();
			change(State.LEAPING);
			play(ModSounds.TIGER_POUNCE, 1.1f, 1.0f);
			return;
		}
		if (stateTicks > LONGEST_RUN) {
			fade();
			return;
		}
		double speed = BendingManager.has(owner, Skill.SWIFT_PAWS) ? SWIFT_SPEED : SPEED;
		Vec3 next = position().add(way.multiply(1.0, 0.0, 1.0).normalize().scale(Math.min(speed, way.horizontalDistance())));
		Vec3 ground = Ground.surface(this, next.add(0.0, Mth.clamp(way.y, -0.5, 0.5), 0.0), 1.6, 3.0);
		// It is only ink, so it flows up and down what others would have to climb.
		setPos(next.x, Mth.lerp(0.55, getY(), Math.abs(ground.y - getY()) < 3.5 ? ground.y : getY() + Math.signum(way.y) * 0.3), next.z);
		if (stateTicks % 5 == 0) {
			play(ModSounds.TIGER_STEP, 0.35f, 0.9f + 0.3f * random.nextFloat());
		}
	}

	private void leap(ServerPlayer owner, LivingEntity target) {
		turnTo(target, 0.6f);
		double share = Math.min(1.0, stateTicks / (double) LEAP_TICKS);
		Vec3 goal = target.position();
		setPos(leapFrom.lerp(goal, share).add(0.0, 1.5 * Math.sin(share * Math.PI), 0.0));
		if (stateTicks < LEAP_TICKS) {
			return;
		}
		if (goal.distanceTo(position()) > CATCH_DISTANCE || !Targeting.canHold(owner, target)) {
			fade();
			return;
		}
		target.stopRiding();
		Ink.strike(this, owner, target, DAMAGE + (BendingManager.has(owner, Skill.SHARP_CLAWS) ? SHARP_DAMAGE : 0.0f));
		change(State.PINNING);
	}

	private void pin(ServerPlayer owner, LivingEntity target) {
		boolean sharp = BendingManager.has(owner, Skill.SHARP_CLAWS);
		if (stateTicks > (target instanceof Player ? PIN_TICKS_PLAYER : PIN_TICKS) + (sharp ? SHARP_TICKS : 0)) {
			fade();
			return;
		}
		Vec3 way = position().subtract(target.position());
		push(target, new Vec3(way.x * 0.6, Math.min(-0.1, target.getDeltaMovement().y), way.z * 0.6));
		target.resetFallDistance();
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
		if (Math.abs(target.getY() - getY()) > 0.05) {
			setPos(getX(), target.getY(), getZ());
		}
		if (stateTicks % SCRATCH_TICKS == 0) {
			Ink.strike(this, owner, target, SCRATCH_DAMAGE);
			play(ModSounds.BRUSH_HIT, 0.6f, 1.2f);
		}
	}

	private void fade() {
		change(State.FADING);
		play(ModSounds.INK_FALL, 0.9f, 1.0f);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(3.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(STATE, 0);
		builder.define(FACING, 0.0f);
	}
}
