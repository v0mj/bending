package com.elementalmod.ability.shadow;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.NightfallEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Lets the night fall around the player. Everybody else in it is blind. The same key lifts it again. */
public class NightfallAbility extends Ability {
	public NightfallAbility(ResourceLocation id) {
		super(id, 60, 500);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		NightfallEntity night = NightfallEntity.of(player);
		if (night == null) {
			return false;
		}
		night.end();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new NightfallEntity(player));
		BendingMotion.NIGHTFALL.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.NIGHT_FALL, SoundSource.PLAYERS, 1.5f, 1.0f);
		return true;
	}
}
