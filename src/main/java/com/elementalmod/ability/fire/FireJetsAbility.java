package com.elementalmod.ability.fire;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Heat;
import com.elementalmod.entity.FireJetsEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Lifts off on jets of fire out of hands and feet, and flies where the player looks. Using it again, or sneaking, ends the flight. */
public class FireJetsAbility extends Ability {
	private static final double BLAST_RADIUS = 2.6;
	private static final float BLAST_DAMAGE = 3.0f;

	public FireJetsAbility(ResourceLocation id) {
		super(id, 30, 160);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (player.getVehicle() instanceof FireJetsEntity) {
			player.stopRiding();
			return true;
		}
		return false;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || player.isInWater() || Targeting.isHeld(player)) {
			return false;
		}
		FireJetsEntity jets = new FireJetsEntity(player);
		player.level().addFreshEntity(jets);
		// Whoever stands beside the player gets the first blast.
		player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(BLAST_RADIUS), other -> Targeting.canHurt(player, other)
				&& other.distanceTo(player) < BLAST_RADIUS).forEach(other -> Heat.strike(jets, player, other, BLAST_DAMAGE, 0.6f, 3.0f));
		player.startRiding(jets, true);
		BendingMotion.FIRE_JETS.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FIRE_JETS_START, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
