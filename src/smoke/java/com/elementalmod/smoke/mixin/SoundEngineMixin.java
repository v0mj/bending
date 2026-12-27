package com.elementalmod.smoke.mixin;

import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
	/**
	 * The test is silent. The game acts as if the computer had no speakers. With ALSOFT_DRIVERS=null the
	 * sound library itself plays into nothing, and then the volume of sounds can be tested as well.
	 */
	@Inject(method = "loadLibrary", at = @At("HEAD"), cancellable = true)
	private void smoke$stayQuiet(CallbackInfo info) {
		if (!"null".equals(System.getenv("ALSOFT_DRIVERS"))) {
			info.cancel();
		}
	}
}
