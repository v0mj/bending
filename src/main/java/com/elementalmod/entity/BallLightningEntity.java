package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Lightning;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Ball Lightning. It drifts ahead, goes for whoever comes close and keeps zapping everybody around it. The same key
 * lets it burst.
 */
public class BallLightningEntity extends FireEntity implements BentLightning {
	private static final int LIFE_TICKS = 160;
	/** What Long Glow adds. */
	private static final int LONG_GLOW_TICKS = 60;
	private static final double SPEED = 0.2;
	private static final double SEARCH_RADIUS = 11.0;
	/** It keeps this far from whoever it goes for. */
	private static final double KEEP_AWAY = 1.6;
	private static final int ZAP_INTERVAL_TICKS = 10;
	private static final int ZAPS = 3;
	private static final double ZAP_RADIUS = 4.5;
	/** What Wide Field adds. */
	private static final double WIDE_FIELD = 1.5;
	private static final float ZAP_DAMAGE = 2.0f;
	private static final double BURST_RADIUS = 4.0;
	private static final float BURST_DAMAGE = 8.0f;
	private static final double MAX_OWNER_DISTANCE = 48.0;

	private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(BallLightningEntity.class, EntityDataSerializers.BOOLEAN);

	private Vec3 way = Vec3.ZERO;
	private Vec3 speed = Vec3.ZERO;

	public BallLightningEntity(EntityType<? extends BallLightningEntity> type, Level level) {
		super(type, level);
	}

	public BallLightningEntity(LivingEntity owner) {
		super(ModEntities.BALL_LIGHTNING, owner);
		way = owner.getLookAngle();
		speed = way.scale(2.5 * SPEED);
		setPos(owner.getEyePosition().add(way.scale(0.9)).add(0.0, -0.3, 0.0));
	}

	@Nullable
	public static BallLightningEntity of(Player player) {
		return player.level().getEntitiesOfClass(BallLightningEntity.class, player.getBoundingBox().inflate(MAX_OWNER_DISTANCE),
				ball -> ball.owner() == player && !ball.isRemoved()).stream().findFirst().orElse(null);
	}

	/** Whether it bursts instead of fading. */
	public boolean isBursting() {
		return entityData.get(BURST);
	}

	/** Lets all of it out at once. */
	public void burst() {
		if (!(owner() instanceof ServerPlayer owner) || isBursting()) {
			return;
		}
		entityData.set(BURST, true);
		for (LivingEntity other : around(owner, BURST_RADIUS)) {
			Lightning.strike(this, owner, other, BURST_DAMAGE);
			Vec3 out = other.position().subtract(position());
			other.knockback(0.8, -out.x, -out.z);
		}
		play(ModSounds.BALL_BURST, 1.4f, 1.1f);
		// One more tick, so that the clients still learn that it burst.
		end(owner);
	}

	private void end(ServerPlayer owner) {
		BendingManager.startCooldown(owner, Abilities.BALL_LIGHTNING);
	}

	private List<LivingEntity> around(LivingEntity owner, double radius) {
		return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), other -> canHurt(owner, other)
						&& other.getBoundingBox().getCenter().distanceTo(position()) < radius && isInSight(other)).stream()
				.sorted(Comparator.comparingDouble(other -> other.distanceToSqr(this))).toList();
	}

	private boolean isInSight(LivingEntity other) {
		return level().clip(new ClipContext(position(), other.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.distanceTo(this) > MAX_OWNER_DISTANCE || isBursting()) {
			discard();
			return;
		}
		if (tickCount > LIFE_TICKS + (BendingManager.has(owner, Skill.LONG_GLOW) ? LONG_GLOW_TICKS : 0)) {
			end(owner);
			discard();
			return;
		}
		drift(owner);
		if (tickCount % ZAP_INTERVAL_TICKS == 0) {
			zap(owner);
		}
	}

	private void drift(ServerPlayer owner) {
		LivingEntity prey = around(owner, SEARCH_RADIUS).stream().findFirst().orElse(null);
		Vec3 wanted = way.scale(SPEED);
		if (prey != null) {
			Vec3 to = prey.getBoundingBox().getCenter().subtract(position());
			wanted = to.length() < KEEP_AWAY ? Vec3.ZERO : to.normalize().scale(SPEED);
		}
		speed = speed.lerp(wanted, 0.15);
		Vec3 next = position().add(speed);
		// It stops before walls and stays off the ground.
		Vec3 ahead = next.add(speed.normalize().scale(0.6));
		if (level().clip(new ClipContext(position(), ahead, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
			setPos(next);
		} else {
			speed = Vec3.ZERO;
			way = way.multiply(1.0, 0.0, 1.0);
		}
		if (level().clip(new ClipContext(position(), position().subtract(0.0, 0.9, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this)).getType() != HitResult.Type.MISS) {
			setPos(position().add(0.0, 0.08, 0.0));
		}
	}

	private void zap(ServerPlayer owner) {
		double radius = ZAP_RADIUS + (BendingManager.has(owner, Skill.WIDE_FIELD) ? WIDE_FIELD : 0.0);
		List<LivingEntity> targets = around(owner, radius).stream().limit(ZAPS).toList();
		for (LivingEntity target : targets) {
			BoltEntity arc = new BoltEntity(owner, List.of(position(), target.getBoundingBox().getCenter()), 0.05f, false);
			Lightning.strike(arc, owner, target, ZAP_DAMAGE);
			level().addFreshEntity(arc);
		}
		if (!targets.isEmpty()) {
			play(ModSounds.LIGHTNING_CRACKLE, 0.8f, 1.3f);
		} else if (tickCount % (3 * ZAP_INTERVAL_TICKS) == 0) {
			play(ModSounds.LIGHTNING_CHARGE, 0.4f, 1.2f);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(BURST, false);
	}
}
