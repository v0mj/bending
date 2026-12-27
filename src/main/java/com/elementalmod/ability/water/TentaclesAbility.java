package com.elementalmod.ability.water;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.TentaclesEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Grows four tentacles of water out of the player's back. While they are out, the mouse buttons grab and
 * throw. Using it again takes them back.
 */
public class TentaclesAbility extends Ability {
	public TentaclesAbility(ResourceLocation id) {
		super(id, 20, 40);
	}

	@Override
	public boolean stop(ServerPlayer player) {
		TentaclesEntity tentacles = TentaclesEntity.of(player);
		if (tentacles == null) {
			return false;
		}
		tentacles.collapse();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		player.level().addFreshEntity(new TentaclesEntity(player.level(), player));
		BendingMotion.TENTACLES.play(player);
		player.displayClientMessage(Component.translatable("message.elementalmod.tentacles.controls"), true);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.OCTOPUS_RISE, SoundSource.PLAYERS, 0.7f, 1.1f + player.getRandom().nextFloat() * 0.1f);
		return true;
	}
}
