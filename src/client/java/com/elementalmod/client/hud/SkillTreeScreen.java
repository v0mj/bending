package com.elementalmod.client.hud;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Art;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Skill;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.bending.BendingMode;
import com.elementalmod.network.LearnSkillPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The skill tree. It looks different for each element and each sub bending, which is up to SkillTreeLook. The keys that
 * switch the element and the sub bending also switch it here. Art comes from tools/draw_bending_hud.py.
 */
public final class SkillTreeScreen extends Screen {
	private static final int ICON_SIZE = 16;
	private static final float FILL_SECONDS = 0.7f;
	private static final float SHAKE_SECONDS = 0.4f;
	private static final int TOOLTIP_WIDTH = 156;

	private final Art art;
	private final List<Skill> skills;
	private final SkillTreeLook look;
	private final SkillTreeLook.Palette palette;
	/** How far each learned skill is filled, 0 to 1. */
	private final Map<Skill, Float> filled = new EnumMap<>(Skill.class);
	private long lastFrame = Util.getMillis();
	@Nullable
	private Skill refused;
	private float sinceRefused;

	public SkillTreeScreen(Art art) {
		super(Component.translatable("screen.elementalmod.skill_tree", Component.translatable("element.elementalmod." + art.id())));
		this.art = art;
		skills = Skill.of(art);
		look = SkillTreeLook.of(art);
		palette = look.palette;
		ElementalModClient.bending().skills().forEach(skill -> filled.put(skill, 1.0f));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Whose tree this is. */
	public Art art() {
		return art;
	}

	/** The middle of a skill, in GUI pixels. */
	public Vec2 center(Skill skill) {
		return look.center(skill, width, height);
	}
	@Nullable
	private Skill skillAt(double x, double y) {
		for (Skill skill : skills) {
			Vec2 center = center(skill);
			if (Math.hypot(x - center.x, y - center.y) < SkillTreeLook.size(skill) / 2.0) {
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
		if (BendingMode.SWITCH_ELEMENT.matches(key, scanCode)) {
			minecraft.setScreen(new SkillTreeScreen(art.element().next()));
			return true;
		}
		if (BendingMode.SUB_BENDING.matches(key, scanCode)) {
			Art other = art instanceof Element element ? SubBending.of(element) : art.element();
			if (other != null) {
				minecraft.setScreen(new SkillTreeScreen(other));
			}
			return true;
		}
		return super.keyPressed(key, scanCode, modifiers);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBlurredBackground(partialTick);
		RenderSystem.enableBlend();
		look.drawBackground(graphics, width, height);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		advance();
		super.render(graphics, mouseX, mouseY, partialTick);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();

		BendingData data = ElementalModClient.bending();
		for (Skill skill : skills) {
			if (skill.parent() != null) {
				drawPath(graphics, data, skill, Mth.clamp((look.time - 0.07f * skill.tier()) / 0.35f, 0.0f, 1.0f));
			}
		}
		look.drawLife(graphics, data, width, height);
		Skill hovered = skillAt(mouseX, mouseY);
		for (Skill skill : skills) {
			float pop = BendingHud.popIn(Mth.clamp((look.time - 0.07f * skill.tier() - 0.03f * skill.branch().place()) / 0.35f, 0.0f, 1.0f));
			if (pop > 0.0f) {
				drawNode(graphics, data, skill, pop, skill == hovered);
			}
		}
		look.drawBursts(graphics);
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
		sinceRefused += seconds;
		look.advance(seconds);
		for (Skill skill : ElementalModClient.bending().skills()) {
			if (skill.art() != art) {
				continue;
			}
			float before = filled.getOrDefault(skill, 0.0f);
			if (before == 0.0f) {
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(look.learnSound, 1.0f, 0.8f));
			}
			float after = Math.min(1.0f, before + seconds / FILL_SECONDS);
			if (before < 1.0f && after == 1.0f) {
				look.burst(center(skill));
			}
			filled.put(skill, after);
		}
	}

	private void drawPath(GuiGraphics graphics, BendingData data, Skill skill, float shown) {
		SkillTreeLook.Path path = look.path(skill, width, height);
		look.drawBed(graphics, path, path.length() * shown);
		if (data.has(skill)) {
			look.drawStream(graphics, path, skill, path.length() * BendingHud.easeOut(filled.getOrDefault(skill, 0.0f)) * shown);
		} else if (data.isWithinReach(skill)) {
			look.drawTrickle(graphics, path, skill, path.length() * shown);
		}
	}
	private void drawNode(GuiGraphics graphics, BendingData data, Skill skill, float pop, boolean hovered) {
		Vec2 center = center(skill);
		int size = SkillTreeLook.size(skill);
		String big = size == SkillTreeLook.LAST_NODE_SIZE ? "_big" : "";
		float full = filled.getOrDefault(skill, 0.0f);
		boolean open = data.isWithinReach(skill) || full > 0.0f;
		boolean affordable = data.canLearn(skill);

		PoseStack pose = graphics.pose();
		pose.pushPose();
		float shake = skill == refused ? Math.max(0.0f, 1.0f - sinceRefused / SHAKE_SECONDS) : 0.0f;
		Vec2 drift = full == 1.0f ? look.drift(skill) : Vec2.ZERO;
		pose.translate(center.x + drift.x + 3.0f * shake * Mth.sin(sinceRefused * 50.0f), center.y + drift.y, 0.0f);
		float scale = pop * (hovered ? 1.1f : 1.0f);
		pose.scale(scale, scale, 1.0f);

		BendingHud.centered(graphics, look.sprite((open ? "node_open" : "node") + big), size);
		if (full > 0.0f) {
			look.drawFilling(graphics, look.fillingSprite(skill, big), size, full);
		}
		if (affordable) {
			float pulse = 0.5f + 0.5f * Mth.sin(look.time * 4.0f);
			graphics.setColor(1.0f, 1.0f, 1.0f, 0.55f + 0.45f * pulse);
			BendingHud.centered(graphics, look.sprite("ring" + big), size + 8);
		}
		if (full == 1.0f || affordable) {
			graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		} else if (open) {
			SkillTreeLook.tint(graphics, palette.openTint(), 1.0f);
		} else {
			SkillTreeLook.tint(graphics, palette.lockedTint(), 0.85f);
		}
		BendingHud.centered(graphics, look.sprite(skill.id()), ICON_SIZE);
		if (full == 0.0f) {
			graphics.setColor(open ? 1.0f : 0.6f, open ? 1.0f : 0.68f, open ? 1.0f : 0.8f, 1.0f);
			graphics.blitSprite(ElementalMod.id("hud/key_" + skill.cost()), size / 2 - 7, size / 2 - 8, 5, 7);
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		pose.popPose();

		if (skill.tier() == Skill.LAST_TIER && height >= 300) {
			Component name = Component.translatable("skill.branch.elementalmod." + skill.branch().id());
			int aside = look.isNamedBelow(skill.branch()) ? size / 2 + 8 : -size / 2 - 16;
			graphics.drawString(font, name, Math.round(center.x) - font.width(name) / 2, Math.round(center.y) + aside, look.nameColor(), look.nameColor() == look.palette.barLight());
			RenderSystem.enableBlend();
		}
	}

	private void drawHeader(GuiGraphics graphics, BendingData data) {
		int level = data.level(art);
		graphics.drawString(font, title, 10, 9, palette.text());
		Component levelText = Component.translatable("screen.elementalmod.skill_tree.level", level);
		graphics.drawString(font, levelText, 140 - font.width(levelText), 9, palette.accent());

		int from = BendingData.practiceFor(level);
		boolean last = level == BendingData.MAX_LEVEL;
		int needed = last ? 1 : BendingData.practiceFor(level + 1) - from;
		int done = last ? 1 : data.practiceIn(art) - from;
		BendingHud.fill(graphics, 9, 20, 141, 29, palette.dark());
		BendingHud.fill(graphics, 10, 21, 140, 28, palette.barBack());
		look.drawBar(graphics, 10, 21, 130 * done / needed);
		Component next = last ? Component.translatable("screen.elementalmod.skill_tree.last_level")
				: Component.translatable("screen.elementalmod.skill_tree.next_level", needed - done, level + 1);
		graphics.drawString(font, next, 10, 33, palette.muted());

		int points = data.points(art);
		Component pointsText = Component.translatable(points == 1 ? "screen.elementalmod.skill_tree.point"
				: "screen.elementalmod.skill_tree.points", points);
		graphics.drawString(font, pointsText, width - 10 - font.width(pointsText), 9, points > 0 ? palette.text() : palette.muted());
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
			statusColor = palette.text();
		} else {
			status = Component.translatable("screen.elementalmod.skill_tree.too_few", skill.cost(), data.points(art));
			statusColor = 0xFFFF9A8C;
		}
		List<FormattedCharSequence> text = font.split(Component.translatable(key + ".description"), TOOLTIP_WIDTH - 16);
		List<FormattedCharSequence> end = font.split(status, TOOLTIP_WIDTH - 16);
		int tall = 26 + 10 * (text.size() + end.size());

		Vec2 center = center(skill);
		int gap = SkillTreeLook.size(skill) / 2 + 8;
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
		graphics.fill(left + 1, top, right - 1, bottom, palette.dark());
		graphics.fill(left, top + 1, right, bottom - 1, palette.dark());
		graphics.fill(left + 2, top + 1, right - 2, bottom - 1, palette.bar());
		graphics.fill(left + 1, top + 2, right - 1, bottom - 2, palette.bar());
		graphics.fill(left + 2, top + 1, right - 2, top + 2, palette.barLight());
		graphics.fillGradient(left + 2, top + 2, right - 2, bottom - 2, palette.boxTop(), palette.boxBottom());

		int y = top + 7;
		graphics.drawString(font, Component.translatable(key), left + 8, y, palette.text());
		y += 13;
		for (FormattedCharSequence row : text) {
			graphics.drawString(font, row, left + 8, y, palette.body());
			y += 10;
		}
		y += 2;
		for (FormattedCharSequence row : end) {
			graphics.drawString(font, row, left + 8, y, statusColor);
			y += 10;
		}
		graphics.pose().popPose();
	}
}
