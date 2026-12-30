package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A bubble in which everything but its owner has a quarter of its speed. The same key sends the shots in it back. */
public class SlowZoneEntity extends TimeEntity {
	public static final int GROW_TICKS = 6;
	private static final double RADIUS = 4.5;
	private static final double RADIUS_WIDE = 6.5;
	private static final int TICKS = 160;
	private static final int TICKS_WIDE = 220;
	private static final double RETURN_SPEED = 1.9;
	/** No shot comes closer to the owner than this. */
	private static final double SAFE = 1.9;
	private static final EntityDataAccessor<Boolean> WIDE = SynchedEntityData.defineId(SlowZoneEntity.class, EntityDataSerializers.BOOLEAN);

	public SlowZoneEntity(EntityType<? extends SlowZoneEntity> type, Level level) {
		super(type, level);
	}

	public SlowZoneEntity(LivingEntity owner) {
		super(ModEntities.SLOW_ZONE, owner, owner.position().add(0.0, 1.0, 0.0));
		entityData.set(WIDE, BendingManager.has(owner, Skill.WIDE_ZONE));
	}

	public double radius() {
		return entityData.get(WIDE) ? RADIUS_WIDE : RADIUS;
	}

	public int ticks() {
		return entityData.get(WIDE) ? TICKS_WIDE : TICKS;
	}

	private boolean isIn(Entity other) {
		return other.getBoundingBox().getCenter().distanceTo(position()) < radius() + other.getBbWidth() / 2.0;
	}

	private boolean isForeign(LivingEntity owner, Projectile shot) {
		return shot.getOwner() != owner && !(shot instanceof FishingHook) && !(shot.getOwner() != null && owner.isAlliedTo(shot.getOwner()));
	}

	/** Sends every shot in it where the owner looks, and bursts. */
	public void sendBack(ServerPlayer owner) {
		Vec3 eye = owner.getEyePosition();
		Vec3 goal = eye.add(owner.getLookAngle().scale(30.0));
		for (Projectile shot : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(radius() + 1.0), shot -> isForeign(owner, shot) && isIn(shot))) {
			shot.setOwner(owner);
			shot.setDeltaMovement(goal.subtract(shot.position()).normalize().scale(Math.max(RETURN_SPEED, shot.getDeltaMovement().length())));
			shot.hasImpulse = true;
		}
		BendingMotion.SLOW_ZONE_END.play(owner);
		end();
	}

	private void end() {
		play(ModSounds.ZONE_END, 1.0f, 1.0f);
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.SLOW_ZONE);
		}
		discard();
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (!level().isClientSide && (isAbandoned(40.0) || tickCount > ticks())) {
			if (owner != null) {
				// What hangs in the air has lost its force.
				level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(radius() + 1.0), shot -> isForeign(owner, shot) && isIn(shot)).forEach(shot -> shot.setDeltaMovement(Vec3.ZERO));
			}
			end();
			return;
		}
		if (owner == null || tickCount < GROW_TICKS / 2) {
			return;
		}
		for (Entity other : level().getEntities(this, getBoundingBox().inflate(radius() + 1.0), this::isIn)) {
			if (other instanceof Player player) {
				if (!level().isClientSide && canHurt(owner, player)) {
					player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 3, false, false), owner);
				}
			} else if (other instanceof Projectile shot && isForeign(owner, shot) && owner.getBoundingBox().inflate(SAFE).contains(shot.position())) {
				Stoppable.stop(other);
			} else if (other instanceof Projectile shot ? isForeign(owner, shot) : other instanceof LivingEntity living ? canHurt(owner, living) : other instanceof FallingBlockEntity || other instanceof PrimedTnt) {
				Stoppable.slow(other);
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(8.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(WIDE, false);
	}
}
