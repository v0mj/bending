package com.elementalmod.ability.time;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.PauseEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.Comparator;
import java.util.List;

/** Stops the time of whoever the player looks at. The same key lets it run on, and everything that hit them arrives at once. */
public class PauseAbility extends Ability {
	private static final double RANGE = 22.0;
	private static final double AROUND = 6.0;
	private static final int MORE = 2;

	public PauseAbility(ResourceLocation id) {
		super(id, 40, 220);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		List<PauseEntity> clocks = player.level().getEntitiesOfClass(PauseEntity.class, player.getBoundingBox().inflate(64.0), clock -> clock.owner() == player && clock.tickCount > 5);
		clocks.forEach(PauseEntity::discard);
		return !clocks.isEmpty();
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.find(player, RANGE);
		if (target == null) {
			return Targeting.refuse(player, "no_target");
		}
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(new PauseEntity(player, target));
		if (BendingManager.has(player, Skill.DOUBLE_PAUSE)) {
			player.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(AROUND), other -> other != target && Targeting.canHold(player, other)).stream()
					.sorted(Comparator.comparingDouble(target::distanceToSqr)).limit(MORE).forEach(other -> player.level().addFreshEntity(new PauseEntity(player, other)));
		}
		BendingMotion.PAUSE.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.PAUSE, SoundSource.PLAYERS, 1.2f, 1.0f);
		return true;
	}
}
