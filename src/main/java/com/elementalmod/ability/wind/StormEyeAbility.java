package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.StormEyeEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Wind around the player that drags along whatever is shot at them. Using it again flings it all back. */
public class StormEyeAbility extends Ability {
	public StormEyeAbility(ResourceLocation id) {
		super(id, 10, 40);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		StormEyeEntity eye = StormEyeEntity.around(player);
		if (eye == null) {
			return false;
		}
		if (!eye.isThrowing() && eye.fling()) {
			BendingMotion.STORM_EYE_THROW.play(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		player.level().addFreshEntity(new StormEyeEntity(player.level(), player));
		BendingMotion.STORM_EYE.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.STORM_EYE_START, SoundSource.PLAYERS, 0.9f, 1.0f + 0.1f * player.getRandom().nextFloat());
		return true;
	}
}
