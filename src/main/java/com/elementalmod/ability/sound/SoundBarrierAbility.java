package com.elementalmod.ability.sound;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Resonance;
import com.elementalmod.entity.SoundBarrierEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Runs faster and faster until the player breaks through the sound barrier. Using it again, or sneaking, ends the run. */
public class SoundBarrierAbility extends Ability {
	public SoundBarrierAbility(ResourceLocation id) {
		super(id, 30, 170);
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
	public boolean stop(ServerPlayer player) {
		if (player.getVehicle() instanceof SoundBarrierEntity) {
			player.stopRiding();
			return true;
		}
		return false;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || player.isInWater() || Targeting.isHeld(player) || Resonance.isMuted(player)) {
			return false;
		}
		SoundBarrierEntity run = new SoundBarrierEntity(player);
		player.level().addFreshEntity(run);
		player.startRiding(run, true);
		BendingMotion.SOUND_BARRIER.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BARRIER_START, SoundSource.PLAYERS, 0.9f, 1.0f);
		return true;
	}
}
