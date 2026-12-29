package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Steel Ribbon. While the key is held, the band winds around its owner and gets longer. Let go early it darts straight ahead
 * and snaps back. Later it is swung once from the right to the left, through everybody.
 *
 * <p>Server and clients each work out from the ticks where it is.
 */
public class RibbonEntity extends MetalEntity {
	/** Grown less than this it only darts. */
	private static final float SWEEP = 0.12f;
	/** When it darts out, and when it is back. */
	private static final float DART_START = 1.0f;
	private static final float DART_OUT = 4.0f;
	private static final float DART_TURN = 5.5f;
	public static final int DART_TICKS = 10;
	/** The hand swings from here to there. The tip is late by LAG_TICKS. */
	private static final float SWING_START = 2.0f;
	private static final float SWING_END = 8.0f;
	private static final float LAG_TICKS = 2.0f;
	public static final int SWING_TICKS = 14;
	/** Snapback: the swing goes back the other way from here on. */
	private static final int BACK_TICK = 11;
	/** How far to each side it swings, in radians. */
	public static final float WIDEST = 1.9f;
	private static final float WAKE = 0.25f;
	private static final double THICKNESS = 0.8;

	private static final double DART_RANGE = 10.0;
	private static final double SWEEP_RANGE = 6.0;
	private static final double SWEEP_RANGE_FULL = 11.0;
	/** What Long Ribbon adds. */
	private static final double LONG_RANGE = 3.0;
	private static final float DART_DAMAGE = 4.5f;
	private static final float SWEEP_DAMAGE = 5.5f;
	private static final float SWEEP_DAMAGE_FULL = 13.0f;
	private static final float SHARP_SHARE = 1.3f;
	/** Of the second cut. */
	private static final float SNAPBACK_SHARE = 0.6f;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(RibbonEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> STRIKING = SynchedEntityData.defineId(RibbonEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> CUTS_TWICE = SynchedEntityData.defineId(RibbonEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(RibbonEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(RibbonEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(RibbonEntity.class, EntityDataSerializers.FLOAT);

	private int strikeTicks;
	private final Set<Integer> cut = new HashSet<>();

	public RibbonEntity(EntityType<? extends RibbonEntity> type, Level level) {
		super(type, level);
	}

	public RibbonEntity(LivingEntity owner) {
		super(ModEntities.RIBBON, owner);
		entityData.set(CUTS_TWICE, BendingManager.has(owner, Skill.SNAPBACK));
	}

	/** The one a player still holds back, or null. */
	@Nullable
	public static RibbonEntity of(Player player) {
		return player.level().getEntitiesOfClass(RibbonEntity.class, player.getBoundingBox().inflate(6.0),
				ribbon -> ribbon.owner() == player && !ribbon.isRemoved() && !ribbon.isStriking()).stream().findFirst().orElse(null);
	}

	public float size() {
		return entityData.get(SIZE);
	}

	public boolean isSweep() {
		return size() > SWEEP;
	}

	public boolean isStriking() {
		return entityData.get(STRIKING);
	}

	public boolean cutsTwice() {
		return entityData.get(CUTS_TWICE);
	}

	/** Ticks since it was let go. Each side counts for itself. */
	public int strikeTicks() {
		return strikeTicks;
	}

	public float length() {
		return entityData.get(LENGTH);
	}

	public Vec3 ahead() {
		return Vec3.directionFromRotation(entityData.get(PITCH), entityData.get(YAW));
	}

	public Vec3 right() {
		Vec3 flat = Vec3.directionFromRotation(0.0f, entityData.get(YAW));
		return new Vec3(-flat.z, 0.0, flat.x);
	}

	/** How far a dart has got, as a share of its length. */
	public static float dart(float ticks) {
		if (ticks < DART_TURN) {
			float out = Mth.clamp((ticks - DART_START) / (DART_OUT - DART_START), 0.0f, 1.0f);
			return 1.0f - (1.0f - out) * (1.0f - out);
		}
		float back = Mth.clamp((ticks - DART_TURN) / (DART_TICKS - DART_TURN), 0.0f, 1.0f);
		return 1.0f - back * back;
	}

	/** Where a swing points, at a share of its length: positive to the right of the aim, in radians. */
	public static float angle(float ticks, float share, boolean twice) {
		if (twice && ticks - LAG_TICKS * share > BACK_TICK) {
			return -swing(ticks - BACK_TICK + SWING_START, share);
		}
		return swing(ticks, share);
	}

	private static float swing(float ticks, float share) {
		float swept = Mth.clamp((ticks - LAG_TICKS * share - SWING_START) / (SWING_END - SWING_START), 0.0f, 1.0f);
		return WIDEST * (1.0f - 2.0f * swept * swept * (3.0f - 2.0f * swept));
	}

	/** How long a strike takes. */
	public int endTick() {
		return !isSweep() ? DART_TICKS : cutsTwice() ? BACK_TICK + SWING_TICKS - (int) SWING_START : SWING_TICKS;
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, size()));
	}

	public void letGo() {
		if (isStriking() || !(owner() instanceof ServerPlayer owner)) {
			return;
		}
		double range = (isSweep() ? Mth.lerp(size(), SWEEP_RANGE, SWEEP_RANGE_FULL) : DART_RANGE) + (BendingManager.has(owner, Skill.LONG_RIBBON) ? LONG_RANGE : 0.0);
		entityData.set(YAW, owner.getYRot());
		entityData.set(PITCH, owner.getXRot());
		if (!isSweep()) {
			Vec3 from = origin(owner);
			range = level().clip(new ClipContext(from, from.add(ahead().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation().distanceTo(from);
		}
		entityData.set(LENGTH, (float) range);
		entityData.set(STRIKING, true);
		(isSweep() ? BendingMotion.RIBBON_SWEEP : BendingMotion.RIBBON).play(owner);
		play(isSweep() ? ModSounds.RIBBON_SWEEP : ModSounds.RIBBON, 0.8f + 0.5f * size(), 1.1f - 0.3f * size());
	}

	public static Vec3 origin(LivingEntity owner) {
		return owner.getEyePosition().add(0.0, -0.35, 0.0);
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		if (isStriking()) {
			strikeTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			discard();
		} else if (!isStriking()) {
			if (tickCount > 1 && !BendingManager.isHolding(player, Abilities.STEEL_RIBBON)) {
				letGo();
			} else if (isSweep() && tickCount % 9 == 0) {
				play(ModSounds.RIBBON_WIND, 0.5f, 0.8f + 0.6f * size());
			}
		} else {
			strike(player);
			if (strikeTicks > endTick()) {
				discard();
			}
		}
	}

	private void strike(ServerPlayer owner) {
		boolean second = strikeTicks > (isSweep() ? BACK_TICK : DART_TURN);
		if (second && !cutsTwice()) {
			return;
		}
		if (second && (strikeTicks == BACK_TICK + 1 && isSweep() || strikeTicks == Mth.ceil(DART_TURN) && !isSweep())) {
			cut.clear();
		}
		float damage = (isSweep() ? Mth.lerp(size(), SWEEP_DAMAGE, SWEEP_DAMAGE_FULL) : DART_DAMAGE)
				* (BendingManager.has(owner, Skill.SHARP_EDGE) ? SHARP_SHARE : 1.0f) * (second ? SNAPBACK_SHARE : 1.0f);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(length() + 1.5),
				other -> !cut.contains(other.getId()) && canHurt(owner, other) && (isSweep() ? isSwept(owner, other, second) : isDarted(owner, other)) && owner.hasLineOfSight(other))) {
			cut.add(other.getId());
			if (Metal.strike(this, owner, other, damage)) {
				Vec3 way = isSweep() ? right().scale(second ? 1.0 : -1.0) : ahead();
				other.knockback(isSweep() ? 0.35 + 0.35 * size() : 0.3, -way.x, -way.z);
			}
			level().playSound(null, other.getX(), other.getY(), other.getZ(), ModSounds.RIBBON_CUT, SoundSource.PLAYERS, 0.9f, 0.95f + 0.2f * random.nextFloat());
		}
	}

	private boolean isDarted(LivingEntity owner, LivingEntity other) {
		Vec3 from = origin(owner);
		Vec3 end = from.add(ahead().scale(length() * dart(strikeTicks)));
		var box = other.getBoundingBox().inflate(0.55);
		return box.contains(from) || box.clip(from, end).isPresent();
	}

	private boolean isSwept(LivingEntity owner, LivingEntity other, boolean second) {
		Vec3 ahead = ahead();
		Vec3 right = right();
		Vec3 up = right.cross(ahead);
		Vec3 way = other.getBoundingBox().getCenter().subtract(origin(owner));
		double distance = Math.hypot(way.dot(ahead), way.dot(right));
		if (distance > length() + other.getBbWidth() / 2.0 || Math.abs(way.dot(up)) > THICKNESS + other.getBbHeight() / 2.0) {
			return false;
		}
		double beside = Math.atan2(way.dot(right), way.dot(ahead));
		float share = (float) Math.min(1.0, distance / length());
		float now = angle(strikeTicks, share, second);
		float before = angle(strikeTicks - 1, share, second);
		return Math.abs(beside) <= WIDEST && beside >= Math.min(now, before) - (second ? WAKE : 0.0f) && beside <= Math.max(now, before) + (second ? 0.0f : WAKE)
				&& Math.abs(now - before) > 0.001f;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(STRIKING, false);
		builder.define(CUTS_TWICE, false);
		builder.define(YAW, 0.0f);
		builder.define(PITCH, 0.0f);
		builder.define(LENGTH, 1.0f);
	}
}
