package com.elementalmod.network;

import com.elementalmod.ElementalMod;
import com.elementalmod.bending.Skill;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player wants to spend points on this skill. The server decides whether they can. */
public record LearnSkillPayload(Skill skill) implements CustomPacketPayload {
	public static final Type<LearnSkillPayload> TYPE = new Type<>(ElementalMod.id("learn_skill"));
	public static final StreamCodec<ByteBuf, LearnSkillPayload> CODEC =
			Skill.STREAM_CODEC.map(LearnSkillPayload::new, LearnSkillPayload::skill);

	@Override
	public Type<LearnSkillPayload> type() {
		return TYPE;
	}
}
