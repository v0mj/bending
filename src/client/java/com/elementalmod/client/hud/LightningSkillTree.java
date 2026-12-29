package com.elementalmod.client.hud;

import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Skill;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * A thunderstorm over a plain at night. The root lies in the clouds, and each branch is a bolt that strikes down from there.
 * The more is learned, the more often the sky lights up. This tree grows from the top down.
 */
final class LightningSkillTree extends SkillTreeLook {
	private static final int CORNERS = 5;
	private static final float SPEED = 95.0f;
	/** A bolt looks different this often per second. */
	private static final float FLICKER = 13.0f;
	private static final int TOP = 58;

	private static final int GLOW = 0x4A47C8;
	private static final int BLUE = 0x8FA8FF;
	private static final int WHITE = 0xFFFFFF;
	private static final int BED = 0x3A3F6E;

	private static final int RIDGE_WIDTH = 256;
	private static final int RIDGE_HEIGHT = 48;
	private static final int CLOUD_PUFFS = 150;
	private static final int RAIN = 130;
	private static final float BURST_SECONDS = 0.55f;
	private static final int BURST_BOLTS = 9;

	private final List<Burst> bursts = new ArrayList<>();
	/** How bright the sky still is from the last flash, where it was, and when the next one comes. */
	private float flash;
	private float flashPlace = 0.5f;
	private float nextFlash = 0.6f;
	private int flashes;

	LightningSkillTree() {
		super("skill/lightning_", new Palette(0xFFF2F6FF, 0xFFA6C2FF, 0xFF9CA5CC, 0xFFD0D9F4, 0xFF0A0B1C, 0xFF2C3064, 0xFF141630,
				0xFF1B1E40, 0xFF3A3F9C, 0xFF7F96FF, 0xFFE0ECFF, 0xC4CFF4, 0x6A7098), ModSounds.SKILL_LEARN_LIGHTNING);
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onBolt(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	/** The place of a tier. The bolts swing from side to side on their way down. */
	private static Vec2 onBolt(int branch, int tier, int width, int height) {
		float share = tier / (float) Skill.LAST_TIER;
		boolean named = height >= 300;
		float top = named ? TOP : 38.0f;
		float bottom = height - (named ? 46.0f : 26.0f) - (branch == 1 ? 0.0f : named ? 26.0f : 10.0f);
		float reach = Math.min(width * 0.4f, 262.0f);
		float swing = tier == 0 ? 0.0f : (tier % 2 == 0 ? 1.0f : -1.0f) * (branch == 1 ? 17.0f : 10.0f) * (height < 300 ? 0.6f : 1.0f);
		return new Vec2(width / 2.0f + (branch - 1.0f) * reach * (float) Math.pow(share, 0.72) + swing, Mth.lerp(share, top, bottom));
	}

	@Override
	Path path(Skill skill, int width, int height) {
		return Path.through(jagged(center(skill.parent(), width, height), center(skill, width, height), skill.ordinal() * 71, 5.5f));
	}

	/** A way with sharp corners. The same seed gives the same way. */
	private static Vec2[] jagged(Vec2 from, Vec2 to, int seed, float rough) {
		Vec2[] line = new Vec2[CORNERS + 1];
		for (int i = 0; i <= CORNERS; i++) {
			float share = i / (float) CORNERS;
			float loose = i == 0 || i == CORNERS ? 0.0f : rough;
			line[i] = new Vec2(Mth.lerp(share, from.x, to.x) + 2.0f * loose * (WaterBlobs.random(seed + i, 21) - 0.5f),
					Mth.lerp(share, from.y, to.y) + 2.0f * loose * (WaterBlobs.random(seed + i, 22) - 0.5f));
		}
		return line;
	}

	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(SubBending.LIGHTNING);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	/** A straight bar between two places. */
	private static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, float width, int color, float alpha) {
		int shade = Math.round(255 * Mth.clamp(alpha, 0.0f, 1.0f)) << 24 | color;
		float length = Mth.sqrt(Mth.square(x1 - x0) + Mth.square(y1 - y0));
		graphics.pose().pushPose();
		graphics.pose().translate(x0, y0, 0.0f);
		graphics.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(y1 - y0, x1 - x0)));
		graphics.pose().scale(length + 0.4f, width, 1.0f);
		graphics.pose().translate(0.0f, -0.5f, 0.0f);
		graphics.fill(0, 0, 1, 1, shade);
		graphics.pose().popPose();
		RenderSystem.enableBlend();
	}

	/** Draws a way up to a distance from its start. */
	private static void draw(GuiGraphics graphics, Vec2[] way, float start, float end, float width, int color, float alpha) {
		float passed = 0.0f;
		for (int i = 1; i < way.length; i++) {
			float part = Mth.sqrt(way[i].distanceToSqr(way[i - 1]));
			float from = Mth.clamp((start - passed) / part, 0.0f, 1.0f);
			float to = Mth.clamp((end - passed) / part, 0.0f, 1.0f);
			if (to > from) {
				line(graphics, Mth.lerp(from, way[i - 1].x, way[i].x), Mth.lerp(from, way[i - 1].y, way[i].y), Mth.lerp(to, way[i - 1].x, way[i].x), Mth.lerp(to, way[i - 1].y, way[i].y), width, color, alpha);
			}
			passed += part;
		}
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		float strength = strength();
		int horizon = height - 40;
		graphics.fillGradient(0, 0, width, horizon, 0xF00B0C1C, 0xF0262A52);
		graphics.fillGradient(0, horizon, width, height, 0xF0262A52, 0xF80D0E1E);
		RenderSystem.enableBlend();
		if (flash > 0.02f) {
			drawFarBolt(graphics, width, horizon);
			BendingHud.fill(graphics, 0, 0, width, height, Math.round(70 * flash) << 24 | 0xAEBBFF);
		}
		drawRidge(graphics, 0, width, height - RIDGE_HEIGHT - 8, flash > 0.3f ? 0x2B2F5C : 0x1A1C3A);
		drawRain(graphics, width, height);
		drawRidge(graphics, 1, width, height - RIDGE_HEIGHT + 12, 0x0C0D1D);
		drawClouds(graphics, width, strength);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	private void drawFarBolt(GuiGraphics graphics, int width, int horizon) {
		float x = width * flashPlace;
		Vec2[] way = jagged(new Vec2(x, 40.0f), new Vec2(x + 60.0f * (WaterBlobs.random(flashes, 5) - 0.5f), horizon), flashes * 17, 22.0f);
		draw(graphics, way, 0.0f, 9999.0f, 3.0f, BLUE, 0.35f * flash);
		draw(graphics, way, 0.0f, 9999.0f, 1.0f, WHITE, 0.8f * flash);
	}

	private void drawRidge(GuiGraphics graphics, int kind, int width, int top, int color) {
		tint(graphics, color, 1.0f);
		for (int left = (width / 2) % RIDGE_WIDTH - RIDGE_WIDTH; left < width; left += RIDGE_WIDTH) {
			graphics.blitSprite(sprite("ridge_" + kind), left, top, RIDGE_WIDTH, RIDGE_HEIGHT);
		}
	}

	private void drawRain(GuiGraphics graphics, int width, int height) {
		for (int i = 0; i < RAIN; i++) {
			float share = Mth.frac(time * (1.1f + 0.5f * WaterBlobs.random(i, 6)) + WaterBlobs.random(i, 7));
			float x = WaterBlobs.random(i, 8) * (width + 60.0f) - 30.0f * share;
			float y = 30.0f + share * (height - 30.0f);
			line(graphics, x, y, x - 1.6f, y + 9.0f, 0.7f, 0x9FB0E8, 0.16f + 0.14f * WaterBlobs.random(i, 9));
		}
	}

	/** A heavy bank of clouds along the top, thickest around the root. A flash lights it up from inside. */
	private void drawClouds(GuiGraphics graphics, int width, float strength) {
		for (int i = 0; i < CLOUD_PUFFS; i++) {
			float place = (i + WaterBlobs.random(i, 10)) / CLOUD_PUFFS;
			float x = place * (width + 40.0f) - 20.0f + 5.0f * Mth.sin(time * 0.24f + i);
			float middle = 1.0f - Math.min(1.0f, Math.abs(x - width / 2.0f) / 130.0f);
			float deep = 24.0f + 44.0f * middle * middle * (3.0f - 2.0f * middle);
			float y = deep * WaterBlobs.random(i, 11) - 6.0f;
			float lit = flash * Math.max(0.0f, 1.0f - Math.abs(x / width - flashPlace) * 5.0f);
			int tone = y > deep - 20.0f ? 0x1D1F3C : y > deep * 0.35f ? 0x282B50 : 0x343861;
			puff(graphics, x, y, 19 + 8 * (int) (WaterBlobs.random(i, 12) * 2.99f), lit > 0.25f ? 0x7F8CDA : tone, 0.92f);
		}
		// Small arcs run through the belly of the cloud.
		int moment = Mth.floor(time * FLICKER);
		for (int i = 0; i < 1 + Math.round(4 * strength); i++) {
			int seed = moment * 13 + i * 101;
			if (WaterBlobs.random(seed, 1) < 0.5f) {
				float x = width / 2.0f + 150.0f * (WaterBlobs.random(seed, 2) - 0.5f);
				float y = 26.0f + 26.0f * WaterBlobs.random(seed, 3);
				Vec2[] way = jagged(new Vec2(x, y), new Vec2(x + 44.0f * (WaterBlobs.random(seed, 4) - 0.5f), y + 14.0f * (WaterBlobs.random(seed, 5) - 0.3f)), seed, 5.0f);
				draw(graphics, way, 0.0f, 999.0f, 1.0f, BLUE, 0.8f);
			}
		}
	}

	/** The air is already charged there: a broken, dull line. */
	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		for (float along = 0.0f; along < end; along += 6.0f) {
			draw(graphics, path.points(), along, Math.min(end, along + 3.4f), 1.4f, BED, 0.95f);
		}
	}

	/** Short pieces of a bolt feel their way down. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float head = Mth.positiveModulo(time * SPEED * 0.6f + skill.ordinal() * 19.0f, path.length() + 46.0f);
		draw(graphics, path.points(), Math.max(0.0f, head - 26.0f), Math.min(end, head), 3.2f, GLOW, 0.55f);
		draw(graphics, path.points(), Math.max(0.0f, head - 20.0f), Math.min(end, head), 1.2f, BLUE, 0.95f);
	}

	/** A bolt that never goes out. It trembles, and bright pieces race down along it. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		int moment = Mth.floor(time * FLICKER) + skill.ordinal() * 3;
		Vec2 from = path.points()[0];
		Vec2 to = path.points()[CORNERS];
		float glow = 0.75f + 0.25f * WaterBlobs.random(moment, 1);
		draw(graphics, path.points(), 0.0f, end, 8.0f, GLOW, 0.28f * glow);
		draw(graphics, path.points(), 0.0f, end, 4.2f, GLOW, 0.75f * glow);
		draw(graphics, path.points(), 0.0f, end, 2.4f, BLUE, 1.0f);
		draw(graphics, path.points(), 0.0f, end, 1.0f, WHITE, 1.0f);
		if (WaterBlobs.random(moment, 2) < 0.7f) {
			draw(graphics, jagged(from, to, moment * 29, 9.0f), 0.0f, end, 1.0f, BLUE, 0.75f);
		}
		float head = Mth.positiveModulo(time * SPEED * 2.2f - (skill.tier() - 1) * path.length(), path.length() * Skill.LAST_TIER);
		draw(graphics, path.points(), Math.max(0.0f, head - 22.0f), Math.min(end, head), 3.4f, WHITE, 0.95f);
		if (WaterBlobs.random(moment, 3) < 0.35f) {
			// A side branch that is gone again at once.
			Vec2 root = path.points()[1 + (int) (WaterBlobs.random(moment, 4) * 3.99f)];
			Vec2 tip = new Vec2(root.x + 44.0f * (WaterBlobs.random(moment, 5) - 0.5f), root.y + 8.0f + 18.0f * WaterBlobs.random(moment, 6));
			draw(graphics, jagged(root, tip, moment * 7, 4.0f), 0.0f, 999.0f, 1.0f, BLUE, 0.9f);
		}
	}

	/** It flickers into being. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		if (full == 1.0f || WaterBlobs.random((int) (full * 16.0f), 7) < full + 0.2f) {
			BendingHud.centered(graphics, sprite, size);
		}
	}

	/** Every now and then one twitches. */
	@Override
	Vec2 drift(Skill skill) {
		int moment = Mth.floor(time * FLICKER) * 7 + skill.ordinal() * 13;
		return WaterBlobs.random(moment, 1) < 0.06f ? new Vec2(WaterBlobs.random(moment, 2) - 0.5f, WaterBlobs.random(moment, 3) - 0.5f) : Vec2.ZERO;
	}

	@Override
	boolean isNamedBelow(Skill.Branch branch) {
		return true;
	}

	/** One jagged line of light runs through the bar. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		int moment = Mth.floor(time * FLICKER);
		BendingHud.fill(graphics, left, top, left + length, top + 7, palette.barDeep());
		for (int column = 0; column < length; column++) {
			int corner = column / 5;
			float high = Mth.lerp(column % 5 / 5.0f, WaterBlobs.random(moment * 31 + corner, 1), WaterBlobs.random(moment * 31 + corner + 1, 1));
			int y = top + Math.round(6.0f * high);
			graphics.fill(left + column, Math.max(top, y - 1), left + column + 1, Math.min(top + 7, y + 2), palette.bar());
			graphics.fill(left + column, y, left + column + 1, y + 1, palette.barLight());
		}
	}

	@Override
	void burst(Vec2 center) {
		bursts.add(new Burst(center));
		flash = 1.0f;
	}

	@Override
	void advance(float seconds) {
		super.advance(seconds);
		bursts.removeIf(burst -> (burst.age += seconds) >= BURST_SECONDS);
		flash = Math.max(0.0f, flash - 3.2f * seconds);
		if (time > nextFlash) {
			flashes++;
			flash = 1.0f;
			flashPlace = 0.08f + 0.84f * WaterBlobs.random(flashes, 3);
			nextFlash = time + (0.4f + 3.6f * WaterBlobs.random(flashes, 4)) * (1.5f - strength());
		}
	}

	/** Bolts shoot out to all sides. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float share = burst.age / BURST_SECONDS;
			int moment = Mth.floor(burst.age * 24.0f);
			for (int i = 0; i < BURST_BOLTS; i++) {
				float angle = (i + 0.6f * WaterBlobs.random(moment + i, 1)) * Mth.TWO_PI / BURST_BOLTS;
				float reach = 22.0f + 46.0f * BendingHud.easeOut(share) * (0.6f + 0.6f * WaterBlobs.random(i, 13));
				Vec2 from = new Vec2(burst.center.x + 14.0f * Mth.cos(angle), burst.center.y + 14.0f * Mth.sin(angle));
				Vec2 to = new Vec2(burst.center.x + reach * Mth.cos(angle), burst.center.y + reach * Mth.sin(angle));
				Vec2[] way = jagged(from, to, moment * 37 + i * 11, 6.0f);
				draw(graphics, way, 0.0f, 999.0f, 3.0f, GLOW, 0.8f * (1.0f - share));
				draw(graphics, way, 0.0f, 999.0f, 1.2f, WHITE, 1.0f - share * share);
			}
		}
	}

	private static final class Burst {
		private final Vec2 center;
		private float age;

		private Burst(Vec2 center) {
			this.center = center;
		}
	}
}
