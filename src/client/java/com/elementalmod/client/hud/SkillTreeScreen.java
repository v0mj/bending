package com.elementalmod.client.hud;

import com.elementalmod.ElementalMod;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Skill;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.bending.BendingMode;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.network.LearnSkillPayload;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The skill tree: bubbles under water, joined by streams that rise from the root. A stream pours into a
 * bubble when its skill is learned. Art comes from tools/draw_bending_hud.py.
 */
public final class SkillTreeScreen extends Screen {
	private static final ResourceLocation RISING_BUBBLE = ElementalMod.id("hud/bubble_empty");
	private static final int NODE_SIZE = 30;
	private static final int LAST_NODE_SIZE = 38;
	private static final int ICON_SIZE = 16;
	/** How far out a side branch is at each tier, as a share of its reach. */
	private static final float[] SIDE_CURVE = {0.0f, 0.6f, 0.92f, 1.0f, 0.86f};
	private static final float[] MIDDLE_SWAY = {0.0f, -5.0f, 6.0f, -4.0f, 0.0f};

	private static final int LINE_STEPS = 24;
	/** GUI pixels between two puffs of a stream, and how fast they flow per second. */
	private static final float SPACING = 2.2f;
	private static final float FLOW_SPEED = 15.0f;
	private static final int[] SHADES = {0x1864B2, 0x2692DC, 0x5CC4F5, 0x3478EB, 0x1E50C8, 0x46A4F0, 0x2692DC, 0xB0EAFF};
	private static final int BED = 0x16305E;

	private static final float POUR_SECONDS = 0.7f;
	private static final float SHAKE_SECONDS = 0.4f;
	private static final int TOOLTIP_WIDTH = 156;

	private final Map<Skill, Float> poured = new EnumMap<>(Skill.class);
	private final List<BendingHud.Droplet> droplets = new ArrayList<>();
	private final long opened = Util.getMillis();
	private long lastFrame = opened;
	private float time;
	@Nullable
	private Skill refused;
	private float sinceRefused;

	public SkillTreeScreen() {
		super(Component.translatable("screen.elementalmod.skill_tree"));
		ElementalModClient.bending().skills().forEach(skill -> poured.put(skill, 1.0f));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** The middle of a skill's bubble, in GUI pixels. */
	public Vec2 center(Skill skill) {
		float spacing = Mth.clamp((height - 100) / (float) Skill.LAST_TIER, 34.0f, 62.0f);
		float reach = Math.min(width * 0.3f, 150.0f);
		float x = width / 2.0f + switch (skill.branch()) {
			case FLOW -> -reach * SIDE_CURVE[skill.tier()];
			case SPRING -> MIDDLE_SWAY[skill.tier()];
			case RHYTHM -> reach * SIDE_CURVE[skill.tier()];
		};
		return new Vec2(x, height - 30 - spacing * skill.tier());
	}

	private static int size(Skill skill) {
		return skill.tier() == 0 || skill.tier() == Skill.LAST_TIER ? LAST_NODE_SIZE : NODE_SIZE;
	}

	@Nullable
	private Skill skillAt(double x, double y) {
		for (Skill skill : Skill.values()) {
			Vec2 center = center(skill);
			if (Math.hypot(x - center.x, y - center.y) < size(skill) / 2.0) {
				return skill;
			}
		}
		return null;
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		Skill skill = skillAt(x, y);
		if (skill == null || button != 0) {
			return super.mouseClicked(x, y, button);
		}
		BendingData data = ElementalModClient.bending();
		if (data.canLearn(skill)) {
			ClientPlayNetworking.send(new LearnSkillPayload(skill));
		} else if (!data.has(skill)) {
			refused = skill;
			sinceRefused = 0.0f;
		}
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		if (BendingMode.SKILL_TREE.matches(key, scanCode)) {
			onClose();
			return true;
		}
		return super.keyPressed(key, scanCode, modifiers);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBlurredBackground(partialTick);
		graphics.fillGradient(0, 0, width, height, 0xC41A5C9C, 0xF4050F26);
		RenderSystem.enableBlend();
		for (int i = 0; i < 26; i++) {
			float speed = 9.0f + 16.0f * WaterBlobs.random(i, 1);
			float rise = (WaterBlobs.random(i, 2) * (height + 30) + time * speed) % (height + 30);
			float x = WaterBlobs.random(i, 3) * width + 4.0f * Mth.sin(time * 1.3f + i);
			graphics.setColor(1.0f, 1.0f, 1.0f, 0.12f + 0.22f * WaterBlobs.random(i, 4));
			if (i % 4 == 0) {
				sprite(graphics, RISING_BUBBLE, x, height + 15 - rise, 20);
			} else {
				puff(graphics, x, height + 15 - rise, i % 4 == 1 ? 5 : 3, 0x5CC4F5, 0.12f + 0.2f * WaterBlobs.random(i, 4));
			}
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		advance();
		super.render(graphics, mouseX, mouseY, partialTick);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();

		BendingData data = ElementalModClient.bending();
		float age = (lastFrame - opened) / 1000.0f;
		for (Skill skill : Skill.values()) {
			if (skill.parent() != null) {
				drawStream(graphics, data, skill, Mth.clamp((age - 0.07f * skill.tier()) / 0.35f, 0.0f, 1.0f));
			}
		}
		Skill hovered = skillAt(mouseX, mouseY);
		for (Skill skill : Skill.values()) {
			float pop = BendingHud.popIn(Mth.clamp((age - 0.07f * skill.tier() - 0.03f * skill.branch().ordinal()) / 0.35f, 0.0f, 1.0f));
			if (pop > 0.0f) {
				drawNode(graphics, data, skill, pop, skill == hovered);
			}
		}
		droplets.forEach(droplet -> droplet.draw(graphics, 0, 0));
		drawHeader(graphics, data);
		if (hovered != null) {
			drawTooltip(graphics, data, hovered);
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		RenderSystem.disableBlend();
	}

	private void advance() {
		long now = Util.getMillis();
		float seconds = Math.min((now - lastFrame) / 1000.0f, 0.1f);
		lastFrame = now;
		time += seconds;
		sinceRefused += seconds;
		droplets.removeIf(droplet -> !droplet.advance(seconds));
		for (Skill skill : ElementalModClient.bending().skills()) {
			float before = poured.getOrDefault(skill, 0.0f);
			if (before == 0.0f) {
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.SKILL_LEARN, 1.0f, 0.8f));
			}
			float after = Math.min(1.0f, before + seconds / POUR_SECONDS);
			if (before < 1.0f && after == 1.0f) {
				Vec2 center = center(skill);
				for (int i = 0; i < 34; i++) {
					double angle = i * 2.4;
					droplets.add(new BendingHud.Droplet(center.x + (float) Math.cos(angle) * 11.0f, center.y + (float) Math.sin(angle) * 11.0f));
				}
			}
			poured.put(skill, after);
		}
	}

	/** The way from a skill's parent up to the skill. */
	private Vec2[] line(Skill skill) {
		Vec2 from = center(skill.parent());
		Vec2 to = center(skill);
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
		return line;
	}

	/** A dry bed at first, a trickle once the skill is within reach, and a full stream when it is learned. */
	private void drawStream(GuiGraphics graphics, BendingData data, Skill skill, float shown) {
		Vec2[] line = line(skill);
		float length = 0.0f;
		for (int step = 1; step <= LINE_STEPS; step++) {
			length += Mth.sqrt(line[step].distanceToSqr(line[step - 1]));
		}
		for (float along = 0.0f; along < length * shown; along += 4.0f) {
			Vec2 place = along(line, along);
			puff(graphics, place.x, place.y, 5, BED, 0.8f);
		}
		boolean learned = data.has(skill);
		if (!learned && !data.isWithinReach(skill)) {
			return;
		}
		float spacing = learned ? SPACING : 7.0f;
		float flow = time * FLOW_SPEED / spacing;
		int passed = Mth.floor(flow);
		float end = length * (learned ? BendingHud.easeOut(poured.getOrDefault(skill, 0.0f)) : shown);
		for (int slot = 0; (slot + flow - passed) * spacing < end; slot++) {
			Vec2 place = along(line, (slot + flow - passed) * spacing);
			int seed = (slot - passed) * 16 + skill.ordinal();
			if (learned) {
				float aside = 5.0f * (WaterBlobs.random(seed, 1) - 0.5f);
				float up = 3.0f * (WaterBlobs.random(seed, 2) - 0.5f);
				int size = 5 + 2 * (int) (WaterBlobs.random(seed, 3) * 2.99f);
				puff(graphics, place.x + aside, place.y + up, size, SHADES[(int) (WaterBlobs.random(seed, 4) * 7.99f)], 1.0f);
			} else {
				puff(graphics, place.x + 1.5f * Mth.sin(time * 2.0f + seed), place.y, 3, 0x5CC4F5, 0.75f);
			}
		}
	}

	/** The place at a distance from the start of a line. */
	private static Vec2 along(Vec2[] line, float distance) {
		for (int step = 1; step < line.length; step++) {
			float part = Mth.sqrt(line[step].distanceToSqr(line[step - 1]));
			if (distance <= part) {
				float share = part == 0.0f ? 0.0f : distance / part;
				return new Vec2(Mth.lerp(share, line[step - 1].x, line[step].x), Mth.lerp(share, line[step - 1].y, line[step].y));
			}
			distance -= part;
		}
		return line[line.length - 1];
	}

	private void drawNode(GuiGraphics graphics, BendingData data, Skill skill, float pop, boolean hovered) {
		Vec2 center = center(skill);
		int size = size(skill);
		String big = size == LAST_NODE_SIZE ? "_big" : "";
		float full = poured.getOrDefault(skill, 0.0f);
		boolean open = data.isWithinReach(skill) || full > 0.0f;
		boolean affordable = data.canLearn(skill);

		PoseStack pose = graphics.pose();
		pose.pushPose();
		float shake = skill == refused ? Math.max(0.0f, 1.0f - sinceRefused / SHAKE_SECONDS) : 0.0f;
		float bob = full == 1.0f ? 0.8f * Mth.sin(time * 1.7f + skill.ordinal() * 1.9f) : 0.0f;
		pose.translate(center.x + 3.0f * shake * Mth.sin(sinceRefused * 50.0f), center.y + bob, 0.0f);
		float scale = pop * (hovered ? 1.1f : 1.0f);
		pose.scale(scale, scale, 1.0f);

		BendingHud.centered(graphics, ElementalMod.id((open ? "skill/node_open" : "skill/node") + big), size);
		if (full > 0.0f) {
			// The water rises inside the bubble.
			int empty = Math.round(size * (1.0f - full));
			graphics.blitSprite(ElementalMod.id("skill/node_full" + big), size, size, 0, empty, -size / 2, empty - size / 2, size, size - empty);
		}
		if (affordable) {
			float pulse = 0.5f + 0.5f * Mth.sin(time * 4.0f);
			graphics.setColor(1.0f, 1.0f, 1.0f, 0.55f + 0.45f * pulse);
			BendingHud.centered(graphics, ElementalMod.id("skill/ring" + big), size + 8);
		}
		if (full == 1.0f || affordable) {
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		} else if (open) {
			graphics.setColor(0.72f, 0.8f, 0.9f, 1.0f);
		} else {
			graphics.setColor(0.36f, 0.43f, 0.58f, 0.85f);
		}
		BendingHud.centered(graphics, ElementalMod.id("skill/" + skill.id()), ICON_SIZE);
		if (full == 0.0f) {
			graphics.setColor(open ? 1.0f : 0.6f, open ? 1.0f : 0.68f, open ? 1.0f : 0.8f, 1.0f);
			graphics.blitSprite(ElementalMod.id("hud/key_" + skill.cost()), size / 2 - 7, size / 2 - 8, 5, 7);
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		pose.popPose();

		if (skill.tier() == Skill.LAST_TIER && height >= 300) {
			Component name = Component.translatable("skill.branch.elementalmod." + skill.branch().id());
			graphics.drawCenteredString(font, name, Math.round(center.x), Math.round(center.y) - size / 2 - 16, 0xFFBDEFFF);
			RenderSystem.enableBlend();
		}
	}

	private void drawHeader(GuiGraphics graphics, BendingData data) {
		int level = data.level();
		graphics.drawString(font, title, 10, 9, 0xFFF2FCFF);
		Component levelText = Component.translatable("screen.elementalmod.skill_tree.level", level);
		graphics.drawString(font, levelText, 140 - font.width(levelText), 9, 0xFF8FD8FF);

		int from = BendingData.practiceFor(level);
		boolean last = level == BendingData.MAX_LEVEL;
		int needed = last ? 1 : BendingData.practiceFor(level + 1) - from;
		int done = last ? 1 : data.practice() - from;
		BendingHud.fill(graphics, 9, 20, 141, 29, 0xFF051228);
		BendingHud.fill(graphics, 10, 21, 140, 28, 0xFF0D2A58);
		int filled = 130 * done / needed;
		for (int column = 0; column < filled; column++) {
			int top = 21 + (Mth.sin(column * 0.35f + time * 4.0f) > 0.3f ? 1 : 0);
			BendingHud.fill(graphics, 10 + column, top, 11 + column, 28, 0xFF2692DC);
			BendingHud.fill(graphics, 10 + column, top, 11 + column, top + 1, 0xFFB0EAFF);
			BendingHud.fill(graphics, 10 + column, 26, 11 + column, 28, 0xFF1864B2);
		}
		Component next = last ? Component.translatable("screen.elementalmod.skill_tree.last_level")
				: Component.translatable("screen.elementalmod.skill_tree.next_level", needed - done, level + 1);
		graphics.drawString(font, next, 10, 33, 0xFF86A9CC);

		int points = data.points();
		Component pointsText = Component.translatable(points == 1 ? "screen.elementalmod.skill_tree.point"
				: "screen.elementalmod.skill_tree.points", points);
		graphics.drawString(font, pointsText, width - 10 - font.width(pointsText), 9, points > 0 ? 0xFFF2FCFF : 0xFF86A9CC);
		RenderSystem.enableBlend();
	}

	private void drawTooltip(GuiGraphics graphics, BendingData data, Skill skill) {
		String key = "skill.elementalmod." + skill.id();
		Component status;
		int statusColor;
		if (data.has(skill)) {
			status = Component.translatable("screen.elementalmod.skill_tree.learned");
			statusColor = 0xFF7CF0C8;
		} else if (!data.isWithinReach(skill)) {
			status = Component.translatable("screen.elementalmod.skill_tree.locked",
					Component.translatable("skill.elementalmod." + skill.parent().id()));
			statusColor = 0xFFFF9A8C;
		} else if (data.canLearn(skill)) {
			status = Component.translatable(skill.cost() == 1 ? "screen.elementalmod.skill_tree.learn_one"
					: "screen.elementalmod.skill_tree.learn", skill.cost());
			statusColor = 0xFFF2FCFF;
		} else {
			status = Component.translatable("screen.elementalmod.skill_tree.too_few", skill.cost(), data.points());
			statusColor = 0xFFFF9A8C;
		}
		List<FormattedCharSequence> text = font.split(Component.translatable(key + ".description"), TOOLTIP_WIDTH - 16);
		List<FormattedCharSequence> end = font.split(status, TOOLTIP_WIDTH - 16);
		int tall = 26 + 10 * (text.size() + end.size());

		Vec2 center = center(skill);
		int gap = size(skill) / 2 + 8;
		int left = Math.round(center.x) + gap;
		if (left + TOOLTIP_WIDTH > width - 4) {
			left = Math.round(center.x) - gap - TOOLTIP_WIDTH;
		}
		int top = Mth.clamp(Math.round(center.y) - tall / 2, 4, height - tall - 4);

		graphics.pose().pushPose();
		graphics.pose().translate(0.0f, 0.0f, 100.0f);
		int right = left + TOOLTIP_WIDTH;
		int bottom = top + tall;
		// Corners cut by a pixel, like the puffs.
		graphics.fill(left + 1, top, right - 1, bottom, 0xFF051228);
		graphics.fill(left, top + 1, right, bottom - 1, 0xFF051228);
		graphics.fill(left + 2, top + 1, right - 2, bottom - 1, 0xFF2692DC);
		graphics.fill(left + 1, top + 2, right - 1, bottom - 2, 0xFF2692DC);
		graphics.fill(left + 2, top + 1, right - 2, top + 2, 0xFFB0EAFF);
		graphics.fillGradient(left + 2, top + 2, right - 2, bottom - 2, 0xFF10305F, 0xFF081A3A);

		int y = top + 7;
		graphics.drawString(font, Component.translatable(key), left + 8, y, 0xFFF2FCFF);
		y += 13;
		for (FormattedCharSequence row : text) {
			graphics.drawString(font, row, left + 8, y, 0xFFA9CBE8);
			y += 10;
		}
		y += 2;
		for (FormattedCharSequence row : end) {
			graphics.drawString(font, row, left + 8, y, statusColor);
			y += 10;
		}
		graphics.pose().popPose();
	}

	/** One flat puff of water, like the ones that make up bent water in the world. */
	private static void puff(GuiGraphics graphics, float x, float y, int size, int color, float alpha) {
		graphics.setColor((color >> 16 & 255) / 255.0f, (color >> 8 & 255) / 255.0f, (color & 255) / 255.0f, alpha);
		sprite(graphics, ElementalMod.id("skill/puff_" + size), x, y, size);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	private static void sprite(GuiGraphics graphics, ResourceLocation sprite, float x, float y, int size) {
		graphics.pose().pushPose();
		graphics.pose().translate(x - size / 2.0f, y - size / 2.0f, 0.0f);
		graphics.blitSprite(sprite, 0, 0, size, size);
		graphics.pose().popPose();
	}
}
