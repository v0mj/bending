package com.elementalmod.ability.metal;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.CrusherEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Folds plates of steel shut around somebody and squeezes them while the key is held. Letting go bursts them open.
 *
 * <p>Beats in ticks: 7 the plates meet, 14 the first squeeze, and then one every 10.
 */
public class CrusherAbility extends ChargedAbility {
	private static final double RANGE = 18.0;
	private static final float WIDEST = 2.5f;
	private static final float TALLEST = 3.5f;

	public CrusherAbility(ResourceLocation id) {
		super(id, 20, 55, 200, 70);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.METAL;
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
		if (CrusherEntity.of(player) != null) {
			return false;
		}
		LivingEntity target = Targeting.find(player, RANGE);
		if (target == null) {
			return Targeting.refuse(player, "crusher.no_target");
		}
		if (target.getBbWidth() > WIDEST || target.getBbHeight() > TALLEST) {
			return Targeting.refuse(player, "crusher.too_large");
		}
		player.level().addFreshEntity(new CrusherEntity(player, target));
		BendingMotion.CRUSHER.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.CRUSHER_COME, SoundSource.PLAYERS, 1.1f, 1.0f);
		return true;
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		CrusherEntity crusher = CrusherEntity.of(player);
		if (crusher != null) {
			crusher.letGo();
		}
	}
}
