package com.elementalmod.ability.ink;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.PaperScreenEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Unfolds a screen of paper that catches what others shoot. Using it again sends all of it back. */
public class PaperScreenAbility extends Ability {
	public PaperScreenAbility(ResourceLocation id) {
		super(id, 35, 180);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		PaperScreenEntity screen = PaperScreenEntity.of(player);
		if (screen == null) {
			return false;
		}
		if (screen.tickCount >= PaperScreenEntity.OPEN_TICKS) {
			screen.throwBack(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new PaperScreenEntity(player));
		BendingMotion.PAPER_SCREEN.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SCREEN_OPEN, SoundSource.PLAYERS, 1.1f, 1.0f);
		return true;
	}
}
