package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.Silence;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SubtitleOverlay.class)
abstract class SubtitleOverlayMixin {
	/** What dead air swallows must not be readable either. */
	@Inject(method = "onPlaySound", at = @At("HEAD"), cancellable = true)
	private void elementalmod$hideSwallowed(SoundInstance sound, WeighedSoundEvents events, float range, CallbackInfo info) {
		if (Silence.of(sound) > 0.5f) {
			info.cancel();
		}
	}
}
