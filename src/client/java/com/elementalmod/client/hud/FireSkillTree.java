package com.elementalmod.client.hud;

import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Skill;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * A bonfire at night. The root lies in its embers and each branch is a tongue of flame that rises from
 * there. What has not been learned is charcoal. The more is learned, the higher the whole fire burns.
 */
final class FireSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 20;
	/** GUI pixels between two flames of a branch, and how fast they climb per second. */
	private static final float SPACING = 3.0f;
	private static final float CLIMB_SPEED = 34.0f;
	private static final float TRICKLE_SPACING = 7.0f;
	private static final float BED_SPACING = 6.0f;

	/** From dark red to white heat. */
	private static final int[] TONES = {0x5A1418, 0x8E2219, 0xC2381A, 0xE85A18, 0xFA8A22, 0xFFB440, 0xFFD878, 0xFFF4CE};
	private static final int ASH = 0x7A5A56;

	private static final int RIDGE_WIDTH = 256;
	private static final int RIDGE_HEIGHT = 48;
	private static final int LOGS_WIDTH = 150;
	private static final int LOGS_HEIGHT = 34;
	private static final int STARS = 60;
	private static final int BLAZE_PUFFS = 170;
	private static final int SPARKS = 34;

	private static final float BURST_SECONDS = 0.8f;
	private static final int BURST_PUFFS = 34;

	private final List<Burst> bursts = new ArrayList<>();

	FireSkillTree() {
		super("skill/fire_", new Palette(0xFFFFF3DC, 0xFFFFC060, 0xFFC79A8C, 0xFFEBD2C4, 0xFF180A0E, 0xFF5C2420, 0xFF34141A,
				0xFF44201E, 0xFFC2441C, 0xFFFA9A32, 0xFFFFE9A8, 0xE2C6B4, 0x8A6A64), ModSounds.SKILL_LEARN_FIRE);
	}

	/** A place on a branch, from 0 in the embers to LAST_TIER at its tip. The outer ones bend to the sides. */
	private static Vec2 onTongue(int branch, float tier, int width, int height) {
		float share = tier / Skill.LAST_TIER;
		float bottom = height - 29.0f;
		float side = branch - 1.0f;
		boolean named = height >= 300;
		float top = branch == 1 ? (named ? 48.0f : 27.0f) : (named ? 92.0f : 70.0f);
		float reach = Math.min(width * 0.41f, 270.0f);
		// Every tongue flickers a little on its way up.
		float wave = (branch == 1 ? 9.0f : 5.0f) * Mth.sin(share * 9.0f + branch) * Math.min(1.0f, 3.0f * share);
		return new Vec2(width / 2.0f + side * reach * (float) Math.pow(share, 0.76) + wave,
				Mth.lerp(branch == 1 ? share : (float) Math.pow(share, 1.25), bottom, top));
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onTongue(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = onTongue(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	/** The share of the tree that has been learned. */
	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(Element.FIRE);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		float strength = strength();
		int glow = height - 46;
		graphics.fillGradient(0, 0, width, glow / 2, 0xE80C0712, 0xEC200E1C);
		graphics.fillGradient(0, glow / 2, width, height, 0xEC200E1C, 0xF6602218);
		RenderSystem.enableBlend();
		for (int i = 0; i < STARS; i++) {
			float twinkle = 0.35f + 0.35f * Mth.sin(time * (0.6f + WaterBlobs.random(i, 3)) + i);
			puff(graphics, WaterBlobs.random(i, 1) * width, WaterBlobs.random(i, 2) * height * 0.62f, 3, 0xFFE6D0, twinkle * 0.6f);
		}
		drawRidge(graphics, 0, width, height - RIDGE_HEIGHT - 16, 0x43191F);
		drawRidge(graphics, 1, width, height - RIDGE_HEIGHT + 8, 0x1E0C12);
		drawBlaze(graphics, width, height, strength);
		tint(graphics, 0xFFFFFF, 1.0f);
		draw(graphics, sprite("logs"), width / 2.0f, height - LOGS_HEIGHT / 2.0f + 3.0f, LOGS_WIDTH, LOGS_HEIGHT);
		drawSparks(graphics, width, height, strength);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	private void drawRidge(GuiGraphics graphics, int kind, int width, int top, int color) {
		tint(graphics, color, 1.0f);
		for (int left = (width / 2) % RIDGE_WIDTH - RIDGE_WIDTH; left < width; left += RIDGE_WIDTH) {
			graphics.blitSprite(sprite("ridge_" + kind), left, top, RIDGE_WIDTH, RIDGE_HEIGHT);
		}
	}

	/** The body of the bonfire behind the skills, dark enough that they stand out. */
	private void drawBlaze(GuiGraphics graphics, int width, int height, float strength) {
		float tall = height * (0.3f + 0.55f * strength);
		float wide = Math.min(width * 0.2f, 110.0f) * (0.75f + 0.45f * strength);
		for (int i = 0; i < BLAZE_PUFFS; i++) {
			float run = time * (0.32f + 0.2f * WaterBlobs.random(i, 4)) + WaterBlobs.random(i, 5);
			float share = Mth.frac(run);
			int seed = i * 31 + Mth.floor(run) * 1009;
			float aside = 2.0f * WaterBlobs.random(seed, 6) - 1.0f;
			// Broad at the bottom, and drawn together at the top.
			float x = width / 2.0f + aside * wide * (1.0f - share) * (0.8f + 0.5f * share) + 7.0f * Mth.sin(time * 2.4f + share * 6.0f + aside * 2.0f);
			float y = height - 12.0f - tall * share * (1.0f - 0.45f * Math.abs(aside));
			int size = share < 0.45f ? 19 : share < 0.7f ? 13 : share < 0.88f ? 9 : 5;
			int tone = Mth.clamp((int) (4.2f - 3.4f * share - 1.8f * Math.abs(aside)), 0, 4);
			puff(graphics, x, y, size, TONES[tone], 0.34f * Math.min(1.0f, 5.0f * share) * (1.0f - 0.5f * share));
		}
	}

	private void drawSparks(GuiGraphics graphics, int width, int height, float strength) {
		for (int i = 0; i < SPARKS; i++) {
			float run = time * (0.09f + 0.09f * WaterBlobs.random(i, 7)) + WaterBlobs.random(i, 8);
			float share = Mth.frac(run);
			int seed = i * 17 + Mth.floor(run) * 401;
			float x = width / 2.0f + (WaterBlobs.random(seed, 9) - 0.5f) * width * (0.25f + 0.75f * share) + 9.0f * Mth.sin(time * 1.3f + i);
			puff(graphics, x, height - 20.0f - share * height * (0.6f + 0.4f * strength), 3, TONES[7 - (int) (4.0f * share)], 0.9f * (1.0f - share));
		}
	}

	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		for (float along = 0.0f; along < end; along += BED_SPACING) {
			Vec2 place = path.at(along);
			puff(graphics, place.x, place.y, 3, ASH, 0.6f);
		}
	}

	/** Embers that glow up one after another. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * CLIMB_SPEED * 0.55f / TRICKLE_SPACING;
		int passed = Mth.floor(flow);
		for (int slot = 0; (slot + flow - passed) * TRICKLE_SPACING < end; slot++) {
			Vec2 place = path.at((slot + flow - passed) * TRICKLE_SPACING);
			int number = Math.floorMod(slot - passed, 5);
			puff(graphics, place.x + 1.5f * Mth.sin(time * 5.0f + slot), place.y, number == 0 ? 7 : number < 3 ? 5 : 3, TONES[6 - number], 0.85f - 0.1f * number);
		}
	}

	/** A tongue of flame: wide and red outside, thin and white in the middle. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * CLIMB_SPEED / SPACING;
		int passed = Mth.floor(flow);
		for (int layer = 0; layer < 3; layer++) {
			for (int slot = 0; (slot + flow - passed) * SPACING < end; slot++) {
				int seed = (slot - passed) * 48 + skill.ordinal() * 3 + layer;
				if (layer > 0 && WaterBlobs.random(seed, 6) < 0.35f) {
					continue;
				}
				Vec2 place = path.at((slot + flow - passed) * SPACING);
				float reach = layer == 0 ? 11.0f : layer == 1 ? 6.0f : 3.0f;
				int size = layer == 0 ? (WaterBlobs.random(seed, 3) < 0.4f ? 13 : 9) : layer == 1 ? 7 : 5;
				int tone = 2 * layer + 1 + (int) (WaterBlobs.random(seed, 4) * 2.99f);
				puff(graphics, place.x + reach * (WaterBlobs.random(seed, 1) - 0.5f), place.y + reach * (WaterBlobs.random(seed, 2) - 0.6f),
						size, TONES[tone], 0.7f + 0.25f * WaterBlobs.random(seed, 5));
			}
		}
	}

	/** The charcoal catches fire from below. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		int top = Math.round(size * (1.0f - BendingHud.easeOut(full)));
		if (top < size) {
			graphics.blitSprite(sprite, size, size, 0, top, -size / 2, top - size / 2, size, size - top);
		}
	}

	@Override
	Vec2 drift(Skill skill) {
		return new Vec2(0.0f, 0.8f * Mth.sin(time * 1.7f + skill.ordinal() * 2.3f));
	}

	/** Flames run through the bar. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		for (int column = 0; column < length; column++) {
			int x = left + column;
			graphics.fill(x, top, x + 1, top + 7, palette.barDeep());
			float lick = Mth.sin(column * 0.42f - time * 6.0f) + 0.7f * Mth.sin(column * 0.23f + time * 4.3f);
			int tall = Mth.clamp(Math.round(4.0f + 1.6f * lick), 1, 7);
			graphics.fill(x, top + 7 - tall, x + 1, top + 7, palette.bar());
			graphics.fill(x, top + 7 - (tall + 1) / 3, x + 1, top + 7, palette.barLight());
		}
	}

	@Override
	void burst(Vec2 center) {
		bursts.add(new Burst(center));
	}

	@Override
	void advance(float seconds) {
		super.advance(seconds);
		bursts.removeIf(burst -> (burst.age += seconds) >= BURST_SECONDS);
	}

	/** Flames shoot up out of the coal, and sparks to all sides. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float share = burst.age / BURST_SECONDS;
			for (int i = 0; i < BURST_PUFFS; i++) {
				boolean flame = i % 2 == 0;
				float angle = i * Mth.TWO_PI / BURST_PUFFS;
				float reach = 12.0f + (flame ? 24.0f : 52.0f) * BendingHud.easeOut(share) * (0.7f + 0.6f * WaterBlobs.random(i, 13));
				int size = !flame ? 3 : share < 0.3f ? 13 : share < 0.55f ? 9 : share < 0.8f ? 7 : 5;
				puff(graphics, burst.center.x + reach * Mth.cos(angle), burst.center.y + reach * Mth.sin(angle) - (flame ? 34.0f : 8.0f) * share, size,
						TONES[Mth.clamp((int) (7.0f - 6.0f * share), 0, 7)], 0.95f * (1.0f - share * share));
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
