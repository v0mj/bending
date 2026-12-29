package com.elementalmod.ability.lightning;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.RedirectEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Takes in the next blow with an open hand and sends it back as lightning. The defence of lightning. */
public class RedirectAbility extends Ability {
	public RedirectAbility(ResourceLocation id) {
		super(id, 25, 140);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public SubBending sub() {
		return SubBending.LIGHTNING;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (RedirectEntity.of(player) != null) {
			return false;
		}
		player.level().addFreshEntity(new RedirectEntity(player));
		BendingMotion.REDIRECT.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.REDIRECT, SoundSource.PLAYERS, 0.8f, 1.0f);
		return true;
	}
}
