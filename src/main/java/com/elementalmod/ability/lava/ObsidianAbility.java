package com.elementalmod.ability.lava;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.ObsidianEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Lets lava close around the player and harden. The defence of lava. The same key lets it burst.
 */
public class ObsidianAbility extends Ability {
	public ObsidianAbility(ResourceLocation id) {
		super(id, 30, 200);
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
	public boolean stop(ServerPlayer player) {
		ObsidianEntity shell = ObsidianEntity.of(player);
		if (shell == null) {
			return false;
		}
		shell.burst();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		player.level().addFreshEntity(new ObsidianEntity(player));
		BendingMotion.OBSIDIAN.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.OBSIDIAN_CLOSE, SoundSource.PLAYERS, 1.1f, 1.0f);
		return true;
	}
}
