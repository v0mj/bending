package com.elementalmod.ability;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;

/**
 * A special art within an element. It has slots and a look of its own, but shares the meter, the level and the
 * skills of its element.
 */
public enum SubBending {
	BLOOD(Element.WATER);

	private final Element element;

	SubBending(Element element) {
		this.element = element;
	}

	public Element element() {
		return element;
	}

	/** Name in translation keys and textures. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The one that belongs to an element, or null if there is none yet. */
	@Nullable
	public static SubBending of(Element element) {
		return Arrays.stream(values()).filter(sub -> sub.element == element).findFirst().orElse(null);
	}
}
