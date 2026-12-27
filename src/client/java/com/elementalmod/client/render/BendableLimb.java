package com.elementalmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Gives a limb of the player model an elbow or a knee. Every ModelPart is one of these. The boxes of a bent
 * limb are cut at the joint and meet there without a gap, with whatever texture they have, armor included.
 */
public interface BendableLimb {
	float elementalmod$bend();

	float elementalmod$joint();

	/**
	 * @param angle radians around the limb's own sideways axis, below 0 for an elbow and above 0 for a knee
	 * @param joint how far down the limb the joint is, in pixels
	 */
	void elementalmod$setBend(float angle, float joint);

	static void set(ModelPart part, float angle, float joint) {
		((BendableLimb) (Object) part).elementalmod$setBend(angle, joint);
	}

	/** Moves on from the end of the shoulder to the lower part of the limb, for things in the hand. */
	static void follow(ModelPart part, PoseStack pose) {
		BendableLimb limb = (BendableLimb) (Object) part;
		if (limb.elementalmod$bend() != 0.0f) {
			float joint = limb.elementalmod$joint() / 16.0f;
			pose.translate(0.0f, joint, 0.0f);
			pose.mulPose(new Quaternionf().rotationX(limb.elementalmod$bend()));
			pose.translate(0.0f, -joint, 0.0f);
		}
	}

	static void draw(List<ModelPart.Cube> cubes, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color, float bend, float joint) {
		Quaternionf fold = new Quaternionf().rotationX(bend);
		// A sharper cut would leave the limb and stick out as a spike.
		float slant = Mth.clamp((float) Math.tan(bend * 0.5f), -1.3f, 1.3f);
		for (ModelPart.Cube cube : cubes) {
			for (ModelPart.Polygon polygon : cube.polygons) {
				List<Corner> upper = new ArrayList<>(4);
				List<Corner> lower = new ArrayList<>(4);
				for (int i = 0; i < polygon.vertices.length; i++) {
					ModelPart.Vertex from = polygon.vertices[i];
					ModelPart.Vertex to = polygon.vertices[(i + 1) % polygon.vertices.length];
					boolean isUpper = from.pos.y() < joint;
					(isUpper ? upper : lower).add(new Corner(isUpper ? from.pos : below(from.pos, fold, joint), from.u, from.v));
					if (isUpper != to.pos.y() < joint) {
						float share = (joint - from.pos.y()) / (to.pos.y() - from.pos.y());
						Vector3f middle = new Vector3f(from.pos).lerp(to.pos, share);
						// The cut halves the angle between both parts, so they fit together.
						middle.y = joint - middle.z * slant;
						Corner corner = new Corner(middle, from.u + (to.u - from.u) * share, from.v + (to.v - from.v) * share);
						upper.add(corner);
						lower.add(corner);
					}
				}
				face(upper, polygon.normal, pose, buffer, light, overlay, color);
				face(lower, fold.transform(polygon.normal, new Vector3f()), pose, buffer, light, overlay, color);
			}
		}
	}

	private static Vector3f below(Vector3f place, Quaternionf fold, float joint) {
		return fold.transform(new Vector3f(place).sub(0.0f, joint, 0.0f)).add(0.0f, joint, 0.0f);
	}

	private static void face(List<Corner> corners, Vector3f normal, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
		if (corners.size() != 4) {
			return;
		}
		Matrix4f matrix = pose.pose();
		Vector3f facing = pose.transformNormal(normal, new Vector3f());
		for (Corner corner : corners) {
			Vector3f place = matrix.transformPosition(corner.place.x() / 16.0f, corner.place.y() / 16.0f, corner.place.z() / 16.0f, new Vector3f());
			buffer.addVertex(place.x(), place.y(), place.z(), color, corner.u, corner.v, overlay, light, facing.x(), facing.y(), facing.z());
		}
	}

	record Corner(Vector3f place, float u, float v) {
	}
}
