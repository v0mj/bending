package com.elementalmod.smoke.mixin;

import com.elementalmod.smoke.SoundProbe;
import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Channel.class)
abstract class ChannelMixin {
	@Inject(method = "setVolume", at = @At("HEAD"))
	private void smoke$remember(float volume, CallbackInfo info) {
		SoundProbe.VOLUMES.put((Channel) (Object) this, volume);
	}
}
