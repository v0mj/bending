package com.elementalmod.client.bending;

import com.elementalmod.ability.Element;
import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.entity.RewindEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Remembers how players looked during the last seconds, for everything that comes out of the past. */
final class Trails {
	private static final int LENGTH = 165;
	private static final int WANTED_TICKS = 260;
	private static final Map<Player, Trail> TRAILS = new HashMap<>();

	private Trails() {
	}

	static void reset() {
		TRAILS.clear();
	}

	/** Someone bends shadow or time, so their past will be needed. */
	static void want(Player player) {
		TRAILS.computeIfAbsent(player, key -> new Trail()).wanted = WANTED_TICKS;
	}

	static void forget(Player player) {
		Trail trail = TRAILS.get(player);
		if (trail != null) {
			trail.copies.clear();
		}
	}

	static void tick(Minecraft client) {
		if (!client.gameRenderer.getMainCamera().isInitialized()) {
			return;
		}
		if (BendingMode.isActive() && (BendingMode.element() == Element.SHADOW || BendingMode.element() == Element.TIME)) {
			want(client.player);
		}
		TRAILS.entrySet().removeIf(entry -> entry.getKey().isRemoved() || entry.getKey().level() != client.level || --entry.getValue().wanted < 0);
		TRAILS.forEach((player, trail) -> {
			if (RewindEntity.isTurningBack(player)) {
				return;
			}
			BodyCopy copy = BodyCopy.of(player, 1.0f);
			if (copy != null) {
				trail.copies.addFirst(copy);
				if (trail.copies.size() > LENGTH) {
					trail.copies.removeLast();
				}
			}
		});
	}

	static int length(Player player) {
		Trail trail = TRAILS.get(player);
		return trail == null ? 0 : trail.copies.size();
	}

	/** How a player looked so many ticks ago, or as long ago as anybody remembers. Null when nobody does. */
	@Nullable
	static BodyCopy at(Player player, int ticksAgo) {
		Trail trail = TRAILS.get(player);
		return trail == null || trail.copies.isEmpty() ? null : trail.copies.get(Math.min(ticksAgo, trail.copies.size() - 1));
	}

	private static final class Trail {
		private final List<BodyCopy> copies = new ArrayList<>();
		private int wanted;
	}
}
