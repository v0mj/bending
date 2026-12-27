package com.elementalmod.ability.fire;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.FireWallEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Raises a bow of flames ahead of the player as a shield. Using it again lets them burst outward. */
public class FireWallAbility extends Ability {
	public FireWallAbility(ResourceLocation id) {
		super(id, 30, 120);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		FireWallEntity wall = FireWallEntity.of(player);
		if (wall == null) {
			return false;
		}
		if (wall.burst()) {
			BendingMotion.FIRE_WALL_BURST.play(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(FireWallEntity.shield(player));
		BendingMotion.FIRE_WALL.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FIRE_WALL_RISE, SoundSource.PLAYERS, 1.1f, 0.8f);
		player.displayClientMessage(Component.translatable("message.elementalmod.fire_wall.burst"), true);
		return true;
	}
}
