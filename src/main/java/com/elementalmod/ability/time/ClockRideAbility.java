package com.elementalmod.ability.time;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.entity.ClockRideEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Stands on the face of a golden clock and flies off on it. */
public class ClockRideAbility extends Ability {
	public ClockRideAbility(ResourceLocation id) {
		super(id, 30, 90);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (!(player.getVehicle() instanceof ClockRideEntity)) {
			return false;
		}
		player.stopRiding();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		ClockRideEntity ride = new ClockRideEntity(player);
		player.level().addFreshEntity(ride);
		player.startRiding(ride, true);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.CLOCK_RIDE, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
