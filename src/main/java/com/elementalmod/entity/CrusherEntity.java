package com.elementalmod.entity;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Crusher. Plates of steel fold shut around somebody. While the key is held they squeeze, again and again. When it is let go
 * they burst open, and whoever stands close is hit by them.
 */
public class CrusherEntity extends MetalEntity implements Holder {
	/** The plates meet. */
	public static final int SHUT_TICK = 7;
	private static final int FIRST_SQUEEZE = 14;
	public static final int SQUEEZE_TICKS = 10;
	private static final int LONGEST = 74;
	private static final int LONGEST_PLAYER = 34;
	/** What Vice adds. */
	private static final int VICE_TICKS = 30;
	private static final int VICE_TICKS_PLAYER = 10;
	private static final double LIFT = 0.35;
	private static final double MAX_OWNER_DISTANCE = 32.0;
	private static final float SQUEEZE_DAMAGE = 2.0f;
	private static final float HEAVY_DAMAGE = 3.2f;
	private static final float BURST_DAMAGE = 4.0f;
	/** For each time it has squeezed. */
	private static final float BURST_DAMAGE_MORE = 0.8f;
	private static final double BURST_RADIUS = 4.5;
	private static final double RAZOR_RADIUS = 7.0;
	private static final float PLATE_DAMAGE = 5.0f;
	private static final float RAZOR_DAMAGE = 7.5f;
	/** It stays this much longer, so that the clients see it burst. */
	private static final int FADE_TICKS = 4;

	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(CrusherEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SQUEEZES = SynchedEntityData.defineId(CrusherEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(CrusherEntity.class, EntityDataSerializers.BOOLEAN);

	private boolean letGo;
	private int burstAt = -1;
	private Vec3 place = Vec3.ZERO;

	public CrusherEntity(EntityType<? extends CrusherEntity> type, Level level) {
		super(type, level);
	}

	public CrusherEntity(LivingEntity owner, LivingEntity target) {
		super(ModEntities.CRUSHER, owner);
		place = target.position();
		setPos(place);
		entityData.set(TARGET, target.getId());
	}

	/** The one a player still holds shut, or null. */
	@Nullable
	public static CrusherEntity of(Player player) {
		return player.level().getEntitiesOfClass(CrusherEntity.class, player.getBoundingBox().inflate(MAX_OWNER_DISTANCE + 4.0),
				crusher -> crusher.owner() == player && !crusher.isRemoved() && !crusher.hasBurst()).stream().findFirst().orElse(null);
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	/** How often it has squeezed. */
	public int squeezes() {
		return entityData.get(SQUEEZES);
	}

	public boolean hasBurst() {
		return entityData.get(BURST);
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return !hasBurst() && target() == target;
	}

	public void letGo() {
		letGo = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (burstAt >= 0) {
			if (tickCount > burstAt + FADE_TICKS) {
				discard();
			}
			return;
		}
		LivingEntity target = target();
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || target == null || target.isSpectator() || owner.distanceTo(target) > MAX_OWNER_DISTANCE) {
			discard();
			return;
		}
		if (!target.isAlive()) {
			burst(owner, target);
			return;
		}
		hold(target);
		boolean isPlayer = target instanceof Player;
		int longest = isPlayer ? LONGEST_PLAYER : LONGEST;
		if (BendingManager.has(owner, Skill.VICE)) {
			longest += isPlayer ? VICE_TICKS_PLAYER : VICE_TICKS;
		}
		if (tickCount == SHUT_TICK) {
			play(ModSounds.CRUSHER_SHUT, 1.2f, 1.0f);
		}
		if (tickCount >= FIRST_SQUEEZE && (tickCount - FIRST_SQUEEZE) % SQUEEZE_TICKS == 0) {
			entityData.set(SQUEEZES, squeezes() + 1);
			play(ModSounds.CRUSHER_SQUEEZE, 1.0f, 0.8f + 0.06f * squeezes());
			Metal.strike(this, owner, target, BendingManager.has(owner, Skill.HEAVY_PLATES) ? HEAVY_DAMAGE : SQUEEZE_DAMAGE);
			// The force of the blow must not throw them out of the hold.
			push(target, Vec3.ZERO);
		}
		// Even a tap closes and squeezes once.
		if (tickCount > FIRST_SQUEEZE && letGo || tickCount >= longest) {
			burst(owner, target);
		}
	}

	private void hold(LivingEntity target) {
		if (tickCount == 1) {
			target.stopRiding();
		}
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
		target.resetFallDistance();
		Vec3 way = place.add(0.0, LIFT * Math.min(1.0, tickCount / 8.0), 0.0).subtract(target.position());
		push(target, way.length() > 0.5 ? way.normalize().scale(0.5) : way.scale(0.6));
		setPos(target.position());
	}

	private void burst(ServerPlayer owner, LivingEntity target) {
		burstAt = tickCount;
		entityData.set(BURST, true);
		BendingMotion.CRUSHER_BURST.play(owner);
		play(ModSounds.CRUSHER_BURST, 1.3f, 1.0f);
		if (target.isAlive()) {
			Metal.strike(this, owner, target, BURST_DAMAGE + BURST_DAMAGE_MORE * squeezes());
		}
		boolean razor = BendingManager.has(owner, Skill.RAZOR_PLATES);
		double radius = razor ? RAZOR_RADIUS : BURST_RADIUS;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(radius),
				other -> other != target && canHurt(owner, other) && other.distanceTo(target) < radius && target.hasLineOfSight(other))) {
			if (Metal.strike(this, owner, other, razor ? RAZOR_DAMAGE : PLATE_DAMAGE)) {
				Metal.push(other, target.position(), 0.8, 0.3);
			}
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(SQUEEZES, 0);
		builder.define(BURST, false);
	}
}
