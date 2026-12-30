package com.elementalmod.client.render;

import com.elementalmod.ElementalMod;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import java.util.Arrays;
import java.util.function.IntFunction;

/**
 * Lays the pictures that shadow and time are made of: as sprites, as plates that face any way, and as ribbons. Whatever is drawn
 * later lies on top. The pictures come from tools/draw_shadow_time.py.
 */
public final class PictureBrush {
	/** The shapes of shadow. All of them are white and get their color here. */
	public static final int BLOB = 0;
	public static final int WISP = 1;
	public static final int POOL = 3;
	public static final int HAND = 4;
	public static final int EYE = 5;
	public static final int CORONA = 7;
	public static final int GLOW = 9;
	/** The shapes of time. Those of gold have their own color. */
	public static final int DIAL = 0;
	public static final int HALO = 1;
	public static final int HOUR = 2;
	public static final int MINUTE = 3;
	public static final int SECOND = 4;
	public static final int GEAR = 5;
	public static final int COG = 6;
	public static final int LIGHT = 7;
	public static final int STAR = 8;
	public static final int BACK = 9;
	public static final int RING = 10;
	/** In both. */
	public static final int SOLID = 11;
	/** The bands. The first is a claw for shadow, and drawn out light for time. The second is smoke, or the rim of a clock. */
	public static final int CLAW = 0;
	public static final int STREAK = 0;
	public static final int SMOKE = 1;
	public static final int TICKS = 1;
	public static final int LINE = 2;
	public static final int PLAIN = 3;

	public static final int WHITE = 0xFFFFFF;
	private static final float EDGE = 0.003f;
	private static final double NEAREST = 0.25;
	private static final RenderType[] SHADOW = types("shadow");
	private static final RenderType[] TIME = types("time");

	private final MultiBufferSource buffers;
	private final RenderType[] types;
	private final Vec3 camera;
	private final Vec3 right;
	private final Vec3 up;
	private VertexConsumer out;
	private boolean glows;
	private float alpha = 1.0f;

	private PictureBrush(MultiBufferSource buffers, RenderType[] types) {
		Camera view = Minecraft.getInstance().gameRenderer.getMainCamera();
		this.buffers = buffers;
		this.types = types;
		this.camera = view.getPosition();
		this.right = new Vec3(view.getLeftVector()).scale(-1.0);
		this.up = new Vec3(view.getUpVector());
	}

	public static PictureBrush shadow(MultiBufferSource buffers) {
		return new PictureBrush(buffers, SHADOW);
	}

	public static PictureBrush time(MultiBufferSource buffers) {
		return new PictureBrush(buffers, TIME);
	}

	/** One that covers what is behind it, and one that only adds light. */
	private static RenderType[] types(String name) {
		ResourceLocation texture = ElementalMod.id("textures/effect/" + name + ".png");
		RenderType[] types = new RenderType[2];
		for (int i = 0; i < 2; i++) {
			boolean glow = i == 1;
			types[i] = new RenderType("elementalmod_" + name + (glow ? "_glow" : ""), DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 65536, false, false, () -> {
				SmoothTexture.load(texture);
				RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
				RenderSystem.setShaderTexture(0, texture);
				SmoothTexture.smooth(texture);
				blend(glow);
				RenderSystem.depthMask(false);
				RenderSystem.disableCull();
			}, PictureBrush::clear) {
			};
		}
		return types;
	}

	static void blend(boolean glow) {
		RenderSystem.enableBlend();
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, glow ? GlStateManager.DestFactor.ONE : GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
				GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
	}

	static void clear() {
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
	}

	public Vec3 camera() {
		return camera;
	}

	/** To the right on the screen, and up on it. */
	public Vec3 right() {
		return right;
	}

	public Vec3 up() {
		return up;
	}

	public MultiBufferSource buffers() {
		return buffers;
	}

	/** What follows covers whatever is behind it. */
	public PictureBrush solid() {
		glows = false;
		out = null;
		return this;
	}

	/** What follows only adds light. */
	public PictureBrush glow() {
		glows = true;
		out = null;
		return this;
	}

	/** How strong everything that follows is, 0 to 1. */
	public PictureBrush alpha(float newAlpha) {
		alpha = Mth.clamp(newAlpha, 0.0f, 1.0f);
		return this;
	}

	/** A shape that faces the camera. */
	public void sprite(Vec3 center, double size, double turn, int shape, int color, float share) {
		if (center.distanceToSqr(camera) < NEAREST * NEAREST) {
			return;
		}
		double cos = Math.cos(turn) * size;
		double sin = Math.sin(turn) * size;
		plate(center, right.scale(cos).add(up.scale(sin)), up.scale(cos).subtract(right.scale(sin)), shape, color, share);
	}

	/** A shape that lies level, with its upper end toward a direction in degrees, like that of a player. */
	public void flat(Vec3 center, double size, float facing, int shape, int color, float share) {
		Vec3 above = Vec3.directionFromRotation(0.0f, facing).scale(size);
		plate(center, new Vec3(-above.z, 0.0, above.x), above, shape, color, share);
	}

	/** A shape in the plane of two directions, which reach from its middle to its right and its upper edge. */
	public void plate(Vec3 center, Vec3 side, Vec3 above, int shape, int color, float share) {
		float inside = shape == SOLID ? 0.05f : EDGE;
		float left = shape % 4 / 4.0f + inside;
		float end = shape % 4 / 4.0f + 0.25f - inside;
		float top = shape / 4 / 4.0f + inside;
		float low = shape / 4 / 4.0f + 0.25f - inside;
		int solid = tone(color, share);
		vertex(center.subtract(side).subtract(above), left, low, solid);
		vertex(center.add(side).subtract(above), end, low, solid);
		vertex(center.add(side).add(above), end, top, solid);
		vertex(center.subtract(side).add(above), left, top, solid);
	}

	/** The same shape turned clockwise around its middle, in radians. */
	public void turned(Vec3 center, Vec3 side, Vec3 above, double angle, int shape, int color, float share) {
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		plate(center, side.scale(cos).subtract(above.scale(sin)), above.scale(cos).add(side.scale(sin)), shape, color, share);
	}

	/** A smooth surface without a picture, that goes from one tone at its first edge to another at the edge across. */
	public void face(Vec3 lowFirst, Vec3 lowSecond, Vec3 topSecond, Vec3 topFirst, int low, float lowShare, int top, float topShare) {
		int first = tone(low, lowShare);
		int second = tone(top, topShare);
		vertex(lowFirst, 0.8f, 0.7f, first);
		vertex(lowSecond, 0.95f, 0.7f, first);
		vertex(topSecond, 0.95f, 0.55f, second);
		vertex(topFirst, 0.8f, 0.55f, second);
	}

	/** One of the bands along a way that faces the camera. It has a half width at each place, and fades from one share to another. */
	public void ribbon(Vec3[] way, double[] half, int band, float from, float to, int color, float firstShare, float lastShare) {
		ribbon(way, half, null, band, from, to, color, firstShare, lastShare);
	}

	/** One of the bands along a way that lies on something. The normals say which way that faces. */
	public void ribbon(Vec3[] way, double[] half, @Nullable IntFunction<Vec3> normals, int band, float from, float to, int color, float firstShare, float lastShare) {
		// The band next to it must not shine through at the edge.
		float inside = band == PLAIN ? 0.02f : band == LINE ? 0.005f : 0.001f;
		float top = 0.75f + band / 16.0f + inside;
		float low = 0.75f + (band + 1) / 16.0f - inside;
		Vec3 lastAcross = null;
		for (int i = 0; i < way.length; i++) {
			Vec3 along = way[Math.min(way.length - 1, i + 1)].subtract(way[Math.max(0, i - 1)]);
			Vec3 across = along.cross(normals == null ? way[i].subtract(camera) : normals.apply(i));
			across = across.lengthSqr() < 1.0e-10 ? lastAcross == null ? Vec3.ZERO : lastAcross : across.normalize();
			if (i > 0 && lastAcross != null) {
				float before = (i - 1) / (way.length - 1.0f);
				float now = i / (way.length - 1.0f);
				int first = tone(color, Mth.lerp(before, firstShare, lastShare));
				int second = tone(color, Mth.lerp(now, firstShare, lastShare));
				vertex(way[i - 1].subtract(lastAcross.scale(half[i - 1])), Mth.lerp(before, from, to), low, first);
				vertex(way[i - 1].add(lastAcross.scale(half[i - 1])), Mth.lerp(before, from, to), top, first);
				vertex(way[i].add(across.scale(half[i])), Mth.lerp(now, from, to), top, second);
				vertex(way[i].subtract(across.scale(half[i])), Mth.lerp(now, from, to), low, second);
			}
			lastAcross = across;
		}
	}

	/** The same half width everywhere. */
	public static double[] wide(int count, double half) {
		double[] widths = new double[count];
		Arrays.fill(widths, half);
		return widths;
	}

	/** Places on a curve that leaves the first and reaches the last one, and is pulled by those between. */
	public static Vec3[] curve(Vec3 first, Vec3 second, Vec3 third, Vec3 last, int count) {
		return InkBrush.curve(first, second, third, last, count);
	}

	/** Goes from 0 to 1 and shoots a little past it on the way. */
	public static float pop(float share) {
		float rest = Mth.clamp(share, 0.0f, 1.0f) - 1.0f;
		return 1.0f + rest * rest * (2.7f * rest + 1.7f);
	}

	public static float smooth(float share) {
		float inside = Mth.clamp(share, 0.0f, 1.0f);
		return inside * inside * (3.0f - 2.0f * inside);
	}

	private int tone(int color, float share) {
		return FastColor.ARGB32.color(Math.round(255 * alpha * Mth.clamp(share, 0.0f, 1.0f)), color);
	}

	private void vertex(Vec3 place, float u, float v, int color) {
		if (out == null) {
			out = buffers.getBuffer(types[glows ? 1 : 0]);
		}
		out.addVertex((float) (place.x - camera.x), (float) (place.y - camera.y), (float) (place.z - camera.z)).setUv(u, v).setColor(color);
	}
}
