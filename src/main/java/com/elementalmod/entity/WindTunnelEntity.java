package com.elementalmod.entity;

import com.elementalmod.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A tunnel of air that stays in the world for a while. Whoever and whatever gets into it flies through:
 * friends, enemies, items and arrows. Players fly to the end they look at, everything else goes on the way
 * it came. Sneaking players are left alone. It starts where the entity is and rises in a bow to a fixed
 * point, or runs straight where there is no room for a bow.
 */
public class WindTunnelEntity extends WindEntity {
	public static final int LIFETIME_TICKS = 300;
	/** Ticks until it reaches its end, and in which it fades from its start at last. */
	public static final int GROW_TICKS = 8;
	public static final int FADE_TICKS = 16;
	/** Blocks per tick. */
	public static final double SPEED = 1.3;
	/** How far from its middle it still catches somebody. */
	public static final double REACH = 1.9;
	/** It lets go this many blocks before the end, so that everyone leaves with their full speed. */
	private static final double LETS_GO = 1.4;
	/** Players who look across the tunnel keep their direction. */
	private static final double LOOKS_ACROSS = 0.3;
	private static final int BOW_CHECKS = 16;
	private static final double STEPS_PER_BLOCK = 2.0;
	private static final int SOFT_LANDING_TICKS = 100;

	private static final EntityDataAccessor<Vector3f> END =
			SynchedEntityData.defineId(WindTunnelEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Boolean> BOW =
			SynchedEntityData.defineId(WindTunnelEntity.class, EntityDataSerializers.BOOLEAN);

	public WindTunnelEntity(EntityType<? extends WindTunnelEntity> type, Level level) {
		super(type, level);
	}

	public WindTunnelEntity(Level level, LivingEntity owner, Vec3 start, Vec3 end) {
		this(ModEntities.WIND_TUNNEL, level);
		setOwner(owner);
		setPos(start);
		entityData.set(END, end.toVector3f());
		entityData.set(BOW, true);
		if (!isFree()) {
			entityData.set(BOW, false);
		}
	}

	/** Whether nothing stands in the way of the bow. */
	private boolean isFree() {
		for (int i = 0; i < BOW_CHECKS; i++) {
			Vec3 from = at(i / (double) BOW_CHECKS).add(0.0, 0.9, 0.0);
			Vec3 to = at((i + 1.0) / BOW_CHECKS).add(0.0, 0.9, 0.0);
			if (level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
				return false;
			}
		}
		return true;
	}

	public double length() {
		return position().distanceTo(end());
	}

	private Vec3 end() {
		return new Vec3(entityData.get(END));
	}

	/** The middle of the tunnel, from its start, 0, to its end, 1. */
	public Vec3 at(double share) {
		Vec3 start = position();
		Vec3 way = end().subtract(start);
		if (!entityData.get(BOW)) {
			return start.add(way.scale(share));
		}
		Vec3 side = new Vec3(-way.z, 0.0, way.x).scale(getId() % 2 == 0 ? 0.1 : -0.1);
		Vec3 middle = start.add(way.scale(0.5)).add(side).add(0.0, 0.16 * way.length(), 0.0);
		double rest = 1.0 - share;
		return start.scale(rest * rest).add(middle.scale(2.0 * rest * share)).add(end().scale(share * share));
	}

	/** Which way the tunnel runs at a point of it. */
	public Vec3 along(double share) {
		return at(Math.min(1.0, share + 0.03)).subtract(at(Math.max(0.0, share - 0.03))).normalize();
	}

	/** How far it has grown from its start, 0 to 1. */
	public float head(float age) {
		return Mth.clamp(age / GROW_TICKS, 0.0f, 1.0f);
	}

	/** How far it has faded from its start, 0 to 1. */
	public float tail(float age) {
		return Mth.clamp((age - LIFETIME_TICKS + FADE_TICKS) / FADE_TICKS, 0.0f, 1.0f);
	}

	/** Where in the tunnel an entity is, 0 to 1, or -1 if the air does not carry it. */
	public double shareOf(Entity entity) {
		if (entity.isSpectator() || entity.isPassenger() || entity instanceof Player player && player.isShiftKeyDown()) {
			return -1.0;
		}
		Vec3 middle = entity.getBoundingBox().getCenter();
		int steps = Math.max(1, (int) (length() * STEPS_PER_BLOCK));
		double closest = REACH * REACH;
		double share = -1.0;
		for (int i = 0; i <= steps; i++) {
			double distance = at(i / (double) steps).distanceToSqr(middle);
			if (distance < closest) {
				closest = distance;
				share = i / (double) steps;
			}
		}
		if (share < 0.0 || share > head(tickCount) || share < tail(tickCount)) {
			return -1.0;
		}
		double left = (direction(entity, share) > 0 ? 1.0 - share : share) * length();
		return left < LETS_GO ? -1.0 : share;
	}

	/** 1 for someone who flies from the start to the end, -1 for the other way. */
	private int direction(Entity entity, double share) {
		Vec3 along = along(share);
		if (entity instanceof Player) {
			double looks = entity.getLookAngle().dot(along);
			if (Math.abs(looks) > LOOKS_ACROSS) {
				return looks > 0.0 ? 1 : -1;
			}
		}
		// Whoever stands still in there is taken to the end.
		return entity.getDeltaMovement().dot(along) < -0.08 ? -1 : 1;
	}

	@Override
	public void tick() {
		super.tick();
		Vec3 middle = at(0.5);
		AABB around = new AABB(position(), end()).minmax(new AABB(middle, middle)).inflate(REACH + 1.0);
		for (Entity entity : level().getEntities(this, around, WindTunnelEntity::canCarry)) {
			double share = shareOf(entity);
			if (share >= 0.0) {
				carry(entity, share);
			}
		}
		if (!level().isClientSide && tickCount > LIFETIME_TICKS) {
			discard();
		}
	}

	private static boolean canCarry(Entity entity) {
		return entity instanceof LivingEntity || entity instanceof ItemEntity || entity instanceof Projectile;
	}

	private void carry(Entity entity, double share) {
		// Players are moved by their own client, everything else by the server.
		boolean mine = level().isClientSide ? entity instanceof Player player && player.isLocalPlayer() : !(entity instanceof Player);
		if (mine) {
			Vec3 toMiddle = at(share).subtract(entity.getBoundingBox().getCenter());
			Vec3 flow = along(share).scale(SPEED * direction(entity, share)).add(toMiddle.scale(0.16));
			entity.setDeltaMovement(entity.getDeltaMovement().lerp(flow, 0.4));
			entity.hasImpulse = true;
		}
		if (!level().isClientSide) {
			entity.resetFallDistance();
			// Whoever it throws into the air comes down softly.
			if (entity instanceof LivingEntity living && !living.hasEffect(MobEffects.SLOW_FALLING)) {
				living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_LANDING_TICKS, 0, false, false, false));
			}
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(END, new Vector3f());
		builder.define(BOW, false);
	}
}
