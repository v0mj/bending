package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.CloudStepsEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** For a while a small cloud catches every jump in mid-air. Using it again ends it. */
public class CloudStepsAbility extends Ability {
	public CloudStepsAbility(ResourceLocation id) {
		super(id, 20, 160);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		CloudStepsEntity steps = CloudStepsEntity.of(player);
		if (steps == null) {
			return false;
		}
		steps.end();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new CloudStepsEntity(player));
		BendingMotion.CLOUD_STEPS.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.CLOUD_STEPS_START, SoundSource.PLAYERS, 0.8f, 1.2f);
		player.displayClientMessage(Component.translatable("message.elementalmod.cloud_steps.jump"), true);
		return true;
	}
}
