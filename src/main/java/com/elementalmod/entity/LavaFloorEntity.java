package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Lava;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Floor Is Lava. The ground melts around a place, and whoever stands there sinks in, burns and hardly gets away. When it
 * hardens, everybody in it is stuck. Its owner can walk over it.
 */
public class LavaFloorEntity extends LavaEntity implements Holder {
	public static final int MELT_TICKS = 14;
	/** After the grip is over it breaks and is gone. */
	public static final int CRUMBLE_TICKS = 8;
	private static final int LIFE_TICKS = 140;
	private static final int HOLD_TICKS = 80;
	private static final int HOLD_TICKS_PLAYER = 44;
	private static final int SLOW_COOLING_TICKS = 40;
	/** How long the stone stays if nobody is in it. */
	private static final int EMPTY_TICKS = 26;
	private static final float RADIUS = 4.5f;
	private static final float WIDE_RADIUS = 6.2f;
	private static final int BURN_INTERVAL_TICKS = 10;
	private static final float DAMAGE = 2.0f;
	private static final float HARDEN_DAMAGE = 7.0f;
	private static final Vec3 STICKY = new Vec3(0.32, 0.45, 0.32);
	private static final double MAX_OWNER_DISTANCE = 48.0;

	private static final EntityDataAccessor<Float> RADIUS_DATA = SynchedEntityData.defineId(LavaFloorEntity.class, EntityDataSerializers.FLOAT);
	/** Its age when it hardened, or 0. */
	private static final EntityDataAccessor<Integer> HARDENED = SynchedEntityData.defineId(LavaFloorEntity.class, EntityDataSerializers.INT);
	/** Its age when the stone breaks, or 0. */
	private static final EntityDataAccessor<Integer> BREAKS = SynchedEntityData.defineId(LavaFloorEntity.class, EntityDataSerializers.INT);

	/** Whom the stone holds, where, and until which tick. */
	private final Map<LivingEntity, Stuck> stuck = new HashMap<>();

	private record Stuck(Vec3 place, int until) {
	}

	public LavaFloorEntity(EntityType<? extends LavaFloorEntity> type, Level level) {
		super(type, level);
	}

	public LavaFloorEntity(LivingEntity owner, Vec3 place) {
		super(ModEntities.LAVA_FLOOR, owner, place);
		entityData.set(RADIUS_DATA, BendingManager.has(owner, Skill.WIDE_POOL) ? WIDE_RADIUS : RADIUS);
	}

	/** The one of a player that is still liquid, or null. */
	@Nullable
	public static LavaFloorEntity of(Player player) {
		return player.level().getEntitiesOfClass(LavaFloorEntity.class, player.getBoundingBox().inflate(MAX_OWNER_DISTANCE),
				floor -> floor.owner() == player && !floor.isRemoved() && !floor.isHard()).stream().findFirst().orElse(null);
	}

	public float fullRadius() {
		return entityData.get(RADIUS_DATA);
	}

	/** It melts outward from the middle. */
	public float radius(float partialTick) {
		float share = Math.min(1.0f, (tickCount + partialTick) / MELT_TICKS);
		return fullRadius() * share * (2.0f - share);
	}

	public boolean isHard() {
		return entityData.get(HARDENED) != 0;
	}

	/** Ticks since it hardened, or a negative number. */
	public float hardTicks(float partialTick) {
		return isHard() ? tickCount - entityData.get(HARDENED) + partialTick : -1.0f;
	}

	/** Ticks since the stone broke, or a negative number. */
	public float brokenTicks(float partialTick) {
		int at = entityData.get(BREAKS);
		return at != 0 && tickCount >= at ? tickCount - at + partialTick : -1.0f;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return stuck.containsKey(target);
	}

	/** Whether somebody sinks into it or is stuck in it. Both sides know. */
	public boolean swallows(LivingEntity target) {
		LivingEntity owner = owner();
		return owner != null && brokenTicks(0.0f) < 0.0f && canHurt(owner, target) && Lava.covers(position(), radius(0.0f), target);
	}

	private List<LivingEntity> swallowed() {
		double wide = 2.0 * radius(0.0f) + 2.0;
		return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position(), wide, 5.0, wide), this::swallows);
	}

	/** Returns whether it had melted already. */
	public boolean harden() {
		if (isHard() || tickCount < MELT_TICKS || !(owner() instanceof ServerPlayer owner)) {
			return false;
		}
		entityData.set(HARDENED, tickCount);
		BendingManager.startCooldown(owner, Abilities.FLOOR_IS_LAVA);
		play(ModSounds.FLOOR_HARDEN, 1.5f, 0.9f);
		int longest = EMPTY_TICKS;
		for (LivingEntity other : swallowed()) {
			boolean holds = Targeting.canHold(owner, other);
			Lava.strike(this, owner, other, HARDEN_DAMAGE);
			if (holds && other.isAlive()) {
				int ticks = (other instanceof Player ? HOLD_TICKS_PLAYER : HOLD_TICKS) + (BendingManager.has(owner, Skill.SLOW_COOLING) ? SLOW_COOLING_TICKS : 0);
				stuck.put(other, new Stuck(other.position(), tickCount + ticks));
				longest = Math.max(longest, ticks);
			}
		}
		entityData.set(BREAKS, tickCount + longest);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (!isHard()) {
			// Players are slowed on their own computer, all others here.
			for (LivingEntity other : swallowed()) {
				if (other instanceof Player ? other.isControlledByLocalInstance() : !level().isClientSide) {
					other.makeStuckInBlock(Blocks.LAVA.defaultBlockState(), STICKY);
				}
			}
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.distanceTo(this) > MAX_OWNER_DISTANCE) {
			discard();
			return;
		}
		if (!isHard()) {
			if (tickCount % BURN_INTERVAL_TICKS == 0) {
				swallowed().forEach(other -> Lava.strike(this, owner, other, DAMAGE));
			}
			if (tickCount % 14 == 5) {
				play(ModSounds.FLOOR_BUBBLE, 1.0f, 0.9f);
			}
			if (tickCount > LIFE_TICKS) {
				harden();
			}
			return;
		}
		stuck.entrySet().removeIf(entry -> !entry.getKey().isAlive() || entry.getKey().isRemoved() || tickCount >= entry.getValue().until());
		stuck.forEach((other, where) -> {
			Vec3 way = where.place().subtract(other.position());
			push(other, new Vec3(way.x * 0.6, Mth.clamp(way.y * 0.6, -0.6, 0.2), way.z * 0.6));
			other.resetFallDistance();
			if (other instanceof Mob mob) {
				mob.getNavigation().stop();
			}
		});
		if (tickCount == entityData.get(BREAKS)) {
			play(ModSounds.FLOOR_CRACK, 1.3f, 0.9f);
		} else if (tickCount > entityData.get(BREAKS) + CRUMBLE_TICKS) {
			discard();
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(fullRadius() + 1.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(RADIUS_DATA, RADIUS);
		builder.define(HARDENED, 0);
		builder.define(BREAKS, 0);
	}
}
