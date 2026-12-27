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

/**
 * Draws wind as a crowd of soft, pixel-cut puffs that face the camera and show through, each in its own
 * pale tone of mint, ice or cream. Close together they are a cloud, apart they are rings and trails of
 * small balls of air. All wind in the mod looks like this.
 */
public final class WindPuffs {
	public static final ResourceLocation TEXTURE = ElementalMod.id("textures/effect/wind_puff.png");
	public static final RenderType RENDER_TYPE = RenderType.entityTranslucent(TEXTURE);

	/** Three puffs, then a square for bits of the ground. */
	private static final int CELLS = 4;
	private static final int PUFFS = 3;
	private static final int ALPHA = 176;
	/** Largest radius per block of distance to the camera, so wind passing close never fills the screen. */
	private static final float MAX_RADIUS_PER_BLOCK = 0.1f;
	private static final double NEAREST = 0.35;
	private static final int MIN_BLOCK_LIGHT = 10;
	/** The first ones are the palest, the last ones stand out against snow and a bright sky. */
	private static final int[] TONES = {0xFFFFFF, 0xEDF8F6, 0xECEEE4, 0xDAF2EC, 0xC8E9E2, 0xC2E3EA, 0xBCD8E0};
	private static final int PALE = 4;
	private static final PoseStack.Pose POSE = new PoseStack().last();

	private final VertexConsumer out;
	private final Vec3 camera;
	private final Vec3 right;
	private final Vec3 up;
	private int light;
	private float alpha = 1.0f;
	private int tint;
	private float tintShare;
	private int firstTone;
	private int tones = TONES.length;

	private WindPuffs(VertexConsumer out, Camera camera, int light) {
		this.out = out;
		this.camera = camera.getPosition();
		this.right = new Vec3(camera.getLeftVector()).scale(-1.0);
		this.up = new Vec3(camera.getUpVector());
		this.light = light;
	}

	/** Starts drawing wind. Takes its light from the given place. */
	public static WindPuffs at(MultiBufferSource buffers, Vec3 place) {
		Minecraft client = Minecraft.getInstance();
		BlockPos pos = BlockPos.containing(place);
		int here = LevelRenderer.getLightColor(client.level, pos);
		int above = LevelRenderer.getLightColor(client.level, pos.above());
		return new WindPuffs(buffers.getBuffer(RENDER_TYPE), client.gameRenderer.getMainCamera(),
				LightTexture.pack(Math.max(LightTexture.block(here), MIN_BLOCK_LIGHT), Math.max(LightTexture.sky(here), LightTexture.sky(above))));
	}

	/** How solid the following puffs are, 0 to 1. */
	public WindPuffs alpha(float newAlpha) {
		alpha = Mth.clamp(newAlpha, 0.0f, 1.0f);
		return this;
	}

	/** The following puffs are only the pale ones. */
	public WindPuffs pale() {
		return tones(0, PALE);
	}

	/** The following puffs are only the ones with more color. */
	public WindPuffs deep() {
		return tones(PALE - 1, TONES.length - PALE + 1);
	}

	public WindPuffs mixed() {
		return tones(0, TONES.length);
	}

	/** The following puffs take on this much of another color, for wind that carries water or fire. */
	public WindPuffs tint(int color, float share) {
		tint = color;
		tintShare = share;
		return this;
	}

	/** The following puffs shine by themselves. */
	public WindPuffs glowing() {
		light = LightTexture.FULL_BRIGHT;
		return this;
	}

	private WindPuffs tones(int first, int count) {
		firstTone = first;
		tones = count;
		return this;
	}

	/** One puff. The seed picks its shape and tone, so keep it the same while the puff lives. */
	public void puff(Vec3 center, float radius, int seed) {
		Vec3 middle = center.subtract(camera);
		double distance = middle.length();
		double size = Math.min(radius, MAX_RADIUS_PER_BLOCK * distance);
		if (distance < NEAREST || size < 0.002) {
			return;
		}
		boolean mirrored = WaterBlobs.random(seed, 2) < 0.5f;
		int shape = (int) (WaterBlobs.random(seed, 0) * PUFFS);
		int tone = FastColor.ARGB32.lerp(tintShare, TONES[firstTone + (int) (WaterBlobs.random(seed, 1) * tones)], tint);
		quad(middle, size, (shape + (mirrored ? 1 : 0)) / (float) CELLS, (shape + (mirrored ? 0 : 1)) / (float) CELLS,
				FastColor.ARGB32.color(Math.round(ALPHA * alpha), tone));
	}

	/**
	 * Puffs that travel along a path one behind the other, from the share where it starts to the share
	 * where it ends. They grow at the start and shrink at the end, unless the path is a closed ring.
	 */
	public void strand(Path path, float start, float end, int puffs, float radius, float flow, int seed) {
		int passed = Mth.floor(flow);
		boolean ring = start == 0.0f && end == 1.0f && path.at(0.0f).distanceToSqr(path.at(1.0f)) < 1.0e-4;
		for (int slot = 0; slot < puffs; slot++) {
			// Every puff keeps its number while it travels, and with it its tone and size. In a ring none may
			// change when the count starts over.
			int id = seed + 31 * (ring ? Math.floorMod(slot - passed, puffs) : slot - passed);
			float share = (slot + flow - passed) / puffs;
			if (share < start || share > end) {
				continue;
			}
			float size = radius * (0.75f + 0.5f * WaterBlobs.random(id, 5));
			if (!ring) {
				size *= Math.min(1.0f, 0.35f + puffs * 0.35f * Math.min(share - start, end - share));
			}
			puff(path.at(share).add((WaterBlobs.random(id, 6) - 0.5) * 0.6 * radius, (WaterBlobs.random(id, 7) - 0.5) * 0.6 * radius,
					(WaterBlobs.random(id, 8) - 0.5) * 0.6 * radius), size, id);
		}
	}

	/** One small square of any color, for the bits that wind picks up. */
	public void fleck(Vec3 center, float radius, int color) {
		Vec3 middle = center.subtract(camera);
		quad(middle, Math.min(radius, 0.04 * middle.length()), PUFFS / (float) CELLS, 1.0f, FastColor.ARGB32.color(Math.round(255 * alpha), color));
	}

	private void quad(Vec3 middle, double size, float left, float end, int color) {
		Vec3 across = right.scale(size);
		Vec3 along = up.scale(size);
		vertex(middle.subtract(across).subtract(along), left, 1.0f, color);
		vertex(middle.add(across).subtract(along), end, 1.0f, color);
		vertex(middle.add(across).add(along), end, 0.0f, color);
		vertex(middle.subtract(across).add(along), left, 0.0f, color);
	}

	private void vertex(Vec3 position, float u, float v, int color) {
		// The normal points up so the game's entity shading leaves the puffs evenly lit.
		out.addVertex(POSE, (float) position.x, (float) position.y, (float) position.z)
				.setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
				.setNormal(POSE, 0.0f, 1.0f, 0.0f);
	}

	/** A line of flow, from 0 to 1. */
	@FunctionalInterface
	public interface Path {
		Vec3 at(float share);
	}
}