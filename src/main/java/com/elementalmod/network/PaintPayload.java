package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import com.elementalmod.entity.PaperPunchEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: what the player just drew on the paper ahead of them.
 *
 * @param marks two bytes for each place, see PaperPunchEntity
 */
public record PaintPayload(byte[] marks) implements CustomPacketPayload {
	public static final Type<PaintPayload> TYPE = new Type<>(ElementalMod.id("paint"));
	public static final StreamCodec<ByteBuf, PaintPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.byteArray(2 * PaperPunchEntity.MOST_MARKS), PaintPayload::marks,
			PaintPayload::new);

	@Override
	public Type<PaintPayload> type() {
		return TYPE;
	}
}
