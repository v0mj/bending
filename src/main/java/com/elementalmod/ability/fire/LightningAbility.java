package com.elementalmod.ability.fire;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.LightningEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Gathers lightning with turning arms while the key is held, and lets it strike from two fingers.
 *
 * <p>Beats in ticks: 0 the arms begin to turn, 6 a tapped one points. Later it points when the key is let go,
 * and strikes 2 ticks after that.
 */
public class LightningAbility extends ChargedAbility {
	public LightningAbility(ResourceLocation id) {
		super(id, 45, 90, 240, 34);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		player.level().addFreshEntity(new LightningEntity(player));
		BendingMotion.LIGHTNING.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_CHARGE, SoundSource.PLAYERS, 0.8f, 0.8f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		LightningEntity bolt = LightningEntity.of(player);
		if (bolt != null && bolt.isHeld()) {
			bolt.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		LightningEntity bolt = LightningEntity.of(player);
		if (bolt != null && bolt.isHeld()) {
			bolt.grow(charge);
			bolt.letGo();
		}
	}
}
