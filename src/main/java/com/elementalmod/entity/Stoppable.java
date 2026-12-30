package com.elementalmod.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What every entity can do since Time: stand still in the middle of a movement, or go on at a quarter of its speed. EntityMixin adds it. */
public interface Stoppable {
	/** How much slower everything is in a Slow Zone. */
	int SLOW = 4;

	/** Until the end of the given game time. Called again and again by whatever stops it, on both sides. */
	void elementalmod$stop(long until);

	void elementalmod$slow(long until);

	boolean elementalmod$isStopped();

	boolean elementalmod$isSlow();

	static boolean isStopped(Entity entity) {
		return ((Stoppable) entity).elementalmod$isStopped();
	}

	static boolean isSlow(Entity entity) {
		return ((Stoppable) entity).elementalmod$isSlow();
	}

	/** Stops anything until the next tick. Players keep ticking, or their connection would be lost, and only cannot move. */
	static void stop(Entity entity) {
		if (entity instanceof Player player) {
			((Freezable) player).elementalmod$keepFrozen();
			player.setDeltaMovement(Vec3.ZERO);
			player.resetFallDistance();
		} else {
			((Stoppable) entity).elementalmod$stop(entity.level().getGameTime() + 1);
		}
	}

	static void slow(Entity entity) {
		((Stoppable) entity).elementalmod$slow(entity.level().getGameTime() + 1);
	}

	/** Whether an entity has to skip this tick. */
	static boolean skips(Entity entity) {
		return !(entity instanceof Player) && (isStopped(entity) || isSlow(entity) && entity.level().getGameTime() % SLOW != 0);
	}

	/** How much of its last step an entity has made when it is drawn. Slow ones take several ticks for each. */
	static float partialTick(Entity entity, float partialTick) {
		if (entity instanceof Player) {
			return partialTick;
		}
		return isStopped(entity) ? 1.0f : isSlow(entity) ? (Math.floorMod(entity.level().getGameTime() - 1, SLOW) + partialTick) / SLOW : partialTick;
	}
}
