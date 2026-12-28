package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Element;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Optional;

/** Client to server: "I am bending this element now", or nothing when bending mode is off. */
public record AttunePayload(Optional<Element> element) implements CustomPacketPayload {
	public static final Type<AttunePayload> TYPE = new Type<>(ElementalMod.id("attune"));
	public static final StreamCodec<ByteBuf, AttunePayload> CODEC = ByteBufCodecs.optional(Element.STREAM_CODEC)
			.map(AttunePayload::new, AttunePayload::element);

	@Override
	public Type<AttunePayload> type() {
		return TYPE;
	}
}
