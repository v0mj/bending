package com.elementalmod.client.bending;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Art;
import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.Attunement;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.hud.BendingHud;
import com.elementalmod.client.hud.SkillTreeScreen;
import com.elementalmod.network.AttunePayload;
import com.elementalmod.network.CastAbilityPayload;
import com.elementalmod.network.ReleaseAbilityPayload;
import com.elementalmod.network.TentaclesPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Bending mode. While it is on, the hotbar keys, both mouse buttons and the scroll wheel belong to
 * bending and never reach the player's items.
 */
public final class BendingMode {
	public static final int SLOTS = 9;

	private static final KeyMapping TOGGLE = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.elementalmod.toggle_bending", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.elementalmod"));
	private static final KeyMapping TENTACLES = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.elementalmod.tentacles", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.elementalmod"));
	public static final KeyMapping SWITCH_ELEMENT = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.elementalmod.switch_element", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.elementalmod"));
	public static final KeyMapping SUB_BENDING = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.elementalmod.sub_bending", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.elementalmod"));
	public static final KeyMapping SKILL_TREE = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.elementalmod.skill_tree", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.elementalmod"));

	private static boolean on;
	private static Element element = Element.WATER;
	/** The slot that is selected for each element. */
	private static final int[] selected = new int[Element.values().length];
	/** The sub bending in the slots, or null for the element itself. */
	@Nullable
	private static SubBending sub;
	private static final int[] selectedOfSub = new int[SubBending.values().length];

	/** What the server believes to be bent right now, or null while bending mode is off. */
	@Nullable
	private static Art attuned;

	/** The key that is growing a move, and the slot of that move. */
	@Nullable
	private static KeyMapping heldKey;
	private static int heldSlot;
	/** The held move could not start yet, because of its cooldown or too little water. */
	private static boolean waiting;
	/** Whether the mouse buttons are really down. The game itself is told that they are not. */
	private static boolean attackDown;
	private static boolean useDown;

	private BendingMode() {
	}

	public static void init() {
		// Loads the class, which registers the key.
	}

	public static boolean isActive() {
		Minecraft client = Minecraft.getInstance();
		return on && client.player != null && !client.player.isSpectator();
	}

	public static int selected() {
		return sub == null ? selected[element.ordinal()] : selectedOfSub[sub.ordinal()];
	}

	/** Whether the player holds the key of a move that grows. */
	public static boolean isGrowing(Ability ability) {
		return heldKey != null && !waiting && move(heldSlot) == ability;
	}

	/** The element whose moves are in the slots. */
	public static Element element() {
		return element;
	}

	/** The sub bending whose moves are in the slots, or null for the element itself. */
	@Nullable
	public static SubBending sub() {
		return sub;
	}

	/** What the slots belong to: the sub bending, or else the element. */
	public static Art art() {
		return sub == null ? element : sub;
	}

	/** How many slots there are. An element has all nine, a sub bending only as many as it has moves. */
	public static int slots() {
		return sub == null ? SLOTS : Math.min(SLOTS, moves().size());
	}

	private static List<Ability> moves() {
		return sub == null ? Abilities.of(element) : Abilities.of(sub);
	}

	/** The move in a slot, or null if the slot is empty. Slots follow registration order for now. */
	@Nullable
	public static Ability move(int slot) {
		List<Ability> moves = moves();
		return slot < Math.min(moves.size(), SLOTS) ? moves.get(slot) : null;
	}

	public static void reset() {
		on = false;
		element = Element.WATER;
		sub = null;
		attuned = null;
		Attunement.setOwn(null);
		Arrays.fill(selected, 0);
		Arrays.fill(selectedOfSub, 0);
		heldKey = null;
		attackDown = false;
		useDown = false;
	}

	/** Runs before the game handles its own keys, so presses used here are gone by then. */
	public static void tick(Minecraft client) {
		if (client.player == null || client.screen != null) {
			release();
			return;
		}
		if (SKILL_TREE.consumeClick()) {
			release();
			client.setScreen(new SkillTreeScreen(sub == null ? element : sub));
			return;
		}
		while (TOGGLE.consumeClick()) {
			on = !on;
			BendingHud.showMoveName();
			if (!on && TentaclesEffect.isOn(client.player)) {
				// Without bending mode the mouse could not use them.
				ClientPlayNetworking.send(new CastAbilityPayload(Abilities.TENTACLES.id()));
			}
		}
		while (TENTACLES.consumeClick()) {
			// Works from normal play too, and then turns bending mode on by itself.
			on = true;
			switchTo(Element.WATER, null);
			if (isActive() && sub == null) {
				press(client, Abilities.of(Element.WATER).indexOf(Abilities.TENTACLES), TENTACLES);
			}
		}
		if (!isActive()) {
			release();
			return;
		}

		while (SWITCH_ELEMENT.consumeClick()) {
			switchTo(element.next(), null);
		}
		while (SUB_BENDING.consumeClick()) {
			SubBending special = SubBending.of(element);
			if (special == null) {
				client.player.displayClientMessage(Component.translatable("message.elementalmod.no_sub_bending",
						Component.translatable("element.elementalmod." + element.id())), true);
			} else {
				switchTo(element, sub == null ? special : null);
			}
		}
		for (int slot = 0; slot < SLOTS; slot++) {
			while (client.options.keyHotbarSlots[slot].consumeClick()) {
				press(client, slot, client.options.keyHotbarSlots[slot]);
			}
		}
		while (client.options.keyAttack.consumeClick()) {
			if (TentaclesEffect.isOn(client.player)) {
				ClientPlayNetworking.send(new TentaclesPayload(false));
			} else {
				press(client, selected(), client.options.keyAttack);
			}
		}
		while (client.options.keyUse.consumeClick()) {
			if (TentaclesEffect.isOn(client.player)) {
				ClientPlayNetworking.send(new TentaclesPayload(true));
			} else {
				// The defensive move of what is in the slots.
				Ability shield = switch (art()) {
					case Element.WATER -> Abilities.TIDAL_WALL;
					case Element.WIND -> Abilities.STORM_EYE;
					case Element.FIRE -> Abilities.FIRE_WALL;
					case Element.EARTH -> Abilities.BULWARK;
					case Element.INK -> Abilities.PAPER_SCREEN;
					case Element.SHADOW -> Abilities.FADE;
					case Element.TIME -> Abilities.SLOW_ZONE;
					case SubBending.BLOOD -> Abilities.TRANSFUSION;
					case SubBending.LIGHTNING -> Abilities.REDIRECT;
					case SubBending.SOUND -> Abilities.HUM;
					case SubBending.LAVA -> Abilities.OBSIDIAN;
				};
				press(client, moves().indexOf(shield), client.options.keyUse);
			}
		}
		if (heldKey != null && !heldKey.isDown()) {
			release();
		} else if (heldKey != null && waiting && isReady(client, move(heldSlot))) {
			cast(client, heldSlot);
		}

		// Holding a button must not mine, attack or use an item either.
		attackDown = client.options.keyAttack.isDown();
		useDown = client.options.keyUse.isDown();
		client.options.keyAttack.setDown(false);
		client.options.keyUse.setDown(false);
	}

	/** Runs after the game has handled its keys. Remembers the buttons for the next tick, so they can hold a move. */
	public static void endTick(Minecraft client) {
		if (attackDown && client.screen == null) {
			client.options.keyAttack.setDown(true);
		}
		if (useDown && client.screen == null) {
			client.options.keyUse.setDown(true);
		}
		attackDown = false;
		useDown = false;
		attune();
	}

	/** The element or sub bending in the slots also protects the player, so the server has to know about it. */
	private static void attune() {
		Art now = isActive() ? art() : null;
		if (now != attuned && ClientPlayNetworking.canSend(AttunePayload.TYPE)) {
			attuned = now;
			Attunement.setOwn(now);
			ClientPlayNetworking.send(new AttunePayload(Optional.ofNullable(now)));
		}
	}

	/** Picks another move with the wheel. Returns whether bending used the scroll. */
	public static boolean scroll(double direction) {
		if (!isActive()) {
			return false;
		}
		int step = direction > 0 ? -1 : 1;
		int next = selected();
		do {
			next = Math.floorMod(next + step, SLOTS);
		} while (move(next) == null && next != selected());
		select(next);
		return true;
	}

	private static void select(int slot) {
		if (selected() != slot) {
			if (sub == null) {
				selected[element.ordinal()] = slot;
			} else {
				selectedOfSub[sub.ordinal()] = slot;
			}
			BendingHud.showMoveName();
		}
	}

	private static void switchTo(Element next, @Nullable SubBending nextSub) {
		// A move that is growing keeps its element.
		if ((element != next || sub != nextSub) && heldKey == null) {
			element = next;
			sub = nextSub;
			BendingHud.onElementChanged();
		}
	}

	private static void press(Minecraft client, int slot, KeyMapping key) {
		// One move at a time: while one grows, other keys do nothing.
		if (move(slot) == null || heldKey != null) {
			return;
		}
		select(slot);
		if (move(slot) instanceof ChargedAbility) {
			heldKey = key;
			heldSlot = slot;
		}
		cast(client, slot);
	}

	private static void release() {
		if (heldKey != null) {
			heldKey = null;
			if (ClientPlayNetworking.canSend(ReleaseAbilityPayload.TYPE)) {
				ClientPlayNetworking.send(ReleaseAbilityPayload.INSTANCE);
			}
		}
	}

	private static boolean isReady(Minecraft client, Ability move) {
		return ElementalModClient.canAfford(move) && ElementalModClient.bending().cooldownRemaining(move.id(), client.level.getGameTime()) == 0;
	}

	private static void cast(Minecraft client, int slot) {
		Ability move = move(slot);
		waiting = !isReady(client, move);

		if (!waiting) {
			BendingHud.onCast(slot);
			RechargeEffect.onCast();
		} else if (!ElementalModClient.canAfford(move)) {
			BendingHud.onMeterTooLow();
		}
		// The HUD only guesses. The server gets every press and decides.
		if (ClientPlayNetworking.canSend(CastAbilityPayload.TYPE)) {
			ClientPlayNetworking.send(new CastAbilityPayload(move.id()));
		}
	}
}
