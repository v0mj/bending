package com.elementalmod.client.hud;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Art;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Skill;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

/**
 * How the skill tree looks for one element or sub bending: where the skills are, what joins them, and the world around them.
 * What can be learned, and the texts, are up to SkillTreeScreen. A new one needs a class like this.
 */
abstract class SkillTreeLook {
	static final int NODE_SIZE = 30;
	static final int LAST_NODE_SIZE = 38;

	/** Folder and first part of the names of all sprites. */
	private final String sprites;
	final Palette palette;
	final SoundEvent learnSound;
	/** Seconds since the screen opened. */
	float time;

	SkillTreeLook(String sprites, Palette palette, SoundEvent learnSound) {
		this.sprites = sprites;
		this.palette = palette;
		this.learnSound = learnSound;
	}

	static SkillTreeLook of(Art art) {
		return switch (art) {
			case Element.WATER -> new WaterSkillTree();
			case Element.WIND -> new WindSkillTree();
			case Element.FIRE -> new FireSkillTree();
			case Element.EARTH -> new EarthSkillTree();
			case Element.INK -> new InkSkillTree();
			case Element.SHADOW -> new ShadowSkillTree();
			case Element.TIME -> new TimeSkillTree();
			case SubBending.BLOOD -> new BloodSkillTree();
			case SubBending.LIGHTNING -> new LightningSkillTree();
			case SubBending.SOUND -> new SoundSkillTree();
			case SubBending.LAVA -> new LavaSkillTree();
		};
	}

	/** The middle of a skill, in GUI pixels. */
	abstract Vec2 center(Skill skill, int width, int height);

	/** The way from a skill's parent up to the skill. */
	abstract Path path(Skill skill, int width, int height);

	abstract void drawBackground(GuiGraphics graphics, int width, int height);

	/** The way to a skill that cannot be learned yet. The others are drawn on top of it. */
	abstract void drawBed(GuiGraphics graphics, Path path, float end);

	/** The way to a skill that is within reach. */
	abstract void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end);

	/** The way to a skill that has been learned. */
	abstract void drawStream(GuiGraphics graphics, Path path, Skill skill, float end);

	/** Whatever moves over the ways and under the skills. */
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
	}

	/** What fills a skill while it is being learned and afterwards, around the origin. */
	abstract void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full);

	/** The sprite of a learned skill. */
	ResourceLocation fillingSprite(Skill skill, String big) {
		return sprite("node_full" + big);
	}

	/** How far a learned skill has drifted from its place. */
	abstract Vec2 drift(Skill skill);

	/** Whether the name of a branch goes below its last skill, because the way there comes from above. */
	boolean isNamedBelow(Skill.Branch branch) {
		return false;
	}

	/** The color of the names of the branches, which lie right on the background. */
	int nameColor() {
		return palette.barLight();
	}

	/** The filled part of the bar that shows the way to the next level, 7 pixels high. */
	abstract void drawBar(GuiGraphics graphics, int left, int top, int length);

	/** Celebrates a skill that has just been learned. */
	abstract void burst(Vec2 center);

	abstract void drawBursts(GuiGraphics graphics);

	void advance(float seconds) {
		time += seconds;
	}

	ResourceLocation sprite(String name) {
		return ElementalMod.id(sprites + name);
	}

	static int size(Skill skill) {
		return skill.tier() == 0 || skill.tier() == Skill.LAST_TIER ? LAST_NODE_SIZE : NODE_SIZE;
	}

	/** One flat puff in any color. The sizes that exist are up to the element. */
	void puff(GuiGraphics graphics, float x, float y, int size, int color, float alpha) {
		tint(graphics, color, alpha);
		draw(graphics, sprite("puff_" + size), x, y, size, size);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	static void tint(GuiGraphics graphics, int color, float alpha) {
		graphics.setColor((color >> 16 & 255) / 255.0f, (color >> 8 & 255) / 255.0f, (color & 255) / 255.0f, alpha);
	}

	/** Draws a sprite around a place that may lie between two pixels. */
	static void draw(GuiGraphics graphics, ResourceLocation sprite, float x, float y, int width, int height) {
		graphics.pose().pushPose();
		graphics.pose().translate(x - width / 2.0f, y - height / 2.0f, 0.0f);
		graphics.blitSprite(sprite, 0, 0, width, height);
		graphics.pose().popPose();
	}

	/**
	 * The colors of the texts, the bar and the boxes.
	 *
	 * @param dark       outlines and the back of the bar's frame
	 * @param openTint   makes the icon of a skill within reach a bit darker
	 * @param lockedTint makes the icon of a skill out of reach a lot darker
	 */
	record Palette(int text, int accent, int muted, int body, int dark, int boxTop, int boxBottom, int barBack,
			int barDeep, int bar, int barLight, int openTint, int lockedTint) {
	}

	/** A curve in GUI pixels. */
	record Path(Vec2[] points, float length) {
		static Path through(Vec2[] points) {
			float length = 0.0f;
			for (int step = 1; step < points.length; step++) {
				length += Mth.sqrt(points[step].distanceToSqr(points[step - 1]));
			}
			return new Path(points, length);
		}

		/** The place at a distance from the start. */
		Vec2 at(float distance) {
			for (int step = 1; step < points.length; step++) {
				float part = Mth.sqrt(points[step].distanceToSqr(points[step - 1]));
				if (distance <= part) {
					float share = part == 0.0f ? 0.0f : distance / part;
					return new Vec2(Mth.lerp(share, points[step - 1].x, points[step].x), Mth.lerp(share, points[step - 1].y, points[step].y));
				}
				distance -= part;
			}
			return points[points.length - 1];
		}
	}
}
