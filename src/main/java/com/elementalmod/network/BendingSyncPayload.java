package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import com.elementalmod.bending.BendingData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: the player's own bending state, for the HUD and what is in the hand.
 *
 * @param charge    how far the held move has grown, 0 to 1, or NO_CHARGE
 * @param nearWater whether there is water around the player, so that bending it takes nothing from the meter
 * @param heat      how hot hits with fire have made the player, 0 to 1
 * @param fierce    whether they are at full heat. The heat then shows how long that lasts
 */
public record BendingSyncPayload(BendingData data, float charge, boolean nearWater, float heat, boolean fierce) implements CustomPacketPayload {
	public static final Type<BendingSyncPayload> TYPE = new Type<>(ElementalMod.id("bending_sync"));
	public static final float NO_CHARGE = -1.0f;
	public static final StreamCodec<ByteBuf, BendingSyncPayload> CODEC = StreamCodec.composite(
			BendingData.STREAM_CODEC, BendingSyncPayload::data,
			ByteBufCodecs.FLOAT, BendingSyncPayload::charge,
			ByteBufCodecs.BOOL, BendingSyncPayload::nearWater,
			ByteBufCodecs.FLOAT, BendingSyncPayload::heat,
			ByteBufCodecs.BOOL, BendingSyncPayload::fierce,
			BendingSyncPayload::new);

	@Override
	public Type<BendingSyncPayload> type() {
		return TYPE;
	}
}
