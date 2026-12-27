package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.KiteEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Lifts the target into the sky on a string of wind. Using it again yanks the string and slams them down. */
public class KiteAbility extends Ability {
	private static final double RANGE = 18.0;
	private static final float MAX_WIDTH = 2.5f;
	private static final float MAX_HEIGHT = 3.5f;

	public KiteAbility(ResourceLocation id) {
		super(id, 35, 200);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		KiteEntity kite = KiteEntity.of(player);
		if (kite == null) {
			return false;
		}
		if (kite.yank()) {
			BendingMotion.KITE_YANK.play(player);
		}
		return true;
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
		player.level().addFreshEntity(new KiteEntity(player.level(), player, target));
		BendingMotion.KITE.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
				ModSounds.KITE_LIFT, SoundSource.PLAYERS, 1.0f, 0.9f + 0.1f * player.getRandom().nextFloat());
		return true;
	}
}
