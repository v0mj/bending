package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
 * Brush Stroke. While the key is held, ink gathers at the hand of the owner. Let go early it is a line painted through the air
 * up to the first one it meets. Later it is one wide stroke around the owner, from the lower right to the upper left.
 *
 * <p>Once it is painted, server and clients each work out from the ticks how far the brush came.
 */
public class BrushStrokeEntity extends InkEntity {
	/** From when the key is let go until the brush touches the air. */
	private static final int READY_TICKS = 2;
	/** Grown less than this it is only a line. */
	private static final float WIDE = 0.12f;
	public static final double LINE_SPEED = 3.2;
	private static final double LINE_RANGE = 18.0;
	private static final double LINE_WIDTH = 0.45;
	private static final float LINE_DAMAGE = 4.5f;
	/** What Broad Brush adds. */
	private static final double BROAD_RANGE = 8.0;
	private static final double BROAD_RADIUS = 1.5;
	private static final float BROAD_SHARE = 1.25f;
	public static final int SWEEP_TICKS = 5;
	/** Double Stroke: when the second one starts, and what is left of the damage. */
	public static final int SECOND_TICK = 8;
	private static final float SECOND_SHARE = 0.6f;
	/** Half of the angle it goes around the owner. */
	private static final double HALF_ANGLE = 1.5;
	private static final double RADIUS = 4.6;
	private static final double RADIUS_FULL = 8.0;
	private static final float SWEEP_DAMAGE = 6.0f;
	private static final float SWEEP_DAMAGE_FULL = 14.0f;
	/** So long the ink stays in the air before it falls. */
	public static final int DRY_TICKS = 14;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(BrushStrokeEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Vector3f> START = SynchedEntityData.defineId(BrushStrokeEntity.class, EntityDataSerializers.VECTOR3);
	/** Zero as long as nothing is painted yet. */
	private static final EntityDataAccessor<Vector3f> WAY = SynchedEntityData.defineId(BrushStrokeEntity.class, EntityDataSerializers.VECTOR3);
	/** Of the line, or the radius of the wide stroke. */
	private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(BrushStrokeEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> DOUBLED = SynchedEntityData.defineId(BrushStrokeEntity.class, EntityDataSerializers.BOOLEAN);

	private int readyAt = -1;
	private int paintedTicks;
	private boolean hasHit;
	private final Set<Integer> struck = new HashSet<>();

	public BrushStrokeEntity(EntityType<? extends BrushStrokeEntity> type, Level level) {
		super(type, level);
	}

	public BrushStrokeEntity(LivingEntity owner) {
		super(ModEntities.BRUSH_STROKE, owner, owner.position());
	}

	/** The one a player still holds back, or null. */
	@Nullable
	public static BrushStrokeEntity of(Player player) {
		return player.level().getEntitiesOfClass(BrushStrokeEntity.class, player.getBoundingBox().inflate(6.0),
				stroke -> stroke.owner() == player && !stroke.isRemoved() && !stroke.isPainted()).stream().findFirst().orElse(null);
	}

	/** How much ink is in it, 0 to 1. */
	public float size() {
		return entityData.get(SIZE);
	}

	public boolean isWide() {
		return size() > WIDE;
	}

	public boolean isPainted() {
		return entityData.get(WAY).lengthSquared() > 0.0f;
	}

	public boolean isDoubled() {
		return entityData.get(DOUBLED);
	}

	public Vec3 start() {
		return new Vec3(entityData.get(START));
	}

	public Vec3 way() {
		return new Vec3(entityData.get(WAY));
	}

	public float length() {
		return entityData.get(LENGTH);
	}

	/** Ticks since the brush touched the air. Each side counts for itself. */
	public int paintedTicks() {
		return paintedTicks;
	}

	/** Where the wide stroke is, from 0 at its start to 1 at its end. The second one crosses the first. */
	public Vec3 onSweep(double share, boolean second) {
		Vec3 way = way();
		Vec3 ahead = way.multiply(1.0, 0.0, 1.0).normalize();
		Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
		double angle = Mth.lerp(share, HALF_ANGLE, -HALF_ANGLE) * (second ? -1.0 : 1.0);
		double out = length() * (0.82 + 0.18 * Math.cos(angle));
		return start().add(ahead.scale(out * Math.cos(angle))).add(side.scale(out * Math.sin(angle)))
				.add(0.0, way.y * out * Math.max(0.0, Math.cos(angle)) + Mth.lerp(share, 0.95, -0.75) + 0.25 * Math.sin(share * Math.PI), 0.0);
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, size()));
	}

	public void letGo() {
		if (readyAt < 0 && owner() instanceof ServerPlayer owner) {
			readyAt = tickCount + READY_TICKS;
			(isWide() ? BendingMotion.BRUSH_SWEEP : BendingMotion.BRUSH_STROKE).play(owner);
		}
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (isPainted()) {
			paintedTicks++;
			setPos(start());
		} else if (owner != null) {
			setPos(owner.position());
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			discard();
		} else if (!isPainted()) {
			if (readyAt < 0 && tickCount > 1 && !BendingManager.isHolding(player, Abilities.BRUSH_STROKE)) {
				letGo();
			}
			if (readyAt >= 0 && tickCount >= readyAt) {
				paint(player);
			}
		} else if (isWide()) {
			sweep(player, paintedTicks, false);
			if (isDoubled()) {
				if (paintedTicks == SECOND_TICK) {
					struck.clear();
					play(ModSounds.BRUSH_SWEEP, 1.0f, 1.15f);
				}
				sweep(player, paintedTicks - SECOND_TICK, true);
			}
			if (paintedTicks > SWEEP_TICKS + DRY_TICKS + (isDoubled() ? SECOND_TICK : 0)) {
				discard();
			}
		} else {
			double front = paintedTicks * LINE_SPEED;
			if (!hasHit && front - LINE_SPEED < length()) {
				line(player, front - LINE_SPEED, Math.min(front, length()));
			}
			if (front > length() + LINE_SPEED * DRY_TICKS) {
				discard();
			}
		}
	}

	private void paint(ServerPlayer owner) {
		boolean broad = BendingManager.has(owner, Skill.BROAD_BRUSH);
		Vec3 look = owner.getLookAngle();
		if (isWide()) {
			Vec3 flat = Vec3.directionFromRotation(0.0f, owner.getYRot());
			entityData.set(START, owner.position().add(0.0, owner.getBbHeight() * 0.6, 0.0).toVector3f());
			entityData.set(LENGTH, (float) (Mth.lerp(size(), RADIUS, RADIUS_FULL) + (broad ? BROAD_RADIUS : 0.0)));
			entityData.set(DOUBLED, BendingManager.has(owner, Skill.DOUBLE_STROKE) && size() >= 1.0f);
			entityData.set(WAY, flat.add(0.0, Mth.clamp(look.y, -0.35, 0.6), 0.0).toVector3f());
			play(ModSounds.BRUSH_SWEEP, 1.2f, 1.05f - 0.3f * size());
		} else {
			Vec3 side = new Vec3(-look.z, 0.0, look.x);
			Vec3 hand = owner.getEyePosition().add(side.lengthSqr() < 1.0e-4 ? Vec3.ZERO : side.normalize().scale(0.35)).subtract(0.0, 0.35, 0.0);
			Vec3 eye = owner.getEyePosition();
			Vec3 end = level().clip(new ClipContext(eye, eye.add(look.scale(LINE_RANGE + (broad ? BROAD_RANGE : 0.0))), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
			entityData.set(START, hand.toVector3f());
			entityData.set(LENGTH, (float) end.distanceTo(hand));
			entityData.set(WAY, end.subtract(hand).normalize().toVector3f());
			play(ModSounds.BRUSH_STROKE, 1.0f, 0.95f + 0.15f * random.nextFloat());
		}
	}

	private float damage(LivingEntity owner, float damage) {
		return damage * (BendingManager.has(owner, Skill.BROAD_BRUSH) ? BROAD_SHARE : 1.0f);
	}

	private void line(ServerPlayer owner, double from, double to) {
		Vec3 start = start().add(way().scale(from));
		Vec3 end = start().add(way().scale(to));
		level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(1.5), other -> canHurt(owner, other)
						&& (other.getBoundingBox().inflate(LINE_WIDTH).contains(start) || other.getBoundingBox().inflate(LINE_WIDTH).clip(start, end).isPresent()))
				.stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(start))).ifPresent(target -> {
					hasHit = true;
					Vec3 middle = target.getBoundingBox().getCenter();
					// Not further than here, also for the eyes of the clients.
					entityData.set(LENGTH, (float) Math.min(length(), middle.distanceTo(start())));
					if (Ink.strike(this, owner, target, damage(owner, LINE_DAMAGE))) {
						target.knockback(0.35, -way().x, -way().z);
					}
					level().playSound(null, middle.x, middle.y, middle.z, ModSounds.BRUSH_HIT, SoundSource.PLAYERS, 0.9f, 1.0f);
				});
	}

	/** Hits everybody the brush has passed by now. */
	private void sweep(ServerPlayer owner, int ticks, boolean second) {
		if (ticks < 1 || ticks > SWEEP_TICKS + 1) {
			return;
		}
		double share = Math.min(1.0, ticks / (double) SWEEP_TICKS);
		Vec3 ahead = way().multiply(1.0, 0.0, 1.0).normalize();
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(start(), 0.0, 0.0, 0.0).inflate(length() + 2.0, 6.0, length() + 2.0),
				other -> canHurt(owner, other) && !struck.contains(other.getId()))) {
			Vec3 to = other.getBoundingBox().getCenter().subtract(start());
			double far = to.horizontalDistance();
			double angle = Math.atan2(to.x * -ahead.z + to.z * ahead.x, to.x * ahead.x + to.z * ahead.z) * (second ? -1.0 : 1.0);
			double reached = Mth.lerp(share, HALF_ANGLE, -HALF_ANGLE) - 0.2;
			if (far > length() + other.getBbWidth() * 0.5 + 0.4 || angle > HALF_ANGLE + 0.2 && far > 1.2 || angle < reached && far > 1.2
					|| Math.abs(to.y - way().y * far) > 1.9 + other.getBbHeight() * 0.5 || !other.hasLineOfSight(owner)) {
				continue;
			}
			struck.add(other.getId());
			if (Ink.strike(this, owner, other, damage(owner, Mth.lerp(size(), SWEEP_DAMAGE, SWEEP_DAMAGE_FULL)) * (second ? SECOND_SHARE : 1.0f))) {
				Ink.push(other, start(), 0.45 + 0.4 * size(), 0.24);
				level().playSound(null, other.getX(), other.getY(0.5), other.getZ(), ModSounds.BRUSH_HIT, SoundSource.PLAYERS, 0.9f, 0.85f);
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(28.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(START, new Vector3f());
		builder.define(WAY, new Vector3f());
		builder.define(LENGTH, 0.0f);
		builder.define(DOUBLED, false);
	}
}
