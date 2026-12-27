package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: what the player wants their tentacles to do.
 *
 * @param throwing true to throw everyone they hold, false to grab whoever the player looks at
 */
public record TentaclesPayload(boolean throwing) implements CustomPacketPayload {
	public static final Type<TentaclesPayload> TYPE = new Type<>(ElementalMod.id("tentacles"));
	public static final StreamCodec<ByteBuf, TentaclesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, TentaclesPayload::throwing,
			TentaclesPayload::new);

	@Override
	public Type<TentaclesPayload> type() {
		return TYPE;
	}
}
