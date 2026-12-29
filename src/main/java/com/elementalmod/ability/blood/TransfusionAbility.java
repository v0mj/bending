package com.elementalmod.ability.blood;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Blood;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.TransfusionEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Draws blood out of up to three enemies ahead. It flies over to the player and heals them. */
public class TransfusionAbility extends Ability {
	private static final double RANGE = 10.0;
	private static final int MOST = 3;
	private static final int MOST_DEEP_DRAUGHT = 5;
	/** The cosine of how far beside the aim they may be: 65 degrees. */
	private static final double WIDTH = 0.42;

	public TransfusionAbility(ResourceLocation id) {
		super(id, 35, 300);
	}

	@Override
	public SubBending sub() {
		return SubBending.BLOOD;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
						other -> Targeting.canHurt(player, other) && Blood.isIn(other) && other.distanceTo(player) < RANGE && aim(player, other) > WIDTH && player.hasLineOfSight(other))
				.stream().sorted(Comparator.comparingDouble(other -> -aim(player, other))).limit(BendingManager.has(player, Skill.DEEP_DRAUGHT) ? MOST_DEEP_DRAUGHT : MOST).toList();
		if (targets.isEmpty()) {
			return Targeting.refuse(player, "transfusion.no_target");
		}
		player.displayClientMessage(Component.empty(), true);
		targets.forEach(target -> player.level().addFreshEntity(new TransfusionEntity(player, target)));
		BendingMotion.TRANSFUSION.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.TRANSFUSION, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}

	private static double aim(ServerPlayer player, LivingEntity other) {
		Vec3 way = other.getBoundingBox().getCenter().subtract(player.getEyePosition());
		return way.normalize().dot(player.getLookAngle());
	}
}
