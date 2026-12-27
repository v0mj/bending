package com.elementalmod.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Bent wind. The server moves it and decides what it does; the client only draws it. */
public abstract class WindEntity extends Entity {
	private static final EntityDataAccessor<Integer> OWNER =
			SynchedEntityData.defineId(WindEntity.class, EntityDataSerializers.INT);

	private int lerpSteps;
	private Vec3 lerpTarget = Vec3.ZERO;

	protected WindEntity(EntityType<? extends WindEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	protected void setOwner(LivingEntity owner) {
		entityData.set(OWNER, owner.getId());
	}

	@Nullable
	public LivingEntity owner() {
		return level().getEntity(entityData.get(OWNER)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide && lerpSteps > 0) {
			setPos(position().lerp(lerpTarget, 1.0 / lerpSteps--));
		}
	}

	/** Whether wind of this owner may hurt someone. It spares teammates and the owner's own pets. */
	protected static boolean canHurt(LivingEntity owner, LivingEntity target) {
		return target != owner && target.isAlive() && target.isAttackable() && !target.isSpectator() && !owner.isAlliedTo(target)
				&& !(target instanceof OwnableEntity pet && owner.equals(pet.getOwner()))
				&& !(target instanceof Player other && (other.isCreative() || owner instanceof Player player && !player.canHarmPlayer(other)));
	}

	/** Throws someone away with a gust. Whoever is hard to knock back flies less far. */
	protected static void blowAway(Entity target, Vec3 velocity) {
		double share = target instanceof LivingEntity living ? 1.0 - living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 1.0;
		if (share <= 0.0) {
			return;
		}
		push(target, velocity.scale(share));
		if (target.level() instanceof ServerLevel level) {
			Vec3 middle = target.getBoundingBox().getCenter();
			level.sendParticles(ParticleTypes.GUST, middle.x, middle.y, middle.z, 1, 0.0, 0.0, 0.0, 0.0);
			level.sendParticles(ParticleTypes.SMALL_GUST, middle.x, middle.y, middle.z, 6, 0.5, 0.5, 0.5, 0.0);
		}
	}

	/** Players move themselves, so they have to be told about a new velocity. */
	protected static void push(Entity target, Vec3 velocity) {
		target.setDeltaMovement(velocity);
		target.hasImpulse = true;
		target.hurtMarked = target instanceof ServerPlayer;
	}

	protected void play(SoundEvent sound, float volume, float pitch) {
		level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch + 0.1f * (random.nextFloat() - 0.5f));
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		lerpTarget = new Vec3(x, y, z);
		lerpSteps = steps;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OWNER, 0);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
