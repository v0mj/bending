package com.elementalmod.ability;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;

/**
 * A special art within an element. It has slots, a look, a level and a skill tree of its own, but shares the
 * meter and the protection of its element.
 */
public enum SubBending implements Art {
	BLOOD(Element.WATER), LIGHTNING(Element.FIRE), SOUND(Element.WIND), METAL(Element.EARTH);

	private final Element element;

	SubBending(Element element) {
		this.element = element;
	}

	@Override
	public Element element() {
		return element;
	}

	@Override
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The one that belongs to an element, or null if there is none yet. */
	@Nullable
	public static SubBending of(Element element) {
		return Arrays.stream(values()).filter(sub -> sub.element == element).findFirst().orElse(null);
	}
}
