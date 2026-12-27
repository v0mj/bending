package com.elementalmod.ability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * A move that grows while its key is held and happens when the key is let go. A tap costs cost().
 * BendingManager takes the rest bit by bit while the move grows, and stops the growth when the
 * meter is empty.
 */
public abstract class ChargedAbility extends Ability {
	private final int maxCost;
	private final int chargeTicks;

	protected ChargedAbility(ResourceLocation id, int cost, int maxCost, int cooldownTicks, int chargeTicks) {
		super(id, cost, cooldownTicks);
		this.maxCost = maxCost;
		this.chargeTicks = chargeTicks;
	}

	/** What the move costs in total when it is fully grown. */
	public int maxCost() {
		return maxCost;
	}

	/** Ticks of growth from a tap to full size. */
	public int chargeTicks() {
		return chargeTicks;
	}

	/** Runs on the server only. The charge goes from 0 for a tap to 1 for fully grown. */
	public abstract void release(ServerPlayer player, float charge);

	@Override
	public final boolean cast(ServerPlayer player) {
		release(player, 0.0f);
		return true;
	}
}
