package com.elementalmod.bending;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Finds open water a bender can draw from. The server uses it for the refill speed and the client for
 * the stream it draws, so both agree without extra network traffic.
 */
public final class WaterSources {
	private static final int REACH_SIDEWAYS = 6;
	private static final int REACH_UPRIGHT = 4;
	private static final double MAX_DISTANCE = 7.5;
	/** Line of sight checks per search. Keeps a lake behind a wall from costing hundreds. */
	private static final int MAX_SIGHT_CHECKS = 12;

	private WaterSources() {
	}

	/** Returns the current source while it still works, so the stream does not jump around. */
	@Nullable
	public static BlockPos find(Player player, @Nullable BlockPos current) {
		Level level = player.level();
		if (current != null && isOpenWater(level, current) && isReachable(player, current)) {
			return current;
		}
		int checks = 0;
		// Goes outward from the player, so the first match is about the closest.
		for (BlockPos pos : BlockPos.withinManhattan(player.blockPosition(), REACH_SIDEWAYS, REACH_UPRIGHT, REACH_SIDEWAYS)) {
			if (!isOpenWater(level, pos)) {
				continue;
			}
			if (isReachable(player, pos)) {
				return pos.immutable();
			}
			if (++checks == MAX_SIGHT_CHECKS) {
				return null;
			}
		}
		return null;
	}

	/** The middle of the water's surface. */
	public static Vec3 surface(Level level, BlockPos pos) {
		return new Vec3(pos.getX() + 0.5, pos.getY() + level.getFluidState(pos).getHeight(level, pos), pos.getZ() + 0.5);
	}

	private static boolean isOpenWater(Level level, BlockPos pos) {
		if (!level.isLoaded(pos) || !level.getFluidState(pos).is(FluidTags.WATER)) {
			return false;
		}
		BlockPos above = pos.above();
		return level.getFluidState(above).isEmpty() && level.getBlockState(above).getCollisionShape(level, above).isEmpty();
	}

	private static boolean isReachable(Player player, BlockPos pos) {
		Vec3 eye = player.getEyePosition();
		Vec3 surface = surface(player.level(), pos).add(0.0, 0.15, 0.0);
		return eye.closerThan(surface, MAX_DISTANCE)
				&& player.level().clip(new ClipContext(eye, surface, ClipContext.Block.COLLIDER,
						ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
	}
}
