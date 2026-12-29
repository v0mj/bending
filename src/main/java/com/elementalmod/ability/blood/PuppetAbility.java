package com.elementalmod.ability.blood;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Blood;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.PuppetEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Pulls somebody up by the blood in their limbs, like a puppet on strings. They go where the player looks and
 * strike whoever the player looks at. The same key wrings them out and lets them drop.
 */
public class PuppetAbility extends Ability {
	private static final double RANGE = 18.0;
	private static final double LONG_STRINGS_RANGE = 6.0;
	private static final float WIDEST = 2.5f;
	private static final float TALLEST = 3.5f;

	public PuppetAbility(ResourceLocation id) {
		super(id, 40, 280);
	}

	@Override
	public SubBending sub() {
		return SubBending.BLOOD;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		PuppetEntity puppet = PuppetEntity.of(player);
		if (puppet == null) {
			return false;
		}
		puppet.wring();
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Blood.aim(player, RANGE + (BendingManager.has(player, Skill.LONG_STRINGS) ? LONG_STRINGS_RANGE : 0.0), WIDEST, TALLEST);
		if (target == null) {
			return false;
		}
		player.level().addFreshEntity(new PuppetEntity(player, target));
		BendingMotion.PUPPET.play(player);
		player.displayClientMessage(Component.translatable("message.elementalmod.puppet.controls"), true);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.PUPPET_SEIZE, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
