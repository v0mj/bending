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
 * A forge at night. A ladle pours molten metal into three channels that run to the right, from one mold to the next. A skill
 * that is learned is cast in its mold, and a hammer finishes it.
 */
final class MetalSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 18;
	private static final int BRICKS_WIDTH = 128;
	private static final int BRICKS_HEIGHT = 80;
	private static final int COALS_WIDTH = 128;
	private static final int COALS_HEIGHT = 26;
	private static final int CRUCIBLE_SIZE = 64;
	/** Where the lip of the ladle is, seen from its middle. */
	private static final Vec2 LIP = new Vec2(25.0f, -5.0f);
	private static final int HAMMER_SIZE = 48;

	/** Molten metal, from its cool edge to its hot middle. */
	private static final int[] HEAT = {0x86200F, 0xF8701A, 0xFFA434, 0xFFD870, 0xFFFADE};
	private static final int STEEL = 0x7A8AA2;
	private static final int SHADE = 0x120C10;
	private static final float BURST_SECONDS = 0.8f;
	/** When the hammer meets the metal. */
	private static final float STRIKE_SECONDS = 0.16f;

	private final List<Burst> bursts = new ArrayList<>();
	private final List<Spark> sparks = new ArrayList<>();
	private float nextSpark;
	/** Known since the last frame, for the sparks that rise from the coals. */
	private int width = 480;
	private int height = 270;

	MetalSkillTree() {
		super("skill/metal_", new Palette(0xFFFFF3E2, 0xFFFFB45A, 0xFFB9A79C, 0xFFE8DACC, 0xFF120C10, 0xFF43302E, 0xFF211618,
				0xFF2A1B1B, 0xFF9C2E12, 0xFFF08226, 0xFFFFE09A, 0xE6D0BC, 0x8C7F7C), ModSounds.SKILL_LEARN_METAL);
	}

	/** A place in one of the channels, from 0 at the ladle to LAST_TIER at the far end. They run a little downhill. */
	private static Vec2 inChannel(int branch, float tier, int width, int height) {
		float reach = Math.min(width - 116.0f, 700.0f);
		float left = (width - reach) / 2.0f - 4.0f;
		float share = tier / Skill.LAST_TIER;
		boolean named = height >= 300;
		float top = Math.max(named ? 100.0f : 76.0f, height * (named ? 0.31f : 0.33f));
		float bottom = height - (named ? 74.0f : 48.0f);
		float middle = (top + bottom) / 2.0f;
		// The outer ones leave the middle at once, and then they run beside it.
		float apart = (float) (1.0 - Math.pow(1.0 - Math.min(1.0f, tier), 2.4));
		float row = Mth.lerp(apart, middle, branch == 0 ? top : branch == 1 ? middle : bottom);
		return new Vec2(left + reach * share, row + 5.0f * (share - 0.5f) + 3.0f * Mth.sin(tier * 2.6f + branch * 2.0f) * apart);
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return inChannel(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = inChannel(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(SubBending.METAL);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	/** A straight bar between two places. */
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

	/** Follows a path between two distances. */
	private static void trace(GuiGraphics graphics, Path path, float start, float end, float down, float width, int color, float alpha) {
		int steps = Math.max(1, Mth.ceil((end - start) / 5.0f));
		Vec2 last = path.at(start);
		for (int step = 1; step <= steps && end > start; step++) {
			Vec2 next = path.at(Mth.lerp(step / (float) steps, start, end));
			line(graphics, last.x, last.y + down, next.x, next.y + down, width, color, alpha);
			last = next;
		}
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		this.width = width;
		this.height = height;
		float strength = strength();
		for (int y = 0; y < height; y += BRICKS_HEIGHT) {
			for (int x = 0; x < width; x += BRICKS_WIDTH) {
				graphics.blitSprite(sprite("bricks"), x, y, BRICKS_WIDTH, BRICKS_HEIGHT);
			}
		}
		// Soot above, and the light of the coals below.
		graphics.fillGradient(0, 0, width, height * 3 / 5, 0xD0080508, 0x30080508);
		float flicker = 0.9f + 0.1f * Mth.sin(time * 7.0f) * Mth.sin(time * 4.3f);
		int glow = Math.round(255 * (0.34f + 0.2f * strength) * flicker);
		graphics.fillGradient(0, height * 2 / 5, width, height, 0x00FF5A14, glow << 24 | 0xFF5A14);
		RenderSystem.enableBlend();
		drawChains(graphics, width, height);
		// The ladle lights up the wall behind it.
		Vec2 ladle = ladle(width, height);
		for (int ring = 0; ring < 3; ring++) {
			glow(graphics, ladle.x + 8.0f, ladle.y - 4.0f, 250.0f - 70.0f * ring, 0xFF6A1C, 0.07f * flicker);
		}
		for (int x = 0; x < width; x += COALS_WIDTH) {
			graphics.blitSprite(sprite("coals"), x, height - COALS_HEIGHT, COALS_WIDTH, COALS_HEIGHT);
		}
		// Iron bars before the coals.
		for (int x = 6; x < width; x += 18) {
			graphics.fill(x, height - 21, x + 4, height, 0xFF000000 | SHADE);
			graphics.fill(x + 1, height - 21, x + 2, height, 0xFF4A3A3C);
		}
		graphics.fill(0, height - 25, width, height - 19, 0xFF000000 | SHADE);
		graphics.fill(0, height - 24, width, height - 22, 0xFF6A5048);
		RenderSystem.enableBlend();
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	private void glow(GuiGraphics graphics, float x, float y, float size, int color, float alpha) {
		tint(graphics, color, alpha);
		draw(graphics, sprite("puff_61"), x, y, Math.round(size), Math.round(size));
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	/** Chains hang from above and swing a little. Some of them carry a hammer. */
	private void drawChains(GuiGraphics graphics, int width, int height) {
		int count = Math.max(4, width / 74);
		for (int i = 0; i < count; i++) {
			float x = (i + 0.2f + 0.6f * WaterBlobs.random(i, 41)) * width / count;
			// Not behind the texts at the top.
			if (x < 160.0f || x > width - 100.0f) {
				continue;
			}
			boolean carries = i % 2 == 0;
			// All of it ends above the first channel.
			float tall = Math.min(height * (0.07f + 0.13f * WaterBlobs.random(i, 42)), inChannel(0, 3.0f, width, height).y - (carries ? 72.0f : 30.0f));
			float swing = 0.035f * Mth.sin(time * (0.7f + 0.4f * WaterBlobs.random(i, 43)) + i);
			int links = Mth.ceil(tall / 7.0f);
			for (int link = 0; link < links; link++) {
				float y = link * 7.0f;
				float at = x + swing * y;
				if (link % 2 == 0) {
					line(graphics, at, y, at, y + 8.0f, 4.0f, SHADE, 1.0f);
					line(graphics, at, y + 1.0f, at, y + 7.0f, 2.0f, 0x4E5464, 1.0f);
				} else {
					line(graphics, at, y, at, y + 8.0f, 2.4f, SHADE, 1.0f);
					line(graphics, at, y, at, y + 8.0f, 1.0f, 0x737C90, 1.0f);
				}
			}
			if (carries) {
				graphics.pose().pushPose();
				graphics.pose().translate(x + swing * links * 7.0f, links * 7.0f, 0.0f);
				graphics.pose().mulPose(Axis.ZP.rotationDegrees(-90.0f - 57.0f * swing));
				tint(graphics, 0x8C8088, 1.0f);
				draw(graphics, sprite("hammer"), -21.0f, 0.0f, HAMMER_SIZE, HAMMER_SIZE);
				graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
				graphics.pose().popPose();
			}
		}
	}

	/** The middle of the ladle. Its lip is right above the first mold. */
	private static Vec2 ladle(int width, int height) {
		Vec2 root = inChannel(1, 0.0f, width, height);
		return new Vec2(root.x - LIP.x - 2.0f, root.y - (height >= 300 ? 62.0f : 48.0f) - LIP.y);
	}

	/** An empty channel in the sand. */
	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		trace(graphics, path, 0.0f, end, 0.0f, 13.0f, SHADE, 1.0f);
		trace(graphics, path, 0.0f, end, 0.0f, 11.0f, 0x57443F, 1.0f);
		trace(graphics, path, 0.0f, end, -4.6f, 1.2f, 0x7C6458, 1.0f);
		trace(graphics, path, 0.0f, end, 0.0f, 6.4f, SHADE, 1.0f);
		trace(graphics, path, 0.0f, end, 1.0f, 4.0f, 0x211618, 1.0f);
	}

	/** Its walls are warm already, and drops run ahead. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float warm = 0.45f + 0.2f * Mth.sin(time * 3.0f + skill.ordinal());
		trace(graphics, path, 0.0f, end, 0.0f, 5.0f, HEAT[0], warm);
		for (int i = 0; i < 2; i++) {
			float head = Mth.positiveModulo(time * 40.0f + i * path.length() * 0.6f + skill.ordinal() * 13.0f, path.length() + 24.0f);
			trace(graphics, path, Math.max(0.0f, head - 11.0f), Math.min(end, head), 0.0f, 2.6f, HEAT[1], 1.0f);
			trace(graphics, path, Math.max(0.0f, head - 5.0f), Math.min(end, head), 0.0f, 2.6f, HEAT[3], 1.0f);
		}
	}

	/** Full of molten metal. Its skin breaks up into lighter and darker pieces that drift along. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		trace(graphics, path, 0.0f, end, 0.0f, 19.0f, HEAT[1], 0.1f + 0.03f * Mth.sin(time * 5.0f + skill.ordinal()));
		trace(graphics, path, 0.0f, end, 0.0f, 7.4f, HEAT[1], 1.0f);
		trace(graphics, path, 0.0f, end, 0.0f, 4.6f, HEAT[2], 1.0f);
		trace(graphics, path, 0.0f, end, -0.4f, 2.0f, HEAT[3], 1.0f);
		for (int i = 0; i < 7; i++) {
			float seed = WaterBlobs.random(skill.ordinal() * 9 + i, 44);
			float at = Mth.positiveModulo(time * (24.0f + 18.0f * seed) + seed * 300.0f, path.length() + 12.0f);
			float side = 3.8f * WaterBlobs.random(skill.ordinal() * 9 + i, 45) - 1.9f;
			boolean hot = i % 3 != 0;
			trace(graphics, path, Math.max(0.0f, at - (hot ? 9.0f : 6.0f)), Math.min(end, at), side, hot ? 1.4f : 1.2f, hot ? HEAT[4] : 0xD8480F, 1.0f);
		}
	}

	/** The ladle and what runs out of it. */
	@Override
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
		Vec2 root = inChannel(1, 0.0f, width, height);
		Vec2 ladle = ladle(width, height);
		boolean pours = data.has(Skill.COLD_IRON);
		float x = ladle.x + LIP.x;
		float y = ladle.y + LIP.y;
		if (pours) {
			float wide = 5.4f + 0.7f * Mth.sin(time * 9.0f);
			line(graphics, x, y, x + 1.0f, root.y, wide + 6.0f, HEAT[1], 0.16f);
			line(graphics, x, y, x + 1.0f, root.y, wide, HEAT[1], 1.0f);
			line(graphics, x, y, x + 1.0f, root.y, wide - 2.0f, HEAT[3], 1.0f);
			for (int i = 0; i < 4; i++) {
				float fall = Mth.positiveModulo(time * 1.9f + i / 4.0f, 1.0f);
				float top = Mth.lerp(fall, y, root.y - 8.0f);
				line(graphics, x + i % 3 - 0.5f, top, x + i % 3 - 0.5f, top + 7.0f, 1.2f, HEAT[4], 1.0f);
			}
		} else {
			// A drop now and then.
			float fall = Mth.positiveModulo(time * 0.6f, 1.0f);
			float top = Mth.lerp(fall * fall, y, root.y - 18.0f);
			line(graphics, x, top, x, top + 5.0f, 2.4f, HEAT[2], 1.0f - fall * 0.4f);
		}
		// It hangs on two chains.
		for (int side = -1; side <= 1; side += 2) {
			line(graphics, ladle.x - 2.0f + 13.0f * side, ladle.y - 9.0f + 5.0f * side, ladle.x - 2.0f, ladle.y - 44.0f, 2.6f, SHADE, 1.0f);
			line(graphics, ladle.x - 2.0f + 13.0f * side, ladle.y - 9.0f + 5.0f * side, ladle.x - 2.0f, ladle.y - 44.0f, 1.0f, STEEL, 1.0f);
		}
		draw(graphics, sprite("crucible"), ladle.x, ladle.y, CRUCIBLE_SIZE, CRUCIBLE_SIZE);
		for (Spark spark : sparks) {
			float left = 1.0f - spark.age / spark.life;
			puff(graphics, spark.x, spark.y, 3, left > 0.6f ? HEAT[3] : left > 0.3f ? HEAT[2] : HEAT[1], Math.min(1.0f, 2.0f * left));
		}
	}

	/** Molten metal spreads in the mold, and then it sets. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		if (full >= 1.0f) {
			BendingHud.centered(graphics, sprite, size);
			return;
		}
		float share = BendingHud.easeOut(Math.min(1.0f, full * 1.7f));
		graphics.pose().pushPose();
		graphics.pose().scale(share, share, 1.0f);
		BendingHud.centered(graphics, sprite("node_hot" + (size == LAST_NODE_SIZE ? "_big" : "")), size);
		graphics.pose().popPose();
	}

	@Override
	Vec2 drift(Skill skill) {
		return Vec2.ZERO;
	}

	/** A trough of molten metal. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		BendingHud.fill(graphics, left, top, left + length, top + 7, palette.barDeep());
		BendingHud.fill(graphics, left, top + 1, left + length, top + 6, palette.bar());
		BendingHud.fill(graphics, left, top + 2, left + length, top + 4, 0xFF000000 | HEAT[2]);
		for (int i = 0; i < 9; i++) {
			int at = Math.round(Mth.positiveModulo(time * 14.0f + 137.0f * WaterBlobs.random(i, 46), 140.0f)) - 8;
			int from = Math.max(0, at);
			int to = Math.min(length, at + 7);
			if (to > from) {
				int row = top + 1 + i % 4;
				BendingHud.fill(graphics, left + from, row, left + to, row + 1, i % 3 == 0 ? palette.barDeep() : palette.barLight());
			}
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
		for (Burst burst : bursts) {
			boolean struck = burst.age >= STRIKE_SECONDS;
			burst.age += seconds;
			if (!struck && burst.age >= STRIKE_SECONDS) {
				for (int i = 0; i < 46; i++) {
					double angle = -Math.PI * Math.random();
					float speed = 70.0f + 190.0f * (float) Math.random();
					sparks.add(new Spark(burst.center.x, burst.center.y, speed * (float) Math.cos(angle), speed * (float) Math.sin(angle), 330.0f, 0.5f + 0.6f * (float) Math.random()));
				}
			}
		}
		bursts.removeIf(burst -> burst.age >= BURST_SECONDS);
		sparks.removeIf(spark -> !spark.advance(seconds));
		nextSpark -= seconds;
		if (nextSpark < 0.0f) {
			nextSpark = 0.16f - 0.11f * strength();
			sparks.add(new Spark(width * (float) Math.random(), height - 18.0f, 14.0f * (float) (Math.random() - 0.5), -26.0f - 34.0f * (float) Math.random(), -6.0f, 1.6f + 2.0f * (float) Math.random()));
		}
	}

	/** The hammer comes down and jumps back, and a ring of heat runs outward. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float over = (burst.age - STRIKE_SECONDS) / (BURST_SECONDS - STRIKE_SECONDS);
			if (over > 0.0f) {
				float radius = 14.0f + 40.0f * BendingHud.easeOut(over);
				glow(graphics, burst.center.x, burst.center.y, 2.4f * radius, HEAT[2], 0.55f * (1.0f - over) * (1.0f - over));
				Vec2 last = null;
				for (int i = 0; i <= 6; i++) {
					float angle = Mth.PI / 6.0f + Mth.TWO_PI * i / 6.0f;
					Vec2 next = new Vec2(burst.center.x + radius * Mth.cos(angle), burst.center.y + radius * Mth.sin(angle));
					if (last != null) {
						line(graphics, last.x, last.y, next.x, next.y, 4.0f * (1.0f - over) + 0.5f, HEAT[1], 1.0f - over);
						line(graphics, last.x, last.y, next.x, next.y, 1.6f * (1.0f - over) + 0.4f, HEAT[4], 1.0f - over);
					}
					last = next;
				}
			}
			float swing = over <= 0.0f ? 1.0f - (float) Math.pow(burst.age / STRIKE_SECONDS, 2.0) : BendingHud.easeOut(Math.min(1.0f, over * 1.6f)) * 0.7f;
			graphics.pose().pushPose();
			graphics.pose().translate(burst.center.x + 41.0f, burst.center.y - 12.0f, 50.0f);
			graphics.pose().mulPose(Axis.ZP.rotationDegrees(82.0f * swing));
			graphics.setColor(1.0f, 1.0f, 1.0f, over > 0.5f ? 2.0f * (1.0f - over) : 1.0f);
			draw(graphics, sprite("hammer"), -28.0f, 0.0f, HAMMER_SIZE, HAMMER_SIZE);
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
			graphics.pose().popPose();
		}
	}

	private static final class Burst {
		private final Vec2 center;
		private float age;

		private Burst(Vec2 center) {
			this.center = center;
		}
	}

	private static final class Spark {
		private float x;
		private float y;
		private final float speedX;
		private float speedY;
		private final float weight;
		private final float life;
		private float age;

		private Spark(float x, float y, float speedX, float speedY, float weight, float life) {
			this.x = x;
			this.y = y;
			this.speedX = speedX;
			this.speedY = speedY;
			this.weight = weight;
			this.life = life;
		}

		private boolean advance(float seconds) {
			speedY += weight * seconds;
			x += speedX * seconds;
			y += speedY * seconds;
			age += seconds;
			return age < life;
		}
	}
}
