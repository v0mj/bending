package com.elementalmod.client.render;

import com.elementalmod.ElementalMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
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
 * Draws water as a crowd of flat, pixel-cut puffs that face the camera, each in its own shade of the
 * biome's water color. All bent water in the mod looks like this.
 */
public final class WaterBlobs {
	public static final ResourceLocation TEXTURE = ElementalMod.id("textures/effect/water_blob.png");
	public static final RenderType RENDER_TYPE = RenderType.entityTranslucent(TEXTURE);

	private static final int SHAPES = 4;
	private static final int DROP_SHAPE = 3;
	private static final int ALPHA = 222;
	/** Keeps the water readable at night. */
	private static final int MIN_BLOCK_LIGHT = 10;
	/** Largest radius per block of distance to the camera, so water passing close never fills the screen. */
	private static final float MAX_RADIUS_PER_BLOCK = 0.1f;
	/** Red, green and blue factors on the water color, then how much white is mixed in. */
	private static final float[][] SHADES = {
			{0.62f, 0.64f, 0.84f, 0.0f},
			{0.78f, 0.84f, 1.00f, 0.0f},
			{0.95f, 1.00f, 1.08f, 0.0f},
			{0.70f, 1.05f, 0.92f, 0.0f},
			{1.25f, 0.90f, 1.05f, 0.0f},
			{1.00f, 1.20f, 1.12f, 0.06f},
			{1.00f, 1.25f, 1.12f, 0.24f},
	};
	/** The same for blood: from nearly black to a bright red, and never pink. */
	private static final int BLOOD = 0xB4121F;
	private static final float[][] BLOOD_SHADES = {
			{0.40f, 0.30f, 0.55f, 0.0f},
			{0.58f, 0.40f, 0.60f, 0.0f},
			{0.76f, 0.60f, 0.75f, 0.0f},
			{0.92f, 0.90f, 0.90f, 0.0f},
			{1.12f, 1.40f, 1.20f, 0.0f},
			{1.30f, 2.60f, 1.70f, 0.0f},
	};
	private static final float[] BLOOD_FOAM = {1.42f, 5.20f, 2.90f, 0.0f};
	/** The same for lava, from its dark crust to where it is hottest. */
	private static final int LAVA = 0xFFFFFF;
	private static final float[][] LAVA_SHADES = {
			{0.20f, 0.09f, 0.09f, 0.0f},
			{0.42f, 0.11f, 0.07f, 0.0f},
			{0.70f, 0.17f, 0.05f, 0.0f},
			{0.90f, 0.30f, 0.05f, 0.0f},
			{1.00f, 0.47f, 0.08f, 0.0f},
			{1.00f, 0.68f, 0.17f, 0.0f},
			{1.00f, 0.86f, 0.42f, 0.0f},
	};
	private static final float[] LAVA_FOAM = {1.00f, 0.95f, 0.66f, 0.0f};
	private static final float[] FOAM = {1.00f, 1.25f, 1.12f, 0.6f};
	private static final float[] DEEP = {0.22f, 0.26f, 0.42f, 0.0f};
	private static final PoseStack.Pose POSE = new PoseStack().last();

	private final VertexConsumer out;
	private final Vec3 camera;
	private final Vec3 right;
	private final Vec3 up;
	private final int color;
	private int light;
	private final float[][] shades;
	private final float[] foam;
	private int alpha = ALPHA;
	private float closeLimit = MAX_RADIUS_PER_BLOCK;

	private WaterBlobs(VertexConsumer out, Camera camera, int color, int light, float[][] shades, float[] foam) {
		this.out = out;
		this.camera = camera.getPosition();
		this.right = new Vec3(camera.getLeftVector()).scale(-1.0);
		this.up = new Vec3(camera.getUpVector());
		this.color = color;
		this.light = light;
		this.shades = shades;
		this.foam = foam;
	}

	/** Starts drawing water. Takes its color and light from the given place. */
	public static WaterBlobs at(MultiBufferSource buffers, Vec3 place) {
		Minecraft client = Minecraft.getInstance();
		BlockPos pos = BlockPos.containing(place);
		return new WaterBlobs(buffers.getBuffer(RENDER_TYPE), client.gameRenderer.getMainCamera(),
				BiomeColors.getAverageWaterColor(client.level, pos), lightAt(client, pos), SHADES, FOAM);
	}

	/** The same for blood, which has the same color everywhere. */
	public static WaterBlobs blood(MultiBufferSource buffers, Vec3 place) {
		Minecraft client = Minecraft.getInstance();
		return new WaterBlobs(buffers.getBuffer(RENDER_TYPE), client.gameRenderer.getMainCamera(), BLOOD, lightAt(client, BlockPos.containing(place)), BLOOD_SHADES, BLOOD_FOAM);
	}

	/** The same for lava, which shines by itself and cannot be seen through. */
	public static WaterBlobs lava(MultiBufferSource buffers) {
		WaterBlobs lava = new WaterBlobs(buffers.getBuffer(RENDER_TYPE), Minecraft.getInstance().gameRenderer.getMainCamera(), LAVA, LightTexture.FULL_BRIGHT, LAVA_SHADES, LAVA_FOAM);
		lava.alpha(255);
		return lava;
	}

	/** A steady random number from 0 to 1. The same seed and channel always give the same one. */
	public static float random(int seed, int channel) {
		int hash = seed * 0x9E3779B9 + channel * 0x85EBCA6B;
		hash = (hash ^ hash >>> 15) * 0x2C1B3C6D;
		hash = (hash ^ hash >>> 12) * 0x297A2D39;
		return ((hash ^ hash >>> 15) >>> 8) / (float) (1 << 24);
	}

	/** A direction that spreads evenly over a ball as the index runs from 0 to count. */
	public static Vec3 onBall(int index, int count) {
		double height = 1.0 - 2.0 * (index + 0.5) / count;
		double around = index * 2.399963;
		double ring = Math.sqrt(1.0 - height * height);
		return new Vec3(Math.cos(around) * ring, height, Math.sin(around) * ring);
	}

	/** The following puffs shine by themselves. */
	public WaterBlobs glowing() {
		light = LightTexture.FULL_BRIGHT;
		return this;
	}

	/** How solid the following puffs are, 0 to 255. */
	public void alpha(int newAlpha) {
		alpha = newAlpha;
	}

	/** How large the following puffs may get close to the camera, as radius per block of distance. */
	public void closeLimit(float newLimit) {
		closeLimit = newLimit;
	}

	/** How large a puff of this radius really gets at a place. */
	public float limited(Vec3 center, float radius) {
		return Math.min(radius, closeLimit * (float) center.distanceTo(camera));
	}

	/** One puff. The seed picks its shape and shade, so keep it the same while the puff lives. */
	public void blob(Vec3 center, float radius, int seed) {
		draw(center, radius, seed, (int) (random(seed, 0) * DROP_SHAPE), shadeOf(seed));
	}

	/** One puff of a chosen shade, from 0 for the darkest to 1 for the lightest, for bodies that need light and shadow. */
	public void shaded(Vec3 center, float radius, int seed, float lightness) {
		float t = Mth.clamp(lightness, 0.0f, 1.0f);
		if (shades != SHADES) {
			draw(center, radius, seed, (int) (random(seed, 0) * DROP_SHAPE), shades[Math.round(t * (shades.length - 1))]);
			return;
		}
		draw(center, radius, seed, (int) (random(seed, 0) * DROP_SHAPE),
				new float[] {Mth.lerp(t, 0.42f, 1.0f), Mth.lerp(t, 0.46f, 1.25f), Mth.lerp(t, 0.68f, 1.12f), 0.72f * t * t * t});
	}

	/** One puff in one of the darker shades, for thin threads that would look like beads otherwise. */
	public void dark(Vec3 center, float radius, int seed) {
		draw(center, radius, seed, DROP_SHAPE, shades[(int) (random(seed / 6, 1) * 3)]);
	}

	/** One pale puff, for water that breaks. */
	public void foam(Vec3 center, float radius, int seed) {
		draw(center, radius, seed, (int) (random(seed, 0) * DROP_SHAPE), foam);
	}

	/** One dark puff, for an eye or a shadow. */
	public void deep(Vec3 center, float radius, int seed) {
		draw(center, radius, seed, (int) (random(seed, 0) * DROP_SHAPE), DEEP);
	}

	/** One small square drop. */
	public void drop(Vec3 center, float radius, int seed) {
		draw(center, radius, seed, DROP_SHAPE, shadeOf(seed));
	}

	private float[] shadeOf(int seed) {
		return shades[(int) (random(seed, 1) * shades.length)];
	}

	private void draw(Vec3 center, float radius, int seed, int shape, float[] colors) {
		Vec3 position = center.subtract(camera);
		radius = limited(center, radius);
		if (radius < 0.002f) {
			return;
		}
		int shade = shade(colors);
		boolean mirrored = random(seed, 2) < 0.5f;
		float left = (shape + (mirrored ? 1 : 0)) / (float) SHAPES;
		float end = (shape + (mirrored ? 0 : 1)) / (float) SHAPES;
		Vec3 sideways = right.scale(radius);
		Vec3 upward = up.scale(radius);
		vertex(position.subtract(sideways).subtract(upward), left, 1.0f, shade);
		vertex(position.add(sideways).subtract(upward), end, 1.0f, shade);
		vertex(position.add(sideways).add(upward), end, 0.0f, shade);
		vertex(position.subtract(sideways).add(upward), left, 0.0f, shade);
	}

	private void vertex(Vec3 position, float u, float v, int shade) {
		// The normal points up so the game's entity shading leaves the puffs evenly lit.
		out.addVertex(POSE, (float) position.x, (float) position.y, (float) position.z)
				.setColor(shade).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
				.setNormal(POSE, 0.0f, 1.0f, 0.0f);
	}

	private int shade(float[] shade) {
		return FastColor.ARGB32.color(alpha,
				channel(FastColor.ARGB32.red(color), shade[0], shade[3]),
				channel(FastColor.ARGB32.green(color), shade[1], shade[3]),
				channel(FastColor.ARGB32.blue(color), shade[2], shade[3]));
	}

	private static int channel(int value, float factor, float white) {
		return Math.round(Mth.lerp(white, Math.min(255.0f, value * factor), 255.0f));
	}

	private static int lightAt(Minecraft client, BlockPos pos) {
		int light = LevelRenderer.getLightColor(client.level, pos);
		// Water that touches the ground may have its middle inside of a block, where it is dark.
		int above = LevelRenderer.getLightColor(client.level, pos.above());
		return LightTexture.pack(Math.max(Math.max(LightTexture.block(light), LightTexture.block(above)), MIN_BLOCK_LIGHT),
				Math.max(LightTexture.sky(light), LightTexture.sky(above)));
	}
}
