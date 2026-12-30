package com.elementalmod.ability.time;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.bending.Time;
import com.elementalmod.entity.RewindEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/** Turns the last five seconds of the player back: where they were, and how healthy they were. */
public class RewindAbility extends Ability {
	private static final int TICKS = 100;
	private static final int TICKS_FAR = 160;
	private static final int LEAST = 10;

	public RewindAbility(ResourceLocation id) {
		super(id, 45, 440);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		return !Targeting.isHeld(player) && turnBack(player);
	}

	public static boolean turnBack(ServerPlayer player) {
		List<Time.Moment> way = Time.trail(player, BendingManager.has(player, Skill.FAR_BACK) ? TICKS_FAR : TICKS);
		if (way.size() < LEAST) {
			return false;
		}
		player.stopRiding();
		RewindEntity rewind = new RewindEntity(player, way);
		player.level().addFreshEntity(rewind);
		player.startRiding(rewind, true);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.REWIND, SoundSource.PLAYERS, 1.2f, 1.0f);
		return true;
	}
}
