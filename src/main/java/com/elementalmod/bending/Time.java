package com.elementalmod.bending;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.time.RewindAbility;
import com.elementalmod.entity.Freezable;
import com.elementalmod.entity.PastSelfEntity;
import com.elementalmod.entity.RewindEntity;
import com.elementalmod.entity.Stoppable;
import com.elementalmod.entity.TimeEntity;
import com.elementalmod.registry.ModParticles;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The rules of time. Nothing that hits somebody whose time stands still is felt, until it runs on: then all of it arrives at
 * once. Remembers where every player was during the last seconds, for Rewind and the Past Self.
 */
public final class Time {
	private static final float PLAYER_SHARE = 0.6f;
	private static final int DAZE_TICKS = 14;
	private static final float INTEREST = 1.25f;
	/** The most that can hit a player at once in this way. */
	private static final float MOST_FOR_PLAYERS = 13.0f;
	/** Eight seconds, as far back as Rewind can reach. */
	private static final int REMEMBERED_TICKS = 162;
	private static final int LAST_SECOND_WAIT = 900;
	private static final Map<LivingEntity, Debt> DEBTS = new HashMap<>();
	/** Where the players were, the newest place first. */
	private static final Map<UUID, Deque<Moment>> TRAILS = new HashMap<>();

	private Time() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DEBTS.clear();
			TRAILS.clear();
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> TRAILS.remove(handler.getPlayer().getUUID()));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return true;
			}
			if (entity.getVehicle() instanceof RewindEntity) {
				return false;
			}
			if (!isStopped(entity)) {
				return true;
			}
			// Flames and the like do not go on while time stands still.
			if (source.getEntity() != null) {
				store(entity, source, amount);
			}
			return false;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (source.getEntity() instanceof ServerPlayer player && taken > 0.0f && !(source.getDirectEntity() instanceof PastSelfEntity)) {
				PastSelfEntity past = TimeEntity.of(player, PastSelfEntity.class);
				if (past != null) {
					past.remember(entity, taken);
				}
			}
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player && turnsBack(player, source)));
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> isStopped(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			server.getPlayerList().getPlayers().forEach(Time::remember);
			for (LivingEntity target : List.copyOf(DEBTS.keySet())) {
				if (target.isRemoved() || !target.isAlive()) {
					DEBTS.remove(target);
				} else if (!isStopped(target)) {
					collect(target, DEBTS.remove(target));
				}
			}
		});
	}

	/** Whether the time of somebody stands still. */
	public static boolean isStopped(LivingEntity target) {
		return target instanceof Player ? ((Freezable) target).elementalmod$isFrozen() : Stoppable.isStopped(target);
	}

	private static void store(LivingEntity target, DamageSource source, float amount) {
		Debt before = DEBTS.get(target);
		DEBTS.put(target, new Debt(source, (before == null ? 0.0f : before.amount) + amount));
		ServerLevel level = (ServerLevel) target.level();
		spark(level, target.getBoundingBox().getCenter(), 7, 0.3, 0.1);
		level.playSound(null, target.getX(), target.getY(0.5), target.getZ(), ModSounds.TIME_STORE, SoundSource.PLAYERS, 0.8f, 0.9f + Math.min(1.0f, 0.06f * DEBTS.get(target).amount));
	}

	private static void collect(LivingEntity target, Debt debt) {
		float amount = debt.amount * (debt.source.getEntity() instanceof LivingEntity bender && BendingManager.has(bender, Skill.INTEREST) ? INTEREST : 1.0f);
		target.invulnerableTime = 0;
		target.hurt(debt.source, target instanceof Player ? Math.min(MOST_FOR_PLAYERS, amount) : amount);
		spark((ServerLevel) target.level(), target.getBoundingBox().getCenter(), 30, 0.3, 0.3);
		target.level().playSound(null, target.getX(), target.getY(0.5), target.getZ(), ModSounds.TIME_COLLECT, SoundSource.PLAYERS, 1.2f, 1.0f);
	}

	/** One blow with time. Returns false when it did not hurt. */
	public static boolean strike(Entity time, LivingEntity bender, LivingEntity target, float damage) {
		target.invulnerableTime = 0;
		if (!target.hurt(time.damageSources().thrown(time, bender), damage * (target instanceof Player ? PLAYER_SHARE : 1.0f))) {
			return false;
		}
		target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DAZE_TICKS, 1, false, false), bender);
		spark((ServerLevel) target.level(), target.getBoundingBox().getCenter(), 10, 0.25, 0.14);
		return true;
	}

	/** Golden sparks. */
	public static void spark(ServerLevel level, Vec3 place, int count, double wide, double speed) {
		level.sendParticles(ModParticles.SPARK_OF_TIME, place.x, place.y, place.z, count, wide, wide, wide, speed);
	}

	private static void remember(ServerPlayer player) {
		Deque<Moment> trail = TRAILS.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
		if (!trail.isEmpty() && trail.getFirst().level != player.level() || !player.isAlive()) {
			trail.clear();
		}
		if (player.getVehicle() instanceof RewindEntity || !player.isAlive()) {
			return;
		}
		trail.addFirst(new Moment(player.level(), player.position(), player.getYRot(), player.getHealth()));
		if (trail.size() > REMEMBERED_TICKS) {
			trail.removeLast();
		}
	}

	/** Where a player was during the last ticks, the newest place first. */
	public static List<Moment> trail(ServerPlayer player, int ticks) {
		return TRAILS.getOrDefault(player.getUUID(), new ArrayDeque<>()).stream().limit(ticks).toList();
	}

	public static void forget(ServerPlayer player) {
		TRAILS.remove(player.getUUID());
	}

	/** Last Second: instead of dying, time turns back, if Rewind is ready. */
	private static boolean turnsBack(ServerPlayer player, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !BendingManager.has(player, Skill.LAST_SECOND)
				|| BendingManager.get(player).cooldownRemaining(Abilities.REWIND.id(), player.level().getGameTime()) > 0) {
			return false;
		}
		player.setHealth(1.0f);
		if (!RewindAbility.turnBack(player)) {
			return false;
		}
		player.setHealth(Math.max(player.getHealth(), 6.0f));
		BendingManager.startCooldown(player, Abilities.REWIND, LAST_SECOND_WAIT);
		return true;
	}

	/** What somebody will feel when their time runs on. */
	private record Debt(DamageSource source, float amount) {
	}

	public record Moment(Level level, Vec3 place, float yaw, float health) {
	}
}
