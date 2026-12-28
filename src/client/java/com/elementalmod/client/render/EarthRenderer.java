package com.elementalmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Draws something of bent earth together with the game's entities. The effect class of the move knows how it looks. */
public class EarthRenderer<T extends Entity> extends EntityRenderer<T> {
	/** Slabs and rubble reach this far out of the box of the entity. */
	private static final double OVERHANG = 3.0;

	private final Drawer<T> drawer;

	public EarthRenderer(EntityRendererProvider.Context context, Drawer<T> drawer) {
		super(context);
		this.drawer = drawer;
	}

	@Override
	public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
		pose.pushPose();
		drawer.draw(entity, EarthBlocks.at(pose, buffers, entity.position().add(0.0, 0.5, 0.0)), pose, partialTick);
		pose.popPose();
	}

	@Override
	public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
		return frustum.isVisible(entity.getBoundingBoxForCulling().inflate(OVERHANG));
	}

	@Override
	public ResourceLocation getTextureLocation(T entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	/** Draws around the feet of the entity. */
	public interface Drawer<T extends Entity> {
		void draw(T entity, EarthBlocks blocks, PoseStack pose, float partialTick);
	}
}
