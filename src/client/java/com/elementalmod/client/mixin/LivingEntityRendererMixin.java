package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.BalloonEffect;
import com.elementalmod.client.bending.InkTigerEffect;
import com.elementalmod.client.bending.InkwellEffect;
import com.elementalmod.client.bending.LavaFloorEffect;
import com.elementalmod.client.bending.SeizedBodies;
import com.elementalmod.client.bending.ShadowDiveEffect;
import com.elementalmod.client.bending.ShadowEffects;
import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.entity.MoleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
	private static final String RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

	@Shadow
	protected M model;

	/** Nobody sees who digs along under the ground, not even the name. Whoever is a shadow is drawn as one instead. */
	@Inject(method = RENDER, at = @At("HEAD"), cancellable = true)
	private void elementalmod$hideMole(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
		if (MoleEntity.isUnder(entity) || ShadowEffects.hides(entity)) {
			info.cancel();
		}
	}

	@Inject(method = RENDER, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V"))
	private void elementalmod$balloonTurn(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
		BalloonEffect.turnBody(entity, pose, partialTick);
		SeizedBodies.turnBody(entity, pose, partialTick);
		LavaFloorEffect.sinkBody(entity, pose, partialTick);
		InkwellEffect.turnBody(entity, pose, partialTick);
		InkTigerEffect.turnBody(entity, pose, partialTick);
		ShadowDiveEffect.sinkBody(entity, pose, partialTick);
	}

	@Inject(method = RENDER, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
	private void elementalmod$inflate(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
		BalloonEffect.inflate(entity, model, pose, partialTick);
		SeizedBodies.pose(entity, model, partialTick);
		if (!BodyCopy.isCopying()) {
			SeizedBodies.wind(entity, model, pose, partialTick);
		}
	}

	@Inject(method = RENDER, at = @At("RETURN"))
	private void elementalmod$deflate(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
		SeizedBodies.loosen();
		BalloonEffect.deflate();
	}
}
