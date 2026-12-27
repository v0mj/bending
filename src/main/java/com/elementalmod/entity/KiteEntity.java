package com.elementalmod.entity;

import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Flies somebody like a kite: they hang high up on a string of wind and swing wherever the owner looks.
 * The owner can yank the string to slam them down. Otherwise it gives way after a while and they fall.
 */
public class KiteEntity extends WindEntity implements Holder {
	private static final int HOLD_TICKS = 84;
	private static final int HOLD_TICKS_PLAYER = 50;
	private static final int RISE_TICKS = 12;
	/** Before this the string is not tight yet and cannot be yanked. */
	private static final int TIGHT_TICKS = 8;
	private static final int YANK_TICKS = 16;
	private static final double HEIGHT = 5.5;
	private static final double DISTANCE = 6.5;
	private static final double MAX_OWNER_DISTANCE = 30.0;
	private static final double FOLLOW_SPEED = 0.6;
	/** Blocks per tick when the string snaps tight, and how much faster it gets every tick. */
	private static final double YANK_SPEED = 0.5;
	private static final double YANK_ACCELERATION = 0.35;
	/** Clients see the target about this much later, so the blow waits until it has landed there too. */
	private static final int IMPACT_DELAY = 5;
	private static final float LIFT_DAMAGE = 1.0f;
	private static final float SLAM_DAMAGE = 8.0f;
	private static final float SLAM_DAMAGE_PLAYER = 5.0f;

	private static final EntityDataAccessor<Integer> TARGET =
			SynchedEntityData.defineId(KiteEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> YANKED =
			SynchedEntityData.defineId(KiteEntity.class, EntityDataSerializers.BOOLEAN);

	private int yankTicks;
	private int landedTicks;

	public KiteEntity(EntityType<? extends KiteEntity> type, Level level) {
		super(type, level);
	}

	public KiteEntity(Level level, LivingEntity owner, LivingEntity target) {
		this(ModEntities.KITE, level);
		setOwner(owner);
		setPos(target.position());
		entityData.set(TARGET, target.getId());
	}

	/** The kite a player is flying, or null. */
	@Nullable
	public static KiteEntity of(Player player) {
		return player.level().getEntitiesOfClass(KiteEntity.class, player.getBoundingBox().inflate(MAX_OWNER_DISTANCE + 4.0),
				kite -> kite.owner() == player && !kite.isRemoved()).stream().findFirst().orElse(null);
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	public boolean isYanked() {
		return entityData.get(YANKED);
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return target() == target;
	}

	/** Slams the target down. Returns false while the string is not tight yet. */
	public boolean yank() {
		if (tickCount < TIGHT_TICKS || isYanked()) {
			return false;
		}
		entityData.set(YANKED, true);
		play(ModSounds.KITE_YANK, 1.0f, 1.2f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		LivingEntity target = target();
		if (owner == null || !owner.isAlive() || target == null || !target.isAlive() || target.isSpectator()
				|| target.level() != level() || owner.distanceTo(target) > MAX_OWNER_DISTANCE
				|| !isYanked() && tickCount >= (target instanceof Player ? HOLD_TICKS_PLAYER : HOLD_TICKS)) {
			discard();
			return;
		}
		if (tickCount == 1) {
			target.stopRiding();
			target.hurt(damageSources().thrown(this, owner), LIFT_DAMAGE);
		}
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
		if (isYanked()) {
			slam(owner, target);
		} else {
			carry(owner, target);
		}
		setPos(target.position());
	}

	private void carry(LivingEntity owner, LivingEntity target) {
		double risen = Math.min(1.0, tickCount / (double) RISE_TICKS);
		Vec3 ahead = Vec3.directionFromRotation(0.0f, owner.getYRot());
		Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
		// A lying eight, like a kite in a steady wind.
		Vec3 place = owner.position().add(ahead.scale(DISTANCE)).add(side.scale(1.4 * Math.sin(tickCount * 0.11)))
				.add(0.0, HEIGHT * risen + 0.6 * Math.sin(tickCount * 0.22), 0.0);
		Vec3 way = place.subtract(target.position());
		push(target, way.normalize().scale(Math.min(FOLLOW_SPEED, way.length() * 0.25)));
		target.resetFallDistance();
	}

	private void slam(LivingEntity owner, LivingEntity target) {
		boolean landed = target.onGround() || target.isInWater();
		// The slam has its own damage.
		target.resetFallDistance();
		if (landedTicks == 0 && (yankTicks++ == 0 || !landed && yankTicks <= YANK_TICKS)) {
			push(target, new Vec3(target.getDeltaMovement().x * 0.5, -YANK_SPEED - YANK_ACCELERATION * yankTicks, target.getDeltaMovement().z * 0.5));
			return;
		}
		push(target, new Vec3(0.0, -0.1, 0.0));
		if (landedTicks++ >= IMPACT_DELAY) {
			if (landed) {
				target.hurt(damageSources().thrown(this, owner), target instanceof Player ? SLAM_DAMAGE_PLAYER : SLAM_DAMAGE);
				play(ModSounds.KITE_LAND, 1.0f, 0.8f);
			}
			discard();
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(YANKED, false);
	}
}
