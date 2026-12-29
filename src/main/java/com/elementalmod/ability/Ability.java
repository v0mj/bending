package com.elementalmod.ability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** One bending move. Cost and cooldown are enforced by BendingManager before cast() runs. */
public abstract class Ability {
	private final ResourceLocation id;
	private final int cost;
	private final int cooldownTicks;

	protected Ability(ResourceLocation id, int cost, int cooldownTicks) {
		this.id = id;
		this.cost = cost;
		this.cooldownTicks = cooldownTicks;
	}

	public ResourceLocation id() {
		return id;
	}

	public Element element() {
		return Element.WATER;
	}

	/** The special art of the element that this move belongs to, or null for the element itself. */
	@Nullable
	public SubBending sub() {
		return null;
	}

	/** Whose level it raises: that of its sub bending, or else that of its element. */
	public final Art art() {
		return sub() == null ? element() : sub();
	}

	/** Taken from the meter, if the element has one. It is also the practice that a cast gives. */
	public int cost() {
		return cost;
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
