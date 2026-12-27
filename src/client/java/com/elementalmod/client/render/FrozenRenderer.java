package com.elementalmod.client.render;

import com.elementalmod.entity.FrozenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Draws the ice around somebody: a clear block they stand in, and crystals that shoot up around its foot. */
public class FrozenRenderer extends EntityRenderer<FrozenEntity> {
	private static final int CRYSTALS = 9;
	private static final float GROW_TICKS = 4.0f;

	private final BlockRenderDispatcher blocks;

	public FrozenRenderer(EntityRendererProvider.Context context) {
		super(context);
		blocks = context.getBlockRenderDispatcher();
	}

	@Override
	public void render(FrozenEntity ice, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
		LivingEntity target = ice.target();
		if (target == null) {
			return;
		}
		float age = ice.tickCount + partialTick;
		float width = target.getBbWidth();
		float height = target.getBbHeight();
		float around = Math.max(width, 0.5f);

		// It closes from the feet to the head.
		float grown = overshoot(age / GROW_TICKS);
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(-target.yBodyRot + 4.0f));
		crystal(Blocks.ICE, around * 1.5f, height * 1.14f * grown, pose, buffers, light);
		pose.popPose();

		for (int i = 0; i < CRYSTALS; i++) {
			int seed = ice.getId() * 31 + i;
			float size = overshoot((age - 1.0f - 0.35f * i) / GROW_TICKS);
			if (size <= 0.0f) {
				continue;
			}
			float angle = (i + 0.6f * WaterBlobs.random(seed, 0)) / CRYSTALS * 360.0f;
			// Every third one is tall.
			float tall = height * (i % 3 == 0 ? 0.62f : 0.3f) * (0.75f + 0.5f * WaterBlobs.random(seed, 1));
			float thick = around * (0.34f + 0.2f * WaterBlobs.random(seed, 2));
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(angle));
			pose.translate(0.0f, -0.08f, around * 0.66f);
			pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(WaterBlobs.random(seed, 3), 14.0f, 38.0f)));
			pose.mulPose(Axis.YP.rotationDegrees(90.0f * WaterBlobs.random(seed, 4)));
			crystal(i % 3 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE, thick, tall * size, pose, buffers, light);
			// A thinner tip on top makes it a crystal instead of a box.
			pose.translate(0.0f, tall * size, 0.0f);
			crystal(i % 3 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE, thick * 0.55f, tall * 0.4f * size, pose, buffers, light);
			pose.popPose();
		}
	}

	/** A block of ice that stands on the current place. */
	private void crystal(Block block, float width, float height, PoseStack pose, MultiBufferSource buffers, int light) {
		pose.pushPose();
		pose.scale(width, height, width);
		pose.translate(-0.5f, 0.0f, -0.5f);
		blocks.renderSingleBlock(block.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
		pose.popPose();
	}

	/** From 0 to 1, a little too far on the way. */
	private static float overshoot(float share) {
		float t = Mth.clamp(share, 0.0f, 1.0f) - 1.0f;
		return Math.max(0.0f, 1.0f + 2.7f * t * t * t + 1.7f * t * t);
	}

	@Override
	public ResourceLocation getTextureLocation(FrozenEntity ice) {
		return TextureAtlas.LOCATION_BLOCKS;
	}
}
