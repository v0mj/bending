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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A river of air that stays in the world for a while. It carries along whoever and whatever gets into
 * it: friends, enemies, items and arrows. Sneaking players are left alone. It curves a little on its
 * way, starts where the entity is and ends at a fixed point.
 */
public class SlipstreamEntity extends WindEntity {
	public static final int LIFETIME_TICKS = 160;
	/** Ticks until it reaches its end, and in which it fades from its start at last. */
	public static final int GROW_TICKS = 8;
	public static final int FADE_TICKS = 16;
	/** Blocks per tick. */
	public static final double SPEED = 1.05;
	/** How far from its middle it still catches somebody. */
	public static final double REACH = 1.7;
	/** It lets go here, so that everyone leaves with their full speed. */
	private static final double LETS_GO_AT = 0.96;
	private static final double STEPS_PER_BLOCK = 2.0;
	private static final int SOFT_LANDING_TICKS = 100;

	private static final EntityDataAccessor<Vector3f> END =
			SynchedEntityData.defineId(SlipstreamEntity.class, EntityDataSerializers.VECTOR3);

	public SlipstreamEntity(EntityType<? extends SlipstreamEntity> type, Level level) {
		super(type, level);
	}

	public SlipstreamEntity(Level level, LivingEntity owner, Vec3 start, Vec3 end) {
		this(ModEntities.SLIPSTREAM, level);
		setOwner(owner);
		setPos(start);
		entityData.set(END, end.toVector3f());
	}

	public double length() {
		return position().distanceTo(end());
	}

	private Vec3 end() {
		return new Vec3(entityData.get(END));
	}

	/** The middle of the stream, from its start, 0, to its end, 1. */
	public Vec3 at(double share) {
		Vec3 start = position();
		Vec3 way = end().subtract(start);
		Vec3 side = new Vec3(-way.z, 0.0, way.x).scale(getId() % 2 == 0 ? 0.13 : -0.13);
		Vec3 middle = start.add(way.scale(0.5)).add(side).add(0.0, 0.14 * way.length(), 0.0);
		double rest = 1.0 - share;
		return start.scale(rest * rest).add(middle.scale(2.0 * rest * share)).add(end().scale(share * share));
	}

	/** Which way the air flows at a point of the stream. */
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

	/** Where in the stream an entity is, 0 to 1, or -1 if the stream does not carry it. */
	public double shareOf(Entity entity) {
		if (entity.isSpectator() || entity.isPassenger() || entity instanceof Player player && (player.isShiftKeyDown() || player.getAbilities().flying)) {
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
		return share > LETS_GO_AT || share > head(tickCount) || share < tail(tickCount) ? -1.0 : share;
	}

	@Override
	public void tick() {
		super.tick();
		Vec3 middle = at(0.5);
		AABB around = new AABB(position(), end()).minmax(new AABB(middle, middle)).inflate(REACH + 1.0);
		for (Entity entity : level().getEntities(this, around, SlipstreamEntity::canCarry)) {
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
			Vec3 flow = along(share).scale(SPEED).add(toMiddle.scale(0.16));
			entity.setDeltaMovement(entity.getDeltaMovement().lerp(flow, 0.4));
			entity.hasImpulse = true;
		}
		if (!level().isClientSide) {
			entity.resetFallDistance();
			// Whoever it throws into the air comes down softly.
			if (entity instanceof LivingEntity living && share > 0.6 && !living.hasEffect(MobEffects.SLOW_FALLING)) {
				living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_LANDING_TICKS, 0, false, false, false));
			}
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(END, new Vector3f());
	}
}
