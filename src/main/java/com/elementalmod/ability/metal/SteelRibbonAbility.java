package com.elementalmod.ability.metal;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.entity.RibbonEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * A sharp band of steel darts ahead and snaps back. Held, it winds around the player, and is swung through everybody.
 *
 * <p>Beats in ticks after the key is let go: 1 to 4 it darts out and at 10 it is back. A swing goes from 2 to 8.
 */
public class SteelRibbonAbility extends ChargedAbility {
	public SteelRibbonAbility(ResourceLocation id) {
		super(id, 10, 50, 13, 30);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.METAL;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean isHeardGrowing() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		return player.level().addFreshEntity(new RibbonEntity(player));
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		RibbonEntity ribbon = RibbonEntity.of(player);
		if (ribbon != null) {
			ribbon.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		RibbonEntity ribbon = RibbonEntity.of(player);
		if (ribbon != null) {
			ribbon.grow(charge);
			ribbon.letGo();
		}
	}
}
