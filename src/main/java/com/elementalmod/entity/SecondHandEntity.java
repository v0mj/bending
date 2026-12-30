package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.bending.Time;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** The second hand of a clock. It flies out, stops for a moment, and then its time runs backward: it comes home the way it went. */
public class SecondHandEntity extends HeldEntity implements BentTime {
	private static final double SPEED = 1.15;
	private static final double RANGE = 12.0;
	private static final double RANGE_GROWN = 20.0;
	private static final int STAND_TICKS = 6;
	private static final float DAMAGE = 3.5f;
	private static final float DAMAGE_GROWN = 8.0f;
	private static final float SHARP = 1.25f;
	private static final int LONGEST_TICKS = 90;
	private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(SecondHandEntity.class, EntityDataSerializers.INT);
	private final Set<Entity> hit = new HashSet<>();
	private Vec3 way = Vec3.ZERO;
	private double flown;
	private int standing;
	private boolean again;

	public SecondHandEntity(EntityType<? extends SecondHandEntity> type, Level level) {
		super(type, level);
	}

	public SecondHandEntity(LivingEntity owner) {
		this(ModEntities.SECOND_HAND, owner.level());
		setOwner(owner);
		moveTo(owner.getX(), owner.getEyeY() - 0.35, owner.getZ(), owner.getYRot(), owner.getXRot());
	}

	/** Half of its length. */
	public static double reach(float charge) {
		return Mth.lerp(charge, 0.8, 1.9);
	}

	/** Whether it stands in the air, and whether it goes back. */
	public boolean isStanding() {
		return entityData.get(PHASE) == 1;
	}

	public boolean isReturning() {
		return entityData.get(PHASE) == 2;
	}

	@Override
	protected void fly(ServerPlayer owner) {
		if (way == Vec3.ZERO) {
			way = owner.getLookAngle();
			again = charge() >= 1.0f && BendingManager.has(owner, Skill.ONCE_MORE);
		}
		if (flownTicks() > LONGEST_TICKS) {
			discard();
			return;
		}
		if (isStanding()) {
			if (++standing >= STAND_TICKS) {
				entityData.set(PHASE, 2);
				hit.clear();
				play(ModSounds.HAND_RETURN, 0.9f, 1.0f);
			}
			return;
		}
		Vec3 home = new Vec3(owner.getX(), owner.getEyeY() - 0.4, owner.getZ());
		Vec3 step = isReturning() ? home.subtract(position()).normalize().scale(SPEED * 1.3) : way.scale(SPEED);
		Vec3 next = position().add(step);
		sweep(owner, next);
		if (isReturning()) {
			if (next.distanceTo(home) < SPEED * 1.4) {
				if (again) {
					again = false;
					way = owner.getLookAngle();
					start();
					return;
				}
				play(ModSounds.HAND_CATCH, 0.7f, 1.2f);
				discard();
				return;
			}
		} else {
			flown += SPEED;
			HitResult wall = level().clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
			if (wall.getType() != HitResult.Type.MISS || flown > Mth.lerp(charge(), RANGE, RANGE_GROWN)) {
				entityData.set(PHASE, 1);
				play(ModSounds.HAND_STOP, 0.9f, 1.0f);
				return;
			}
		}
		setPos(next);
	}

	private void start() {
		entityData.set(PHASE, 0);
		flown = 0.0;
		standing = 0;
		hit.clear();
		play(ModSounds.HAND_THROW, 0.9f, 1.1f);
	}

	private void sweep(ServerPlayer owner, Vec3 next) {
		double reach = reach(charge());
		float damage = Mth.lerp(charge(), DAMAGE, DAMAGE_GROWN) * (BendingManager.has(owner, Skill.SHARP_HAND) ? SHARP : 1.0f);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), next).inflate(reach), other -> canHurt(owner, other) && !hit.contains(other))) {
			if (other.getBoundingBox().inflate(0.75 * reach).clip(position(), next).isPresent() || other.getBoundingBox().inflate(0.75 * reach).contains(position())) {
				hit.add(other);
				if (Time.strike(this, owner, other, damage)) {
					level().playSound(null, other.getX(), other.getY(0.5), other.getZ(), ModSounds.HAND_HIT, SoundSource.PLAYERS, 0.9f, isReturning() ? 1.25f : 1.0f);
				}
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(3.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(PHASE, 0);
	}
}
