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
 * A volcano in the sea at night. Its crater is the root, and three rivers of lava run down its sides from one stone to the
 * next. A stone cracks open when its skill is learned, and the more of them do, the wilder the volcano erupts.
 */
final class LavaSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 18;

	/** Lava, from its edge to where it is hottest. */
	private static final int[] HEAT = {0x7A1C16, 0xDE4A10, 0xFF7E1C, 0xFFBE48, 0xFFF4B0};
	private static final int CRUST = 0x140A12;
	private static final int SMOKE = 0x3A3040;
	private static final float BURST_SECONDS = 0.9f;
	private static final float GRAVITY = 190.0f;

	private final List<Burst> bursts = new ArrayList<>();
	private final List<Drop> drops = new ArrayList<>();
	private float nextDrop;
	/** Known since the last frame, for the drops out of the crater. */
	private int width = 480;
	private int height = 270;

	LavaSkillTree() {
		super("skill/lava_", new Palette(0xFFFFF1DC, 0xFFFF9A3C, 0xFFB3A3AE, 0xFFE9DCD8, 0xFF120A14, 0xFF3C2632, 0xFF1C1220,
				0xFF2A1720, 0xFF7A1C16, 0xFFDE4A10, 0xFFFFD27A, 0xF0C8A4, 0x857888), ModSounds.SKILL_LEARN_LAVA);
	}

	/** A place in one of the rivers, from 0 in the crater to LAST_TIER by the sea. tools/draw_bending_hud.py draws the mountain to fit. */
	private static Vec2 inRiver(int branch, float tier, int width, int height) {
		float share = tier / Skill.LAST_TIER;
		if (branch == 1) {
			float bend = 0.05f * Math.min(1.0f, 1.3f * share) * Mth.sin(Mth.PI * (5.0f * share - 1.5f));
			return new Vec2(width * (0.5f - bend), height * (0.17f + 0.68f * share));
		}
		return new Vec2(width * (0.5f + (branch - 1) * 0.40f * (float) Math.pow(share, 0.95)), height * (0.17f + 0.68f * (float) Math.pow(share, 0.86)));
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return inRiver(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = inRiver(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	@Override
	boolean isNamedBelow(Skill.Branch branch) {
		return true;
	}

	/** How much of the tree is learned, 0 to 1. */
	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(SubBending.LAVA);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	/** A straight bar between two places. */
	private static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, float width, int color, float alpha) {
		int shade = Math.round(255 * Mth.clamp(alpha, 0.0f, 1.0f)) << 24 | color;
		float length = Mth.sqrt(Mth.square(x1 - x0) + Mth.square(y1 - y0));
		graphics.pose().pushPose();
		graphics.pose().translate(x0, y0, 0.0f);
		graphics.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(y1 - y0, x1 - x0)));
		graphics.pose().scale(length + 0.8f, width, 1.0f);
		graphics.pose().translate(0.0f, -0.5f, 0.0f);
		graphics.fill(0, 0, 1, 1, shade);
		graphics.pose().popPose();
		RenderSystem.enableBlend();
	}

	/** Follows a path between two distances, a little beside it. */
	private static void trace(GuiGraphics graphics, Path path, float start, float end, float beside, float width, int color, float alpha) {
		int steps = Math.max(1, Mth.ceil((end - start) / 5.0f));
		Vec2 last = beside(path, start, beside);
		for (int step = 1; step <= steps && end > start; step++) {
			Vec2 next = beside(path, Mth.lerp(step / (float) steps, start, end), beside);
			line(graphics, last.x, last.y, next.x, next.y, width, color, alpha);
			last = next;
		}
	}

	private static Vec2 beside(Path path, float distance, float beside) {
		Vec2 place = path.at(distance);
		if (beside == 0.0f) {
			return place;
		}
		Vec2 from = path.at(Math.max(0.0f, distance - 1.0f));
		Vec2 to = path.at(Math.min(path.length(), distance + 1.0f));
		float length = Math.max(0.01f, Mth.sqrt(Mth.square(to.x - from.x) + Mth.square(to.y - from.y)));
		return new Vec2(place.x - (to.y - from.y) / length * beside, place.y + (to.x - from.x) / length * beside);
	}

	private void glow(GuiGraphics graphics, float x, float y, float size, int color, float alpha) {
		tint(graphics, color, alpha);
		draw(graphics, sprite("puff_61"), x, y, Math.round(size), Math.round(size));
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		this.width = width;
		this.height = height;
		graphics.blitSprite(sprite("mountain"), 0, 0, width, height);
		RenderSystem.enableBlend();
		float strength = strength();
		Vec2 crater = inRiver(1, 0.0f, width, height);
		// The light of the crater on the sky, and smoke that drifts off to the right.
		float flicker = 0.9f + 0.1f * Mth.sin(time * 6.0f) * Mth.sin(time * 3.7f);
		for (int ring = 0; ring < 3; ring++) {
			glow(graphics, crater.x, crater.y - 6.0f, (110.0f - 28.0f * ring) * (1.0f + strength) * height / 300.0f, 0xFF5A18, (0.05f + 0.10f * strength) * flicker);
		}
		int puffs = 14 + Math.round(20 * strength);
		for (int i = 0; i < puffs; i++) {
			float life = Mth.positiveModulo(time * 0.045f + i / (float) puffs, 1.0f);
			float wobble = WaterBlobs.random(i, 51) - 0.5f;
			float x = crater.x + (0.32f * life * life + 0.05f * wobble * life) * width;
			float y = crater.y - 10.0f - (0.19f * (float) Math.pow(life, 0.6) + 0.05f * wobble * life) * height;
			tint(graphics, life < 0.12f && strength > 0.0f ? 0x8A4030 : SMOKE, 0.34f * Math.min(1.0f, 8.0f * life) * (1.0f - life));
			int size = Math.round((14.0f + 60.0f * life) * (0.7f + 0.5f * strength));
			draw(graphics, sprite("puff_35"), x, y, size, size);
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	/** A dry bed in the rock. */
	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		trace(graphics, path, 0.0f, end, 0.0f, 10.0f, CRUST, 1.0f);
		trace(graphics, path, 0.0f, end, 0.0f, 7.4f, 0x33222E, 1.0f);
		trace(graphics, path, 0.0f, end, 0.0f, 4.0f, 0x1F131E, 1.0f);
	}

	/** Its bottom glows, and a first tongue of lava runs down again and again. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float warm = 0.55f + 0.25f * Mth.sin(time * 2.6f + skill.ordinal());
		trace(graphics, path, 0.0f, end, 0.0f, 3.6f, HEAT[0], warm);
		float head = Mth.positiveModulo(time * 26.0f + skill.ordinal() * 17.0f, path.length() + 30.0f);
		trace(graphics, path, Math.max(0.0f, head - 26.0f), Math.min(end, head), 0.0f, 3.4f, HEAT[1], 1.0f);
		trace(graphics, path, Math.max(0.0f, head - 13.0f), Math.min(end, head), 0.0f, 2.0f, HEAT[3], 1.0f);
	}

	/** Full of lava. Black plates swim down on it. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		int seed = skill.ordinal() * 9;
		trace(graphics, path, 0.0f, end, 0.0f, 22.0f, HEAT[1], 0.11f + 0.03f * Mth.sin(time * 4.0f + skill.ordinal()));
		trace(graphics, path, 0.0f, end, 0.0f, 9.0f, HEAT[1], 1.0f);
		trace(graphics, path, 0.0f, end, 0.0f, 6.0f, HEAT[2], 1.0f);
		trace(graphics, path, 0.0f, end, 0.0f, 2.6f, HEAT[3], 1.0f);
		for (int i = 0; i < 9; i++) {
			float own = WaterBlobs.random(seed + i, 52);
			boolean hot = i % 3 == 0;
			float length = hot ? 10.0f : 3.0f + 4.0f * own;
			float at = Mth.positiveModulo(time * (13.0f + (hot ? 9.0f : 5.0f) * own) + own * 300.0f, path.length() + length);
			float side = hot ? 1.6f * (own - 0.5f) : (i % 2 == 0 ? 1.0f : -1.0f) * (1.6f + 1.8f * WaterBlobs.random(seed + i, 53));
			trace(graphics, path, Math.max(0.0f, at - length), Math.min(end, at), side, hot ? 1.4f : 2.4f, hot ? HEAT[4] : 0x3A1418, 1.0f);
		}
	}

	/** Steam where the rivers reach the sea, and whatever flies out of the crater. */
	@Override
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
		for (Skill skill : Skill.of(SubBending.LAVA)) {
			if (skill.tier() != Skill.LAST_TIER || !data.has(skill)) {
				continue;
			}
			Vec2 mouth = inRiver(skill.branch().place(), Skill.LAST_TIER, width, height);
			glow(graphics, mouth.x, height * 0.94f, 90.0f, HEAT[2], 0.3f);
			for (int i = 0; i < 9; i++) {
				float life = Mth.positiveModulo(time * 0.28f + i / 9.0f, 1.0f);
				float side = WaterBlobs.random(skill.ordinal() + i, 54) - 0.5f;
				tint(graphics, 0xE8DCE0, 0.42f * Math.min(1.0f, 6.0f * life) * (1.0f - life));
				int size = Math.round(8.0f + 22.0f * life);
				draw(graphics, sprite("puff_35"), mouth.x + side * (30.0f + 34.0f * life), height * 0.905f - 26.0f * life, size, size);
			}
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		}
		for (Drop drop : drops) {
			float left = 1.0f - drop.age / drop.life;
			int size = drop.size;
			puff(graphics, drop.x - drop.speedX * 0.03f, drop.y - drop.speedY * 0.03f, size, HEAT[left > 0.5f ? 2 : 1], 0.6f * Math.min(1.0f, 2.0f * left));
			puff(graphics, drop.x, drop.y, size, HEAT[left > 0.75f ? 4 : left > 0.45f ? 3 : left > 0.2f ? 2 : 1], Math.min(1.0f, 3.0f * left));
		}
	}

	/** The stone opens from its middle. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		if (full >= 1.0f) {
			BendingHud.centered(graphics, sprite, size);
			return;
		}
		float share = BendingHud.easeOut(full);
		graphics.pose().pushPose();
		graphics.pose().scale(share, share, 1.0f);
		BendingHud.centered(graphics, sprite, size);
		graphics.pose().popPose();
	}

	@Override
	Vec2 drift(Skill skill) {
		return Vec2.ZERO;
	}

	/** A trough of lava with plates on it. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		BendingHud.fill(graphics, left, top, left + length, top + 7, palette.barDeep());
		BendingHud.fill(graphics, left, top + 1, left + length, top + 6, palette.bar());
		BendingHud.fill(graphics, left, top + 2, left + length, top + 5, 0xFF000000 | HEAT[2]);
		BendingHud.fill(graphics, left, top + 3, left + length, top + 4, palette.barLight());
		for (int i = 0; i < 8; i++) {
			int at = Math.round(Mth.positiveModulo(time * 9.0f + 137.0f * WaterBlobs.random(i, 55), 140.0f)) - 8;
			int from = Math.max(0, at);
			int to = Math.min(length, at + 3 + i % 3);
			if (to > from) {
				int row = top + (i % 2 == 0 ? 1 : 4);
				BendingHud.fill(graphics, left + from, row, left + to, row + 2, 0xFF3A1418);
			}
		}
		RenderSystem.enableBlend();
	}

	@Override
	void burst(Vec2 center) {
		bursts.add(new Burst(center));
		erupt(center.x, center.y, 40, 1.0f);
		// The mountain answers.
		Vec2 crater = inRiver(1, 0.0f, width, height);
		erupt(crater.x, crater.y - 8.0f, 26, 1.2f);
	}

	private void erupt(float x, float y, int count, float force) {
		for (int i = 0; i < count; i++) {
			double angle = -Math.PI / 2.0 + (Math.random() - 0.5) * 2.0;
			float speed = force * (50.0f + 120.0f * (float) Math.random());
			drops.add(new Drop(x, y, speed * (float) Math.cos(angle), speed * (float) Math.sin(angle), 0.7f + 0.8f * (float) Math.random(), Math.random() < 0.4 ? 5 : 3));
		}
	}

	@Override
	void advance(float seconds) {
		super.advance(seconds);
		bursts.forEach(burst -> burst.age += seconds);
		bursts.removeIf(burst -> burst.age >= BURST_SECONDS);
		drops.removeIf(drop -> !drop.advance(seconds));
		nextDrop -= seconds;
		float strength = strength();
		if (nextDrop < 0.0f && strength > 0.0f) {
			nextDrop = 0.22f - 0.17f * strength;
			Vec2 crater = inRiver(1, 0.0f, width, height);
			erupt(crater.x + 16.0f * (float) (Math.random() - 0.5), crater.y - 8.0f, 1 + Math.round(strength), 0.45f + 0.35f * strength);
		}
	}

	/** A flash, and a ring of heat that runs over the rock. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float over = burst.age / BURST_SECONDS;
			float radius = 14.0f + 44.0f * BendingHud.easeOut(over);
			glow(graphics, burst.center.x, burst.center.y, 2.6f * radius, HEAT[2], 0.6f * (1.0f - over) * (1.0f - over));
			for (int i = 0; i < 26; i++) {
				float angle = Mth.TWO_PI * i / 26.0f;
				float far = radius * (0.92f + 0.16f * WaterBlobs.random(i, 56));
				puff(graphics, burst.center.x + far * Mth.cos(angle), burst.center.y + far * Mth.sin(angle), over < 0.5f ? 5 : 3, HEAT[over < 0.3f ? 4 : over < 0.6f ? 3 : 2], 1.0f - over);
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

	/** A drop of lava in the air. */
	private static final class Drop {
		private float x;
		private float y;
		private final float speedX;
		private float speedY;
		private final float life;
		private final int size;
		private float age;

		private Drop(float x, float y, float speedX, float speedY, float life, int size) {
			this.x = x;
			this.y = y;
			this.speedX = speedX;
			this.speedY = speedY;
			this.life = life;
			this.size = size;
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
