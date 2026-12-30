package com.elementalmod.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What lasts and is made of time. */
public abstract class TimeEntity extends BentEntity implements BentTime {
	protected TimeEntity(EntityType<? extends TimeEntity> type, Level level) {
		super(type, level);
	}

	protected TimeEntity(EntityType<? extends TimeEntity> type, LivingEntity owner, Vec3 place) {
		this(type, owner.level());
		setOwner(owner);
		setPos(place);
	}

	/** The one of a kind that belongs to a player, or null. */
	@Nullable
	public static <T extends TimeEntity> T of(Player player, Class<T> kind) {
		return player.level().getEntitiesOfClass(kind, player.getBoundingBox().inflate(64.0),
				one -> one.owner() == player && !one.isRemoved() && !one.isEnding()).stream().findFirst().orElse(null);
	}

	/** Whether it only fades away any more. */
	public boolean isEnding() {
		return false;
	}

	/** Whether the one it belongs to can no longer hold it together. */
	protected boolean isAbandoned(double leash) {
		LivingEntity owner = owner();
		return owner == null || !owner.isAlive() || owner.isSpectator() || distanceTo(owner) > leash;
	}
}
