package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.FireJetsEffect;
import com.elementalmod.client.bending.WaterSurfEffect;
import com.elementalmod.client.bending.WhirlballEffect;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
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
	}
}
