package com.elementalmod.ability.water;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.WhaleEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A whale of water breaks out of the ground behind the player, leaps over them and comes down where they
 * look. The longer the key is held, the larger it gets and the further it leaps. Pressing the key again while
 * it flies puts the player on its back.
 *
 * <p>Beats in ticks for a tap: 0 the water gathers behind the player, 14 the whale breaks out, 48 it lands.
 * Held, it breaks out 4 ticks after the key was let go.
 */
public class WhaleAbility extends ChargedAbility {
	private static final double RANGE = 22.0;
	private static final double RANGE_FULL = 38.0;
	private static final double BEHIND = 6.0;
	private static final double GROUND_SEARCH = 24.0;
	private static final double HIGHEST_PEAK = 7.0;
	private static final double HIGHEST_PEAK_FULL = 11.0;
	private static final double LOWEST_PEAK = 3.0;
	/** Between the middle of the whale and a ceiling. */
	private static final double ROOM_ABOVE = 1.5;

	public WhaleAbility(ResourceLocation id) {
		super(id, 90, 100, 900, 40);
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
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, player.getYRot());
		// Behind the player, but not behind a wall.
		Vec3 eye = player.getEyePosition();
		Vec3 back = clip(player, eye, eye.add(ahead.scale(-BEHIND))).getLocation();
		Vec3 start = groundBelow(player, back);
		player.level().addFreshEntity(new WhaleEntity(player, start));
		BendingMotion.WHALE.play(player);
		player.level().playSound(null, start.x, start.y, start.z, ModSounds.WHALE_GATHER, SoundSource.PLAYERS, 1.2f, 0.6f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		WhaleEntity whale = WhaleEntity.of(player);
		if (whale != null && whale.isHeld()) {
			whale.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		WhaleEntity whale = WhaleEntity.of(player);
		if (whale == null || !whale.isHeld()) {
			return;
		}
		double range = Mth.lerp(charge, RANGE, RANGE_FULL);
		double highest = Mth.lerp(charge, HIGHEST_PEAK, HIGHEST_PEAK_FULL);
		// A larger body needs more room.
		double above = ROOM_ABOVE * (1.0 + 0.7 * charge);
		Vec3 eye = player.getEyePosition();
		double room = clip(player, eye, eye.add(0.0, highest + above, 0.0)).getLocation().y - player.getY();
		LivingEntity target = Targeting.find(player, range);
		whale.grow(charge);
		whale.launch(target, target != null ? target.position() : aimedAt(player, range), Math.clamp(room - above, LOWEST_PEAK, highest));
		player.displayClientMessage(Component.translatable("message.elementalmod.whale.ride"), true);
	}

	private static Vec3 aimedAt(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		BlockHitResult hit = clip(player, eye, eye.add(look.scale(range)));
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
