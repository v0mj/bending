package com.elementalmod.mixin;

import com.elementalmod.entity.Stoppable;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TickRateManager.class)
abstract class TickRateManagerMixin {
	/** The game can stop everything at once. This stops single entities, or lets them go slower, on both sides. */
	@Inject(method = "isEntityFrozen", at = @At("HEAD"), cancellable = true)
	private void elementalmod$stopOne(Entity entity, CallbackInfoReturnable<Boolean> info) {
		if (Stoppable.skips(entity)) {
			info.setReturnValue(true);
		}
	}
}
