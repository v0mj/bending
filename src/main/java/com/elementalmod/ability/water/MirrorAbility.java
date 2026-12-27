package com.elementalmod.ability.water;

import com.elementalmod.ability.Ability;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.MirrorEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * The player slips out of their own reflection. It stays behind, draws the mobs and bursts at the first blow.
 *
 * <p>Beats in ticks: 0 the player dashes the way they were going, or backward from a stand, and the
 * reflection stands where they were. It lasts for 160.
 */
public class MirrorAbility extends Ability {
	private static final double DASH_SPEED = 0.95;
	private static final double DASH_LIFT = 0.28;
	private static final double STANDING = 0.04;

	public MirrorAbility(ResourceLocation id) {
		super(id, 30, 200);
	}

	@Override
	public boolean cast(ServerPlayer player) {
		player.level().addFreshEntity(new MirrorEntity(player.level(), player));
		if (!player.isPassenger()) {
			Vec3 going = player.getKnownMovement().multiply(1.0, 0.0, 1.0);
			Vec3 way = going.length() > STANDING ? going.normalize() : Vec3.directionFromRotation(0.0f, player.getYRot()).scale(-1.0);
			// Never slower than before.
			player.setDeltaMovement(way.scale(Math.max(DASH_SPEED, going.length())).add(0.0, DASH_LIFT, 0.0));
			player.hurtMarked = true;
		}
		BendingMotion.MIRROR.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.MIRROR_START, SoundSource.PLAYERS, 1.0f, 1.0f + player.getRandom().nextFloat() * 0.1f);
		return true;
	}
}
