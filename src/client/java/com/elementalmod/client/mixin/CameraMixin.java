package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.ShadowDiveEffect;
import com.elementalmod.client.bending.ShadowGiantEffect;
import com.elementalmod.entity.MoleEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Camera.class)
abstract class CameraMixin {
	private static final float MOLE_EYES = 0.55f;
	private static final float MOLE_BEHIND = 1.5f;

	@Shadow
	private Entity entity;

	@ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
	private float elementalmod$behindGiant(float distance) {
		return ShadowGiantEffect.viewDistance(entity, distance);
	}

	/** The eyes of a mole are close to the grass. The view is higher, or there would be nothing but turf in it. Those of a shadow are lower. */
	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeHeight()F"))
	private float elementalmod$aboveMole(float height) {
		if (!MoleEntity.isUnder(entity)) {
			return ShadowDiveEffect.eyeHeight(entity, height);
		}
		return height + (Minecraft.getInstance().options.getCameraType().isFirstPerson() ? MOLE_EYES : MOLE_BEHIND);
	}
}
