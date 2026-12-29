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
 * Draws fire as a crowd of flat, pixel-cut puffs that face the camera and shine by themselves. The color
 * of each is its heat: nearly white, yellow, orange, red, and at last the gray of smoke.
 * All fire in the mod looks like this.
 */
public final class FirePuffs {
	public static final ResourceLocation TEXTURE = ElementalMod.id("textures/effect/fire_puff.png");
	public static final RenderType RENDER_TYPE = RenderType.entityTranslucent(TEXTURE);

	/** Three ragged flames, two tongues, then a square for sparks. */
	private static final int CELLS = 6;
	private static final int RAGGED = 3;
	/** Everything colder than this is only one puff, or it would look like a ball with a dot in it. */
	private static final float COLD = 0.45f;
	private static final int TONGUES = 2;
	/** Largest radius per block of distance to the camera, so fire passing close never fills the screen. */
	private static final float MAX_RADIUS_PER_BLOCK = 0.1f;
	private static final double NEAREST = 0.35;
	/** From smoke to the hottest. */
	private static final int[] FIRE = {0x3E2A2C, 0x7E2219, 0xC93416, 0xF05C18, 0xFF8A1E, 0xFFB836, 0xFFDD6E, 0xFFF5CC};
	/** The same for lightning: from a dark storm over violet and blue to white. */
	private static final int[] LIGHTNING = {0x23223F, 0x3A3789, 0x5552D6, 0x6F83FA, 0x8FBBFF, 0xBCE2FF, 0xE4F6FF, 0xFFFFFF};
	private static final PoseStack.Pose POSE = new PoseStack().last();

	private final VertexConsumer out;
	private final Vec3 camera;
	private final Vec3 right;
	private final Vec3 up;
	private float alpha = 1.0f;
	private int[] tones = FIRE;

	private FirePuffs(VertexConsumer out, Camera camera) {
		this.out = out;
		this.camera = camera.getPosition();
		this.right = new Vec3(camera.getLeftVector()).scale(-1.0);
		this.up = new Vec3(camera.getUpVector());
	}

	public static FirePuffs in(MultiBufferSource buffers) {
		return new FirePuffs(buffers.getBuffer(RENDER_TYPE), Minecraft.getInstance().gameRenderer.getMainCamera());
	}

	/** Whether the following puffs have the colors of lightning instead of fire. */
	public FirePuffs electric(boolean isElectric) {
		tones = isElectric ? LIGHTNING : FIRE;
		return this;
	}

	/** How solid the following puffs are, 0 to 1. */
	public FirePuffs alpha(float newAlpha) {
		alpha = Mth.clamp(newAlpha, 0.0f, 1.0f);
		return this;
	}

	/** A flame: a ragged puff with a hotter one before it. The seed picks its shape, so keep it the same while it lives. */
	public void flame(Vec3 center, float radius, float heat, int seed) {
		layered(center, radius, heat, seed, (int) (WaterBlobs.random(seed, 0) * RAGGED));
	}

	/** A flame that ends in a tip, for fire that burns upward. */
	public void tongue(Vec3 center, float radius, float heat, int seed) {
		layered(center, radius, heat, seed, RAGGED + (int) (WaterBlobs.random(seed, 0) * TONGUES));
	}

	/** One puff of a single color. */
	public void puff(Vec3 center, float radius, float heat, int seed) {
		draw(center.subtract(camera), radius, heat, (int) (WaterBlobs.random(seed, 0) * RAGGED), WaterBlobs.random(seed, 2) < 0.5f, WaterBlobs.random(seed, 3) < 0.5f);
	}

	/** One small glowing square. */
	public void spark(Vec3 center, float radius, float heat) {
		Vec3 middle = center.subtract(camera);
		draw(middle, Math.min(radius, 0.03 * middle.length()), heat, CELLS - 1, false, false);
	}

	/** A glowing bar from one place to another, as flat as the puffs. */
	public void streak(Vec3 from, Vec3 to, double width, float heat) {
		Vec3 start = from.subtract(camera);
		Vec3 end = to.subtract(camera);
		Vec3 middle = start.add(end).scale(0.5);
		Vec3 across = end.subtract(start).cross(middle);
		if (across.lengthSqr() < 1.0e-6 || middle.length() < NEAREST) {
			return;
		}
		across = across.normalize().scale(Math.min(width, 0.03 * middle.length()));
		int color = FastColor.ARGB32.color(Math.round(255 * alpha), tones[Mth.clamp((int) (heat * tones.length), 0, tones.length - 1)]);
		float left = (CELLS - 0.9f) / CELLS;
		float right = (CELLS - 0.1f) / CELLS;
		vertex(start.subtract(across), left, 0.9f, color);
		vertex(start.add(across), right, 0.9f, color);
		vertex(end.add(across), right, 0.1f, color);
		vertex(end.subtract(across), left, 0.1f, color);
	}

	private void layered(Vec3 center, float radius, float heat, int seed, int shape) {
		Vec3 middle = center.subtract(camera);
		double distance = middle.length();
		if (distance < NEAREST) {
			return;
		}
		boolean mirrored = WaterBlobs.random(seed, 2) < 0.5f;
		// Tongues always point up, the others lie any way.
		boolean upended = shape < RAGGED && WaterBlobs.random(seed, 3) < 0.5f;
		float own = heat + 0.2f * (WaterBlobs.random(seed, 1) - 0.5f);
		draw(middle, radius, Math.max(own - 0.1f, 0.13f), shape, mirrored, upended);
		if (own > COLD) {
			// Close to the camera it would be before everything else, so it moves less there.
			double nearer = Math.min(radius * 0.6, distance * 0.3);
			double aside = radius * 0.7 * (WaterBlobs.random(seed, 4) - 0.5);
			double below = radius * (shape < RAGGED ? 0.7 * (WaterBlobs.random(seed, 5) - 0.5) : -0.15);
			draw(middle.scale(1.0 - nearer / distance).add(right.scale(aside)).add(up.scale(below)),
					radius * (0.45 + 0.25 * WaterBlobs.random(seed, 6)), own + 0.14f, shape, !mirrored, upended);
		}
	}

	private void draw(Vec3 middle, double radius, float heat, int shape, boolean mirrored, boolean upended) {
		double distance = middle.length();
		double size = Math.min(radius, MAX_RADIUS_PER_BLOCK * distance);
		if (distance < NEAREST * 0.6 || size < 0.002) {
			return;
		}
		int tone = tones[Mth.clamp((int) (heat * tones.length), 0, tones.length - 1)];
		float left = (shape + (mirrored ? 1 : 0)) / (float) CELLS;
		float end = (shape + (mirrored ? 0 : 1)) / (float) CELLS;
		float low = upended ? 0.0f : 1.0f;
		int color = FastColor.ARGB32.color(Math.round(255 * alpha), tone);
		Vec3 across = right.scale(size);
		Vec3 along = up.scale(size);
		vertex(middle.subtract(across).subtract(along), left, low, color);
		vertex(middle.add(across).subtract(along), end, low, color);
		vertex(middle.add(across).add(along), end, 1.0f - low, color);
		vertex(middle.subtract(across).add(along), left, 1.0f - low, color);
	}

	private void vertex(Vec3 position, float u, float v, int color) {
		// The normal points up so the game's entity shading leaves the puffs evenly lit.
		out.addVertex(POSE, (float) position.x, (float) position.y, (float) position.z)
				.setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
				.setNormal(POSE, 0.0f, 1.0f, 0.0f);
	}
}
