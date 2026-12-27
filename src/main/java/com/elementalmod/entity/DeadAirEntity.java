package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Air that stands still and carries no sound. Planted on the ground it swallows every sound in it, and who
 * stands in it hears nothing. Around a head it makes only that one deaf. Every client gets it, because
 * sounds are played there, but only the owner's client draws it.
 */
public class DeadAirEntity extends WindEntity {
	private static final float RADIUS = 8.0f;
	private static final float DEEP_RADIUS = 12.0f;
	private static final float LONG_SHARE = 1.5f;
	public static final int FORM_TICKS = 10;

	private static final int PLANTED_TICKS = 1200;
	private static final int HEAD_TICKS = 400;
	/** Over this many blocks the silence begins at the edge. */
	private static final double EDGE = 1.5;
	/** The ears of whoever wears it are this close to its middle. */
	private static final double HEAD_REACH = 1.0;
	/** Cosine of the angle within which the deaf still notice somebody, because they see them. */
	private static final double IN_VIEW = 0.2;

	private static final EntityDataAccessor<Integer> TARGET =
			SynchedEntityData.defineId(DeadAirEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> SIZE =
			SynchedEntityData.defineId(DeadAirEntity.class, EntityDataSerializers.FLOAT);

	/** All fields on the server. Mobs ask for them very often, so there is no searching the world. */
	private static final Set<DeadAirEntity> FIELDS = ConcurrentHashMap.newKeySet();

	public DeadAirEntity(EntityType<? extends DeadAirEntity> type, Level level) {
		super(type, level);
		// Or everybody could see its outline with F3 and B.
		setInvisible(true);
	}

	/** Planted on the ground. */
	public DeadAirEntity(Level level, LivingEntity owner, Vec3 place) {
		this(ModEntities.DEAD_AIR, level);
		setOwner(owner);
		setPos(place);
		entityData.set(SIZE, BendingManager.has(owner, Skill.DEEP_SILENCE) ? DEEP_RADIUS : RADIUS);
	}

	/** Around somebody's head. */
	public DeadAirEntity(Level level, LivingEntity owner, LivingEntity target) {
		this(level, owner, target.getEyePosition());
		entityData.set(TARGET, target.getId());
	}

	/** The field of this kind that a player has out, or null. */
	@Nullable
	public static DeadAirEntity of(ServerPlayer owner, boolean aroundHead) {
		return FIELDS.stream().filter(field -> !field.isRemoved() && field.owner() == owner && field.isAroundHead() == aroundHead)
				.findFirst().orElse(null);
	}

	/** Whether something that listens at one place misses what happens at another. For wardens and sculk. */
	public static boolean swallows(ServerLevel level, Vec3 sound, @Nullable Vec3 listener) {
		return FIELDS.stream().anyMatch(field -> !field.isRemoved() && field.level() == level
				&& (field.silenceAt(sound) > 0.5f || listener != null && (field.silenceAt(listener) > 0.5f
				|| field.isAroundHead() && field.position().closerThan(listener, HEAD_REACH))));
	}

	/** Whether a mob does not notice somebody, because it cannot hear them and does not look their way. */
	public static boolean isUnnoticed(LivingEntity mob, LivingEntity target) {
		if (FIELDS.isEmpty() || !(mob instanceof Mob) || mob.getLastHurtByMob() == target
				|| FIELDS.stream().noneMatch(field -> !field.isRemoved() && field.level() == mob.level() && field.silenceFor(mob) > 0.5f)) {
			return false;
		}
		Vec3 way = target.getEyePosition().subtract(mob.getEyePosition()).normalize();
		return way.dot(Vec3.directionFromRotation(0.0f, mob.getYHeadRot())) < IN_VIEW;
	}

	public static void reset() {
		FIELDS.clear();
	}

	/** Of the field on the ground, in blocks. */
	public float radius() {
		return entityData.get(SIZE);
	}

	public boolean isAroundHead() {
		return entityData.get(TARGET) != 0;
	}

	/** Whose head it is around, or null. */
	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	/** How much of a sound at this place is swallowed, 0 to 1. A field around a head lets all sounds out. */
	public float silenceAt(Vec3 place) {
		if (isAroundHead()) {
			return 0.0f;
		}
		return grown() * (float) Mth.clamp((radius() - position().distanceTo(place)) / EDGE + 0.5, 0.0, 1.0);
	}

	/** How deaf it makes somebody, 0 to 1. */
	public float silenceFor(Entity listener) {
		return isAroundHead() ? listener == target() ? grown() : 0.0f : silenceAt(listener.getEyePosition());
	}

	private float grown() {
		return Math.min(1.0f, tickCount / (float) FORM_TICKS);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		FIELDS.removeIf(Entity::isRemoved);
		FIELDS.add(this);
		LivingEntity target = target();
		boolean worn = isAroundHead();
		if (owner() == null || !owner().isAlive() || tickCount > (worn ? HEAD_TICKS : PLANTED_TICKS) * (BendingManager.has(owner(), Skill.LONG_SILENCE) ? LONG_SHARE : 1.0f)
				|| worn && (target == null || !target.isAlive() || target.isSpectator())) {
			end();
			return;
		}
		if (worn) {
			setPos(target.getEyePosition());
			forget(target);
		} else {
			level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(radius())).forEach(DeadAirEntity::forget);
		}
	}

	private static void forget(LivingEntity deaf) {
		if (deaf instanceof Mob mob && mob.getTarget() != null && isUnnoticed(mob, mob.getTarget())) {
			mob.setTarget(null);
		}
	}

	public void end() {
		if (owner() instanceof ServerPlayer owner) {
			// Nobody else may hear that there was something.
			owner.playNotifySound(ModSounds.DEAD_AIR_END, SoundSource.PLAYERS, 0.5f, 1.2f);
		}
		discard();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(SIZE, RADIUS);
	}
}
