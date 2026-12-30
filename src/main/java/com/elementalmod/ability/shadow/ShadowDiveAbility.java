package com.elementalmod.ability.shadow;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Shadow;
import com.elementalmod.entity.ShadowDiveEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Sinks into the own shadow and races over the ground, up walls and over water. */
public class ShadowDiveAbility extends Ability {
	public ShadowDiveAbility(ResourceLocation id) {
		super(id, 30, 90);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (!(player.getVehicle() instanceof ShadowDiveEntity dive)) {
			return false;
		}
		if (dive.tickCount >= ShadowDiveEntity.SOONEST_TICKS) {
			player.stopRiding();
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		ShadowDiveEntity dive = new ShadowDiveEntity(player);
		player.level().addFreshEntity(dive);
		player.startRiding(dive, true);
		BendingMotion.SHADOW_SINK.play(player);
		Shadow.spray(player.serverLevel(), player.position().add(0.0, 0.4, 0.0), 26, 0.4, 0.05);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DIVE_SINK, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
