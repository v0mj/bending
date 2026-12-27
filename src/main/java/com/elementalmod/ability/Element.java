package com.elementalmod.ability;

import java.util.Locale;

/** What a move bends. Each element has moves and a look of its own. */
public enum Element {
	WATER, WIND;

	/** Name in translation keys and textures. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Air is everywhere, so wind never runs out. Water has to be carried. */
	public boolean hasMeter() {
		return this == WATER;
	}

	public Element next() {
		return values()[(ordinal() + 1) % values().length];
	}
}