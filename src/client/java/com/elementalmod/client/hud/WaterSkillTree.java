package com.elementalmod.client.hud;

import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Skill;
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
 * A pond at night, seen from above. The root lies in the reflection of the moon, and three currents wind
 * across the water from there. Skills are lily pads, and a lotus opens on each one that is learned. The
 * further a branch is learned, the more koi swim along its current.
 */
final class WaterSkillTree extends SkillTreeLook {
	/** How far each branch is above or below the middle at each tier, as a share of the free height. */
	private static final float[][] MEANDER = {
			{0.0f, -0.62f, -0.95f, -0.7f, -1.0f, -0.78f},
			{0.0f, 0.1f, -0.16f, 0.12f, -0.18f, 0.04f},
			{0.0f, 0.72f, 0.96f, 0.76f, 1.0f, 0.74f},
	};
	/** Where the skills are along each branch, in tiers. The middle one is ahead, so they do not stand in rows. */
	private static final float[][] AHEAD = {
			{0.0f, 0.85f, 1.9f, 2.95f, 3.95f, 4.85f},
			{0.0f, 1.12f, 2.2f, 3.2f, 4.15f, 5.0f},
			{0.0f, 0.9f, 1.85f, 2.85f, 3.9f, 4.9f},
	};
	private static final float MIDDLE_HEIGHT = 0.535f;

	private static final int LINE_STEPS = 24;
	/** GUI pixels per second. */
	private static final float FLOW_SPEED = 20.0f;
	private static final float STREAK_SPACING = 6.0f;
	private static final float TRICKLE_SPACING = 7.0f;
	private static final int[] STREAKS = {0x5CC4F5, 0x9FE4FF, 0x46A4F0, 0xE6FAFF, 0x74D2F2};
	private static final int[] PETALS = {0xFFE2EA, 0xFAB8D0, 0xEA84AE};
	private static final int CURRENT = 0x2C8CC4;
	private static final int BED = 0x4E8FA4;

	private static final int CAUSTICS_SIZE = 128;
	private static final int MOON_SIZE = 112;
	private static final int MOON_STRIP = 4;
	private static final int[] PAD_SIZES = {56, 40, 26};
	/** Pads that only decorate the edges: kind, then the place as shares of the screen. */
	private static final float[][] EDGE_PADS = {
			{0, 0.31f, 1.0f}, {1, 0.365f, 1.03f}, {2, 0.265f, 0.965f}, {1, 0.985f, 0.17f}, {2, 0.945f, 0.115f},
			{0, 1.01f, 0.97f}, {2, 0.955f, 0.985f}, {1, 0.52f, -0.01f}, {2, 0.565f, 0.03f}, {1, 0.0f, 0.93f},
	};
	private static final float[][] EDGE_LOTUSES = {{0.325f, 0.975f}, {0.99f, 0.945f}, {0.535f, 0.015f}};
	private static final int[] RIPPLE_SIZES = {10, 18, 28, 40, 54};
	private static final int DRIFTING_PETALS = 9;

	private static final float KOI_SPEED = 17.0f;
	/** From the nose to the tail, the size of each puff and the kind of color it has. */
	private static final int[] KOI_SHAPE = {5, 7, 9, 9, 7, 7, 5, 3};
	private static final int[] KOI_PATCHES = {0, 1, 1, 0, 0, 1, 1, 0};
	private static final float KOI_JOINT = 2.6f;
	private static final float KOI_ASIDE = 9.0f;
	/** Body, patches and fins. */
	private static final int[][] KOI_COLORS = {
			{0xFFF6EC, 0xF0602C, 0xFFD8C4}, {0xF8CC58, 0xE8922A, 0xFFEBAE}, {0xEEF4FA, 0x33466E, 0xB9CCE4},
	};

	private static final float BURST_SECONDS = 1.6f;
	private static final int BURST_PETALS = 16;

	private final List<Burst> bursts = new ArrayList<>();

	WaterSkillTree() {
		super("skill/", new Palette(0xFFF2FCFF, 0xFFFFB9D2, 0xFF8FB6C8, 0xFFB4D6E6, 0xFF04141F, 0xFF104054, 0xFF08202F,
				0xFF0C3142, 0xFF1C6C9C, 0xFF3AA4D4, 0xFFC4F2FF, 0xC4DCE6, 0x5E8290), ModSounds.SKILL_LEARN);
	}

	/** A place along a branch, from 0 at the root to LAST_TIER at its end. */
	private static Vec2 along(int place, float tier, int width, int height) {
		float length = Math.min(width - Math.max(100.0f, width * 0.14f), 860.0f);
		float free = Math.min(height / 2.0f - 44.0f, 190.0f);
		return new Vec2((width - length) / 2.0f + length * smooth(AHEAD[place], tier) / Skill.LAST_TIER,
				height * MIDDLE_HEIGHT + free * smooth(MEANDER[place], tier));
	}

	/** A soft curve through the values of all tiers. */
	private static float smooth(float[] values, float tier) {
		int from = Mth.clamp((int) tier, 0, values.length - 2);
		return Mth.catmullrom(tier - from, values[Math.max(0, from - 1)], values[from], values[from + 1], values[Math.min(values.length - 1, from + 2)]);
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return along(skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = along(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		graphics.fillGradient(0, 0, width, height, 0xF00E4A5E, 0xFA071A38);
		RenderSystem.enableBlend();
		drawCaustics(graphics, width, height, 3.0f, 2.0f, 0.12f);
		drawCaustics(graphics, width, height, -2.3f, 3.1f, 0.08f);
		drawMoon(graphics, along(1, 0.0f, width, height));

		for (int i = 0; i < 7; i++) {
			float life = time * 0.32f + WaterBlobs.random(i, 31);
			int seed = i + 40 * Mth.floor(life);
			ripple(graphics, WaterBlobs.random(seed, 32) * width, WaterBlobs.random(seed, 33) * height, Mth.frac(life) * 1.6f, 0.3f);
		}
		for (int i = 0; i < EDGE_PADS.length; i++) {
			int kind = (int) EDGE_PADS[i][0];
			float x = EDGE_PADS[i][1] * width + 1.5f * Mth.sin(time * 0.5f + i);
			float y = EDGE_PADS[i][2] * height + 1.5f * Mth.cos(time * 0.4f + 2.0f * i);
			graphics.setColor(0.0f, 0.05f, 0.1f, 0.35f);
			draw(graphics, sprite("pad_" + kind), x + 3, y + 5, PAD_SIZES[kind], PAD_SIZES[kind]);
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
			draw(graphics, sprite("pad_" + kind), x, y, PAD_SIZES[kind], PAD_SIZES[kind]);
		}
		for (float[] lotus : EDGE_LOTUSES) {
			graphics.setColor(0.72f, 0.76f, 0.88f, 1.0f);
			draw(graphics, sprite("lotus"), lotus[0] * width, lotus[1] * height, 26, 26);
		}
		for (int i = 0; i < DRIFTING_PETALS; i++) {
			float x = (WaterBlobs.random(i, 41) * width + time * (3.0f + 4.0f * WaterBlobs.random(i, 42))) % (width + 10.0f) - 5.0f;
			float y = WaterBlobs.random(i, 43) * height + 6.0f * Mth.sin(time * 0.6f + i * 2.0f);
			petal(graphics, x, y, i, 0.75f);
		}
	}

	private void drawCaustics(GuiGraphics graphics, int width, int height, float speedX, float speedY, float alpha) {
		tint(graphics, 0x8CE6F0, alpha);
		graphics.pose().pushPose();
		graphics.pose().translate(Mth.positiveModulo(time * speedX, CAUSTICS_SIZE) - CAUSTICS_SIZE, Mth.positiveModulo(time * speedY, CAUSTICS_SIZE) - CAUSTICS_SIZE, 0.0f);
		for (int left = 0; left < width + CAUSTICS_SIZE; left += CAUSTICS_SIZE) {
			for (int top = 0; top < height + CAUSTICS_SIZE; top += CAUSTICS_SIZE) {
				graphics.blitSprite(sprite("caustics"), left, top, CAUSTICS_SIZE, CAUSTICS_SIZE);
			}
		}
		graphics.pose().popPose();
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	/** The reflection is cut into strips that sway, more so towards its lower end. */
	private void drawMoon(GuiGraphics graphics, Vec2 center) {
		graphics.setColor(1.0f, 1.0f, 1.0f, 0.85f);
		for (int row = 0; row < MOON_SIZE; row += MOON_STRIP) {
			float share = row / (float) MOON_SIZE;
			float sway = (0.6f + 3.4f * share * share) * Mth.sin(time * 1.8f + row * 0.31f);
			graphics.pose().pushPose();
			graphics.pose().translate(center.x - MOON_SIZE / 2.0f + Math.round(sway), center.y - MOON_SIZE / 2.0f, 0.0f);
			graphics.blitSprite(sprite("moon"), MOON_SIZE, MOON_SIZE, 0, row, 0, row, MOON_SIZE, MOON_STRIP);
			graphics.pose().popPose();
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	/** A ring that grows and fades as its age goes from 0 to 1. */
	private void ripple(GuiGraphics graphics, float x, float y, float age, float alpha) {
		if (age < 0.0f || age >= 1.0f) {
			return;
		}
		int step = (int) (age * RIPPLE_SIZES.length);
		tint(graphics, 0xBFEFFF, alpha * (1.0f - age));
		draw(graphics, sprite("ripple_" + step), x, y, RIPPLE_SIZES[step], RIPPLE_SIZES[step]);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	private void petal(GuiGraphics graphics, float x, float y, int seed, float alpha) {
		int color = PETALS[Math.floorMod(seed, PETALS.length)];
		puff(graphics, x + 1.0f, y + 2.0f, 5, 0x04141F, 0.35f * alpha);
		puff(graphics, x, y, 5, color, alpha);
		puff(graphics, x + 2.0f, y - 1.5f, 3, color, alpha);
	}

	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		for (float along = 0.0f; along < end; along += 8.0f) {
			Vec2 place = path.at(along);
			puff(graphics, place.x, place.y, 3, BED, 0.5f);
		}
	}

	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float flow = time * FLOW_SPEED / TRICKLE_SPACING;
		int passed = Mth.floor(flow);
		for (int slot = 0; (slot + flow - passed) * TRICKLE_SPACING < end; slot++) {
			Vec2 place = path.at((slot + flow - passed) * TRICKLE_SPACING);
			int seed = (slot - passed) * 16 + skill.ordinal();
			puff(graphics, place.x, place.y + 2.0f * Mth.sin(time * 2.0f + seed), slot % 2 == Math.floorMod(passed, 2) ? 5 : 3, 0x9FE4FF, 0.65f);
		}
	}

	/** A bright band with streaks of light in it, and now and then a petal. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		for (float along = 0.0f; along < end; along += 6.0f) {
			Vec2 place = path.at(along);
			puff(graphics, place.x, place.y, 9, CURRENT, 0.55f);
		}
		float flow = time * FLOW_SPEED / STREAK_SPACING;
		int passed = Mth.floor(flow);
		for (int slot = 0; (slot + flow - passed) * STREAK_SPACING < end; slot++) {
			float along = (slot + flow - passed) * STREAK_SPACING;
			int seed = (slot - passed) * 16 + skill.ordinal();
			Vec2 side = side(path, along);
			float aside = 9.0f * (WaterBlobs.random(seed, 1) - 0.5f) + 1.2f * Mth.sin(time * 1.5f + seed);
			Vec2 place = path.at(along).add(side.scale(aside));
			if (WaterBlobs.random(seed, 5) < 0.05f) {
				petal(graphics, place.x, place.y, seed, 1.0f);
				continue;
			}
			// Each streak is a short line in the direction of the current.
			int color = STREAKS[(int) (WaterBlobs.random(seed, 4) * 4.99f)];
			for (int part = 0; part < 2; part++) {
				Vec2 dash = path.at(Math.min(along + 2.5f * part, end)).add(side.scale(aside));
				puff(graphics, dash.x, dash.y, 3, color, 0.65f + 0.2f * part);
			}
		}
	}

	/** The direction across a path, one pixel long. */
	private static Vec2 side(Path path, float along) {
		Vec2 way = path.at(along + 1.5f).add(path.at(along - 1.5f).negated()).normalized();
		return new Vec2(-way.y, way.x);
	}

	@Override
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
		int[] reached = new int[3];
		boolean all = true;
		for (Skill skill : Skill.of(Element.WATER)) {
			if (data.has(skill)) {
				reached[skill.branch().place()] = Math.max(reached[skill.branch().place()], skill.tier());
			} else {
				all = false;
			}
		}
		// One always circles the moon. A second one joins it when the whole tree is learned.
		Path around = around(along(1, 0.0f, width, height), 37.0f);
		for (int i = 0; i < (all ? 2 : 1); i++) {
			drawKoi(graphics, around, time * KOI_SPEED + i * around.length() / 2.0f, i == 0 ? 0 : 2);
		}
		for (int place = 0; place < reached.length; place++) {
			if (reached[place] == 0) {
				continue;
			}
			Path loop = loop(place, reached[place], width, height);
			int count = (reached[place] + 1) / 2;
			for (int i = 0; i < count; i++) {
				float start = (i + 0.3f * place + 0.15f) / count * loop.length();
				drawKoi(graphics, loop, start + time * KOI_SPEED * (1.0f + 0.12f * place), place + i);
			}
		}
	}

	private static Path around(Vec2 center, float radius) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			float angle = Mth.TWO_PI * step / LINE_STEPS;
			line[step] = center.add(new Vec2(Mth.cos(angle) * radius, Mth.sin(angle) * radius));
		}
		return Path.through(line);
	}

	/** Out along one side of a branch and back along the other, with round turns. */
	private static Path loop(int place, int tiers, int width, int height) {
		int steps = tiers * 8;
		Vec2[] line = new Vec2[2 * steps + 1];
		for (int step = 0; step <= 2 * steps; step++) {
			float share = step / (float) steps;
			float tier = tiers * (share <= 1.0f ? share : 2.0f - share);
			Vec2 before = along(place, Math.max(0.0f, tier - 0.05f), width, height);
			Vec2 after = along(place, Math.min(tiers, tier + 0.05f), width, height);
			Vec2 way = after.add(before.negated()).normalized();
			// Narrows to nothing at both ends, which makes the turns round.
			float aside = KOI_ASIDE * Mth.sqrt(Math.max(0.0f, Math.min(1.0f, 4.0f * Math.min(tier, tiers - tier)))) * (share <= 1.0f ? 1.0f : -1.0f);
			line[step] = along(place, tier, width, height).add(new Vec2(-way.y * aside, way.x * aside));
		}
		return Path.through(line);
	}

	/** A koi made of puffs, so that its body bends along its way. */
	private void drawKoi(GuiGraphics graphics, Path loop, float distance, int kind) {
		int[] colors = KOI_COLORS[kind % KOI_COLORS.length];
		int joints = KOI_SHAPE.length;
		Vec2[] body = new Vec2[joints + 2];
		Vec2[] across = new Vec2[joints + 2];
		for (int i = 0; i < body.length; i++) {
			float along = Mth.positiveModulo(distance - i * KOI_JOINT, loop.length());
			across[i] = side(loop, Mth.clamp(along, 2.0f, loop.length() - 2.0f));
			body[i] = loop.at(along).add(across[i].scale(0.28f * i * Mth.sin(time * 6.0f - i * 0.7f + kind)));
		}
		for (int i = 0; i < joints; i++) {
			puff(graphics, body[i].x + 3.0f, body[i].y + 6.0f, KOI_SHAPE[i], 0x04141F, 0.22f);
		}
		float paddle = 1.2f * Mth.sin(time * 5.0f + kind);
		for (int way = -1; way <= 1; way += 2) {
			Vec2 fin = body[3].add(across[3].scale(way * (5.5f + paddle)));
			puff(graphics, fin.x, fin.y, 5, colors[2], 0.75f);
			Vec2 tip = body[4].add(across[4].scale(way * (7.0f + paddle)));
			puff(graphics, tip.x, tip.y, 3, colors[2], 0.6f);
			Vec2 tail = body[joints].add(across[joints].scale(way * 1.6f));
			puff(graphics, tail.x, tail.y, 5, colors[2], 0.8f);
			Vec2 end = body[joints + 1].add(across[joints + 1].scale(way * 3.2f));
			puff(graphics, end.x, end.y, 3, colors[2], 0.65f);
		}
		for (int i = joints - 1; i >= 0; i--) {
			puff(graphics, body[i].x, body[i].y, KOI_SHAPE[i], colors[KOI_PATCHES[i]], 1.0f);
		}
	}

	/** The flower turns while it opens. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		float open = BendingHud.easeOut(full);
		graphics.pose().pushPose();
		graphics.pose().mulPose(Axis.ZP.rotationDegrees(-90.0f * (1.0f - open)));
		graphics.pose().scale(open, open, 1.0f);
		BendingHud.centered(graphics, sprite, size);
		graphics.pose().popPose();
	}

	@Override
	Vec2 drift(Skill skill) {
		return new Vec2(0.9f * Mth.sin(time * 0.8f + skill.ordinal() * 1.9f), 0.9f * Mth.cos(time * 0.7f + skill.ordinal() * 2.3f));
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
		bursts.add(new Burst(center));
	}

	@Override
	void advance(float seconds) {
		super.advance(seconds);
		bursts.removeIf(burst -> (burst.age += seconds) >= BURST_SECONDS);
	}

	/** Three rings run over the water, and petals fly off and settle on it. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			for (int ring = 0; ring < 3; ring++) {
				ripple(graphics, burst.center.x, burst.center.y, 0.45f + burst.age - 0.22f * ring, 1.6f);
			}
			float share = burst.age / BURST_SECONDS;
			for (int i = 0; i < BURST_PETALS; i++) {
				float angle = i * 2.4f + 0.6f * share;
				float reach = 14.0f + (22.0f + 26.0f * WaterBlobs.random(i, 51)) * BendingHud.easeOut(share);
				petal(graphics, burst.center.x + reach * Mth.cos(angle), burst.center.y + reach * Mth.sin(angle), i, 1.0f - share * share * share);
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
