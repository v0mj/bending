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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * A flock of painted cranes. It rises around its owner, flies to where they look and pecks at everybody there. The same key,
 * or time, lets all of them dive at once.
 */
public class CranesEntity extends InkEntity {
	public static final int RISE_TICKS = 14;
	public static final int DIVE_TICKS = 7;
	public static final int FADE_TICKS = 10;
	private static final int LIFE_TICKS = 180;
	private static final int LIFE_TICKS_FULL = 260;
	private static final int COUNT = 7;
	private static final int COUNT_FULL = 11;
	private static final double SPEED = 0.55;
	private static final double SWIFT_SPEED = 0.8;
	private static final double AIM_RANGE = 34.0;
	private static final double PECK_RADIUS = 2.8;
	private static final int PECK_TICKS = 10;
	private static final float PECK_DAMAGE = 1.5f;
	private static final float PECK_DAMAGE_FULL = 2.0f;
	private static final double DIVE_RADIUS = 3.4;
	private static final float DIVE_DAMAGE = 8.0f;
	private static final double LEASH = 48.0;

	private static final EntityDataAccessor<Integer> BIRDS = SynchedEntityData.defineId(CranesEntity.class, EntityDataSerializers.INT);
	/** The age at which they began to dive, or 0. */
	private static final EntityDataAccessor<Integer> DIVE_START = SynchedEntityData.defineId(CranesEntity.class, EntityDataSerializers.INT);

	private Vec3 diveFrom = Vec3.ZERO;
	private Vec3 diveTo = Vec3.ZERO;

	public CranesEntity(EntityType<? extends CranesEntity> type, Level level) {
		super(type, level);
	}

	public CranesEntity(LivingEntity owner) {
		super(ModEntities.CRANES, owner, owner.position().add(0.0, 1.2, 0.0));
		entityData.set(BIRDS, BendingManager.has(owner, Skill.FULL_FLOCK) ? COUNT_FULL : COUNT);
	}

	/** The flock of a player that still flies, or null. */
	@Nullable
	public static CranesEntity of(Player player) {
		return player.level().getEntitiesOfClass(CranesEntity.class, player.getBoundingBox().inflate(LEASH + 4.0),
				flock -> flock.owner() == player && !flock.isDiving() && !flock.isRemoved()).stream().findFirst().orElse(null);
	}

	public int birds() {
		return entityData.get(BIRDS);
	}

	public boolean isDiving() {
		return entityData.get(DIVE_START) > 0;
	}

	/** Ticks since they began to dive, or a negative number. */
	public float diveTicks(float partialTick) {
		return isDiving() ? tickCount - entityData.get(DIVE_START) + partialTick : -1.0f;
	}

	/** Returns whether they were in the air already. */
	public boolean dive(ServerPlayer owner) {
		if (isDiving() || tickCount < RISE_TICKS) {
			return false;
		}
		diveFrom = position();
		diveTo = Ground.surface(this, position(), 0.5, 8.0);
		LivingEntity below = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PECK_RADIUS + 1.5), other -> canHurt(owner, other)).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		if (below != null) {
			diveTo = below.position();
		}
		entityData.set(DIVE_START, tickCount);
		play(ModSounds.CRANES_DIVE, 1.2f, 1.0f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (isAbandoned(LEASH) || !(owner() instanceof ServerPlayer owner)) {
			discard();
			return;
		}
		if (isDiving()) {
			float since = diveTicks(0.0f);
			if (since <= DIVE_TICKS) {
				float share = since / DIVE_TICKS;
				setPos(diveFrom.lerp(diveTo, share * share));
			}
			if (since == DIVE_TICKS) {
				land(owner);
			} else if (since > DIVE_TICKS + FADE_TICKS) {
				discard();
			}
			return;
		}
		if (tickCount > (BendingManager.has(owner, Skill.FULL_FLOCK) ? LIFE_TICKS_FULL : LIFE_TICKS)) {
			dive(owner);
			return;
		}
		if (tickCount < RISE_TICKS) {
			setPos(owner.position().add(0.0, 1.2 + 1.8 * tickCount / RISE_TICKS, 0.0));
			return;
		}
		Vec3 way = goal(owner).subtract(position());
		double speed = BendingManager.has(owner, Skill.SWIFT_PAWS) ? SWIFT_SPEED : SPEED;
		// They slow down when they arrive, or they would jump to and fro.
		setPos(position().add(way.length() < 0.05 ? Vec3.ZERO : way.normalize().scale(Math.min(speed, way.length() * 0.35))));
		if (tickCount % PECK_TICKS == 0) {
			boolean full = BendingManager.has(owner, Skill.FULL_FLOCK);
			for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PECK_RADIUS), other -> canHurt(owner, other)
					&& other.getBoundingBox().getCenter().distanceTo(position()) < PECK_RADIUS + 0.6)) {
				if (Ink.strike(this, owner, other, full ? PECK_DAMAGE_FULL : PECK_DAMAGE)) {
					level().playSound(null, other.getX(), other.getEyeY(), other.getZ(), ModSounds.CRANES_PECK, SoundSource.PLAYERS, 0.6f, 0.9f + 0.4f * random.nextFloat());
				}
			}
		}
		if (tickCount % 34 == 0) {
			play(ModSounds.CRANES_CALL, 0.6f, 0.9f + 0.3f * random.nextFloat());
		}
	}

	private Vec3 goal(ServerPlayer owner) {
		LivingEntity target = Targeting.aimedAt(owner, AIM_RANGE);
		if (target != null) {
			return target.getBoundingBox().getCenter().add(0.0, 0.4, 0.0);
		}
		Vec3 eye = owner.getEyePosition();
		Vec3 look = owner.getLookAngle();
		Vec3 end = level().clip(new ClipContext(eye, eye.add(look.scale(AIM_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		return end.subtract(look.scale(0.8)).add(0.0, 1.2, 0.0);
	}

	private void land(ServerPlayer owner) {
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(DIVE_RADIUS), other -> canHurt(owner, other) && other.distanceTo(this) < DIVE_RADIUS + 0.5)) {
			if (Ink.strike(this, owner, other, DIVE_DAMAGE)) {
				Ink.push(other, position(), 0.5, 0.4);
			}
		}
		Ink.spray((ServerLevel) level(), position().add(0.0, 0.3, 0.0), 40, 0.9, 0.2);
		play(ModSounds.CRANES_LAND, 1.2f, 0.9f);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(6.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(BIRDS, COUNT);
		builder.define(DIVE_START, 0);
	}
}
