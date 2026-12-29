package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Blood;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Somebody's heart in the fist of its owner. They hang in the air until the fist opens. */
public class HeartstopEntity extends BentEntity implements Holder, BentBlood {
	/** When the heart beats. The beats come faster and faster. */
	private static final int[] BEATS = {10, 27, 41, 53, 63, 71, 78};
	public static final int LAST_BEAT = BEATS[BEATS.length - 1];
	/** Players get away before the last ones. */
	private static final int LAST_BEAT_PLAYER = BEATS[3];
	private static final int FLING_DELAY = 4;
	private static final double LIFT = 1.4;
	private static final double LIFT_SPEED = 0.26;
	private static final double MAX_OWNER_DISTANCE = 32.0;
	private static final double FLING_SPEED = 1.5;
	private static final float BEAT_DAMAGE = 2.5f;
	private static final float FLING_DAMAGE = 3.0f;
	private static final float CRUSHING_DAMAGE = 8.0f;
	/** Without any more water the fist opens after this. */
	private static final int PATIENCE_TICKS = 12;

	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(HeartstopEntity.class, EntityDataSerializers.INT);

	private boolean letGo;
	private float charge;
	private int lastGrowth;

	public HeartstopEntity(EntityType<? extends HeartstopEntity> type, Level level) {
		super(type, level);
	}

	public HeartstopEntity(LivingEntity owner, LivingEntity target) {
		this(ModEntities.HEARTSTOP, owner.level());
		setOwner(owner);
		setPos(target.position());
		entityData.set(TARGET, target.getId());
	}

	@Nullable
	public static HeartstopEntity of(Player player) {
		return player.level().getEntitiesOfClass(HeartstopEntity.class, player.getBoundingBox().inflate(MAX_OWNER_DISTANCE + 4.0),
				heart -> heart.owner() == player && !heart.isRemoved()).stream().findFirst().orElse(null);
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return target() == target;
	}

	/** How hard the last beat still is, from 1 at the beat itself down to 0. */
	public static float beat(float ticks) {
		float strength = 0.0f;
		for (int beat : BEATS) {
			if (ticks >= beat) {
				strength = (float) Math.exp((beat - ticks) * 0.42);
			}
		}
		return strength;
	}

	public static boolean isBeat(int tick) {
		for (int beat : BEATS) {
			if (beat == tick) {
				return true;
			}
		}
		return false;
	}

	/** Called while the key is held. The charge stands still when the water has run out. */
	public void sustain(float newCharge) {
		if (newCharge > charge || newCharge == 1.0f) {
			lastGrowth = tickCount;
		}
		charge = newCharge;
	}

	public void letGo() {
		letGo = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity target = target();
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || target == null || !target.isAlive() || target.isSpectator()
				|| owner.distanceTo(target) > MAX_OWNER_DISTANCE) {
			discard();
			return;
		}
		if (tickCount == 1) {
			target.stopRiding();
		}
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
		target.resetFallDistance();
		Vec3 way = position().add(0.0, LIFT + 0.1 * Math.sin(tickCount * 0.2), 0.0).subtract(target.position());
		push(target, way.normalize().scale(Math.min(LIFT_SPEED, way.length() * 0.5)));
		if (isBeat(tickCount)) {
			Blood.strike(this, owner, target, BEAT_DAMAGE);
			// The force of the blow must not throw them out of the hold.
			push(target, Vec3.ZERO);
			level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.HEARTBEAT, SoundSource.PLAYERS, 1.6f, 0.85f + 0.006f * tickCount);
		}
		int last = target instanceof Player ? LAST_BEAT_PLAYER : LAST_BEAT;
		boolean isDry = tickCount - lastGrowth > PATIENCE_TICKS && charge < 1.0f;
		// Even a tap is one beat.
		if (tickCount >= BEATS[0] + FLING_DELAY && (letGo || isDry || tickCount >= last + FLING_DELAY) && target.isAlive()) {
			fling(owner, target);
		}
	}

	private void fling(ServerPlayer owner, LivingEntity target) {
		Blood.strike(this, owner, target, BendingManager.has(owner, Skill.CRUSHING_FIST) ? CRUSHING_DAMAGE : FLING_DAMAGE);
		push(target, owner.getLookAngle().scale(FLING_SPEED).add(0.0, 0.25, 0.0));
		BendingMotion.HEARTSTOP_FLING.play(owner);
		level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.HEARTSTOP_FLING, SoundSource.PLAYERS, 1.0f, 1.0f);
		discard();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
	}
}
