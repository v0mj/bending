package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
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
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Somebody who digs along under the ground. The entity itself stays on the surface, where the earth
 * bulges up, and carries them deep enough that only their eyes are above it. Nobody can see or hurt them
 * there. In the end they break out and throw everyone around into the air.
 */
public class MoleEntity extends RideEntity implements BentEarth {
	/** So long the player takes to vanish in the ground. */
	public static final int DIVE_TICKS = 7;
	/** They cannot come out sooner than this. */
	public static final int SOONEST_TICKS = 12;
	/** How far below the surface the feet are. */
	private static final double DEPTH = 1.2;
	public static final double SPEED = 0.52;
	private static final double SPEED_FAST = 0.66;
	private static final double GRIP = 0.2;
	private static final double DRAG = 0.25;
	private static final int DIG_TICKS = 140;
	private static final int DIG_TICKS_LONG = 240;
	private static final double BURST_RADIUS = 3.0;
	private static final double BURST_RADIUS_WIDE = 4.6;
	private static final double LEAP = 0.95;
	private static final float DAMAGE = 9.0f;
	private static final float PLAYER_SHARE = 0.55f;
	private static final float EDGE_SHARE = 0.5f;
	private static final int STONE_SKIN_TICKS = 120;
	private static final double LOSE_RANGE = 32.0;

	private static final EntityDataAccessor<BlockState> GROUND = SynchedEntityData.defineId(MoleEntity.class, EntityDataSerializers.BLOCK_STATE);
	/** What the rider has learned. Their client moves the mole, so it has to know. */
	private static final EntityDataAccessor<Boolean> FASTER = SynchedEntityData.defineId(MoleEntity.class, EntityDataSerializers.BOOLEAN);

	public MoleEntity(EntityType<? extends MoleEntity> type, Level level) {
		super(type, level);
	}

	public MoleEntity(LivingEntity rider, BlockState ground) {
		super(ModEntities.MOLE, rider.level(), rider);
		entityData.set(GROUND, ground);
		entityData.set(FASTER, BendingManager.has(rider, Skill.SWIFT_DIGGER));
	}

	/** Whether somebody is under the ground right now. */
	public static boolean isUnder(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof MoleEntity mole && mole.tickCount >= DIVE_TICKS;
	}

	@Override
	public BlockState ground() {
		return entityData.get(GROUND);
	}

	/** From 0 at the surface to 1 all the way down. */
	public float depth(float partialTick) {
		float share = Mth.clamp((tickCount + partialTick) / DIVE_TICKS, 0.0f, 1.0f);
		return share * share * (3.0f - 2.0f * share);
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.MOLE_BURST;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		Vec3 flat = steered(rider, entityData.get(FASTER) ? SPEED_FAST : SPEED, GRIP, DRAG);
		// Down every slope at once, or the player would hang in the air behind it.
		return flat.add(0.0, onGround() ? -0.3 : Math.max(-1.2, getDeltaMovement().y - 0.12), 0.0);
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		moveFunction.accept(passenger, getX(), getY() - DEPTH * depth(0.0f), getZ());
	}

	@Override
	protected boolean pay(ServerPlayer rider) {
		BlockState below = Ground.under(this);
		if (below == null || isInWater()) {
			return false;
		}
		entityData.set(GROUND, below);
		if (tickCount == DIVE_TICKS) {
			level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(LOSE_RANGE), mob -> mob.getTarget() == rider).forEach(mob -> mob.setTarget(null));
		}
		if (tickCount % 5 == 1) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.MOLE_DIG, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.7f + 0.2f * random.nextFloat());
		}
		return tickCount < (BendingManager.has(rider, Skill.LONG_DIG) ? DIG_TICKS_LONG : DIG_TICKS);
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (!(passenger instanceof ServerPlayer rider) || !rider.isAlive()) {
			return;
		}
		boolean wide = BendingManager.has(rider, Skill.EARTHQUAKE);
		double radius = wide ? BURST_RADIUS_WIDE : BURST_RADIUS;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), other ->
				Targeting.canHurt(rider, other) && other.distanceTo(this) < radius)) {
			float near = 1.0f - (float) (other.distanceTo(this) / radius);
			Ground.strike(this, rider, other, DAMAGE * Mth.lerp(Math.min(1.0f, 1.8f * near), EDGE_SHARE, 1.0f), PLAYER_SHARE);
			double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			if (kept > 0.0 && !Targeting.isHeld(other)) {
				Vec3 out = other.position().subtract(position()).multiply(1.0, 0.0, 1.0);
				BentEntity.push(other, out.lengthSqr() < 0.01 ? new Vec3(0.0, 0.8 * kept, 0.0) : out.normalize().scale(0.35 * kept).add(0.0, 0.8 * kept, 0.0));
			}
		}
		Ground.spray((ServerLevel) level(), ground(), position(), 60, 0.9, 1.0, 0.25);
		BendingMotion.MOLE_BURST.play(rider);
		rider.setDeltaMovement(momentum().x, LEAP, momentum().z);
		rider.hurtMarked = true;
		rider.resetFallDistance();
		rider.currentImpulseImpactPos = new Vec3(rider.getX(), level().getMinBuildHeight() - 1.0, rider.getZ());
		rider.setIgnoreFallDamageFromCurrentImpulse(true);
		if (BendingManager.has(rider, Skill.STONE_SKIN)) {
			rider.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, STONE_SKIN_TICKS, 0));
		}
		BendingManager.startCooldown(rider, Abilities.MOLE);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(GROUND, Blocks.DIRT.defaultBlockState());
		builder.define(FASTER, false);
	}
}
