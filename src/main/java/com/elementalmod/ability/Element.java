package com.elementalmod.ability;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Arrays;
import java.util.Locale;

/** What a move bends. Each element has moves and a look of its own. */
public enum Element implements Art {
	WATER, WIND, FIRE, EARTH, INK;

	public static final Codec<Element> CODEC = Codec.STRING.comapFlatMap(
			id -> Arrays.stream(values()).filter(element -> element.id().equals(id)).findFirst().map(DataResult::success)
					.orElseGet(() -> DataResult.error(() -> "Unknown element " + id)), Element::id);
	public static final StreamCodec<ByteBuf, Element> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(index -> values()[index], Element::ordinal);

	@Override
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public Element element() {
		return this;
	}

	/** Air is everywhere, fire comes from within, earth lies under the feet, and a brush never runs dry. Water has to be carried. */
	public boolean hasMeter() {
		return this == WATER;
	}

	public Element next() {
		return values()[(ordinal() + 1) % values().length];
	}
}