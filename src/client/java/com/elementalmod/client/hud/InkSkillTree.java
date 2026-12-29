package com.elementalmod.client.hud;

import com.elementalmod.ability.Element;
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
 * A hanging scroll. A pine, a bamboo and a plum tree grow out of a rock, first as a pale sketch. Whatever is learned is
 * painted over it in black ink and stamped with a red seal, until all three stand there in needles, leaves and blossoms.
 */
final class InkSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 18;
	private static final int HEADER = 46;
	private static final int SILK_WIDTH = 72;

	private static final int INK = 0x15141C;
	private static final int GRAY = 0x5A5762;
	private static final int SKETCH = 0xA39B8E;
	private static final int PAPER = 0xF3EAD4;
	private static final int RED = 0xCE3622;
	private static final int PETAL = 0xE0644A;

	/** The outer trees from their root to their last skill: how far to the side, and how high. A pine is crooked, a plum tree hangs over. */
	private static final float[][] PINE = {{0.0f, 0.0f}, {0.25f, 0.20f}, {0.36f, 0.48f}, {0.63f, 0.56f}, {0.70f, 0.85f}, {1.0f, 0.95f}};
	private static final float[][] PLUM = {{0.0f, 0.0f}, {0.27f, 0.16f}, {0.45f, 0.42f}, {0.56f, 0.74f}, {0.80f, 0.92f}, {1.0f, 0.66f}};

	private static final float BURST_SECONDS = 0.9f;
	private static final float GRAVITY = 170.0f;

	private final List<Burst> bursts = new ArrayList<>();
	private final List<Drop> drops = new ArrayList<>();

	InkSkillTree() {
		super("skill/ink_", new Palette(0xFFF7EFDC, 0xFFF08066, 0xFFB9AE9C, 0xFFE4DAC6, 0xFF0E0C12, 0xFF2E2936, 0xFF17151E,
				0xFFEADFC6, 0xFF1A1822, 0xFF9C2A1C, 0xFFE4583C, 0xDCD2C0, 0xB4ACA2), ModSounds.SKILL_LEARN_INK);
	}

	/** A place on a tree, from 0 in the rock to LAST_TIER at its last skill. */
	private static Vec2 onTree(int branch, float tier, int width, int height) {
		float bottom = height * 0.885f;
		boolean named = height >= 300;
		float top = HEADER + (named ? 44.0f : 26.0f);
		if (branch == 1) {
			float share = tier / Skill.LAST_TIER;
			return new Vec2(width * (0.5f + 0.018f * Mth.sin(share * 3.4f)), Mth.lerp(share, bottom, top));
		}
		float[][] places = branch == 0 ? PINE : PLUM;
		int at = Mth.clamp((int) tier, 0, places.length - 2);
		float part = tier - at;
		float reach = Math.min(width * 0.40f, height * 0.78f);
		return new Vec2(width / 2.0f + (branch - 1) * reach * bend(places, at, part, 0), Mth.lerp(bend(places, at, part, 1), bottom, top + 6.0f));
	}

	/** A smooth curve through all the places. */
	private static float bend(float[][] places, int at, float part, int axis) {
		float before = places[Math.max(0, at - 1)][axis];
		float from = places[at][axis];
		float to = places[at + 1][axis];
		float after = places[Math.min(places.length - 1, at + 2)][axis];
		return Mth.catmullrom(part, before, from, to, after);
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onTree(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = onTree(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	/** Dark red, because it stands on paper. */
	@Override
	int nameColor() {
		return 0xFF9C2A1C;
	}

	/** How much of the tree is learned, 0 to 1. */
	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(Element.INK);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		graphics.blitSprite(sprite("landscape"), 0, 0, width, height);
		RenderSystem.enableBlend();
		// Mist that drifts between the mountains.
		for (int i = 0; i < 16; i++) {
			float own = WaterBlobs.random(i, 61);
			float x = Mth.positiveModulo(own * width + time * (3.0f + 4.0f * WaterBlobs.random(i, 62)), width + 160.0f) - 80.0f;
			float y = height * (0.50f + 0.30f * WaterBlobs.random(i, 63));
			tint(graphics, PAPER, 0.16f + 0.10f * Mth.sin(time * 0.5f + i));
			int size = Math.round(height * (0.10f + 0.14f * WaterBlobs.random(i, 64)));
			draw(graphics, sprite("puff_61"), x, y, 3 * size, size);
		}
		// Geese far away.
		for (int i = 0; i < 5; i++) {
			float x = Mth.positiveModulo(time * 7.0f + 90.0f, width + 260.0f) - 120.0f - 13.0f * Math.abs(i - 2);
			float y = height * 0.27f + 7.0f * (i - 2) + 3.0f * Mth.sin(time * 0.6f);
			float beat = 2.4f * Mth.sin(time * 5.0f + i);
			line(graphics, x - 4.0f, y - beat, x, y, 1.0f, GRAY, 0.8f);
			line(graphics, x, y, x + 4.0f, y - beat, 1.0f, GRAY, 0.8f);
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		for (int left = 0; left < width; left += SILK_WIDTH) {
			graphics.blitSprite(sprite("silk"), left, 0, SILK_WIDTH, HEADER);
		}
		RenderSystem.enableBlend();
	}

	/** A straight bar between two places. */
	private static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, float width, int color, float alpha) {
		int shade = Math.round(255 * Mth.clamp(alpha, 0.0f, 1.0f)) << 24 | color;
		float length = Mth.sqrt(Mth.square(x1 - x0) + Mth.square(y1 - y0));
		graphics.pose().pushPose();
		graphics.pose().translate(x0, y0, 0.0f);
		graphics.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(y1 - y0, x1 - x0)));
		graphics.pose().translate(-0.4f, 0.0f, 0.0f);
		graphics.pose().scale(length + 0.8f, width, 1.0f);
		graphics.pose().translate(0.0f, -0.5f, 0.0f);
		graphics.fill(0, 0, 1, 1, shade);
		graphics.pose().popPose();
		RenderSystem.enableBlend();
	}

	/** Which way a path goes at a distance, as an angle. */
	private static float angle(Path path, float distance) {
		Vec2 from = path.at(Math.max(0.0f, distance - 1.5f));
		Vec2 to = path.at(Math.min(path.length(), distance + 1.5f));
		return (float) Mth.atan2(to.y - from.y, to.x - from.x);
	}

	private static Vec2 beside(Path path, float distance, float beside) {
		Vec2 place = path.at(distance);
		float angle = angle(path, distance);
		return new Vec2(place.x - beside * Mth.sin(angle), place.y + beside * Mth.cos(angle));
	}

	/** A stroke of the brush along a path. Its edge is uneven, and single hairs leave lighter streaks. */
	private static void stroke(GuiGraphics graphics, Path path, float end, float thick, float thin, int color, float alpha, int seed) {
		int steps = Math.max(1, Mth.ceil(end / 4.0f));
		Vec2 last = path.at(0.0f);
		for (int step = 1; step <= steps && end > 0.0f; step++) {
			float at = end * step / steps;
			Vec2 next = path.at(at);
			float width = Mth.lerp(at / path.length(), thick, thin) * (0.82f + 0.36f * WaterBlobs.random(seed + step, 65));
			line(graphics, last.x, last.y, next.x, next.y, width, color, alpha);
			last = next;
		}
	}

	private void sprite(GuiGraphics graphics, String name, float x, float y, int width, int height, float angle, float scale, int color, float alpha, boolean fromStart) {
		tint(graphics, color, alpha);
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0.0f);
		graphics.pose().mulPose(Axis.ZP.rotation(angle));
		graphics.pose().scale(scale, scale, 1.0f);
		graphics.pose().translate(fromStart ? 0.0f : -width / 2.0f, name.equals("needles") ? -height : -height / 2.0f, 0.0f);
		graphics.blitSprite(sprite(name), 0, 0, width, height);
		graphics.pose().popPose();
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	private static float thickness(Skill skill, float more) {
		return (skill.branch().place() == 1 ? 9.0f : 11.5f) - 1.5f * (skill.tier() - 1 + more);
	}

	/** A sketch in thin gray ink. */
	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		stroke(graphics, path, end, 2.6f, 2.0f, SKETCH, 0.85f, 3);
	}

	/** Wet ink runs up along the sketch again and again. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		stroke(graphics, path, end, 3.4f, 2.6f, GRAY, 0.75f, skill.ordinal());
		float head = Mth.positiveModulo(time * 34.0f + skill.ordinal() * 17.0f, path.length() + 34.0f);
		for (int i = 0; i < 9; i++) {
			float at = head - 3.2f * i;
			if (at > 0.0f && at < end) {
				Vec2 place = path.at(at);
				puff(graphics, place.x, place.y, i < 2 ? 5 : 3, INK, 1.0f - i / 10.0f);
			}
		}
	}

	/** The finished stroke, and what grows on it. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		int seed = skill.ordinal() * 13;
		float thick = thickness(skill, 0.0f);
		float thin = thickness(skill, 1.0f);
		stroke(graphics, path, end, thick + 2.4f, thin + 2.4f, PAPER, 0.55f, seed);
		stroke(graphics, path, end, thick, thin, INK, 1.0f, seed);
		switch (skill.branch().place()) {
			case 0 -> pine(graphics, path, end, thick, seed);
			case 1 -> bamboo(graphics, path, end, thick, seed);
			default -> plum(graphics, path, end, thick, seed);
		}
	}

	/** Bark, and clouds of needles above the branch. */
	private void pine(GuiGraphics graphics, Path path, float end, float thick, int seed) {
		for (int i = 0; i < 7; i++) {
			float at = path.length() * (i + 0.5f) / 7.0f;
			if (at < end) {
				Vec2 place = beside(path, at, thick * 0.22f * (i % 2 == 0 ? 1.0f : -1.0f));
				puff(graphics, place.x, place.y, 3, GRAY, 0.9f);
			}
		}
		for (int i = 0; i < 6; i++) {
			float at = path.length() * (0.12f + 0.78f * i / 5.0f);
			float grown = Mth.clamp((end - at) / 14.0f, 0.0f, 1.0f);
			if (grown <= 0.0f) {
				continue;
			}
			Vec2 from = path.at(at);
			float side = i % 2 == 0 ? -1.0f : 1.0f;
			float x = from.x + side * (9.0f + 9.0f * WaterBlobs.random(seed + i, 66));
			float y = from.y - 3.0f - 11.0f * WaterBlobs.random(seed + i, 67);
			line(graphics, from.x, from.y, x, y, 2.2f, INK, grown);
			float sway = 0.05f * Mth.sin(time * 1.1f + i + seed);
			for (int fan = -1; fan <= 1; fan++) {
				sprite(graphics, "needles", x + 8.0f * fan, y + 2.0f * Math.abs(fan), 33, 19, sway + 0.22f * fan, grown * (0.72f - 0.10f * Math.abs(fan)), fan == 0 ? INK : 0x3A3944, 0.95f, false);
			}
		}
	}

	/** Joints, and leaves in threes. */
	private void bamboo(GuiGraphics graphics, Path path, float end, float thick, int seed) {
		for (int i = 0; i < 3; i++) {
			float at = path.length() * (0.2f + 0.3f * i);
			if (at < end) {
				Vec2 left = beside(path, at, -thick * 0.62f);
				Vec2 right = beside(path, at, thick * 0.62f);
				line(graphics, left.x, left.y, right.x, right.y, 1.6f, PAPER, 1.0f);
				line(graphics, left.x, left.y + 1.8f, right.x, right.y + 1.8f, 1.2f, INK, 1.0f);
			}
		}
		for (int i = 0; i < 4; i++) {
			float at = path.length() * (0.16f + 0.22f * i);
			float grown = Mth.clamp((end - at) / 14.0f, 0.0f, 1.0f);
			if (grown <= 0.0f) {
				continue;
			}
			float side = (i + seed) % 2 == 0 ? 1.0f : -1.0f;
			Vec2 from = beside(path, at, side * thick * 0.3f);
			float x = from.x + side * (12.0f + 8.0f * WaterBlobs.random(seed + i, 68));
			float y = from.y - 7.0f;
			line(graphics, from.x, from.y, x, y, 1.3f, INK, grown);
			for (int leaf = 0; leaf < 4; leaf++) {
				float hang = 0.95f - 0.55f * leaf + 0.09f * Mth.sin(time * 1.6f + leaf + i * 2.0f);
				sprite(graphics, "leaf", x, y, 18, 7, side > 0.0f ? hang : Mth.PI - hang, grown * (0.85f + 0.35f * WaterBlobs.random(seed + 5 * i + leaf, 69)), leaf % 2 == 0 ? INK : 0x3F3E49, 0.95f, true);
			}
		}
	}

	/** Twigs with red blossoms. */
	private void plum(GuiGraphics graphics, Path path, float end, float thick, int seed) {
		for (int i = 0; i < 6; i++) {
			float at = path.length() * (0.14f + 0.74f * i / 5.0f);
			float grown = Mth.clamp((end - at) / 14.0f, 0.0f, 1.0f);
			if (grown <= 0.0f) {
				continue;
			}
			float side = i % 2 == 0 ? -1.0f : 1.0f;
			Vec2 from = path.at(at);
			float angle = angle(path, at) + side * (0.8f + 0.4f * WaterBlobs.random(seed + i, 70));
			float far = (14.0f + 12.0f * WaterBlobs.random(seed + i, 71)) * grown;
			float x = from.x + far * Mth.cos(angle);
			float y = from.y + far * Mth.sin(angle);
			line(graphics, from.x, from.y, x, y, 1.9f, INK, 1.0f);
			float pulse = 1.0f + 0.05f * Mth.sin(time * 1.7f + i + seed);
			sprite(graphics, "blossom", x, y, 13, 13, i + 0.08f * Mth.sin(time + i), grown * pulse, 0xFFFFFF, 1.0f, false);
			float half = 0.55f * far;
			sprite(graphics, "blossom", from.x + half * Mth.cos(angle) + 3.0f, from.y + half * Mth.sin(angle) - 3.0f, 13, 13, i * 2.0f, 0.62f * grown, 0xFFFFFF, 1.0f, false);
		}
	}

	/** Petals that the wind takes along, more with every skill. */
	@Override
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
		int petals = Math.round(26 * strength());
		for (int i = 0; i < petals; i++) {
			float life = Mth.positiveModulo(time * (0.05f + 0.03f * WaterBlobs.random(i, 72)) + WaterBlobs.random(i, 73), 1.0f);
			float x = width * (1.02f - 1.1f * life * (0.7f + 0.3f * WaterBlobs.random(i, 74))) + 8.0f * Mth.sin(time * 1.3f + i);
			float y = HEADER + 10.0f + (height - HEADER) * (0.85f * life + 0.35f * WaterBlobs.random(i, 75) - 0.15f);
			if (y > HEADER + 4.0f) {
				tint(graphics, i % 3 == 0 ? RED : PETAL, 0.9f * Math.min(1.0f, 6.0f * (1.0f - life)));
				draw(graphics, sprite("puff_3"), x, y, 2 + Math.round(1.5f + 1.5f * Mth.sin(time * 3.0f + i)), 3);
			}
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		for (Drop drop : drops) {
			puff(graphics, drop.x, drop.y, drop.size, drop.color, Math.min(1.0f, 3.0f * (1.0f - drop.age / drop.life)));
		}
	}

	/** The seal comes down on the paper. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		if (full >= 1.0f) {
			BendingHud.centered(graphics, sprite, size);
			return;
		}
		float scale = 1.0f + 0.9f * (1.0f - full * full);
		graphics.setColor(1.0f, 1.0f, 1.0f, Math.min(1.0f, 1.6f * full));
		graphics.pose().pushPose();
		graphics.pose().scale(scale, scale, 1.0f);
		BendingHud.centered(graphics, sprite, size);
		graphics.pose().popPose();
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	@Override
	Vec2 drift(Skill skill) {
		return Vec2.ZERO;
	}

	/** One stroke on a strip of paper, dry at its end. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		for (int row = 0; row < 7; row++) {
			int end = Math.max(0, length - Math.round(9.0f * WaterBlobs.random(row, 76)));
			BendingHud.fill(graphics, left, top + row, left + end, top + row + 1, palette.barDeep());
			int streak = Math.round(end * WaterBlobs.random(row, 77));
			BendingHud.fill(graphics, left + streak, top + row, left + Math.min(end, streak + 16), top + row + 1, 0xFF4A4854);
		}
		RenderSystem.enableBlend();
	}

	@Override
	void burst(Vec2 center) {
		bursts.add(new Burst(center));
		for (int i = 0; i < 46; i++) {
			double angle = Math.random() * Mth.TWO_PI;
			float speed = 40.0f + 130.0f * (float) Math.random();
			drops.add(new Drop(center.x, center.y, speed * (float) Math.cos(angle), speed * (float) Math.sin(angle) - 40.0f, 0.5f + 0.7f * (float) Math.random(),
					Math.random() < 0.4 ? 5 : 3, i % 3 == 0 ? RED : INK));
		}
	}

	@Override
	void advance(float seconds) {
		super.advance(seconds);
		bursts.forEach(burst -> burst.age += seconds);
		bursts.removeIf(burst -> burst.age >= BURST_SECONDS);
		drops.removeIf(drop -> !drop.advance(seconds));
	}

	/** A ring that the brush draws around the print in one go. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float over = burst.age / BURST_SECONDS;
			float drawn = Math.min(1.0f, over * 2.4f);
			float radius = 24.0f + 14.0f * BendingHud.easeOut(over);
			float alpha = Math.min(1.0f, 3.0f * (1.0f - over));
			Vec2 last = null;
			int steps = 44;
			for (int i = 0; i <= steps * drawn; i++) {
				float share = i / (float) steps;
				float angle = Mth.TWO_PI * share * 0.95f - 2.2f;
				Vec2 next = new Vec2(burst.center.x + radius * Mth.cos(angle), burst.center.y + radius * Mth.sin(angle));
				if (last != null) {
					line(graphics, last.x, last.y, next.x, next.y, (6.5f - 5.0f * share) * (0.8f + 0.4f * WaterBlobs.random(i, 78)), INK, alpha);
				}
				last = next;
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

	/** A drop of ink in the air. */
	private static final class Drop {
		private float x;
		private float y;
		private final float speedX;
		private float speedY;
		private final float life;
		private final int size;
		private final int color;
		private float age;

		private Drop(float x, float y, float speedX, float speedY, float life, int size, int color) {
			this.x = x;
			this.y = y;
			this.speedX = speedX;
			this.speedY = speedY;
			this.life = life;
			this.size = size;
			this.color = color;
		}

		private boolean advance(float seconds) {
			speedY += GRAVITY * seconds;
			x += speedX * seconds;
			y += speedY * seconds;
			age += seconds;
			return age < life;
		}
	}
}
