package com.elementalmod.ability.water;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.VineGrabEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Vines shoot up from the bottom of a lake, coil around the target and drag it under.
 *
 * <p>Beats in ticks: 0 the vines leave the floor, 8 they grab, then they pull and hold for 80, or 50
 * against players. The target must be in water at least two blocks deep, or stand close to it.
 */
public class UndertowAbility extends Ability {
	private static final double RANGE = 18.0;
	private static final int WATER_REACH = 6;
	private static final int MIN_DEPTH = 2;
	private static final int MAX_DEPTH = 24;

	public UndertowAbility(ResourceLocation id) {
		super(id, 35, 200);
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.find(player, RANGE);
		if (target == null) {
			return Targeting.refuse(player, "no_target");
		}
		Vec3 floor = findFloor(target);
		if (floor == null) {
			return Targeting.refuse(player, "undertow.no_water");
		}
		// Clears the reason why an earlier try failed.
		player.displayClientMessage(Component.empty(), true);
		player.level().addFreshEntity(new VineGrabEntity(player.level(), player, target, floor));
		BendingMotion.UNDERTOW.play(player);
		player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
				ModSounds.VINE_RISE, SoundSource.PLAYERS, 1.0f, 0.9f + player.getRandom().nextFloat() * 0.2f);
		return true;
	}

	/** The best spot to pull the target to: near it, but rather deep than right at the edge. */
	@Nullable
	private static Vec3 findFloor(LivingEntity target) {
		Level level = target.level();
		BlockPos center = target.blockPosition();
		Vec3 best = null;
		double bestScore = Double.MAX_VALUE;
		for (BlockPos column : BlockPos.betweenClosed(center.offset(-WATER_REACH, 0, -WATER_REACH), center.offset(WATER_REACH, 0, WATER_REACH))) {
			BlockPos.MutableBlockPos pos = column.mutable();
			if (isWater(level, pos)) {
				for (int i = 0; i < MAX_DEPTH && isWater(level, pos.above()); i++) {
					pos.move(0, 1, 0);
				}
			} else {
				for (int i = 0; i < WATER_REACH && !isWater(level, pos); i++) {
					pos.move(0, -1, 0);
				}
				// Something solid on top of the water would stop the pull.
				if (!isWater(level, pos) || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
					continue;
				}
			}
			Vec3 surface = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
			int depth = 0;
			while (depth < MAX_DEPTH && isWater(level, pos)) {
				depth++;
				pos.move(0, -1, 0);
			}
			double score = Math.hypot(surface.x - target.getX(), surface.z - target.getZ()) - 0.9 * Math.min(depth, 4);
			if (depth >= MIN_DEPTH && score < bestScore && (target.isInWater() || isOpen(target, surface))) {
				best = surface.add(0.0, -depth, 0.0);
				bestScore = score;
			}
		}
		return best;
	}

	private static boolean isWater(Level level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	private static boolean isOpen(LivingEntity target, Vec3 surface) {
		return target.level().clip(new ClipContext(target.getEyePosition(), surface.add(0.0, 0.4, 0.0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS;
	}
}
