package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.BendingMode;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
	/** Empty hands in third person too, but only for the player's own body. */
	@Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
	private void elementalmod$emptyHands(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
			HumanoidArm arm, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo info) {
		if (entity == Minecraft.getInstance().player && BendingMode.isActive()) {
			info.cancel();
		}
	}
}
