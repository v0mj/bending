package com.elementalmod.bending;

import com.elementalmod.ability.Targeting;
import com.elementalmod.entity.BentFire;
import com.elementalmod.entity.BentLightning;
import com.elementalmod.entity.BoltEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The rules of lightning, the sub bending of fire. It shares the heat of fire: its hits heat the bender up, and at full
 * heat it hits harder. Whoever is wet leads it better, and a thunderstorm in the sky makes it stronger. It numbs, but nobody
 * burns from it.
 */
public final class Lightning {
	private static final float FIERCE = 1.4f;
	private static final float WET = 1.5f;
	private static final float THUNDER = 1.25f;
	private static final float PLAYER_SHARE = 0.55f;
	private static final int NUMB_TICKS = 16;
	private static final double OVERLOAD_RADIUS = 5.0;
	private static final float OVERLOAD_DAMAGE = 6.0f;
	private static final int OVERLOAD_MOST = 5;

	/** Living Battery: who took in a blow, so that their next Thunderbolt is fully charged at once. */
	private static final Set<UUID> BATTERIES = new HashSet<>();

	private Lightning() {
	}

	/** One blow with lightning. Everybody it leaps to feels it, however short the last blow is ago. */
	public static boolean strike(Entity bolt, LivingEntity bender, LivingEntity target, float damage) {
		target.invulnerableTime = 0;
		float exact = damage * (((BentFire) bolt).isFierce() ? FIERCE : 1.0f) * (Soaked.isWet(target) ? WET : 1.0f)
				* (target.level().isThundering() ? THUNDER : 1.0f) * (target instanceof Player ? PLAYER_SHARE : 1.0f);
		if (!target.hurt(bolt.damageSources().thrown(bolt, bender), exact)) {
			return false;
		}
		target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, NUMB_TICKS * (BendingManager.has(bender, Skill.FIRST_CHARGE) ? 2 : 1), 5, false, false), bender);
		return true;
	}

	/** Overload: whoever dies from lightning passes it on to everybody around. That does not go on any further. */
	static void overload(ServerPlayer owner, BentLightning source, LivingEntity dead) {
		if (!BendingManager.has(owner, Skill.OVERLOAD) || source instanceof BoltEntity bolt && bolt.isOverload()) {
			return;
		}
		List<LivingEntity> others = dead.level().getEntitiesOfClass(LivingEntity.class, dead.getBoundingBox().inflate(OVERLOAD_RADIUS),
						other -> other != dead && Targeting.canHurt(owner, other) && other.distanceTo(dead) < OVERLOAD_RADIUS && dead.hasLineOfSight(other))
				.stream().sorted(Comparator.comparingDouble(dead::distanceToSqr)).limit(OVERLOAD_MOST).toList();
		for (LivingEntity other : others) {
			BoltEntity bolt = new BoltEntity(owner, List.of(dead.getBoundingBox().getCenter(), other.getBoundingBox().getCenter()), 0.2f, false);
			bolt.setOverload();
			strike(bolt, owner, other, OVERLOAD_DAMAGE);
			dead.level().addFreshEntity(bolt);
		}
	}

	public static void fillBattery(ServerPlayer player) {
		if (BendingManager.has(player, Skill.LIVING_BATTERY)) {
			BATTERIES.add(player.getUUID());
		}
	}

	/** Whether the player has a blow stored up. It is used up by this. */
	public static boolean useBattery(ServerPlayer player) {
		return BATTERIES.remove(player.getUUID());
	}

	static void forget(UUID player) {
		BATTERIES.remove(player);
	}

	static void reset() {
		BATTERIES.clear();
	}
}
