package com.elementalmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * Lets a box of a model swell into a ball, the way balls look in this game: several boxes inside each
 * other that make steps. Every ModelPart is one of these.
 */
public interface SwellingBody {
	/** Shares of the full width, height and depth that each of the boxes has. */
	float[][] STEPS = {{1.0f, 0.6f, 0.68f}, {0.68f, 0.6f, 1.0f}, {0.68f, 1.0f, 0.68f}, {0.87f, 0.82f, 0.87f}};

	/** How far the part has grown, or null. */
	@Nullable
	Swell elementalmod$swell();

	void elementalmod$setSwell(@Nullable Swell swell);

	static void set(ModelPart part, @Nullable Swell swell) {
		((SwellingBody) (Object) part).elementalmod$setSwell(swell);
	}

	static void draw(List<ModelPart.Cube> cubes, Swell swell, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
		for (ModelPart.Cube cube : cubes) {
			Vector3f size = new Vector3f(cube.maxX - cube.minX, cube.maxY - cube.minY, cube.maxZ - cube.minZ);
			Vector3f middle = new Vector3f(cube.minX, cube.minY, cube.minZ).add(size.x / 2.0f, size.y / 2.0f, size.z / 2.0f).div(16.0f);
			for (float[] step : STEPS) {
				pose.pushPose();
				pose.translate(middle.x, middle.y, middle.z);
				pose.scale(swell.scale(size.x, swell.wide, step[0]), swell.scale(size.y, swell.tall, step[1]), swell.scale(size.z, swell.deep, step[2]));
				pose.translate(-middle.x, -middle.y, -middle.z);
				cube.compile(pose.last(), buffer, light, overlay, color);
				pose.popPose();
			}
		}
	}

	/**
	 * @param share how round it is, from 0 to 1
	 * @param wide pixels it gains at full size. The same for clothes and armor, so they stay on the outside
	 */
	record Swell(float share, float wide, float tall, float deep) {
		private float scale(float size, float growth, float step) {
			return size <= 0.0f ? 1.0f : Mth.lerp(share, 1.0f, (size + growth) / size * step);
		}
	}
}
