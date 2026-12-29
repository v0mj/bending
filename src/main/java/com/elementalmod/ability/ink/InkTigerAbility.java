package com.elementalmod.ability.ink;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.InkTigerEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Paints a tiger that runs at somebody, leaps on them and pins them to the ground.
 *
 * <p>Beats in ticks: 0 the brush starts, 9 it comes alive.
 */
public class InkTigerAbility extends Ability {
	private static final double RANGE = 22.0;
	private static final double SWIFT_RANGE = 32.0;
	private static final float MAX_WIDTH = 2.5f;

	public InkTigerAbility(ResourceLocation id) {
		super(id, 35, 200);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.find(player, BendingManager.has(player, Skill.SWIFT_PAWS) ? SWIFT_RANGE : RANGE);
		if (target == null) {
			return Targeting.refuse(player, "no_target");
		}
		if (target.getBbWidth() > MAX_WIDTH) {
			return Targeting.refuse(player, "too_big");
		}
		// Clears the reason why an earlier try failed.
		player.displayClientMessage(Component.empty(), true);
		InkTigerEntity.paint(player, target);
		BendingMotion.INK_TIGER.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.TIGER_PAINT, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
