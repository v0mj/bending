package com.elementalmod.ability.shadow;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.ShadowGiantEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** The own shadow stands up behind the player, as tall as a house. Each press of the key is a blow of its fist where they look. */
public class ShadowGiantAbility extends Ability {
	public ShadowGiantAbility(ResourceLocation id) {
		super(id, 90, 900);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		ShadowGiantEntity giant = ShadowGiantEntity.of(player);
		if (giant == null) {
			return false;
		}
		giant.blow();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new ShadowGiantEntity(player));
		BendingMotion.SHADOW_GIANT.play(player);
		player.displayClientMessage(Component.translatable("message.elementalmod.shadow_giant.controls"), true);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.GIANT_RISE, SoundSource.PLAYERS, 1.6f, 0.8f);
		return true;
	}
}
