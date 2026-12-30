package com.elementalmod.ability.time;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.PastSelfEntity;
import com.elementalmod.entity.TimeEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Calls the player from two seconds ago, who strikes every blow once more. The same key sends them back. */
public class PastSelfAbility extends Ability {
	public PastSelfAbility(ResourceLocation id) {
		super(id, 45, 360);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		PastSelfEntity past = TimeEntity.of(player, PastSelfEntity.class);
		if (past == null) {
			return false;
		}
		past.end();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new PastSelfEntity(player));
		BendingMotion.PAST_SELF.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PAST_SELF, SoundSource.PLAYERS, 1.2f, 1.0f);
		return true;
	}
}
