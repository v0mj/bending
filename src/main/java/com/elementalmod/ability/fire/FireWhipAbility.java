package com.elementalmod.ability.fire;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.FireWhipEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** A long whip of flames. It sweeps from right to left, wraps around one of those it hit and yanks them close. */
public class FireWhipAbility extends Ability {
	public FireWhipAbility(ResourceLocation id) {
		super(id, 25, 100);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new FireWhipEntity(player));
		BendingMotion.FIRE_WHIP.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FIRE_WHIP_SWING, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
