package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A Thunderbolt before it strikes. While the key is held it gathers around the turning hands of its owner. Then it
 * goes along the look, and leaps on from enemy to enemy.
 */
public class ThunderboltEntity extends FireEntity implements BentLightning {
	/** The arms have made half a turn. Before that it cannot leave. */
	private static final int READY_TICKS = 6;
	/** From when the key is let go until the fingers point ahead. */
	private static final int POINT_TICKS = 2;
	private static final double RANGE = 24.0;
	private static final double RANGE_FULL = 36.0;
	private static final int LEAPS = 2;
	private static final int LEAPS_FULL = 5;
	private static final float DAMAGE = 5.0f;
	private static final float DAMAGE_FULL = 15.0f;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(ThunderboltEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(ThunderboltEntity.class, EntityDataSerializers.BOOLEAN);

	private int pointTick = -1;

	public ThunderboltEntity(EntityType<? extends ThunderboltEntity> type, Level level) {
		super(type, level);
	}

	public ThunderboltEntity(LivingEntity owner) {
		super(ModEntities.THUNDERBOLT, owner);
		setPos(owner.position());
	}

	/** The one a player still gathers, or null. */
	@Nullable
	public static ThunderboltEntity of(Player player) {
		return player.level().getEntitiesOfClass(ThunderboltEntity.class, player.getBoundingBox().inflate(6.0),
				bolt -> bolt.owner() == player && !bolt.isRemoved()).stream().findFirst().orElse(null);
	}

	public float size() {
		return entityData.get(SIZE);
	}

	public boolean isHeld() {
		return entityData.get(HELD);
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
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			discard();
			return;
		}
		if (isHeld() && tickCount > READY_TICKS && !BendingManager.isHolding(player, Abilities.THUNDERBOLT)) {
			letGo();
		}
		if (pointTick < 0) {
			if (tickCount % 9 == 0) {
				play(ModSounds.LIGHTNING_CHARGE, 0.5f, 0.9f + 0.7f * size());
			}
		} else if (tickCount == pointTick) {
			BendingMotion.THUNDERBOLT_SHOOT.play(player);
		} else if (tickCount >= pointTick + POINT_TICKS) {
			strike(player);
			discard();
		}
	}

	private void strike(ServerPlayer owner) {
		float size = size();
		double range = Mth.lerp(size, RANGE, RANGE_FULL);
		Vec3 eye = owner.getEyePosition();
		Vec3 place = level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		BoltEntity.chain(owner, Targeting.aimedAt(owner, range), place, 0.15f + 0.85f * size, Mth.lerp(size, DAMAGE, DAMAGE_FULL), Mth.lerpInt(size, LEAPS, LEAPS_FULL));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(HELD, true);
	}
}
