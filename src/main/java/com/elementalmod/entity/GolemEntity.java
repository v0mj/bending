package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

/**
 * A giant that climbs out of the ground and fights for its owner. It is a mob, so others can fight it too.
 * Its owner can sit on its shoulder and steer it like a horse. Then it strikes by itself at whoever is ahead.
 */
public class GolemEntity extends PathfinderMob implements BentEarth, OwnableEntity {
	/** It has climbed out of the ground. Before that it can do nothing. */
	public static final int RISE_TICKS = 28;
	/** From when an arm goes up until it lands, and until it is back. */
	public static final int SWING_HIT_TICK = 7;
	public static final int SWING_TICKS = 16;
	public static final int SLAM_HIT_TICK = 10;
	public static final int SLAM_TICKS = 24;
	private static final int LASTING_TICKS = 800;
	private static final int LASTING_TICKS_FULL = 1200;
	private static final float SCALE_FULL = 1.5f;
	private static final float HEALTH = 60.0f;
	private static final float HEALTH_FULL = 110.0f;
	private static final float DAMAGE = 8.0f;
	private static final float DAMAGE_FULL = 13.0f;
	private static final float SLAM_SHARE = 1.3f;
	private static final float EDGE_SHARE = 0.5f;
	private static final float PLAYER_SHARE = 0.55f;
	private static final double REACH = 2.0;
	private static final double SLAM_RADIUS = 3.8;
	private static final int SWING_PAUSE_TICKS = 24;
	private static final int SLAM_PAUSE_TICKS = 60;
	private static final double SIGHT = 16.0;
	/** It does not follow an enemy further than this from its owner. */
	private static final double LEASH = 24.0;
	private static final double LOST = 40.0;
	private static final double FOLLOW = 6.0;

	private static final EntityDataAccessor<BlockState> GROUND = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.BLOCK_STATE);
	private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.OPTIONAL_UUID);
	private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.BOOLEAN);
	/** Age at which the present blow began, or 0, and which one it is. */
	private static final EntityDataAccessor<Integer> BLOW_START = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> BLOW = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);

	private float size;
	private int readyTick;
	private int slamReadyTick;
	private boolean left;

	public GolemEntity(EntityType<? extends GolemEntity> type, Level level) {
		super(type, level);
	}

	public GolemEntity(ServerPlayer owner, Vec3 place, BlockState ground) {
		this(ModEntities.GOLEM, owner.level());
		entityData.set(OWNER, Optional.of(owner.getUUID()));
		entityData.set(GROUND, ground);
		moveTo(place.x, place.y, place.z, owner.getYRot(), 0.0f);
		setYBodyRot(owner.getYRot());
		setYHeadRot(owner.getYRot());
		setHealth(getMaxHealth());
	}

	public static AttributeSupplier.Builder attributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.STEP_HEIGHT, 1.25).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.ATTACK_DAMAGE, DAMAGE);
	}

	@Nullable
	public static GolemEntity of(Player player) {
		return player.level().getEntitiesOfClass(GolemEntity.class, player.getBoundingBox().inflate(LOST + 8.0),
				golem -> player.getUUID().equals(golem.getOwnerUUID()) && golem.isAlive() && !golem.isRemoved()).stream().findFirst().orElse(null);
	}

	@Override
	public BlockState ground() {
		return entityData.get(GROUND);
	}

	@Override
	@Nullable
	public UUID getOwnerUUID() {
		return entityData.get(OWNER).orElse(null);
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	/** How far it has climbed out, 0 to 1. While it still grows it does not come out all the way. */
	public float risen(float partialTick) {
		return Mth.clamp((tickCount + partialTick) / RISE_TICKS, 0.0f, 1.0f);
	}

	public Blow blow() {
		return Blow.values()[entityData.get(BLOW)];
	}

	/** Ticks since the present blow began, or a negative number if there is none. */
	public float blowTicks(float partialTick) {
		int start = entityData.get(BLOW_START);
		float ticks = tickCount + partialTick - start;
		return start == 0 || ticks > (blow() == Blow.SLAM ? SLAM_TICKS : SWING_TICKS) ? -1.0f : ticks;
	}

	public void grow(float share) {
		if (share > size) {
			size = share;
			getAttribute(Attributes.SCALE).setBaseValue(Mth.lerp(size, 1.0f, SCALE_FULL));
			getAttribute(Attributes.MAX_HEALTH).setBaseValue(Mth.lerp(size, HEALTH, HEALTH_FULL));
			setHealth(getMaxHealth());
		}
	}

	public void letGo() {
		entityData.set(HELD, false);
	}

	/** Lifts its owner onto the shoulder. If they sit there already, it slams both fists down. */
	public void use(ServerPlayer owner) {
		if (isImmobile()) {
			return;
		}
		if (owner.getVehicle() != this) {
			if (!owner.isPassenger()) {
				owner.startRiding(this, true);
				play(ModSounds.GOLEM_STEP, 1.0f, 1.2f);
			}
		} else if (blowTicks(0.0f) < 0.0f && tickCount >= slamReadyTick) {
			begin(Blow.SLAM);
			slamReadyTick = tickCount + SLAM_PAUSE_TICKS;
		}
	}

	private void begin(Blow blow) {
		entityData.set(BLOW, blow.ordinal());
		entityData.set(BLOW_START, tickCount);
		play(ModSounds.GOLEM_SWING, 1.0f, blow == Blow.SLAM ? 0.7f : 1.0f);
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || tickCount < RISE_TICKS || isHeld();
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		if (!(getOwner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator()
				|| tickCount > RISE_TICKS + Mth.lerpInt(size, LASTING_TICKS, LASTING_TICKS_FULL)) {
			kill();
			return;
		}
		if (blowTicks(0.0f) >= 0.0f) {
			getNavigation().stop();
			int ticks = (int) blowTicks(0.0f);
			if (blow() == Blow.SLAM && ticks == SLAM_HIT_TICK) {
				slam(owner);
			} else if (blow() != Blow.SLAM && ticks == SWING_HIT_TICK) {
				swing(owner);
			}
			return;
		}
		if (getControllingPassenger() != null) {
			LivingEntity ahead = level().getEntitiesOfClass(LivingEntity.class, fists(), other -> isFoe(owner, other)).stream()
					.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
			if (ahead != null && tickCount >= readyTick) {
				strike();
			}
			return;
		}
		if (tickCount % 10 == 0 || getTarget() != null && !getTarget().isAlive()) {
			setTarget(choose(owner));
		}
		LivingEntity target = getTarget();
		if (target == null) {
			follow(owner);
			return;
		}
		getLookControl().setLookAt(target, 30.0f, 30.0f);
		double gap = target.position().subtract(position()).horizontalDistance() - (getBbWidth() + target.getBbWidth()) / 2.0;
		if (gap < REACH * getScale() * 0.75 && Math.abs(target.getY() - getY()) < getBbHeight()) {
			getNavigation().stop();
			// It turns to them before it strikes.
			float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0f;
			setYRot(Mth.rotLerp(0.5f, getYRot(), yaw));
			setYBodyRot(getYRot());
			if (tickCount >= readyTick) {
				setYRot(yaw);
				setYBodyRot(yaw);
				strike();
			}
		} else if (tickCount % 5 == 0) {
			getNavigation().moveTo(target, 1.25);
		}
	}

	private void strike() {
		left = !left;
		begin(left ? Blow.LEFT : Blow.RIGHT);
		readyTick = tickCount + SWING_PAUSE_TICKS;
	}

	/** Whom it goes for by itself: enemies, whoever hit its owner and whomever its owner hits. */
	private boolean isFoe(ServerPlayer owner, LivingEntity other) {
		return other != this && Targeting.canHurt(owner, other) && (other instanceof Enemy || other == owner.getLastHurtMob() || other == owner.getLastHurtByMob()
				|| other instanceof Mob mob && (mob.getTarget() == owner || mob.getTarget() == this));
	}

	@Nullable
	private LivingEntity choose(ServerPlayer owner) {
		return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SIGHT), other -> isFoe(owner, other) && other.distanceTo(owner) < LEASH
				&& hasLineOfSight(other)).stream().min(Comparator.comparingDouble(other -> distanceTo(other) - (other == owner.getLastHurtMob() ? 8.0 : 0.0))).orElse(null);
	}

	private void follow(ServerPlayer owner) {
		double far = distanceTo(owner);
		if (far > LOST) {
			// It sinks into the ground and comes up beside its owner.
			Vec3 place = Ground.surface(owner, owner.position(), 0.5, Ground.REACH);
			teleportTo(place.x + 2.0, place.y, place.z);
		} else if (far > FOLLOW && tickCount % 10 == 0) {
			getNavigation().moveTo(owner, 1.2);
		} else if (far < FOLLOW * 0.7) {
			getNavigation().stop();
		}
	}

	/** What the fists reach. */
	private AABB fists() {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, yBodyRot);
		double reach = REACH * getScale();
		return getBoundingBox().move(ahead.scale(reach * 0.7)).inflate(reach * 0.35, 0.3, reach * 0.35);
	}

	private void swing(ServerPlayer owner) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, yBodyRot);
		boolean hit = false;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, fists(), other -> other != this && Targeting.canHurt(owner, other))) {
			hit |= hit(owner, other, 1.0f, ahead.scale(0.85).add(0.0, 0.45, 0.0));
		}
		Vec3 place = position().add(ahead.scale(getBbWidth() * 0.5 + 1.0));
		Ground.spray((ServerLevel) level(), ground(), place.add(0.0, hit ? 1.0 : 0.0, 0.0), 16, 0.6, 0.4, 0.15);
		play(ModSounds.GOLEM_HIT, hit ? 1.3f : 0.7f, 1.0f);
	}

	private void slam(ServerPlayer owner) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, yBodyRot);
		Vec3 place = position().add(ahead.scale(1.7 * getScale()));
		double radius = SLAM_RADIUS * getScale();
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(place, 2.0 * radius, 5.0, 2.0 * radius), other ->
				other != this && Targeting.canHurt(owner, other) && other.position().subtract(place).horizontalDistance() < radius)) {
			Vec3 out = other.position().subtract(place).multiply(1.0, 0.0, 1.0);
			float near = 1.0f - (float) (out.length() / radius);
			hit(owner, other, SLAM_SHARE * Mth.lerp(Math.min(1.0f, 1.6f * near), EDGE_SHARE, 1.0f),
					(out.length() < 0.1 ? Vec3.ZERO : out.normalize().scale(0.6)).add(0.0, 0.65, 0.0));
		}
		Ground.spray((ServerLevel) level(), ground(), place, 90, radius * 0.5, 0.8, 0.3);
		play(ModSounds.GOLEM_SLAM, 1.8f, 0.9f);
	}

	private boolean hit(ServerPlayer owner, LivingEntity other, float share, Vec3 force) {
		if (!Ground.strike(this, owner, other, Mth.lerp(size, DAMAGE, DAMAGE_FULL) * share, PLAYER_SHARE)) {
			return false;
		}
		double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (kept > 0.0 && !Targeting.isHeld(other)) {
			BentEntity.push(other, force.scale(kept));
		}
		if (other instanceof Mob mob && !(mob.getTarget() instanceof GolemEntity)) {
			// Whoever it hits fights it, and leaves its owner alone.
			mob.setTarget(this);
		}
		return true;
	}

	@Override
	@Nullable
	public LivingEntity getControllingPassenger() {
		return getFirstPassenger() instanceof Player rider && rider.getUUID().equals(getOwnerUUID()) ? rider : null;
	}

	@Override
	protected void tickRidden(Player rider, Vec3 input) {
		super.tickRidden(rider, input);
		setRot(rider.getYRot(), 0.0f);
		yRotO = yBodyRot = yHeadRot = getYRot();
	}

	@Override
	protected Vec3 getRiddenInput(Player rider, Vec3 input) {
		if (blowTicks(0.0f) >= 0.0f || isImmobile()) {
			return Vec3.ZERO;
		}
		return new Vec3(rider.xxa * 0.6, 0.0, rider.zza > 0.0f ? rider.zza : rider.zza * 0.5);
	}

	@Override
	protected float getRiddenSpeed(Player rider) {
		return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.85f;
	}

	/** On its right shoulder. */
	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, yBodyRot);
		Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
		double scale = getScale();
		Vec3 seat = position().add(right.scale(0.82 * scale)).add(ahead.scale(-0.05 * scale));
		moveFunction.accept(passenger, seat.x, seat.y + 2.72 * scale - 0.55, seat.z);
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (!level().isClientSide) {
			RideEntity.releaseKeys(passenger);
		}
	}

	/** Its owner cannot hurt it, and neither can the ground it is made of. */
	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return super.isInvulnerableTo(source) || source.getEntity() != null && source.getEntity() == getOwner()
				|| source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CACTUS) || tickCount < RISE_TICKS && !source.is(DamageTypes.GENERIC_KILL);
	}

	@Override
	public boolean causeFallDamage(float distance, float share, DamageSource source) {
		return false;
	}

	/** It has no lungs. */
	@Override
	protected int decreaseAirSupply(int air) {
		return air;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected boolean shouldDropLoot() {
		return false;
	}

	@Override
	public boolean shouldDropExperience() {
		return false;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		play(ModSounds.GOLEM_STEP, 0.6f, 0.9f);
	}

	@Override
	@Nullable
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.GOLEM_HURT;
	}

	@Override
	@Nullable
	protected SoundEvent getDeathSound() {
		return ModSounds.GOLEM_CRUMBLE;
	}

	/** It falls apart at once. */
	@Override
	protected void tickDeath() {
		if (!level().isClientSide && !isRemoved()) {
			remove(RemovalReason.KILLED);
		}
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide && !isRemoved()) {
			ejectPassengers();
			if (reason.shouldDestroy() && getOwner() instanceof ServerPlayer owner) {
				BendingManager.startCooldown(owner, Abilities.GOLEM);
			}
		}
		super.remove(reason);
	}

	private void play(SoundEvent sound, float volume, float pitch) {
		level().playSound(null, getX(), getY(), getZ(), sound, getSoundSource(), volume, (pitch + 0.1f * (random.nextFloat() - 0.5f)) / (1.0f + 0.25f * size));
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(3.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(GROUND, Blocks.DIRT.defaultBlockState());
		builder.define(OWNER, Optional.empty());
		builder.define(HELD, true);
		builder.define(BLOW_START, 0);
		builder.define(BLOW, 0);
	}

	public enum Blow {
		RIGHT, LEFT, SLAM
	}
}
