package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import com.elementalmod.bending.BendingMotion;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: a player starts a body movement.
 *
 * @param player the entity id of that player
 */
public record BendingMotionPayload(int player, BendingMotion motion) implements CustomPacketPayload {
	public static final Type<BendingMotionPayload> TYPE = new Type<>(ElementalMod.id("bending_motion"));
	public static final StreamCodec<ByteBuf, BendingMotionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, BendingMotionPayload::player,
			ByteBufCodecs.VAR_INT.map(index -> BendingMotion.values()[index], BendingMotion::ordinal), BendingMotionPayload::motion,
			BendingMotionPayload::new);

	@Override
	public Type<BendingMotionPayload> type() {
		return TYPE;
	}
}
