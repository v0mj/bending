package com.elementalmod.ability.blood;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Blood;
import com.elementalmod.entity.RedThornsEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Lets the blood in somebody break out of them as thorns. The basic attack of blood. */
public class RedThornsAbility extends Ability {
	private static final double RANGE = 16.0;
	private static final float ANY_SIZE = 20.0f;

	public RedThornsAbility(ResourceLocation id) {
		super(id, 12, 26);
	}

	@Override
	public SubBending sub() {
		return SubBending.BLOOD;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Blood.aim(player, RANGE, ANY_SIZE, ANY_SIZE);
		if (target == null) {
			return false;
		}
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(new RedThornsEntity(player, target));
		BendingMotion.RED_THORNS.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.RED_THORNS, SoundSource.PLAYERS, 0.8f, 1.0f);
		return true;
	}
}
