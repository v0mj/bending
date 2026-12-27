package com.elementalmod.entity;

import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A ball of whirling air that somebody sits on. It rushes over land and water alike, bounces, hops when
 * the rider jumps, floats down while they hold jump and rolls up walls it is steered against.
 */
public class WhirlballEntity extends RideEntity {
	/** Blocks per tick. */
	public static final double SPEED = 0.66;
	/** Height of the rider above the ground. The ball is in between. */
	public static final double HEIGHT = 1.4;
	/** Further than this above its place it falls freely, below that it is a spring. */
	private static final double SPRING_REACH = 0.3;
	private static final double HOP = 0.74;
	private static final double GRAVITY = 0.075;
	private static final double MAX_FALL_SPEED = 1.1;
	private static final double FLOAT_SPEED = 0.17;
	/** Also how fast it rolls up a wall. */
	private static final double MAX_CLIMB_SPEED = 0.42;
	private static final double LOOK_AHEAD_TICKS = 3.0;

	private static final int UPKEEP_INTERVAL_TICKS = 10;
	/** A little more than what comes back under the open sky. */
	private static final int UPKEEP = 6;

	public WhirlballEntity(EntityType<? extends WhirlballEntity> type, Level level) {
		super(type, level);
	}

	public WhirlballEntity(Level level, LivingEntity rider) {
		super(ModEntities.WHIRLBALL, level, rider);
	}

	@Override
	protected boolean pay(ServerPlayer rider) {
		return tickCount % UPKEEP_INTERVAL_TICKS != 0 || BendingManager.payUpkeep(rider, Element.WIND, UPKEEP, Skill.GLIDE);
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.WHIRLBALL_END;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		Vec3 flat = steered(rider, SPEED, 0.13, 0.05);
		double upward = getDeltaMovement().y;
		double above = getY() - HEIGHT - Math.max(heightOf(surfaceBelow(position())),
				heightOf(surfaceBelow(position().add(flat.scale(LOOK_AHEAD_TICKS)).add(0.0, 1.0, 0.0))));
		if (isRising() && above < SPRING_REACH && Math.abs(upward) < 0.3) {
			upward = HOP;
		} else if (above > SPRING_REACH) {
			upward = Math.max(upward - GRAVITY, -MAX_FALL_SPEED);
			if (isRising() && upward < -FLOAT_SPEED) {
				upward = Mth.lerp(0.35, upward, -FLOAT_SPEED);
			}
		} else {
			double sway = 0.05 * Math.sin(tickCount * 0.17);
			upward = Mth.clamp((upward + (sway - above) * 0.17) * 0.76, -MAX_FALL_SPEED, MAX_CLIMB_SPEED);
		}
		return new Vec3(flat.x, upward, flat.z);
	}

	private static double heightOf(Surface surface) {
		return surface == null ? Double.NEGATIVE_INFINITY : surface.y();
	}
}