package com.elementalmod.ability.earth;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.GolemEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A giant of whatever the player stands on climbs out of the ground and fights for them. It is larger the
 * longer the key is held. Pressing the key again puts the player on its shoulder, and from there it lets the
 * giant slam both fists down.
 */
public class GolemAbility extends ChargedAbility {
	public GolemAbility(ResourceLocation id) {
		super(id, 90, 100, 900, 40);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		GolemEntity golem = GolemEntity.of(player);
		if (golem == null) {
			return false;
		}
		golem.use(player);
		return true;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, player.getYRot());
		Vec3 place = Ground.surface(player, player.position().add(ahead.scale(4.2)), 2.0, Ground.REACH + 1.0);
		BlockState ground = Ground.under(player.level(), place);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground_there");
		}
		player.level().addFreshEntity(new GolemEntity(player, place, ground));
		BendingMotion.GOLEM.play(player);
		player.level().playSound(null, place.x, place.y, place.z, ModSounds.GOLEM_RISE, SoundSource.PLAYERS, 1.6f, 0.8f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		GolemEntity golem = GolemEntity.of(player);
		if (golem != null && golem.isHeld()) {
			golem.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		GolemEntity golem = GolemEntity.of(player);
		if (golem != null && golem.isHeld()) {
			golem.grow(charge);
			golem.letGo();
			player.displayClientMessage(Component.translatable("message.elementalmod.golem.ride"), true);
		}
	}
}
