package com.elementalmod.ability.ink;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.InkwellEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Pours a pool of ink on the ground. Using it again lets the player sink where they stand and come out of the pool. */
public class InkwellAbility extends Ability {
	private static final double RANGE = 40.0;

	public InkwellAbility(ResourceLocation id) {
		super(id, 30, 200);
	}

	@Override
	public Element element() {
		return Element.INK;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		InkwellEntity well = InkwellEntity.of(player);
		if (well == null) {
			return false;
		}
		if (!player.isSleeping() && !Targeting.isHeld(player)) {
			well.travel(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		Vec3 place = Ground.lookedAt(player, RANGE);
		if (Ground.under(player.level(), place) == null) {
			return Targeting.refuse(player, "no_ground_there");
		}
		player.level().addFreshEntity(new InkwellEntity(player, place));
		BendingMotion.INKWELL.play(player);
		player.level().playSound(null, place.x, place.y, place.z, ModSounds.INKWELL_POUR, SoundSource.PLAYERS, 1.1f, 1.0f);
		player.displayClientMessage(Component.translatable("message.elementalmod.inkwell.travel"), true);
		return true;
	}
}
