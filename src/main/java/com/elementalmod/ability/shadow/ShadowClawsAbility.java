package com.elementalmod.ability.shadow;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.entity.HeldEntity;
import com.elementalmod.entity.ShadowClawsEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** The basic attack: a swipe, and three claws of shadow tear ahead. Held, they grow. */
public class ShadowClawsAbility extends ChargedAbility {
	public ShadowClawsAbility(ResourceLocation id) {
		super(id, 10, 30, 14, 30);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		return player.level().addFreshEntity(new ShadowClawsEntity(player));
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		ShadowClawsEntity held = HeldEntity.of(player, ShadowClawsEntity.class);
		if (held != null) {
			held.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		ShadowClawsEntity held = HeldEntity.of(player, ShadowClawsEntity.class);
		if (held != null) {
			FadeEntity.end(player);
			held.grow(charge);
			held.letGo();
			BendingMotion.SHADOW_CLAWS.play(player);
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.CLAWS_SWIPE, SoundSource.PLAYERS, 1.0f, 1.2f - 0.4f * charge);
		}
	}
}
