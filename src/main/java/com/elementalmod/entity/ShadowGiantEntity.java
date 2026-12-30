package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Shadow;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** The own shadow of the player, as tall as a house. It stands behind them, and each press of the key is a blow of its fist. */
public class ShadowGiantEntity extends ShadowEntity {
	public static final int RISE_TICKS = 18;
	public static final int LEAVE_TICKS = 16;
	/** From the press of the key until the fist lands. */
	public static final int BLOW_TICKS = 4;
	/** How many times as tall as the player it is. */
	public static final float SIZE = 4.2f;
	private static final int TICKS = 300;
	private static final int BLOWS_LEFT = 7;
	private static final int MORE_BLOWS = 3;
	private static final int BLOW_INTERVAL_TICKS = 10;
	private static final double RANGE = 18.0;
	private static final double RADIUS = 3.2;
	private static final float DAMAGE = 10.0f;
	private static final float MORE_DAMAGE = 3.0f;
	private static final double BEHIND = 2.6;
	private static final EntityDataAccessor<Integer> BLOWS = SynchedEntityData.defineId(ShadowGiantEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Vector3f> GOAL = SynchedEntityData.defineId(ShadowGiantEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Boolean> LEAVING = SynchedEntityData.defineId(ShadowGiantEntity.class, EntityDataSerializers.BOOLEAN);
	private int left = BLOWS_LEFT;
	private int nextBlow = RISE_TICKS - 4;
	private int landsAt = -1;
	private int leaveTicks;
	private int sinceBlow = 100;

	public ShadowGiantEntity(EntityType<? extends ShadowGiantEntity> type, Level level) {
		super(type, level);
	}

	public ShadowGiantEntity(LivingEntity owner) {
		super(ModEntities.SHADOW_GIANT, owner, behind(owner));
		if (BendingManager.has(owner, Skill.BIG_FISTS)) {
			left += MORE_BLOWS;
		}
	}

	@Nullable
	public static ShadowGiantEntity of(Player player) {
		return player.level().getEntitiesOfClass(ShadowGiantEntity.class, player.getBoundingBox().inflate(24.0),
				giant -> giant.owner() == player && !giant.isLeaving() && !giant.isRemoved()).stream().findFirst().orElse(null);
	}

	private static Vec3 behind(LivingEntity owner) {
		return owner.position().subtract(Vec3.directionFromRotation(0.0f, owner.getYRot()).scale(BEHIND));
	}

	public boolean isLeaving() {
		return entityData.get(LEAVING);
	}

	public int leaveTicks() {
		return leaveTicks;
	}

	/** Ticks since the key was pressed for the last blow. */
	public int sinceBlow() {
		return sinceBlow;
	}

	/** Which fist strikes. */
	public boolean isRight() {
		return entityData.get(BLOWS) % 2 == 1;
	}

	/** Where the last blow goes. */
	public Vec3 goal() {
		return new Vec3(entityData.get(GOAL));
	}

	public void blow() {
		if (!(owner() instanceof ServerPlayer owner) || tickCount < nextBlow || left <= 0) {
			return;
		}
		nextBlow = tickCount + BLOW_INTERVAL_TICKS;
		landsAt = tickCount + BLOW_TICKS;
		left--;
		LivingEntity target = Targeting.aimedAt(owner, RANGE);
		entityData.set(GOAL, (target != null ? target.position() : Ground.lookedAt(owner, RANGE)).toVector3f());
		entityData.set(BLOWS, entityData.get(BLOWS) + 1);
		sinceBlow = 0;
		(isRight() ? BendingMotion.GIANT_RIGHT : BendingMotion.GIANT_LEFT).play(owner);
		play(ModSounds.GIANT_SWING, 1.2f, 0.7f);
	}

	private void land(ServerPlayer owner) {
		Vec3 place = goal();
		float damage = DAMAGE + (BendingManager.has(owner, Skill.BIG_FISTS) ? MORE_DAMAGE : 0.0f);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(place, 2.0 * RADIUS, 2.0 * RADIUS, 2.0 * RADIUS), other -> canHurt(owner, other))) {
			double away = Math.max(0.0, other.position().distanceTo(place) - other.getBbWidth() / 2.0);
			if (away < RADIUS && Shadow.strike(this, owner, other, damage * (float) (1.0 - 0.45 * away / RADIUS))) {
				Ink.push(other, place, 0.55, 0.42);
			}
		}
		ServerLevel server = (ServerLevel) level();
		Shadow.spray(server, place.add(0.0, 0.4, 0.0), 46, 0.9, 0.18);
		BlockState ground = Ground.under(level(), place.add(0.0, 0.2, 0.0));
		if (ground != null) {
			Ground.spray(server, ground, place, 40, 1.1, 0.5, 0.2);
		}
		level().playSound(null, place.x, place.y, place.z, ModSounds.GIANT_HIT, SoundSource.PLAYERS, 1.6f, 0.8f + 0.1f * random.nextFloat());
		if (left == 0) {
			leave(owner);
		}
	}

	private void leave(ServerPlayer owner) {
		if (!isLeaving()) {
			entityData.set(LEAVING, true);
			play(ModSounds.GIANT_END, 1.3f, 0.8f);
			BendingManager.startCooldown(owner, Abilities.SHADOW_GIANT);
		}
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (BLOWS.equals(key) && level().isClientSide) {
			sinceBlow = 0;
		}
	}

	@Override
	public void tick() {
		super.tick();
		sinceBlow++;
		if (isLeaving()) {
			leaveTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator() || leaveTicks > LEAVE_TICKS || owner.distanceTo(this) > 24.0) {
			if (owner() instanceof ServerPlayer owner) {
				leave(owner);
			}
			discard();
			return;
		}
		setPos(position().lerp(behind(owner), 0.22));
		if (tickCount == landsAt) {
			land(owner);
		}
		if (tickCount >= TICKS) {
			leave(owner);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(20.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(BLOWS, 0);
		builder.define(GOAL, new Vector3f());
		builder.define(LEAVING, false);
	}
}
