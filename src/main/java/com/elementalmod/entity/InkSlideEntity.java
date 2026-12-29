package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Ink Slide: a stroke that paints itself through the air ahead of the rider, who slides along it where they look. Like on a
 * rail, downhill makes it faster and uphill slower. Jump throws the rider up a little.
 */
public class InkSlideEntity extends RideEntity implements BentInk {
	/** The speed it goes back to on level ground, and the limits. */
	public static final double SPEED = 0.72;
	private static final double SMOOTH_SPEED = 0.9;
	private static final double SLOWEST = 0.38;
	public static final double FASTEST = 1.45;
	private static final double SMOOTH_FASTEST = 1.7;
	/** What a tick straight down adds. Straight up takes less, or nobody would get to the top. */
	private static final double DOWNHILL = 0.05;
	private static final double UPHILL = 0.02;
	private static final double BACK_TO_NORMAL = 0.012;
	private static final double GRIP = 0.24;
	private static final double HOP = 0.62;
	private static final int HOP_WAIT = 12;
	private static final int INK_TICKS = 240;
	private static final int INK_TICKS_SMOOTH = 360;
	/** From here on the stroke gets thin, so that nobody falls without a warning. */
	private static final int THIN_TICKS = 40;
	private static final float DAMAGE = 5.0f;
	private static final int RAM_WAIT = 16;

	private static final EntityDataAccessor<Boolean> SMOOTH = SynchedEntityData.defineId(InkSlideEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> THIN = SynchedEntityData.defineId(InkSlideEntity.class, EntityDataSerializers.BOOLEAN);

	private double pace;
	private int hopWait;
	private boolean started;
	private final Map<Entity, Integer> rammed = new HashMap<>();

	public InkSlideEntity(EntityType<? extends InkSlideEntity> type, Level level) {
		super(type, level);
	}

	public InkSlideEntity(LivingEntity rider) {
		super(ModEntities.INK_SLIDE, rider.level(), rider);
		entityData.set(SMOOTH, BendingManager.has(rider, Skill.SMOOTH_INK));
	}

	/** Whether the ink is almost used up. */
	public boolean isThin() {
		return entityData.get(THIN);
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.SLIDE_END;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		boolean smooth = entityData.get(SMOOTH);
		Vec3 before = getDeltaMovement();
		if (!started) {
			started = true;
			pace = Math.max(SPEED, before.length());
			return new Vec3(before.x, Math.max(before.y, 0.42), before.z);
		}
		Vec3 look = rider.getLookAngle();
		double normal = smooth ? SMOOTH_SPEED : SPEED;
		pace -= look.y * (look.y < 0.0 ? DOWNHILL : UPHILL);
		if (Math.abs(look.y) < 0.35) {
			pace += Mth.clamp(normal - pace, -BACK_TO_NORMAL, 0.05);
		}
		pace = Mth.clamp(pace, SLOWEST, Math.max(smooth ? SMOOTH_FASTEST : FASTEST, pace * 0.99));
		if (ahead() < 0.0f) {
			pace = Math.max(SLOWEST * 0.5, pace * 0.9);
		}
		Vec3 flat = Vec3.directionFromRotation(0.0f, rider.getYRot());
		Vec3 wish = look.add(new Vec3(flat.z, 0.0, -flat.x).scale(leftward() * 0.55)).normalize().scale(pace);
		hopWait--;
		if (isRising() && hopWait <= 0) {
			hopWait = HOP_WAIT;
			before = new Vec3(before.x, Math.max(before.y, 0.0) + HOP, before.z);
		}
		return before.lerp(wish, GRIP);
	}

	@Override
	protected boolean pay(ServerPlayer rider) {
		int ink = BendingManager.has(rider, Skill.SMOOTH_INK) ? INK_TICKS_SMOOTH : INK_TICKS;
		entityData.set(THIN, tickCount > ink - THIN_TICKS);
		ram(rider);
		return tickCount < ink;
	}

	private void ram(ServerPlayer rider) {
		rammed.values().removeIf(until -> until < tickCount);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.9, 0.7, 0.9), other -> WindEntity.canHurt(rider, other) && !rammed.containsKey(other))) {
			rammed.put(other, tickCount + RAM_WAIT);
			if (Ink.strike(this, rider, other, DAMAGE)) {
				Ink.push(other, position(), 0.7, 0.35);
				level().playSound(null, other.getX(), other.getY(0.5), other.getZ(), ModSounds.BRUSH_HIT, SoundSource.PLAYERS, 0.8f, 0.8f);
			}
		}
	}

	/** Nobody is hurt by the fall that follows. The cooldown starts now. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer rider && rider.isAlive()) {
			rider.resetFallDistance();
			rider.currentImpulseImpactPos = new Vec3(rider.getX(), level().getMinBuildHeight() - 1.0, rider.getZ());
			rider.setIgnoreFallDamageFromCurrentImpulse(true);
			BendingManager.startCooldown(rider, Abilities.INK_SLIDE);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(40.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SMOOTH, false);
		builder.define(THIN, false);
	}
}
