package com.elementalmod.ability.water;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.WaterSurfEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Raises a crest of water under the player and lets them ride it. Using it again, or sneaking, ends the ride. */
public class WaterSurfAbility extends Ability {
	public WaterSurfAbility(ResourceLocation id) {
		super(id, 15, 20);
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (player.getVehicle() instanceof WaterSurfEntity) {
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
		WaterSurfEntity surf = new WaterSurfEntity(player.level(), player);
		player.level().addFreshEntity(surf);
		player.startRiding(surf, true);
		BendingMotion.SURF.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.SURF_START, SoundSource.PLAYERS, 0.7f, 0.9f + player.getRandom().nextFloat() * 0.1f);
		return true;
	}
}
