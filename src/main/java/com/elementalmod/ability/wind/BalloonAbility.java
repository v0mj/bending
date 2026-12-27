package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.BalloonEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** Pumps the target up until it floats like a balloon. A blow, or using it again, lets the air out. */
public class BalloonAbility extends Ability {
	private static final double LONG_BREATH_RANGE = 6.0;
	private static final double RANGE = 16.0;
	private static final float MAX_WIDTH = 2.5f;
	private static final float MAX_HEIGHT = 3.5f;

	public BalloonAbility(ResourceLocation id) {
		super(id, 30, 160);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		BalloonEntity balloon = BalloonEntity.of(player);
		if (balloon == null) {
			return false;
		}
		if (balloon.prick(player.position())) {
			BendingMotion.BALLOON_PRICK.play(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.find(player, RANGE + (BendingManager.has(player, Skill.LONG_BREATH) ? LONG_BREATH_RANGE : 0.0));
		if (target == null) {
			return Targeting.refuse(player, "balloon.no_target");
		}
		if (target.getBbWidth() > MAX_WIDTH || target.getBbHeight() > MAX_HEIGHT) {
			return Targeting.refuse(player, "balloon.too_big");
		}
		// Clears the reason why an earlier try failed.
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(new BalloonEntity(player.level(), player, target));
		BendingMotion.BALLOON.play(player);
		return true;
	}
}
