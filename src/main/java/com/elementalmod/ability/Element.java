package com.elementalmod.ability;

import java.util.Locale;

/** What a move bends. Each element has moves, a meter and a look of its own. */
public enum Element {
	WATER, WIND;

	/** Name in translation keys and textures. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Element next() {
		return values()[(ordinal() + 1) % values().length];
	}
}