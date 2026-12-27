package com.elementalmod.ability.water;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.WaterShotEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Fires a ball of water where the player is looking. Holding the key grows the ball first. */
public class WaterShotAbility extends ChargedAbility {
	private static final float SPEED = 1.6f;

	public WaterShotAbility(ResourceLocation id) {
		super(id, 10, 40, 10, 30);
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		WaterShotEntity shot = new WaterShotEntity(player.level(), player, charge);
		shot.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, SPEED, 0.0f);
		player.level().addFreshEntity(shot);
		(charge > 0.35f ? BendingMotion.BIG_SHOT : BendingMotion.SHOT).play(player);

		// The bigger the ball, the deeper it sounds.
		float pitch = 0.9f + player.getRandom().nextFloat() * 0.2f - 0.35f * charge;
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.WATER_SHOT, SoundSource.PLAYERS, 0.8f + 0.5f * charge, pitch);
	}
}
