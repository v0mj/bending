package com.elementalmod.ability.ink;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.SealEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Paints a red mark into the sky above the place the player looks at, and drops it.
 *
 * <p>Beats in ticks: it falls when the key is let go, and lands 5 later.
 */
public class SealAbility extends ChargedAbility {
	public SealAbility(ResourceLocation id) {
		super(id, 50, 100, 340, 40);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		player.level().addFreshEntity(new SealEntity(player));
		BendingMotion.SEAL.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SEAL_PAINT, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		SealEntity held = SealEntity.of(player);
		if (held != null) {
			held.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		SealEntity held = SealEntity.of(player);
		if (held != null) {
			held.grow(charge);
			held.letGo();
		}
	}
}
