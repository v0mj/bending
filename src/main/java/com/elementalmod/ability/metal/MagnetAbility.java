package com.elementalmod.ability.metal;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.MagnetEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Makes the player a magnet that arrows and weapons stick to. The defence of metal. The same key shoots all of it off. */
public class MagnetAbility extends Ability {
	public MagnetAbility(ResourceLocation id) {
		super(id, 25, 180);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.METAL;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		MagnetEntity magnet = MagnetEntity.of(player);
		if (magnet == null) {
			return false;
		}
		magnet.shoot();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new MagnetEntity(player));
		BendingMotion.MAGNET.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MAGNET_START, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
