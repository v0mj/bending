package com.elementalmod.client.hud;

import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.Skill;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A giant golden lyre in the night sky, above mountains that go up and down like the bars of an equalizer. The branches are its
 * strings. It plays by itself: every learned skill is one note of its melody, so the tune is only whole when all are learned.
 */
final class SoundSkillTree extends SkillTreeLook {
	private static final int LINE_STEPS = 22;
	/** In half tones above the deepest note of a note block, in the order in which the lyre plays them. */
	private static final int[] MELODY = {6, 13, 10, 18, 15, 13, 10, 8, 11, 15, 18, 20, 18, 15, 13, 22};
	private static final float NOTE_SECONDS = 0.3f;
	/** A rest before it begins again. */
	private static final int REST_NOTES = 4;
	private static final float VOLUME = 0.22f;

	private static final int STARS = 90;
	private static final int BARS = 64;
	private static final int THIN_STRINGS = 11;
	private static final int ROSE = 0xFF6FB5;
	private static final int LIGHT = 0xFFE9F4;
	private static final int VIOLET = 0x8A48F0;
	private static final int BED = 0x51417A;
	/** The lyre, from its shade to its light. */
	private static final int[] GOLD = {0x5E2E1A, 0xB46A24, 0xF2AE3E, 0xFFE59A};
	private static final float BURST_SECONDS = 0.9f;

	private final List<Burst> bursts = new ArrayList<>();
	private final List<Flying> notes = new ArrayList<>();
	/** How much each string still swings from its last note, 1 at first. */
	private final Map<Skill, Float> ringing = new HashMap<>();
	private int played = -1;

	SoundSkillTree() {
		super("skill/sound_", new Palette(0xFFFFF4FA, 0xFFFF9FCF, 0xFFB7A4D2, 0xFFE4D6F2, 0xFF140A26, 0xFF4A2374, 0xFF201038,
				0xFF2A1748, 0xFF7A2FA8, 0xFFFF6FB5, 0xFFFFE6A6, 0xDCC6EE, 0x776A98), ModSounds.SKILL_LEARN_SOUND);
	}

	/** A place on a string, from 0 at the foot of the lyre to LAST_TIER at its yoke. The outer ones swing out like its arms. */
	private static Vec2 onString(int branch, float tier, int width, int height) {
		float share = tier / Skill.LAST_TIER;
		boolean named = height >= 300;
		float side = branch - 1.0f;
		float bottom = height - 31.0f;
		float top = named ? (branch == 1 ? 50.0f : 86.0f) : branch == 1 ? 27.0f : 40.0f;
		float reach = Math.min(width * 0.34f, 226.0f);
		// Wide in the middle, and closer together again at the top.
		float wide = Mth.sin(Mth.PI * 0.70f * (float) Math.pow(share, 0.8));
		return new Vec2(width / 2.0f + side * reach * wide, Mth.lerp(branch == 1 ? share : (float) Math.pow(share, 1.12), bottom, top));
	}

	/** Its two arms are outside the outer strings. */
	private static Vec2 onArm(float side, float share, int width, int height) {
		Vec2 place = onString(side < 0.0f ? 0 : 2, share * Skill.LAST_TIER, width, height);
		return new Vec2(place.x + side * (13.0f + 25.0f * Mth.sin(Mth.PI * Math.min(1.0f, share * 1.15f))), place.y + 14.0f * (1.0f - share) - 9.0f * share);
	}

	@Override
	Vec2 center(Skill skill, int width, int height) {
		return onString(skill.tier() == 0 ? 1 : skill.branch().place(), skill.tier(), width, height);
	}

	@Override
	Path path(Skill skill, int width, int height) {
		Vec2[] line = new Vec2[LINE_STEPS + 1];
		for (int step = 0; step <= LINE_STEPS; step++) {
			line[step] = onString(skill.branch().place(), skill.tier() - 1 + step / (float) LINE_STEPS, width, height);
		}
		return Path.through(line);
	}

	private static float strength() {
		BendingData data = ElementalModClient.bending();
		List<Skill> skills = Skill.of(SubBending.SOUND);
		return skills.stream().filter(data::has).count() / (float) skills.size();
	}

	/** Which note of the melody a skill is. It climbs from the root, one string after the other. */
	private static int turn(Skill skill) {
		return skill.tier() == 0 ? 0 : (skill.tier() - 1) * 3 + skill.branch().place() + 1;
	}

	/** A straight bar between two places. */
	private static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, float width, int color, float alpha) {
		int shade = Math.round(255 * Mth.clamp(alpha, 0.0f, 1.0f)) << 24 | color;
		float length = Mth.sqrt(Mth.square(x1 - x0) + Mth.square(y1 - y0));
		graphics.pose().pushPose();
		graphics.pose().translate(x0, y0, 0.0f);
		graphics.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(y1 - y0, x1 - x0)));
		graphics.pose().scale(length + 0.4f, width, 1.0f);
		graphics.pose().translate(0.0f, -0.5f, 0.0f);
		graphics.fill(0, 0, 1, 1, shade);
		graphics.pose().popPose();
		RenderSystem.enableBlend();
	}

	@Override
	void drawBackground(GuiGraphics graphics, int width, int height) {
		float strength = strength();
		graphics.fillGradient(0, 0, width, height * 2 / 3, 0xF20B0820, 0xF2261247);
		graphics.fillGradient(0, height * 2 / 3, width, height, 0xF2261247, 0xF85A2360);
		RenderSystem.enableBlend();
		for (int i = 0; i < STARS; i++) {
			float twinkle = 0.4f + 0.4f * Mth.sin(time * (0.7f + 1.2f * WaterBlobs.random(i, 3)) + i);
			puff(graphics, WaterBlobs.random(i, 1) * width, WaterBlobs.random(i, 2) * height * 0.8f, 3, i % 5 == 0 ? 0xFFE0A0 : 0xEBDDFF, twinkle * 0.7f);
		}
		drawAurora(graphics, width, height, strength);
		drawEqualizer(graphics, width, height, strength);
		drawLyre(graphics, width, height);
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
	}

	/** Curtains of light that hang in the sky, brighter with every skill. */
	private void drawAurora(GuiGraphics graphics, int width, int height, float strength) {
		for (int x = 0; x < width; x += 4) {
			float at = x / (float) width;
			float fold = Mth.sin(at * 9.0f + time * 0.22f) + 0.6f * Mth.sin(at * 21.0f - time * 0.31f);
			int top = Math.round(height * (0.13f + 0.045f * fold));
			int tall = Math.round(height * (0.2f + 0.07f * Mth.sin(at * 13.0f + time * 0.4f)));
			float bright = (0.09f + 0.16f * strength) * (0.55f + 0.45f * Mth.sin(at * 34.0f + fold * 2.0f + time * 0.6f));
			int color = Mth.sin(at * 6.0f + time * 0.1f) > 0.0f ? VIOLET : ROSE;
			graphics.fillGradient(x, top, x + 4, top + tall, color, Math.round(255 * Math.max(0.02f, bright)) << 24 | color);
			graphics.fillGradient(x, top + tall, x + 4, top + tall + 9, Math.round(255 * Math.max(0.02f, bright)) << 24 | color, color);
		}
		RenderSystem.enableBlend();
	}

	/** Mountains of bars that jump with the melody. */
	private void drawEqualizer(GuiGraphics graphics, int width, int height, float strength) {
		float sound = 0.0f;
		for (float one : ringing.values()) {
			sound = Math.max(sound, one);
		}
		float gap = width / (float) BARS;
		for (int row = 0; row < 2; row++) {
			int color = row == 0 ? 0x3E1C63 : 0x1A0C31;
			for (int i = 0; i < BARS; i++) {
				float jump = Mth.sin(time * (1.4f + 1.6f * WaterBlobs.random(i, 5 + row)) + 6.0f * WaterBlobs.random(i, 7 + row));
				float high = (row == 0 ? 34.0f : 15.0f) + (row == 0 ? 20.0f : 11.0f) * WaterBlobs.random(i, 9 + row) + (4.0f + 9.0f * strength + 12.0f * sound) * jump * jump;
				int left = Math.round(i * gap);
				int right = Math.round((i + 1) * gap) - 1;
				int top = Math.round(height - high);
				graphics.fill(left, top, right, height, 0xFF000000 | color);
				if (row == 0) {
					graphics.fill(left, top, right, top + 1, Math.round(255 * (0.25f + 0.5f * strength * jump * jump)) << 24 | ROSE);
				}
			}
		}
		RenderSystem.enableBlend();
	}

	private void drawLyre(GuiGraphics graphics, int width, int height) {
		// Thin strings between the ones with skills.
		for (int i = 0; i < THIN_STRINGS; i++) {
			float place = (i + 1) / (THIN_STRINGS + 1.0f) * 2.0f - 1.0f;
			Vec2 foot = new Vec2(width / 2.0f + 26.0f * place, height - 34.0f);
			Vec2 yoke = onArm(Math.signum(place), 0.97f, width, height);
			float x = width / 2.0f + (yoke.x - width / 2.0f) * Math.abs(place) * 0.95f;
			line(graphics, foot.x, foot.y, x, yoke.y + 2.0f, 0.6f, 0xFFD9A0, 0.16f);
		}
		for (int side = -1; side <= 1; side += 2) {
			Vec2 last = null;
			for (int step = 0; step <= 34; step++) {
				Vec2 next = onArm(side, step / 34.0f, width, height);
				if (last != null) {
					beam(graphics, last, next, 9.0f - 3.6f * step / 34.0f);
				}
				last = next;
			}
			// Each arm ends in a knob.
			puff(graphics, last.x, last.y - 3.0f, 15, GOLD[0], 1.0f);
			puff(graphics, last.x, last.y - 3.0f, 11, GOLD[2], 1.0f);
			puff(graphics, last.x - 1.5f, last.y - 4.5f, 5, GOLD[3], 1.0f);
		}
		Vec2 left = onArm(-1.0f, 0.955f, width, height);
		Vec2 right = onArm(1.0f, 0.955f, width, height);
		beam(graphics, left, right, 5.0f);
		// The foot, in which all strings meet.
		beam(graphics, new Vec2(width / 2.0f - 44.0f, height - 12.0f), new Vec2(width / 2.0f + 44.0f, height - 12.0f), 13.0f);
		beam(graphics, new Vec2(width / 2.0f - 62.0f, height - 4.0f), new Vec2(width / 2.0f + 62.0f, height - 4.0f), 8.0f);
	}

	/** A piece of golden frame with a light and a dark edge. */
	private static void beam(GuiGraphics graphics, Vec2 from, Vec2 to, float width) {
		line(graphics, from.x, from.y, to.x, to.y, width + 2.0f, GOLD[0], 1.0f);
		line(graphics, from.x, from.y, to.x, to.y, width, GOLD[1], 1.0f);
		line(graphics, from.x - width * 0.12f, from.y - width * 0.12f, to.x - width * 0.12f, to.y - width * 0.12f, width * 0.55f, GOLD[2], 1.0f);
		line(graphics, from.x - width * 0.26f, from.y - width * 0.26f, to.x - width * 0.26f, to.y - width * 0.26f, width * 0.16f, GOLD[3], 1.0f);
	}

	/** Draws a string up to a distance, swinging to both sides. */
	private static void string(GuiGraphics graphics, Path path, float start, float end, float swing, float phase, float width, int color, float alpha) {
		Vec2 last = null;
		int steps = Math.max(2, Mth.ceil((end - start) / 3.0f));
		for (int step = 0; step <= steps && end > start; step++) {
			float along = Mth.lerp(step / (float) steps, start, end);
			Vec2 place = path.at(along);
			// Tied at both ends.
			float loose = Mth.sin(Mth.PI * Mth.clamp(along / path.length(), 0.0f, 1.0f));
			Vec2 next = new Vec2(place.x + swing * loose * Mth.sin(along * 0.23f + phase), place.y);
			if (last != null) {
				line(graphics, last.x, last.y, next.x, next.y, width, color, alpha);
			}
			last = next;
		}
	}

	@Override
	void drawBed(GuiGraphics graphics, Path path, float end) {
		string(graphics, path, 0.0f, end, 0.0f, 0.0f, 1.2f, BED, 0.9f);
	}

	/** Small waves try the string. */
	@Override
	void drawTrickle(GuiGraphics graphics, Path path, Skill skill, float end) {
		string(graphics, path, 0.0f, end, 0.9f, time * 9.0f, 1.0f, VIOLET, 0.9f);
		float head = Mth.positiveModulo(time * 52.0f + skill.ordinal() * 17.0f, path.length() + 30.0f);
		string(graphics, path, Math.max(0.0f, head - 18.0f), Math.min(end, head), 1.6f, time * 9.0f, 1.6f, ROSE, 0.95f);
	}

	/** It never stands still again, and swings wide when its note is played. */
	@Override
	void drawStream(GuiGraphics graphics, Path path, Skill skill, float end) {
		float loud = ringing.getOrDefault(skill, 0.0f);
		float swing = 1.2f + 5.5f * loud;
		float phase = time * 16.0f + skill.ordinal();
		string(graphics, path, 0.0f, end, swing, phase, 5.0f + 3.0f * loud, VIOLET, 0.4f);
		string(graphics, path, 0.0f, end, -swing, phase, 1.4f, VIOLET, 0.8f);
		string(graphics, path, 0.0f, end, swing, phase, 2.4f, ROSE, 1.0f);
		string(graphics, path, 0.0f, end, swing, phase, 1.0f, LIGHT, 0.6f + 0.4f * loud);
	}

	@Override
	void drawLife(GuiGraphics graphics, BendingData data, int width, int height) {
		for (Flying note : notes) {
			float left = 1.0f - note.age / Flying.SECONDS;
			tint(graphics, note.golden ? 0xFFD36B : ROSE, Math.min(1.0f, 2.2f * left));
			draw(graphics, sprite("note_" + note.kind), note.x + 5.0f * Mth.sin(note.age * 3.0f + note.kind), note.y - 34.0f * note.age, 8, 8);
		}
		graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
		// The lyre plays the next note.
		int now = Mth.floor((time - 1.0f) / NOTE_SECONDS);
		if (now <= played || now < 0) {
			return;
		}
		played = now;
		int turn = now % (MELODY.length + REST_NOTES);
		for (Skill skill : Skill.of(SubBending.SOUND)) {
			if (turn(skill) == turn && data.has(skill)) {
				ringing.put(skill, 1.0f);
				Vec2 center = center(skill, width, height);
				notes.add(new Flying(center.x + 14.0f * (turn % 2 == 0 ? 1.0f : -1.0f), center.y - 12.0f, turn % 3, turn % 2 == 0));
				Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), (float) Math.pow(2.0, (MELODY[turn] - 12) / 12.0), VOLUME));
			}
		}
	}

	/** It swells up from the middle, like the skin of a drum. */
	@Override
	void drawFilling(GuiGraphics graphics, ResourceLocation sprite, int size, float full) {
		float share = BendingHud.easeOut(full);
		graphics.pose().pushPose();
		graphics.pose().scale(share, share, 1.0f);
		BendingHud.centered(graphics, sprite, size);
		graphics.pose().popPose();
	}

	/** Its note shakes it. */
	@Override
	Vec2 drift(Skill skill) {
		float loud = ringing.getOrDefault(skill, 0.0f);
		return new Vec2(2.2f * loud * Mth.sin(time * 42.0f), 0.0f);
	}

	/** Small bars that jump. */
	@Override
	void drawBar(GuiGraphics graphics, int left, int top, int length) {
		BendingHud.fill(graphics, left, top, left + length, top + 7, palette.barDeep());
		for (int column = 0; column < length; column += 3) {
			float jump = Mth.sin(time * (3.0f + 3.0f * WaterBlobs.random(column, 1)) + 6.0f * WaterBlobs.random(column, 2));
			int high = 2 + Math.round(5.0f * jump * jump);
			int right = Math.min(left + column + 2, left + length);
			graphics.fill(left + column, top + 7 - high, right, top + 7, palette.bar());
			graphics.fill(left + column, top + 7 - high, right, top + 8 - high, palette.barLight());
		}
		RenderSystem.enableBlend();
	}

	@Override
	void burst(Vec2 center) {
		bursts.add(new Burst(center));
		for (int i = 0; i < 9; i++) {
			notes.add(new Flying(center.x + 56.0f * (WaterBlobs.random(i, 31) - 0.5f), center.y + 26.0f * (WaterBlobs.random(i, 32) - 0.5f), i % 3, i % 2 == 0));
		}
	}

	@Override
	void advance(float seconds) {
		super.advance(seconds);
		bursts.removeIf(burst -> (burst.age += seconds) >= BURST_SECONDS);
		notes.removeIf(note -> (note.age += seconds) >= Flying.SECONDS);
		ringing.replaceAll((skill, loud) -> Math.max(0.0f, loud - 1.1f * seconds));
	}

	/** Rings with trembling lines run outward. */
	@Override
	void drawBursts(GuiGraphics graphics) {
		for (Burst burst : bursts) {
			for (int ring = 0; ring < 3; ring++) {
				float share = Mth.clamp((burst.age - 0.12f * ring) / (BURST_SECONDS - 0.24f), 0.0f, 1.0f);
				if (share <= 0.0f || share >= 1.0f) {
					continue;
				}
				float radius = 16.0f + 58.0f * BendingHud.easeOut(share);
				Vec2 last = null;
				for (int i = 0; i <= 48; i++) {
					float angle = Mth.TWO_PI * i / 48.0f;
					float out = radius + 4.0f * (1.0f - share) * Mth.sin(angle * 12.0f + burst.age * 30.0f + ring);
					Vec2 next = new Vec2(burst.center.x + out * Mth.cos(angle), burst.center.y + out * Mth.sin(angle));
					if (last != null) {
						line(graphics, last.x, last.y, next.x, next.y, 3.6f * (1.0f - share) + 0.6f, ring == 1 ? 0xFFD36B : ROSE, 1.0f - share);
						line(graphics, last.x, last.y, next.x, next.y, 1.0f, LIGHT, 1.0f - share);
					}
					last = next;
				}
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

	/** A note that rises from a skill. */
	private static final class Flying {
		private static final float SECONDS = 1.3f;
		private final float x;
		private final float y;
		private final int kind;
		private final boolean golden;
		private float age;

		private Flying(float x, float y, int kind, boolean golden) {
			this.x = x;
			this.y = y;
			this.kind = kind;
			this.golden = golden;
		}
	}
}
