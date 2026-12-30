package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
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

/** Three claws of shadow. They gather at the hand and tear through everybody ahead. */
public class ShadowClawsEntity extends HeldEntity implements BentShadow {
	private static final double SPEED = 1.35;
	private static final double RANGE = 11.0;
	private static final double RANGE_GROWN = 18.0;
	private static final float DAMAGE = 5.0f;
	private static final float DAMAGE_GROWN = 13.0f;
	private static final float SHARP = 1.25f;
	private static final int CROSS_TICKS = 5;
	/** The way the claws lie. The second ones of Cross Cut lie the other way. */
	private static final EntityDataAccessor<Boolean> CROSSED = SynchedEntityData.defineId(ShadowClawsEntity.class, EntityDataSerializers.BOOLEAN);
	private final Set<Entity> torn = new HashSet<>();
	private Vec3 way = Vec3.ZERO;
	private int wait;

	public ShadowClawsEntity(EntityType<? extends ShadowClawsEntity> type, Level level) {
		super(type, level);
	}

	public ShadowClawsEntity(LivingEntity owner) {
		this(ModEntities.SHADOW_CLAWS, owner.level());
		setOwner(owner);
		moveTo(owner.getX(), owner.getEyeY() - 0.35, owner.getZ(), owner.getYRot(), owner.getXRot());
	}

	/** Half of how wide the claws are. */
	public static double reach(float charge) {
		return Mth.lerp(charge, 1.3, 2.9);
	}

	public boolean isCrossed() {
		return entityData.get(CROSSED);
	}

	@Override
	public void letGo() {
		super.letGo();
		if (charge() >= 1.0f && !isCrossed() && BendingManager.has(owner(), Skill.CROSS_CUT)) {
			ShadowClawsEntity second = new ShadowClawsEntity(owner());
			second.entityData.set(CROSSED, true);
			second.grow(1.0f);
			second.wait = CROSS_TICKS;
			second.letGo();
			level().addFreshEntity(second);
		}
	}

	@Override
	protected void fly(ServerPlayer owner) {
		if (wait-- > 0) {
			return;
		}
		if (way == Vec3.ZERO) {
			way = Vec3.directionFromRotation(getXRot(), getYRot());
		}
		double range = Mth.lerp(charge(), RANGE, RANGE_GROWN);
		Vec3 next = position().add(way.scale(SPEED));
		HitResult wall = level().clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		double reach = reach(charge());
		float damage = Mth.lerp(charge(), DAMAGE, DAMAGE_GROWN) * (BendingManager.has(owner, Skill.SHARP_DARK) ? SHARP : 1.0f);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), next).inflate(reach),
				other -> canHurt(owner, other) && !torn.contains(other) && owner.hasLineOfSight(other))) {
			Vec3 middle = other.getBoundingBox().getCenter();
			double along = Mth.clamp(middle.subtract(position()).dot(way), 0.0, SPEED);
			if (middle.distanceTo(position().add(way.scale(along))) < reach + other.getBbWidth() / 2.0) {
				torn.add(other);
				if (Shadow.strike(this, owner, other, damage)) {
					other.knockback(0.35 + 0.4 * charge(), -way.x, -way.z);
					level().playSound(null, other.getX(), other.getY(0.5), other.getZ(), ModSounds.CLAWS_HIT, SoundSource.PLAYERS, 1.0f, 1.1f - 0.3f * charge());
				}
			}
		}
		if (wall.getType() != HitResult.Type.MISS || flownTicks() * SPEED > range) {
			Shadow.spray((ServerLevel) level(), wall.getLocation(), 14, 0.3 * reach, 0.05);
			discard();
			return;
		}
		setPos(next);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(4.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(CROSSED, false);
	}
}
