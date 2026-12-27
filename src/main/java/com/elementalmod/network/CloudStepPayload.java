package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: "I jumped in mid-air". The server puts a cloud under the player if Cloud Steps allows it. */
public record CloudStepPayload() implements CustomPacketPayload {
	public static final CloudStepPayload INSTANCE = new CloudStepPayload();
	public static final Type<CloudStepPayload> TYPE = new Type<>(ElementalMod.id("cloud_step"));
	public static final StreamCodec<ByteBuf, CloudStepPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<CloudStepPayload> type() {
		return TYPE;
	}
}
