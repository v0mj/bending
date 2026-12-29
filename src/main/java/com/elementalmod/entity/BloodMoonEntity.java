package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Blood;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Blood Moon. It rises above the player, and under it all blood is bent as under a full moon. It drinks from every enemy
 * below, drop by drop, and at the end it pours everything it drank into its owner.
 */
public class BloodMoonEntity extends BentEntity implements BentBlood {
	public static final int RISE_TICKS = 26;
	/** How long it pours. */
	public static final int POUR_TICKS = 34;
	/** From when the first drops arrive. */
	private static final int ARRIVE_TICKS = 10;
	private static final int LIFE_TICKS = 300;
	/** What Long Night adds. */
	private static final int LONG_NIGHT_TICKS = 120;
	private static final double HEIGHT = 8.5;
	private static final double LOWEST = 4.0;
	public static final double RADIUS = 12.0;
	/** How far away it still gives its strength to its owner. */
	private static final double SHINES = 28.0;
	private static final int DRINK_INTERVAL_TICKS = 20;
	private static final float DAMAGE = 1.0f;
	private static final int HEAL_INTERVAL_TICKS = 4;
	private static final float LEAST_HEALING = 2.0f;
	private static final float MOST_HEALING = 12.0f;
	/** What it gives for each drop it drank. */
	private static final float GIVES = 0.4f;
	/** When it is completely full. */
	private static final float FULL = 30.0f;

	private static final EntityDataAccessor<Float> DRUNK = SynchedEntityData.defineId(BloodMoonEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> POURING = SynchedEntityData.defineId(BloodMoonEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<CompoundTag> VICTIMS = SynchedEntityData.defineId(BloodMoonEntity.class, EntityDataSerializers.COMPOUND_TAG);

	/** Ticks since it began to pour. Each side counts for itself. */
	private int pourTicks;

	public BloodMoonEntity(EntityType<? extends BloodMoonEntity> type, Level level) {
		super(type, level);
	}

	public BloodMoonEntity(LivingEntity owner) {
		this(ModEntities.BLOOD_MOON, owner.level());
		setOwner(owner);
		Vec3 from = owner.getEyePosition();
		HitResult roof = level().clip(new ClipContext(from, from.add(0.0, HEIGHT + 2.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
		double high = roof.getType() == HitResult.Type.MISS ? HEIGHT : Math.max(LOWEST, roof.getLocation().y - from.y - 2.0);
		setPos(from.x, from.y + high, from.z);
	}

	@Nullable
	public static BloodMoonEntity of(LivingEntity bender) {
		return bender.level().getEntitiesOfClass(BloodMoonEntity.class, bender.getBoundingBox().inflate(SHINES),
				moon -> moon.owner() == bender && !moon.isRemoved()).stream().findFirst().orElse(null);
	}

	/** Whether a blood bender has a moon of their own above them. */
	public static boolean shinesOn(LivingEntity bender) {
		return of(bender) != null;
	}

	/** How full it is, 0 to 1. */
	public float fullness() {
		return Math.min(1.0f, entityData.get(DRUNK) / FULL);
	}

	public boolean isPouring() {
		return entityData.get(POURING);
	}

	public int pourTicks() {
		return pourTicks;
	}

	/** Whom it drinks from right now. */
	public List<LivingEntity> victims() {
		return IntStream.of(entityData.get(VICTIMS).getIntArray("Ids")).mapToObj(level()::getEntity)
				.filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).toList();
	}

	/** Gives back everything it drank. */
	public void pour() {
		if (isPouring() || tickCount < RISE_TICKS || !(owner() instanceof ServerPlayer owner)) {
			return;
		}
		entityData.set(POURING, true);
		entityData.set(VICTIMS, new CompoundTag());
		BendingManager.startCooldown(owner, Abilities.BLOOD_MOON);
		BendingMotion.BLOOD_MOON_POUR.play(owner);
		play(ModSounds.BLOOD_MOON_POUR, 1.6f, 1.0f);
	}

	@Override
	public void tick() {
		super.tick();
		if (isPouring()) {
			pourTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator() || pourTicks > POUR_TICKS || owner.distanceTo(this) > SHINES) {
			if (owner() instanceof ServerPlayer owner && !isPouring()) {
				BendingManager.startCooldown(owner, Abilities.BLOOD_MOON);
			}
			discard();
			return;
		}
		if (isPouring()) {
			if (pourTicks >= ARRIVE_TICKS && pourTicks % HEAL_INTERVAL_TICKS == 0) {
				float all = Math.clamp(entityData.get(DRUNK) * GIVES, LEAST_HEALING, MOST_HEALING);
				Blood.heal(owner, all * HEAL_INTERVAL_TICKS / (POUR_TICKS - ARRIVE_TICKS));
			}
			return;
		}
		if (tickCount >= RISE_TICKS && tickCount % DRINK_INTERVAL_TICKS == 0) {
			drink(owner);
		}
		if (tickCount >= LIFE_TICKS + (BendingManager.has(owner, Skill.LONG_NIGHT) ? LONG_NIGHT_TICKS : 0)) {
			pour();
		}
	}

	private void drink(ServerPlayer owner) {
		List<LivingEntity> below = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS, HEIGHT + 4.0, RADIUS), other -> canHurt(owner, other) && Blood.isIn(other)
				&& other.position().subtract(position()).horizontalDistance() < RADIUS && isAbove(other));
		CompoundTag ids = new CompoundTag();
		ids.putIntArray("Ids", below.stream().mapToInt(LivingEntity::getId).toArray());
		entityData.set(VICTIMS, ids);
		for (LivingEntity victim : below) {
			Vec3 before = victim.getDeltaMovement();
			if (Blood.strike(this, owner, victim, DAMAGE)) {
				// It draws, it does not push.
				victim.setDeltaMovement(before);
				entityData.set(DRUNK, entityData.get(DRUNK) + 1.0f);
			}
		}
		if (!below.isEmpty()) {
			play(ModSounds.BLOOD_MOON_DRINK, 1.0f, 0.7f + 0.3f * fullness());
		}
	}

	private boolean isAbove(LivingEntity other) {
		return level().clip(new ClipContext(position(), other.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(RADIUS);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DRUNK, 0.0f);
		builder.define(POURING, false);
		builder.define(VICTIMS, new CompoundTag());
	}
}
