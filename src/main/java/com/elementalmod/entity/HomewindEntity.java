package com.elementalmod.entity;

import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * A wheel of wind that flies out, slows down, and comes home to the hand. It strikes everyone once on
 * each way, away from its owner first and toward them after, and brings along whatever lies around.
 */
public class HomewindEntity extends WindEntity {
	private static final float DAMAGE = 3.0f;
	private static final float DAMAGE_FULL = 7.0f;
	private static final float PLAYER_SHARE = 0.7f;
	private static final double RANGE = 10.0;
	private static final double RANGE_FULL = 18.0;
	/** Blocks per tick when it leaves, just before it turns, and at most on the way home. */
	private static final double SPEED = 1.3;
	private static final double SPEED_TURNING = 0.22;
	private static final double SPEED_HOME = 1.7;
	private static final double HOME_ACCELERATION = 0.1;
	private static final int LIFETIME_TICKS = 120;

	private static final EntityDataAccessor<Float> CHARGE =
			SynchedEntityData.defineId(HomewindEntity.class, EntityDataSerializers.FLOAT);

	private final Set<Integer> struck = new HashSet<>();
	private Vec3 direction = Vec3.ZERO;
	private double flown;
	private boolean returning;
	private double homeSpeed = SPEED_TURNING;

	public HomewindEntity(EntityType<? extends HomewindEntity> type, Level level) {
		super(type, level);
	}

	public HomewindEntity(Level level, LivingEntity owner, float charge) {
		this(ModEntities.HOMEWIND, level);
		setOwner(owner);
		entityData.set(CHARGE, charge);
		direction = owner.getLookAngle();
		setPos(owner.getEyePosition().add(0.0, -0.3, 0.0).add(direction.scale(0.8)));
	}

	/** How far it has grown, from 0 for a tap to 1. */
	public float charge() {
		return entityData.get(CHARGE);
	}

	/** Radius of the wheel in blocks. */
	public float radius() {
		return Mth.lerp(charge(), 0.7f, 1.6f);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		if (owner == null || !owner.isAlive() || tickCount > LIFETIME_TICKS) {
			discard();
			return;
		}
		Vec3 from = position();
		Vec3 to = returning ? flyHome(from, owner) : flyOut(from);
		if (to == null) {
			play(ModSounds.HOMEWIND_CATCH, 0.7f, 1.3f);
			discard();
			return;
		}
		setPos(to);
		Vec3 way = to.subtract(from);
		AABB swept = new AABB(from, to).inflate(radius() + 0.15, 0.7, radius() + 0.15);
		level().getEntitiesOfClass(LivingEntity.class, swept, target -> canHurt(owner, target) && !struck.contains(target.getId()))
				.forEach(target -> strike(owner, target, way));
		if (returning) {
			level().getEntities(this, swept.inflate(0.8), entity -> entity instanceof ItemEntity || entity instanceof ExperienceOrb)
					.forEach(entity -> push(entity, to.subtract(entity.position()).scale(0.45).add(way.scale(0.6))));
		}
	}

	private Vec3 flyOut(Vec3 from) {
		double range = Mth.lerp(charge(), RANGE, RANGE_FULL);
		double speed = Mth.lerp(flown / range, SPEED, SPEED_TURNING);
		Vec3 to = from.add(direction.scale(speed));
		BlockHitResult wall = level().clip(new ClipContext(from, to.add(direction.scale(0.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		flown += speed;
		if (wall.getType() != HitResult.Type.MISS || flown >= range) {
			returning = true;
			struck.clear();
			return wall.getType() == HitResult.Type.MISS ? to : from;
		}
		return to;
	}

	/** Through walls, or it would get stuck. Null once it is home. */
	@Nullable
	private Vec3 flyHome(Vec3 from, LivingEntity owner) {
		homeSpeed = Math.min(SPEED_HOME, homeSpeed + HOME_ACCELERATION);
		Vec3 way = owner.getEyePosition().add(0.0, -0.4, 0.0).subtract(from);
		return way.length() < homeSpeed + 0.5 ? null : from.add(way.normalize().scale(homeSpeed));
	}

	private void strike(LivingEntity owner, LivingEntity target, Vec3 way) {
		struck.add(target.getId());
		float damage = Mth.lerp(charge(), DAMAGE, DAMAGE_FULL) * (target instanceof Player ? PLAYER_SHARE : 1.0f);
		if (target.hurt(damageSources().thrown(this, owner), damage)) {
			double resistance = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			push(target, way.normalize().scale((0.45 + 0.65 * charge()) * resistance).add(0.0, 0.22 * resistance, 0.0));
			play(ModSounds.HOMEWIND_HIT, 0.8f, 1.2f - 0.3f * charge());
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(CHARGE, 0.0f);
	}
}
