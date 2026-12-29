package com.elementalmod.bending;

import com.elementalmod.ability.Art;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.entity.MoleEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The element a player has in their slots while bending mode is on. It keeps them safe from its own danger:
 * fire does not burn them, water does not drown them, with wind they can breathe inside a wall, and earth
 * catches them when they fall. Lava does not burn whoever bends it, and ink cannot
 * blind whoever paints with it. Blows with bent elements still hurt, or two benders of the same element could
 * not fight. Nothing reaches whoever is under the ground as a mole.
 */
public final class Attunement {
	/** Air that comes back each tick under water, as fast as it does above. */
	private static final int AIR_PER_TICK = 4;

	private static final Map<UUID, Art> ACTIVE = new HashMap<>();
	/** The same for the player at this computer. The client works out flames and air by itself too. */
	@Nullable
	private static Art own;

	private Attunement() {
	}

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return true;
			}
			return !(source.is(DamageTypes.IN_WALL) && is(entity, Element.WIND)) && !(source.is(DamageTypeTags.IS_FALL) && is(entity, Element.EARTH))
					&& !MoleEntity.isUnder(entity);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(player -> {
			// Somebody may have run out of breath before they turned to water.
			if (player.isAlive() && player.getAirSupply() < player.getMaxAirSupply() && is(player, Element.WATER)) {
				player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + AIR_PER_TICK));
			}
			if (is(player, Element.INK)) {
				player.removeEffect(MobEffects.BLINDNESS);
				player.removeEffect(MobEffects.DARKNESS);
			}
		}));
	}

	public static void set(ServerPlayer player, @Nullable Art art) {
		if (art == null) {
			ACTIVE.remove(player.getUUID());
		} else {
			ACTIVE.put(player.getUUID(), art);
		}
	}

	/** Only for the client. */
	public static void setOwn(@Nullable Art art) {
		own = art;
	}

	/** Whoever bends a sub bending has the protection of its element too. */
	public static boolean is(Entity entity, Element element) {
		Art art = artOf(entity);
		return art != null && art.element() == element;
	}

	public static boolean is(Entity entity, SubBending sub) {
		return artOf(entity) == sub;
	}

	@Nullable
	private static Art artOf(Entity entity) {
		if (entity instanceof ServerPlayer) {
			return ACTIVE.get(entity.getUUID());
		}
		return entity instanceof Player player && player.isLocalPlayer() ? own : null;
	}
}
