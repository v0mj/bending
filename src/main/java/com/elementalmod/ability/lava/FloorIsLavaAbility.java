package com.elementalmod.ability.lava;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.LavaFloorEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Melts the ground where the player looks. The same key hardens it, with everybody in it stuck.
 */
public class FloorIsLavaAbility extends Ability {
	public FloorIsLavaAbility(ResourceLocation id) {
		super(id, 40, 240);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.LAVA;
	}

	private static final double RANGE = 22.0;

	@Override
	public boolean stop(ServerPlayer player) {
		LavaFloorEntity floor = LavaFloorEntity.of(player);
		if (floor == null) {
			return false;
		}
		if (floor.harden()) {
			BendingMotion.FLOOR_HARDEN.play(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.aimedAt(player, RANGE);
		Vec3 place = target != null ? Ground.surface(target, target.position(), 0.3, Ground.REACH) : Ground.lookedAt(player, RANGE);
		if (Ground.under(player.level(), place) == null) {
			return Targeting.refuse(player, "no_ground");
		}
		player.level().addFreshEntity(new LavaFloorEntity(player, place));
		BendingMotion.FLOOR_IS_LAVA.play(player);
		player.level().playSound(null, place.x, place.y, place.z, ModSounds.FLOOR_MELT, SoundSource.PLAYERS, 1.4f, 0.9f);
		player.displayClientMessage(Component.translatable("message.elementalmod.floor_is_lava.harden"), true);
		return true;
	}
}
