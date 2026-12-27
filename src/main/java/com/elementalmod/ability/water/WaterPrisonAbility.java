package com.elementalmod.ability.water;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.WaterPrisonEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Closes a ball of water around the target, lifts it off the ground and holds it there.
 *
 * <p>Beats in ticks: 0 the water rises around the target, 10 it closes. Whoever has moved away by then
 * escapes. It holds for 80, or 50 against players, and bursts.
 */
public class WaterPrisonAbility extends Ability {
	private static final double RANGE = 16.0;
	private static final float MAX_WIDTH = 2.5f;
	private static final float MAX_HEIGHT = 3.5f;

	public WaterPrisonAbility(ResourceLocation id) {
		super(id, 45, 240);
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.find(player, RANGE);
		if (target == null) {
			return Targeting.refuse(player, "no_target");
		}
		if (target.getBbWidth() > MAX_WIDTH || target.getBbHeight() > MAX_HEIGHT) {
			return Targeting.refuse(player, "too_big");
		}
		// Clears the reason why an earlier try failed.
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(new WaterPrisonEntity(player.level(), player, target));
		BendingMotion.PRISON.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
				ModSounds.PRISON_RISE, SoundSource.PLAYERS, 0.8f, 0.8f + player.getRandom().nextFloat() * 0.1f);
		return true;
	}
}
