package com.elementalmod.ability.earth;
import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/** Dives into the ground and digs along under it. Using it again, jumping or sneaking breaks out. */
public class MoleAbility extends Ability {
	private static final double NEAREST_GROUND = 1.5;

	public MoleAbility(ResourceLocation id) {
		super(id, 30, 180);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (player.getVehicle() instanceof MoleEntity mole) {
			if (mole.tickCount >= MoleEntity.SOONEST_TICKS) {
				player.stopRiding();
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		BlockState ground = Ground.under(player);
		if (ground == null || Ground.surface(player, player.position(), 0.2, NEAREST_GROUND).equals(player.position()) && !player.onGround()) {
			return Targeting.refuse(player, "no_ground");
		}
		if (player.isPassenger() || player.isSleeping() || player.isInWater() || Targeting.isHeld(player)) {
			return false;
		}
		MoleEntity mole = new MoleEntity(player, ground);
		player.level().addFreshEntity(mole);
		player.startRiding(mole, true);
		BendingMotion.MOLE_DIVE.play(player);
		Ground.spray((ServerLevel) player.level(), ground, player.position(), 40, 0.6, 0.5, 0.2);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MOLE_DIVE, SoundSource.PLAYERS, 1.0f, 1.0f);
		player.displayClientMessage(Component.translatable("message.elementalmod.mole.burst", Component.keybind("key.jump")), true);
		return true;
	}
}
