package com.elementalmod.mixin;

import com.elementalmod.entity.CloudEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityMixin {
	/** A cloud only carries whoever is above it. From below and from the side everybody passes through. */
	@Inject(method = "canCollideWith", at = @At("HEAD"), cancellable = true)
	private void elementalmod$passThroughClouds(Entity other, CallbackInfoReturnable<Boolean> info) {
		if (other instanceof CloudEntity cloud && !cloud.carries((Entity) (Object) this)) {
			info.setReturnValue(false);
		}
	}
}
