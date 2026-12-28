package com.elementalmod.ability.fire;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.PhoenixEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Lets a bird of fire rise, larger the longer the key is held. It circles above the player and saves them
 * once from death. Pressing the key again lets it dive where they look.
 */
public class PhoenixAbility extends ChargedAbility {
	public PhoenixAbility(ResourceLocation id) {
		super(id, 90, 100, 900, 40);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		PhoenixEntity bird = PhoenixEntity.of(player);
		if (bird == null) {
			return false;
		}
		if (bird.dive(player)) {
			BendingMotion.PHOENIX_DIVE.play(player);
		}
		return true;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		player.level().addFreshEntity(new PhoenixEntity(player));
		BendingMotion.PHOENIX.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PHOENIX_RISE, SoundSource.PLAYERS, 1.2f, 0.8f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		PhoenixEntity bird = PhoenixEntity.of(player);
		if (bird != null && bird.isHeld()) {
			bird.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		PhoenixEntity bird = PhoenixEntity.of(player);
		if (bird != null && bird.isHeld()) {
			bird.grow(charge);
			bird.letGo();
			player.displayClientMessage(Component.translatable("message.elementalmod.phoenix.dive"), true);
		}
	}
}
