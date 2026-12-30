package com.elementalmod.client.render;

import com.elementalmod.ElementalMod;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;

/**
 * Paints with ink: strokes of a real brush that start round and wet and run dry at their end, splats, and paper. By day ink is
 * plain black, and in the dark it gets a thin pale rim, or nobody would see it. All ink in the mod looks like this.
 *
 * <p>Everything is drawn in the order in which it is painted, so whatever lies on something else has to come after it.
 */public final class InkBrush {
	public static final ResourceLocation TEXTURE = ElementalMod.id("textures/effect/ink_brush.png");
	/** Like see-through entities, but smooth, and never sorted, which tore holes into whatever lies on top of something else. */
	public static final RenderType RENDER_TYPE = new RenderType("elementalmod_ink", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 65536, false, false, () -> {
		SmoothTexture.load(TEXTURE);
		RenderType.entityTranslucent(TEXTURE).setupRenderState();
		// The game has just switched the smoothing off.
		SmoothTexture.smooth(TEXTURE);
	}, () -> RenderType.entityTranslucent(TEXTURE).clearRenderState()) {
	};
	public static final int INK = 0x16151D;
	/** Ink in which single hairs show. */
	public static final int GRAY = 0x35333F;
	public static final int PALE = 0xA9A6A6;
	public static final int PAPER = 0xF5EDDB;
	public static final int SHADE = 0xD9CDB4;
	public static final int RED = 0xD23A22;
	public static final int DARK_RED = 0x8E1F18;

	/** What is in the picture, in eighths from its top. The shapes and the paper take two of them. */
	private static final int SOLID = 0;
	private static final int DRY = 1;
	private static final int SHAPES = 2;
	/** Three strokes from their start to their end. */
	private static final int STROKES = 4;
	private static final int WASH = 7;
	private static final float ROWS = 8.0f;
	private static final int SPLAT = 0;
	private static final int DOT = 1;
	private static final int LEAF = 2;
	private static final int SHEET = 3;
	private static final float EDGE = 0.002f;
	/** A line fills only this part of its row. */
	private static final double FILLED = 0.87;
	/** Where the round start of a stroke is over, and where its hairs begin to run dry. And how long both are, in widths of the stroke. */
	private static final float STARTED = 0.085f;
	private static final float DRYING = 0.45f;
	private static final double START_LENGTH = 0.68;
	private static final double END_LENGTH = 6.0;
	/** Below so many widths a stroke is only a dab. */
	private static final double SHORT = 2.6;
	/** Each layer lies this much closer to the camera than the one below. */
	private static final double LAYER = 0.0035;
	/** Widest stroke per block of distance, so that one close to the eyes does not hide everything. */
	private static final double MAX_WIDTH_PER_BLOCK = 0.16;
	private static final double NEAREST = 0.3;
	private static final double RIM = 0.04;
	public static final float USUAL_RIM = 0.9f;
	private static final PoseStack.Pose POSE = new PoseStack().last();

	private final VertexConsumer out;
	private final Vec3 camera;
	private final Vec3 right;
	private final Vec3 up;
	private float alpha = 1.0f;
	private float rim = USUAL_RIM;
	/** How much of the rim the darkness around calls for, 0 to 1. */
	private final float gloom;

	private InkBrush(VertexConsumer out, Camera camera) {
		this.out = out;
		this.camera = camera.getPosition();
		this.right = new Vec3(camera.getLeftVector()).scale(-1.0);
		this.up = new Vec3(camera.getUpVector());
		ClientLevel level = Minecraft.getInstance().level;
		this.gloom = level == null ? 1.0f : Mth.clamp((13.0f - level.getRawBrightness(BlockPos.containing(this.camera), level.getSkyDarken())) / 7.0f, 0.12f, 1.0f);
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

	/** How much ink needs a pale rim to be seen, from hardly any by day to 1 in the dark. */
	public float gloom() {
		return gloom;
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

	/** How wide a real stroke is along its way. The picture itself brings the round start and the dry end. */
	private static double[] pressed(int count, double width, int seed) {
		double[] half = new double[count];
		for (int i = 0; i < count; i++) {
			double share = i / (count - 1.0);
			half[i] = 0.5 * width * (0.88 + 0.12 * Math.sin(share * 7.0 + seed * 1.7)) * (1.0 - 0.3 * smooth((share - 0.55) / 0.45));
		}
		return half;
	}

	private static double[] wider(double[] half, double more) {
		double[] wide = new double[half.length];
		for (int i = 0; i < half.length; i++) {
			wide[i] = half[i] + more;
		}
		return wide;
	}

	private static int pictureOf(int seed) {
		return STROKES + Math.floorMod(seed, 3);
	}

	/** One stroke in ink that faces the camera. */
	public void stroke(Vec3[] way, double width, int seed) {
		stroke(way, width, INK, seed);
	}

	public void stroke(Vec3[] way, double width, int color, int seed) {
		stroke(way, width, color, seed, 0);
	}

	/** A stroke that lies further to the front than others on the same thing. */
	public void stroke(Vec3[] way, double width, int color, int seed, int layer) {
		if (way.length > 1) {
			paint(way, null, pressed(way.length, width, seed), color, seed, layer);
		}
	}

	/** A stroke of a real brush that lies flat on something. The normal says which way that faces. */
	public void flatStroke(Vec3[] way, Vec3 normal, double width, int color, int seed, int layer) {
		if (way.length > 1) {
			paint(way, normal, pressed(way.length, width, seed), color, seed, layer);
		}
	}

	private void paint(Vec3[] way, @Nullable Vec3 normal, double[] half, int color, int seed, int layer) {
		int picture = pictureOf(seed);
		double widest = widest(half);
		float shine = color == INK ? rim * gloom : rim;
		if (shine > 0.0f) {
			picture(way, normal, wider(half, Math.min(RIM * (1.0 + 1.5 * gloom), 0.35 * widest)), PAPER, shine, picture, layer);
		}
		picture(way, normal, half, color, 1.0f, picture, layer + 1);
	}

	/** Lays one of the three painted strokes along a way: its start and its end keep their shape, however long it is. */
	private void picture(Vec3[] way, @Nullable Vec3 normal, double[] half, int color, float share, int row, int layer) {
		double[] far = new double[way.length];
		for (int i = 1; i < way.length; i++) {
			far[i] = far[i - 1] + way[i].distanceTo(way[i - 1]);
		}
		double all = far[way.length - 1];
		if (all < 1.0e-4) {
			return;
		}
		double width = 2.0 * widest(half);
		if (all < SHORT * width) {
			dab(way, normal, all, 0.5 * width, color, share, layer);
			return;
		}
		double start = Math.min(START_LENGTH * width, 0.25 * all);
		double end = all - Math.min(END_LENGTH * width, 0.55 * all);
		double[] breaks = {start * 0.15, start * 0.4, start, end};
		List<Vec3> places = new ArrayList<>();
		List<Double> widths = new ArrayList<>();
		List<Float> along = new ArrayList<>();
		for (int i = 0; i < way.length; i++) {
			if (i > 0) {
				for (double at : breaks) {
					if (at > far[i - 1] + 1.0e-4 && at < far[i] - 1.0e-4) {
						double between = (at - far[i - 1]) / (far[i] - far[i - 1]);
						places.add(way[i - 1].lerp(way[i], between));
						widths.add(Mth.lerp(between, half[i - 1], half[i]));
						along.add(place(at, start, end, all));
					}
				}
			}
			places.add(way[i]);
			widths.add(half[i]);
			along.add(place(far[i], start, end, all));
		}
		int solid = solid(color, share);
		lay(places.toArray(Vec3[]::new), normal, widths.stream().mapToDouble(Double::doubleValue).toArray(), along, row, i -> solid, layer);
	}

	/** A short stroke is only a dab: round, and heavier where the brush came down. */
	private void dab(Vec3[] way, @Nullable Vec3 normal, double all, double half, int color, float share, int layer) {
		Vec3 along = way[way.length - 1].subtract(way[0]).scale(1.0 / all);
		// As long as it is wide at least.
		double more = 0.35 * half;
		Vec3[] places = new Vec3[15];
		double[] widths = new double[places.length];
		for (int i = 0; i < places.length; i++) {
			double at = i / (places.length - 1.0);
			double far = at * (way.length - 1);
			int before = Math.min(way.length - 2, (int) far);
			places[i] = way[before].lerp(way[before + 1], far - before).add(along.scale(more * (2.0 * at - 1.0)));
			widths[i] = Math.max(0.001, half * Math.sqrt(1.0 - (2.0 * at - 1.0) * (2.0 * at - 1.0)) * (1.08 - 0.3 * at));
		}
		int solid = solid(color, share);
		lay(places, normal, widths, repeated(places, widths), SOLID, i -> solid, layer);
	}

	private static float place(double far, double start, double end, double all) {
		double at = far <= start ? STARTED * far / start : far < end ? Mth.lerp((far - start) / (end - start), STARTED, DRYING) : Mth.lerp((far - end) / Math.max(1.0e-6, all - end), DRYING, 1.0);
		return Mth.clamp((float) at, EDGE, 1.0f - EDGE);
	}

	/** Paper with an edge of ink, for the bodies of what is painted. Half of the width at each place. */
	public void body(Vec3[] way, double[] widths, double edge, int layer) {
		ribbon(way, widths, edge, INK, 1.0f, SOLID, layer);
		ribbon(way, widths, 0.0, PAPER, 1.0f, SOLID, layer + 1);
	}

	/** A plain ribbon that faces the camera, solid (0) or dry (1). Half of the width at each place, and what comes on top of that. */
	public void ribbon(Vec3[] way, double[] widths, double more, int color, float share, int row, int layer) {
		double[] half = new double[widths.length];
		for (int i = 0; i < half.length; i++) {
			half[i] = widths[i] <= 0.0 ? 0.0 : Math.max(0.0, widths[i] + more);
		}
		int solid = solid(color, share);
		lay(way, i -> null, half, repeated(way, half), row, i -> solid, layer);
	}

	/** A line that lies flat on something and gets thinner toward its ends. The normal says which way that faces. */
	public void flat(Vec3[] way, Vec3 normal, double width, int color, float share, boolean dry, int seed, int layer) {
		double[] widths = new double[way.length];
		for (int i = 0; i < way.length; i++) {
			widths[i] = 0.5 * width * press(i / (way.length - 1.0), seed);
		}
		flat(way, normal, widths, color, share, dry, layer);
	}

	public void flat(Vec3[] way, Vec3 normal, double[] widths, int color, float share, boolean dry, int layer) {
		int solid = solid(color, share);
		lay(way, normal, widths, repeated(way, widths), dry ? DRY : SOLID, i -> solid, layer);
	}

	/** A long track on the ground. Each place has a strength of its own, and says how far along the track it is, so that nothing swims. */
	public void track(Vec3[] way, Vec3[] normals, double[] widths, float[] strengths, double[] far, double width, int color, boolean dry, int layer) {
		List<Float> along = new ArrayList<>();
		for (double at : far) {
			along.add((float) (at / (ROWS * width)));
		}
		lay(way, i -> normals[i], widths, along, dry ? DRY : SOLID, i -> solid(color, strengths[i]), layer);
	}

	private static double widest(double[] half) {
		double widest = 0.01;
		for (double width : half) {
			widest = Math.max(widest, width);
		}
		return widest;
	}

	/** The picture again and again, so that it keeps its shape. */
	private static List<Float> repeated(Vec3[] way, double[] half) {
		float scale = (float) (1.0 / (2.0 * ROWS * widest(half)));
		List<Float> along = new ArrayList<>();
		float at = 0.0f;
		for (int i = 0; i < way.length; i++) {
			at += i == 0 ? 0.0f : scale * (float) way[i].distanceTo(way[i - 1]);
			along.add(at);
		}
		return along;
	}

	private void lay(Vec3[] way, @Nullable Vec3 normal, double[] half, List<Float> along, int row, IntUnaryOperator colors, int layer) {
		lay(way, i -> normal, half, along, row, colors, layer);
	}

	/** Lays a row of the picture along a way. Where there is no normal it faces the camera. */
	private void lay(Vec3[] way, IntFunction<Vec3> normals, double[] half, List<Float> along, int row, IntUnaryOperator colors, int layer) {
		double nearer = 1.0 - LAYER * layer;
		Vec3 last = null;
		Vec3 lastAcross = null;
		for (int i = 0; i < way.length; i++) {
			Vec3 normal = normals.apply(i);
			Vec3 place = way[i].subtract(camera).scale(nearer);
			Vec3 across = way[Math.min(way.length - 1, i + 1)].subtract(way[Math.max(0, i - 1)]).cross(normal == null ? place : normal);
			double distance = place.length();
			if (across.lengthSqr() < 1.0e-12 || normal == null && distance < NEAREST) {
				if (normal == null || lastAcross == null) {
					last = null;
					continue;
				}
				across = lastAcross;
			}
			double wide = half[i] / FILLED;
			across = across.normalize().scale(normal == null ? Math.min(wide, MAX_WIDTH_PER_BLOCK * distance) : wide);
			if (last != null) {
				strip(last, lastAcross, place, across, along.get(i - 1), along.get(i), row, colors.applyAsInt(i - 1), colors.applyAsInt(i));
			}
			last = place;
			lastAcross = across;
		}
	}

	private void strip(Vec3 last, Vec3 lastAcross, Vec3 place, Vec3 across, float from, float to, int row, int lastColor, int color) {
		float top = row / ROWS + EDGE;
		float low = (row + 1) / ROWS - EDGE;
		vertex(last.subtract(lastAcross), from, low, lastColor);
		vertex(last.add(lastAcross), from, top, lastColor);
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
		sprite(center, size, 0.0, DOT, color, 1.0f, 0);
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

	/** A splat on whatever faces the way of the normal. */
	public void stain(Vec3 center, Vec3 side, Vec3 above, int color, float share, int layer) {
		plate(center.subtract(camera).scale(1.0 - LAYER * layer), side, above, SPLAT, solid(color, share));
	}
	/** A round drop on whatever faces the way of the normal. */
	public void round(Vec3 center, Vec3 side, Vec3 above, int color, float share, int layer) {
		plate(center.subtract(camera).scale(1.0 - LAYER * layer), side, above, DOT, solid(color, share));
	}

	/** One piece of a sheet of paper. The left, the top and the size say which part of it. */
	public void sheet(Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, float left, float top, float size, int color) {
		float from = (SHEET + 0.02f + 0.96f * left) / 4.0f;
		float to = from + 0.24f * size;
		float low = (SHAPES + 0.04f + 1.92f * top) / ROWS;
		float up = low - 1.92f * size / ROWS;
		if (up < (float) SHAPES / ROWS) {
			up = low;
			low = up + 1.92f * size / ROWS;
		}
		int solid = solid(color, 1.0f);
		vertex(first.subtract(camera), from, low, solid);
		vertex(second.subtract(camera), to, low, solid);
		vertex(third.subtract(camera), to, up, solid);
		vertex(fourth.subtract(camera), from, up, solid);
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
		float top = SHAPES / ROWS + EDGE;
		float low = (SHAPES + 2) / ROWS - EDGE;
		vertex(middle.subtract(side).subtract(above), left, low, color);
		vertex(middle.add(side).subtract(above), end, low, color);
		vertex(middle.add(side).add(above), end, top, color);
		vertex(middle.subtract(side).add(above), left, top, color);
	}

	/** A plain piece of paper or anything else that is flat. */
	public void face(Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color, float share) {
		float left = SHEET / 4.0f + 0.01f;
		float end = 0.99f;
		float top = SHAPES / ROWS + 0.01f;
		float low = (SHAPES + 2) / ROWS - 0.01f;
		int solid = solid(color, share);
		vertex(first.subtract(camera), left, low, solid);
		vertex(second.subtract(camera), end, low, solid);
		vertex(third.subtract(camera), end, top, solid);
		vertex(fourth.subtract(camera), left, top, solid);
	}

	/** A solid surface that goes from one tone at its lower edge to another at its upper one. */
	public void blend(Vec3 lowFirst, Vec3 lowSecond, Vec3 topSecond, Vec3 topFirst, int low, int top, int layer) {
		double nearer = 1.0 - LAYER * layer;
		float left = SHEET / 4.0f + 0.01f;
		float up = SHAPES / ROWS + 0.01f;
		float down = (SHAPES + 2) / ROWS - 0.01f;
		vertex(lowFirst.subtract(camera).scale(nearer), left, down, solid(low, 1.0f));
		vertex(lowSecond.subtract(camera).scale(nearer), 0.99f, down, solid(low, 1.0f));
		vertex(topSecond.subtract(camera).scale(nearer), 0.99f, up, solid(top, 1.0f));
		vertex(topFirst.subtract(camera).scale(nearer), left, up, solid(top, 1.0f));
	}

	/** A thin wash between a lower and an upper edge, each with a tone of its own. The start says where in the picture it begins. */
	public void wash(Vec3 lowFirst, Vec3 lowSecond, Vec3 topSecond, Vec3 topFirst, int color, float lowShare, float topShare, float from, float to, int layer) {
		double nearer = 1.0 - LAYER * layer;
		float top = WASH / ROWS + EDGE;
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
