package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.DeadAirEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Lets the air stand still, so that it carries no sound: around the head of whom the player looks at, or as
 * a large field on the ground. Each kind can be out once, and using it the same way again takes it back.
 */
public class DeadAirAbility extends Ability {
	private static final double RANGE = 24.0;

	public DeadAirAbility(ResourceLocation id) {
		super(id, 15, 40);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		LivingEntity target = target(player);
		DeadAirEntity field = DeadAirEntity.of(player, target != null);
		if (field == null || field.target() != target) {
			return false;
		}
		field.end();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = target(player);
		HitResult place = player.pick(RANGE, 1.0f, false);
		if (target == null && place.getType() != HitResult.Type.BLOCK) {
			return Targeting.refuse(player, "dead_air.no_place");
		}
		DeadAirEntity before = DeadAirEntity.of(player, target != null);
		if (before != null) {
			before.discard();
		}
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(target == null ? new DeadAirEntity(player.level(), player, place.getLocation())
				: new DeadAirEntity(player.level(), player, target));
		(target == null ? BendingMotion.DEAD_AIR_PLANT : BendingMotion.DEAD_AIR).play(player);
		player.playNotifySound(ModSounds.DEAD_AIR_START, SoundSource.PLAYERS, 0.8f, 0.7f);
		return true;
	}

	/** Whose head it is meant for, or null for the ground. Sneaking always means the ground. */
	@Nullable
	private static LivingEntity target(ServerPlayer player) {
		return player.isShiftKeyDown() ? null : Targeting.find(player, RANGE);
	}
}
