package com.elementalmod.ability.fire;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.FirefliesEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Lets a swarm of sparks float around the player as a light. Using it again sends them at somebody. */
public class FirefliesAbility extends Ability {
	public FirefliesAbility(ResourceLocation id) {
		super(id, 35, 240);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		FirefliesEntity swarm = FirefliesEntity.of(player);
		if (swarm == null) {
			return false;
		}
		boolean busy = swarm.isDiving();
		if (!swarm.dive(player)) {
			Targeting.refuse(player, "fireflies.no_target");
		} else if (!busy) {
			BendingMotion.FIREFLIES_SEND.play(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new FirefliesEntity(player));
		BendingMotion.FIREFLIES.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FIREFLIES_START, SoundSource.PLAYERS, 0.9f, 1.3f);
		player.displayClientMessage(Component.translatable("message.elementalmod.fireflies.send"), true);
		return true;
	}
}
