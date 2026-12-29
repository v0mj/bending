package com.elementalmod.ability.lava;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.LavaSurfEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Breaks a slab out of the ground and rides it on a river of lava. Using it again, or sneaking, ends the ride.
 */
public class LavaSurfAbility extends Ability {
	public LavaSurfAbility(ResourceLocation id) {
		super(id, 15, 30);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.LAVA;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (player.getVehicle() instanceof LavaSurfEntity) {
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
		BlockState ground = Ground.under(player);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground");
		}
		LavaSurfEntity surf = new LavaSurfEntity(player, ground);
		player.level().addFreshEntity(surf);
		player.startRiding(surf, true);
		BendingMotion.LAVA_SURF.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LAVA_SURF_START, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
