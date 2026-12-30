package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.ClockRideEffect;
import com.elementalmod.client.bending.CloudDragonEffect;
import com.elementalmod.client.bending.FireDanceEffect;
import com.elementalmod.client.bending.FireJetsEffect;
import com.elementalmod.client.bending.InkSlideEffect;
import com.elementalmod.client.bending.LavaSurfEffect;
import com.elementalmod.client.bending.SoundBarrierEffect;
import com.elementalmod.client.bending.StoneArmorEffect;
import com.elementalmod.client.bending.WaterSurfEffect;
import com.elementalmod.client.bending.WhirlballEffect;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
	@Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"))
	private void elementalmod$ridingTurn(AbstractClientPlayer player, PoseStack pose, float age, float bodyYaw,
			float partialTick, float scale, CallbackInfo info) {
		WaterSurfEffect.turnBody(player, pose, bodyYaw, partialTick);
		WhirlballEffect.turnBody(player, pose, partialTick);
		FireJetsEffect.turnBody(player, pose, partialTick);
		SoundBarrierEffect.turnBody(player, pose, partialTick);
		LavaSurfEffect.turnBody(player, pose, bodyYaw, partialTick);
		InkSlideEffect.turnBody(player, pose, bodyYaw, partialTick);
		ClockRideEffect.turnBody(player, pose, bodyYaw, partialTick);
		CloudDragonEffect.turnBody(player, pose, bodyYaw, partialTick);
		FireDanceEffect.turnBody(player, pose, bodyYaw, partialTick);
	}

	/** The arm that the game itself draws in first person, while no movement goes on. */
	@Inject(method = "renderHand", at = @At("TAIL"))
	private void elementalmod$stoneArmor(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, ModelPart arm, ModelPart sleeve,
			CallbackInfo info) {
		pose.pushPose();
		arm.translateAndRotate(pose);
		StoneArmorEffect.drawFirstPerson(player, arm, arm == ((PlayerRenderer) (Object) this).getModel().rightArm, pose, buffers);
		pose.popPose();
	}
}
