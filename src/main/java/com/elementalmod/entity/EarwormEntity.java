package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Resonance;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Earworm. A tune that somebody cannot get out of their head. As long as it plays they attack nobody and only sway to it.
 * With the last note it bursts.
 */
public class EarwormEntity extends SoundEntity implements Holder {
	/** One note. The body sways once to each side in two of them. */
	public static final int BEAT_TICKS = 8;
	public static final int FADE_TICKS = 10;
	private static final int NOTES = 13;
	private static final int NOTES_PLAYER = 7;
	/** What Stuck Tune adds. */
	private static final int STUCK_NOTES = 5;
	private static final int STUCK_NOTES_PLAYER = 2;
	/** In half tones above the deepest note of a note block. A short tune is only the end of it. */
	private static final int[] TUNE = {13, 10, 6, 10, 13, 15, 13, 10, 8, 11, 8, 6, 5, 8, 10, 13, 18, 13};
	private static final float DAMAGE = 11.0f;
	private static final double MAX_OWNER_DISTANCE = 48.0;
	/** Catchy: how far it gets. Each time only half of the tune is left. */
	private static final double CATCHY_RANGE = 8.0;
	private static final int CATCHY_JUMPS = 2;

	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(EarwormEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> LENGTH = SynchedEntityData.defineId(EarwormEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(EarwormEntity.class, EntityDataSerializers.BOOLEAN);

	private int burstTicks;
	private int jumps = CATCHY_JUMPS;

	public EarwormEntity(EntityType<? extends EarwormEntity> type, Level level) {
		super(type, level);
	}

	public EarwormEntity(LivingEntity owner, LivingEntity target) {
		super(ModEntities.EARWORM, owner);
		setPos(target.position());
		boolean stuck = BendingManager.has(owner, Skill.STUCK_TUNE);
		entityData.set(TARGET, target.getId());
		entityData.set(LENGTH, BEAT_TICKS * (target instanceof Player ? NOTES_PLAYER + (stuck ? STUCK_NOTES_PLAYER : 0) : NOTES + (stuck ? STUCK_NOTES : 0)));
	}

	/** Whether a tune is stuck in the head of somebody, so that they can do nothing else. */
	public static boolean isIn(LivingEntity target) {
		return !target.level().getEntitiesOfClass(EarwormEntity.class, target.getBoundingBox().inflate(4.0), tune -> tune.isHolding(target)).isEmpty();
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	public boolean hasBurst() {
		return entityData.get(BURST);
	}

	public int burstTicks() {
		return burstTicks;
	}

	/** How much of the tune is over, 0 to 1. */
	public float played(float partialTick) {
		return hasBurst() ? 1.0f : Mth.clamp((tickCount + partialTick) / entityData.get(LENGTH), 0.0f, 1.0f);
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return !hasBurst() && target() == target;
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity target = target();
		if (target != null && !hasBurst()) {
			setPos(target.position());
		}
		if (hasBurst()) {
			burstTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		if (hasBurst()) {
			if (burstTicks > FADE_TICKS) {
				discard();
			}
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || target == null || !target.isAlive() || target.isSpectator()
				|| owner.distanceTo(target) > MAX_OWNER_DISTANCE || Resonance.isDeaf(target)) {
			discard();
			return;
		}
		if (tickCount >= entityData.get(LENGTH)) {
			burst(owner, target);
			return;
		}
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
			mob.setTarget(null);
			mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
			mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
		}
		if (tickCount % BEAT_TICKS == 1) {
			int notesLeft = (entityData.get(LENGTH) - tickCount) / BEAT_TICKS;
			sing(TUNE[Math.max(0, TUNE.length - 2 - notesLeft)], 0.9f);
			sway(target, tickCount / BEAT_TICKS % 2 == 0 ? 1.0 : -1.0);
		}
	}

	private void sing(int note, float volume) {
		level().playSound(null, getX(), getY() + 1.0, getZ(), ModSounds.EARWORM_NOTE, SoundSource.PLAYERS, volume, (float) Math.pow(2.0, (note - 12) / 12.0));
	}

	/** A small step to the side, on the beat. */
	private static void sway(LivingEntity target, double side) {
		if (target instanceof Mob && target.onGround()) {
			Vec3 ahead = Vec3.directionFromRotation(0.0f, target.yBodyRot);
			push(target, new Vec3(-ahead.z * side * 0.17, 0.0, ahead.x * side * 0.17));
		}
	}

	private void burst(ServerPlayer owner, LivingEntity target) {
		entityData.set(BURST, true);
		sing(TUNE[TUNE.length - 1], 1.4f);
		sing(TUNE[TUNE.length - 1] - 12, 1.4f);
		play(ModSounds.EARWORM_BURST, 1.2f, 1.0f);
		Resonance.strike(this, owner, target, DAMAGE);
		if (jumps > 0 && BendingManager.has(owner, Skill.CATCHY)) {
			spread(owner, target);
		}
	}

	private void spread(ServerPlayer owner, LivingEntity from) {
		level().getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(CATCHY_RANGE), other -> other != from && Targeting.canHold(owner, other)
						&& canHurt(owner, other) && !Resonance.isDeaf(other) && other.distanceTo(from) < CATCHY_RANGE && from.hasLineOfSight(other))
				.stream().min(Comparator.comparingDouble(from::distanceToSqr)).ifPresent(other -> {
					EarwormEntity next = new EarwormEntity(owner, other);
					next.jumps = jumps - 1;
					next.entityData.set(LENGTH, Math.min(next.entityData.get(LENGTH), Math.max(2, entityData.get(LENGTH) / BEAT_TICKS / 2) * BEAT_TICKS));
					level().addFreshEntity(next);
				});
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(LENGTH, BEAT_TICKS * NOTES);
		builder.define(BURST, false);
	}
}
