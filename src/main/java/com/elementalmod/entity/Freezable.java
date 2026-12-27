package com.elementalmod.entity;

/** What every living entity can do since Freeze: stand still inside of ice. LivingEntityMixin adds it. */
public interface Freezable {
	/** Keeps it frozen until the next tick. Called again and again by the ice around it, on both sides. */
	void elementalmod$keepFrozen();

	boolean elementalmod$isFrozen();
}
