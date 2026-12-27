package com.elementalmod.ability.wind;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.HomewindEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Throws a wheel of wind that comes back to the hand. Holding the key grows it first. */
public class HomewindAbility extends ChargedAbility {
	public HomewindAbility(ResourceLocation id) {
		super(id, 10, 35, 16, 24);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		player.level().addFreshEntity(new HomewindEntity(player.level(), player, charge));
		BendingMotion.HOMEWIND.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.HOMEWIND_THROW,
				SoundSource.PLAYERS, 0.7f + 0.4f * charge, 1.25f - 0.4f * charge + 0.1f * player.getRandom().nextFloat());
	}
}
