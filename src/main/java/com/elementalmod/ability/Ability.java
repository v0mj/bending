package com.elementalmod.ability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** One bending move. Cost and cooldown are enforced by BendingManager before cast() runs. */
public abstract class Ability {
	private final ResourceLocation id;
	private final int waterCost;
	private final int cooldownTicks;

	protected Ability(ResourceLocation id, int waterCost, int cooldownTicks) {
		this.id = id;
		this.waterCost = waterCost;
		this.cooldownTicks = cooldownTicks;
	}

	public ResourceLocation id() {
		return id;
	}

	public int waterCost() {
		return waterCost;
	}

	public int cooldownTicks() {
		return cooldownTicks;
	}

	/**
	 * Ends this move if the player is in the middle of it, instead of casting it again. Returns whether it
	 * did. Runs on the server only, before cost and cooldown are checked.
	 */
	public boolean stop(ServerPlayer player) {
		return false;
	}

	/** Runs on the server only. Returns false if nothing happened, which then costs nothing. */
	public abstract boolean cast(ServerPlayer player);
}
