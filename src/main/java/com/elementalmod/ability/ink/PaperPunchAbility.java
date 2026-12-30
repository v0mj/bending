package com.elementalmod.ability.ink;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.entity.PaperPunchEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The basic attack of ink. While the key is held, a sheet of paper hangs ahead of the player, who draws on it with the mouse. Let
 * go, they punch it, and the drawing is slapped out of the paper. Tapped, a symbol paints itself.
 *
 * <p>The fist goes through the paper 3 ticks after the key was let go, 5 more when it was only tapped.
 */
public class PaperPunchAbility extends ChargedAbility {
	public PaperPunchAbility(ResourceLocation id) {
		super(id, 10, 45, 12, 36);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		return player.level().addFreshEntity(new PaperPunchEntity(player));
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		PaperPunchEntity paper = PaperPunchEntity.of(player);
		if (paper != null) {
			paper.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		PaperPunchEntity paper = PaperPunchEntity.of(player);
		if (paper != null) {
			paper.grow(charge);
			paper.letGo();
		}
	}
}
