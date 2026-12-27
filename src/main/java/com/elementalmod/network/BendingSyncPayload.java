package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import com.elementalmod.bending.BendingData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: the player's own bending state, for the HUD and the water in the hand.
 *
 * @param charge how far the held move has grown, 0 to 1, or NO_CHARGE
 */
public record BendingSyncPayload(BendingData data, float charge) implements CustomPacketPayload {
	public static final Type<BendingSyncPayload> TYPE = new Type<>(ElementalMod.id("bending_sync"));
	public static final float NO_CHARGE = -1.0f;
	public static final StreamCodec<ByteBuf, BendingSyncPayload> CODEC = StreamCodec.composite(
			BendingData.STREAM_CODEC, BendingSyncPayload::data,
			ByteBufCodecs.FLOAT, BendingSyncPayload::charge,
			BendingSyncPayload::new);

	@Override
	public Type<BendingSyncPayload> type() {
		return TYPE;
	}
}
