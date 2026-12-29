package com.elementalmod.ability.metal;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.AnvilEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Gathers a giant anvil in the sky above the place where the player looks. It grows while the key is held, and drops when it
 * is let go.
 *
 * <p>Beats in ticks: 14 it is whole. Once it is let go it lands after 6.
 */
public class AnvilAbility extends ChargedAbility {
	public AnvilAbility(ResourceLocation id) {
		super(id, 90, 100, 900, 44);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.METAL;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean isHeardGrowing() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		if (AnvilEntity.of(player) != null) {
			return false;
		}
		player.level().addFreshEntity(new AnvilEntity(player));
		BendingMotion.ANVIL.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ANVIL_GATHER, SoundSource.PLAYERS, 1.2f, 1.0f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		AnvilEntity anvil = AnvilEntity.of(player);
		if (anvil != null) {
			anvil.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		AnvilEntity anvil = AnvilEntity.of(player);
		if (anvil != null) {
			anvil.grow(charge);
			anvil.letGo();
		}
	}
}
