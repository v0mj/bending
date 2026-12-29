package com.elementalmod.ability.ink;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.entity.BrushStrokeEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The basic attack of ink. Tapped it paints a line through the air, held it is one wide stroke around the player.
 *
 * <p>The brush touches the air 2 ticks after the key was let go.
 */
public class BrushStrokeAbility extends ChargedAbility {
	public BrushStrokeAbility(ResourceLocation id) {
		super(id, 10, 45, 9, 28);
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
		return player.level().addFreshEntity(new BrushStrokeEntity(player));
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		BrushStrokeEntity held = BrushStrokeEntity.of(player);
		if (held != null) {
			held.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		BrushStrokeEntity held = BrushStrokeEntity.of(player);
		if (held != null) {
			held.grow(charge);
			held.letGo();
		}
	}
}
