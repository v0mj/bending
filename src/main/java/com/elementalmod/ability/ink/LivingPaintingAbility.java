package com.elementalmod.ability.ink;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.LivingPaintingEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Turns everything around the player into a picture painted with ink, in which mountains spring up below enemies. Using it again
 * draws the last stroke through it.
 */
public class LivingPaintingAbility extends Ability {
	public LivingPaintingAbility(ResourceLocation id) {
		super(id, 90, 900);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		LivingPaintingEntity painting = LivingPaintingEntity.of(player);
		if (painting == null) {
			return false;
		}
		painting.finish(player);
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new LivingPaintingEntity(player));
		BendingMotion.LIVING_PAINTING.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PAINTING_START, SoundSource.PLAYERS, 1.8f, 1.0f);
		player.displayClientMessage(Component.translatable("message.elementalmod.painting.finish"), true);
		return true;
	}
}
