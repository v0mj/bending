package com.elementalmod.ability.blood;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.BloodMoonEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Raises a red moon that drinks from all enemies below. The same key lets it pour into the player early. */
public class BloodMoonAbility extends Ability {
	public BloodMoonAbility(ResourceLocation id) {
		super(id, 90, 900);
	}

	@Override
	public SubBending sub() {
		return SubBending.BLOOD;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		BloodMoonEntity moon = BloodMoonEntity.of(player);
		if (moon == null) {
			return false;
		}
		moon.pour();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new BloodMoonEntity(player));
		BendingMotion.BLOOD_MOON.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BLOOD_MOON, SoundSource.PLAYERS, 1.6f, 1.0f);
		return true;
	}
}
