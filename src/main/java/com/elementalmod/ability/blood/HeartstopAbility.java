package com.elementalmod.ability.blood;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Blood;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.HeartstopEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Takes hold of somebody's heartbeat. While the key is held they hang in the air, and every beat hurts them,
 * faster and faster. Letting go flings them where the player looks.
 */
public class HeartstopAbility extends ChargedAbility {
	private static final double RANGE = 14.0;
	private static final double LONG_STRINGS_RANGE = 6.0;
	private static final float WIDEST = 2.5f;
	private static final float TALLEST = 3.5f;

	public HeartstopAbility(ResourceLocation id) {
		super(id, 15, 55, 200, HeartstopEntity.LAST_BEAT);
	}

	@Override
	public SubBending sub() {
		return SubBending.BLOOD;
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
		LivingEntity target = HeartstopEntity.of(player) == null ? Blood.aim(player, RANGE + (BendingManager.has(player, Skill.LONG_STRINGS) ? LONG_STRINGS_RANGE : 0.0), WIDEST, TALLEST) : null;
		if (target == null) {
			return false;
		}
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(new HeartstopEntity(player, target));
		BendingMotion.HEARTSTOP.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.HEARTSTOP_SEIZE, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		HeartstopEntity heart = HeartstopEntity.of(player);
		if (heart != null) {
			heart.sustain(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		HeartstopEntity heart = HeartstopEntity.of(player);
		if (heart != null) {
			heart.letGo();
		}
	}
}
