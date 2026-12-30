package com.elementalmod.client.mixin;

import com.elementalmod.entity.Stoppable;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	/** Whoever stands still in time would tremble between two ticks. */
	@ModifyVariable(method = "renderEntity", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float elementalmod$standStill(float partialTick, Entity entity, double cameraX, double cameraY, double cameraZ, float sameTick, PoseStack pose, MultiBufferSource buffers) {
		return Stoppable.partialTick(entity, partialTick);
	}
}
