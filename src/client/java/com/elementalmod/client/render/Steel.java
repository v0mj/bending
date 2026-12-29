package com.elementalmod.client.render;

import com.elementalmod.ElementalMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws bent metal: plates, bands, cables and sparks. Every face mirrors a made-up sky with a bright line at the horizon, so
 * it flashes whenever it turns. Metal can also glow, from dark red to almost white. All metal in the mod looks like this.
 *
 * <p>Shapes are drawn with a pose whose origin is the camera. Bands, cables and sparks take places in the world.
 */
public final class Steel {
	public static final ResourceLocation TEXTURE = ElementalMod.id("textures/effect/steel.png");
	public static final RenderType RENDER_TYPE = RenderType.entityCutoutNoCull(TEXTURE);
	/** For what fades away. It has to be drawn after everything solid. */
	public static final RenderType FADING_TYPE = RenderType.entityTranslucent(TEXTURE);

	public static final int RIVETED = 0;
	public static final int BAND = 1;
	private static final int CABLE = 2;
	public static final int WHITE = 3;
	public static final int PLAIN = 4;
	private static final float CELLS = 5.0f;

	/** What a face mirrors, from straight below over the horizon to straight above. */
	private static final float[] MIRROR_AT = {-1.0f, -0.35f, -0.06f, 0.05f, 0.18f, 0.55f, 1.0f};
	private static final int[] MIRRORED = {0x3E4450, 0x4C5563, 0x596576, 0xF6FBFF, 0xC3D2E2, 0x8FA2B8, 0x6C7F96};
	private static final float[] HEAT_AT = {0.0f, 0.3f, 0.6f, 0.85f, 1.0f};
	private static final int[] HEATS = {0x5A1410, 0xC32E14, 0xFF7A1E, 0xFFC648, 0xFFF6D2};
	private static final double MAX_WIDTH_PER_BLOCK = 0.02;
	private static final double NEAREST = 0.3;
	private static final PoseStack.Pose FLAT = new PoseStack().last();

	private final VertexConsumer out;
	private final Vec3 camera;
	private int light = LightTexture.FULL_BRIGHT;
	private float heat;
	/** How hot it is at its top, between two heights in the world. */
	private float heatAbove;
	private double bottom;
	private double top = 1.0;
	private float alpha = 1.0f;

	private Steel(VertexConsumer out, Camera camera) {
		this.out = out;
		this.camera = camera.getPosition();
	}

	public static Steel in(MultiBufferSource buffers) {
		return new Steel(buffers.getBuffer(RENDER_TYPE), Minecraft.getInstance().gameRenderer.getMainCamera());
	}

	public static Steel fading(MultiBufferSource buffers) {
		return new Steel(buffers.getBuffer(FADING_TYPE), Minecraft.getInstance().gameRenderer.getMainCamera());
	}

	/** Everything after this has the light of a place. */
	public Steel lit(Vec3 place) {
		light = LevelRenderer.getLightColor(Minecraft.getInstance().level, BlockPos.containing(place));
		return this;
	}

	/** How hot everything after this is, from 0 for cold steel to 1 for almost white. */
	public Steel heat(float newHeat) {
		return heat(newHeat, newHeat, 0.0, 1.0);
	}

	/** Hotter at one end than at the other, between two heights in the world. */
	public Steel heat(float below, float above, double newBottom, double newTop) {
		heat = Mth.clamp(below, 0.0f, 1.0f);
		heatAbove = Mth.clamp(above, 0.0f, 1.0f);
		bottom = newBottom;
		top = newTop;
		return this;
	}

	public Steel alpha(float newAlpha) {
		alpha = Mth.clamp(newAlpha, 0.0f, 1.0f);
		return this;
	}

	/** Moves a pose from the camera to a place in the world. */
	public void moveTo(PoseStack pose, Vec3 place) {
		pose.translate(place.x - camera.x, place.y - camera.y, place.z - camera.z);
	}

	/** A box around the current place. */
	public void box(PoseStack pose, float width, float height, float depth, int cell) {
		float[] half = {-height / 2.0f, width / 2.0f, depth / 2.0f};
		loft(pose, new float[][] {half, {-half[0], half[1], half[2]}}, cell);
	}

	/** A shape along the up axis with corners. Each section is its height, half its width and half its depth. */
	public void loft(PoseStack pose, float[][] sections, int cell) {
		Vector3f[] below = corners(pose, sections[0]);
		quad(below[3], below[2], below[1], below[0], cell);
		for (int i = 1; i < sections.length; i++) {
			Vector3f[] above = corners(pose, sections[i]);
			for (int side = 0; side < 4; side++) {
				int next = (side + 1) % 4;
				quad(above[side], above[next], below[next], below[side], cell);
			}
			below = above;
		}
		quad(below[0], below[1], below[2], below[3], cell);
	}

	private static Vector3f[] corners(PoseStack pose, float[] section) {
		float y = section[0];
		float x = section[1];
		float z = section[2];
		Vector3f[] corners = {new Vector3f(-x, y, z), new Vector3f(x, y, z), new Vector3f(x, y, -z), new Vector3f(-x, y, -z)};
		for (Vector3f corner : corners) {
			pose.last().pose().transformPosition(corner);
		}
		return corners;
	}

	/** A splinter: long, thin and sharp at both ends. */
	public void splinter(PoseStack pose, float length, float width) {
		loft(pose, new float[][] {{-0.5f * length, 0.0f, 0.0f}, {-0.12f * length, 0.5f * width, 0.26f * width}, {0.5f * length, 0.0f, 0.0f}}, WHITE);
	}

	/** Four corners in a circle, seen from the camera. The first two are the upper edge. */
	private void quad(Vector3f first, Vector3f second, Vector3f third, Vector3f fourth, int cell) {
		Vector3f normal = new Vector3f(third).sub(first).cross(new Vector3f(second).sub(fourth));
		if (normal.lengthSquared() < 1.0e-12f) {
			return;
		}
		normal.normalize();
		if (normal.dot(first) > 0.0f) {
			normal.negate();
		}
		vertex(first, cell, 0.0f, 0.0f, normal);
		vertex(second, cell, 1.0f, 0.0f, normal);
		vertex(third, cell, 1.0f, 1.0f, normal);
		vertex(fourth, cell, 0.0f, 1.0f, normal);
	}

	/** A flat band through many places in the world. Across is from its middle to its edge at each of them. */
	public void band(Vec3[] places, Vec3[] across) {
		band(places, across, BAND);
	}

	public void band(Vec3[] places, Vec3[] across, int cell) {
		for (int i = 1; i < places.length; i++) {
			if (places[i] == null || places[i - 1] == null) {
				continue;
			}
			float left = (i - 1) % 4 / 4.0f;
			Vector3f a = seen(places[i - 1].add(across[i - 1]));
			Vector3f b = seen(places[i].add(across[i]));
			Vector3f c = seen(places[i].subtract(across[i]));
			Vector3f d = seen(places[i - 1].subtract(across[i - 1]));
			Vector3f normal = new Vector3f(c).sub(a).cross(new Vector3f(b).sub(d));
			if (normal.lengthSquared() < 1.0e-12f) {
				continue;
			}
			normal.normalize();
			if (normal.dot(a) > 0.0f) {
				normal.negate();
			}
			vertex(a, cell, left, 0.0f, normal);
			vertex(b, cell, left + 0.25f, 0.0f, normal);
			vertex(c, cell, left + 0.25f, 1.0f, normal);
			vertex(d, cell, left, 1.0f, normal);
		}
	}

	/** A twisted cable through many places in the world. It always shows its broad side. */
	public void cable(Vec3[] places, double width) {
		double run = 0.0;
		for (int i = 1; i < places.length; i++) {
			Vec3 start = places[i - 1].subtract(camera);
			Vec3 end = places[i].subtract(camera);
			double length = end.subtract(start).length();
			double next = run + length;
			strip(start, end, width, CABLE, (float) (run * 3.0 % 1.0) * 0.5f, 0.5f);
			run = next;
		}
	}

	/** A bright streak, for sparks and edges that glow. */
	public void streak(Vec3 from, Vec3 to, double width) {
		strip(from.subtract(camera), to.subtract(camera), width, WHITE, 0.0f, 1.0f);
	}

	private void strip(Vec3 start, Vec3 end, double width, int cell, float left, float wide) {
		Vec3 middle = start.add(end).scale(0.5);
		Vec3 across = end.subtract(start).cross(middle);
		double distance = middle.length();
		if (across.lengthSqr() < 1.0e-10 || distance < NEAREST) {
			return;
		}
		across = across.normalize().scale(width * Math.min(1.0, MAX_WIDTH_PER_BLOCK * distance / Math.max(1.0e-4, width)));
		// It is lit like the side of something round.
		Vector3f normal = middle.scale(-1.0).normalize().add(0.0, 0.55, 0.0).normalize().toVector3f();
		vertex(start.add(across).toVector3f(), cell, left, 0.0f, normal);
		vertex(end.add(across).toVector3f(), cell, left + wide, 0.0f, normal);
		vertex(end.subtract(across).toVector3f(), cell, left + wide, 1.0f, normal);
		vertex(start.subtract(across).toVector3f(), cell, left, 1.0f, normal);
	}

	private Vector3f seen(Vec3 place) {
		return place.subtract(camera).toVector3f();
	}

	private void vertex(Vector3f place, int cell, float u, float v, Vector3f normal) {
		// The way from the eye, thrown back by the face.
		Vector3f way = new Vector3f(place).normalize();
		float back = way.y - 2.0f * way.dot(normal) * normal.y;
		int color = ramp(back, MIRROR_AT, MIRRORED);
		float hot = heat == heatAbove ? heat : (float) Mth.clampedLerp(heat, heatAbove, (place.y + camera.y - bottom) / (top - bottom));
		if (hot > 0.0f) {
			color = glowing(color, hot);
		}
		int shown = hot > 0.12f ? LightTexture.FULL_BRIGHT : light;
		// The normal points up so the game's entity shading leaves everything evenly lit.
		out.addVertex(FLAT, place.x, place.y, place.z).setColor(FastColor.ARGB32.color(Math.round(255 * alpha), color & 0xFFFFFF))
				.setUv((cell + Mth.lerp(u, 0.004f, 0.996f)) / CELLS, Mth.lerp(v, 0.004f, 0.996f)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(shown)
				.setNormal(FLAT, 0.0f, 1.0f, 0.0f);
	}

	/** Hot metal goes dark first, and then its own light takes over. Bright steel mixed with red turns pink, and with orange it looks like wood. */
	private static int glowing(int color, float heat) {
		float share = Mth.clamp((heat - 0.05f) / 0.33f, 0.0f, 1.0f);
		share *= share * (3.0f - 2.0f * share);
		float kept = (1.0f - share) * (1.0f - share);
		int light = ramp(heat, HEAT_AT, HEATS);
		// What it mirrors still shows in the glow.
		float shine = share * (0.72f + 0.42f * FastColor.ARGB32.green(color) / 255.0f);
		return FastColor.ARGB32.color(255,
				Math.min(255, Math.round(FastColor.ARGB32.red(color) * kept + FastColor.ARGB32.red(light) * shine)),
				Math.min(255, Math.round(FastColor.ARGB32.green(color) * kept + FastColor.ARGB32.green(light) * shine)),
				Math.min(255, Math.round(FastColor.ARGB32.blue(color) * kept + FastColor.ARGB32.blue(light) * shine)));
	}

	private static int ramp(float at, float[] places, int[] colors) {
		for (int i = 1; i < places.length; i++) {
			if (at <= places[i]) {
				return FastColor.ARGB32.lerp(Mth.clamp((at - places[i - 1]) / (places[i] - places[i - 1]), 0.0f, 1.0f), 0xFF000000 | colors[i - 1], 0xFF000000 | colors[i]);
			}
		}
		return colors[colors.length - 1];
	}
}
