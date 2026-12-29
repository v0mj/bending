package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Metal;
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
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Anvil. It gathers in the sky above the place where its owner looks, and grows while the key is held. When it is let go it
 * drops. Its own place is the ground below it, and each side works out from the ticks how high it hangs.
 */
public class AnvilEntity extends MetalEntity {
	/** It is whole. Before that it cannot drop. */
	public static final int GATHER_TICKS = 14;
	public static final int FALL_TICKS = 6;
	/** Then it stands there for so long, and falls apart. */
	public static final int REST_TICKS = 34;
	/** Second Clang: when it rings once more, after the landing. */
	public static final int CLANG_TICK = 14;
	private static final double AIM_RANGE = 30.0;
	private static final double FOLLOWING = 0.75;
	private static final float HIGHEST = 13.0f;
	private static final float LOWEST = 4.0f;
	private static final double RADIUS = 3.2;
	private static final double RADIUS_FULL = 5.6;
	private static final double BROAD_SHARE = 1.25;
	private static final float DAMAGE = 14.0f;
	private static final float DAMAGE_FULL = 26.0f;
	private static final float EDGE_SHARE = 0.4f;
	/** The shock that runs on through the ground if it is large. */
	private static final float SHOCK_SIZE = 0.5f;
	private static final double SHOCK_SHARE = 2.0;
	private static final float SHOCK_DAMAGE = 8.0f;
	private static final float CLANG_DAMAGE = 9.0f;
	private static final float BURNING_SECONDS = 5.0f;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(AnvilEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(AnvilEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(AnvilEntity.class, EntityDataSerializers.FLOAT);
	/** Its age when it began to drop, or 0. */
	private static final EntityDataAccessor<Integer> DROPPED = SynchedEntityData.defineId(AnvilEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> HOT = SynchedEntityData.defineId(AnvilEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> BROAD = SynchedEntityData.defineId(AnvilEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> CLANGS = SynchedEntityData.defineId(AnvilEntity.class, EntityDataSerializers.BOOLEAN);

	private boolean letGo;
	private float shownSize;
	private float oldSize;

	public AnvilEntity(EntityType<? extends AnvilEntity> type, Level level) {
		super(type, level);
	}

	public AnvilEntity(ServerPlayer owner) {
		super(ModEntities.ANVIL, owner);
		setPos(Ground.lookedAt(owner, AIM_RANGE));
		entityData.set(FACING, owner.getYRot());
		entityData.set(HOT, BendingManager.has(owner, Skill.WHITE_HOT));
		entityData.set(BROAD, BendingManager.has(owner, Skill.BROAD_ANVIL));
		entityData.set(CLANGS, BendingManager.has(owner, Skill.SECOND_CLANG));
		entityData.set(HEIGHT, roof());
	}

	/** The one a player still holds up, or null. */
	@Nullable
	public static AnvilEntity of(Player player) {
		return player.level().getEntitiesOfClass(AnvilEntity.class, player.getBoundingBox().inflate(64.0),
				anvil -> anvil.owner() == player && !anvil.isRemoved() && !anvil.isDropped()).stream().findFirst().orElse(null);
	}

	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	/** How high above the ground its foot hangs before it drops. */
	public float height() {
		return entityData.get(HEIGHT);
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public boolean isHot() {
		return entityData.get(HOT);
	}

	public boolean clangs() {
		return entityData.get(CLANGS);
	}

	public boolean isDropped() {
		return entityData.get(DROPPED) != 0;
	}

	/** Ticks since it began to drop, or a negative number. */
	public float dropTicks(float partialTick) {
		return isDropped() ? tickCount - entityData.get(DROPPED) + partialTick : -1.0f;
	}

	public double radius(float size) {
		return Mth.lerp(size, RADIUS, RADIUS_FULL) * (entityData.get(BROAD) ? BROAD_SHARE : 1.0);
	}

	public double shockRadius(float size) {
		return radius(size) * SHOCK_SHARE;
	}

	public static boolean shakesGround(float size) {
		return size >= SHOCK_SIZE;
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	public void letGo() {
		letGo = true;
	}

	/** Below a roof it hangs lower. */
	private float roof() {
		Vec3 from = position().add(0.0, 0.5, 0.0);
		HitResult hit = level().clip(new ClipContext(from, from.add(0.0, HIGHEST + 6.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		return hit.getType() == HitResult.Type.MISS ? HIGHEST : Mth.clamp((float) (hit.getLocation().y - getY()) - 4.5f, LOWEST, HIGHEST);
	}

	@Override
	public void tick() {
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator()) {
			discard();
			return;
		}
		if (!isDropped()) {
			follow(owner);
			if (letGo && tickCount >= GATHER_TICKS) {
				entityData.set(DROPPED, tickCount);
				BendingMotion.ANVIL_DROP.play(owner);
				play(ModSounds.ANVIL_FALL, 1.4f, 1.0f - 0.3f * entityData.get(SIZE));
			}
			return;
		}
		int since = tickCount - entityData.get(DROPPED);
		if (since == FALL_TICKS) {
			land(owner);
		} else if (since == FALL_TICKS + CLANG_TICK && clangs()) {
			play(ModSounds.ANVIL_CLANG, 2.0f, 1.15f);
			shock(owner, CLANG_DAMAGE, 0.0);
		} else if (since > FALL_TICKS + REST_TICKS) {
			discard();
		}
	}

	private void follow(ServerPlayer owner) {
		Vec3 way = Ground.lookedAt(owner, AIM_RANGE).subtract(position());
		setPos(way.length() > FOLLOWING ? position().add(way.normalize().scale(FOLLOWING)) : position().add(way));
		if (tickCount % 5 == 0) {
			entityData.set(HEIGHT, Mth.lerp(0.5f, height(), roof()));
		}
		if (tickCount % 12 == 6) {
			Vec3 up = position().add(0.0, height(), 0.0);
			level().playSound(null, up.x, up.y, up.z, ModSounds.ANVIL_GROW, SoundSource.PLAYERS, 1.2f, 0.7f + 0.4f * entityData.get(SIZE));
		}
	}

	private void land(ServerPlayer owner) {
		float size = entityData.get(SIZE);
		double radius = radius(size);
		level().playSound(null, getX(), getY(), getZ(), ModSounds.ANVIL_LAND, SoundSource.PLAYERS, 2.4f, 1.0f - 0.25f * size);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position().add(0.0, 1.5, 0.0), 2.0 * radius, 7.0, 2.0 * radius), other ->
				canHurt(owner, other) && other.position().subtract(position()).horizontalDistance() < radius)) {
			float near = 1.0f - (float) (other.position().subtract(position()).horizontalDistance() / radius);
			if (Metal.strike(this, owner, other, Mth.lerp(size, DAMAGE, DAMAGE_FULL) * Mth.lerp(Math.min(1.0f, 1.8f * near), EDGE_SHARE, 1.0f))) {
				Metal.push(other, position(), 0.6 + 0.4 * size, 0.45);
				if (isHot()) {
					other.igniteForSeconds(BURNING_SECONDS);
				}
			}
		}
		if (shakesGround(size)) {
			shock(owner, SHOCK_DAMAGE, radius);
		}
	}

	/** Runs through the ground, so whoever is in the air does not feel it. */
	private void shock(ServerPlayer owner, float damage, double from) {
		double radius = shockRadius(entityData.get(SIZE));
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position(), 2.0 * radius, 5.0, 2.0 * radius), other -> {
			double far = other.position().subtract(position()).horizontalDistance();
			return canHurt(owner, other) && far < radius && far >= from && other.onGround();
		})) {
			if (Metal.strike(this, owner, other, damage)) {
				Metal.push(other, position(), 0.5, 0.5);
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(20.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(HEIGHT, HIGHEST);
		builder.define(FACING, 0.0f);
		builder.define(DROPPED, 0);
		builder.define(HOT, false);
		builder.define(BROAD, false);
		builder.define(CLANGS, false);
	}
}
