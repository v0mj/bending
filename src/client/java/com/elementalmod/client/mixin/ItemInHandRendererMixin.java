package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.BendingAnimations;
import com.elementalmod.client.bending.BendingMode;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
	/** Benders have empty hands. The game plays its usual lowering animation when the item goes away. */
	@ModifyExpressionValue(method = "tick", at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"),
			@At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;")
	})
	private ItemStack elementalmod$emptyHands(ItemStack held) {
		return BendingMode.isActive() ? ItemStack.EMPTY : held;
	}

	/** While the player bends, both arms move. */
	@Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
	private void elementalmod$bendingArms(float partialTick, PoseStack pose, MultiBufferSource.BufferSource buffers,
			LocalPlayer player, int light, CallbackInfo info) {
		if (BendingAnimations.renderFirstPerson(player, pose, buffers, light, partialTick)) {
			info.cancel();
		}
	}
}
