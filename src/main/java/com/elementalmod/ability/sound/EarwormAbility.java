package com.elementalmod.ability.sound;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Resonance;
import com.elementalmod.entity.EarwormEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Puts a tune into the head of somebody. They cannot attack while it plays, and its last note bursts. */
public class EarwormAbility extends Ability {
	private static final double RANGE = 22.0;

	public EarwormAbility(ResourceLocation id) {
		super(id, 35, 220);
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
	public boolean cast(ServerPlayer player) {
		if (Resonance.isMuted(player)) {
			return false;
		}
		LivingEntity target = Targeting.find(player, RANGE);
		if (target == null) {
			return Targeting.refuse(player, "earworm.no_target");
		}
		if (Resonance.isDeaf(target)) {
			return Targeting.refuse(player, "sound.deaf");
		}
		player.level().addFreshEntity(new EarwormEntity(player, target));
		BendingMotion.EARWORM.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.EARWORM, SoundSource.PLAYERS, 0.8f, 1.0f);
		return true;
	}
}
