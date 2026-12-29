package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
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
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * A pool of ink on the ground. The same key lets its owner sink into the ground where they stand and come out of the pool. The
 * place they left is the next pool, so that they can go back. Enemies get stuck in it.
 */
public class InkwellEntity extends InkEntity {
	public static final int OPEN_TICKS = 8;
	/** From when the owner starts to sink until they are gone. */
	public static final int SINK_TICKS = 7;
	public static final int CLOSE_TICKS = 12;
	public static final float RADIUS = 1.7f;
	private static final int STAND_TICKS = 700;
	private static final int STAND_TICKS_DEEP = 1200;
	private static final int JOURNEYS = 4;
	private static final double LEASH = 80.0;
	private static final double SPLASH_RADIUS = 3.6;
	private static final double SPLASH_RADIUS_DEEP = 4.8;
	private static final float SPLASH_DAMAGE = 7.0f;
	private static final float SPLASH_DAMAGE_DEEP = 10.0f;
	private static final float BLANK_PAGE_HEALING = 4.0f;

	/** Set while the owner sinks here. */
	private static final EntityDataAccessor<Boolean> SINKING = SynchedEntityData.defineId(InkwellEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> CLOSE_START = SynchedEntityData.defineId(InkwellEntity.class, EntityDataSerializers.INT);
	/** The age at which its owner came out of it, or 0. */
	private static final EntityDataAccessor<Integer> SPLASH_START = SynchedEntityData.defineId(InkwellEntity.class, EntityDataSerializers.INT);

	private int journeys;
	@Nullable
	private InkwellEntity exit;

	public InkwellEntity(EntityType<? extends InkwellEntity> type, Level level) {
		super(type, level);
	}

	public InkwellEntity(LivingEntity owner, Vec3 place) {
		super(ModEntities.INKWELL, owner, place);
	}

	/** The pool of a player that is open, or null. */
	@Nullable
	public static InkwellEntity of(Player player) {
		return player.level().getEntitiesOfClass(InkwellEntity.class, player.getBoundingBox().inflate(LEASH),
				well -> well.owner() == player && !well.isClosing() && !well.isRemoved()).stream().findFirst().orElse(null);
	}

	/** The pool somebody is sinking into right now, or null. */
	@Nullable
	public static InkwellEntity sinkingInto(LivingEntity entity) {
		return entity.level().getEntitiesOfClass(InkwellEntity.class, entity.getBoundingBox().inflate(1.5),
				well -> well.owner() == entity && well.isSinking()).stream().findFirst().orElse(null);
	}

	public boolean isSinking() {
		return entityData.get(SINKING);
	}

	public boolean isClosing() {
		return entityData.get(CLOSE_START) > 0;
	}

	/** Ticks since it began to close, or a negative number. */
	public float closeTicks(float partialTick) {
		return isClosing() ? tickCount - entityData.get(CLOSE_START) + partialTick : -1.0f;
	}

	/** Ticks since somebody shot out of it, or a negative number. */
	public float splashTicks(float partialTick) {
		int start = entityData.get(SPLASH_START);
		return start > 0 ? tickCount - start + partialTick : -1.0f;
	}

	/** The owner sinks where they stand, and comes out here. Returns whether that is possible now. */
	public boolean travel(ServerPlayer owner) {
		if (tickCount < OPEN_TICKS || isSinking() || isClosing()) {
			return false;
		}
		InkwellEntity here = new InkwellEntity(owner, Ground.surface(owner, owner.position(), 0.5, 4.0));
		here.exit = this;
		here.journeys = journeys + 1;
		here.entityData.set(SINKING, true);
		level().addFreshEntity(here);
		BendingMotion.INKWELL_DIVE.play(owner);
		here.play(ModSounds.INKWELL_SINK, 1.0f, 1.0f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (isClosing()) {
			if (closeTicks(0.0f) > CLOSE_TICKS + (entityData.get(SPLASH_START) > 0 ? 8 : 0)) {
				discard();
			}
			return;
		}
		LivingEntity owner = owner();
		if (isAbandoned(LEASH) || !(owner instanceof ServerPlayer player) || tickCount > (BendingManager.has(owner, Skill.DEEP_WELL) ? STAND_TICKS_DEEP : STAND_TICKS)) {
			end(owner);
			return;
		}
		if (isSinking()) {
			push(player, new Vec3(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0));
			if (tickCount >= SINK_TICKS) {
				entityData.set(SINKING, false);
				if (exit != null && !exit.isRemoved()) {
					exit.comeOut(player);
				}
				exit = null;
				if (journeys >= JOURNEYS) {
					end(player);
				}
			}
			return;
		}
		if (tickCount > OPEN_TICKS && tickCount % 5 == 0) {
			for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS, 0.6, RADIUS), other -> canHurt(player, other)
					&& other.position().subtract(position()).horizontalDistance() < RADIUS)) {
				other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 4, false, false), player);
				Ink.stain(player, other);
			}
		}
	}

	private void comeOut(ServerPlayer owner) {
		boolean deep = BendingManager.has(owner, Skill.DEEP_WELL);
		double radius = deep ? SPLASH_RADIUS_DEEP : SPLASH_RADIUS;
		owner.stopRiding();
		owner.teleportTo(getX(), getY() + 0.1, getZ());
		owner.resetFallDistance();
		push(owner, new Vec3(0.0, 0.62, 0.0));
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), other -> canHurt(owner, other) && other.distanceTo(this) < radius + 0.4)) {
			if (Ink.strike(this, owner, other, deep ? SPLASH_DAMAGE_DEEP : SPLASH_DAMAGE)) {
				Ink.push(other, position(), 0.75, 0.42);
			}
		}
		if (BendingManager.has(owner, Skill.BLANK_PAGE)) {
			owner.heal(BLANK_PAGE_HEALING);
			owner.clearFire();
			List.copyOf(owner.getActiveEffects()).stream().filter(effect -> effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
					.forEach(effect -> owner.removeEffect(effect.getEffect()));
		}
		Ink.spray((ServerLevel) level(), position().add(0.0, 0.5, 0.0), 40, 0.6, 0.3);
		play(ModSounds.INKWELL_RISE, 1.2f, 1.0f);
		BendingMotion.INKWELL_RISE.play(owner);
		entityData.set(SPLASH_START, tickCount);
		entityData.set(CLOSE_START, tickCount);
	}

	private void end(@Nullable LivingEntity owner) {
		entityData.set(CLOSE_START, tickCount);
		play(ModSounds.INK_FALL, 0.8f, 0.8f);
		if (owner instanceof ServerPlayer player) {
			BendingManager.startCooldown(player, Abilities.INKWELL);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(4.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SINKING, false);
		builder.define(CLOSE_START, 0);
		builder.define(SPLASH_START, 0);
	}
}
