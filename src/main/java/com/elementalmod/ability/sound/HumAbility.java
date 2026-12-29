package com.elementalmod.ability.sound;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Resonance;
import com.elementalmod.entity.HumEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Hums so deeply that the air around the player trembles. The defence of sound. The same key ends it. */
public class HumAbility extends Ability {
	public HumAbility(ResourceLocation id) {
		super(id, 25, 180);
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
	public boolean stop(ServerPlayer player) {
		HumEntity hum = HumEntity.of(player);
		if (hum == null) {
			return false;
		}
		hum.end();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (Resonance.isMuted(player)) {
			return false;
		}
		player.level().addFreshEntity(new HumEntity(player));
		BendingMotion.HUM.play(player);
		return true;
	}
}
