package com.elementalmod.ability.time;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.TimeEntity;
import com.elementalmod.entity.TimeStopEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Stops time around the player. The same key lets it run on. */
public class TimeStopAbility extends Ability {
	public TimeStopAbility(ResourceLocation id) {
		super(id, 90, 900);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		TimeStopEntity stop = TimeEntity.of(player, TimeStopEntity.class);
		if (stop == null) {
			return false;
		}
		stop.end();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new TimeStopEntity(player));
		BendingMotion.TIME_STOP.play(player);
		player.displayClientMessage(Component.translatable("message.elementalmod.time_stop.controls"), true);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.TIME_STOP, SoundSource.PLAYERS, 2.0f, 1.0f);
		return true;
	}
}
