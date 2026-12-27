package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.BendingAnimations;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CapeLayer.class)
abstract class CapeLayerMixin extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private CapeLayerMixin(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	/** The cape hangs from the chest, also when a bending movement leans it. */
	@WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V")
	private void elementalmod$followChest(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			float walkPosition, float walkSpeed, float partialTick, float age, float headYaw, float headPitch, Operation<Void> original) {
		pose.pushPose();
		if (BendingAnimations.isMoving(player) && !player.isCrouching()) {
			getParentModel().body.translateAndRotate(pose);
		}
		original.call(pose, buffers, light, player, walkPosition, walkSpeed, partialTick, age, headYaw, headPitch);
		pose.popPose();
	}
}
