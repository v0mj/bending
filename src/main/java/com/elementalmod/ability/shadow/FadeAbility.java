package com.elementalmod.ability.shadow;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Shadow;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** The player is only a shadow for two seconds, and everything goes through them. The same key, or a blow of their own, ends it. */
public class FadeAbility extends Ability {
	public FadeAbility(ResourceLocation id) {
		super(id, 25, 160);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (!FadeEntity.isFaded(player)) {
			return false;
		}
		FadeEntity.end(player);
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new FadeEntity(player));
		BendingMotion.FADE.play(player);
		Shadow.spray(player.serverLevel(), player.position().add(0.0, 1.0, 0.0), 26, 0.4, 0.06);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FADE, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
