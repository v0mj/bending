package com.elementalmod.ability.earth;
import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.StoneJawsEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Two jaws of rock come out of the ground beside a target and snap shut around it.
 *
 * <p>Beats in ticks: 0 they rise wide open, 9 they shut. Whoever has moved away by then escapes. They hold
 * for 60, or 36 against players, and sink back.
 */
public class StoneJawsAbility extends Ability {
	private static final double RANGE = 18.0;
	private static final float MAX_WIDTH = 2.5f;

	public StoneJawsAbility(ResourceLocation id) {
		super(id, 35, 200);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.find(player, RANGE);
		if (target == null) {
			return Targeting.refuse(player, "no_target");
		}
		if (target.getBbWidth() > MAX_WIDTH) {
			return Targeting.refuse(player, "too_big");
		}
		BlockState ground = Ground.under(target);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground_there");
		}
		// Clears the reason why an earlier try failed.
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(new StoneJawsEntity(player, target, Ground.surface(target, target.position(), 0.3, Ground.REACH), ground));
		BendingMotion.STONE_JAWS.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.JAWS_RISE, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
