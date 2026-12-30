package com.elementalmod.ability.time;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.FastForwardEntity;
import com.elementalmod.entity.TimeEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** For eight seconds the player is twice as fast in everything, and all their waits are half as long. */
public class FastForwardAbility extends Ability {
	public FastForwardAbility(ResourceLocation id) {
		super(id, 40, 400);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		FastForwardEntity hurry = TimeEntity.of(player, FastForwardEntity.class);
		if (hurry == null) {
			return false;
		}
		hurry.end();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new FastForwardEntity(player));
		BendingMotion.FAST_FORWARD.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FORWARD, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
