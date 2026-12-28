package com.elementalmod.ability.fire;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.HotPotatoEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Throws a glowing coal at somebody. It leaps on to whoever they touch, until it bursts. */
public class HotPotatoAbility extends Ability {
	private static final double RANGE = 22.0;

	public HotPotatoAbility(ResourceLocation id) {
		super(id, 30, 200);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.aimedAt(player, RANGE);
		if (target == null) {
			return Targeting.refuse(player, "hot_potato.no_target");
		}
		player.level().addFreshEntity(new HotPotatoEntity(player, target));
		BendingMotion.HOT_POTATO.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.HOT_POTATO_THROW, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
