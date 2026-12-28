package com.elementalmod.ability.earth;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.StoneArmorEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/** Pulls rocks out of the ground onto the body. Using it again shoots off all that are left. */
public class StoneArmorAbility extends Ability {
	public StoneArmorAbility(ResourceLocation id) {
		super(id, 40, 400);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		StoneArmorEntity armor = StoneArmorEntity.of(player);
		if (armor == null) {
			return false;
		}
		if (armor.shoot()) {
			BendingMotion.STONE_ARMOR_SHOOT.play(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		BlockState ground = Ground.under(player);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground");
		}
		player.level().addFreshEntity(new StoneArmorEntity(player, ground));
		BendingMotion.STONE_ARMOR.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ARMOR_ON, SoundSource.PLAYERS, 1.1f, 0.9f);
		player.displayClientMessage(Component.translatable("message.elementalmod.stone_armor.shoot"), true);
		return true;
	}
}
