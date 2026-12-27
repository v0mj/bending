package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: "I pressed the key for this ability". The server decides whether it happens. */
public record CastAbilityPayload(ResourceLocation ability) implements CustomPacketPayload {
	public static final Type<CastAbilityPayload> TYPE = new Type<>(ElementalMod.id("cast_ability"));
	public static final StreamCodec<ByteBuf, CastAbilityPayload> CODEC =
			ResourceLocation.STREAM_CODEC.map(CastAbilityPayload::new, CastAbilityPayload::ability);

	@Override
	public Type<CastAbilityPayload> type() {
		return TYPE;
	}
}
