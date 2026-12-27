package com.elementalmod.client.mixin;

import com.elementalmod.client.render.BendableLimb;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	/** A held item stays in the hand when the elbow bends. */
	@Inject(method = "translateToHand", at = @At("TAIL"))
	private void elementalmod$followElbow(HumanoidArm arm, PoseStack pose, CallbackInfo info) {
		PlayerModel<?> model = (PlayerModel<?>) (Object) this;
		BendableLimb.follow(arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm, pose);
	}
}
