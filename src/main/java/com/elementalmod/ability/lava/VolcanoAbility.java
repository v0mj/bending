package com.elementalmod.ability.lava;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.VolcanoEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Lets a volcano break out of the ground. It grows while the key is held, and erupts when it is let go.
 *
 * <p>Beats in ticks: 14 it has risen, which is the soonest it can erupt.
 */
public class VolcanoAbility extends ChargedAbility {
	public VolcanoAbility(ResourceLocation id) {
		super(id, 90, 100, 900, 44);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.LAVA;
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
		if (VolcanoEntity.of(player) != null) {
			return false;
		}
		Vec3 place = VolcanoEntity.placeFor(player);
		BlockState ground = Ground.under(player.level(), place);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground");
		}
		player.level().addFreshEntity(new VolcanoEntity(player, place, ground));
		BendingMotion.VOLCANO.play(player);
		player.level().playSound(null, place.x, place.y, place.z, ModSounds.VOLCANO_RISE, SoundSource.PLAYERS, 1.8f, 0.9f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		VolcanoEntity volcano = VolcanoEntity.of(player);
		if (volcano != null) {
			volcano.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		VolcanoEntity volcano = VolcanoEntity.of(player);
		if (volcano != null) {
			volcano.grow(charge);
			volcano.letGo();
		}
	}
}
