package com.elementalmod.ability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * A move that grows while its key is held and happens when the key is let go. A tap costs waterCost().
 * BendingManager takes the rest bit by bit while the move grows, and stops the growth when the water
 * runs out.
 */
public abstract class ChargedAbility extends Ability {
	private final int maxWaterCost;
	private final int chargeTicks;

	protected ChargedAbility(ResourceLocation id, int waterCost, int maxWaterCost, int cooldownTicks, int chargeTicks) {
		super(id, waterCost, cooldownTicks);
		this.maxWaterCost = maxWaterCost;
		this.chargeTicks = chargeTicks;
	}

	/** What the move costs in total when it is fully grown. */
	public int maxWaterCost() {
		return maxWaterCost;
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
