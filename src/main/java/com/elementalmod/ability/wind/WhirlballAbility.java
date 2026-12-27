package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.WhirlballEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Whirls air into a ball and sits down on it. Using it again, or sneaking, ends the ride. */
public class WhirlballAbility extends Ability {
	public WhirlballAbility(ResourceLocation id) {
		super(id, 15, 20);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (player.getVehicle() instanceof WhirlballEntity) {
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
		WhirlballEntity ball = new WhirlballEntity(player.level(), player);
		player.level().addFreshEntity(ball);
		player.startRiding(ball, true);
		BendingMotion.WHIRLBALL.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.WHIRLBALL_START, SoundSource.PLAYERS, 0.9f, 1.0f + player.getRandom().nextFloat() * 0.1f);
		return true;
	}
}