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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

/**
 * Snap. While the key is held, the breath of the owner gathers here. Let go early it is a ring that flies ahead and cracks on
 * the first one it meets. Later it is a shout that opens like a funnel and goes through everybody.
 *
 * <p>Once it flies, it stays where it started, and server and clients each work out from the ticks how far it came.
 */
public class SnapEntity extends SoundEntity {
	/** From when the key is let go until the sound is there: the fingers meet, or the mouth opens. */
	private static final int READY_TICKS = 2;
	/** Grown less than this it is only a snap. */
	private static final float SHOUT = 0.12f;
	public static final double SNAP_SPEED = 2.0;
	public static final double SHOUT_SPEED = 1.5;
	private static final double SNAP_RANGE = 20.0;
	/** What Loud Snap adds. */
	private static final double LOUD_RANGE = 8.0;
	private static final float LOUD_DAMAGE = 1.5f;
	private static final double SNAP_WIDTH = 0.45;
	private static final float SNAP_DAMAGE = 4.5f;
	private static final double SHOUT_RANGE = 8.0;
	private static final double SHOUT_RANGE_FULL = 14.0;
	/** What Full Voice adds. */
	private static final double FULL_VOICE_RANGE = 5.0;
	private static final float SHOUT_DAMAGE = 5.5f;
	private static final float SHOUT_DAMAGE_FULL = 14.0f;
	/** Tangent of half the angle of the funnel. */
	public static final double SPREAD = 0.55;
	/** Canon: how often it leaps on, how far, and what is left of the damage each time. */
	private static final int LEAPS = 2;
	private static final double LEAP_RANGE = 8.0;
	private static final float LEAP_SHARE = 0.7f;
	/** So long the last rings run out. */
	public static final int FADE_TICKS = 8;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SnapEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Vector3f> START = SynchedEntityData.defineId(SnapEntity.class, EntityDataSerializers.VECTOR3);
	/** Zero as long as it does not fly yet. */
	private static final EntityDataAccessor<Vector3f> WAY = SynchedEntityData.defineId(SnapEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(SnapEntity.class, EntityDataSerializers.FLOAT);

	private int readyAt = -1;
	private int flownTicks;
	private int leaps = LEAPS;
	private float share = 1.0f;
	/** Whether the ring has already cracked on something. */
	private boolean cracked;
	private final Set<Integer> heard = new HashSet<>();

	public SnapEntity(EntityType<? extends SnapEntity> type, Level level) {
		super(type, level);
	}

	public SnapEntity(LivingEntity owner) {
		super(ModEntities.SNAP, owner);
	}

	/** The one a player still holds back, or null. */
	@Nullable
	public static SnapEntity of(Player player) {
		return player.level().getEntitiesOfClass(SnapEntity.class, player.getBoundingBox().inflate(6.0),
				snap -> snap.owner() == player && !snap.isRemoved() && !snap.isFlying()).stream().findFirst().orElse(null);
	}

	/** How much breath is in it, 0 to 1. */
	public float size() {
		return entityData.get(SIZE);
	}

	public boolean isShout() {
		return size() > SHOUT;
	}

	public boolean isFlying() {
		return entityData.get(WAY).lengthSquared() > 0.0f;
	}

	public Vec3 start() {
		return new Vec3(entityData.get(START));
	}

	public Vec3 way() {
		return new Vec3(entityData.get(WAY));
	}

	/** How far it goes. */
	public float length() {
		return entityData.get(LENGTH);
	}

	/** Ticks since it flies. Each side counts for itself. */
	public int flownTicks() {
		return flownTicks;
	}

	public double speed() {
		return isShout() ? SHOUT_SPEED : SNAP_SPEED;
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, size()));
	}

	public void letGo() {
		if (readyAt < 0 && owner() instanceof ServerPlayer owner) {
			readyAt = tickCount + READY_TICKS;
			(isShout() ? BendingMotion.SHOUT : BendingMotion.SNAP).play(owner);
		}
	}

	private void fly(Vec3 start, Vec3 way, double range) {
		Vec3 end = level().clip(new ClipContext(start, start.add(way.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
		setPos(start);
		entityData.set(START, start.toVector3f());
		entityData.set(LENGTH, (float) end.distanceTo(start));
		entityData.set(WAY, way.toVector3f());
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (isFlying()) {
			flownTicks++;
			setPos(start());
		} else if (owner != null) {
			setPos(owner.position());
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			discard();
		} else if (isFlying()) {
			goOn(player);
		} else {
			hold(player);
		}
	}

	private void hold(ServerPlayer owner) {
		if (readyAt < 0 && tickCount > 1 && !BendingManager.isHolding(owner, Abilities.SNAP)) {
			letGo();
		}
		if (readyAt >= 0 && tickCount >= readyAt) {
			release(owner);
		} else if (readyAt < 0 && isShout() && tickCount % 6 == 0) {
			play(ModSounds.SHOUT_GATHER, 0.5f, 0.7f + 0.8f * size());
		}
	}

	private void goOn(ServerPlayer owner) {
		double front = flownTicks * speed();
		if (isShout()) {
			shout(owner, Math.min(front, length()));
		} else if (!cracked) {
			snap(owner, front - speed(), Math.min(front, length()));
		}
		if (front - speed() * FADE_TICKS > length()) {
			discard();
		}
	}

	private void release(ServerPlayer owner) {
		Vec3 look = owner.getLookAngle();
		Vec3 mouth = owner.getEyePosition().subtract(0.0, 0.12, 0.0);
		if (isShout()) {
			fly(mouth, look, Mth.lerp(size(), SHOUT_RANGE, SHOUT_RANGE_FULL) + (BendingManager.has(owner, Skill.FULL_VOICE) ? FULL_VOICE_RANGE : 0.0));
			play(ModSounds.SHOUT, 0.9f + 0.9f * size(), 1.25f - 0.4f * size());
		} else {
			fly(mouth, look, SNAP_RANGE + (BendingManager.has(owner, Skill.LOUD_SNAP) ? LOUD_RANGE : 0.0));
			play(ModSounds.SNAP, 1.0f, 1.0f);
		}
	}

	private void snap(ServerPlayer owner, double from, double to) {
		Vec3 start = start().add(way().scale(from));
		Vec3 end = start().add(way().scale(to));
		LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(1.5), other -> canHurt(owner, other) && !heard.contains(other.getId())
						&& (other.getBoundingBox().inflate(SNAP_WIDTH).contains(start) || other.getBoundingBox().inflate(SNAP_WIDTH).clip(start, end).isPresent()))
				.stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(start))).orElse(null);
		if (target == null) {
			if (to >= length()) {
				crack(end, 0.5f);
			}
			return;
		}
		Vec3 middle = target.getBoundingBox().getCenter();
		// Not further than here, also for the eyes of the clients.
		entityData.set(LENGTH, (float) Math.min(length(), middle.distanceTo(start())));
		heard.add(target.getId());
		crack(middle, 1.0f);
		if (Resonance.strike(this, owner, target, (SNAP_DAMAGE + (BendingManager.has(owner, Skill.LOUD_SNAP) ? LOUD_DAMAGE : 0.0f)) * share)) {
			target.knockback(0.35, -way().x, -way().z);
			if (leaps > 0 && BendingManager.has(owner, Skill.CANON)) {
				leap(owner, target);
			}
		}
	}

	private void crack(Vec3 place, float volume) {
		cracked = true;
		level().playSound(null, place.x, place.y, place.z, ModSounds.SNAP_CRACK, SoundSource.PLAYERS, volume, 0.95f + 0.2f * random.nextFloat());
	}

	/** Goes on from somebody to the next one who can hear it. */
	private void leap(ServerPlayer owner, LivingEntity from) {
		Vec3 middle = from.getBoundingBox().getCenter();
		level().getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(LEAP_RANGE), other -> canHurt(owner, other)
						&& !heard.contains(other.getId()) && other.distanceTo(from) < LEAP_RANGE && from.hasLineOfSight(other))
				.stream().min(Comparator.comparingDouble(from::distanceToSqr)).ifPresent(other -> {
					SnapEntity next = new SnapEntity(owner);
					next.leaps = leaps - 1;
					next.share = share * LEAP_SHARE;
					next.heard.addAll(heard);
					next.fly(middle, other.getBoundingBox().getCenter().subtract(middle).normalize(), LEAP_RANGE + 1.0);
					level().addFreshEntity(next);
				});
	}

	/** Everybody whom the front has reached hears it once. */
	private void shout(ServerPlayer owner, double front) {
		Vec3 start = start();
		Vec3 way = way();
		float size = size();
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(start, 0.0, 0.0, 0.0).inflate(front + 2.0),
				other -> canHurt(owner, other) && !heard.contains(other.getId()))) {
			Vec3 to = other.getBoundingBox().getCenter().subtract(start);
			double along = to.dot(way);
			double beside = to.subtract(way.scale(along)).length() - other.getBbWidth() * 0.6;
			if (along < -0.5 || along > front + 0.5 || beside > 0.8 + SPREAD * along || !other.hasLineOfSight(owner)) {
				continue;
			}
			heard.add(other.getId());
			float near = 1.0f - 0.35f * (float) Mth.clamp(along / Math.max(1.0f, length()), 0.0, 1.0);
			if (Resonance.strike(this, owner, other, Mth.lerp(size, SHOUT_DAMAGE, SHOUT_DAMAGE_FULL) * near)) {
				Resonance.push(other, start.subtract(way), Mth.lerp(size, 0.6, 1.7) * near, 0.3 + 0.2 * size);
				other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2, false, false), owner);
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(24.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(START, new Vector3f());
		builder.define(WAY, new Vector3f());
		builder.define(LENGTH, 0.0f);
	}
}
