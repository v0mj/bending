package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/** Blackout: a bucket full of ink that flies ahead and lands in the eyes of everybody there. */
public class BlackoutEntity extends InkEntity {
	/** The ink leaves the hands now. */
	public static final int THROW_TICK = 3;
	public static final int FADE_TICKS = 12;
	public static final double SPEED = 1.6;
	/** Tangent of half the angle it spreads. */
	public static final double SPREAD = 0.5;
	private static final double RANGE = 9.0;
	private static final double RANGE_WIDE = 13.0;
	private static final float DAMAGE = 4.0f;
	private static final int BLIND_TICKS = 140;
	private static final int BLIND_TICKS_PLAYER = 60;
	private static final int PITCH_TICKS = 60;
	private static final int PITCH_TICKS_PLAYER = 24;

	private static final EntityDataAccessor<Vector3f> WAY = SynchedEntityData.defineId(BlackoutEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Float> RANGE_DATA = SynchedEntityData.defineId(BlackoutEntity.class, EntityDataSerializers.FLOAT);

	private final Set<Entity> struck = new HashSet<>();

	public BlackoutEntity(EntityType<? extends BlackoutEntity> type, Level level) {
		super(type, level);
	}

	public BlackoutEntity(LivingEntity owner) {
		super(ModEntities.BLACKOUT, owner, owner.getEyePosition().subtract(0.0, 0.4, 0.0));
		entityData.set(WAY, owner.getLookAngle().toVector3f());
		entityData.set(RANGE_DATA, (float) (BendingManager.has(owner, Skill.PITCH_BLACK) ? RANGE_WIDE : RANGE));
	}

	public Vec3 way() {
		return new Vec3(entityData.get(WAY));
	}

	public float range() {
		return entityData.get(RANGE_DATA);
	}

	/** How far the front has come. */
	public double front(float partialTick) {
		return Mth.clamp((tickCount + partialTick - THROW_TICK) * SPEED, 0.0, range());
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || tickCount > THROW_TICK + range() / SPEED + FADE_TICKS) {
			discard();
			return;
		}
		double front = front(0.0f);
		if (front <= 0.0) {
			return;
		}
		boolean pitch = BendingManager.has(owner, Skill.PITCH_BLACK);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(front + 2.0), other -> canHurt(owner, other) && !struck.contains(other))) {
			Vec3 to = other.getBoundingBox().getCenter().subtract(position());
			double along = to.dot(way());
			double beside = to.subtract(way().scale(along)).length() - other.getBbWidth() * 0.6;
			if (along < -0.5 || along > front + 0.5 || beside > 0.9 + SPREAD * along || !other.hasLineOfSight(owner)) {
				continue;
			}
			struck.add(other);
			Ink.strike(this, owner, other, DAMAGE);
			int ticks = other instanceof Player ? BLIND_TICKS_PLAYER + (pitch ? PITCH_TICKS_PLAYER : 0) : BLIND_TICKS + (pitch ? PITCH_TICKS : 0);
			Ink.blind(owner, other, ticks);
			level().addFreshEntity(new InkBlotEntity(owner, other, ticks));
			level().playSound(null, other.getX(), other.getEyeY(), other.getZ(), ModSounds.BLACKOUT_HIT, SoundSource.PLAYERS, 0.9f, 1.0f);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(16.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(WAY, new Vector3f(0.0f, 0.0f, 1.0f));
		builder.define(RANGE_DATA, (float) RANGE);
	}
}
