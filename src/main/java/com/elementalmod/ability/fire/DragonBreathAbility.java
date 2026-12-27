package com.elementalmod.ability.fire;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.DragonBreathEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Breathes fire for as long as the key is held and the breath lasts.
 *
 * <p>Beats in ticks: 0 breathes in and leans back, 6 the fire comes.
 */
public class DragonBreathAbility extends ChargedAbility {
	public DragonBreathAbility(ResourceLocation id) {
		super(id, 10, 45, 90, 70);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean isHeardGrowing() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		if (player.isUnderWater() || DragonBreathEntity.of(player) != null) {
			return false;
		}
		player.level().addFreshEntity(new DragonBreathEntity(player));
		BendingMotion.DRAGON_BREATH.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DRAGON_BREATH_IN, SoundSource.PLAYERS, 0.9f, 1.0f);
		return true;
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		DragonBreathEntity breath = DragonBreathEntity.of(player);
		if (breath != null) {
			breath.letGo();
		}
	}
}
