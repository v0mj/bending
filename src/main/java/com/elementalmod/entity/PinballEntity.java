package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Comparator;

/**
 * A small hard ball of air that bounces off walls and off whoever it hits, a little faster and harder each
 * time. From an enemy it jumps to the next one it can see. Server and clients each fly it, because its way
 * off a wall is the same for all of them. Only when it hits somebody the server says where it goes next.
 */
public class PinballEntity extends WindEntity {
	private static final int BOUNCES = 4;
	private static final int BOUNCES_FULL = 10;
	private static final int LONG_BREATH_BOUNCES = 3;
	private static final int LIFETIME_TICKS = 90;
	private static final double SPEED = 1.15;
	private static final double FASTER_PER_BOUNCE = 1.05;
	private static final double FASTEST = 1.9;
	private static final float DAMAGE = 3.0f;
	private static final float DAMAGE_FULL = 6.0f;
	/** More damage for each time it has bounced. */
	private static final float DAMAGE_PER_BOUNCE = 1.0f;
	private static final float MOST_DAMAGE = 14.0f;
	private static final float PLAYER_SHARE = 0.6f;
	/** How far away the next enemy may be. */
	private static final double NEXT_RANGE = 9.0;
	/** Nobody is hit twice within this time, unless it bounced off a wall in between. */
	private static final int PAUSE_TICKS = 6;

	private static final EntityDataAccessor<Float> SIZE =
			SynchedEntityData.defineId(PinballEntity.class, EntityDataSerializers.FLOAT);
	/** Where it last got a new way from the server, and that way in blocks per tick. */
	private static final EntityDataAccessor<Vector3f> PLACE =
			SynchedEntityData.defineId(PinballEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Vector3f> WAY =
			SynchedEntityData.defineId(PinballEntity.class, EntityDataSerializers.VECTOR3);

	private Vec3 way = Vec3.ZERO;
	private boolean newWay;
	private int bounces;
	/** What it bounced off last faces this way. */
	private Vec3 lastNormal = new Vec3(0.0, 1.0, 0.0);
	private Vec3 lastContact = Vec3.ZERO;
	private int lastStruck = -1;
	private int lastStrike;
	private boolean metWall;

	public PinballEntity(EntityType<? extends PinballEntity> type, Level level) {
		super(type, level);
	}

	public PinballEntity(LivingEntity owner, float size) {
		this(ModEntities.PINBALL, owner.level());
		setOwner(owner);
		entityData.set(SIZE, size);
		setPos(owner.getEyePosition().add(0.0, -0.3, 0.0).add(owner.getLookAngle().scale(0.6)));
		send(owner.getLookAngle().scale(SPEED));
	}

	/** From 0 for a tap to 1 for one that was held until it was fully grown. */
	public float size() {
		return entityData.get(SIZE);
	}

	public float radius() {
		return Mth.lerp(size(), 0.24f, 0.55f);
	}

	public int bounces() {
		return bounces;
	}

	public Vec3 lastNormal() {
		return lastNormal;
	}

	/** Where its middle was at the last bounce. */
	public Vec3 lastContact() {
		return lastContact;
	}

	private void send(Vec3 newWay) {
		way = newWay;
		entityData.set(PLACE, position().toVector3f());
		entityData.set(WAY, newWay.toVector3f());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		newWay |= WAY.equals(accessor);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide && newWay) {
			newWay = false;
			setPos(new Vec3(entityData.get(PLACE)));
			lastNormal = new Vec3(entityData.get(WAY)).normalize();
			lastContact = position();
			bounces += way.equals(Vec3.ZERO) ? 0 : 1;
			way = new Vec3(entityData.get(WAY));
		}
		LivingEntity owner = owner();
		if (!level().isClientSide && (owner == null || !owner.isAlive() || tickCount > LIFETIME_TICKS)) {
			discard();
			return;
		}
		fly(owner);
	}

	/** One tick of its way. In a corner that can be several bounces. */
	private void fly(@Nullable LivingEntity owner) {
		double left = way.length();
		for (int part = 0; part < 4 && left > 1.0e-3 && !isRemoved(); part++) {
			Vec3 ahead = way.normalize();
			BlockHitResult wall = level().clip(new ClipContext(position(), position().add(ahead.scale(left + 2.0 * radius())),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
			double free = left;
			Vec3 normal = null;
			if (wall.getType() != HitResult.Type.MISS) {
				Vec3 facing = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
				// Its skin touches the wall, not its middle.
				double room = wall.getLocation().distanceTo(position()) - radius() / Math.max(0.35, -ahead.dot(facing));
				if (room < left) {
					free = Math.max(0.0, room);
					normal = facing;
				}
			}
			if (!level().isClientSide && owner != null) {
				LivingEntity target = inTheWay(owner, ahead.scale(free));
				if (target != null) {
					strike(owner, target, ahead);
					return;
				}
			}
			setPos(position().add(ahead.scale(free)));
			left -= free;
			if (normal != null) {
				way = faster(way.subtract(normal.scale(2.0 * way.dot(normal))));
				metWall = true;
				bounce(normal);
			}
		}
	}

	private static Vec3 faster(Vec3 way) {
		return way.normalize().scale(Math.min(FASTEST, way.length() * FASTER_PER_BOUNCE));
	}

	private void bounce(Vec3 normal) {
		lastNormal = normal;
		lastContact = position();
		bounces++;
		if (level().isClientSide) {
			return;
		}
		play(ModSounds.PINBALL_BOUNCE, 0.7f, 0.9f + 0.09f * bounces - 0.3f * size());
		int most = Mth.lerpInt(size(), BOUNCES, BOUNCES_FULL)
				+ (owner() != null && BendingManager.has(owner(), Skill.LONG_BREATH) ? LONG_BREATH_BOUNCES : 0);
		if (bounces > most) {
			discard();
		}
	}

	@Nullable
	private LivingEntity inTheWay(LivingEntity owner, Vec3 path) {
		Vec3 from = position();
		Vec3 to = from.add(path);
		return level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), other -> {
			AABB body = other.getBoundingBox().inflate(radius() + 0.12);
			return canHurt(owner, other) && (other.getId() != lastStruck || metWall || tickCount - lastStrike > PAUSE_TICKS)
					&& (body.contains(from) || body.clip(from, to).isPresent());
		}).stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(from))).orElse(null);
	}

	private void strike(LivingEntity owner, LivingEntity target, Vec3 ahead) {
		lastStruck = target.getId();
		lastStrike = tickCount;
		metWall = false;
		// Every bounce has to hurt, no matter how soon after the last one.
		target.invulnerableTime = 0;
		float damage = Math.min(MOST_DAMAGE, Mth.lerp(size(), DAMAGE, DAMAGE_FULL) + DAMAGE_PER_BOUNCE * bounces);
		if (target.hurt(damageSources().thrown(this, owner), damage * (target instanceof Player ? PLAYER_SHARE : 1.0f)) && !Targeting.isHeld(target)) {
			double share = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			push(target, new Vec3(ahead.x, 0.0, ahead.z).scale((0.4 + 0.4 * size()) * share).add(0.0, 0.24 * share, 0.0));
		}
		play(ModSounds.PINBALL_HIT, 0.9f, 1.3f - 0.4f * size());

		Vec3 middle = target.getBoundingBox().getCenter();
		LivingEntity next = level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(NEXT_RANGE),
				other -> other != target && canHurt(owner, other) && other.distanceToSqr(target) < NEXT_RANGE * NEXT_RANGE && isFree(middle, other))
				.stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(target))).orElse(null);
		Vec3 onward = next != null ? next.getBoundingBox().getCenter().subtract(middle).normalize()
				// Back where it came from, a little to one side and up.
				: ahead.scale(-1.0).add(0.7 * (random.nextDouble() - 0.5), 0.15 + 0.2 * random.nextDouble(), 0.7 * (random.nextDouble() - 0.5)).normalize();
		setPos(next != null ? middle : position());
		send(faster(onward.scale(way.length())));
		bounce(onward);
	}

	private boolean isFree(Vec3 from, LivingEntity other) {
		return level().clip(new ClipContext(from, other.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
				.getType() == HitResult.Type.MISS;
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		// Every side flies it by itself.
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(PLACE, new Vector3f());
		builder.define(WAY, new Vector3f());
	}
}
