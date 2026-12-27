package com.elementalmod.ability.water;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.OctopusEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Raises eight arms of water around the player that strike whoever comes close. Using it again drops them. */
public class OctopusAbility extends Ability {
	public OctopusAbility(ResourceLocation id) {
		super(id, 30, 120);
	}

	@Override
	public boolean stop(ServerPlayer player) {
		OctopusEntity octopus = OctopusEntity.around(player);
		if (octopus == null) {
			return false;
		}
		octopus.collapse();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		player.level().addFreshEntity(new OctopusEntity(player.level(), player));
		BendingMotion.OCTOPUS.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.OCTOPUS_RISE, SoundSource.PLAYERS, 0.8f, 0.8f + player.getRandom().nextFloat() * 0.1f);
		return true;
	}
}
