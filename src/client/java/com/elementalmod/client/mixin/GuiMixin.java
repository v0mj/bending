package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.BendingMode;
import com.elementalmod.client.hud.BendingHud;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
	@WrapMethod(method = "renderItemHotbar")
	private void elementalmod$swapHotbar(GuiGraphics graphics, DeltaTracker delta, Operation<Void> original) {
		BendingHud.render(graphics, delta, () -> original.call(graphics, delta));
	}

	/** The move's name goes where the held item's name would be. */
	@Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
	private void elementalmod$hideItemName(GuiGraphics graphics, CallbackInfo info) {
		if (BendingMode.isActive()) {
			info.cancel();
		}
	}
}
