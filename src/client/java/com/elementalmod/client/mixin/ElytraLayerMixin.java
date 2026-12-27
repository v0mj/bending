package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.BendingAnimations;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ElytraLayer.class)
abstract class ElytraLayerMixin<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
	private ElytraLayerMixin(RenderLayerParent<T, M> parent) {
		super(parent);
	}

	/** Like the cape. */
	@WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V")
	private void elementalmod$followChest(PoseStack pose, MultiBufferSource buffers, int light, T entity,
			float walkPosition, float walkSpeed, float partialTick, float age, float headYaw, float headPitch, Operation<Void> original) {
		pose.pushPose();
		if (entity instanceof Player player && BendingAnimations.isMoving(player) && !player.isCrouching()
				&& getParentModel() instanceof HumanoidModel<?> model) {
			model.body.translateAndRotate(pose);
		}
		original.call(pose, buffers, light, entity, walkPosition, walkSpeed, partialTick, age, headYaw, headPitch);
		pose.popPose();
	}
}
