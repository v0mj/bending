package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.DeadAirEffect;
import com.elementalmod.client.bending.Silence;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/** Dead air swallows sounds: new ones, and those that already play when it comes or goes. */
@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
	@Shadow
	@Final
	private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

	@Shadow
	private float calculateVolume(SoundInstance sound) {
		throw new AssertionError();
	}

	@ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
	private float elementalmod$swallow(float volume, SoundInstance sound) {
		return Silence.volume(sound, volume);
	}

	@ModifyExpressionValue(method = "play", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
	private float elementalmod$swallowNew(float volume, @Local(argsOnly = true) SoundInstance sound) {
		DeadAirEffect.onSound(sound);
		return Silence.volume(sound, volume);
	}

	@Inject(method = "tickNonPaused", at = @At("TAIL"))
	private void elementalmod$swallowPlaying(CallbackInfo info) {
		if (Silence.isActive()) {
			instanceToChannel.forEach((sound, handle) -> {
				float volume = calculateVolume(sound);
				handle.execute(channel -> channel.setVolume(volume));
			});
		}
	}
}
