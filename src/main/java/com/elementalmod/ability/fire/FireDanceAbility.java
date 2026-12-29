package com.elementalmod.ability.fire;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.entity.FireDanceEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Two long lashes of flame whirl around the player while the key is held. Letting go brings both together and
 * cracks them down ahead, harder the longer the dance was.
 */
public class FireDanceAbility extends ChargedAbility {
	public FireDanceAbility(ResourceLocation id) {
		super(id, 30, 70, 140, FireDanceEntity.LONGEST_DANCE);
	}

	@Override
	public Element element() {
		return Element.FIRE;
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
		if (FireDanceEntity.of(player) != null) {
			return false;
		}
		player.level().addFreshEntity(new FireDanceEntity(player));
		return true;
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		FireDanceEntity dance = FireDanceEntity.of(player);
		if (dance != null) {
			dance.letGo();
		}
	}
}
