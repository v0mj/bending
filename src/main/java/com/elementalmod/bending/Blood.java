package com.elementalmod.bending;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Targeting;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/** The rules of blood bending: who has any blood, and that it gets stronger with the moon. */
public final class Blood {
	/** Bones, golems, slimes, flames and spirits. */
	private static final TagKey<EntityType<?>> BLOODLESS = TagKey.create(Registries.ENTITY_TYPE, ElementalMod.id("bloodless"));
	private static final float NIGHT = 1.25f;
	private static final float FULL_MOON = 1.5f;
	private static final float PLAYER_SHARE = 0.6f;

	private Blood() {
	}

	public static boolean isIn(LivingEntity target) {
		return !target.getType().is(BLOODLESS);
	}

	/** 1 by day, more at night and most under a full moon. */
	public static float power(Level level) {
		if (!level.isNight()) {
			return 1.0f;
		}
		return level.getMoonPhase() == 0 ? FULL_MOON : NIGHT;
	}

	/** Whom the player aims at, if there is blood in them. Otherwise null, and the player is told why. */
	@Nullable
	public static LivingEntity aim(ServerPlayer player, double range, float widest, float tallest) {
		Predicate<LivingEntity> canHold = target -> Targeting.canHold(player, target);
		LivingEntity target = Targeting.find(player, range, canHold.and(Blood::isIn));
		if (target == null) {
			Targeting.refuse(player, Targeting.find(player, range, canHold) == null ? "no_target" : "no_blood");
			return null;
		}
		if (target.getBbWidth() > widest || target.getBbHeight() > tallest) {
			Targeting.refuse(player, "too_big");
			return null;
		}
		return target;
	}

	/** One blow with blood. It comes from inside, so the pause after the last one does not protect anybody. */
	public static boolean strike(Entity blood, LivingEntity bender, LivingEntity target, float damage) {
		target.invulnerableTime = 0;
		return target.hurt(blood.damageSources().thrown(blood, bender), damage * power(target.level()) * (target instanceof Player ? PLAYER_SHARE : 1.0f));
	}
}
