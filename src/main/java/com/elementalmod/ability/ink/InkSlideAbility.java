package com.elementalmod.ability.ink;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.InkSlideEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Paints a stroke through the air and slides along it. Using it again, or sneaking, ends the ride. */
public class InkSlideAbility extends Ability {
	public InkSlideAbility(ResourceLocation id) {
		super(id, 30, 120);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (player.getVehicle() instanceof InkSlideEntity) {
			player.stopRiding();
			return true;
		}
		return false;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		InkSlideEntity slide = new InkSlideEntity(player);
		player.level().addFreshEntity(slide);
		player.startRiding(slide, true);
		BendingMotion.INK_SLIDE.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SLIDE_START, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
