package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Resonance;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Great Bell. A huge bell made of sound hangs above the player and rings three times. Each ring rolls out over the ground,
 * further and harder than the one before. Walls only take half of it, because sound goes through them.
 */
public class GreatBellEntity extends SoundEntity {
	/** The tick at which it rings for the first time, and the ticks between two rings. */
	public static final int FIRST_RING = 26;
	public static final int RING_INTERVAL = 26;
	public static final int LEAVE_TICKS = 34;
	/** Blocks per tick. */
	public static final double RING_SPEED = 1.0;
	private static final int RINGS = 3;
	public static final double HEIGHT = 9.5;
	private static final double LOWEST = 4.2;
	private static final double FOLLOWING = 0.12;
	private static final double SEARCH_RADIUS = 24.0;
	private static final double[] RADIUS = {8.0, 13.0, 18.0, 23.0};
	private static final float[] DAMAGE = {6.0f, 9.0f, 13.0f, 16.0f};
	private static final double REACH_UP = 7.0;
	private static final float WALL_SHARE = 0.5f;

	private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(GreatBellEntity.class, EntityDataSerializers.INT);

	/** Where the last ring started, and who has heard it. */
	private Vec3 center = Vec3.ZERO;
	private final Set<Integer> heard = new HashSet<>();

	public GreatBellEntity(EntityType<? extends GreatBellEntity> type, Level level) {
		super(type, level);
	}

	public GreatBellEntity(LivingEntity owner) {
		super(ModEntities.GREAT_BELL, owner);
		setPos(above(owner));
		entityData.set(COUNT, RINGS + (BendingManager.has(owner, Skill.FOURTH_BELL) ? 1 : 0));
	}

	@Nullable
	public static GreatBellEntity of(Player player) {
		return player.level().getEntitiesOfClass(GreatBellEntity.class, player.getBoundingBox().inflate(SEARCH_RADIUS),
				bell -> bell.owner() == player && !bell.isRemoved()).stream().findFirst().orElse(null);
	}

	/** How many times it rings in all. */
	public int count() {
		return entityData.get(COUNT);
	}

	/** The tick at which it rings for the last time. */
	public int lastRing() {
		return FIRST_RING + RING_INTERVAL * (count() - 1);
	}

	/** Which ring it is at a tick, from 0, or -1 before the first one. */
	public int ring(int tick) {
		return tick < FIRST_RING ? -1 : Math.min(count() - 1, (tick - FIRST_RING) / RING_INTERVAL);
	}

	public static double radius(int ring) {
		return RADIUS[ring];
	}

	/** Below a roof it hangs lower. */
	private Vec3 above(LivingEntity owner) {
		Vec3 from = owner.getEyePosition();
		HitResult roof = level().clip(new ClipContext(from, from.add(0.0, HEIGHT + 1.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
		double high = roof.getType() == HitResult.Type.MISS ? HEIGHT : Math.max(LOWEST, roof.getLocation().y - from.y - 1.0);
		return new Vec3(from.x, owner.getY() + high, from.z);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner)) {
			discard();
			return;
		}
		int ring = ring(tickCount);
		int since = tickCount - FIRST_RING - ring * RING_INTERVAL;
		if (!owner.isAlive() || owner.isSpectator() || tickCount > lastRing() + LEAVE_TICKS || owner.distanceTo(this) > SEARCH_RADIUS
				// Somebody has silenced the air meanwhile.
				|| ring >= 0 && since == 0 && Resonance.isMuted(owner)) {
			BendingManager.startCooldown(owner, Abilities.GREAT_BELL);
			discard();
			return;
		}
		setPos(position().lerp(above(owner), FOLLOWING));
		if (ring < 0) {
			return;
		}
		if (since == 0) {
			center = owner.position();
			heard.clear();
			BendingMotion.BELL_RING.play(owner);
			play(ModSounds.BELL_RING, 2.2f + 0.5f * ring, 1.0f - 0.12f * ring);
		}
		double front = (since + 1) * RING_SPEED;
		if (front <= RADIUS[ring] + 1.0) {
			roll(owner, ring, Math.min(front, RADIUS[ring]));
		}
	}

	private void roll(ServerPlayer owner, int ring, double front) {
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 2.0 * front + 2.0, 2.0 * REACH_UP, 2.0 * front + 2.0),
				other -> canHurt(owner, other) && !heard.contains(other.getId()) && other.position().subtract(center).horizontalDistance() < front + other.getBbWidth() / 2.0)) {
			heard.add(other.getId());
			float share = owner.hasLineOfSight(other) || other.hasLineOfSight(this) ? 1.0f : WALL_SHARE;
			if (Resonance.strike(this, owner, other, DAMAGE[ring] * share)) {
				Resonance.push(other, center, (0.45 + 0.25 * ring) * share, 0.28 + 0.07 * ring);
				other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, RING_INTERVAL, 2, false, false), owner);
			}
		}
	}

	/** How far the bell has swung, in degrees. It swings harder with each ring. */
	public float swing(float ticks) {
		int ring = Math.max(0, ring((int) ticks));
		float since = ticks - FIRST_RING;
		float begun = Mth.clamp((since + 14.0f) / 14.0f, 0.0f, 1.0f);
		float left = 1.0f - Mth.clamp((ticks - lastRing()) / LEAVE_TICKS, 0.0f, 1.0f);
		// Furthest out in the moment in which it rings, once to each side.
		return (15.0f + 6.0f * ring) * Mth.cos(Mth.PI * since / RING_INTERVAL) * begun * left;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(26.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(COUNT, RINGS);
	}
}
