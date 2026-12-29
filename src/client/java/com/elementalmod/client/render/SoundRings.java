package com.elementalmod.client.render;

import com.elementalmod.ElementalMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws sound as sharp, glowing rings whose line trembles like a wave on a screen, with bars that jump up and down on them,
 * and as small notes cut from pixels. All sound in the mod looks like this.
 */
public final class SoundRings {
	public static final ResourceLocation TEXTURE = ElementalMod.id("textures/effect/sound.png");
	public static final RenderType RENDER_TYPE = RenderType.entityTranslucent(TEXTURE);

	/** A square, three notes and a star. */
	private static final int CELLS = 5;
	private static final int NOTES = 3;
	private static final int STAR = 4;
	/** Widest line per block of distance, so that a ring close to the eyes stays a line. */
	private static final double MAX_WIDTH_PER_BLOCK = 0.02;
	private static final double MAX_SIZE_PER_BLOCK = 0.12;
	private static final double NEAREST = 0.35;
	/** Each layer of a line lies this much closer to the camera than the one below. */
	private static final double LAYER = 0.004;
	private static final int FEWEST_SEGMENTS = 40;
	private static final int MOST_SEGMENTS = 128;
	private static final PoseStack.Pose POSE = new PoseStack().last();

	/** The colors of a sound, from the glow around a line to its core. */
	public enum Tone {
		ROSE(0x8A3DF2, 0xFF5CAB, 0xFFEAF5), DEEP(0x3F1BA6, 0x9550FF, 0xE8D3FF), GOLD(0xE0602E, 0xFFC447, 0xFFF7DA);

		private final int glow;
		private final int body;
		private final int core;

		Tone(int glow, int body, int core) {
			this.glow = glow;
			this.body = body;
			this.core = core;
		}
	}

	private final VertexConsumer out;
	private final Vec3 camera;
	private final Vec3 right;
	private final Vec3 up;
	private float alpha = 1.0f;
	private Tone tone = Tone.ROSE;

	private SoundRings(VertexConsumer out, Camera camera) {
		this.out = out;
		this.camera = camera.getPosition();
		this.right = new Vec3(camera.getLeftVector()).scale(-1.0);
		this.up = new Vec3(camera.getUpVector());
	}

	public static SoundRings in(MultiBufferSource buffers) {
		return new SoundRings(buffers.getBuffer(RENDER_TYPE), Minecraft.getInstance().gameRenderer.getMainCamera());
	}

	/** How solid everything that follows is, 0 to 1. */
	public SoundRings alpha(float newAlpha) {
		alpha = Mth.clamp(newAlpha, 0.0f, 1.0f);
		return this;
	}

	public SoundRings tone(Tone newTone) {
		tone = newTone;
		return this;
	}

	/** Two directions across a way, so that a ring between them faces along it. */
	public static Vec3[] across(Vec3 way) {
		Vec3 side = way.cross(Math.abs(way.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
		return new Vec3[] {side, side.cross(way).normalize()};
	}

	/** A ring that faces a way. The wave is how far its line trembles, in blocks, and the phase moves that along. */
	public void ring(Vec3 center, Vec3 way, double radius, double width, double wave, float phase) {
		Vec3[] sides = across(way);
		int segments = Mth.clamp((int) (radius * 26.0), FEWEST_SEGMENTS, MOST_SEGMENTS);
		Vec3[] line = new Vec3[segments + 1];
		for (int i = 0; i <= segments; i++) {
			double angle = Mth.TWO_PI * i / segments;
			line[i] = center.add(onRing(sides, angle, radius + wave * tremble(angle, phase)));
		}
		line(line, width, true);
	}

	private static Vec3 onRing(Vec3[] sides, double angle, double radius) {
		return sides[0].scale(Math.cos(angle) * radius).add(sides[1].scale(Math.sin(angle) * radius));
	}

	/** From -1 to 1. Whole numbers of waves, or the ring would not close. */
	public static double tremble(double angle, float phase) {
		return 0.6 * Math.sin(9.0 * angle + phase) + 0.4 * Math.sin(14.0 * angle - 1.7 * phase);
	}

	/** Bars like those of an equalizer, that stand on a ring and jump. They point outward, or along the lift if there is one. */
	public void bars(Vec3 center, Vec3 way, double radius, int count, double length, double width, float ticks, int seed, double lift) {
		Vec3[] sides = across(way);
		for (int i = 0; i < count; i++) {
			double angle = Mth.TWO_PI * (i + 0.5) / count;
			Vec3 outward = onRing(sides, angle, 1.0);
			Vec3 foot = center.add(outward.scale(radius));
			bar(foot, outward.scale(1.0 - lift).add(way.scale(lift)).normalize(), length * height(seed + i, ticks), width);
		}
	}

	/** How high a bar stands right now, 0.15 to 1. */
	public static double height(int seed, float ticks) {
		double jump = Math.sin(ticks * (0.7 + 0.5 * WaterBlobs.random(seed, 1)) + 6.0 * WaterBlobs.random(seed, 2));
		return 0.15 + 0.85 * jump * jump;
	}

	/** One bar with a bright tip. */
	public void bar(Vec3 foot, Vec3 way, double length, double width) {
		Vec3 tip = foot.add(way.scale(length));
		streak(foot, tip, width, tone.glow, 0.75f, 0);
		streak(foot.lerp(tip, 0.35), tip, width * 0.8, tone.body, 0.95f, 1);
		streak(foot.lerp(tip, 0.82), tip, width * 0.9, tone.core, 1.0f, 2);
	}

	/** A glowing line through many places, without gaps at its corners. Null breaks it. */
	public void line(Vec3[] places, double width, boolean closed) {
		strip(places, closed, width * 2.7, tone.glow, 0.38f, 0);
		strip(places, closed, width * 1.15, tone.body, 0.95f, 1);
		strip(places, closed, width * 0.45, tone.core, 1.0f, 2);
	}

	private void strip(Vec3[] places, boolean closed, double width, int color, float share, int layer) {
		double nearer = 1.0 - LAYER * layer;
		int solid = FastColor.ARGB32.color(Math.round(255 * alpha * share), color);
		Vec3 last = null;
		Vec3 lastAcross = null;
		for (int i = 0; i < places.length; i++) {
			if (places[i] == null) {
				last = null;
				continue;
			}
			Vec3 before = i > 0 ? places[i - 1] : closed ? places[places.length - 2] : null;
			Vec3 after = i < places.length - 1 ? places[i + 1] : closed ? places[1] : null;
			Vec3 along = (after == null ? places[i] : after).subtract(before == null ? places[i] : before);
			Vec3 place = places[i].subtract(camera).scale(nearer);
			Vec3 across = along.cross(place);
			double distance = place.length();
			if (across.lengthSqr() < 1.0e-8 || distance < NEAREST) {
				last = null;
				continue;
			}
			across = across.normalize().scale(width * Math.min(1.0, MAX_WIDTH_PER_BLOCK * distance / Math.max(1.0e-4, width)));
			if (last != null) {
				vertex(last.subtract(lastAcross), 0.02f, 0.9f, solid);
				vertex(last.add(lastAcross), 0.18f, 0.9f, solid);
				vertex(place.add(across), 0.18f, 0.1f, solid);
				vertex(place.subtract(across), 0.02f, 0.1f, solid);
			}
			last = place;
			lastAcross = across;
		}
	}

	/** A glowing line. */
	public void line(Vec3 from, Vec3 to, double width) {
		streak(from, to, width * 2.7, tone.glow, 0.38f, 0);
		streak(from, to, width * 1.15, tone.body, 0.95f, 1);
		streak(from, to, width * 0.45, tone.core, 1.0f, 2);
	}

	/** A note that faces the camera. The kind can be any number. */
	public void note(Vec3 center, double size, int kind) {
		int cell = 1 + Math.floorMod(kind, NOTES);
		// A darker one behind it, so that it reads before a bright sky too.
		sprite(center.add(right.scale(size * 0.14)).subtract(up.scale(size * 0.14)), size, cell, tone.glow, 0.85f, 0);
		sprite(center, size, cell, tone.body, 1.0f, 1);
		sprite(center, size * 0.98, cell, tone.core, 0.35f, 2);
	}

	/** A flash with four points. */
	public void star(Vec3 center, double size) {
		sprite(center, size * 1.5, STAR, tone.glow, 0.6f, 0);
		sprite(center, size, STAR, tone.body, 1.0f, 1);
		sprite(center, size * 0.55, STAR, tone.core, 1.0f, 2);
	}

	/** A flat piece of something solid, like the bell. */
	public void face(Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color, float share) {
		int solid = FastColor.ARGB32.color(Math.round(255 * alpha * share), color);
		vertex(first.subtract(camera), 0.02f, 0.9f, solid);
		vertex(second.subtract(camera), 0.18f, 0.9f, solid);
		vertex(third.subtract(camera), 0.18f, 0.1f, solid);
		vertex(fourth.subtract(camera), 0.02f, 0.1f, solid);
	}

	private void streak(Vec3 from, Vec3 to, double width, int color, float share, int layer) {
		double nearer = 1.0 - LAYER * layer;
		Vec3 start = from.subtract(camera).scale(nearer);
		Vec3 end = to.subtract(camera).scale(nearer);
		Vec3 middle = start.add(end).scale(0.5);
		Vec3 across = end.subtract(start).cross(middle);
		double distance = middle.length();
		if (across.lengthSqr() < 1.0e-8 || distance < NEAREST) {
			return;
		}
		// Half of the width to each side. Layers keep their share of it, also where it is cut.
		across = across.normalize().scale(width * Math.min(1.0, MAX_WIDTH_PER_BLOCK * distance / Math.max(1.0e-4, width)));
		int solid = FastColor.ARGB32.color(Math.round(255 * alpha * share), color);
		vertex(start.subtract(across), 0.02f, 0.9f, solid);
		vertex(start.add(across), 0.18f, 0.9f, solid);
		vertex(end.add(across), 0.18f, 0.1f, solid);
		vertex(end.subtract(across), 0.02f, 0.1f, solid);
	}

	private void sprite(Vec3 center, double size, int cell, int color, float share, int layer) {
		Vec3 middle = center.subtract(camera).scale(1.0 - LAYER * layer);
		double distance = middle.length();
		double half = Math.min(size, MAX_SIZE_PER_BLOCK * distance);
		if (distance < NEAREST || half < 0.004) {
			return;
		}
		int solid = FastColor.ARGB32.color(Math.round(255 * alpha * share), color);
		Vec3 across = right.scale(half);
		Vec3 along = up.scale(half);
		float left = cell / (float) CELLS;
		float end = (cell + 1) / (float) CELLS;
		vertex(middle.subtract(across).subtract(along), left, 1.0f, solid);
		vertex(middle.add(across).subtract(along), end, 1.0f, solid);
		vertex(middle.add(across).add(along), end, 0.0f, solid);
		vertex(middle.subtract(across).add(along), left, 0.0f, solid);
	}

	private void vertex(Vec3 position, float u, float v, int color) {
		// The normal points up so the game's entity shading leaves everything evenly lit.
		out.addVertex(POSE, (float) position.x, (float) position.y, (float) position.z)
				.setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
				.setNormal(POSE, 0.0f, 1.0f, 0.0f);
	}
}
