package com.elementalmod.ability.shadow;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.StolenShadowEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Tears the shadow of somebody off the ground. It stands up and fights them. */
public class ShadowRipAbility extends Ability {
	private static final double RANGE = 20.0;
	private static final float MAX_WIDTH = 3.0f;

	public ShadowRipAbility(ResourceLocation id) {
		super(id, 45, 360);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.aimedAt(player, RANGE);
		if (target == null) {
			return Targeting.refuse(player, "no_target");
		}
		if (target.getBbWidth() > MAX_WIDTH) {
			return Targeting.refuse(player, "too_big");
		}
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(new StolenShadowEntity(player, target));
		BendingMotion.SHADOW_RIP.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.SHADOW_RIP, SoundSource.PLAYERS, 1.2f, 1.0f);
		return true;
	}
}
