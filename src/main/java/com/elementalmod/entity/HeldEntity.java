package com.elementalmod.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** What gathers at the hand of somebody while they hold the key, and flies off when they let go. */
public abstract class HeldEntity extends BentEntity {
	private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(HeldEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> LET_GO = SynchedEntityData.defineId(HeldEntity.class, EntityDataSerializers.BOOLEAN);
	/** Ticks since it was let go. Each side counts for itself. */
	private int flownTicks;

	protected HeldEntity(EntityType<? extends HeldEntity> type, Level level) {
		super(type, level);
	}

	/** The one that somebody still holds, or null. */
	@Nullable
	public static <T extends HeldEntity> T of(Player player, Class<T> kind) {
		return player.level().getEntitiesOfClass(kind, player.getBoundingBox().inflate(6.0),
				held -> held.owner() == player && !held.isLetGo() && !held.isRemoved()).stream().findFirst().orElse(null);
	}

	/** How far it has grown, 0 to 1. */
	public float charge() {
		return entityData.get(CHARGE);
	}

	public boolean isLetGo() {
		return entityData.get(LET_GO);
	}

	public int flownTicks() {
		return flownTicks;
	}

	public void grow(float charge) {
		entityData.set(CHARGE, charge);
	}

	public void letGo() {
		if (owner() != null) {
			aim(owner());
		}
		entityData.set(LET_GO, true);
	}

	/** Puts it where it starts from, facing where its owner looks. */
	private void aim(LivingEntity owner) {
		moveTo(owner.getX(), owner.getEyeY() - 0.35, owner.getZ(), owner.getYRot(), owner.getXRot());
	}

	protected abstract void fly(ServerPlayer owner);

	@Override
	public void tick() {
		super.tick();
		if (isLetGo()) {
			flownTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator()) {
			discard();
		} else if (isLetGo()) {
			fly(owner);
		} else {
			aim(owner);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(CHARGE, 0.0f);
		builder.define(LET_GO, false);
	}
}
