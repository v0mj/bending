package com.elementalmod.ability.earth;
import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.BulwarkEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/** Raises slabs of ground ahead of the player as a shield. Using it again kicks them away. */
public class BulwarkAbility extends Ability {
	public BulwarkAbility(ResourceLocation id) {
		super(id, 30, 120);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		BulwarkEntity wall = BulwarkEntity.of(player);
		if (wall == null) {
			return false;
		}
		if (wall.kick()) {
			BendingMotion.BULWARK_KICK.play(player);
		}
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		BlockState ground = Ground.under(player);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground");
		}
		player.level().addFreshEntity(new BulwarkEntity(player, ground));
		BendingMotion.BULWARK.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BULWARK_RISE, SoundSource.PLAYERS, 1.1f, 0.9f);
		player.displayClientMessage(Component.translatable("message.elementalmod.bulwark.kick"), true);
		return true;
	}
}
