package com.elementalmod.client.render;

import com.elementalmod.ElementalMod;
import com.elementalmod.entity.VineGrabEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Strings the pieces of the vine model along curves that start in the lake floor and end coiled around
 * the target.
 */
public class VineGrabRenderer extends EntityRenderer<VineGrabEntity> {
	private static final ResourceLocation MODEL = ElementalMod.id("geo/entity/vine.geo.json");
	private static final ResourceLocation TEXTURE = ElementalMod.id("textures/entity/vine.png");

	private static final int VINES = 4;
	private static final int SAMPLES = 60;
	/** Share of the curve that leads to the target. The rest coils around it. */
	private static final float APPROACH = 0.75f;
	private static final float COIL_TURNS = 0.95f;
	/** Length of one piece in blocks, a little less than the model's so pieces overlap. */
	private static final float PIECE_LENGTH = 0.45f;
	private static final int MIN_BLOCK_LIGHT = 11;

	public VineGrabRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public void render(VineGrabEntity grab, float yaw, float partialTick, PoseStack poseStack,
			MultiBufferSource buffers, int light) {
		LivingEntity target = grab.target();
		BakedGeoModel model = GeckoLibCache.getBakedModels().get(MODEL);
		if (model == null) {
			return;
		}
		float age = grab.tickCount + partialTick;
		float reach = grab.isReleased()
				? 1.0f - Mth.square(Math.min(1.0f, (grab.releasedTicks() + partialTick) / VineGrabEntity.RETRACT_TICKS))
				: 1.0f - Mth.square(1.0f - Math.min(1.0f, age / VineGrabEntity.REACH_TICKS));
		Vec3 origin = grab.getPosition(partialTick);
		// Without a target, for example after it died, the vines sink back from above their roots.
		Vec3 center = target == null ? origin.add(0.0, 2.5, 0.0)
				: target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.45, 0.0);
		float bodyRadius = target == null ? 0.3f : target.getBbWidth() * 0.5f + 0.06f;
		float bodyHeight = target == null ? 1.0f : target.getBbHeight();

		VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
		for (int vine = 0; vine < VINES; vine++) {
			int seed = grab.getId() * 13 + vine;
			Vec3[] points = path(grab.level(), origin, grab.surfaceY(), center, bodyRadius, bodyHeight, vine, seed, age);
			drawVine(grab.level(), model, out, poseStack, origin, points, reach, seed);
		}
	}

	private static Vec3[] path(Level level, Vec3 origin, double surface, Vec3 center, float bodyRadius, float bodyHeight,
			int vine, int seed, float age) {
		float around = (vine + 0.6f * WaterBlobs.random(seed, 1)) * Mth.TWO_PI / VINES;
		Vec3 root = root(level, origin, around, 1.2f + 1.5f * WaterBlobs.random(seed, 2));
		Vec3 outward = new Vec3(Mth.cos(around), 0.0, Mth.sin(around));
		double coilStart = -bodyHeight * (0.34 - 0.1 * vine);
		Vec3 entry = center.add(outward.scale(bodyRadius)).add(0.0, coilStart, 0.0);
		double distance = root.distanceTo(entry);
		Vec3 rise = root.add(outward.scale(0.15 * distance)).add(0.0, 0.55 * distance, 0.0);
		Vec3 approach = entry.add(outward.scale(0.3 * distance)).add(0.0, -0.12 * distance, 0.0);
		Vec3 across = new Vec3(-outward.z, 0.0, outward.x);
		// The vines on one side coil against the others, so they cross over the body.
		float turn = (vine % 2 == 0 ? 1.0f : -1.0f) * COIL_TURNS * Mth.TWO_PI;

		// Toward the shore the vines cannot go straight. They break through the surface and arc over.
		Vec3 toShore = new Vec3(center.x - origin.x, 0.0, center.z - origin.z);
		float ashore = (float) Mth.clamp(toShore.length() - 0.8, 0.0, 1.0);
		Vec3 breach = new Vec3(Mth.lerp(0.5, root.x, origin.x), surface + 0.5 + 0.3 * vine, Mth.lerp(0.5, root.z, origin.z))
				.subtract(toShore.normalize().scale(0.35));
		Vec3 above = breach.add(0.0, 1.1 + 0.2 * toShore.length(), 0.0);
		Vec3 below = breach.lerp(root, 0.4);
		Vec3 over = entry.subtract(toShore.scale(0.25)).add(0.0, 1.0, 0.0);

		Vec3[] points = new Vec3[SAMPLES + 1];		for (int i = 0; i <= SAMPLES; i++) {
			float share = i / (float) SAMPLES;
			if (share < APPROACH) {
				float t = share / APPROACH;
				float sway = 0.09f * (float) distance * Mth.sin(t * Mth.PI) * Mth.sin(age * 0.22f + vine * 1.9f + t * 5.0f);
				Vec3 direct = curve(root, rise, approach, entry, t);
				Vec3 arc = t < 0.5f ? curve(root, root.add(0.0, 1.0, 0.0), below, breach, t * 2.0f)
						: curve(breach, above, over, entry, t * 2.0f - 1.0f);
				points[i] = direct.lerp(arc, ashore).add(across.scale(sway * (1.0f - 0.7f * ashore)));
			} else {
				float t = (share - APPROACH) / (1.0f - APPROACH);
				float angle = around + turn * t;
				points[i] = center.add(Mth.cos(angle) * bodyRadius, coilStart + bodyHeight * 0.12 * t, Mth.sin(angle) * bodyRadius);
			}
		}
		return points;
	}

	private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float t) {
		float rest = 1.0f - t;
		return a.scale(rest * rest * rest).add(b.scale(3 * rest * rest * t)).add(c.scale(3 * rest * t * t)).add(d.scale(t * t * t));
	}

	/** A spot on the lake floor beside the grab. Moves closer if there is a wall. */
	private static Vec3 root(Level level, Vec3 origin, float around, float distance) {
		for (float share = 1.0f; share > 0.2f; share -= 0.25f) {
			Vec3 spot = origin.add(Mth.cos(around) * distance * share, 0.0, Mth.sin(around) * distance * share);
			BlockPos.MutableBlockPos pos = BlockPos.containing(spot.add(0.0, 0.1, 0.0)).mutable();
			if (isSolid(level, pos)) {
				pos.move(0, 1, 0);
			}
			for (int i = 0; i < 3 && !isSolid(level, pos.below()); i++) {
				pos.move(0, -1, 0);
			}
			if (!isSolid(level, pos) && isSolid(level, pos.below())) {
				return new Vec3(spot.x, pos.getY() - 0.1, spot.z);
			}
		}
		return origin.add(0.0, -0.1, 0.0);
	}

	private static boolean isSolid(Level level, BlockPos pos) {
		return level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
	}

	private static void drawVine(Level level, BakedGeoModel model, VertexConsumer out, PoseStack poseStack, Vec3 origin,
			Vec3[] points, float reach, int seed) {
		float[] lengths = new float[points.length];
		for (int i = 1; i < points.length; i++) {
			lengths[i] = lengths[i - 1] + (float) points[i].distanceTo(points[i - 1]);
		}
		float total = lengths[lengths.length - 1];
		float end = total * reach;
		int piece = 0;
		int sample = 0;
		for (float along = 0.0f; along < end; piece++) {
			while (sample < points.length - 2 && lengths[sample + 1] <= along) {
				sample++;
			}
			float share = along / total;
			// Thick at the root, slim around the body so the target stays visible.
			float scale = Mth.lerp(share, 1.25f, 0.6f) * Mth.lerp(Mth.clamp((share - 0.65f) / 0.2f, 0.0f, 1.0f), 1.0f, 0.65f);
			boolean last = along + PIECE_LENGTH * scale >= end;
			Vec3 direction = points[sample + 1].subtract(points[sample]).normalize();
			Vec3 position = points[sample].add(direction.scale(along - lengths[sample]));

			poseStack.pushPose();
			Vec3 local = position.subtract(origin);
			poseStack.translate(local.x, local.y, local.z);
			poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0f, 1.0f, 0.0f), direction.toVector3f()));
			// Quarter turns keep the sides of the square stem in line.
			poseStack.mulPose(new Quaternionf().rotationY(piece * Mth.HALF_PI + seed));
			poseStack.scale(scale, scale, scale);
			String name = last ? "tip" : piece % 2 == 0 ? "segment_a" : "segment_b";
			int light = lightAt(level, BlockPos.containing(position));
			model.getBone(name).ifPresent(bone -> drawPiece(bone, poseStack, out, light));
			poseStack.popPose();
			along += PIECE_LENGTH * scale;
		}
	}

	private static void drawPiece(GeoBone bone, PoseStack poseStack, VertexConsumer out, int light) {
		RenderUtil.translateAwayFromPivotPoint(poseStack, bone);
		for (GeoCube cube : bone.getCubes()) {
			poseStack.pushPose();
			RenderUtil.translateToPivotPoint(poseStack, cube);
			RenderUtil.rotateMatrixAroundCube(poseStack, cube);
			RenderUtil.translateAwayFromPivotPoint(poseStack, cube);
			PoseStack.Pose pose = poseStack.last();
			for (GeoQuad quad : cube.quads()) {
				if (quad == null) {
					continue;
				}
				// Own soft shading: brighter the more a face looks up. Leaves are lit from both sides.
				Vector3f normal = new Matrix3f(pose.normal()).transform(new Vector3f(quad.normal())).normalize();
				int shade = Math.round(255.0f * (0.72f + 0.28f * Math.abs(normal.y)));
				for (GeoVertex vertex : quad.vertices()) {
					Vector3f position = vertex.position();
					out.addVertex(pose, position.x(), position.y(), position.z()).setColor(shade, shade, shade, 255)
							.setUv(vertex.texU(), vertex.texV()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
							.setNormal(0.0f, 1.0f, 0.0f);
				}
			}
			poseStack.popPose();
		}
	}

	private static int lightAt(Level level, BlockPos pos) {
		int light = LevelRenderer.getLightColor(level, pos);
		return LightTexture.pack(Math.max(LightTexture.block(light), MIN_BLOCK_LIGHT), LightTexture.sky(light));
	}

	@Override
	public ResourceLocation getTextureLocation(VineGrabEntity grab) {
		return TEXTURE;
	}
}
