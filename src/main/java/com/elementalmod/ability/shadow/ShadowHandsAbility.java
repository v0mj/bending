package com.elementalmod.ability.shadow;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.ShadowHandsEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.Comparator;

/** Hands reach out of the ground, take hold of whoever the player looks at and of those beside them, and squeeze. */
public class ShadowHandsAbility extends Ability {
	private static final double RANGE = 20.0;
	private static final double AROUND = 4.5;
	private static final int MOST = 3;
	private static final int MOST_SKILLED = 5;

	public ShadowHandsAbility(ResourceLocation id) {
		super(id, 40, 200);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity first = Targeting.find(player, RANGE);
		if (first == null) {
			return Targeting.refuse(player, "no_target");
		}
		player.displayClientMessage(Component.empty(), true);
		int most = BendingManager.has(player, Skill.MORE_HANDS) ? MOST_SKILLED : MOST;
		player.level().getEntitiesOfClass(LivingEntity.class, first.getBoundingBox().inflate(AROUND), other -> other == first || Targeting.canHold(player, other) && Targeting.canHurt(player, other)).stream()
				.sorted(Comparator.comparingDouble(first::distanceToSqr)).limit(most).forEach(other -> player.level().addFreshEntity(new ShadowHandsEntity(player, other)));
		BendingMotion.SHADOW_HANDS.play(player);
		player.level().playSound(null, first.getX(), first.getY(), first.getZ(), ModSounds.HANDS_RISE, SoundSource.PLAYERS, 1.2f, 1.0f);
		return true;
	}
}
