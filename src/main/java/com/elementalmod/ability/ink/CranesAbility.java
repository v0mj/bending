package com.elementalmod.ability.ink;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.CranesEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Paints a flock of cranes that flies where the player looks. Using it again lets them dive. */
public class CranesAbility extends Ability {
	public CranesAbility(ResourceLocation id) {
		super(id, 40, 280);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		CranesEntity flock = CranesEntity.of(player);
		if (flock == null) {
			return false;
		}
		if (flock.dive(player)) {
			BendingMotion.CRANES_DIVE.play(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new CranesEntity(player));
		BendingMotion.CRANES.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.CRANES_CALL, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
