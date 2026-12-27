package com.elementalmod.client.render;

import com.elementalmod.ElementalMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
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

/**
 * Draws wind as flat, pixel-cut dashes that chase each other along lines of flow. Air has no color of
 * its own, so it wears the color of the sky above it: pale blue by day, golden at sunset, dusky at night.
 */
public final class WindStrands {
	public static final ResourceLocation TEXTURE = ElementalMod.id("textures/effect/wind_dash.png");
	public static final RenderType RENDER_TYPE = RenderType.entityTranslucent(TEXTURE);

	/** Rows of the texture: three dashes, then a square for flecks. */
	private static final int ROWS = 4;
	private static final int DASH_SHAPES = 3;
	private static final float FLECK_WIDTH = 0.25f;
	private static final int ALPHA = 225;
	/** Share of dashes that are missing, so that a strand has gaps. */
	private static final float GAPS = 0.12f;
	/** Largest width per block of distance to the camera. */
	private static final float MAX_WIDTH_PER_BLOCK = 0.075f;
	private static final double NEAREST = 0.3;
	private static final int MIN_BLOCK_LIGHT = 11;
	/** How much white is in a dash, from the palest down to darker than the sky, which stands out against it. */
	private static final float[] WHITE = {1.0f, 0.94f, 0.82f, 0.6f, 0.25f, -0.2f};
	private static final int ALL_SHADES = WHITE.length;
	private static final PoseStack.Pose POSE = new PoseStack().last();

	private final VertexConsumer out;
	private final Vec3 camera;
	private final Vec3 right;
	private final Vec3 up;
	private final Vec3 sky;
	private final int light;
	private float alpha = 1.0f;
	private int firstShade;
	private int shades = ALL_SHADES;

	private WindStrands(VertexConsumer out, Camera camera, Vec3 sky, int light) {
		this.out = out;
		this.camera = camera.getPosition();
		this.right = new Vec3(camera.getLeftVector()).scale(-1.0);
		this.up = new Vec3(camera.getUpVector());
		this.sky = sky;
		this.light = light;
	}

	/** Starts drawing wind. Takes its light from the given place. */
	public static WindStrands at(MultiBufferSource buffers, Vec3 place) {
		Minecraft client = Minecraft.getInstance();
		BlockPos pos = BlockPos.containing(place);
		int light = LevelRenderer.getLightColor(client.level, pos);
		return new WindStrands(buffers.getBuffer(RENDER_TYPE), client.gameRenderer.getMainCamera(), skyColor(client.level, place),
				LightTexture.pack(Math.max(LightTexture.block(light), MIN_BLOCK_LIGHT), LightTexture.sky(light)));
	}

	private static Vec3 skyColor(ClientLevel level, Vec3 place) {
		Vec3 sky = level.getSkyColor(place, 1.0f);
		float[] glow = level.effects().getSunriseColor(level.getTimeOfDay(1.0f), 1.0f);
		if (glow != null) {
			sky = sky.lerp(new Vec3(glow[0], glow[1], glow[2]), glow[3] * 0.85);
		}
		// Never black, or it could not be seen at night.
		return new Vec3(Math.max(sky.x, 0.34), Math.max(sky.y, 0.42), Math.max(sky.z, 0.62));
	}

	/** How solid the following dashes are, 0 to 1. */
	public WindStrands alpha(float newAlpha) {
		alpha = Mth.clamp(newAlpha, 0.0f, 1.0f);
		return this;
	}

	/** The following dashes are only the pale ones. */
	public WindStrands pale() {
		return shades(0, 3);
	}

	/** The following dashes are only the ones that stand out against a bright sky. */
	public WindStrands deep() {
		return shades(3, 3);
	}

	public WindStrands mixed() {
		return shades(0, ALL_SHADES);
	}

	private WindStrands shades(int first, int count) {
		firstShade = first;
		shades = count;
		return this;
	}

	/** One flat dash from one point to another. The seed picks its shape and shade. */
	public void dash(Vec3 from, Vec3 to, float width, int seed) {
		Vec3 middle = from.add(to).scale(0.5).subtract(camera);
		double distance = middle.length();
		if (distance < NEAREST) {
			return;
		}
		Vec3 across = to.subtract(from).cross(middle);
		// A dash that points at the camera has no side to show.
		across = across.lengthSqr() < 1.0e-8 ? right : across.normalize();
		Vec3 side = across.scale(0.5 * Math.min(width, MAX_WIDTH_PER_BLOCK * distance));
		Vec3 a = from.subtract(camera);
		Vec3 b = to.subtract(camera);
		int shape = (int) (WaterBlobs.random(seed, 0) * DASH_SHAPES);
		boolean mirrored = WaterBlobs.random(seed, 2) < 0.5f;
		float top = (shape + (mirrored ? 1 : 0)) / (float) ROWS;
		float bottom = (shape + (mirrored ? 0 : 1)) / (float) ROWS;
		int color = shade(WHITE[firstShade + (int) (WaterBlobs.random(seed, 1) * shades)]);
		quad(a.subtract(side), b.subtract(side), b.add(side), a.add(side), 1.0f, top, bottom, color);
	}

	/** Dashes that run along a path, from the share where it starts to the share where it ends. */
	public void strand(Path path, float start, float end, int dashes, float width, float flow, int seed) {
		int passed = Mth.floor(flow);
		for (int slot = -1; slot < dashes; slot++) {
			// Every dash keeps its number while it travels, and with it its shade and size.
			int id = seed + (slot - passed) * 31;
			if (WaterBlobs.random(id, 3) < GAPS) {
				continue;
			}
			float share = (slot + flow - passed) / dashes;
			float from = Math.max(share, start);
			float to = Math.min(share + (0.6f + 0.55f * WaterBlobs.random(id, 4)) / dashes, end);
			if (to - from > 0.12f / dashes) {
				dash(path.at(from), path.at(to), width * (0.45f + 0.55f * WaterBlobs.random(id, 5)), id);
			}
		}
	}

	/** One small square of any color, for the bits that wind picks up. */
	public void fleck(Vec3 center, float radius, int color) {
		Vec3 middle = center.subtract(camera);
		double size = Math.min(radius, 0.04 * middle.length());
		Vec3 sideways = right.scale(size);
		Vec3 upward = up.scale(size);
		quad(middle.subtract(sideways).subtract(upward), middle.add(sideways).subtract(upward), middle.add(sideways).add(upward),
				middle.subtract(sideways).add(upward), FLECK_WIDTH, 0.75f, 1.0f, FastColor.ARGB32.color(Math.round(255 * alpha), color));
	}

	private void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float end, float top, float bottom, int color) {
		vertex(a, 0.0f, bottom, color);
		vertex(b, end, bottom, color);
		vertex(c, end, top, color);
		vertex(d, 0.0f, top, color);
	}

	private void vertex(Vec3 position, float u, float v, int color) {
		// The normal points up so the game's entity shading leaves the dashes evenly lit.
		out.addVertex(POSE, (float) position.x, (float) position.y, (float) position.z)
				.setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
				.setNormal(POSE, 0.0f, 1.0f, 0.0f);
	}

	private int shade(float white) {
		return FastColor.ARGB32.color(Math.round(ALPHA * alpha), channel(sky.x, white), channel(sky.y, white), channel(sky.z, white));
	}

	private static int channel(double value, float white) {
		return (int) Math.round(255.0 * (white < 0.0f ? value * (1.0f + white) : Mth.lerp(white, value, 1.0)));
	}

	/** A line of flow, from 0 to 1. */
	@FunctionalInterface
	public interface Path {
		Vec3 at(float share);
	}
}
