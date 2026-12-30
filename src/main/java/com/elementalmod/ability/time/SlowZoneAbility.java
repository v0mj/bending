package com.elementalmod.ability.time;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.SlowZoneEntity;
import com.elementalmod.entity.TimeEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** A bubble in which arrows and enemies crawl. The same key sends the shots in it back. */
public class SlowZoneAbility extends Ability {
	public SlowZoneAbility(ResourceLocation id) {
		super(id, 30, 200);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		SlowZoneEntity zone = TimeEntity.of(player, SlowZoneEntity.class);
		if (zone == null) {
			return false;
		}
		zone.sendBack(player);
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new SlowZoneEntity(player));
		BendingMotion.SLOW_ZONE.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ZONE, SoundSource.PLAYERS, 1.2f, 1.0f);
		return true;
	}
}
