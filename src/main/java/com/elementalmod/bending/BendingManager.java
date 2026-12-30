package com.elementalmod.bending;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Art;
import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.entity.BentBlood;
import com.elementalmod.entity.BentEarth;
import com.elementalmod.entity.BentFire;
import com.elementalmod.entity.BentInk;
import com.elementalmod.entity.BentLava;
import com.elementalmod.entity.BentLightning;
import com.elementalmod.entity.BentShadow;
import com.elementalmod.entity.BentSound;
import com.elementalmod.entity.BentTime;
import com.elementalmod.entity.EarwormEntity;
import com.elementalmod.entity.FrozenEntity;
import com.elementalmod.entity.HumEntity;
import com.elementalmod.entity.ObsidianEntity;
import com.elementalmod.entity.PhoenixEntity;
import com.elementalmod.entity.RedirectEntity;
import com.elementalmod.entity.StoneArmorEntity;
import com.elementalmod.entity.StormEyeEntity;
import com.elementalmod.entity.WindEntity;
import com.elementalmod.network.BendingSyncPayload;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The server's authority over bending: stores the state, checks casts, refills the meter and syncs it. */
public final class BendingManager {
	private static final int REGEN_INTERVAL_TICKS = 10;
	private static final int REGEN_DRY = 1;
	private static final int REGEN_NEAR_WATER = 3;
	private static final int REGEN_WET = 5;
	private static final int REGEN_DRY_SKILLED = 2;
	private static final int REGEN_NEAR_WATER_SKILLED = 5;
	private static final int REGEN_WET_SKILLED = 8;
	private static final int WATER_SEARCH_INTERVAL_TICKS = 5;
	/** Water counts as near for this long after it was last seen, so the meter does not flicker at the edge. */
	private static final int NEAR_WATER_TICKS = 10;
	/** What Returning Tide gives back for each defeated target. */
	private static final int TIDE_WATER = 20;
	/** What Red Harvest gives back for each defeated target. */
	private static final int HARVEST_WATER = 30;
	private static final float HARVEST_HEALING = 4.0f;
	/** How often Healing Spring gives back half a heart. */
	private static final int HEAL_INTERVAL_TICKS = 40;
	/** A key let go this quickly was only tapped, so the move does not grow yet. */
	private static final int TAP_TICKS = 4;

	/** The moves that players are holding right now. */
	private static final Map<UUID, Charge> CHARGES = new HashMap<>();
	/** Fractions of water that discounts leave over. They are paid as soon as they add up to a whole one. */
	private static final Map<UUID, Float> OWED = new HashMap<>();
	/** The players who have water around them. They bend it without using up their own. */
	private static final Map<UUID, WaterNearby> NEAR_WATER = new HashMap<>();

	private static final AttachmentType<BendingData> BENDING = AttachmentRegistry.<BendingData>builder()
			.initializer(() -> BendingData.DEFAULT)
			.persistent(BendingData.CODEC)
			.copyOnDeath()
			.buildAndRegister(ElementalMod.id("bending"));

	private BendingManager() {
	}

	public static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.getPlayer()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> sync(newPlayer));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			CHARGES.remove(handler.getPlayer().getUUID());
			OWED.remove(handler.getPlayer().getUUID());
			NEAR_WATER.remove(handler.getPlayer().getUUID());
			Ground.forget(handler.getPlayer().getUUID());
			Lightning.forget(handler.getPlayer().getUUID());
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (isBentWater(source) && !(source.getDirectEntity() instanceof BentBlood)) {
				Soaked.soak(entity);
			}
			if (source.getDirectEntity() instanceof BentFire && source.getEntity() instanceof ServerPlayer player && taken > 0.0f) {
				Heat.add(player, taken, source.getDirectEntity() instanceof BentLightning);
			}
			if (source.getEntity() != null && taken > 0.0f) {
				FrozenEntity.onBlow(entity, source.getEntity());
				StoneArmorEntity.onBlow(entity, source);
				HumEntity.onBlow(entity, source, taken);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Soaked.reset();
			Heat.reset();
			Lightning.reset();
			Resonance.reset();
			Ground.reset();
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player
				&& (ObsidianEntity.blocks(player, source) || RedirectEntity.takesIn(player, source, amount) || HumEntity.drownsOut(player, source))));
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> EarwormEntity.isIn(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player && PhoenixEntity.saves(player, source)));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			returnTide(source);
			catchSecondWind(source);
			if (source.getEntity() instanceof ServerPlayer player && source.getDirectEntity() instanceof BentBlood && has(player, Skill.RED_HARVEST)) {
				set(player, get(player).withWater(get(player).water() + HARVEST_WATER));
				Blood.heal(player, HARVEST_HEALING);
			}
			if (source.getEntity() instanceof ServerPlayer player && source.getDirectEntity() instanceof BentLightning lightning) {
				Lightning.overload(player, lightning, entity);
			}
			if (source.getEntity() instanceof ServerPlayer player && source.getDirectEntity() instanceof BentFire) {
				Heat.rekindle(player);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Soaked.tick(server.getTickCount());
			Heat.tick(server);
			Ground.tick(server);
			if (server.getTickCount() % WATER_SEARCH_INTERVAL_TICKS == 0) {
				server.getPlayerList().getPlayers().forEach(BendingManager::lookForWater);
			}
			CHARGES.entrySet().removeIf(entry -> !grow(server, entry.getKey(), entry.getValue()));
			if (server.getTickCount() % REGEN_INTERVAL_TICKS == 0) {
				server.getPlayerList().getPlayers().forEach(BendingManager::regenerate);
			}
			if (server.getTickCount() % HEAL_INTERVAL_TICKS == 0) {
				server.getPlayerList().getPlayers().stream().filter(player -> player.isAlive() && player.isInWater() && has(player, Skill.HEALING_SPRING))
						.forEach(player -> player.heal(1.0f));
			}
		});
	}

	public static BendingData get(ServerPlayer player) {
		return player.getAttachedOrCreate(BENDING);
	}

	public static void set(ServerPlayer player, BendingData data) {
		BendingData before = get(player);
		player.setAttached(BENDING, data);
		sync(player);
		for (Art art : Art.all()) {
			if (data.level(art) > before.level(art)) {
				player.displayClientMessage(Component.translatable("message.elementalmod.level_up",
						Component.translatable("element.elementalmod." + art.id()), data.level(art),
						Component.keybind("key.elementalmod.skill_tree")), true);
				player.playNotifySound(ModSounds.LEVEL_UP, SoundSource.PLAYERS, 0.6f, 1.2f);
			}
		}
	}

	/** Whether somebody has learned a skill. Only players can, so it is false for everybody else. */
	public static boolean has(@Nullable LivingEntity bender, Skill skill) {
		return bender instanceof ServerPlayer player && get(player).has(skill);
	}

	/** Whether moves of this element take nothing from the meter: water while there is some around, the others always. */
	public static boolean isFree(ServerPlayer player, Element element) {
		return !element.hasMeter() || NEAR_WATER.containsKey(player.getUUID());
	}

	private static void lookForWater(ServerPlayer player) {
		UUID id = player.getUUID();
		WaterNearby before = NEAR_WATER.get(id);
		int now = player.server.getTickCount();
		BlockPos source = WaterSources.find(player, before == null ? null : before.source);
		if (source != null || player.isInWaterRainOrBubble()) {
			NEAR_WATER.put(id, new WaterNearby(source, now));
			if (before == null) {
				sync(player);
			}
		} else if (before != null && now - before.lastSeen >= NEAR_WATER_TICKS) {
			NEAR_WATER.remove(id);
			sync(player);
		}
	}

	/**
	 * Takes water for something a player does during a move, and counts it as practice. The amount is
	 * without discounts. Returns false if there is not enough.
	 */
	public static boolean pay(ServerPlayer player, int water) {
		return pay(player, Element.WATER, water, 1.0f, water);
	}

	/** Takes water for keeping a move going. This is no practice, or waiting would earn levels. */
	public static boolean payUpkeep(ServerPlayer player, int water, Skill halvedBy) {
		return pay(player, Element.WATER, water, get(player).has(halvedBy) ? 0.5f : 1.0f, 0);
	}

	private static boolean pay(ServerPlayer player, Art art, int amount, float share, int practice) {
		BendingData data = get(player);
		if (isFree(player, art.element())) {
			set(player, data.withPractice(art, practice));
			return true;
		}
		float exact = amount * share * data.costShare(art) + OWED.getOrDefault(player.getUUID(), 0.0f);
		int whole = (int) (exact + 0.001f);
		if (data.water() < whole) {
			return false;
		}
		OWED.put(player.getUUID(), Math.max(0.0f, exact - whole));
		set(player, data.withWater(data.water() - whole).withPractice(art, practice));
		return true;
	}

	/** For moves that go on for a while: their cooldown starts when they end. */
	public static void startCooldown(ServerPlayer player, Ability ability) {
		startCooldown(player, ability, 0);
	}

	/** The same with some more ticks to wait. */
	public static void startCooldown(ServerPlayer player, Ability ability, int extraTicks) {
		set(player, get(player).withCooldown(ability, player.level().getGameTime(), extraTicks));
	}

	/** Spends points on a skill, if the player has enough and the way to it is open. */
	public static void learn(ServerPlayer player, Skill skill) {
		BendingData data = get(player);
		if (data.canLearn(skill)) {
			set(player, data.withSkill(skill));
		}
	}

	private static boolean isBentWater(DamageSource source) {
		Entity direct = source.getDirectEntity();
		return direct != null && !(direct instanceof WindEntity) && !(direct instanceof BentSound) && !(direct instanceof BentFire) && !(direct instanceof BentEarth) && !(direct instanceof BentLava) && !(direct instanceof BentInk) && !(direct instanceof BentShadow) && !(direct instanceof BentTime)
				&& BuiltInRegistries.ENTITY_TYPE.getKey(direct.getType()).getNamespace().equals(ElementalMod.MOD_ID);
	}

	/** Returning Tide: defeating someone with bent water gives some of it back. */
	private static void returnTide(DamageSource source) {
		if (source.getEntity() instanceof ServerPlayer player && isBentWater(source) && get(player).has(Skill.RETURNING_TIDE)) {
			BendingData data = get(player);
			set(player, data.withWater(data.water() + TIDE_WATER));
		}
	}

	/** Second Wind: defeating someone with wind makes all moves of wind ready again. What the shield flung counts too, sound does not. */
	private static void catchSecondWind(DamageSource source) {
		Entity direct = source.getDirectEntity();
		if (source.getEntity() instanceof ServerPlayer player && has(player, Skill.SECOND_WIND)
				&& (direct instanceof WindEntity && !(direct instanceof BentSound) || direct != null && direct.getTags().contains(StormEyeEntity.FLUNG_TAG))) {
			set(player, get(player).withoutCooldowns(Element.WIND));
		}
	}

	/** Casts the ability, or starts growing it, if the player is allowed to. Returns whether it did. */
	public static boolean tryCast(ServerPlayer player, ResourceLocation abilityId) {
		Ability ability = Abilities.get(abilityId);
		if (ability == null || !player.isAlive() || player.isSpectator() || CHARGES.containsKey(player.getUUID())) {
			return false;
		}
		if (EarwormEntity.isIn(player)) {
			player.displayClientMessage(Component.translatable("message.elementalmod.earworm.stuck"), true);
			return false;
		}
		if (Time.isStopped(player)) {
			player.displayClientMessage(Component.translatable("message.elementalmod.time.stuck"), true);
			return false;
		}
		if (ability.stop(player)) {
			return true;
		}

		BendingData data = get(player);
		long now = player.level().getGameTime();
		int cost = isFree(player, ability.element()) ? 0 : data.costOf(ability);
		if (data.water() < cost || data.cooldownRemaining(abilityId, now) > 0) {
			return false;
		}

		if (ability instanceof ChargedAbility charged) {
			if (!charged.begin(player)) {
				return false;
			}
			CHARGES.put(player.getUUID(), new Charge(charged, data.chargeTicksOf(charged)));
			if (charged.growsInHand()) {
				BendingMotion.CHARGE.play(player);
			}
			set(player, data.withWater(data.water() - cost).withPractice(ability.art(), ability.cost()));
			return true;
		}
		if (!ability.cast(player)) {
			return false;
		}
		set(player, data.withWater(data.water() - cost).withPractice(ability.art(), ability.cost()).withCooldown(ability, now));
		return true;
	}

	/** Lets go of the move the player is holding, if there is one. */
	public static void release(ServerPlayer player) {
		Charge charge = CHARGES.remove(player.getUUID());
		if (charge == null) {
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			BendingMotion.CHARGE_END.play(player);
			sync(player);
			return;
		}
		charge.ability.release(player, charge.level());
		startCooldown(player, charge.ability);
	}

	/** How far the move in the hand has grown, 0 to 1, or BendingSyncPayload.NO_CHARGE. */
	public static float charge(ServerPlayer player) {
		Charge charge = CHARGES.get(player.getUUID());
		return charge == null || !charge.ability.growsInHand() ? BendingSyncPayload.NO_CHARGE : charge.level();
	}

	public static boolean isHolding(ServerPlayer player, Ability ability) {
		Charge charge = CHARGES.get(player.getUUID());
		return charge != null && charge.ability == ability;
	}

	/** One tick of growth, paid with water. Returns false when the player can no longer hold the move. */
	private static boolean grow(MinecraftServer server, UUID id, Charge charge) {
		ServerPlayer player = server.getPlayerList().getPlayer(id);
		if (player == null) {
			return false;
		}
		if (!player.isAlive() || player.isSpectator()) {
			BendingMotion.CHARGE_END.play(player);
			send(player, BendingSyncPayload.NO_CHARGE);
			return false;
		}
		ChargedAbility ability = charge.ability;
		ability.whileHeld(player, charge.level());
		if (++charge.heldTicks <= TAP_TICKS || charge.grownTicks == charge.ticks) {
			return true;
		}
		int due = (charge.grownTicks + 1) * (ability.maxCost() - ability.cost()) / charge.ticks - charge.paid;
		// Before paying, which also tells the client how far it has grown.
		charge.grownTicks++;
		if (!pay(player, ability.art(), due, 1.0f, due)) {
			// The meter is empty. It goes on when some has come back.
			charge.grownTicks--;
			return true;
		}
		charge.paid += due;
		if (charge.grownTicks == 1 && ability.isHeardGrowing()) {
			play(player, switch (ability.element()) {
				case WATER -> ModSounds.WATER_GROW;
				case WIND -> ModSounds.WIND_GROW;
				case FIRE -> ModSounds.FIRE_GROW;
				case EARTH -> ModSounds.EARTH_GROW;
				case INK -> ModSounds.INK_GROW;
				case SHADOW -> ModSounds.SHADOW_GROW;
				case TIME -> ModSounds.TIME_GROW;
			});
		} else if (charge.grownTicks == charge.ticks && ability.isHeardGrowing()) {
			play(player, switch (ability.element()) {
				case WATER -> ModSounds.WATER_GROWN;
				case WIND -> ModSounds.WIND_GROWN;
				case FIRE -> ModSounds.FIRE_GROWN;
				case EARTH -> ModSounds.EARTH_GROWN;
				case INK -> ModSounds.INK_GROWN;
				case SHADOW -> ModSounds.SHADOW_GROWN;
				case TIME -> ModSounds.TIME_GROWN;
			});
		}
		return true;
	}

	private static void play(ServerPlayer player, SoundEvent sound) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.8f, 1.0f);
	}

	private static void regenerate(ServerPlayer player) {
		BendingData data = get(player);
		if (player.isAlive() && data.water() < data.maxWater()) {
			set(player, data.withWater(data.water() + regeneration(player, data)));
		}
	}

	private static int regeneration(ServerPlayer player, BendingData data) {
		boolean wellspring = data.has(Skill.WELLSPRING);
		if (player.isInWaterRainOrBubble()) {
			return wellspring ? REGEN_WET_SKILLED : REGEN_WET;
		}
		if (NEAR_WATER.containsKey(player.getUUID())) {
			return wellspring ? REGEN_NEAR_WATER_SKILLED : REGEN_NEAR_WATER;
		}
		return data.has(Skill.MORNING_DEW) ? REGEN_DRY_SKILLED : REGEN_DRY;
	}

	static void sync(ServerPlayer player) {
		if (player.connection != null && ServerPlayNetworking.canSend(player, BendingSyncPayload.TYPE)) {
			send(player, charge(player));
		}
	}

	private static void send(ServerPlayer player, float charge) {
		UUID id = player.getUUID();
		ServerPlayNetworking.send(player, new BendingSyncPayload(get(player), charge, NEAR_WATER.containsKey(id), Heat.of(id), Heat.fierce(id)));
	}

	/**
	 * @param source   the open water that was found, or null if the player is in water or rain
	 * @param lastSeen the server tick at which there was water for the last time
	 */
	private record WaterNearby(@Nullable BlockPos source, int lastSeen) {
	}

	private static final class Charge {
		private final ChargedAbility ability;
		/** Ticks of growth until it is full, for this player. */
		private final int ticks;
		private int heldTicks;
		private int grownTicks;
		/** Water spent on growing, on top of the cost of a tap and without discounts. */
		private int paid;

		private Charge(ChargedAbility ability, int ticks) {
			this.ability = ability;
			this.ticks = ticks;
		}

		private float level() {
			return grownTicks / (float) ticks;
		}
	}
}
