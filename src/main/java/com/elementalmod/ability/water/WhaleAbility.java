package com.elementalmod.ability.water;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.WhaleEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A whale of water breaks out of the ground behind the player, leaps over them and comes down where they
 * look. Pressing the key again while it flies puts the player on its back.
 *
 * <p>Beats in ticks: 0 the water gathers behind the player, 14 the whale breaks out, 48 it lands.
 */
public class WhaleAbility extends Ability {
	private static final double RANGE = 22.0;
	private static final double BEHIND = 6.0;
	private static final double GROUND_SEARCH = 24.0;
	private static final double HIGHEST_PEAK = 7.0;
	private static final double LOWEST_PEAK = 3.0;
	/** Between the middle of the whale and a ceiling. */
	private static final double ROOM_ABOVE = 1.5;

	public WhaleAbility(ResourceLocation id) {
		super(id, 90, 900);
	}

	@Override
	public boolean stop(ServerPlayer player) {
		WhaleEntity whale = WhaleEntity.of(player);
		if (whale == null) {
			return false;
		}
		whale.board(player);
		return true;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.find(player, RANGE);
		Vec3 end = target != null ? target.position() : aimedAt(player);
		Vec3 toEnd = end.subtract(player.position()).multiply(1.0, 0.0, 1.0);
		Vec3 ahead = toEnd.length() > 1.0 ? toEnd.normalize() : Vec3.directionFromRotation(0.0f, player.getYRot());

		// Behind the player, but not behind a wall.
		Vec3 eye = player.getEyePosition();
		Vec3 back = clip(player, eye, eye.add(ahead.scale(-BEHIND))).getLocation();
		Vec3 start = groundBelow(player, back);
		double room = clip(player, eye, eye.add(0.0, HIGHEST_PEAK + ROOM_ABOVE, 0.0)).getLocation().y - player.getY();
		double peak = Math.clamp(room - ROOM_ABOVE, LOWEST_PEAK, HIGHEST_PEAK);

		player.level().addFreshEntity(new WhaleEntity(player.level(), player, target, start, end, peak));
		BendingMotion.WHALE.play(player);
		player.level().playSound(null, start.x, start.y, start.z, ModSounds.WHALE_GATHER, SoundSource.PLAYERS, 1.2f, 0.6f);
		player.displayClientMessage(Component.translatable("message.elementalmod.whale.ride"), true);
		return true;
	}

	private static Vec3 aimedAt(ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		BlockHitResult hit = clip(player, eye, eye.add(look.scale(RANGE)));
		// A little off the wall that was hit, or the ground below would be inside of it.
		return groundBelow(player, hit.getType() == HitResult.Type.MISS ? hit.getLocation() : hit.getLocation().subtract(look.scale(0.4)));
	}

	private static Vec3 groundBelow(ServerPlayer player, Vec3 place) {
		return clip(player, place.add(0.0, 0.2, 0.0), place.subtract(0.0, GROUND_SEARCH, 0.0)).getLocation();
	}

	/** Water counts as ground too. */
	private static BlockHitResult clip(ServerPlayer player, Vec3 from, Vec3 to) {
		return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
	}
}
