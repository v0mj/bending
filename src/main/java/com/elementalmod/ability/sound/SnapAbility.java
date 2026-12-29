package com.elementalmod.ability.sound;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.Resonance;
import com.elementalmod.entity.SnapEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Snaps the fingers, and a tight ring of sound flies ahead. Held, the player draws breath for a shout that blasts everybody
 * before them.
 *
 * <p>Beats in ticks after the key is let go: 0 the arm shoots ahead or the chest comes forward, 2 the sound is there.
 */
public class SnapAbility extends ChargedAbility {
	public SnapAbility(ResourceLocation id) {
		super(id, 10, 50, 13, 30);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public SubBending sub() {
		return SubBending.SOUND;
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
		return !Resonance.isMuted(player) && player.level().addFreshEntity(new SnapEntity(player));
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		SnapEntity snap = SnapEntity.of(player);
		if (snap != null) {
			snap.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		SnapEntity snap = SnapEntity.of(player);
		if (snap != null) {
			snap.grow(charge);
			snap.letGo();
		}
	}
}
