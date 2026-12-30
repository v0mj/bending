package com.elementalmod.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * How a body looked in one moment: every corner of its model, in the pose it had. It can be drawn again anywhere, in any color and
 * size. Shadows that get up are made of it, and everybody who is somewhere else in time.
 */
public final class BodyCopy {
	/** Place, picture and which way it faces. */
	private static final int NUMBERS = 8;
	private static final Map<ResourceLocation, RenderType[]> TYPES = new HashMap<>();
	private static boolean copying;

	private final Vec3 place;
	private final float turn;
	private final ResourceLocation texture;
	private final float[] corners;

	private BodyCopy(Vec3 place, float turn, ResourceLocation texture, float[] corners) {
		this.place = place;
		this.turn = turn;
		this.texture = texture;
		this.corners = corners;
	}

	/** Whether a body is drawn only to be copied right now. */
	public static boolean isCopying() {
		return copying;
	}

	/** Null when there is nothing to see of it. */
	@Nullable
	public static BodyCopy of(LivingEntity body, float partialTick) {
		Recorder recorder = new Recorder();
		EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
		copying = true;
		try {
			PoseStack pose = new PoseStack();
			Vec3 offset = renderer.getRenderOffset(body, partialTick);
			pose.translate(offset.x, offset.y, offset.z);
			renderer.render(body, Mth.rotLerp(partialTick, body.yRotO, body.getYRot()), partialTick, pose, recorder, LightTexture.FULL_BRIGHT);
		} finally {
			copying = false;
		}
		ResourceLocation texture = renderer.getTextureLocation(body);
		return recorder.count == 0 || recorder.count % 4 != 0 || texture == null ? null : new BodyCopy(body.getPosition(partialTick), Mth.rotLerp(partialTick, body.yBodyRotO, body.yBodyRot),
				texture, Arrays.copyOf(recorder.corners, recorder.count * NUMBERS));
	}

	public Vec3 place() {
		return place;
	}

	/** Which way it faced, in degrees. */
	public float turn() {
		return turn;
	}

	private static RenderType type(ResourceLocation texture, boolean glow) {
		return TYPES.computeIfAbsent(texture, key -> new RenderType[] {create(key, false), create(key, true)})[glow ? 1 : 0];
	}

	private static RenderType create(ResourceLocation texture, boolean glow) {
		return new RenderType("elementalmod_body", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 16384, false, false, () -> {
			RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
			RenderSystem.setShaderTexture(0, texture);
			PictureBrush.blend(glow);
			// Nothing of what is inside may shine through.
			RenderSystem.depthMask(!glow);
			RenderSystem.enableCull();
		}, PictureBrush::clear) {
		};
	}

	/** How to draw it: where, how far turned in degrees, how large, how tall compared to that, and how much thicker in blocks. */
	public record Look(Vec3 at, float turn, double size, double tall, double thicker) {
		public static Look at(Vec3 at) {
			return new Look(at, 0.0f, 1.0, 1.0, 0.0);
		}

		public Look thicker(double more) {
			return new Look(at, turn, size, tall, more);
		}
	}

	public void draw(MultiBufferSource buffers, Vec3 camera, Look look, int color, float share, boolean glow) {
		draw(buffers, camera, look, color, share, glow, this, 0.0f);
	}

	/** Draws it on the way to how the body looked in the next moment. */
	public void draw(MultiBufferSource buffers, Vec3 camera, Look look, int color, float share, boolean glow, BodyCopy next, float partialTick) {
		if (share < 0.01f) {
			return;
		}
		VertexConsumer out = buffers.getBuffer(type(texture, glow));
		int solid = FastColor.ARGB32.color(Math.round(255 * Mth.clamp(share, 0.0f, 1.0f)), color);
		float[] to = next.corners.length == corners.length ? next.corners : corners;
		double cos = Math.cos(look.turn * Mth.DEG_TO_RAD);
		double sin = Math.sin(look.turn * Mth.DEG_TO_RAD);
		for (int i = 0; i < corners.length; i += NUMBERS) {
			double x = (Mth.lerp(partialTick, corners[i], to[i]) + corners[i + 5] * look.thicker) * look.size;
			double y = (Mth.lerp(partialTick, corners[i + 1], to[i + 1]) + corners[i + 6] * look.thicker) * look.size * look.tall;
			double z = (Mth.lerp(partialTick, corners[i + 2], to[i + 2]) + corners[i + 7] * look.thicker) * look.size;
			out.addVertex((float) (look.at.x - camera.x + x * cos - z * sin), (float) (look.at.y - camera.y + y), (float) (look.at.z - camera.z + x * sin + z * cos))
					.setUv(corners[i + 3], corners[i + 4]).setColor(solid);
		}
	}

	/** Takes down the corners of whatever is drawn first, which is the body itself. Armor and the like would need pictures of their own. */
	private static final class Recorder implements MultiBufferSource, VertexConsumer {
		private static final VertexConsumer NOTHING = new Recorder();
		@Nullable
		private RenderType body;
		private float[] corners = new float[320 * NUMBERS];
		private int count;

		@Override
		public VertexConsumer getBuffer(RenderType type) {
			if (body == null) {
				body = type;
			}
			if (body == type) {
				return this;
			}
			((Recorder) NOTHING).count = 0;
			return NOTHING;
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			if ((count + 1) * NUMBERS > corners.length) {
				corners = Arrays.copyOf(corners, corners.length * 2);
			}
			corners[count * NUMBERS] = x;
			corners[count * NUMBERS + 1] = y;
			corners[count * NUMBERS + 2] = z;
			count++;
			return this;
		}

		@Override
		public VertexConsumer setColor(int red, int green, int blue, int alpha) {
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			corners[count * NUMBERS - 5] = u;
			corners[count * NUMBERS - 4] = v;
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			corners[count * NUMBERS - 3] = x;
			corners[count * NUMBERS - 2] = y;
			corners[count * NUMBERS - 1] = z;
			return this;
		}
	}
}
