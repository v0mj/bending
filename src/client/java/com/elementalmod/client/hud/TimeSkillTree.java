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
 * The tree is a clock. Two branches run up both sides of its dial from the six, the third is its long hand. The skills are gears
 * that begin to turn once they are learned, and the more of them do, the faster the works behind the dial run.
 */
final class TimeSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 20;
	/** How far the outer branches run around the dial, in radians from the six. */
	private static final float AROUND = 2.32f;
	private static final int DARK = 0x120D14;
	private static final int BRONZE = 0x7A4C26;
	private static final int GOLD = 0xE9A23B;
	private static final int LIGHT = 0xFFF0B8;
	private static final int TEAL = 0x46D9CC;
	private static final int DUST = 46;
	private static final float BURST_SECONDS = 0.9f;

	private final List<Burst> bursts = new ArrayList<>();
	/** How far the works have run, in radians of the largest gear. */
	private float run;

	TimeSkillTree() {
		super("skill/time_", new Palette(0xFFFFF8E4, 0xFFFFC75E, 0xFFA8A49A, 0xFFECE2CC, 0xFF120D14, 0xFF4A3424, 0xFF1C1820,
				0xFF221A1C, 0xFF7A4C26, 0xFFE9A23B, 0xFFFFF0B8, 0xE8CFA0, 0x7C776C), ModSounds.SKILL_LEARN_TIME);
	}

	private static float radius(int width, int height) {
		return Math.min(height * 0.375f, width * 0.3f);
	}

	private static Vec2 middle(int width, int height) {
		return new Vec2(width / 2.0f, height * 0.535f);
	}

	/** A place on the clock, from 0 at the six to LAST_TIER. */
	private static Vec2 onClock(int branch, float tier, int width, int height) {
		float share = tier / Skill.LAST_TIER;
		float radius = radius(width, height);
		Vec2 middle = middle(width, height);
		if (branch == 1) {
			return new Vec2(middle.x, middle.y + radius * (1.0f - 2.0f * share));
		}
		float angle = (branch - 1) * AROUND * share;
		return new Vec2(middle.x + radius * Mth.sin(angle), middle.y + radius * Mth.cos(angle));
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onClock(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = onClock(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(Element.TIME);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	private static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, float width, int color, float alpha) {
		int shade = Math.round(255 * Mth.clamp(alpha, 0.0f, 1.0f)) << 24 | color;
		float length = Mth.sqrt(Mth.square(x1 - x0) + Mth.square(y1 - y0));
		graphics.pose().pushPose();
		graphics.pose().translate(x0, y0, 0.0f);
		graphics.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(y1 - y0, x1 - x0)));
		graphics.pose().scale(length + 0.5f, width, 1.0f);
		graphics.pose().translate(0.0f, -0.5f, 0.0f);
		graphics.fill(0, 0, 1, 1, shade);
		graphics.pose().popPose();
		RenderSystem.enableBlend();
	}

	private static void trace(GuiGraphics graphics, Path path, float start, float end, float width, int color, float alpha) {
		int steps = Math.max(1, Mth.ceil((end - start) / 5.0f));
		Vec2 last = path.at(start);
		for (int step = 1; step <= steps && end > start; step++) {
			Vec2 next = path.at(Mth.lerp(step / (float) steps, start, end));
			line(graphics, last.x, last.y, next.x, next.y, width, color, alpha);
			last = next;
		}
	}

	private void glow(GuiGraphics graphics, float x, float y, float size, int color, float alpha) {
		tint(graphics, color, alpha);
		draw(graphics, sprite("glow"), x, y, Math.round(size), Math.round(size));
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	private void turned(GuiGraphics graphics, String name, float x, float y, float size, float angle, int color, float alpha) {
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0.0f);
		graphics.pose().mulPose(Axis.ZP.rotation(angle));
		tint(graphics, color, alpha);
		draw(graphics, sprite(name), 0.0f, 0.0f, Math.round(size), Math.round(size));
		graphics.pose().popPose();
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		graphics.fillGradient(0, 0, width, height, 0xFA0D1218, 0xFA2A1B18);
		RenderSystem.enableBlend();
		float strength = strength();
		float radius = radius(width, height);
		Vec2 middle = middle(width, height);
		glow(graphics, middle.x, middle.y, 5.6f * radius, GOLD, 0.16f + 0.16f * strength);
		// The works behind the dial. Gears that touch turn against each other, the small ones faster.
		int far = 0x4A3A34;
		int near = 0x8A6238;
		turned(graphics, "gear", middle.x - 2.30f * radius, middle.y + 0.62f * radius, 2.3f * radius, run, far, 1.0f);
		turned(graphics, "cog", middle.x - 1.28f * radius, middle.y - 0.78f * radius, 1.25f * radius, -1.9f * run, far, 1.0f);
		turned(graphics, "gear", middle.x + 2.30f * radius, middle.y - 0.50f * radius, 2.3f * radius, -run, far, 1.0f);
		turned(graphics, "cog", middle.x + 1.36f * radius, middle.y + 0.88f * radius, 1.25f * radius, 1.9f * run, far, 1.0f);
		turned(graphics, "cog", middle.x - 1.85f * radius, middle.y - 0.62f * radius, 0.95f * radius, 2.6f * run, near, 1.0f);
		turned(graphics, "cog", middle.x + 1.95f * radius, middle.y + 0.75f * radius, 0.95f * radius, -2.6f * run, near, 1.0f);
		float size = 2.62f * radius;
		glow(graphics, middle.x, middle.y, 1.35f * size, 0x000000, 0.75f);
		draw(graphics, sprite("dial"), middle.x, middle.y, Math.round(size), Math.round(size));
		for (int i = 0; i < DUST; i++) {
			float x = Mth.positiveModulo(WaterBlobs.random(i, 71) + 0.012f * time * (WaterBlobs.random(i, 72) - 0.3f), 1.0f);
			float y = Mth.positiveModulo(WaterBlobs.random(i, 73) - 0.010f * time * (0.4f + WaterBlobs.random(i, 74)), 1.0f);
			puff(graphics, x * width, y * height, 3, i % 4 == 0 ? TEAL : LIGHT, (0.25f + 0.25f * Mth.sin(1.3f * time + i)) * (0.5f + 0.5f * strength));
		}
	}

	/** An empty groove. */
	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		trace(graphics, path, 0.0f, end, 7.0f, 0x0C090E, 1.0f);
		trace(graphics, path, 0.0f, end, 4.6f, 0x4B4144, 1.0f);
		trace(graphics, path, 0.0f, end, 2.4f, 0x2A2328, 1.0f);
	}

	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		trace(graphics, path, 0.0f, end, 2.4f, BRONZE, 1.0f);
		// One tick after the other.
		float at = Math.min(end, path.length() * Mth.positiveModulo(Mth.floor(time * 5.0f), 12) / 11.0f);
		trace(graphics, path, Math.max(0.0f, at - 10.0f), at, 2.6f, LIGHT, 0.95f);
	}

	/** A golden chain that runs from gear to gear. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		trace(graphics, path, 0.0f, end, 15.0f, GOLD, 0.16f);
		trace(graphics, path, 0.0f, end, 7.6f, DARK, 1.0f);
		trace(graphics, path, 0.0f, end, 5.4f, 0xA96C2A, 1.0f);
		trace(graphics, path, 0.0f, end, 3.4f, GOLD, 1.0f);
		for (float at = Mth.positiveModulo(time * 11.0f, 7.0f); at < end; at += 7.0f) {
			trace(graphics, path, Math.max(0.0f, at - 1.5f), Math.min(end, at + 1.5f), 3.4f, LIGHT, 1.0f);
			trace(graphics, path, Math.min(end, at + 2.6f), Math.min(end, at + 4.4f), 3.4f, 0x6E421C, 1.0f);
		}
	}

	/** The thin hand jumps from second to second, but only once somebody has set it going. */
	@Override
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
		float radius = radius(width, height);
		Vec2 middle = middle(width, height);
		boolean runs = Skill.of(Element.TIME).stream().anyMatch(data::has);
		float since = Mth.positiveModulo(time, 1.0f);
		float jump = Math.min(1.0f, since * 9.0f) + 0.35f * Mth.sin(since * 34.0f) * (float) Math.exp(-7.0f * since);
		float seconds = runs ? Mth.floor(time) - 1.0f + jump + 37.0f : 37.0f + 0.25f * Mth.sin(since * 34.0f) * (float) Math.exp(-6.0f * since);
		float angle = seconds * Mth.TWO_PI / 60.0f;
		float x = Mth.sin(angle);
		float y = -Mth.cos(angle);
		line(graphics, middle.x - 0.22f * radius * x, middle.y - 0.22f * radius * y, middle.x + 1.13f * radius * x, middle.y + 1.13f * radius * y, 3.4f, DARK, 0.9f);
		line(graphics, middle.x - 0.22f * radius * x, middle.y - 0.22f * radius * y, middle.x + 1.12f * radius * x, middle.y + 1.12f * radius * y, 1.6f, TEAL, 1.0f);
		for (Skill skill : Skill.of(Element.TIME)) {
			if (data.has(skill)) {
				Vec2 center = center(skill, width, height);
				glow(graphics, center.x, center.y, 2.3f * size(skill), GOLD, 0.45f + 0.15f * (float) Math.exp(-5.0f * since));
			}
		}
	}

	/** The gear drops into its place and turns while it does. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		if (full >= 1.0f) {
			BendingHud.centered(graphics, sprite, size);
			return;
		}
		float share = BendingHud.easeOut(full);
		graphics.pose().pushPose();
		graphics.pose().mulPose(Axis.ZP.rotation(-3.0f * (1.0f - share)));
		graphics.pose().scale(1.9f - 0.9f * share, 1.9f - 0.9f * share, 1.0f);
		graphics.setColor(1.0f, 1.0f, 1.0f, share);
		BendingHud.centered(graphics, sprite, size);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		graphics.pose().popPose();
	}

	/** Gears that touch have to turn against each other. */
	@Override
	ResourceLocation fillingSprite(Skill skill, String big) {
		return sprite((skill.tier() % 2 == 0 ? "node_full" : "node_back") + big);
	}

	@Override
	Vec2 drift(Skill skill) {
		return Vec2.ZERO;
	}

	/** A ruler of gold with a mark for every step. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		BendingHud.fill(graphics, left, top, left + length, top + 7, palette.barDeep());
		BendingHud.fill(graphics, left, top + 1, left + length, top + 5, palette.bar());
		BendingHud.fill(graphics, left, top + 1, left + length, top + 2, palette.barLight());
		for (int x = 4; x < length; x += 5) {
			BendingHud.fill(graphics, left + x, top + (x % 25 == 4 ? 2 : 4), left + x + 1, top + 7, 0xFF4A2C16);
		}
		int shine = Math.round(Mth.positiveModulo(time * 45.0f, 220.0f));
		if (shine < length) {
			BendingHud.fill(graphics, left + shine, top, left + Math.min(length, shine + 3), top + 7, 0xFFFFFFFF);
		}
		RenderSystem.enableBlend();
	}

	@Override
	void burst(Vec2 center) {
		bursts.add(new Burst(center));
	}

	@Override
	void advance(float seconds) {
		super.advance(seconds);
		run += seconds * (0.02f + 0.16f * strength());
		// Every new gear gives the works a push.
		bursts.forEach(burst -> {
			burst.age += seconds;
			run += seconds * 1.4f * Math.max(0.0f, 1.0f - burst.age / BURST_SECONDS);
		});
		bursts.removeIf(burst -> burst.age >= BURST_SECONDS);
	}

	/** The twelve marks of a clock fly apart. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float over = burst.age / BURST_SECONDS;
			float far = 16.0f + 46.0f * BendingHud.easeOut(over);
			glow(graphics, burst.center.x, burst.center.y, 3.2f * far, GOLD, 0.8f * (1.0f - over));
			for (int i = 0; i < 12; i++) {
				float angle = Mth.TWO_PI * i / 12.0f + 0.9f * BendingHud.easeOut(over);
				float x = Mth.sin(angle);
				float y = -Mth.cos(angle);
				float length = i % 3 == 0 ? 11.0f : 6.0f;
				line(graphics, burst.center.x + far * x, burst.center.y + far * y, burst.center.x + (far + length) * x, burst.center.y + (far + length) * y,
						i % 3 == 0 ? 3.0f : 2.0f, i % 3 == 0 ? LIGHT : GOLD, 1.0f - over);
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
