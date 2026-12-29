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
 * Paints with ink: strokes of a brush that swell and taper off, wet or dry, splats, and paper. Black ink has a pale rim, so that
 * it can be seen at night too. All ink in the mod looks like this.
 */
public final class InkBrush {
	public static final ResourceLocation TEXTURE = ElementalMod.id("textures/effect/ink_brush.png");
	public static final RenderType RENDER_TYPE = RenderType.entityTranslucent(TEXTURE);

	public static final int INK = 0x16151D;
	public static final int GRAY = 0x55545F;
	public static final int PALE = 0xA9A6A6;
	public static final int PAPER = 0xF5EDDB;
	public static final int SHADE = 0xD9CDB4;
	public static final int RED = 0xD23A22;
	public static final int DARK_RED = 0x8E1F18;

	/** What is in the picture, from its top. */
	private static final int WET = 0;
	private static final int DRY = 1;
	private static final int SHAPES = 2;
	private static final int WASH = 3;
	private static final int SPLAT = 0;
	private static final int DOT = 1;
	private static final int LEAF = 2;
	private static final int SQUARE = 3;
	private static final float EDGE = 0.002f;

	/** Each layer lies this much closer to the camera than the one below. */
	private static final double LAYER = 0.0035;
	/** Widest stroke per block of distance, so that one close to the eyes does not hide everything. */
	private static final double MAX_WIDTH_PER_BLOCK = 0.16;
	private static final double NEAREST = 0.3;
	private static final double RIM = 0.045;
	public static final float USUAL_RIM = 0.6f;
	private static final PoseStack.Pose POSE = new PoseStack().last();

	private final VertexConsumer out;
	private final Vec3 camera;
	private final Vec3 right;
	private final Vec3 up;
	private float alpha = 1.0f;
	private float rim = USUAL_RIM;

	private InkBrush(VertexConsumer out, Camera camera) {
		this.out = out;
		this.camera = camera.getPosition();
		this.right = new Vec3(camera.getLeftVector()).scale(-1.0);
		this.up = new Vec3(camera.getUpVector());
	}

	public static InkBrush in(MultiBufferSource buffers) {
		return new InkBrush(buffers.getBuffer(RENDER_TYPE), Minecraft.getInstance().gameRenderer.getMainCamera());
	}

	/** How solid everything that follows is, 0 to 1. */
	public InkBrush alpha(float newAlpha) {
		alpha = Mth.clamp(newAlpha, 0.0f, 1.0f);
		return this;
	}

	/** How strong the pale rim around black strokes is, 0 to 1. */
	public InkBrush rim(float newRim) {
		rim = newRim;
		return this;
	}

	public Vec3 camera() {
		return camera;
	}

	/** To the right on the screen. */
	public Vec3 right() {
		return right;
	}

	/** How hard the brush is pressed along a stroke, from 0 at its start to 1 at its end. */
	public static double press(double share, int seed) {
		double start = 0.4 + 0.6 * smooth(share * 6.0);
		double end = 1.0 - 0.96 * smooth((share - 0.62) / 0.38);
		return start * end * (0.9 + 0.1 * Math.sin(share * 11.0 + seed));
	}

	public static double smooth(double share) {
		double inside = Mth.clamp(share, 0.0, 1.0);
		return inside * inside * (3.0 - 2.0 * inside);
	}

	/** Places on a curve that leaves the first and reaches the last one, and is pulled by those between. */
	public static Vec3[] curve(Vec3 first, Vec3 second, Vec3 third, Vec3 last, int count) {
		Vec3[] way = new Vec3[count];
		for (int i = 0; i < count; i++) {
			double t = i / (count - 1.0);
			double back = 1.0 - t;
			way[i] = first.scale(back * back * back).add(second.scale(3.0 * back * back * t)).add(third.scale(3.0 * back * t * t)).add(last.scale(t * t * t));
		}
		return way;
	}

	/** One stroke in ink, with a rim and lighter hairs in it. */
	public void stroke(Vec3[] way, double width, int seed) {
		stroke(way, width, INK, seed);
	}

	public void stroke(Vec3[] way, double width, int color, int seed) {
		stroke(way, width, color, seed, 0);
	}

	/** A stroke that lies further to the front than others on the same thing. */
	public void stroke(Vec3[] way, double width, int color, int seed, int layer) {
		double[] widths = new double[way.length];
		for (int i = 0; i < way.length; i++) {
			widths[i] = 0.5 * width * press(i / (way.length - 1.0), seed);
		}
		if (color == INK && rim > 0.0f) {
			ribbon(way, widths, Math.min(RIM, 0.2 * width), PAPER, rim, WET, layer);
		}
		ribbon(way, widths, 0.0, color, 1.0f, WET, layer + 1);
		if (width > 0.16) {
			ribbon(way, widths, -0.12 * width, color == INK ? GRAY : color == RED ? DARK_RED : PALE, 0.55f, DRY, layer + 2);
		}
	}

	/** Paper with an edge of ink, for the bodies of what is painted. Half of the width at each place. */
	public void body(Vec3[] way, double[] widths, double edge, int layer) {
		ribbon(way, widths, edge, INK, 1.0f, WET, layer);
		ribbon(way, widths, 0.0, PAPER, 1.0f, WET, layer + 1);
	}

	/** A plain ribbon that faces the camera. Half of the width at each place, and what comes on top of that. */
	public void ribbon(Vec3[] way, double[] widths, double more, int color, float share, int row, int layer) {
		double nearer = 1.0 - LAYER * layer;
		int solid = solid(color, share);
		float along = 0.0f;
		float scale = perBlock(widths, more);
		Vec3 last = null;
		Vec3 lastAcross = null;
		for (int i = 0; i < way.length; i++) {
			Vec3 before = way[Math.max(0, i - 1)];
			Vec3 after = way[Math.min(way.length - 1, i + 1)];
			Vec3 place = way[i].subtract(camera).scale(nearer);
			Vec3 across = after.subtract(before).cross(place);
			double distance = place.length();
			if (across.lengthSqr() < 1.0e-10 || distance < NEAREST) {
				last = null;
				continue;
			}
			double half = widths[i] <= 0.0 ? 0.0 : Math.max(0.0, widths[i] + more);
			across = across.normalize().scale(Math.min(half, MAX_WIDTH_PER_BLOCK * distance));
			if (last != null) {
				float next = along + scale * (float) way[i].distanceTo(way[i - 1]);
				strip(last, lastAcross, place, across, along, next, row, solid);
				along = next;
			}
			last = place;
			lastAcross = across;
		}
	}

	/** A stroke that lies flat on something. The normal says which way that faces. */
	public void flat(Vec3[] way, Vec3 normal, double width, int color, float share, boolean dry, int seed, int layer) {
		double[] widths = new double[way.length];
		for (int i = 0; i < way.length; i++) {
			widths[i] = 0.5 * width * press(i / (way.length - 1.0), seed);
		}
		flat(way, normal, widths, color, share, dry, layer);
	}

	public void flat(Vec3[] way, Vec3 normal, double[] widths, int color, float share, boolean dry, int layer) {
		double nearer = 1.0 - LAYER * layer;
		int solid = solid(color, share);
		float along = 0.0f;
		float scale = perBlock(widths, 0.0);
		for (int i = 1; i < way.length; i++) {
			Vec3 first = across(way, i - 1, normal).scale(widths[i - 1]);
			Vec3 second = across(way, i, normal).scale(widths[i]);
			float next = along + scale * (float) way[i].distanceTo(way[i - 1]);
			strip(way[i - 1].subtract(camera).scale(nearer), first.scale(nearer), way[i].subtract(camera).scale(nearer), second.scale(nearer), along, next, dry ? DRY : WET, solid);
			along = next;
		}
	}

	private static Vec3 across(Vec3[] way, int i, Vec3 normal) {
		return way[Math.min(way.length - 1, i + 1)].subtract(way[Math.max(0, i - 1)]).cross(normal).normalize();
	}

	/** How often the picture repeats in a block, so that its pixels stay square. */
	private static float perBlock(double[] widths, double more) {
		double widest = 0.02;
		for (double width : widths) {
			widest = Math.max(widest, width + more);
		}
		return (float) (1.0 / (8.0 * widest));
	}

	private void strip(Vec3 last, Vec3 lastAcross, Vec3 place, Vec3 across, float from, float to, int row, int color) {
		float top = row / 4.0f + EDGE;
		float low = (row + 1) / 4.0f - EDGE;
		vertex(last.subtract(lastAcross), from, low, color);
		vertex(last.add(lastAcross), from, top, color);
		vertex(place.add(across), to, top, color);
		vertex(place.subtract(across), to, low, color);
	}

	/** A splat that faces the camera. */
	public void splat(Vec3 center, double size, int color, int seed, int layer) {
		sprite(center, size, WaterBlobs.random(seed, 3) * Mth.TWO_PI, SPLAT, color, 1.0f, layer);
	}

	public void dot(Vec3 center, double size, int color, int layer) {
		sprite(center, size, 0.0, DOT, color, 1.0f, layer);
	}

	public void drop(Vec3 center, double size, int color) {
		sprite(center, size, 0.0, SQUARE, color, 1.0f, 0);
	}

	private void sprite(Vec3 center, double size, double turn, int shape, int color, float share, int layer) {
		Vec3 middle = center.subtract(camera).scale(1.0 - LAYER * layer);
		if (middle.length() < NEAREST) {
			return;
		}
		double half = Math.min(size, MAX_WIDTH_PER_BLOCK * middle.length());
		plate(middle, right.scale(half * Math.cos(turn)).add(up.scale(half * Math.sin(turn))), up.scale(half * Math.cos(turn)).subtract(right.scale(half * Math.sin(turn))), shape, solid(color, share));
	}

	/** A splat that lies on the ground, a hand above it. */
	public void puddle(Vec3 center, double size, double turn, int color, float share, boolean round) {
		Vec3 side = new Vec3(Math.cos(turn) * size, 0.0, Math.sin(turn) * size);
		plate(center.subtract(camera), side, new Vec3(-side.z, 0.0, side.x), round ? DOT : SPLAT, solid(color, share));
	}

	/** A leaf that goes from one place to another. */
	public void leaf(Vec3 from, Vec3 to, double width, int color, int layer) {
		double nearer = 1.0 - LAYER * layer;
		Vec3 middle = from.add(to).scale(0.5).subtract(camera).scale(nearer);
		Vec3 along = to.subtract(from).scale(0.5);
		Vec3 across = along.cross(middle);
		if (across.lengthSqr() > 1.0e-9 && middle.length() > NEAREST) {
			plate(middle, along, across.normalize().scale(width * 0.5), LEAF, solid(color, 1.0f));
		}
	}

	private void plate(Vec3 middle, Vec3 side, Vec3 above, int shape, int color) {
		float left = shape / 4.0f + EDGE;
		float end = (shape + 1) / 4.0f - EDGE;
		float top = SHAPES / 4.0f + EDGE;
		float low = (SHAPES + 1) / 4.0f - EDGE;
		vertex(middle.subtract(side).subtract(above), left, low, color);
		vertex(middle.add(side).subtract(above), end, low, color);
		vertex(middle.add(side).add(above), end, top, color);
		vertex(middle.subtract(side).add(above), left, top, color);
	}

	/** A plain piece of paper or anything else that is flat. */
	public void face(Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color, float share) {
		float left = SQUARE / 4.0f + 0.06f;
		float end = 0.94f;
		float top = SHAPES / 4.0f + 0.06f;
		float low = (SHAPES + 1) / 4.0f - 0.06f;
		int solid = solid(color, share);
		vertex(first.subtract(camera), left, low, solid);
		vertex(second.subtract(camera), end, low, solid);
		vertex(third.subtract(camera), end, top, solid);
		vertex(fourth.subtract(camera), left, top, solid);
	}

	/** A solid surface that goes from one tone at its lower edge to another at its upper one. */
	public void blend(Vec3 lowFirst, Vec3 lowSecond, Vec3 topSecond, Vec3 topFirst, int low, int top, int layer) {
		double nearer = 1.0 - LAYER * layer;
		float left = SQUARE / 4.0f + 0.06f;
		float up = SHAPES / 4.0f + 0.06f;
		float down = (SHAPES + 1) / 4.0f - 0.06f;
		vertex(lowFirst.subtract(camera).scale(nearer), left, down, solid(low, 1.0f));
		vertex(lowSecond.subtract(camera).scale(nearer), 0.94f, down, solid(low, 1.0f));
		vertex(topSecond.subtract(camera).scale(nearer), 0.94f, up, solid(top, 1.0f));
		vertex(topFirst.subtract(camera).scale(nearer), left, up, solid(top, 1.0f));
	}

	/** A thin wash between a lower and an upper edge, each with a tone of its own. The start says where in the picture it begins. */
	public void wash(Vec3 lowFirst, Vec3 lowSecond, Vec3 topSecond, Vec3 topFirst, int color, float lowShare, float topShare, float from, float to, int layer) {
		double nearer = 1.0 - LAYER * layer;
		float top = WASH / 4.0f + EDGE;
		float low = 1.0f - EDGE;
		vertex(lowFirst.subtract(camera).scale(nearer), from, low, solid(color, lowShare));
		vertex(lowSecond.subtract(camera).scale(nearer), to, low, solid(color, lowShare));
		vertex(topSecond.subtract(camera).scale(nearer), to, top, solid(color, topShare));
		vertex(topFirst.subtract(camera).scale(nearer), from, top, solid(color, topShare));
	}

	private int solid(int color, float share) {
		return FastColor.ARGB32.color(Math.round(255 * alpha * share), color);
	}

	private void vertex(Vec3 position, float u, float v, int color) {
		// The normal points up so the game's entity shading leaves everything evenly lit.
		out.addVertex(POSE, (float) position.x, (float) position.y, (float) position.z)
				.setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
				.setNormal(POSE, 0.0f, 1.0f, 0.0f);
	}
}
