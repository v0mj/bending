package com.elementalmod.ability.water;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.FrostEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Turns everything wet around the player to ice. Who is caught in it breaks at the next blow.
 *
 * <p>Beats in ticks: 0 the hands gather the cold, 4 the ring of frost leaves them, 14 it has run 10 blocks.
 * Enemies stay frozen for 100, players for 40, and the lake for 240.
 */
public class FreezeAbility extends Ability {
	public FreezeAbility(ResourceLocation id) {
		super(id, 35, 240);
	}

	@Override
	public boolean cast(ServerPlayer player) {
		FrostEntity frost = new FrostEntity(player.level(), player);
		if (!frost.hasWork()) {
			return Targeting.refuse(player, "freeze.nothing_wet");
		}
		// Clears the reason why an earlier try failed.
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(frost);
		BendingMotion.FREEZE.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.FREEZE_START, SoundSource.PLAYERS, 1.0f, 0.8f + player.getRandom().nextFloat() * 0.1f);
		return true;
	}
}
