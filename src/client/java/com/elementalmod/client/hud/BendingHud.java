package com.elementalmod.client.hud;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Ground;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.bending.BendingMode;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The bending mode HUD: a stream of the element with a bubble for each move, and an orb. For water the orb shows
 * how much is left, and is only there while the meter counts. For fire it shows how hot the player has become, and
 * at full heat how long that lasts. For earth it shows the ground that would be used. The others have none. The HUD takes the place of the hotbar while bending mode is on.
 * Art comes from tools/draw_bending_hud.py.
 */
public final class BendingHud {
	private static final Look WATER_LOOK = new Look("hud/", 0xBDEFFF, 0xB0EAFF, 0x5CC4F5, 230.0f);
	private static final Look WIND_LOOK = new Look("hud/wind_", 0xFFF3D6, 0xFFFFFF, 0xFFD9A0, 230.0f);
	/** Sparks fly up instead of falling. */
	private static final Look FIRE_LOOK = new Look("hud/fire_", 0xFFD58A, 0xFFE9A8, 0xFF8A2A, -40.0f);

	/** Crumbs that fall fast. */
	private static final Look EARTH_LOOK = new Look("hud/earth_", 0xF2DEB4, 0xC79A62, 0x7C5A3A, 330.0f);
	/** Black drops with some red among them. */
	private static final Look INK_LOOK = new Look("hud/ink_", 0xF5EDDB, 0xD23A22, 0x26242E, 260.0f);
	/** Scraps that float up. */
	private static final Look SHADOW_LOOK = new Look("hud/shadow_", 0xE2CCFF, 0xA25CFF, 0x2A1550, -30.0f);
	/** Golden sparks that sink. */
	private static final Look TIME_LOOK = new Look("hud/time_", 0xFFE9B0, 0xFFF3C8, 0xFFB23C, 60.0f);

	/** Thick drops. The orb still shows the water that is left, because blood is mostly water. */
	private static final Look BLOOD_LOOK = new Look("hud/blood_", 0xFFB3A6, 0xE8323C, 0x8E1022, 260.0f);

	/** Sparks that jump to all sides. The orb still shows the heat. */
	private static final Look LIGHTNING_LOOK = new Look("hud/lightning_", 0xCFE4FF, 0xFFFFFF, 0x7C8CFF, 40.0f);
	/** Bits of sound rise from the slots. */
	private static final Look SOUND_LOOK = new Look("hud/sound_", 0xFFD3EA, 0xFFE3F2, 0xFF6FB5, -30.0f);

	/** Embers that rise. */
	private static final Look LAVA_LOOK = new Look("hud/lava_", 0xFFD8A0, 0xFFE08A, 0xFF6A1A, -40.0f);

	private static final int HOTBAR_WIDTH = 182;
	private static final int SLOT_SPACING = 20;
	private static final int STREAM_WIDTH = 200;
	/** Pixels over which the front of the stream is rounded while it pours out. */
	private static final int STREAM_HEAD = 16;
	private static final int STREAM_HEIGHT = 22;
	/** Pixels over which the stream runs to a point where the orb would be. */
	private static final int STREAM_TAIL = 20;
	private static final int BUBBLE_SIZE = 20;
	private static final int RING_SIZE = 28;
	private static final int ICON_SIZE = 16;
	private static final int ORB_SIZE = 36;
	private static final int WATER_SIZE = 30;
	/** Even without any heat a small flame is left. */
	private static final float PILOT_FLAME = 0.14f;

	private static final float TRANSITION_SECONDS = 0.55f;
	/** Share of the transition in which the hotbar leaves. The stream arrives in the rest. */
	private static final float HOTBAR_EXIT = 0.3f;
	private static final float NAME_SECONDS = 2.0f;
	private static final float ORB_SECONDS = 0.35f;
	private static final float ALERT_SECONDS = 0.45f;
	private static final float PRESS_SECONDS = 0.2f;
	private static final float READY_SECONDS = 0.35f;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Droplet> DROPLETS = new ArrayList<>();
	private static final float[] sincePress = new float[BendingMode.SLOTS];
	private static final float[] sinceReady = new float[BendingMode.SLOTS];
	private static final boolean[] coolingDown = new boolean[BendingMode.SLOTS];

	private static long lastFrame;
	private static float transition;
	/** How far the orb is there, 0 to 1. */
	private static float orb;
	private static boolean hadOrb;
	/** What the orb belongs to. Wind has none, so while it shrinks away it still looks like the one before. */
	private static Element orbElement = Element.WATER;
	private static Look orbLook = WATER_LOOK;
	private static float shownHeat;
	private static float lastHeat;
	private static boolean wasFierce;
	private static float shownWater = BendingData.MAX_WATER;
	private static int lastWater = BendingData.MAX_WATER;
	/** How many slots there is room for. A sub bending has fewer, and the stream gets shorter with them. */
	private static float shownSlots = BendingMode.SLOTS;
	private static float slosh;
	private static float sinceAlert = ALERT_SECONDS;
	private static float sinceName = NAME_SECONDS;
	/** Shows the name of the element instead of the move, after a change. */
	private static boolean namesElement;

	static {
		Arrays.fill(sincePress, PRESS_SECONDS);
		Arrays.fill(sinceReady, READY_SECONDS);
	}

	private BendingHud() {
	}

	public static void showMoveName() {
		sinceName = 0;
		namesElement = false;
	}

	public static void onElementChanged() {
		sinceName = 0;
		namesElement = true;
		Arrays.fill(coolingDown, false);
	}

	private static Look look() {
		return switch (BendingMode.art()) {
			case Element.WATER -> WATER_LOOK;
			case Element.WIND -> WIND_LOOK;
			case Element.FIRE -> FIRE_LOOK;
			case Element.EARTH -> EARTH_LOOK;
			case Element.INK -> INK_LOOK;
			case Element.SHADOW -> SHADOW_LOOK;
			case Element.TIME -> TIME_LOOK;
			case SubBending.BLOOD -> BLOOD_LOOK;
			case SubBending.LIGHTNING -> LIGHTNING_LOOK;
			case SubBending.SOUND -> SOUND_LOOK;
			case SubBending.LAVA -> LAVA_LOOK;
		};
	}

	private static boolean isFire() {
		return BendingMode.element() == Element.FIRE;
	}

	private static boolean isEarth() {
		return BendingMode.art() == Element.EARTH;
	}

	private static boolean isOrbOf(Element element) {
		return orbElement == element;
	}

	/** How full the orb is, 0 to 1. */
	private static float fullness() {
		return isOrbOf(Element.FIRE) ? Mth.lerp(shownHeat, PILOT_FLAME, 1.0f) : Math.min(1.0f, shownWater / ElementalModClient.bending().maxWater());
	}

	public static void onCast(int slot) {
		sincePress[slot] = 0;
	}

	public static void onMeterTooLow() {
		sinceAlert = 0;
		slosh = Math.max(slosh, 1.5f);
	}

	/** Draws the hotbar, the bending HUD, or the change from one to the other. */
	public static void render(GuiGraphics graphics, DeltaTracker delta, Runnable vanillaHotbar) {
		advance();

		float exit = Mth.clamp(transition / HOTBAR_EXIT, 0.0f, 1.0f);
		if (exit < 1.0f) {
			graphics.pose().pushPose();
			graphics.pose().translate(0.0f, 26.0f * exit * exit, 0.0f);
			vanillaHotbar.run();
			graphics.pose().popPose();
		}

		float enter = Mth.clamp((transition - HOTBAR_EXIT) / (1.0f - HOTBAR_EXIT), 0.0f, 1.0f);
		if (enter > 0.0f) {
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			drawBending(graphics, delta, enter);
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
			RenderSystem.disableBlend();
		}
	}

	private static void advance() {
		long now = Util.getMillis();
		float seconds = Math.min((now - lastFrame) / 1000.0f, 0.1f);
		lastFrame = now;

		float direction = BendingMode.isActive() ? 1.0f : -1.0f;
		transition = Mth.clamp(transition + direction * seconds / TRANSITION_SECONDS, 0.0f, 1.0f);

		boolean hasMeter = ElementalModClient.hasMeter(BendingMode.element());
		boolean hasOrb = hasMeter || isFire() || isEarth();
		if (hasOrb) {
			orbElement = BendingMode.element();
			orbLook = look();
		}
		if (hasOrb != hadOrb && transition == 1.0f) {
			slosh = Math.max(slosh, 2.0f);
			splash(18);
		}
		hadOrb = hasOrb;
		advanceHeat(seconds);
		float change = transition == 0.0f ? 1.0f : seconds / ORB_SECONDS;
		orb = Mth.clamp(orb + (hasOrb ? change : -change), 0.0f, 1.0f);

		int water = ElementalModClient.bending().water();
		int spent = lastWater - water;
		if (spent > 2) {
			slosh = Math.min(slosh + spent * 0.2f, 3.5f);
			if (transition == 1.0f && hasMeter) {
				splash(Math.min(6 + spent / 2, 20));
			}
		}
		if (water > lastWater) {
			// Incoming water keeps the orb moving, more so when it comes in fast.
			slosh = Math.max(slosh, Math.min(0.3f + 0.25f * (water - lastWater), 1.6f));
		}
		lastWater = water;
		shownWater += (water - shownWater) * (1.0f - (float) Math.exp(-9.0f * seconds));
		slosh *= (float) Math.exp(-2.2f * seconds);

		shownSlots = transition == 0.0f ? BendingMode.slots() : Mth.lerp(1.0f - (float) Math.exp(-14.0f * seconds), shownSlots, BendingMode.slots());
		if (Math.abs(shownSlots - BendingMode.slots()) < 0.03f) {
			shownSlots = BendingMode.slots();
		}
		sinceAlert += seconds;
		sinceName += seconds;
		for (int slot = 0; slot < BendingMode.SLOTS; slot++) {
			sincePress[slot] += seconds;
			sinceReady[slot] += seconds;
		}
		DROPLETS.removeIf(droplet -> !droplet.advance(seconds));
	}

	private static void advanceHeat(float seconds) {
		float heat = ElementalModClient.heat();
		boolean fierce = ElementalModClient.isFierce();
		boolean seen = transition == 1.0f && isFire();
		if (heat > lastHeat + 0.02f) {
			slosh = Math.min(slosh + 6.0f * (heat - lastHeat), 3.5f);
			if (seen) {
				splash(5);
			}
		}
		if (fierce != wasFierce && seen) {
			slosh = 3.5f;
			splash(fierce ? 34 : 12);
			Arrays.fill(sinceReady, fierce ? 0.0f : READY_SECONDS);
		}
		if (fierce && seen && RANDOM.nextFloat() < 14.0f * seconds) {
			// As long as it lasts, the orb throws sparks.
			splash(1);
		}
		lastHeat = heat;
		wasFierce = fierce;
		shownHeat += (heat - shownHeat) * (1.0f - (float) Math.exp(-9.0f * seconds));
	}

	private static void drawBending(GuiGraphics graphics, DeltaTracker delta, float enter) {
		int left = graphics.guiWidth() / 2 - HOTBAR_WIDTH / 2 + Math.round((BendingMode.SLOTS - shownSlots) * SLOT_SPACING / 2.0f);
		int bottom = graphics.guiHeight();

		drawStream(graphics, left - 20, bottom - 24, enter);

		for (int slot = 0; slot < BendingMode.slots(); slot++) {
			float pop = Mth.clamp(shownSlots - slot, 0.0f, 1.0f) * popIn(Mth.clamp((enter - 0.2f - slot * 0.055f) / 0.36f, 0.0f, 1.0f));
			if (pop > 0.0f) {
				drawSlot(graphics, delta, slot, left + 11 + slot * SLOT_SPACING, bottom - 13, pop);
			}
		}
		float size = popIn(Math.min(enter / 0.45f, 1.0f)) * popIn(orb);
		if (size > 0.0f) {
			drawOrb(graphics, left - 24, bottom - 20, size);
		}
		DROPLETS.forEach(droplet -> droplet.draw(graphics, left - 24, bottom - 20));
		drawMoveName(graphics);
	}

	/** The stream pours out behind a rounded, spraying front. Without the orb it starts in a point. */
	private static void drawStream(GuiGraphics graphics, int x, int y, float enter) {
		int whole = STREAM_WIDTH - Math.round((BendingMode.SLOTS - shownSlots) * SLOT_SPACING);
		int length = Math.round(whole * easeOut(enter));
		int bodyStart = orb == 1.0f ? 0 : Math.min(STREAM_TAIL, length);
		int bodyEnd = whole == STREAM_WIDTH && enter == 1.0f ? length : Math.max(bodyStart, length - STREAM_HEAD);
		if (bodyEnd > bodyStart) {
			graphics.blitSprite(look().stream, STREAM_WIDTH, STREAM_HEIGHT, bodyStart, 0, x + bodyStart, y, bodyEnd - bodyStart, STREAM_HEIGHT);
		}
		for (int column = 0; column < bodyStart; column++) {
			float thickness = (float) Math.pow((column + 0.5f) / STREAM_TAIL, 0.6);
			drawColumn(graphics, x, y, column, Mth.lerp(orb, thickness, 1.0f));
		}
		for (int column = bodyEnd; column < length; column++) {
			drawColumn(graphics, x, y, column, (float) Math.pow(1.0f - (column - bodyEnd + 1.0f) / STREAM_HEAD, 0.65));
		}
		if (BendingMode.isActive() && length < whole - STREAM_HEAD && RANDOM.nextInt(3) != 0) {
			// Droplets are placed relative to the orb, whose center is 4 pixels left of the stream's start.
			DROPLETS.add(new Droplet(length + 2.0f, 6.0f + RANDOM.nextFloat() * 6.0f, look()));
		}
	}

	/** One column of the stream, cut off above and below. */
	private static void drawColumn(GuiGraphics graphics, int x, int y, int column, float thickness) {
		int inset = Math.round(STREAM_HEIGHT / 2.0f * (1.0f - thickness));
		int height = STREAM_HEIGHT - 2 * inset;
		if (height > 0) {
			graphics.blitSprite(look().stream, STREAM_WIDTH, STREAM_HEIGHT, column, inset, x + column, y + inset, 1, height);
		}
	}

	private static void drawSlot(GuiGraphics graphics, DeltaTracker delta, int slot, int x, int y, float scale) {
		Ability move = BendingMode.move(slot);
		PoseStack pose = graphics.pose();
		float press = Math.min(sincePress[slot] / PRESS_SECONDS, 1.0f);
		scale *= 1.0f - 0.22f * (1.0f - press);

		pose.pushPose();
		pose.translate(x, y, 0.0f);
		pose.scale(scale, scale, 1.0f);
		if (move == null) {
			centered(graphics, look().bubbleEmpty, BUBBLE_SIZE);
			pose.popPose();
			return;
		}

		centered(graphics, look().bubble, BUBBLE_SIZE);
		drawIcon(graphics, move, cooldownShare(move, delta));
		if (slot == BendingMode.selected()) {
			centered(graphics, look().ring, RING_SIZE);
		}
		drawReadyFlash(graphics, slot, cooldownShare(move, delta) > 0.0f);
		graphics.blitSprite(ElementalMod.id("hud/key_" + (slot + 1)), -11, -11, 5, 7);
		pose.popPose();
	}

	/** The icon fills up with water again as its cooldown runs out. */
	private static void drawIcon(GuiGraphics graphics, Ability move, float cooldown) {
		ResourceLocation icon = move.id().withPrefix("ability/");
		int half = ICON_SIZE / 2;
		boolean affordable = ElementalModClient.canAfford(move);
		int empty = Mth.ceil(ICON_SIZE * cooldown);

		if (empty > 0 || !affordable) {
			graphics.setColor(0.34f, 0.40f, 0.52f, 0.9f);
			graphics.blitSprite(icon, -half, -half, ICON_SIZE, ICON_SIZE);
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		}
		if (affordable && empty < ICON_SIZE) {
			graphics.blitSprite(icon, ICON_SIZE, ICON_SIZE, 0, empty, -half, empty - half, ICON_SIZE, ICON_SIZE - empty);
		}
		if (empty > 0 && empty < ICON_SIZE) {
			int reach = circleReach(empty - half, 6.6f);
			fill(graphics, -reach, empty - half, reach, empty - half + 1, 0xE0E8FBFF);
		}
	}

	private static void drawReadyFlash(GuiGraphics graphics, int slot, boolean cooling) {
		if (coolingDown[slot] && !cooling) {
			sinceReady[slot] = 0;
		}
		coolingDown[slot] = cooling;

		float flash = sinceReady[slot] / READY_SECONDS;
		if (flash < 1.0f) {
			float size = 0.95f + 0.45f * easeOut(flash);
			graphics.pose().pushPose();
			graphics.pose().scale(size, size, 1.0f);
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f - flash);
			centered(graphics, look().ring, RING_SIZE);
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
			graphics.pose().popPose();
		}
	}

	private static void drawOrb(GuiGraphics graphics, int x, int y, float scale) {
		float alert = Math.max(0.0f, 1.0f - sinceAlert / ALERT_SECONDS);
		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(x + 2.5f * alert * Mth.sin(sinceAlert * 55.0f), y, 0.0f);
		pose.scale(scale, scale, 1.0f);

		centered(graphics, orbLook.orbBack, ORB_SIZE);
		if (isOrbOf(Element.EARTH)) {
			drawGround(graphics);
		} else {
			drawOrbFill(graphics);
		}
		graphics.setColor(1.0f, 1.0f - 0.65f * alert, 1.0f - 0.7f * alert, 1.0f);
		centered(graphics, orbLook.orbGlass, ORB_SIZE);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);

		if (isOrbOf(Element.WATER)) {
			String amount = Integer.toString(Math.round(shownWater));
			int color = alert > 0.0f ? 0xFFFF9A8C : 0xFFF2FCFF;
			var font = Minecraft.getInstance().font;
			graphics.drawString(font, amount, -font.width(amount) / 2, -4, color, true);
			RenderSystem.enableBlend();
		}
		pose.popPose();
	}

	/** The ground the moves would be made of right now. Nothing is there when it is out of reach. */
	private static void drawGround(GuiGraphics graphics) {
		BlockState ground = Ground.under(Minecraft.getInstance().player);
		if (ground != null) {
			graphics.renderItem(new ItemStack(ground.getBlock()), -8, -8);
			RenderSystem.enableBlend();
			// The game draws items far in front, and the glass has to lie over it.
			graphics.pose().translate(0.0f, 0.0f, 180.0f);
		}
	}

	/** Water with waves, or fire with tongues that lick up. */
	private static void drawOrbFill(GuiGraphics graphics) {
		float share = fullness();
		boolean fire = isOrbOf(Element.FIRE);
		float surface = WATER_SIZE - share * (WATER_SIZE - 3);
		float height = (fire ? 2.4f + 0.6f * slosh : 0.9f + slosh) * Math.min(1.0f, share * 6.0f);
		float time = Util.getMillis() % 1_000_000L / 1000.0f * (fire ? 2.2f : 1.0f);

		int[] back = new int[WATER_SIZE];
		int[] front = new int[WATER_SIZE];
		for (int column = 0; column < WATER_SIZE; column++) {
			float tilt = slosh * 0.09f * (column - WATER_SIZE / 2.0f) * Mth.sin(time * 9.0f);
			back[column] = waveTop(surface - 1.2f + height * Mth.sin(column * 0.33f - time * 2.6f + 1.5f) - tilt);
			front[column] = waveTop(surface + height * Mth.sin(column * 0.27f + time * 3.4f)
					+ 0.4f * height * Mth.sin(column * 0.61f - time * 4.7f) + tilt);
		}

		if (orbLook == LIGHTNING_LOOK) {
			graphics.setColor(0.55f, 0.58f, 0.85f, 0.8f);
		} else if (fire) {
			graphics.setColor(0.75f, 0.62f, 0.66f, 0.8f);
		} else if (orbLook == BLOOD_LOOK) {
			graphics.setColor(0.66f, 0.6f, 0.7f, 0.8f);
		} else {
			graphics.setColor(0.62f, 0.80f, 0.95f, 0.75f);
		}
		drawWave(graphics, back);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		drawWave(graphics, front);
		int half = WATER_SIZE / 2;
		for (int column = 0; column < WATER_SIZE; column++) {
			int x = column - half;
			int y = front[column] - half;
			if (Math.hypot(x + 0.5, y + 0.5) < half - 0.5) {
				fill(graphics, x, y, x + 1, y + 1, 0xFF000000 | orbLook.nameColor);
			}
		}
	}

	private static int waveTop(float y) {
		return Mth.clamp(Math.round(y), 0, WATER_SIZE);
	}

	/** Draws the water below a wave line. Neighboring columns of equal height share one draw call. */
	private static void drawWave(GuiGraphics graphics, int[] tops) {
		int half = WATER_SIZE / 2;
		int start = 0;
		for (int column = 1; column <= WATER_SIZE; column++) {
			if (column == WATER_SIZE || tops[column] != tops[start]) {
				int top = tops[start];
				if (top < WATER_SIZE) {
					graphics.blitSprite(orbLook.orbFill, WATER_SIZE, WATER_SIZE, start, top,
							start - half, top - half, column - start, WATER_SIZE - top);
				}
				start = column;
			}
		}
	}

	private static void drawMoveName(GuiGraphics graphics) {
		Ability move = BendingMode.move(BendingMode.selected());
		float left = NAME_SECONDS - sinceName;
		int alpha = Math.round(255 * Mth.clamp(left / 0.5f, 0.0f, 1.0f));
		// The font draws very low alpha values as solid.
		if (move == null || alpha < 8 || !BendingMode.isActive()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		int y = graphics.guiHeight() - (client.gameMode.canHurtPlayer() ? 59 : 45);
		Component name = namesElement ? Component.translatable("element.elementalmod." + BendingMode.art().id())
				: Component.translatable(move.id().toLanguageKey("ability"));
		graphics.drawCenteredString(client.font, name, graphics.guiWidth() / 2, y, alpha << 24 | look().nameColor);
	}

	private static float cooldownShare(Ability move, DeltaTracker delta) {
		if (move.cooldownTicks() == 0) {
			return 0.0f;
		}
		long remaining = ElementalModClient.bending()
				.cooldownRemaining(move.id(), Minecraft.getInstance().level.getGameTime());
		if (remaining == 0) {
			return 0.0f;
		}
		float exact = remaining - delta.getGameTimeDeltaPartialTick(false);
		return Mth.clamp(exact / ElementalModClient.bending().cooldownOf(move), 0.0f, 1.0f);
	}

	private static void splash(int count) {
		float surface = WATER_SIZE / 2.0f - fullness() * WATER_SIZE;
		for (int i = 0; i < count; i++) {
			DROPLETS.add(new Droplet((RANDOM.nextFloat() - 0.5f) * 18.0f, Math.max(surface, -13.0f), orbLook));
		}
	}

	/** Fills switch blending off when they finish, which would make the next sprite's soft pixels solid. */
	static void fill(GuiGraphics graphics, int left, int top, int right, int bottom, int color) {
		graphics.fill(left, top, right, bottom, color);
		RenderSystem.enableBlend();
	}

	static void centered(GuiGraphics graphics, ResourceLocation sprite, int size) {
		graphics.blitSprite(sprite, -size / 2, -size / 2, size, size);
	}

	/** Half the width of a circle at a pixel row, both measured from its center. */
	private static int circleReach(int row, float radius) {
		float y = row + 0.5f;
		return Math.round(Mth.sqrt(Math.max(0.0f, radius * radius - y * y)));
	}

	static float easeOut(float t) {
		float rest = 1.0f - t;
		return 1.0f - rest * rest * rest;
	}

	/** Grows from 0 to 1 and overshoots a little on the way. */
	static float popIn(float t) {
		if (t <= 0.0f) {
			return 0.0f;
		}
		float rest = t - 1.0f;
		return 1.0f + 2.7f * rest * rest * rest + 1.7f * rest * rest;
	}

	/** The sprites and colors of an element. */
	private static final class Look {
		private final ResourceLocation stream;
		private final ResourceLocation bubble;
		private final ResourceLocation bubbleEmpty;
		private final ResourceLocation ring;
		private final ResourceLocation orbBack;
		private final ResourceLocation orbFill;
		private final ResourceLocation orbGlass;
		private final int nameColor;
		private final int dropColor;
		private final int darkDropColor;
		private final float gravity;

		private Look(String folder, int nameColor, int dropColor, int darkDropColor, float gravity) {
			stream = ElementalMod.id(folder + "stream");
			bubble = ElementalMod.id(folder + "bubble");
			bubbleEmpty = ElementalMod.id(folder + "bubble_empty");
			ring = ElementalMod.id(folder + "ring");
			orbBack = ElementalMod.id(folder + "orb_back");
			orbFill = ElementalMod.id(folder + "orb_fill");
			orbGlass = ElementalMod.id(folder + "orb_glass");
			this.nameColor = nameColor;
			this.dropColor = dropColor;
			this.darkDropColor = darkDropColor;
			this.gravity = gravity;
		}
	}

	static final class Droplet {
		private static final float LIFETIME = 0.75f;

		private final int size = RANDOM.nextInt(3) == 0 ? 2 : 1;
		private final int color;
		private final float gravity;
		private float x;
		private float y;
		private float speedX = (RANDOM.nextFloat() - 0.5f) * 90.0f;
		private float speedY = -55.0f - RANDOM.nextFloat() * 60.0f;
		private float age;

		/** A drop of water. */
		Droplet(float x, float y) {
			this(x, y, WATER_LOOK);
		}

		private Droplet(float x, float y, Look look) {
			this.x = x;
			this.y = y;
			color = RANDOM.nextBoolean() ? look.dropColor : look.darkDropColor;
			gravity = look.gravity;
		}

		boolean advance(float seconds) {
			age += seconds;
			speedY += gravity * seconds;
			x += speedX * seconds;
			y += speedY * seconds;
			return age < LIFETIME;
		}

		void draw(GuiGraphics graphics, int originX, int originY) {
			int alpha = Math.round(255 * Math.min(1.0f, (LIFETIME - age) / 0.25f));
			int left = originX + Math.round(x);
			int top = originY + Math.round(y);
			fill(graphics, left, top, left + size, top + size, alpha << 24 | color);
		}
	}
}
