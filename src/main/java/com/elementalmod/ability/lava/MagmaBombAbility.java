package com.elementalmod.ability.lava;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.MagmaBombEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Scoops lava out of the ground and throws it in a bow. Held, it grows into a bomb that bursts into small ones.
 *
 * <p>Beats in ticks: 5 it hangs above the hand, 7 a tapped one leaves. Later it leaves 2 ticks after the key was let go.
 */
public class MagmaBombAbility extends ChargedAbility {
	public MagmaBombAbility(ResourceLocation id) {
		super(id, 5, 40, 14, 32);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.LAVA;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		player.level().addFreshEntity(new MagmaBombEntity(player));
		BendingMotion.MAGMA_BOMB.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MAGMA_SCOOP, SoundSource.PLAYERS, 0.9f, 1.0f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		MagmaBombEntity bomb = MagmaBombEntity.of(player);
		if (bomb != null && bomb.isHeld()) {
			bomb.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		MagmaBombEntity bomb = MagmaBombEntity.of(player);
		if (bomb != null && bomb.isHeld()) {
			bomb.grow(charge);
			bomb.letGo();
		}
	}
}
