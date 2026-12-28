package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The hand of a giant that comes out of the ground. It grows while the key is held, and when the key is let
 * go it makes a fist and comes down where its owner looks. The client works out the pose from the ticks.
 */
public class TitanHandEntity extends EarthEntity {
	/** It stands upright now. Before that it cannot strike. */
	public static final int RISE_TICKS = 14;
	/** From when it draws back until it lands. */
	public static final int SLAM_TICKS = 9;
	/** Then it lies there for so long, and sinks. */
	public static final int REST_TICKS = 12;
	public static final int SINK_TICKS = 9;
	private static final double AIM_RANGE = 34.0;
	private static final double REACH = 5.5;
	private static final double REACH_FULL = 10.0;
	private static final double SHORTEST = 2.4;
	private static final double RADIUS = 2.7;
	private static final double RADIUS_FULL = 4.8;
	private static final float DAMAGE = 12.0f;
	private static final float DAMAGE_FULL = 24.0f;
	private static final float PLAYER_SHARE = 0.55f;
	private static final float EDGE_SHARE = 0.4f;
	private static final double LEASH = 48.0;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(TitanHandEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(TitanHandEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(TitanHandEntity.class, EntityDataSerializers.BOOLEAN);
	/** From its place to where it comes down. */
	private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(TitanHandEntity.class, EntityDataSerializers.VECTOR3);
	/** The age at which the present blow began, or 0 before the first. */
	private static final EntityDataAccessor<Integer> SLAM_START = SynchedEntityData.defineId(TitanHandEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> LAST = SynchedEntityData.defineId(TitanHandEntity.class, EntityDataSerializers.BOOLEAN);

	private float shownSize;
	private float oldSize;

	public TitanHandEntity(EntityType<? extends TitanHandEntity> type, Level level) {
		super(type, level);
	}

	public TitanHandEntity(LivingEntity owner, Vec3 place, BlockState ground) {
		super(ModEntities.TITAN_HAND, owner, place, ground);
		entityData.set(FACING, owner.getYRot());
		entityData.set(LAST, !BendingManager.has(owner, Skill.SECOND_BLOW));
	}

	/** The hand a player is still letting grow, or null. */
	@Nullable
	public static TitanHandEntity of(Player player) {
		return player.level().getEntitiesOfClass(TitanHandEntity.class, player.getBoundingBox().inflate(LEASH),
				hand -> hand.owner() == player && hand.isHeld() && !hand.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public Vec3 aim() {
		return position().add(new Vec3(entityData.get(AIM)));
	}

	public static double radius(float size) {
		return Mth.lerp(size, RADIUS, RADIUS_FULL);
	}

	/** Ticks since it drew back for the present blow, or a negative number before the first one. */
	public float slamTicks(float partialTick) {
		int start = entityData.get(SLAM_START);
		return start == 0 ? -1.0f : tickCount - start + partialTick;
	}

	public boolean isLast() {
		return entityData.get(LAST);
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	public void letGo() {
		entityData.set(HELD, false);
	}

	@Override
	public void tick() {
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator() || distanceTo(owner) > LEASH) {
			discard();
			return;
		}
		int start = entityData.get(SLAM_START);
		if (start == 0) {
			if (!isHeld() && tickCount >= RISE_TICKS) {
				strikeAt(owner);
			}
			return;
		}
		int since = tickCount - start;
		if (since == SLAM_TICKS) {
			land(owner);
		} else if (since == SLAM_TICKS + REST_TICKS && !isLast()) {
			entityData.set(LAST, true);
			strikeAt(owner);
		} else if (since > SLAM_TICKS + REST_TICKS + SINK_TICKS) {
			discard();
		}
	}

	private void strikeAt(ServerPlayer owner) {
		float size = entityData.get(SIZE);
		Vec3 way = Ground.lookedAt(owner, AIM_RANGE).subtract(position());
		Vec3 flat = way.multiply(1.0, 0.0, 1.0);
		if (flat.length() < 0.1) {
			flat = Vec3.directionFromRotation(0.0f, owner.getYRot()).scale(0.1);
		}
		double far = Mth.clamp(flat.length(), SHORTEST, Mth.lerp(size, REACH, REACH_FULL));
		Vec3 place = position().add(flat.normalize().scale(far));
		Vec3 aim = Ground.surface(this, place.add(0.0, Mth.clamp(way.y, -3.0, 3.0), 0.0), 3.0, 5.0);
		entityData.set(AIM, aim.subtract(position()).toVector3f());
		entityData.set(SLAM_START, tickCount);
		play(ModSounds.TITAN_SWING, 1.3f, 0.9f - 0.25f * size);
	}

	private void land(ServerPlayer owner) {
		float size = entityData.get(SIZE);
		double radius = radius(size);
		Vec3 aim = aim();
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(aim, 2.0 * radius, 5.0, 2.0 * radius), other ->
				canHurt(owner, other) && other.position().subtract(aim).horizontalDistance() < radius)) {
			Vec3 out = other.position().subtract(aim).multiply(1.0, 0.0, 1.0);
			float near = 1.0f - (float) (out.length() / radius);
			Ground.strike(this, owner, other, Mth.lerp(size, DAMAGE, DAMAGE_FULL) * Mth.lerp(Math.min(1.0f, 1.7f * near), EDGE_SHARE, 1.0f), PLAYER_SHARE);
			double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			if (kept > 0.0 && !Targeting.isHeld(other)) {
				push(other, (out.length() < 0.1 ? Vec3.ZERO : out.normalize().scale(0.5 + 0.35 * size)).add(0.0, 0.45 + 0.25 * size, 0.0).scale(kept));
			}
		}
		Ground.spray((ServerLevel) level(), ground(), aim, 70 + Math.round(90 * size), radius * 0.55, 0.8, 0.3);
		level().playSound(null, aim.x, aim.y, aim.z, ModSounds.TITAN_LAND, net.minecraft.sounds.SoundSource.PLAYERS, 1.6f + size, 1.0f - 0.3f * size);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(14.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(FACING, 0.0f);
		builder.define(HELD, true);
		builder.define(AIM, new Vector3f(0.0f, 0.0f, 3.0f));
		builder.define(SLAM_START, 0);
		builder.define(LAST, true);
	}
}
