package com.elementalmod.ability.earth;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.FissureEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A stomp opens the ground ahead, and a clap closes it again over everybody who fell in. The clap comes by
 * itself after a while, or earlier with the same key.
 */
public class FissureAbility extends Ability {
	public FissureAbility(ResourceLocation id) {
		super(id, 50, 300);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		FissureEntity crack = FissureEntity.of(player);
		if (crack == null) {
			return false;
		}
		crack.shut();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		BlockState ground = Ground.under(player);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground");
		}
		FissureEntity crack = new FissureEntity(player, Ground.surface(player, player.position(), 0.3, Ground.REACH + 1.0), ground);
		if (crack.nodes().size() < 3) {
			return Targeting.refuse(player, "fissure.no_room");
		}
		player.level().addFreshEntity(crack);
		BendingMotion.FISSURE.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FISSURE_STOMP, SoundSource.PLAYERS, 1.1f, 0.8f);
		player.displayClientMessage(Component.translatable("message.elementalmod.fissure.shut"), true);
		return true;
	}
}
