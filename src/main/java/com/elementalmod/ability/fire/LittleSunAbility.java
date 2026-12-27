package com.elementalmod.ability.fire;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.LittleSunEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Raises a small sun above the head. It grows while the key is held and is thrown when the key is let go.
 *
 * <p>Beats in ticks: 0 gathers low, 10 the hands are up, 16 a tapped one leaves. Later it leaves 3 ticks
 * after the key was let go.
 */
public class LittleSunAbility extends ChargedAbility {
	public LittleSunAbility(ResourceLocation id) {
		super(id, 40, 90, 300, 50);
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
	public boolean begin(ServerPlayer player) {
		player.level().addFreshEntity(new LittleSunEntity(player));
		BendingMotion.LITTLE_SUN.play(player);
		player.level().playSound(null, player.getX(), player.getY() + 2.5, player.getZ(), ModSounds.LITTLE_SUN_RISE, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		LittleSunEntity sun = LittleSunEntity.above(player);
		if (sun != null && sun.isHeld()) {
			sun.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		LittleSunEntity sun = LittleSunEntity.above(player);
		if (sun != null && sun.isHeld()) {
			sun.grow(charge);
			sun.letGo();
		}
	}
}
