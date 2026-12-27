package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: "I let go of the key". The server knows which move was growing, and how far. */
public record ReleaseAbilityPayload() implements CustomPacketPayload {
	public static final ReleaseAbilityPayload INSTANCE = new ReleaseAbilityPayload();
	public static final Type<ReleaseAbilityPayload> TYPE = new Type<>(ElementalMod.id("release_ability"));
	public static final StreamCodec<ByteBuf, ReleaseAbilityPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<ReleaseAbilityPayload> type() {
		return TYPE;
	}
}
