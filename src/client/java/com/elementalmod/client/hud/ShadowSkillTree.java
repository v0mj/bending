package com.elementalmod.client.hud;

import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Skill;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * A black sun in a violet night. Three arms of shadow hang down from it, and the skills on them are eyes. They are shut until
 * their skill is learned, and then look at the mouse. Far more of them watch from the dark, and hands reach up from below.
 */
final class ShadowSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 20;
	private static final int WATCHERS = 26;
	private static final int BLACK = 0x07040E;
	private static final int BED = 0x2C2146;
	private static final int DUSK = 0x3D2470;
	private static final int VIOLET = 0x8A3BFF;
	private static final int PALE = 0xD9B8FF;
	private static final float BURST_SECONDS = 0.8f;

	private final List<Burst> bursts = new ArrayList<>();

	ShadowSkillTree() {
		super("skill/shadow_", new Palette(0xFFF6EEFF, 0xFFC79BFF, 0xFF9C8FB8, 0xFFDCD0EE, 0xFF0A0616, 0xFF2E1A56, 0xFF140B28,
				0xFF1A1030, 0xFF45208A, 0xFF8A3BFF, 0xFFE4CCFF, 0xC8B4E8, 0x6A5E88), ModSounds.SKILL_LEARN_SHADOW);
	}

	/** A place on one of the arms, from 0 in the sun to LAST_TIER near their tips. They swing like something under water. */
	private static Vec2 onArm(int branch, float tier, int width, int height) {
		float share = tier / Skill.LAST_TIER;
		float reach = Math.min(width * 0.36f, 250.0f);
		float wave = Math.min(1.0f, 2.0f * share) * 0.075f * reach;
		float side = branch - 1.0f;
		float x = branch == 1 ? 1.5f * wave * Mth.sin(share * 9.0f)
				: side * (reach * (float) Math.pow(share, 0.62) + 1.6f * wave * Mth.sin(share * 9.5f - 1.4f));
		return new Vec2(width / 2.0f + x, height * (0.19f + 0.66f * (branch == 1 ? share : (float) Math.pow(share, 1.18))));
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onArm(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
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
	boolean isNamedBelow(Skill.Branch branch) {
		return true;
	}

	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(Element.SHADOW);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	private static Vec2 mouse() {
		Minecraft client = Minecraft.getInstance();
		return new Vec2((float) (client.mouseHandler.xpos() * client.getWindow().getGuiScaledWidth() / client.getWindow().getScreenWidth()),
				(float) (client.mouseHandler.ypos() * client.getWindow().getGuiScaledHeight() / client.getWindow().getScreenHeight()));
	}

	/** A few pixels from a place toward the mouse. */
	private static Vec2 toward(float x, float y, float most) {
		Vec2 mouse = mouse();
		float length = Mth.sqrt(Mth.square(mouse.x - x) + Mth.square(mouse.y - y));
		float share = most * Math.min(1.0f, length / 60.0f) / Math.max(1.0f, length);
		return new Vec2((mouse.x - x) * share, (mouse.y - y) * share);
	}

	private void glow(GuiGraphics graphics, float x, float y, float size, int color, float alpha) {
		tint(graphics, color, alpha);
		draw(graphics, sprite("glow"), x, y, Math.round(size), Math.round(size));
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	/** Thick at the sun, and thinner further down. */
	private void arm(GuiGraphics graphics, Path path, Skill skill, float start, float end, float wide, int color, float alpha) {
		for (float at = start; at < end; at += 2.2f) {
			Vec2 place = path.at(at);
			float tier = skill.tier() - 1 + at / path.length();
			float size = wide * (1.25f - 0.11f * tier) + 1.2f * Mth.sin(0.21f * at + 1.7f * time + skill.ordinal());
			tint(graphics, color, alpha);
			draw(graphics, sprite("puff_15"), place.x, place.y, Math.round(size), Math.round(size));
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		graphics.blitSprite(sprite("night"), 0, 0, width, height);
		RenderSystem.enableBlend();
		float strength = strength();
		Vec2 sun = onArm(1, 0.0f, width, height);
		float size = height * 0.40f;
		float breath = 1.0f + 0.03f * Mth.sin(time * 1.3f);
		glow(graphics, sun.x, sun.y, 3.4f * size * breath, VIOLET, 0.16f + 0.24f * strength);
		for (int layer = 0; layer < 2; layer++) {
			graphics.pose().pushPose();
			graphics.pose().translate(sun.x, sun.y, 0.0f);
			graphics.pose().mulPose(Axis.ZP.rotation(time * (layer == 0 ? 0.05f : -0.035f)));
			tint(graphics, layer == 0 ? VIOLET : PALE, (layer == 0 ? 0.5f : 0.35f) + 0.4f * strength);
			draw(graphics, sprite("corona"), 0.0f, 0.0f, Math.round(size * (1.65f - 0.2f * layer) * breath), Math.round(size * (1.65f - 0.2f * layer) * breath));
			graphics.pose().popPose();
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		draw(graphics, sprite("sun"), sun.x, sun.y, Math.round(size * 0.86f), Math.round(size * 0.86f));
		watchers(graphics, width, height, strength);
	}

	/** Pairs of eyes that open somewhere, look at the mouse, and shut again. The more is learned, the more there are. */
	private void watchers(GuiGraphics graphics, int width, int height, float strength) {
		int count = 6 + Math.round((WATCHERS - 6) * strength);
		for (int i = 0; i < count; i++) {
			float own = time / (4.0f + 4.0f * WaterBlobs.random(i, 61)) + WaterBlobs.random(i, 62);
			int seed = i + 97 * Mth.floor(own);
			float open = Mth.clamp(2.6f * Mth.sin((own - Mth.floor(own)) * Mth.PI) - 0.9f, 0.0f, 1.0f);
			float x = WaterBlobs.random(seed, 63) * width;
			float y = height * (0.12f + 0.74f * WaterBlobs.random(seed, 64));
			if (open == 0.0f || Math.abs(x - width / 2.0f) < height * 0.24f && y < height * 0.42f) {
				continue;
			}
			float size = 5.0f + 5.0f * WaterBlobs.random(seed, 65);
			Vec2 look = toward(x, y, 1.4f);
			for (int hand = -1; hand <= 1; hand += 2) {
				float at = x + hand * size * 0.95f;
				glow(graphics, at, y, 3.0f * size, VIOLET, 0.35f * open);
				tint(graphics, PALE, 0.85f);
				graphics.pose().pushPose();
				graphics.pose().translate(at + look.x, y + look.y, 0.0f);
				graphics.pose().scale(hand * size / 16.0f, size / 16.0f * open, 1.0f);
				RenderSystem.disableCull();
				graphics.blitSprite(sprite("watcher"), -8, -8, 16, 16);
				graphics.flush();
				RenderSystem.enableCull();
				graphics.pose().popPose();
			}
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		RenderSystem.enableBlend();
	}

	/** Only a trace in the dark. */
	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		for (float at = 0.0f; at < end; at += 2.6f) {
			Vec2 place = path.at(at);
			puff(graphics, place.x, place.y, 5, BED, 0.55f);
		}
	}

	/** Shadow feels its way down again and again. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		float reach = path.length() * (0.55f + 0.4f * Mth.sin(time * 1.6f + skill.ordinal()));
		arm(graphics, path, skill, 0.0f, Math.min(end, reach), 8.0f, VIOLET, 0.35f);
		arm(graphics, path, skill, 0.0f, Math.min(end, reach), 5.0f, BLACK, 1.0f);
	}

	/** A whole arm of shadow with a glowing edge, and light that runs down in it like a pulse. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		arm(graphics, path, skill, 0.0f, end, 17.0f, DUSK, 0.30f);
		arm(graphics, path, skill, 0.0f, end, 13.0f, VIOLET, 0.55f);
		arm(graphics, path, skill, 0.0f, end, 10.0f, BLACK, 1.0f);
		float pulse = (Mth.positiveModulo(time * 0.9f, Skill.LAST_TIER + 1.5f) - (skill.tier() - 1)) * path.length();
		for (int i = 0; i < 10; i++) {
			float at = pulse - 2.4f * i;
			if (at > 0.0f && at < end) {
				Vec2 place = path.at(at);
				puff(graphics, place.x, place.y, i < 3 ? 5 : 3, i < 3 ? PALE : VIOLET, 0.9f - 0.08f * i);
			}
		}
	}

	/** Smoke that rises from every open eye. */
	@Override
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
		for (Skill skill : Skill.of(Element.SHADOW)) {
			if (!data.has(skill)) {
				continue;
			}
			Vec2 center = center(skill, width, height);
			int size = size(skill);
			glow(graphics, center.x, center.y, 2.5f * size, VIOLET, 0.40f + 0.10f * Mth.sin(2.0f * time + skill.ordinal()));
			for (int i = 0; i < 9; i++) {
				float life = Mth.positiveModulo(time * 0.35f + i / 9.0f + 0.13f * skill.ordinal(), 1.0f);
				float side = WaterBlobs.random(i + 31 * skill.ordinal(), 66) - 0.5f;
				tint(graphics, i % 3 == 0 ? VIOLET : BLACK, (i % 3 == 0 ? 0.35f : 0.8f) * Math.min(1.0f, 5.0f * life) * (1.0f - life));
				int puff = Math.round(size * (0.75f - 0.4f * life));
				draw(graphics, sprite("puff_15"), center.x + side * size * 0.9f + 3.0f * Mth.sin(5.0f * life + i), center.y - size * (0.1f + 0.85f * life), puff, puff);
			}
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	/** An eye opens. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		if (full >= 1.0f) {
			BendingHud.centered(graphics, sprite, size);
			return;
		}
		graphics.pose().pushPose();
		graphics.pose().scale(1.0f, Math.max(0.02f, BendingHud.easeOut(full)), 1.0f);
		BendingHud.centered(graphics, sprite, size);
		graphics.pose().popPose();
	}

	/** Every open eye follows the mouse. */
	@Override
	Vec2 drift(Skill skill) {
		Minecraft client = Minecraft.getInstance();
		Vec2 center = center(skill, client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
		return toward(center.x, center.y, 2.0f);
	}

	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		BendingHud.fill(graphics, left, top, left + length, top + 7, palette.barDeep());
		BendingHud.fill(graphics, left, top + 1, left + length, top + 5, palette.bar());
		for (int x = 0; x < length; x++) {
			int high = 2 + Math.round(1.6f * Mth.sin(0.35f * x - 3.0f * time) + 1.2f * Mth.sin(0.13f * x + 2.0f * time));
			BendingHud.fill(graphics, left + x, top + 7 - Math.max(1, high), left + x + 1, top + 7, 0xFF000000 | BLACK);
		}
		if (length > 0) {
			BendingHud.fill(graphics, left + length - 1, top, left + length, top + 7, palette.barLight());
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
		bursts.forEach(burst -> burst.age += seconds);
		bursts.removeIf(burst -> burst.age >= BURST_SECONDS);
	}

	/** Shadow bursts out to all sides, with light behind it. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			float over = burst.age / BURST_SECONDS;
			float far = 12.0f + 58.0f * BendingHud.easeOut(over);
			glow(graphics, burst.center.x, burst.center.y, 3.0f * far, VIOLET, 0.8f * (1.0f - over));
			for (int i = 0; i < 34; i++) {
				float angle = Mth.TWO_PI * (i + 0.5f * WaterBlobs.random(i, 67)) / 34.0f;
				float reach = far * (0.65f + 0.5f * WaterBlobs.random(i, 68));
				tint(graphics, i % 3 == 0 ? PALE : BLACK, 1.0f - over);
				int size = Math.round((i % 3 == 0 ? 4.0f : 15.0f) * (1.0f - 0.6f * over));
				draw(graphics, sprite("puff_15"), burst.center.x + reach * Mth.cos(angle), burst.center.y + reach * Mth.sin(angle), size, size);
			}
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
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
