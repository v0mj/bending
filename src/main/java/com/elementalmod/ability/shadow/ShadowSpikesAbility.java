package com.elementalmod.ability.shadow;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.entity.ShadowSpikesEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Spikes shoot out of the ground in a line and throw everybody on it into the air. */
public class ShadowSpikesAbility extends Ability {
	public ShadowSpikesAbility(ResourceLocation id) {
		super(id, 35, 110);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		FadeEntity.end(player);
		player.level().addFreshEntity(new ShadowSpikesEntity(player));
		BendingMotion.SHADOW_SPIKES.play(player);
		return true;
	}
}
