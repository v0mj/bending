package com.elementalmod.ability.time;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.HeldEntity;
import com.elementalmod.entity.SecondHandEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** The basic attack: a golden clock hand flies out, stops, and comes back the way it went. Held, it grows. */
public class SecondHandAbility extends ChargedAbility {
	public SecondHandAbility(ResourceLocation id) {
		super(id, 10, 30, 14, 30);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		return player.level().addFreshEntity(new SecondHandEntity(player));
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		SecondHandEntity held = HeldEntity.of(player, SecondHandEntity.class);
		if (held != null) {
			held.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		SecondHandEntity held = HeldEntity.of(player, SecondHandEntity.class);
		if (held != null) {
			held.grow(charge);
			held.letGo();
			BendingMotion.SECOND_HAND.play(player);
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.HAND_THROW, SoundSource.PLAYERS, 1.0f, 1.2f - 0.35f * charge);
		}
	}
}
