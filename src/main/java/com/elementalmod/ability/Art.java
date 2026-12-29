package com.elementalmod.ability;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;
import java.util.stream.Stream;

/** What has moves, a level, points and a skill tree of its own: an element, or a sub bending. */
public sealed interface Art permits Element, SubBending {
	/** Metal was the sub bending of earth for a day. What somebody practiced in it counts for lava now. */
	Codec<Art> CODEC = Codec.STRING.comapFlatMap(id -> all().stream().filter(art -> art.id().equals(id.equals("metal") ? "lava" : id)).findFirst().map(DataResult::success)
			.orElseGet(() -> DataResult.error(() -> "Unknown art of bending " + id)), Art::id);
	StreamCodec<ByteBuf, Art> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(index -> all().get(index), art -> all().indexOf(art));

	/** All elements, then all sub bendings. */
	static List<Art> all() {
		return Stream.<Art>concat(Stream.of(Element.values()), Stream.of(SubBending.values())).toList();
	}

	/** Name in save files, commands, translation keys and textures. */
	String id();

	/** The element it belongs to. An element belongs to itself. */
	Element element();
}
