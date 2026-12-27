package com.elementalmod.client.hud;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingData;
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
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The bending mode HUD: a stream of the element with a bubble for each move, and an orb that shows how much
 * water is left. The orb is only there while a meter counts, so not for wind and not near water. It takes the place of the hotbar while bending mode is on. Art comes from tools/draw_bending_hud.py.
 */
public final class BendingHud {
	private static final Look WATER_LOOK = new Look("hud/", 0xBDEFFF, 0xB0EAFF, 0x5CC4F5);
	private static final Look WIND_LOOK = new Look("hud/wind_", 0xFFF3D6, 0xFFFFFF, 0xFFD9A0);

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
	private static final ResourceLocation ORB_BACK = ElementalMod.id("hud/orb_back");
	private static final ResourceLocation ORB_FILL = ElementalMod.id("hud/orb_water");
	private static final ResourceLocation ORB_GLASS = ElementalMod.id("hud/orb_glass");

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
	private static boolean hadMeter;
	private static float shownWater = BendingData.MAX_WATER;
	private static int lastWater = BendingData.MAX_WATER;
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
		return BendingMode.element() == Element.WATER ? WATER_LOOK : WIND_LOOK;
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
		if (hasMeter != hadMeter && transition == 1.0f) {
			slosh = Math.max(slosh, 2.0f);
			splash(18);
		}
		hadMeter = hasMeter;
		float change = transition == 0.0f ? 1.0f : seconds / ORB_SECONDS;
		orb = Mth.clamp(orb + (hasMeter ? change : -change), 0.0f, 1.0f);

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

		sinceAlert += seconds;
		sinceName += seconds;
		for (int slot = 0; slot < BendingMode.SLOTS; slot++) {
			sincePress[slot] += seconds;
			sinceReady[slot] += seconds;
		}
		DROPLETS.removeIf(droplet -> !droplet.advance(seconds));
	}

	private static void drawBending(GuiGraphics graphics, DeltaTracker delta, float enter) {
		int left = graphics.guiWidth() / 2 - HOTBAR_WIDTH / 2;
		int bottom = graphics.guiHeight();

		drawStream(graphics, left - 20, bottom - 24, enter);

		for (int slot = 0; slot < BendingMode.SLOTS; slot++) {
			float pop = popIn(Mth.clamp((enter - 0.2f - slot * 0.055f) / 0.36f, 0.0f, 1.0f));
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
		int length = Math.round(STREAM_WIDTH * easeOut(enter));
		int bodyStart = orb == 1.0f ? 0 : Math.min(STREAM_TAIL, length);
		int bodyEnd = enter == 1.0f ? length : Math.max(bodyStart, length - STREAM_HEAD);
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
		if (BendingMode.isActive() && length < STREAM_WIDTH - STREAM_HEAD && RANDOM.nextInt(3) != 0) {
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

		centered(graphics, ORB_BACK, ORB_SIZE);
		drawOrbWater(graphics);
		graphics.setColor(1.0f, 1.0f - 0.65f * alert, 1.0f - 0.7f * alert, 1.0f);
		centered(graphics, ORB_GLASS, ORB_SIZE);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);

		String amount = Integer.toString(Math.round(shownWater));
		int color = alert > 0.0f ? 0xFFFF9A8C : 0xFFF2FCFF;
		var font = Minecraft.getInstance().font;
		graphics.drawString(font, amount, -font.width(amount) / 2, -4, color, true);
		RenderSystem.enableBlend();
		pose.popPose();
	}

	private static void drawOrbWater(GuiGraphics graphics) {
		float share = Math.min(1.0f, shownWater / ElementalModClient.bending().maxWater());
		float surface = WATER_SIZE - share * (WATER_SIZE - 3);
		float height = (0.9f + slosh) * Math.min(1.0f, share * 6.0f);
		float time = Util.getMillis() % 1_000_000L / 1000.0f;

		int[] back = new int[WATER_SIZE];
		int[] front = new int[WATER_SIZE];
		for (int column = 0; column < WATER_SIZE; column++) {
			float tilt = slosh * 0.09f * (column - WATER_SIZE / 2.0f) * Mth.sin(time * 9.0f);
			back[column] = waveTop(surface - 1.2f + height * Mth.sin(column * 0.33f - time * 2.6f + 1.5f) - tilt);
			front[column] = waveTop(surface + height * Mth.sin(column * 0.27f + time * 3.4f)
					+ 0.4f * height * Mth.sin(column * 0.61f - time * 4.7f) + tilt);
		}

		graphics.setColor(0.62f, 0.80f, 0.95f, 0.75f);
		drawWave(graphics, back);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		drawWave(graphics, front);
		int half = WATER_SIZE / 2;
		for (int column = 0; column < WATER_SIZE; column++) {
			int x = column - half;
			int y = front[column] - half;
			if (Math.hypot(x + 0.5, y + 0.5) < half - 0.5) {
				fill(graphics, x, y, x + 1, y + 1, 0xFFE8FBFF);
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
					graphics.blitSprite(ORB_FILL, WATER_SIZE, WATER_SIZE, start, top,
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
		Component name = namesElement ? Component.translatable("element.elementalmod." + BendingMode.element().id())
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
		float surface = WATER_SIZE / 2.0f - shownWater / ElementalModClient.bending().maxWater() * WATER_SIZE;
		for (int i = 0; i < count; i++) {
			DROPLETS.add(new Droplet((RANDOM.nextFloat() - 0.5f) * 18.0f, Math.max(surface, -13.0f)));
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
		private final int nameColor;
		private final int dropColor;
		private final int darkDropColor;

		private Look(String folder, int nameColor, int dropColor, int darkDropColor) {
			stream = ElementalMod.id(folder + "stream");
			bubble = ElementalMod.id(folder + "bubble");
			bubbleEmpty = ElementalMod.id(folder + "bubble_empty");
			ring = ElementalMod.id(folder + "ring");
			this.nameColor = nameColor;
			this.dropColor = dropColor;
			this.darkDropColor = darkDropColor;
		}
	}

	static final class Droplet {
		private static final float LIFETIME = 0.75f;
		private static final float GRAVITY = 230.0f;

		private final int size = RANDOM.nextInt(3) == 0 ? 2 : 1;
		private final int color;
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
		}

		boolean advance(float seconds) {
			age += seconds;
			speedY += GRAVITY * seconds;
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
