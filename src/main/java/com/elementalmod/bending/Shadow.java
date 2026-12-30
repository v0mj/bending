package com.elementalmod.bending;

import com.elementalmod.ability.Element;
import com.elementalmod.entity.BentShadow;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.entity.NightfallEntity;
import com.elementalmod.entity.ShadowDiveEntity;
import com.elementalmod.registry.ModParticles;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The rules of shadow. It is stronger where it is dark, and whoever comes out of the shadows can hit harder once. Whoever bends
 * it sees in the dark, and nothing withers them.
 */
public final class Shadow {
	private static final int DARK = 7;
	private static final float IN_THE_DARK = 1.25f;
	private static final float PITCH_DARK = 1.5f;
	private static final float PLAYER_SHARE = 0.6f;
	private static final float AMBUSH = 1.5f;
	private static final int AMBUSH_TICKS = 60;
	private static final float FEAST = 4.0f;
	/** Until when the next blow of somebody is an ambush. */
	private static final Map<LivingEntity, Long> HIDDEN_UNTIL = new WeakHashMap<>();

	private Shadow() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> HIDDEN_UNTIL.clear());
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| !FadeEntity.isFaded(entity) && !ShadowDiveEntity.isDiving(entity) && !(source.is(DamageTypes.WITHER) && Attunement.is(entity, Element.SHADOW)));
		// Whoever strikes is no shadow any more.
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (!level.isClientSide) {
				FadeEntity.end(player);
			}
			return InteractionResult.PASS;
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (source.getDirectEntity() instanceof BentShadow && source.getEntity() instanceof ServerPlayer player && BendingManager.has(player, Skill.SHADOW_FEAST)) {
				player.heal(FEAST);
				spray(player.serverLevel(), player.position().add(0.0, 1.0, 0.0), 16, 0.4, 0.05);
			}
		});
	}

	public static boolean isDark(LivingEntity target) {
		return target.level().getMaxLocalRawBrightness(BlockPos.containing(target.getEyePosition())) <= DARK;
	}

	/** One blow with shadow. Returns false when it did not hurt. */
	public static boolean strike(Entity shadow, LivingEntity bender, LivingEntity target, float damage) {
		target.invulnerableTime = 0;
		float more = !isDark(target) ? 1.0f : BendingManager.has(bender, Skill.PITCH_DARK) ? PITCH_DARK : IN_THE_DARK;
		if (!(shadow instanceof NightfallEntity) && HIDDEN_UNTIL.getOrDefault(bender, 0L) > bender.level().getGameTime()) {
			more *= AMBUSH;
		}
		if (!target.hurt(shadow.damageSources().thrown(shadow, bender), damage * more * (target instanceof Player ? PLAYER_SHARE : 1.0f))) {
			return false;
		}
		if (!(shadow instanceof NightfallEntity)) {
			HIDDEN_UNTIL.remove(bender);
		}
		spray((ServerLevel) target.level(), target.getBoundingBox().getCenter(), 12, 0.25, 0.12);
		return true;
	}

	/** Somebody just came out of the shadows. */
	public static void surfaced(LivingEntity bender) {
		if (BendingManager.has(bender, Skill.AMBUSH)) {
			HIDDEN_UNTIL.put(bender, bender.level().getGameTime() + AMBUSH_TICKS);
		}
	}

	/** Everybody who was after them has lost them. */
	public static void loseSight(LivingEntity hidden) {
		hidden.level().getEntitiesOfClass(Mob.class, hidden.getBoundingBox().inflate(32.0), mob -> mob.getTarget() == hidden).forEach(mob -> {
			mob.setTarget(null);
			mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
			mob.getNavigation().stop();
		});
	}

	/** Dark scraps that rise and are gone. */
	public static void spray(ServerLevel level, Vec3 place, int count, double wide, double speed) {
		level.sendParticles(ModParticles.SHADE, place.x, place.y, place.z, count, wide, wide, wide, speed);
	}
}
