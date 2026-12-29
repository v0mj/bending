package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.SkyMood;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Colors the horizon like the sky above it, see SkyMood. */
@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
	@Shadow
	private static float fogRed;
	@Shadow
	private static float fogGreen;
	@Shadow
	private static float fogBlue;

	@Inject(method = "setupColor", at = @At("TAIL"))
	private static void elementalmod$colorFog(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkness, CallbackInfo info) {
		float share = SkyMood.strength(partialTick);
		if (share > 0.0f && camera.getFluidInCamera() == FogType.NONE) {
			fogRed = Mth.lerp(share, fogRed, SkyMood.red());
			fogGreen = Mth.lerp(share, fogGreen, SkyMood.green());
			fogBlue = Mth.lerp(share, fogBlue, SkyMood.blue());
			RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0f);
		}
	}
}
