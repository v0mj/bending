package com.elementalmod.client.bending;

import com.elementalmod.client.render.BendableLimb;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.MirrorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the reflection somebody left behind: their own skin, seen through water, inside a coat of small
 * puffs that follow the shape of the body.
 */
public final class MirrorEffect {
	private static final int SKIN_TINT = 0x8CC4ECFF;
	private static final int COAT_ALPHA = 105;
	private static final float PUFF = 0.115f;
	/** Pixels between two puffs of the coat. */
	private static final float SPACING = 2.9f;
	private static final float FORM_TICKS = 5.0f;

	private static final RandomSource RANDOM = RandomSource.create();

	private MirrorEffect() {
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof MirrorEntity mirror)) {
				continue;
			}
			if (mirror.tickCount == 1) {
				// The water that tears off the player as they slip out.
				WaterDrops.burst(mirror.position().add(0.0, 1.0, 0.0), 0.35, 26, 0.14, 0.17f);
			}
			if (mirror.tickCount % 2 == 0) {
				double angle = RANDOM.nextDouble() * Mth.TWO_PI;
				WaterDrops.drip(mirror.position().add(0.35 * Math.cos(angle), 0.4 + 1.2 * RANDOM.nextDouble(), 0.35 * Math.sin(angle)), Vec3.ZERO);
			}
		}
	}

	public static void onRemoved(MirrorEntity mirror) {
		WaterDrops.burst(mirror.position().add(0.0, 1.0, 0.0), 0.4, 90, 0.27, 0.32f);
	}

	public static void render(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		Vec3 camera = context.camera().getPosition();
		MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
		for (Entity entity : context.world().entitiesForRendering()) {
			if (entity instanceof MirrorEntity mirror) {
				AbstractClientPlayer owner = mirror.owner() instanceof AbstractClientPlayer player ? player : client.player;
				draw(mirror, owner, camera, partialTick, buffers);
			}
		}
	}

	private static void draw(MirrorEntity mirror, AbstractClientPlayer owner, Vec3 camera, float partialTick, MultiBufferSource.BufferSource buffers) {
		float age = mirror.tickCount + partialTick;
		float formed = Math.min(1.0f, age / FORM_TICKS);
		Vec3 place = mirror.getPosition(partialTick);
		PlayerModel<AbstractClientPlayer> model = ((PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher()
				.<AbstractClientPlayer>getRenderer(owner)).getModel();
		pose(model, age);

		PoseStack pose = new PoseStack();
		pose.translate(place.x - camera.x, place.y - camera.y, place.z - camera.z);
		pose.mulPose(Axis.YP.rotationDegrees(180.0f - mirror.getYRot()));
		pose.scale(-0.9375f, -0.9375f, 0.9375f);
		pose.translate(0.0f, -1.501f, 0.0f);

		RenderType skin = RenderType.entityTranslucent(owner.getSkin().texture());
		// Water glows from the inside a little, and the shadows of the skin would make it look muddy.
		int light = LightTexture.pack(15, LightTexture.sky(LevelRenderer.getLightColor(mirror.level(), mirror.blockPosition().above())));
		model.renderToBuffer(pose, buffers.getBuffer(skin), light, OverlayTexture.pack(0.35f, false), SKIN_TINT);
		buffers.endBatch(skin);

		WaterBlobs water = WaterBlobs.at(buffers, place.add(0.0, 1.0, 0.0));
		water.alpha(COAT_ALPHA);
		int seed = 0;
		for (Limb limb : limbs(model)) {
			pose.pushPose();
			limb.part.translateAndRotate(pose);
			for (Vector3f point : limb.points) {
				seed++;
				// The coat ripples over the body.
				float ripple = 1.0f + 0.07f * Mth.sin(age * 0.25f + point.y * 0.5f + seed);
				Vector3f moved = pose.last().pose().transformPosition(new Vector3f(point).sub(limb.middle).mul(ripple * (1.6f - 0.6f * formed)).add(limb.middle).div(16.0f));
				Vec3 at = new Vec3(moved).add(camera);
				float size = PUFF * formed * (0.75f + 0.5f * WaterBlobs.random(seed, 5));
				if (WaterBlobs.random(seed, 6) < 0.12f) {
					water.foam(at, size, seed);
				} else {
					water.blob(at, size, seed);
				}
			}
			pose.popPose();
		}
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	/** Ready to fight, one hand ahead, so it looks like somebody worth attacking. */
	private static void pose(PlayerModel<AbstractClientPlayer> model, float age) {
		model.setAllVisible(true);
		float breath = 0.04f * Mth.sin(age * 0.12f);
		for (Limb limb : limbs(model)) {
			limb.part.resetPose();
			BendableLimb.set(limb.part, 0.0f, 4.0f);
		}
		model.rightArm.setRotation(-1.25f + breath, -0.25f, 0.0f);
		model.leftArm.setRotation(-0.75f - breath, 0.45f, 0.0f);
		model.rightLeg.setRotation(0.32f, 0.0f, 0.06f);
		model.leftLeg.setRotation(-0.32f, 0.0f, -0.06f);
		model.hat.copyFrom(model.head);
		model.jacket.copyFrom(model.body);
		model.rightSleeve.copyFrom(model.rightArm);
		model.leftSleeve.copyFrom(model.leftArm);
		model.rightPants.copyFrom(model.rightLeg);
		model.leftPants.copyFrom(model.leftLeg);
	}

	private static List<Limb> limbs(PlayerModel<?> model) {
		return List.of(
				new Limb(model.head, HEAD, new Vector3f(0.0f, -4.0f, 0.0f)),
				new Limb(model.body, BODY, new Vector3f(0.0f, 6.0f, 0.0f)),
				new Limb(model.rightArm, RIGHT_ARM, new Vector3f(-1.0f, 4.0f, 0.0f)),
				new Limb(model.leftArm, LEFT_ARM, new Vector3f(1.0f, 4.0f, 0.0f)),
				new Limb(model.rightLeg, LEG, new Vector3f(0.0f, 6.0f, 0.0f)),
				new Limb(model.leftLeg, LEG, new Vector3f(0.0f, 6.0f, 0.0f)));
	}

	// The boxes of the player model, in pixels around the joint of each part.
	private static final List<Vector3f> HEAD = skinOf(-4.0f, -8.0f, -4.0f, 4.0f, 0.0f, 4.0f);
	private static final List<Vector3f> BODY = skinOf(-4.0f, 0.0f, -2.0f, 4.0f, 12.0f, 2.0f);
	private static final List<Vector3f> RIGHT_ARM = skinOf(-3.0f, -2.0f, -2.0f, 1.0f, 10.0f, 2.0f);
	private static final List<Vector3f> LEFT_ARM = skinOf(-1.0f, -2.0f, -2.0f, 3.0f, 10.0f, 2.0f);
	private static final List<Vector3f> LEG = skinOf(-2.0f, 0.0f, -2.0f, 2.0f, 12.0f, 2.0f);

	/** Points spread evenly over the outside of a box. */
	private static List<Vector3f> skinOf(float x0, float y0, float z0, float x1, float y1, float z1) {
		List<Vector3f> points = new ArrayList<>();
		int wide = Math.max(1, Math.round((x1 - x0) / SPACING));
		int high = Math.max(1, Math.round((y1 - y0) / SPACING));
		int deep = Math.max(1, Math.round((z1 - z0) / SPACING));
		for (int i = 0; i <= wide; i++) {
			for (int j = 0; j <= high; j++) {
				for (int k = 0; k <= deep; k++) {
					if (i == 0 || i == wide || j == 0 || j == high || k == 0 || k == deep) {
						points.add(new Vector3f(Mth.lerp(i / (float) wide, x0, x1), Mth.lerp(j / (float) high, y0, y1), Mth.lerp(k / (float) deep, z0, z1)));
					}
				}
			}
		}
		return points;
	}

	private record Limb(ModelPart part, List<Vector3f> points, Vector3f middle) {
	}
}
