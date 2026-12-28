package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Heat;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * A swarm of sparks that floats around its owner and lights up the dark. Sent off, they dive at somebody one
 * after another. Server and clients work out the place of each one from the ticks, so only the start of a
 * dive has to be told.
 */
public class FirefliesEntity extends FireEntity {
	public static final int COUNT = 14;
	private static final int ALL = (1 << COUNT) - 1;
	public static final int LASTING_TICKS = 1200;
	private static final double AIM_RANGE = 28.0;
	private static final double NEXT_RANGE = 9.0;
	private static final double LEASH = 64.0;
	/** How fast they dive, in blocks a tick. */
	private static final double SPEED = 1.25;
	private static final float DAMAGE = 1.2f;
	private static final float PLAYER_SHARE = 0.6f;

	/** One bit for each that is left. */
	private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(FirefliesEntity.class, EntityDataSerializers.INT);
	/** Those that take part in the present dive, whom it is aimed at, when it began and how long each one flies. */
	private static final EntityDataAccessor<Integer> DIVERS = SynchedEntityData.defineId(FirefliesEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(FirefliesEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DIVE_START = SynchedEntityData.defineId(FirefliesEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> FLIGHT = SynchedEntityData.defineId(FirefliesEntity.class, EntityDataSerializers.INT);

	public FirefliesEntity(EntityType<? extends FirefliesEntity> type, Level level) {
		super(type, level);
	}

	public FirefliesEntity(LivingEntity owner) {
		super(ModEntities.FIREFLIES, owner);
		setPos(owner.position());
	}

	@Nullable
	public static FirefliesEntity of(Player player) {
		return player.level().getEntitiesOfClass(FirefliesEntity.class, player.getBoundingBox().inflate(8.0),
				swarm -> swarm.owner() == player && !swarm.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isLeft(int one) {
		return (entityData.get(LEFT) >> one & 1) != 0;
	}

	public boolean isDiving() {
		return entityData.get(DIVERS) != 0;
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	/** How far one is on its dive, 0 to 1, or a negative number while it still floats. */
	public float dived(int one, float partialTick) {
		int divers = entityData.get(DIVERS);
		if ((divers >> one & 1) == 0) {
			return -1.0f;
		}
		float ticks = tickCount + partialTick - launch(divers, one);
		return ticks < 0.0f ? -1.0f : Math.min(1.0f, ticks / entityData.get(FLIGHT));
	}

	/** The tick at which one leaves. They follow each other closely. */
	private int launch(int divers, int one) {
		return entityData.get(DIVE_START) + Integer.bitCount(divers & (1 << one) - 1) * 3 / 2;
	}

	/** Sends all of them at whoever the owner looks at. Returns whether there was somebody. */
	public boolean dive(ServerPlayer owner) {
		if (isDiving()) {
			return true;
		}
		LivingEntity aimed = Targeting.aimedAt(owner, AIM_RANGE);
		if (aimed == null) {
			return false;
		}
		diveAt(aimed);
		return true;
	}

	private void diveAt(LivingEntity aimed) {
		entityData.set(TARGET, aimed.getId());
		entityData.set(DIVE_START, tickCount + 2);
		entityData.set(FLIGHT, Mth.clamp((int) Math.round(aimed.distanceTo(this) / SPEED), 5, 22));
		entityData.set(DIVERS, entityData.get(LEFT));
		play(ModSounds.FIREFLIES_DIVE, 1.0f, 1.2f);
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator() || entityData.get(LEFT) == 0 || tickCount > LASTING_TICKS && !isDiving()) {
			end();
			return;
		}
		if (isDiving()) {
			strike(player);
		}
	}

	private void strike(ServerPlayer owner) {
		int divers = entityData.get(DIVERS);
		int left = entityData.get(LEFT);
		LivingEntity target = target();
		if (target == null || !target.isAlive() || target.distanceTo(owner) > LEASH) {
			// Those on their way burn out. The others look for somebody else, or stay.
			for (int one = 0; one < COUNT; one++) {
				if ((divers >> one & 1) != 0 && tickCount >= launch(divers, one)) {
					left &= ~(1 << one);
				}
			}
			entityData.set(LEFT, left);
			entityData.set(DIVERS, 0);
			LivingEntity next = target == null || left == 0 ? null : level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(NEXT_RANGE),
					other -> canHurt(owner, other) && owner.hasLineOfSight(other)).stream().min(Comparator.comparingDouble(target::distanceToSqr)).orElse(null);
			if (next != null) {
				diveAt(next);
			}
			return;
		}
		for (int one = 0; one < COUNT; one++) {
			if ((divers & left & 1 << one) != 0 && tickCount >= launch(divers, one) + entityData.get(FLIGHT)) {
				left &= ~(1 << one);
				// They come faster than the game lets the same creature be hurt.
				target.invulnerableTime = 0;
				Heat.strike(this, owner, target, DAMAGE, PLAYER_SHARE, 2.0f);
				level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.FIREFLIES_HIT, net.minecraft.sounds.SoundSource.PLAYERS,
						0.6f, 1.1f + 0.5f * random.nextFloat());
			}
		}
		entityData.set(LEFT, left);
		if ((divers & left) == 0) {
			entityData.set(DIVERS, 0);
		}
	}

	private void end() {
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.FIREFLIES);
		}
		play(ModSounds.FIREFLIES_END, 0.6f, 1.2f);
		discard();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LEFT, ALL);
		builder.define(DIVERS, 0);
		builder.define(TARGET, 0);
		builder.define(DIVE_START, 0);
		builder.define(FLIGHT, 10);
	}
}
