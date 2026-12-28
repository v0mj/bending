package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Heat;
import com.elementalmod.bending.Soaked;
import com.elementalmod.ability.Abilities;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lightning. While the key is held it gathers around the turning hands of its owner. Then it strikes along
 * the look, and leaps on from enemy to enemy. Whoever is wet leads it better and further.
 */
public class LightningEntity extends FireEntity {
	/** The arms have made half a turn. Before that it cannot leave. */
	private static final int READY_TICKS = 6;
	/** From when the key is let go until the fingers point ahead. */
	private static final int POINT_TICKS = 2;
	/** How long the bolt is seen. */
	public static final int GLOW_TICKS = 11;
	private static final double RANGE = 24.0;
	private static final double RANGE_FULL = 36.0;
	private static final int LEAPS = 2;
	private static final int LEAPS_FULL = 6;
	private static final double LEAP = 6.5;
	private static final double LEAP_WET = 11.0;
	/** How close somebody has to be to a place that was struck, for the bolt to go on to them. */
	private static final double GROUND_LEAP = 3.5;
	private static final float DAMAGE = 6.0f;
	private static final float DAMAGE_FULL = 16.0f;
	private static final float WET_SHARE = 1.6f;
	/** What is left of the damage after each leap. */
	private static final float LEAP_SHARE = 0.8f;
	private static final float PLAYER_SHARE = 0.55f;
	private static final int NUMB_TICKS = 16;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(LightningEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(LightningEntity.class, EntityDataSerializers.BOOLEAN);
	/** All places the bolt has struck, in their order. Empty until it does. */
	private static final EntityDataAccessor<CompoundTag> PATH = SynchedEntityData.defineId(LightningEntity.class, EntityDataSerializers.COMPOUND_TAG);

	private int pointTick = -1;
	private int struckTick = -1;

	public LightningEntity(EntityType<? extends LightningEntity> type, Level level) {
		super(type, level);
	}

	public LightningEntity(LivingEntity owner) {
		super(ModEntities.LIGHTNING, owner);
		setPos(owner.position());
	}

	/** The lightning a player still gathers, or null. */
	@Nullable
	public static LightningEntity of(Player player) {
		return player.level().getEntitiesOfClass(LightningEntity.class, player.getBoundingBox().inflate(6.0),
				bolt -> bolt.owner() == player && bolt.path().isEmpty() && !bolt.isRemoved()).stream().findFirst().orElse(null);
	}

	public float size() {
		return entityData.get(SIZE);
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	public List<Vec3> path() {
		ListTag places = entityData.get(PATH).getList("Path", Tag.TAG_DOUBLE);
		List<Vec3> path = new ArrayList<>();
		for (int i = 0; i + 2 < places.size(); i += 3) {
			path.add(new Vec3(places.getDouble(i), places.getDouble(i + 1), places.getDouble(i + 2)));
		}
		return path;
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, size()));
	}

	public void letGo() {
		entityData.set(HELD, false);
		pointTick = Math.max(READY_TICKS, tickCount);
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		if (level().isClientSide) {
			return;
		}
		if (struckTick >= 0) {
			if (tickCount > struckTick + GLOW_TICKS) {
				discard();
			}
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			discard();
			return;
		}
		if (isHeld() && tickCount > READY_TICKS && !BendingManager.isHolding(player, Abilities.LIGHTNING)) {
			letGo();
		}
		if (pointTick < 0) {
			if (tickCount % 9 == 0) {
				play(ModSounds.LIGHTNING_CHARGE, 0.5f, 0.9f + 0.7f * size());
			}
		} else if (tickCount == pointTick) {
			BendingMotion.LIGHTNING_SHOOT.play(player);
		} else if (tickCount >= pointTick + POINT_TICKS) {
			strike(player);
		}
	}

	private void strike(ServerPlayer owner) {
		struckTick = tickCount;
		float size = size();
		double range = Mth.lerp(size, RANGE, RANGE_FULL);
		Vec3 eye = owner.getEyePosition();
		List<Vec3> path = new ArrayList<>();
		Set<LivingEntity> struck = new HashSet<>();
		LivingEntity target = Targeting.aimedAt(owner, range);
		Vec3 place;
		if (target == null) {
			place = level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
			path.add(place);
			target = next(owner, place, GROUND_LEAP, struck);
		}
		float damage = Mth.lerp(size, DAMAGE, DAMAGE_FULL);
		for (int leap = 0; target != null && leap <= Mth.lerpInt(size, LEAPS, LEAPS_FULL); leap++) {
			struck.add(target);
			place = target.getBoundingBox().getCenter();
			path.add(place);
			boolean wet = Soaked.isWet(target);
			Heat.strike(this, owner, target, damage * (wet ? WET_SHARE : 1.0f), PLAYER_SHARE, 3.0f);
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, NUMB_TICKS, 5, false, false), owner);
			damage *= LEAP_SHARE;
			target = next(owner, place, wet ? LEAP_WET : LEAP, struck);
		}
		ListTag places = new ListTag();
		for (Vec3 one : path) {
			places.add(DoubleTag.valueOf(one.x));
			places.add(DoubleTag.valueOf(one.y));
			places.add(DoubleTag.valueOf(one.z));
		}
		CompoundTag tag = new CompoundTag();
		tag.put("Path", places);
		entityData.set(PATH, tag);
		play(ModSounds.LIGHTNING_STRIKE, 1.2f + 0.6f * size, 1.5f - 0.35f * size);
		Vec3 first = path.getFirst();
		level().playSound(null, first.x, first.y, first.z, ModSounds.LIGHTNING_HIT, SoundSource.PLAYERS, 1.0f + 0.6f * size, 1.2f - 0.2f * size);
	}

	@Nullable
	private LivingEntity next(ServerPlayer owner, Vec3 from, double range, Set<LivingEntity> struck) {
		return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(from, 2.0 * range, 2.0 * range, 2.0 * range), other -> !struck.contains(other) && canHurt(owner, other)
				&& other.getBoundingBox().getCenter().distanceTo(from) < range && isOpen(from, other)).stream()
				.min(Comparator.comparingDouble(other -> other.getBoundingBox().getCenter().distanceToSqr(from))).orElse(null);
	}

	private boolean isOpen(Vec3 from, LivingEntity other) {
		return level().clip(new ClipContext(from.add(0.0, 0.2, 0.0), other.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType()
				== net.minecraft.world.phys.HitResult.Type.MISS;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(RANGE_FULL);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(HELD, true);
		builder.define(PATH, new CompoundTag());
	}
}
