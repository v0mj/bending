package com.elementalmod.ability.lightning;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.ThunderstormEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Gathers a storm cloud above the player. Each further press of the key calls a bolt down where they look. */
public class ThunderstormAbility extends Ability {
	public ThunderstormAbility(ResourceLocation id) {
		super(id, 90, 900);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public SubBending sub() {
		return SubBending.LIGHTNING;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		ThunderstormEntity storm = ThunderstormEntity.of(player);
		if (storm == null) {
			return false;
		}
		storm.strike();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new ThunderstormEntity(player));
		BendingMotion.THUNDERSTORM.play(player);
		player.displayClientMessage(Component.translatable("message.elementalmod.thunderstorm.controls"), true);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STORM_GATHER, SoundSource.PLAYERS, 1.6f, 1.0f);
		return true;
	}
}
