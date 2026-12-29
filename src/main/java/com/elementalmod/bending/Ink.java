package com.elementalmod.bending;

import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The rules of ink. Whoever is hit stays stained for a while, and all ink hurts them more until then. Ink in the eyes makes
 * mobs lose whoever they are after, and players see nothing.
 */
public final class Ink {
	private static final int STAIN_TICKS = 120;
	private static final int FIRST_STROKE_TICKS = 200;
	private static final float STAINED = 1.25f;
	private static final float DEEP_BLACK = 1.5f;
	private static final float PLAYER_SHARE = 0.6f;
	/** Somebody this close is found without eyes too. */
	private static final double GROPING = 2.4;
	private static final int DRIP_TICKS = 4;

	/** Who is stained or blind, and until which game time. */
	private static final Map<LivingEntity, Long> STAINED_UNTIL = new WeakHashMap<>();
	private static final Map<LivingEntity, Long> BLIND_UNTIL = new WeakHashMap<>();

	private Ink() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			STAINED_UNTIL.clear();
			BLIND_UNTIL.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			STAINED_UNTIL.entrySet().removeIf(entry -> !lasts(entry.getKey(), entry.getValue()));
			BLIND_UNTIL.entrySet().removeIf(entry -> !lasts(entry.getKey(), entry.getValue()));
			if (server.getTickCount() % DRIP_TICKS == 0) {
				STAINED_UNTIL.keySet().forEach(target -> spray((ServerLevel) target.level(), target.position().add(0.0, target.getBbHeight() * 0.6, 0.0), 1, target.getBbWidth() * 0.35, 0.02));
			}
			BLIND_UNTIL.keySet().forEach(Ink::lose);
		});
	}

	private static boolean lasts(LivingEntity target, long until) {
		return target.isAlive() && !target.isRemoved() && target.level().getGameTime() < until;
	}

	/** One blow with ink. Returns false when it did not hurt. */
	public static boolean strike(Entity ink, LivingEntity bender, LivingEntity target, float damage) {
		target.invulnerableTime = 0;
		float more = !isStained(target) ? 1.0f : BendingManager.has(bender, Skill.DEEP_BLACK) ? DEEP_BLACK : STAINED;
		if (!target.hurt(ink.damageSources().thrown(ink, bender), damage * more * (target instanceof Player ? PLAYER_SHARE : 1.0f))) {
			return false;
		}
		stain(bender, target);
		spray((ServerLevel) target.level(), target.getBoundingBox().getCenter(), 10, 0.25, 0.12);
		return true;
	}

	public static void stain(LivingEntity bender, LivingEntity target) {
		STAINED_UNTIL.put(target, target.level().getGameTime() + (BendingManager.has(bender, Skill.FIRST_STROKE) ? FIRST_STROKE_TICKS : STAIN_TICKS));
	}

	public static boolean isStained(LivingEntity target) {
		return lasts(target, STAINED_UNTIL.getOrDefault(target, 0L));
	}

	/** Takes the sight of somebody. Whoever bends ink themself sees through it. */
	public static void blind(LivingEntity bender, LivingEntity target, int ticks) {
		if (Attunement.is(target, Element.INK)) {
			return;
		}
		if (target instanceof Player) {
			target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0, false, false), bender);
		} else {
			BLIND_UNTIL.put(target, target.level().getGameTime() + ticks);
			lose(target);
		}
	}

	/** Whether a mob cannot see somebody, because it has ink in its eyes. */
	public static boolean isLostTo(LivingEntity mob, LivingEntity target) {
		return !BLIND_UNTIL.isEmpty() && lasts(mob, BLIND_UNTIL.getOrDefault(mob, 0L)) && mob.distanceTo(target) > GROPING;
	}

	private static void lose(LivingEntity blind) {
		if (blind instanceof Mob mob && mob.getTarget() != null && isLostTo(mob, mob.getTarget())) {
			mob.setTarget(null);
			mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
			mob.getNavigation().stop();
		}
	}

	/** Small black drops. */
	public static void spray(ServerLevel level, Vec3 place, int count, double wide, double speed) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACK_CONCRETE.defaultBlockState()), place.x, place.y, place.z, count, wide, wide, wide, speed);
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
