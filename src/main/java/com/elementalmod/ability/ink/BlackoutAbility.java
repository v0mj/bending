package com.elementalmod.ability.ink;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.BlackoutEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Throws ink into the eyes of everybody ahead. Mobs lose whoever they are after, and players see nothing.
 *
 * <p>The ink leaves the hands at tick 3.
 */
public class BlackoutAbility extends Ability {
	public BlackoutAbility(ResourceLocation id) {
		super(id, 30, 220);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new BlackoutEntity(player));
		BendingMotion.BLACKOUT.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BLACKOUT, SoundSource.PLAYERS, 1.1f, 1.0f);
		return true;
	}
}
