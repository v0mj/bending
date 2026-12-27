package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * Eight arms of water around a player. They walk along and lash out at whoever comes close. The server
 * picks the targets and decides the hits; the client chooses which arm strikes and draws everything.
 */
public class OctopusEntity extends Entity {
	/** Ticks from the start of a lash until it lands. */
	public static final int LASH_TICKS = 4;

	private static final double REACH = 5.0;
	private static final double REACH_UPRIGHT = 3.0;
	/** Whoever got farther away than this before the lash lands has dodged it. */
	private static final double DODGE_DISTANCE = 6.5;
	/** What Long Arms adds to both. */
	private static final double LONGER_REACH = 2.0;
	private static final int RISE_TICKS = 16;
	private static final int LASH_INTERVAL_TICKS = 6;
	/** Ticks before the same target can be struck again. */
	private static final int TARGET_INTERVAL_TICKS = 14;
	private static final float DAMAGE = 4.0f;
	private static final float DAMAGE_PLAYER = 2.5f;
	private static final double KNOCKBACK = 0.75;
	private static final int UPKEEP_INTERVAL_TICKS = 10;
	private static final int UPKEEP = 3;
	private static final int LASH_COST = 1;

	private static final EntityDataAccessor<Integer> OWNER =
			SynchedEntityData.defineId(OctopusEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TARGET =
			SynchedEntityData.defineId(OctopusEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> LASHES =
			SynchedEntityData.defineId(OctopusEntity.class, EntityDataSerializers.INT);

	/** Target id to the tick of the last lash at it. */
	private final Map<Integer, Integer> lastLashes = new HashMap<>();
	private int lashStart = -LASH_INTERVAL_TICKS;

	public OctopusEntity(EntityType<? extends OctopusEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public OctopusEntity(Level level, LivingEntity owner) {
		this(ModEntities.OCTOPUS, level);
		setPos(owner.position());
		entityData.set(OWNER, owner.getId());
	}

	@Nullable
	public LivingEntity owner() {
		return level().getEntity(entityData.get(OWNER)) instanceof LivingEntity living ? living : null;
	}

	/** The one that the latest lash is aimed at. */
	@Nullable
	public Entity target() {
		return level().getEntity(entityData.get(TARGET));
	}

	/** How many lashes there have been. The client starts one whenever this changes. */
	public int lashes() {
		return entityData.get(LASHES);
	}

	/** The arms around this player, or null if there are none. */
	@Nullable
	public static OctopusEntity around(Player player) {
		return player.level().getEntitiesOfClass(OctopusEntity.class, player.getBoundingBox().inflate(8.0),
				octopus -> octopus.owner() == player).stream().findFirst().orElse(null);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator() || owner.isPassenger()
				|| tickCount % UPKEEP_INTERVAL_TICKS == 0 && !BendingManager.payUpkeep(owner, UPKEEP, Skill.LONG_EMBRACE)) {
			collapse();
			return;
		}
		setPos(owner.position());
		int sinceLash = tickCount - lashStart;
		if (sinceLash == LASH_TICKS) {
			land(owner);
		} else if (tickCount >= RISE_TICKS && sinceLash >= LASH_INTERVAL_TICKS) {
			lashOut(owner);
		}
	}

	/** Lets the water fall. The cooldown starts now, not when the arms were raised. */
	public void collapse() {
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.OCTOPUS);
		}
		level().playSound(null, getX(), getY(), getZ(), ModSounds.WATER_HIT, SoundSource.PLAYERS, 1.0f, 0.8f);
		discard();
	}

	/** Aims at whoever has been left alone for the longest, and among those at the closest. */
	private void lashOut(ServerPlayer owner) {
		LivingEntity target = level().getEntitiesOfClass(LivingEntity.class,
				owner.getBoundingBox().inflate(REACH + longer(owner), REACH_UPRIGHT, REACH + longer(owner)), other -> canStrike(owner, other)).stream()
				.min(Comparator.<LivingEntity>comparingInt(other -> lastLashes.getOrDefault(other.getId(), Integer.MIN_VALUE))
						.thenComparingDouble(owner::distanceToSqr)).orElse(null);
		if (target == null || !BendingManager.pay(owner, LASH_COST)) {
			return;
		}
		lashStart = tickCount;
		lastLashes.values().removeIf(tick -> tickCount - tick > TARGET_INTERVAL_TICKS);
		lastLashes.put(target.getId(), tickCount);
		entityData.set(TARGET, target.getId());
		entityData.set(LASHES, lashes() + 1);
		level().playSound(null, getX(), getY() + 1.0, getZ(), ModSounds.OCTOPUS_LASH, SoundSource.PLAYERS,
				0.8f, 0.9f + random.nextFloat() * 0.25f);
	}

	private static double longer(ServerPlayer owner) {
		return BendingManager.has(owner, Skill.LONG_ARMS) ? LONGER_REACH : 0.0;
	}

	private boolean canStrike(ServerPlayer owner, LivingEntity other) {
		return other != owner && other.isAlive() && other.isAttackable() && !other.isInvulnerable() && !other.isSpectator()
				&& !(other instanceof ArmorStand) && !MirrorEntity.isOwn(owner, other)
				// Teammates and the owner's pets are safe.
				&& !owner.isAlliedTo(other) && !other.isAlliedTo(owner)
				&& !(other instanceof Player player && (player.isCreative() || !owner.canHarmPlayer(player)))
				&& other.distanceTo(owner) < REACH + longer(owner)
				&& tickCount - lastLashes.getOrDefault(other.getId(), -TARGET_INTERVAL_TICKS) >= TARGET_INTERVAL_TICKS
				&& owner.hasLineOfSight(other)
				// Someone who is held cannot be pushed away, so the arms would never stop.
				&& !Targeting.isHeld(other);
	}

	private void land(ServerPlayer owner) {
		if (!(target() instanceof LivingEntity target) || !target.isAlive() || target.distanceTo(owner) > DODGE_DISTANCE + longer(owner)) {
			return;
		}
		target.clearFire();
		if (target.hurt(damageSources().thrown(this, owner), target instanceof Player ? DAMAGE_PLAYER : DAMAGE)) {
			target.knockback(KNOCKBACK, owner.getX() - target.getX(), owner.getZ() - target.getZ());
		}
		level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.WATER_HIT, SoundSource.PLAYERS,
				0.7f, 1.2f + random.nextFloat() * 0.2f);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OWNER, 0);
		builder.define(TARGET, 0);
		builder.define(LASHES, 0);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
