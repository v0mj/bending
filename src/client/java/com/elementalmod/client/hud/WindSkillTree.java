package com.elementalmod.client.hud;

import com.elementalmod.bending.Skill;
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
 * A whirlwind at dusk, high above the clouds. The root is its eye, and each branch is an arm that winds
 * out of it. When a skill is learned, a gust races along the arm and wraps clouds around it.
 */
final class WindSkillTree extends SkillTreeLook {
	/** Found by trying many: with these the skills stay furthest apart on small and on large screens. */
	private static final float START_ANGLE = 60.0f;
	private static final float TWIST = 45.0f;
	private static final float SPREAD = 0.5f;
	private static final float MIDDLE_HEIGHT = 0.545f;

	private static final int LINE_STEPS = 24;
	/** GUI pixels between two puffs of an arm, and how fast they race per second. */
	private static final float SPACING = 2.6f;
	private static final float RACE_SPEED = 42.0f;
	private static final float TRICKLE_SPACING = 6.0f;
	/** Of so many puffs, some are missing, so that single gusts pass by. */
	private static final int GUST = 8;
	private static final int GUST_PUFFS = 4;
	private static final float BED_SPACING = 6.0f;

	/** Mint, ice and cream, like the wind in the world. */
	private static final int[] TONES = {0xFFFFFF, 0xEDF8F6, 0xFFF3DC, 0xDAF2EC, 0xC8E9E2, 0xC2E3EA, 0xBCD8E0, 0xFFE6C4};
	private static final int BED = 0x9A94C8;

	private static final int[] CLOUD_WIDTHS = {84, 60, 110};
	private static final int[] CLOUD_HEIGHTS = {30, 22, 32};
	private static final int CLOUDS = 8;
	private static final int SEA_WIDTH = 256;
	private static final int SEA_HEIGHT = 56;
	private static final int HAZE_PUFFS = 38;

	private static final float BURST_SECONDS = 0.7f;
	private static final int BURST_PUFFS = 22;

	private final List<Burst> bursts = new ArrayList<>();

	WindSkillTree() {
		super("skill/wind_", new Palette(0xFFFFFBF0, 0xFFFFDDA8, 0xFFB9B3D6, 0xFFD8D3EC, 0xFF1A1630, 0xFF4A4478, 0xFF2A2650,
				0xFF38335E, 0xFF8FB9BE, 0xFFC8E9E2, 0xFFFFFFFF, 0xD0CCE4, 0x746E98), ModSounds.SKILL_LEARN_WIND);
	}

	/** A place on the arm of a branch, from 0 in the eye to LAST_TIER at its end. */
	private static Vec2 onArm(float arm, float tier, int width, int height) {
		float share = (float) Math.pow(tier / Skill.LAST_TIER, SPREAD);
		float angle = (START_ANGLE + 120.0f * arm + TWIST * tier) * Mth.DEG_TO_RAD;
		return new Vec2(width / 2.0f + Mth.cos(angle) * share * Math.min(width * 0.4f, 270.0f),
				height * MIDDLE_HEIGHT + Mth.sin(angle) * share * Math.min(height / 2.0f - 34.0f, 205.0f));
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onArm(skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = onArm(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		// The last light is just above the clouds.
		int horizon = height - SEA_HEIGHT + 18;
		graphics.fillGradient(0, 0, width, horizon / 2, 0xD8141230, 0xE8332F66);
		graphics.fillGradient(0, horizon / 2, width, horizon, 0xE8332F66, 0xF4967A9C);
		RenderSystem.enableBlend();

		for (int i = 0; i < CLOUDS; i++) {
			int kind = i % CLOUD_WIDTHS.length;
			int cloudWidth = CLOUD_WIDTHS[kind];
			// The far ones are higher up, fainter and slower.
			float near = i / (float) (CLOUDS - 1);
			float way = width + cloudWidth;
			float x = (WaterBlobs.random(i, 11) * way + time * (3.0f + 6.0f * near)) % way - cloudWidth / 2.0f;
			graphics.setColor(1.0f, 1.0f, 1.0f, 0.18f + 0.3f * near);
			draw(graphics, sprite("cloud_" + kind), x, horizon * (0.18f + 0.68f * near) + 10.0f * WaterBlobs.random(i, 12), cloudWidth, CLOUD_HEIGHTS[kind]);
		}
		drawSea(graphics, width, height - SEA_HEIGHT + 4, 4.0f, 0x9C94C0);
		drawSea(graphics, width, height - SEA_HEIGHT + 20, 9.0f, 0xFFFFFF);
		drawHaze(graphics, width, height);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	private void drawSea(GuiGraphics graphics, int width, int top, float speed, int color) {
		tint(graphics, color, 1.0f);
		graphics.pose().pushPose();
		graphics.pose().translate(time * speed % SEA_WIDTH - SEA_WIDTH, 0.0f, 0.0f);
		for (int left = 0; left < width + SEA_WIDTH; left += SEA_WIDTH) {
			graphics.blitSprite(sprite("sea"), left, top, SEA_WIDTH, SEA_HEIGHT);
		}
		graphics.pose().popPose();
	}

	/** Faint arms between the branches, so that the whole tree is one whirlwind. */
	private void drawHaze(GuiGraphics graphics, int width, int height) {
		for (int arm = 0; arm < 3; arm++) {
			for (int i = 0; i < HAZE_PUFFS; i++) {
				int seed = arm * 100 + i;
				float share = Mth.frac(i / (float) HAZE_PUFFS + time * 0.035f);
				Vec2 place = onArm(arm + 0.5f + 0.16f * (WaterBlobs.random(seed, 21) - 0.5f), 0.3f + (Skill.LAST_TIER + 0.1f) * share, width, height);
				int size = WaterBlobs.random(seed, 22) < 0.35f ? 13 : WaterBlobs.random(seed, 22) < 0.7f ? 9 : 5;
				puff(graphics, place.x, place.y, size, TONES[seed % TONES.length], 0.2f * Mth.sin(share * Mth.PI));
			}
		}
	}

	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		for (float along = 0.0f; along < end; along += BED_SPACING) {
			Vec2 place = path.at(along);
			puff(graphics, place.x, place.y, 3, BED, 0.55f);
		}
	}

	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * RACE_SPEED * 0.7f / TRICKLE_SPACING;
		int passed = Mth.floor(flow);
		for (int slot = 0; (slot + flow - passed) * TRICKLE_SPACING < end; slot++) {
			int number = Math.floorMod(slot - passed, GUST);
			if (number < GUST_PUFFS) {
				Vec2 place = path.at((slot + flow - passed) * TRICKLE_SPACING);
				// Large at the head and small at the tail.
				puff(graphics, place.x, place.y, number == GUST_PUFFS - 1 ? 7 : number == 0 ? 3 : 5, TONES[number + 2], 0.45f + 0.15f * number);
			}
		}
	}

	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * RACE_SPEED / SPACING;
		int passed = Mth.floor(flow);
		for (int slot = 0; (slot + flow - passed) * SPACING < end; slot++) {
			Vec2 place = path.at((slot + flow - passed) * SPACING);
			int seed = (slot - passed) * 16 + skill.ordinal();
			// Most of the air is in the middle, and single puffs fly beside it.
			float stray = WaterBlobs.random(seed, 3);
			float reach = stray > 0.82f ? 15.0f : 6.0f;
			int size = stray > 0.82f ? 3 : stray > 0.6f ? 9 : stray > 0.3f ? 7 : 5;
			puff(graphics, place.x + reach * (WaterBlobs.random(seed, 1) - 0.5f), place.y + reach * (WaterBlobs.random(seed, 2) - 0.5f),
					size, TONES[(int) (WaterBlobs.random(seed, 4) * 7.99f)], 0.5f + 0.4f * WaterBlobs.random(seed, 5));
		}
	}

	/** The clouds come out of the middle and grow into their wreath. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		float grown = BendingHud.easeOut(full);
		graphics.pose().pushPose();
		graphics.pose().scale(grown, grown, 1.0f);
		BendingHud.centered(graphics, sprite, size);
		graphics.pose().popPose();
	}

	@Override
	Vec2 drift(Skill skill) {
		float turn = time * 1.1f + skill.ordinal() * 1.9f;
		return new Vec2(1.2f * Mth.cos(turn), 0.9f * Mth.sin(turn));
	}

	@Override
	boolean isNamedBelow(Skill.Branch branch) {
		return branch == Skill.Branch.STILLNESS;
	}

	/** Gusts run through the bar. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		for (int column = 0; column < length; column++) {
			int x = left + column;
			graphics.fill(x, top, x + 1, top + 7, palette.barDeep());
			for (int row = 0; row < 3; row++) {
				if (Mth.sin(column * 0.16f - time * (3.0f + row) + row * 2.1f) > -0.35f) {
					graphics.fill(x, top + 2 * row + 1, x + 1, top + 2 * row + 2, row == 1 ? palette.barLight() : palette.bar());
				}
			}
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

	/** Two rings of puffs that race outward and shrink. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float share = burst.age / BURST_SECONDS;
			for (int i = 0; i < 2 * BURST_PUFFS; i++) {
				boolean outer = i % 2 == 0;
				float angle = i * Mth.PI / BURST_PUFFS + 0.9f * share;
				float reach = 12.0f + (outer ? 44.0f : 24.0f) * BendingHud.easeOut(share);
				int size = share < 0.25f ? 9 : share < 0.5f ? 7 : share < 0.75f ? 5 : 3;
				puff(graphics, burst.center.x + reach * Mth.cos(angle), burst.center.y + reach * Mth.sin(angle), size,
						TONES[i % TONES.length], 0.95f * (1.0f - share * share));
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
