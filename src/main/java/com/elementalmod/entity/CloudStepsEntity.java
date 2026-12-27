package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * As long as this is with a player, every jump in mid-air puts a cloud under their feet. Their own client
 * jumps, the server counts the steps and makes the clouds. Ground gives all steps back, a cloud does not.
 */
public class CloudStepsEntity extends WindEntity {
	public static final int STEPS = 8;
	/** Speed upward from a cloud, enough for a bit over two blocks. */
	public static final double JUMP = 0.6;
	private static final int LASTING_TICKS = 500;
	private static final int PAUSE_TICKS = 3;

	private static final EntityDataAccessor<Integer> LEFT =
			SynchedEntityData.defineId(CloudStepsEntity.class, EntityDataSerializers.INT);

	private int lastStep;

	public CloudStepsEntity(EntityType<? extends CloudStepsEntity> type, Level level) {
		super(type, level);
	}

	public CloudStepsEntity(LivingEntity owner) {
		this(ModEntities.CLOUD_STEPS, owner.level());
		setOwner(owner);
		setPos(owner.position());
	}

	@Nullable
	public static CloudStepsEntity of(Player player) {
		return player.level().getEntitiesOfClass(CloudStepsEntity.class, player.getBoundingBox().inflate(10.0),
				steps -> steps.owner() == player && !steps.isRemoved()).stream().findFirst().orElse(null);
	}

	/** Steps left until the player touches the ground again. */
	public int left() {
		return entityData.get(LEFT);
	}

	/** Whether somebody is in the air in a way that lets them step on a cloud. */
	public static boolean canStep(Player player) {
		return player.isAlive() && !player.onGround() && !player.isPassenger() && !player.isInWater() && !player.isInLava()
				&& !player.onClimbable() && !player.isFallFlying() && !player.getAbilities().flying && !player.isSpectator();
	}

	/** The player has jumped off the air. */
	public void step(ServerPlayer player) {
		if (left() <= 0 || tickCount - lastStep < PAUSE_TICKS || !canStep(player)) {
			return;
		}
		lastStep = tickCount;
		entityData.set(LEFT, left() - 1);
		player.resetFallDistance();
		level().addFreshEntity(new CloudEntity(player, player.getX(), player.getY() - 0.05, player.getZ()));
		BendingMotion.CLOUD_STEP.play(player);
		play(ModSounds.CLOUD_STEP, 0.7f, 1.0f + 0.07f * (STEPS - left()));
	}

	/** The cooldown starts now. */
	public void end() {
		if (owner() instanceof ServerPlayer player) {
			BendingManager.startCooldown(player, Abilities.CLOUD_STEPS);
		}
		play(ModSounds.CLOUD_STEPS_END, 0.6f, 1.3f);
		discard();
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
		if (owner == null || !owner.isAlive() || owner.isSpectator() || tickCount > LASTING_TICKS) {
			end();
			return;
		}
		// Clouds vanish below the feet, and that must not hurt.
		owner.resetFallDistance();
		if (left() < STEPS && (owner.isInWater() || owner.isPassenger() || owner.onGround() && !isOnCloud(owner))) {
			entityData.set(LEFT, STEPS);
		}
	}

	private boolean isOnCloud(LivingEntity owner) {
		return !level().getEntitiesOfClass(CloudEntity.class, owner.getBoundingBox().inflate(0.1, 0.3, 0.1)).isEmpty();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LEFT, STEPS);
	}
}
