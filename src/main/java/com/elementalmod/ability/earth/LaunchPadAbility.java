package com.elementalmod.ability.earth;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.LaunchPadEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A pillar throws the player into the sky, or whoever they look at. While they sneak it is always the player. */
public class LaunchPadAbility extends Ability {
	private static final double RANGE = 16.0;

	public LaunchPadAbility(ResourceLocation id) {
		super(id, 25, 100);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity aimed = player.isShiftKeyDown() ? null : Targeting.aimedAt(player, RANGE);
		// Whoever is too far above the ground cannot be reached. Then it takes the player.
		LivingEntity thrown = aimed != null && Ground.under(aimed) != null ? aimed : player;
		BlockState ground = Ground.under(thrown);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground");
		}
		Vec3 place = Ground.surface(thrown, thrown.position(), 0.3, Ground.REACH + 1.0);
		player.level().addFreshEntity(new LaunchPadEntity(player, place, ground, thrown.getY() - place.y));
		BendingMotion.LAUNCH_PAD.play(player);
		return true;
	}
}
