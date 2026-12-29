package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.SkyMood;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Colors the sky and the clouds in it, see SkyMood. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
	private void elementalmod$colorSky(Vec3 camera, float partialTick, CallbackInfoReturnable<Vec3> info) {
		info.setReturnValue(SkyMood.on(info.getReturnValue(), partialTick));
	}

	@Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
	private void elementalmod$colorClouds(float partialTick, CallbackInfoReturnable<Vec3> info) {
		info.setReturnValue(SkyMood.on(info.getReturnValue(), partialTick));
	}
}
