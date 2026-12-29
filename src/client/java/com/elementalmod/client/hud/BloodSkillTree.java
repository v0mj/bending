package com.elementalmod.client.hud;

import com.elementalmod.ability.SubBending;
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
 * A bare tree of veins that stands in a dark lake before a red moon. It has a heartbeat: with each one, blood is pushed
 * from the root out into every branch that has been learned. The skills hang in it as drops, and now and then one falls
 * into the lake.
 */
final class BloodSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 20;
	private static final float SPACING = 2.6f;
	private static final float FLOW_SPEED = 22.0f;
	private static final float BED_SPACING = 2.2f;
	private static final float TRICKLE_SPACING = 9.0f;
	private static final float BEAT_SECONDS = 1.5f;
	/** How fast a heartbeat runs through the veins, in GUI pixels per second. */
	private static final float WAVE_SPEED = 260.0f;
	private static final int LAKE = 52;
	private static final int ROOT = 74;

	/** From nearly black to a warm light. */
	private static final int[] TONES = {0x3C0612, 0x64101E, 0x96182A, 0xC42432, 0xEA4244, 0xFF8672, 0xFFC4AE};
	private static final int BARK = 0x1E060C;
	private static final int BARK_LIGHT = 0x4A141E;

	private static final int MOON_SIZE = 168;
	private static final int HILL_WIDTH = 256;
	private static final int HILL_HEIGHT = 48;
	private static final int STARS = 46;
	private static final int TWIGS = 3;
	private static final float FALL_SECONDS = 3.4f;
	private static final float BURST_SECONDS = 0.8f;
	private static final int BURST_PUFFS = 30;

	private final List<Burst> bursts = new ArrayList<>();

	BloodSkillTree() {
		super("skill/blood_", new Palette(0xFFFFE8DE, 0xFFFF7466, 0xFFC4908A, 0xFFEBCDC4, 0xFF140308, 0xFF501019, 0xFF25060D,
				0xFF320A11, 0xFF6E0F1C, 0xFFC4202E, 0xFFFF9580, 0xE6B8AE, 0x86605F), ModSounds.SKILL_LEARN_BLOOD);
	}

	/** Two strokes in quick succession and then a rest, 0 to 1. */
	private static float beat(float seconds) {
		float now = Mth.positiveModulo(seconds, BEAT_SECONDS);
		return (float) Math.max(Math.exp(-9.0 * now), now < 0.28f ? 0.0 : 0.7 * Math.exp(-9.0 * (now - 0.28f)));
	}

	/** A place on a branch, from 0 at the root to LAST_TIER at its tip. */
	private static Vec2 onBranch(int branch, float tier, int width, int height) {
		float share = tier / Skill.LAST_TIER;
		float side = branch - 1.0f;
		boolean named = height >= 300;
		float bottom = height - ROOT;
		float top = branch == 1 ? (named ? 48.0f : 27.0f) : (named ? 104.0f : 80.0f);
		float reach = Math.min(width * 0.42f, 285.0f);
		float wave = (branch == 1 ? 11.0f : 6.0f) * Mth.sin(share * 7.5f + 2.0f * branch) * Math.min(1.0f, 3.0f * share);
		return new Vec2(width / 2.0f + side * reach * (float) Math.pow(share, 1.1) + (branch == 1 ? wave : 0.0f),
				Mth.lerp(branch == 1 ? share : (float) Math.pow(share, 0.7), bottom, top) + (branch == 1 ? 0.0f : wave));
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onBranch(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = onBranch(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(SubBending.BLOOD);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		float strength = strength();
		float beat = beat(time);
		int horizon = height - LAKE;
		graphics.fillGradient(0, 0, width, horizon, 0xEE0E0308, 0xF2430C16);
		RenderSystem.enableBlend();
		for (int i = 0; i < STARS; i++) {
			puff(graphics, WaterBlobs.random(i, 1) * width, WaterBlobs.random(i, 2) * horizon * 0.7f, 3, 0xFFD0C0, 0.3f * (0.5f + 0.5f * Mth.sin(time * (0.5f + WaterBlobs.random(i, 3)) + i)));
		}
		float moonX = width / 2.0f;
		float moonY = Math.max(height * 0.4f, 96.0f);
		int size = Math.round(MOON_SIZE * (1.0f + 0.12f * strength + 0.012f * beat));
		tint(graphics, 0xFFFFFF, 0.72f + 0.28f * strength);
		draw(graphics, sprite("moon"), moonX, moonY, size, size);
		tint(graphics, 0x2A0810, 1.0f);
		for (int left = (width / 2) % HILL_WIDTH - HILL_WIDTH; left < width; left += HILL_WIDTH) {
			graphics.blitSprite(sprite("hill"), left, horizon - HILL_HEIGHT + 12, HILL_WIDTH, HILL_HEIGHT);
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		graphics.fillGradient(0, horizon, width, height, 0xFF350912, 0xFF100207);
		RenderSystem.enableBlend();
		// The moon lies in the lake in strips that waver.
		for (int row = 2; row < LAKE; row += 3) {
			float share = row / (float) LAKE;
			float wide = size * 0.36f * (1.0f - 0.55f * share) * (0.75f + 0.25f * Mth.sin(row * 1.9f + time * 1.4f));
			float aside = 5.0f * share * Mth.sin(row * 0.8f - time * 1.1f);
			int alpha = Math.round((150 - 90 * share) * (0.7f + 0.3f * strength));
			BendingHud.fill(graphics, Math.round(moonX + aside - wide), horizon + row, Math.round(moonX + aside + wide), horizon + row + 1, alpha << 24 | 0xD2333A);
		}
		drawTrunk(graphics, width, height);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	/** From the root skill down into the lake, where it spreads out. */
	private void drawTrunk(GuiGraphics graphics, int width, int height) {
		float top = height - ROOT;
		float bottom = height - LAKE + 14.0f;
		for (int foot = -2; foot <= 2; foot++) {
			for (int i = 0; i <= 22; i++) {
				float share = i / 22.0f;
				float x = width / 2.0f + foot * (3.0f + 19.0f * share * share);
				float y = Mth.lerp(share, top, bottom - 2.0f * Math.abs(foot));
				puff(graphics, x, y, share < 0.6f ? 9 : 7, BARK, 1.0f);
				if (i % 2 == 0) {
					puff(graphics, x + 1.0f, y - 1.0f, 3, BARK_LIGHT, 0.9f);
				}
			}
		}
	}

	/** Dark bark with fine twigs. It is always there, also below what has been learned. */
	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		int seed = Math.round(path.points()[0].x * 7.0f + path.points()[0].y * 13.0f + path.points()[LINE_STEPS].x);
		for (int twig = 0; twig < TWIGS; twig++) {
			float at = path.length() * (0.2f + 0.3f * twig);
			if (at < end) {
				drawTwig(graphics, path.at(at), path.at(at + 3.0f), twig % 2 == 0 ? 1.0f : -1.0f, seed + twig * 31);
			}
		}
		for (float along = 0.0f; along < end; along += BED_SPACING) {
			Vec2 place = path.at(along);
			puff(graphics, place.x, place.y, 7, BARK, 1.0f);
		}
		for (float along = 0.0f; along < end; along += 2.0f * BED_SPACING) {
			Vec2 place = path.at(along);
			puff(graphics, place.x - 0.8f, place.y - 1.0f, 3, BARK_LIGHT, 0.95f);
		}
	}

	private void drawTwig(GuiGraphics graphics, Vec2 from, Vec2 next, float side, int seed) {
		double angle = Math.atan2(next.y - from.y, next.x - from.x) + side * (0.6 + 0.5 * WaterBlobs.random(seed, 1));
		float x = from.x;
		float y = from.y;
		int steps = 9 + (int) (8 * WaterBlobs.random(seed, 2));
		for (int i = 0; i < steps; i++) {
			x += 2.1f * (float) Math.cos(angle);
			y += 2.1f * (float) Math.sin(angle);
			angle += 0.28 * (WaterBlobs.random(seed + i, 3) - 0.5) - side * 0.03;
			puff(graphics, x, y, i < steps / 3 ? 5 : 3, BARK, 1.0f);
			if (i == steps / 2) {
				float ownX = x;
				float ownY = y;
				double own = angle - side * 0.8;
				for (int j = 0; j < 5; j++) {
					ownX += 2.0f * (float) Math.cos(own);
					ownY += 2.0f * (float) Math.sin(own);
					puff(graphics, ownX, ownY, 3, BARK, 0.9f);
				}
			}
		}
	}

	/** Single drops that creep up inside the bark. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * FLOW_SPEED * 0.6f / TRICKLE_SPACING;
		float shift = Mth.frac(flow);
		for (int slot = 0; (slot + shift) * TRICKLE_SPACING < end; slot++) {
			Vec2 place = path.at((slot + shift) * TRICKLE_SPACING);
			puff(graphics, place.x, place.y, 5, TONES[2], 0.9f);
			puff(graphics, place.x - 0.5f, place.y - 0.5f, 3, TONES[4], 0.9f);
		}
	}

	/** A full vein. Each heartbeat runs through it as a bright, thick wave. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * FLOW_SPEED / SPACING;
		int passed = Mth.floor(flow);
		float before = (skill.tier() - 1) * path.length();
		for (int layer = 0; layer < 2; layer++) {
			for (int slot = 0; (slot + flow - passed) * SPACING < end; slot++) {
				float along = (slot + flow - passed) * SPACING;
				int seed = (slot - passed) * 48 + skill.ordinal() * 5 + layer;
				float wave = beat(time - (before + along) / WAVE_SPEED);
				Vec2 place = path.at(along);
				if (layer == 0) {
					puff(graphics, place.x, place.y, wave > 0.35f ? 9 : 7, TONES[1 + (int) (WaterBlobs.random(seed, 1) * 1.99f)], 1.0f);
				} else if (WaterBlobs.random(seed, 2) < 0.7f) {
					int tone = 3 + Math.round(2.4f * wave + 0.6f * WaterBlobs.random(seed, 3));
					puff(graphics, place.x + 2.6f * (WaterBlobs.random(seed, 4) - 0.5f), place.y + 2.6f * (WaterBlobs.random(seed, 5) - 0.5f), WaterBlobs.random(seed, 6) < 0.3f + 0.5f * wave ? 5 : 3,
							TONES[Math.min(tone, 6)], 0.95f);
				}
			}
		}
	}

	/** Now and then a drop falls from a learned skill into the lake. */
	@Override
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
		for (Skill skill : Skill.of(SubBending.BLOOD)) {
			if (!data.has(skill) || skill.tier() == 0) {
				continue;
			}
			float run = time / FALL_SECONDS + WaterBlobs.random(skill.ordinal(), 8);
			float share = Mth.frac(run);
			Vec2 from = center(skill, width, height);
			float x = from.x + (WaterBlobs.random(skill.ordinal() + Mth.floor(run) * 7, 9) - 0.5f) * 8.0f;
			float water = height - LAKE + 8.0f + 34.0f * WaterBlobs.random(skill.ordinal(), 10);
			if (share < 0.3f) {
				float fallen = share / 0.3f;
				float y = Mth.lerp(fallen * fallen, from.y + size(skill) / 2.0f, water);
				puff(graphics, x, y, 3, TONES[4], 1.0f);
				puff(graphics, x, y - 2.0f, 3, TONES[3], 0.6f);
			} else if (share < 0.62f) {
				float grown = (share - 0.3f) / 0.32f;
				for (int i = 0; i < 16; i++) {
					float angle = i * Mth.TWO_PI / 16.0f;
					puff(graphics, x + 15.0f * grown * Mth.cos(angle), water + 4.0f * grown * Mth.sin(angle), 3, TONES[4], 0.75f * (1.0f - grown));
				}
			}
		}
	}

	/** The drop fills up from below. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		int top = Math.round(size * (1.0f - BendingHud.easeOut(full)));
		if (top < size) {
			graphics.blitSprite(sprite, size, size, 0, top, -size / 2, top - size / 2, size, size - top);
		}
	}

	/** Every drop trembles when the wave of a heartbeat reaches it. */
	@Override
	Vec2 drift(Skill skill) {
		return new Vec2(0.0f, 1.6f * beat(time - skill.tier() * 0.16f));
	}

	/** The bar shows a pulse. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		for (int column = 0; column < length; column++) {
			int x = left + column;
			graphics.fill(x, top, x + 1, top + 7, palette.barDeep());
			float phase = Mth.positiveModulo(column - time * 32.0f, 44.0f);
			float jump = phase < 4.0f ? phase / 4.0f : phase < 9.0f ? 1.0f - (phase - 4.0f) * 0.36f : phase < 13.0f ? -0.8f + (phase - 9.0f) * 0.2f : 0.0f;
			int y = top + 3 - Math.round(3.0f * jump);
			graphics.fill(x, top + 3, x + 1, top + 7, palette.bar());
			graphics.fill(x, Mth.clamp(y, top, top + 6), x + 1, Mth.clamp(y, top, top + 6) + 1, palette.barLight());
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

	/** Blood sprays to all sides and falls. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float share = burst.age / BURST_SECONDS;
			for (int i = 0; i < BURST_PUFFS; i++) {
				float angle = i * Mth.TWO_PI / BURST_PUFFS;
				float reach = 12.0f + 44.0f * BendingHud.easeOut(share) * (0.5f + 0.7f * WaterBlobs.random(i, 13));
				int size = share < 0.3f ? 7 : share < 0.65f ? 5 : 3;
				puff(graphics, burst.center.x + reach * Mth.cos(angle), burst.center.y + reach * Mth.sin(angle) + 46.0f * share * share, size,
						TONES[2 + i % 4], 1.0f - share * share);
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
