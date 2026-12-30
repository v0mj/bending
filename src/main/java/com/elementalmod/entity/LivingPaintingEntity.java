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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Living Painting: everything around its owner turns into a picture painted with ink. Mountains spring up below enemies in it
 * until the same key, or time, draws one last stroke through the whole picture.
 */
public class LivingPaintingEntity extends InkEntity {
	public static final double RADIUS = 18.0;
	/** The picture spreads out for so long. */
	public static final int SPREAD_TICKS = 24;
	public static final int LIFE_TICKS = 280;
	/** From when the last stroke starts until it is through, and until the picture is gone. */
	public static final int STROKE_TICKS = 8;
	public static final int END_TICKS = 34;
	private static final int FIRST_PEAK = 20;
	private static final int PEAK_TICKS = 22;
	private static final int PEAK_TICKS_STEEP = 14;
	private static final float STROKE_DAMAGE = 12.0f;
	private static final double LEASH = 64.0;

	private static final EntityDataAccessor<Integer> END_START = SynchedEntityData.defineId(LivingPaintingEntity.class, EntityDataSerializers.INT);
	/** Which way the last stroke goes. */
	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(LivingPaintingEntity.class, EntityDataSerializers.FLOAT);

	/** How many mountains have come up below whom. */
	private final Map<Integer, Integer> peaks = new HashMap<>();

	public LivingPaintingEntity(EntityType<? extends LivingPaintingEntity> type, Level level) {
		super(type, level);
	}

	public LivingPaintingEntity(LivingEntity owner) {
		super(ModEntities.LIVING_PAINTING, owner, owner.position());
	}

	/** The picture of a player that is not finished yet, or null. */
	@Nullable
	public static LivingPaintingEntity of(Player player) {
		return player.level().getEntitiesOfClass(LivingPaintingEntity.class, player.getBoundingBox().inflate(LEASH),
				painting -> painting.owner() == player && !painting.isEnding() && !painting.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isEnding() {
		return entityData.get(END_START) > 0;
	}

	/** Ticks since the last stroke began, or a negative number. */
	public float endTicks(float partialTick) {
		return isEnding() ? tickCount - entityData.get(END_START) + partialTick : -1.0f;
	}

	public float facing() {
		return entityData.get(FACING);
	}

	/** Returns whether the picture was there already. */
	public boolean finish(ServerPlayer owner) {
		if (isEnding() || tickCount < SPREAD_TICKS) {
			return false;
		}
		entityData.set(FACING, owner.getYRot());
		entityData.set(END_START, tickCount);
		BendingManager.startCooldown(owner, Abilities.LIVING_PAINTING);
		BendingMotion.PAINTING_FINISH.play(owner);
		play(ModSounds.PAINTING_FINISH, 2.0f, 0.8f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (isEnding()) {
			float since = endTicks(0.0f);
			if (since == STROKE_TICKS && owner() instanceof ServerPlayer owner) {
				for (LivingEntity other : enemies(owner)) {
					if (Ink.strike(this, owner, other, STROKE_DAMAGE)) {
						Ink.push(other, position(), 0.4, 0.4);
					}
				}
				play(ModSounds.PAINTING_END, 1.6f, 1.0f);
			} else if (since > END_TICKS) {
				discard();
			}
			return;
		}
		if (isAbandoned(LEASH) || !(owner() instanceof ServerPlayer owner)) {
			if (owner() instanceof ServerPlayer player) {
				BendingManager.startCooldown(player, Abilities.LIVING_PAINTING);
			}
			discard();
			return;
		}
		if (tickCount >= LIFE_TICKS) {
			finish(owner);
			return;
		}
		int wait = BendingManager.has(owner, Skill.STEEP_PEAKS) ? PEAK_TICKS_STEEP : PEAK_TICKS;
		if (tickCount >= FIRST_PEAK && (tickCount - FIRST_PEAK) % wait == 0) {
			List<LivingEntity> enemies = enemies(owner);
			if (!enemies.isEmpty()) {
				// They take turns, so that luck spares nobody.
				LivingEntity victim = enemies.stream().min(Comparator.comparingInt((LivingEntity other) -> peaks.getOrDefault(other.getId(), 0)).thenComparingDouble(this::distanceToSqr)).orElseThrow();
				peaks.merge(victim.getId(), 1, Integer::sum);
				// A little ahead of where they are now, so that running does not help.
				Vec3 place = victim.position().add(victim.getDeltaMovement().multiply(3.0, 0.0, 3.0));
				level().addFreshEntity(new InkPeakEntity(owner, Ground.surface(victim, place, 1.0, 5.0)));
			}
		}
	}

	private List<LivingEntity> enemies(LivingEntity owner) {
		return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS, 10.0, RADIUS), other -> canHurt(owner, other)
				&& other.position().subtract(position()).horizontalDistance() < RADIUS && (!(other instanceof net.minecraft.world.entity.animal.Animal)));
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(RADIUS + 8.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(END_START, 0);
		builder.define(FACING, 0.0f);
	}
}
