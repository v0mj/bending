package com.elementalmod.ability.water;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.TidalWallEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * A wave rises before the player and stays as a shield. It grows while the key is held. Using it again
 * sends it rolling ahead.
 *
 * <p>Beats in ticks: 0 the hands scoop low, 2 the water rises, 8 the wall stands and can be sent off.
 */
public class TidalWallAbility extends ChargedAbility {
	private static final double DISTANCE = 3.2;
	private static final double NEAREST = 1.2;
	private static final double OFF_THE_WALL = 0.4;

	public TidalWallAbility(ResourceLocation id) {
		super(id, 35, 80, 120, 40);
	}

	@Override
	public boolean stop(ServerPlayer player) {
		TidalWallEntity wall = TidalWallEntity.of(player);
		if (wall == null) {
			return false;
		}
		if (wall.roll()) {
			BendingMotion.TIDAL_WALL_ROLL.play(player);
		}
		return true;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		TidalWallEntity wall = TidalWallEntity.of(player);
		if (wall != null && wall.isHeld()) {
			wall.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		whileHeld(player, charge);
		TidalWallEntity wall = TidalWallEntity.of(player);
		if (wall != null) {
			wall.letGo();
		}
	}

	@Override
	public boolean begin(ServerPlayer player) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, player.getYRot());
		Vec3 eye = player.getEyePosition();
		Vec3 free = player.level().clip(new ClipContext(eye, eye.add(ahead.scale(DISTANCE + OFF_THE_WALL)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		double distance = free.distanceTo(eye) - OFF_THE_WALL;
		if (distance < NEAREST) {
			return Targeting.refuse(player, "tidal_wall.no_room");
		}
		TidalWallEntity wall = new TidalWallEntity(player, player.position().add(ahead.scale(distance)), player.getYRot());
		player.level().addFreshEntity(wall);
		BendingMotion.TIDAL_WALL.play(player);
		player.level().playSound(null, wall.getX(), wall.getY(), wall.getZ(), ModSounds.TIDAL_WALL_RISE, SoundSource.PLAYERS, 1.1f, 0.8f);
		player.displayClientMessage(Component.translatable("message.elementalmod.tidal_wall.roll"), true);
		return true;
	}
}
