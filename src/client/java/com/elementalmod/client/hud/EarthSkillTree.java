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
 * A cut through the ground. It is the only tree that grows downward: the root lies under the grass, and each
 * branch is a vein that runs down through earth, stone and the black rock at the bottom. A skill is a plain
 * stone at first and a gem once it is learned, and more crystals light up in the rock the more is learned.
 */
final class EarthSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 20;
	private static final int TILE = 64;
	private static final int GRASS_WIDTH = 256;
	private static final int GRASS_HEIGHT = 18;
	/** Where the grass is, and where one kind of ground ends and the next begins, as shares of the height below it. */
	private static final float SURFACE_SHARE = 0.115f;
	private static final float STONE_SHARE = 0.27f;
	private static final float DEEP_SHARE = 0.68f;
	/** Each branch has a gem of its own: amber, emerald and amethyst, from dark to light. */
	private static final int[][] GEMS = {
			{0x7A3A10, 0xC06A18, 0xF2A02C, 0xFFD070, 0xFFF4CC},
			{0x0C5638, 0x179058, 0x36C87C, 0x86F0AC, 0xE4FFE8},
			{0x4A2490, 0x7440C8, 0xA870F0, 0xD4AEFF, 0xF8EAFF}
	};
	private static final String[] GEM_NAMES = {"amber", "emerald", "amethyst"};
	private static final float VEIN_SPACING = 3.6f;
	private static final float BED_SPACING = 4.5f;
	private static final float GLINT_SPEED = 26.0f;
	private static final int CRYSTALS = 26;
	private static final int CLUSTER_SIZE = 24;
	private static final int DUST = 36;
	private static final float BURST_SECONDS = 0.8f;
	private static final int BURST_SHARDS = 30;

	private final List<Burst> bursts = new ArrayList<>();

	EarthSkillTree() {
		super("skill/earth_", new Palette(0xFFFFF4DE, 0xFFF2B95C, 0xFFC4AE94, 0xFFE8DAC8, 0xFF17100C, 0xFF4A3A2E, 0xFF2A2420,
				0xFF3A2C22, 0xFF8A4E1C, 0xFFD8903A, 0xFFFFE2A4, 0xE0D2C0, 0x8E8278), ModSounds.SKILL_LEARN_EARTH);
	}

	/** A place on a vein, from 0 under the grass to LAST_TIER in the black rock. */
	private static Vec2 onVein(int branch, float tier, int width, int height) {
		float share = tier / Skill.LAST_TIER;
		float side = branch - 1.0f;
		boolean named = height >= 300;
		float top = height * SURFACE_SHARE + 34.0f;
		float bottom = height - (named ? 42.0f : 26.0f) - (branch == 1 ? 0.0f : height * 0.035f);
		// Veins do not run straight. They bend wherever the rock gave way.
		float bend = (branch == 1 ? 17.0f : 11.0f) * Mth.sin(share * 11.0f + 1.7f * branch) * Math.min(1.0f, 3.0f * share) * (1.0f - 0.35f * share);
		return new Vec2(width / 2.0f + side * Math.min(width * 0.36f, 250.0f) * (float) Math.pow(share, 0.62) + bend,
				Mth.lerp((float) Math.pow(share, branch == 1 ? 1.0 : 1.12), top, bottom));
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onVein(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = onVein(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	@Override
	boolean isNamedBelow(Skill.Branch branch) {
		return true;
	}

	/** The share of a branch that has been learned. */
	private static float learned(int branch) {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(Element.EARTH).stream().filter(skill -> skill.tier() > 0 && skill.branch().place() == branch).toList();
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		int surface = Math.round(height * SURFACE_SHARE);
		int stone = surface + Math.round((height - surface) * STONE_SHARE);
		int deep = surface + Math.round((height - surface) * DEEP_SHARE);
		// Evening light above the grass.
		graphics.fillGradient(0, 0, width, surface + 4, 0xF02B3448, 0xF6C98A5E);
		tile(graphics, "dirt", width, surface + 6, stone, 0);
		tile(graphics, "stone", width, stone, deep, 1);
		tile(graphics, "deep", width, deep, height, 2);
		RenderSystem.enableBlend();
		seam(graphics, "stone_edge", width, stone);
		seam(graphics, "deep_edge", width, deep);
		seam(graphics, "grass", width, surface + 5);
		// Down here it gets darker, and it is darkest at the sides.
		graphics.fillGradient(0, surface + 10, width, height, 0x20000000, 0x8C060308);
		RenderSystem.enableBlend();
		drawCrystals(graphics, width, height, stone);
		for (int i = 0; i < DUST; i++) {
			float run = time * (0.025f + 0.03f * WaterBlobs.random(i, 4)) + WaterBlobs.random(i, 5);
			float share = Mth.frac(run);
			int seed = i * 13 + Mth.floor(run) * 311;
			puff(graphics, WaterBlobs.random(seed, 6) * width + 6.0f * Mth.sin(time * 0.6f + i), Mth.lerp(share, surface + 20.0f, height), 3, 0xE8CFA8,
					0.32f * Mth.sin(share * Mth.PI));
		}
	}

	private void tile(GuiGraphics graphics, String name, int width, int top, int bottom, int shift) {
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		for (int y = top; y < bottom; y += TILE) {
			for (int x = -shift * 21; x < width; x += TILE) {
				graphics.blitSprite(sprite(name), TILE, TILE, 0, 0, x, y, TILE, Math.min(TILE, bottom - y));
			}
		}
	}

	/** The ragged line between two kinds of ground. */
	private void seam(GuiGraphics graphics, String name, int width, int y) {
		for (int x = 0; x < width; x += GRASS_WIDTH) {
			graphics.blitSprite(sprite(name), x, y - GRASS_HEIGHT / 2, GRASS_WIDTH, GRASS_HEIGHT);
		}
	}

	/** Crystals in the rock. Those of a branch light up while it is being learned. */
	private void drawCrystals(GuiGraphics graphics, int width, int height, int top) {
		float[] learned = {learned(0), learned(1), learned(2)};
		for (int i = 0; i < CRYSTALS; i++) {
			int branch = i % 3;
			float aside = WaterBlobs.random(i, 11);
			// Each kind lies in the third of the screen where its vein ends.
			float x = width * (branch + 0.06f + 0.88f * aside) / 3.0f;
			float y = Mth.lerp((float) Math.pow(WaterBlobs.random(i, 12), 0.7), top + 16.0f, height - 10.0f);
			boolean lit = WaterBlobs.random(i, 13) < learned[branch] * 1.05f;
			float glow = lit ? 0.75f + 0.25f * Mth.sin(time * (1.2f + WaterBlobs.random(i, 14)) + i) : 0.0f;
			if (lit) {
				puff(graphics, x, y, 19, GEMS[branch][2], 0.2f * glow);
				tint(graphics, 0xFFFFFF, 0.72f + 0.28f * glow);
			} else {
				tint(graphics, 0x55504E, 0.75f);
			}
			draw(graphics, sprite("cluster_" + GEM_NAMES[branch] + (i / 3 % 2 == 0 ? "" : "_small")), x, y, CLUSTER_SIZE, CLUSTER_SIZE);
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		}
	}

	/** A dark crack in the rock. */
	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		for (float along = 0.0f; along < end; along += BED_SPACING * 0.5f) {
			int seed = Math.round(along * 7.0f);
			Vec2 place = path.at(along);
			puff(graphics, place.x + 1.6f * (WaterBlobs.random(seed, 1) - 0.5f), place.y + 1.6f * (WaterBlobs.random(seed, 2) - 0.5f), 7, 0x120C0A, 0.72f);
		}
	}

	/** Raw gems in the crack, over which a glint runs again and again. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		int[] gem = GEMS[skill.branch().place()];
		float glint = time * GLINT_SPEED % (path.length() + 30.0f);
		int slot = 0;
		for (float along = 3.0f; along < end; along += BED_SPACING * 1.4f) {
			int seed = skill.ordinal() * 41 + slot++;
			Vec2 place = path.at(along);
			float near = Math.max(0.0f, 1.0f - Math.abs(along - glint) / 14.0f);
			puff(graphics, place.x + 3.0f * (WaterBlobs.random(seed, 1) - 0.5f), place.y, WaterBlobs.random(seed, 2) < 0.4f ? 5 : 3,
					gem[near > 0.6f ? 4 : near > 0.25f ? 3 : 1], 0.7f + 0.3f * near);
		}
	}

	/** The crack is full of crystals now, each with a light and a dark side, and light runs down through them. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		int[] gem = GEMS[skill.branch().place()];
		for (int layer = 0; layer < 2; layer++) {
			int slot = 0;
			for (float along = 0.0f; along < end; along += VEIN_SPACING) {
				int seed = skill.ordinal() * 97 + slot++ * 2 + layer;
				Vec2 place = path.at(along);
				float reach = layer == 0 ? 9.0f : 4.0f;
				float wave = 0.5f + 0.5f * Mth.sin(along * 0.11f - time * 3.2f);
				int tone = layer == 0 ? (int) (WaterBlobs.random(seed, 3) * 1.6f + 0.8f * wave) : 2 + (int) (WaterBlobs.random(seed, 3) * 1.2f + 1.3f * wave);
				int size = layer == 0 ? (WaterBlobs.random(seed, 4) < 0.45f ? 13 : 9) : WaterBlobs.random(seed, 4) < 0.5f ? 7 : 5;
				puff(graphics, place.x + reach * (WaterBlobs.random(seed, 1) - 0.5f), place.y + reach * (WaterBlobs.random(seed, 2) - 0.5f), size,
						gem[Mth.clamp(tone, 0, 4)], 0.95f);
			}
		}
	}

	/** Pieces of the stone fall off, and the gem shows from the top down. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		int shown = Math.round(size * BendingHud.easeOut(full));
		if (shown > 0) {
			graphics.blitSprite(sprite, size, size, 0, 0, -size / 2, -size / 2, size, shown);
		}
	}

	/** Rock does not drift. */
	@Override
	Vec2 drift(Skill skill) {
		return Vec2.ZERO;
	}

	/** The gem of a skill has the color of its branch, and only the root is a plain diamond of its own. */
	@Override
	ResourceLocation fillingSprite(Skill skill, String big) {
		return sprite("node_full_" + (skill.tier() == 0 ? "root" : GEM_NAMES[skill.branch().place()]) + big);
	}

	/** Layers of ground with a vein of amber in the middle. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		for (int column = 0; column < length; column++) {
			int x = left + column;
			graphics.fill(x, top, x + 1, top + 7, palette.barDeep());
			int vein = 3 + Math.round(1.3f * Mth.sin(column * 0.21f) + 0.7f * Mth.sin(column * 0.53f));
			graphics.fill(x, top + vein - 1, x + 1, top + vein + 2, palette.bar());
			if (Mth.sin(column * 0.16f - time * 2.6f) > 0.72f || WaterBlobs.random(column, 21) < 0.16f) {
				graphics.fill(x, top + vein, x + 1, top + vein + 1, palette.barLight());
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

	/** The stone breaks: chips of rock and shards fly off and fall. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float share = burst.age / BURST_SECONDS;
			for (int i = 0; i < BURST_SHARDS; i++) {
				float angle = (i + WaterBlobs.random(i, 15)) * Mth.TWO_PI / BURST_SHARDS;
				float reach = 14.0f + 46.0f * BendingHud.easeOut(share) * (0.5f + 0.8f * WaterBlobs.random(i, 16));
				boolean chip = i % 3 != 0;
				puff(graphics, burst.center.x + reach * Mth.cos(angle), burst.center.y + 0.8f * reach * Mth.sin(angle) + 52.0f * share * share - 8.0f * share,
						share < 0.5f ? (chip ? 7 : 5) : chip ? 5 : 3, chip ? (i % 2 == 0 ? 0x7D746C : 0x544C48) : 0xFFF1C8, 1.0f - share * share);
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
