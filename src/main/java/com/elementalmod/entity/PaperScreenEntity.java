package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A folding screen of paper that stands before its owner. What others shoot sinks into it and stays there as a drawing. The
 * same key lets the drawings fly back, and the screen folds up.
 */
public class PaperScreenEntity extends InkEntity {
	public static final int OPEN_TICKS = 6;
	public static final int FOLD_TICKS = 8;
	public static final double SPACING = 1.1;
	public static final double HEIGHT = 2.6;
	/** How far every other fold stands back. */
	public static final double FOLD = 0.34;
	private static final int PANELS = 5;
	private static final int PANELS_STRONG = 7;
	private static final double AWAY = 2.1;
	private static final double HALF_THICKNESS = 0.45;
	private static final int STAND_TICKS = 180;
	private static final int STAND_TICKS_STRONG = 300;
	public static final int MOST_CAUGHT = 10;
	/** So many fly back even if nothing was caught. */
	private static final int LEAST_THROWN = 2;
	private static final double LEASH = 32.0;
	private static final double PROJECTILE_SEARCH = 4.0;
	private static final double SLOWEST_SHOT = 0.3;

	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(PaperScreenEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(PaperScreenEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CAUGHT = SynchedEntityData.defineId(PaperScreenEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> FOLDING = SynchedEntityData.defineId(PaperScreenEntity.class, EntityDataSerializers.BOOLEAN);

	private int standTicks = STAND_TICKS;
	private int foldTicks;

	public PaperScreenEntity(EntityType<? extends PaperScreenEntity> type, Level level) {
		super(type, level);
	}

	public PaperScreenEntity(LivingEntity owner) {
		super(ModEntities.PAPER_SCREEN, owner, owner.position().add(Vec3.directionFromRotation(0.0f, owner.getYRot()).scale(AWAY)));
		setPos(Ground.surface(owner, position(), 1.2, 3.0));
		boolean strong = BendingManager.has(owner, Skill.STRONG_PAPER);
		entityData.set(FACING, owner.getYRot());
		entityData.set(COUNT, strong ? PANELS_STRONG : PANELS);
		standTicks = strong ? STAND_TICKS_STRONG : STAND_TICKS;
	}

	/** The screen of a player that still stands, or null. */
	@Nullable
	public static PaperScreenEntity of(Player player) {
		return player.level().getEntitiesOfClass(PaperScreenEntity.class, player.getBoundingBox().inflate(LEASH),
				screen -> screen.owner() == player && !screen.isFolding() && !screen.isRemoved()).stream().findFirst().orElse(null);
	}

	public int count() {
		return entityData.get(COUNT);
	}

	/** How many drawings are on it. */
	public int caught() {
		return entityData.get(CAUGHT);
	}

	public boolean isFolding() {
		return entityData.get(FOLDING);
	}

	public int foldTicks() {
		return foldTicks;
	}

	public Vec3 ahead() {
		return Vec3.directionFromRotation(0.0f, entityData.get(FACING));
	}

	/** Where a fold stands on the ground. There is one more of them than panels. It opens from the middle, 0 to 1. */
	public Vec3 fold(int index, double open) {
		Vec3 ahead = ahead();
		double side = (index - count() / 2.0) * SPACING * open;
		double back = index % 2 == 0 ? 0.0 : FOLD + 0.35 * (1.0 - open);
		return position().add(new Vec3(-ahead.z, 0.0, ahead.x).scale(side)).subtract(ahead.scale(back + 0.035 * side * side));
	}

	/** Sends what it caught where the owner looks. */
	public void throwBack(ServerPlayer owner) {
		int shots = LEAST_THROWN + caught();
		for (int i = 0; i < shots; i++) {
			Vec3 place = fold(i * 2 % (count() + 1), 1.0).lerp(fold(i * 2 % count() + 1, 1.0), 0.5).add(0.0, 0.8 + 1.2 * random.nextDouble(), 0.0);
			level().addFreshEntity(new InkShotEntity(owner, place));
		}
		BendingMotion.PAPER_SCREEN_THROW.play(owner);
		play(ModSounds.SCREEN_THROW, 1.2f, 1.0f);
		fold(owner);
	}

	private void fold(@Nullable LivingEntity owner) {
		entityData.set(FOLDING, true);
		if (owner instanceof ServerPlayer player) {
			BendingManager.startCooldown(player, Abilities.PAPER_SCREEN);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (isFolding()) {
			foldTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		if (isFolding()) {
			if (foldTicks > FOLD_TICKS) {
				discard();
			}
			return;
		}
		LivingEntity owner = owner();
		if (isAbandoned(LEASH) || tickCount > standTicks) {
			play(ModSounds.SCREEN_FOLD, 0.9f, 1.0f);
			fold(owner);
			return;
		}
		catchShots(owner);
		Vec3 ahead = ahead();
		double half = count() * SPACING / 2.0;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(half + 1.0, HEIGHT, half + 1.0), other -> canHurt(owner, other))) {
			Vec3 way = other.position().subtract(position());
			double away = way.dot(ahead);
			if (Math.abs(away) < HALF_THICKNESS + other.getBbWidth() / 2.0 && Math.abs(way.x * -ahead.z + way.z * ahead.x) < half && way.y > -1.5 && way.y < HEIGHT && !Targeting.isHeld(other)) {
				push(other, ahead.scale(away < 0.0 ? -0.24 : 0.24).add(0.0, other.getDeltaMovement().y, 0.0));
			}
		}
	}

	private void catchShots(LivingEntity owner) {
		double reach = count() * SPACING / 2.0 + PROJECTILE_SEARCH;
		for (Projectile shot : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(reach), shot -> isForeign(owner, shot))) {
			Vec3 place = meets(shot);
			if (place == null) {
				continue;
			}
			Ink.spray((ServerLevel) level(), place, 6, 0.1, 0.05);
			level().playSound(null, place.x, place.y, place.z, ModSounds.SCREEN_CATCH, SoundSource.PLAYERS, 0.9f, 0.9f + 0.3f * random.nextFloat());
			entityData.set(CAUGHT, Math.min(MOST_CAUGHT, caught() + 1));
			if (shot instanceof ThrownTrident) {
				// Nobody should lose one of those. It drops to the ground instead.
				shot.setPos(place);
				shot.setDeltaMovement(shot.getDeltaMovement().scale(-0.05));
				shot.hasImpulse = true;
			} else {
				shot.discard();
			}
		}
	}

	private static boolean isForeign(LivingEntity owner, Projectile shot) {
		Entity shooter = shot.getOwner();
		return !shot.isRemoved() && !shot.isPassenger() && shooter != owner && !(shooter != null && owner.isAlliedTo(shooter))
				&& !(shot instanceof FishingHook) && !(shot instanceof AbstractArrow arrow && arrow.isNoPhysics())
				&& !(shot.tickCount > 1 && shot.position().distanceToSqr(shot.xo, shot.yo, shot.zo) < 1.0e-6);
	}

	/** Where a shot meets the paper in the coming tick, or null. */
	@Nullable
	private Vec3 meets(Projectile shot) {
		Vec3 way = shot.getDeltaMovement();
		if (way.length() < SLOWEST_SHOT) {
			return null;
		}
		Vec3 ahead = ahead();
		int steps = Mth.ceil(way.length() * 3.0);
		for (int step = 0; step <= steps; step++) {
			Vec3 place = shot.position().add(way.scale(step / (double) steps));
			Vec3 out = place.subtract(position());
			if (Math.abs(out.dot(ahead)) < HALF_THICKNESS + 0.15 && Math.abs(out.x * -ahead.z + out.z * ahead.x) < count() * SPACING / 2.0 + 0.1
					&& out.y > -0.5 && out.y < HEIGHT + 0.2) {
				return place;
			}
		}
		return null;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(5.0, 3.0, 5.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FACING, 0.0f);
		builder.define(COUNT, PANELS);
		builder.define(CAUGHT, 0);
		builder.define(FOLDING, false);
	}
}
