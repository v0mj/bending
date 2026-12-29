package com.elementalmod.bending;

import com.elementalmod.registry.ModSounds;
import com.elementalmod.entity.BentFire;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fire is the opposite of a meter that runs out. Every hit with it makes the bender hotter, and at full
 * heat their flames hit harder for a while. Whoever stops fighting cools down again.
 */
public final class Heat {
	public static final float FIERCE_DAMAGE = 1.4f;
	private static final float PER_DAMAGE = 0.025f;
	private static final float MOST_PER_HIT = 0.3f;
	private static final float KINDLING_SHARE = 1.25f;
	/** Without a hit for this long, the heat begins to fade. From full to none takes 12 seconds. */
	private static final int PATIENCE_TICKS = 120;
	private static final float COOLING = 1.0f / 240.0f;
	private static final int FIERCE_TICKS = 240;
	private static final int LONG_BLAZE_TICKS = 120;
	/** What Rekindle adds for each defeated enemy. */
	private static final int REKINDLE_TICKS = 60;
	private static final int HEAL_INTERVAL_TICKS = 40;
	private static final int SYNC_INTERVAL_TICKS = 5;
	/** First Spark: whoever is hit burns longer. */
	private static final float SPARK_SECONDS = 2.0f;

	private static final Map<UUID, State> STATES = new HashMap<>();

	private Heat() {
	}

	public static boolean isFierce(@Nullable LivingEntity bender) {
		return bender instanceof ServerPlayer player && fierce(player.getUUID());
	}

	static boolean fierce(UUID player) {
		State state = STATES.get(player);
		return state != null && state.fierce;
	}

	/** From 0 to 1. At full heat it shows how much of that time is left. */
	public static float of(UUID player) {
		State state = STATES.get(player);
		return state == null ? 0.0f : state.heat;
	}

	/**
	 * One blow with fire. Everybody feels the force of it, but creatures of fire only take half, and
	 * nobody who is wet catches fire. Returns whether it hurt.
	 */
	public static boolean strike(Entity fire, LivingEntity bender, LivingEntity target, float damage, float playerShare, float burnSeconds) {
		float exact = damage * (((BentFire) fire).isFierce() ? FIERCE_DAMAGE : 1.0f) * (target instanceof Player ? playerShare : 1.0f)
				* (target.getType().fireImmune() ? 0.5f : 1.0f);
		if (!target.hurt(fire.damageSources().thrown(fire, bender), exact)) {
			return false;
		}
		if (Soaked.isWet(target)) {
			((ServerLevel) target.level()).sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY(0.6), target.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
		} else {
			target.igniteForSeconds(burnSeconds + (BendingManager.has(bender, Skill.FIRST_SPARK) ? SPARK_SECONDS : 0.0f));
		}
		return true;
	}

	/** A hit with fire or lightning landed. */
	static void add(ServerPlayer player, float damage, boolean lightning) {
		State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
		state.lastHit = player.server.getTickCount();
		if (state.fierce) {
			return;
		}
		float share = BendingManager.has(player, Skill.KINDLING) ? KINDLING_SHARE : 1.0f;
		state.heat = Math.min(1.0f, state.heat + Math.min(MOST_PER_HIT, damage * PER_DAMAGE) * share);
		if (state.heat == 1.0f) {
			flareUp(player, state, lightning);
		}
		BendingManager.sync(player);
	}

	private static void flareUp(ServerPlayer player, State state, boolean lightning) {
		state.fierce = true;
		// In a ring around them, because close to their own eyes a flame fills the screen.
		for (int i = 0; i < 40; i++) {
			double angle = i * Math.PI / 20.0;
			player.serverLevel().sendParticles(lightning ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME, player.getX() + 1.3 * Math.cos(angle), player.getY() + 0.15,
					player.getZ() + 1.3 * Math.sin(angle), 0, 0.5 * Math.cos(angle), 0.6, 0.5 * Math.sin(angle), 0.2);
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FULL_HEAT, SoundSource.PLAYERS, 1.0f, 1.0f);
	}

	/** Rekindle: defeating someone with fire keeps the full heat for longer. */
	static void rekindle(ServerPlayer player) {
		State state = STATES.get(player.getUUID());
		if (state != null && state.fierce && BendingManager.has(player, Skill.REKINDLE)) {
			state.heat = Math.min(1.0f, state.heat + REKINDLE_TICKS / (float) fierceTicks(player));
			BendingManager.sync(player);
		}
	}

	private static int fierceTicks(ServerPlayer player) {
		return FIERCE_TICKS + (BendingManager.has(player, Skill.LONG_BLAZE) ? LONG_BLAZE_TICKS : 0);
	}

	static void tick(MinecraftServer server) {
		int now = server.getTickCount();
		STATES.entrySet().removeIf(entry -> {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			return player == null || !cool(player, entry.getValue(), now);
		});
	}

	/** Returns false when there is no heat left. */
	private static boolean cool(ServerPlayer player, State state, int now) {
		boolean slowly = BendingManager.has(player, Skill.SLOW_BURN);
		boolean changes = true;
		if (!player.isAlive()) {
			state.heat = 0.0f;
		} else if (state.fierce) {
			state.heat -= 1.0f / fierceTicks(player);
			if (now % HEAL_INTERVAL_TICKS == 0 && BendingManager.has(player, Skill.WARM_BLOOD)) {
				player.heal(1.0f);
			}
		} else if (now - state.lastHit > PATIENCE_TICKS * (slowly ? 2 : 1)) {
			state.heat -= COOLING * (slowly ? 0.5f : 1.0f);
		} else {
			changes = false;
		}
		if (state.heat > 0.0f) {
			if (changes && now % SYNC_INTERVAL_TICKS == 0) {
				BendingManager.sync(player);
			}
			return true;
		}
		if (state.fierce) {
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FULL_HEAT_END, SoundSource.PLAYERS, 0.7f, 1.0f);
		}
		state.heat = 0.0f;
		state.fierce = false;
		BendingManager.sync(player);
		return false;
	}

	static void reset() {
		STATES.clear();
	}

	private static final class State {
		private float heat;
		private boolean fierce;
		private int lastHit;
	}
}
