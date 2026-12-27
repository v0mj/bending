package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.WaterSurfEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	/** Follows the game's own setting for how much speed may change the view. */
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void elementalmod$surfingSpeed(CallbackInfoReturnable<Float> info) {
		float effect = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
		float wider = WaterSurfEffect.fieldOfView((AbstractClientPlayer) (Object) this);
		info.setReturnValue(info.getReturnValue() * Mth.lerp(effect, 1.0f, wider));
	}
}
