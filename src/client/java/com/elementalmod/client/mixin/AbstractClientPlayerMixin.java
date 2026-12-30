package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.ClockRideEffect;
import com.elementalmod.client.bending.CloudDragonEffect;
import com.elementalmod.client.bending.FastForwardEffect;
import com.elementalmod.client.bending.FireJetsEffect;
import com.elementalmod.client.bending.InkSlideEffect;
import com.elementalmod.client.bending.LavaSurfEffect;
import com.elementalmod.client.bending.PaperPunchEffect;
import com.elementalmod.client.bending.ShadowDiveEffect;
import com.elementalmod.client.bending.SoundBarrierEffect;
import com.elementalmod.client.bending.WindTunnelEffect;
import com.elementalmod.client.bending.WaterSurfEffect;
import com.elementalmod.client.bending.WhirlballEffect;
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
	private void elementalmod$bendingSpeed(CallbackInfoReturnable<Float> info) {
		float effect = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
		AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
		float wider = WaterSurfEffect.fieldOfView(player) * WindTunnelEffect.fieldOfView(player) * WhirlballEffect.fieldOfView(player)
				* FireJetsEffect.fieldOfView(player) * CloudDragonEffect.fieldOfView(player) * SoundBarrierEffect.fieldOfView(player)
				* LavaSurfEffect.fieldOfView(player) * InkSlideEffect.fieldOfView(player) * PaperPunchEffect.fieldOfView(player)
				* ShadowDiveEffect.fieldOfView(player) * ClockRideEffect.fieldOfView(player) * FastForwardEffect.fieldOfView(player);
		info.setReturnValue(info.getReturnValue() * Mth.lerp(effect, 1.0f, wider));
	}
}
