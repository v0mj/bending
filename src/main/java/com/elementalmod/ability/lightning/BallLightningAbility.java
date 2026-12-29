package com.elementalmod.ability.lightning;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.BallLightningEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Sends off a ball of lightning that zaps everybody around it. The same key lets it burst. */
public class BallLightningAbility extends Ability {
	public BallLightningAbility(ResourceLocation id) {
		super(id, 40, 240);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public SubBending sub() {
		return SubBending.LIGHTNING;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		BallLightningEntity ball = BallLightningEntity.of(player);
		if (ball == null) {
			return false;
		}
		ball.burst();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new BallLightningEntity(player));
		BendingMotion.BALL_LIGHTNING.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BALL_LIGHTNING, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
