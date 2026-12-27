package com.elementalmod.ability.wind;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.PinballEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Shoots a hard little ball of air that bounces off walls. Holding the key makes it larger, and it bounces more often. */
public class PinballAbility extends ChargedAbility {
	public PinballAbility(ResourceLocation id) {
		super(id, 8, 30, 10, 24);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		player.level().addFreshEntity(new PinballEntity(player, charge));
		BendingMotion.PINBALL.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PINBALL_SHOOT,
				SoundSource.PLAYERS, 0.7f + 0.4f * charge, 1.4f - 0.4f * charge + 0.1f * player.getRandom().nextFloat());
	}
}
