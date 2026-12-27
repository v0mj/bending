package com.elementalmod.client.hud;

import com.elementalmod.ElementalMod;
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
 * Bubbles under water, joined by streams that rise from the root. A stream pours into a bubble when its
 * skill is learned.
 */
final class WaterSkillTree extends SkillTreeLook {
	private static final ResourceLocation RISING_BUBBLE = ElementalMod.id("hud/bubble_empty");
	/** How far out a side branch is at each tier, as a share of its reach. */
	private static final float[] SIDE_CURVE = {0.0f, 0.58f, 0.9f, 1.0f, 0.94f, 0.7f};
	private static final float[] MIDDLE_SWAY = {0.0f, -5.0f, 6.0f, -5.0f, 4.0f, 0.0f};
	/** The side branches rise less than the middle one, so they stay clear of the texts in the corners. */
	private static final float SIDE_RISE = 0.8f;

	private static final int LINE_STEPS = 24;
	/** GUI pixels between two puffs of a stream, and how fast they flow per second. */
	private static final float SPACING = 2.2f;
	private static final float TRICKLE_SPACING = 7.0f;
	private static final float FLOW_SPEED = 15.0f;
	private static final int[] SHADES = {0x1864B2, 0x2692DC, 0x5CC4F5, 0x3478EB, 0x1E50C8, 0x46A4F0, 0x2692DC, 0xB0EAFF};
	private static final int BED = 0x16305E;

	private final List<BendingHud.Droplet> droplets = new ArrayList<>();

	WaterSkillTree() {
		super("skill/", new Palette(0xFFF2FCFF, 0xFF8FD8FF, 0xFF86A9CC, 0xFFA9CBE8, 0xFF051228, 0xFF10305F, 0xFF081A3A,
				0xFF0D2A58, 0xFF1864B2, 0xFF2692DC, 0xFFB0EAFF, 0xB8CCE6, 0x5C6E94), ModSounds.SKILL_LEARN);
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		// From 300 on the names of the branches are shown above their ends.
		float spacing = Mth.clamp((height - (height >= 300 ? 90 : 56)) / (float) Skill.LAST_TIER, 34.0f, 66.0f);
		float reach = Math.min(width * 0.3f, 150.0f);
		float x = width / 2.0f + switch (skill.branch().place()) {
			case 0 -> -reach * SIDE_CURVE[skill.tier()];
			case 1 -> MIDDLE_SWAY[skill.tier()];
			default -> reach * SIDE_CURVE[skill.tier()];
		};
		return new Vec2(x, height - 30 - spacing * skill.tier() * (skill.branch().place() == 1 ? 1.0f : SIDE_RISE));
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2 from = center(skill.parent(), width, height);
		Vec2 to = center(skill, width, height);
		float bend = 0.5f * (from.y - to.y);
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			float t = step / (float) LINE_STEPS;
			float rest = 1.0f - t;
			float near = rest * rest * (rest + 3.0f * t);
			float x = from.x * near + to.x * (1.0f - near);
			float y = from.y * rest * rest * rest + 3.0f * rest * rest * t * (from.y - bend)
					+ 3.0f * rest * t * t * (to.y + bend) + to.y * t * t * t;
			line[step] = new Vec2(x, y);
		}
		return Path.through(line);
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		graphics.fillGradient(0, 0, width, height, 0xC41A5C9C, 0xF4050F26);
		RenderSystem.enableBlend();
		for (int i = 0; i < 26; i++) {
			float speed = 9.0f + 16.0f * WaterBlobs.random(i, 1);
			float rise = (WaterBlobs.random(i, 2) * (height + 30) + time * speed) % (height + 30);
			float x = WaterBlobs.random(i, 3) * width + 4.0f * Mth.sin(time * 1.3f + i);
			graphics.setColor(1.0f, 1.0f, 1.0f, 0.12f + 0.22f * WaterBlobs.random(i, 4));
			if (i % 4 == 0) {
				draw(graphics, RISING_BUBBLE, x, height + 15 - rise, 20, 20);
			} else {
				puff(graphics, x, height + 15 - rise, i % 4 == 1 ? 5 : 3, 0x5CC4F5, 0.12f + 0.2f * WaterBlobs.random(i, 4));
			}
		}
	}

	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		for (float along = 0.0f; along < end; along += 4.0f) {
			Vec2 place = path.at(along);
			puff(graphics, place.x, place.y, 5, BED, 0.8f);
		}
	}

	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * FLOW_SPEED / TRICKLE_SPACING;
		int passed = Mth.floor(flow);
		for (int slot = 0; (slot + flow - passed) * TRICKLE_SPACING < end; slot++) {
			Vec2 place = path.at((slot + flow - passed) * TRICKLE_SPACING);
			int seed = (slot - passed) * 16 + skill.ordinal();
			puff(graphics, place.x + 1.5f * Mth.sin(time * 2.0f + seed), place.y, 3, 0x5CC4F5, 0.75f);
		}
	}

	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * FLOW_SPEED / SPACING;
		int passed = Mth.floor(flow);
		for (int slot = 0; (slot + flow - passed) * SPACING < end; slot++) {
			Vec2 place = path.at((slot + flow - passed) * SPACING);
			int seed = (slot - passed) * 16 + skill.ordinal();
			float aside = 5.0f * (WaterBlobs.random(seed, 1) - 0.5f);
			float up = 3.0f * (WaterBlobs.random(seed, 2) - 0.5f);
			int size = 5 + 2 * (int) (WaterBlobs.random(seed, 3) * 2.99f);
			puff(graphics, place.x + aside, place.y + up, size, SHADES[(int) (WaterBlobs.random(seed, 4) * 7.99f)], 1.0f);
		}
	}

	/** The water rises inside the bubble. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		int empty = Math.round(size * (1.0f - full));
		graphics.blitSprite(sprite, size, size, 0, empty, -size / 2, empty - size / 2, size, size - empty);
	}

	@Override
	Vec2 drift(Skill skill) {
		return new Vec2(0.0f, 0.8f * Mth.sin(time * 1.7f + skill.ordinal() * 1.9f));
	}

	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		for (int column = 0; column < length; column++) {
			int crest = top + (Mth.sin(column * 0.35f + time * 4.0f) > 0.3f ? 1 : 0);
			graphics.fill(left + column, crest, left + column + 1, top + 7, palette.bar());
			graphics.fill(left + column, crest, left + column + 1, crest + 1, palette.barLight());
			graphics.fill(left + column, top + 5, left + column + 1, top + 7, palette.barDeep());
		}
	}

	@Override
	void burst(Vec2 center) {
		for (int i = 0; i < 34; i++) {
			double angle = i * 2.4;
			droplets.add(new BendingHud.Droplet(center.x + (float) Math.cos(angle) * 11.0f, center.y + (float) Math.sin(angle) * 11.0f));
		}
	}

	@Override
	void advance(float seconds) {
		super.advance(seconds);
		droplets.removeIf(droplet -> !droplet.advance(seconds));
	}

	@Override
	void drawBursts(GuiGraphics graphics) {
		droplets.forEach(droplet -> droplet.draw(graphics, 0, 0));
	}
}
