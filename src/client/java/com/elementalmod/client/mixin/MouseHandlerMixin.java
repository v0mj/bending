package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.BendingMode;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.MouseHandler;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	/** In bending mode the wheel picks a move, so the held item stays put. */
	@WrapWithCondition(method = "onScroll", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Inventory;swapPaint(D)V"))
	private boolean elementalmod$scrollMoves(Inventory inventory, double direction) {
		return !BendingMode.scroll(direction);
	}
}
