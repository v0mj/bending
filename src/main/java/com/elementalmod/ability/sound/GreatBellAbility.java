package com.elementalmod.ability.sound;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Resonance;
import com.elementalmod.entity.GreatBellEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Hangs a huge bell of sound above the player. It rings by itself, three times. */
public class GreatBellAbility extends Ability {
	public GreatBellAbility(ResourceLocation id) {
		super(id, 90, 900);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public SubBending sub() {
		return SubBending.SOUND;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (GreatBellEntity.of(player) != null || Resonance.isMuted(player)) {
			return false;
		}
		player.level().addFreshEntity(new GreatBellEntity(player));
		BendingMotion.GREAT_BELL.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BELL_RISE, SoundSource.PLAYERS, 1.4f, 1.0f);
		return true;
	}
}
