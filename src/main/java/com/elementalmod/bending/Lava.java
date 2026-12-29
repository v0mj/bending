package com.elementalmod.bending;

import com.elementalmod.ability.Targeting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The rules of lava, the sub bending of earth. Like earth it has no meter. Whoever it touches burns. On somebody who is wet it
 * turns to stone instead, which slows them down. It never changes blocks and never sets the world on fire.
 */
public final class Lava {
	private static final float PLAYER_SHARE = 0.6f;
	private static final float FIRE_CREATURE_SHARE = 0.5f;
	private static final float BURNING_SHARE = 1.2f;
	private static final float BURN_SECONDS = 4.0f;
	private static final int CRUST_TICKS = 45;

	private Lava() {
	}

	/** One blow with lava. Returns whether it hurt. */
	public static boolean strike(Entity lava, LivingEntity bender, LivingEntity target, float damage) {
		target.invulnerableTime = 0;
		float exact = damage * (target instanceof Player ? PLAYER_SHARE : 1.0f) * (target.getType().fireImmune() ? FIRE_CREATURE_SHARE : 1.0f)
				* (target.isOnFire() && BendingManager.has(bender, Skill.MOLTEN_CORE) ? BURNING_SHARE : 1.0f);
		if (!target.hurt(lava.damageSources().thrown(lava, bender), exact)) {
			return false;
		}
		if (Soaked.isWet(target)) {
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CRUST_TICKS, 3), bender);
			((ServerLevel) target.level()).sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY(0.5), target.getZ(), 8, 0.3, 0.4, 0.3, 0.03);
			target.playSound(SoundEvents.FIRE_EXTINGUISH, 0.5f, 1.4f);
		} else {
			target.igniteForSeconds(BURN_SECONDS);
		}
		return true;
	}

	/** Whether somebody stands in lava that covers the ground around a place. */
	public static boolean covers(Vec3 place, double radius, LivingEntity target) {
		Vec3 way = target.position().subtract(place);
		return way.horizontalDistance() < radius + target.getBbWidth() * 0.3 && way.y > -2.0 && way.y < 1.6 && (target.onGround() || way.y < 0.5);
	}

	/** Throws somebody away from a place. Whoever is held stays where they are. */
	public static void push(LivingEntity target, Vec3 from, double speed, double upward) {
		double share = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (share <= 0.0 || Targeting.isHeld(target)) {
			return;
		}
		Vec3 out = target.position().subtract(from).multiply(1.0, 0.0, 1.0);
		out = out.length() < 0.05 ? Vec3.directionFromRotation(0.0f, target.getYRot() + 180.0f) : out.normalize();
		target.setDeltaMovement(out.scale(speed).add(0.0, upward, 0.0).scale(share));
		target.hasImpulse = true;
		target.hurtMarked = target instanceof ServerPlayer;
	}
}
