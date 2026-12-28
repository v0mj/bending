package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * A piece of the ground that hangs beside its owner and is punched away. A small one breaks on whatever it
 * hits. A large one rolls on over the ground and bowls everyone over, until a wall stops it.
 */
public class BoulderEntity extends Projectile implements BentEarth {
	/** It has come out of the ground now. Before that it cannot leave. */
	public static final int READY_TICK = 5;
	/** From when the key is let go until the fist hits it. */
	private static final int PUNCH_TICKS = 2;
	private static final int LIFETIME_TICKS = 60;
	private static final int ROLL_TICKS = 38;
	private static final int ROLL_TICKS_LONG = 76;
	private static final double AIM_RANGE = 48.0;
	private static final float RADIUS = 0.42f;
	private static final float RADIUS_FULL = 1.2f;
	/** From this size on it rolls. */
	private static final float ROLLS = 0.4f;
	private static final double SPEED = 1.55;
	private static final double SPEED_FULL = 0.8;
	private static final double SLOWEST_ROLL = 0.22;
	private static final double GRAVITY = 0.03;
	private static final double GRAVITY_FULL = 0.08;
	private static final float DAMAGE = 5.0f;
	private static final float DAMAGE_FULL = 13.0f;
	private static final float PLAYER_SHARE = 0.6f;
	private static final float HEAVY_SHARE = 1.2f;
	private static final double SPLINTER_RADIUS = 2.8;
	private static final float SPLINTER_DAMAGE = 3.0f;

	private static final EntityDataAccessor<BlockState> GROUND = SynchedEntityData.defineId(BoulderEntity.class, EntityDataSerializers.BLOCK_STATE);
	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(BoulderEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> BENDER = SynchedEntityData.defineId(BoulderEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> CARRIED = SynchedEntityData.defineId(BoulderEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(BoulderEntity.class, EntityDataSerializers.BOOLEAN);

	private int punchTick = -1;
	private int flownTicks;
	private int rolledTicks;
	private float shownSize;
	private float oldSize;
	private final Set<Entity> struck = new HashSet<>();

	private int lerpSteps;
	private Vec3 lerpTarget = Vec3.ZERO;

	public BoulderEntity(EntityType<? extends BoulderEntity> type, Level level) {
		super(type, level);
	}

	public BoulderEntity(LivingEntity owner, BlockState ground) {
		this(ModEntities.BOULDER, owner.level());
		setOwner(owner);
		entityData.set(GROUND, ground);
		entityData.set(BENDER, owner.getId());
		setPos(placeBeside(owner));
	}

	/** The boulder that hangs beside a player, or null. */
	@Nullable
	public static BoulderEntity beside(Player player) {
		return player.level().getEntitiesOfClass(BoulderEntity.class, player.getBoundingBox().inflate(8.0),
				boulder -> boulder.isCarried() && boulder.entityData.get(BENDER) == player.getId() && !boulder.isRemoved()).stream().findFirst().orElse(null);
	}

	@Override
	public BlockState ground() {
		return entityData.get(GROUND);
	}

	public boolean isCarried() {
		return entityData.get(CARRIED);
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	/** From 0 for a tap to 1. */
	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public static float radius(float size) {
		return Mth.lerp(size, RADIUS, RADIUS_FULL);
	}

	@Nullable
	public LivingEntity bender() {
		return level().getEntity(entityData.get(BENDER)) instanceof LivingEntity living ? living : null;
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	public void letGo() {
		entityData.set(HELD, false);
		punchTick = Math.max(READY_TICK, tickCount) + PUNCH_TICKS;
	}

	/** Ahead and to the right, so that a large one leaves the view free. */
	private Vec3 placeBeside(LivingEntity owner) {
		float radius = radius(entityData.get(SIZE));
		Vec3 ahead = Vec3.directionFromRotation(0.0f, owner.getYRot());
		Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
		double risen = Math.min(1.0, tickCount / (double) READY_TICK);
		return owner.position().add(ahead.scale(1.1 + 0.55 * radius)).add(right.scale(0.25 + 1.15 * entityData.get(SIZE)))
				.add(0.0, Mth.lerp(risen * (2.0 - risen), -1.6 * radius, 0.8), 0.0);
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		float wide = 1.7f * radius(entityData.get(SIZE));
		return EntityDimensions.scalable(wide, wide);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (SIZE.equals(key)) {
			refreshDimensions();
		}
	}

	@Override
	public float maxUpStep() {
		return 1.1f;
	}

	@Override
	public void tick() {
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		super.tick();
		if (level().isClientSide) {
			LivingEntity owner = bender();
			if (isCarried() && owner != null) {
				setPos(placeBeside(owner));
			} else if (lerpSteps > 0 && !isPassenger()) {
				setPos(position().lerp(lerpTarget, 1.0 / lerpSteps--));
			}
			return;
		}
		if (isCarried()) {
			if (!(bender() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator()) {
				discard();
				return;
			}
			setPos(placeBeside(owner));
			if (punchTick >= 0 && tickCount >= punchTick) {
				leave(owner);
			}
		} else if (!isPassenger()) {
			fly();
		}
	}

	private void leave(ServerPlayer owner) {
		float size = entityData.get(SIZE);
		Vec3 eye = owner.getEyePosition();
		Vec3 aim = level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, owner)).getLocation();
		Vec3 middle = getBoundingBox().getCenter();
		// Somebody who looks at their own feet still throws it ahead.
		Vec3 way = aim.distanceTo(eye) < 4.0 ? owner.getLookAngle() : aim.subtract(middle).normalize();
		double speed = Mth.lerp(size, SPEED, SPEED_FULL);
		double ticks = Math.min(30.0, aim.distanceTo(middle) / speed);
		double lift = size < ROLLS ? 0.5 * GRAVITY * ticks : 0.12;
		entityData.set(CARRIED, false);
		setDeltaMovement(way.scale(speed).add(0.0, lift, 0.0));
		hasImpulse = true;
		play(ModSounds.BOULDER_PUNCH, 1.0f, 1.15f - 0.45f * size);
	}

	private void fly() {
		float size = entityData.get(SIZE);
		boolean rolls = size >= ROLLS;
		Vec3 way = getDeltaMovement().subtract(0.0, Mth.lerp(size, GRAVITY, GRAVITY_FULL), 0.0);
		strikeOnWay(way, rolls);
		if (isRemoved()) {
			return;
		}
		setDeltaMovement(way);
		move(MoverType.SELF, way);
		Vec3 after = way;
		if (rolls && onGround()) {
			Vec3 flat = way.multiply(1.0, 0.0, 1.0);
			if (rolledTicks++ == 0) {
				// It lands with a thud, and all of its speed goes into the roll.
				flat = flat.length() < 0.05 ? flat : flat.normalize().scale(Mth.lerp(size, SPEED, SPEED_FULL) * 0.95);
				play(ModSounds.BOULDER_LAND, 0.9f, 1.0f - 0.3f * size);
			}
			after = flat.scale(0.99);
			if (rolledTicks % 6 == 1) {
				play(ModSounds.BOULDER_ROLL, 0.7f, 0.8f);
			}
			Ground.spray((ServerLevel) level(), ground(), position(), 3, 0.4, 0.2, 0.1);
		}
		setDeltaMovement(after);
		hasImpulse = true;
		int rollTime = getOwner() instanceof ServerPlayer owner && BendingManager.has(owner, Skill.LANDSLIDE) ? ROLL_TICKS_LONG : ROLL_TICKS;
		if (horizontalCollision || verticalCollision && !rolls || rolledTicks > rollTime || rolledTicks > 0 && after.horizontalDistance() < SLOWEST_ROLL
				|| ++flownTicks > LIFETIME_TICKS + rollTime) {
			shatter();
		}
	}

	private void strikeOnWay(Vec3 way, boolean rolls) {
		if (!(getOwner() instanceof LivingEntity owner)) {
			return;
		}
		AABB area = getBoundingBox().expandTowards(way).inflate(rolls ? 0.25 : 0.15);
		Vec3 middle = getBoundingBox().getCenter();
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, area, other -> Targeting.canHurt(owner, other) && !struck.contains(other))) {
			// Not through a wall, and only what the ball itself touches and not the corners of the area.
			AABB box = other.getBoundingBox().inflate(getBbWidth() / 2.0 + 0.1);
			if (!box.contains(middle) && box.clip(middle, middle.add(way)).isEmpty() || level().clip(new ClipContext(middle, other.getBoundingBox().getCenter(),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
				continue;
			}
			struck.add(other);
			hit(owner, other, way);
			if (!rolls) {
				shatter();
				return;
			}
		}
	}

	private void hit(LivingEntity owner, LivingEntity other, Vec3 way) {
		float size = entityData.get(SIZE);
		float damage = Mth.lerp(size, DAMAGE, DAMAGE_FULL) * (BendingManager.has(owner, Skill.HEAVY_HANDS) ? HEAVY_SHARE : 1.0f);
		if (!Ground.strike(this, owner, other, damage, PLAYER_SHARE)) {
			return;
		}
		play(ModSounds.BOULDER_HIT, 1.0f, 1.1f - 0.35f * size);
		double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (kept > 0.0 && !Targeting.isHeld(other)) {
			Vec3 ahead = way.multiply(1.0, 0.0, 1.0).normalize();
			// A rolling one throws people to the side they stand on.
			Vec3 beside = new Vec3(-ahead.z, 0.0, ahead.x);
			double side = Math.signum(other.position().subtract(position()).dot(beside)) * 0.4 * size;
			BentEntity.push(other, ahead.scale(0.55 + 0.35 * size).add(beside.scale(side)).add(0.0, 0.28 + 0.3 * size, 0.0).scale(kept));
		}
	}

	private void shatter() {
		if (isRemoved()) {
			return;
		}
		float size = entityData.get(SIZE);
		if (getOwner() instanceof ServerPlayer owner && BendingManager.has(owner, Skill.SPLINTERS)) {
			double radius = SPLINTER_RADIUS + size;
			for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), other ->
					Targeting.canHurt(owner, other) && !struck.contains(other) && other.distanceTo(this) < radius)) {
				Ground.strike(this, owner, other, SPLINTER_DAMAGE, PLAYER_SHARE);
			}
		}
		play(ModSounds.BOULDER_SHATTER, 1.0f, 1.2f - 0.5f * size);
		// The client lets it burst when the entity goes away.
		discard();
	}

	private void play(SoundEvent sound, float volume, float pitch) {
		level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch + 0.1f * (random.nextFloat() - 0.5f));
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		lerpTarget = new Vec3(x, y, z);
		lerpSteps = steps;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(GROUND, Blocks.DIRT.defaultBlockState());
		builder.define(SIZE, 0.0f);
		builder.define(BENDER, 0);
		builder.define(CARRIED, true);
		builder.define(HELD, true);
	}
}
