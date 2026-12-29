package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.BendingAnimations;
import com.elementalmod.client.bending.WaterSurfEffect;
import com.elementalmod.client.render.BendableLimb;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
	@Shadow
	@Final
	public ModelPart head;
	@Shadow
	@Final
	public ModelPart hat;
	@Shadow
	@Final
	public ModelPart body;
	@Shadow
	@Final
	public ModelPart rightArm;
	@Shadow
	@Final
	public ModelPart leftArm;
	@Shadow
	@Final
	public ModelPart rightLeg;
	@Shadow
	@Final
	public ModelPart leftLeg;

	@Unique
	private boolean elementalmod$bent;

	/** All players share one model, and the game itself does not put back everything a bending pose moves. */
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
	private void elementalmod$straighten(LivingEntity entity, float walkPosition, float walkSpeed, float age,
			float headYaw, float headPitch, CallbackInfo info) {
		if (elementalmod$bent) {
			List.of(head, hat, body, rightArm, leftArm, rightLeg, leftLeg).forEach(ModelPart::resetPose);
			elementalmod$bent = false;
		} else {
			// Whatever else has bent a limb, it does not stay like that.
			List.of(rightArm, leftArm, rightLeg, leftLeg).forEach(limb -> BendableLimb.set(limb, 0.0f, 0.0f));
		}
	}

	/** Runs before PlayerModel copies the limbs to the sleeves and trouser legs, so those follow. */
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void elementalmod$bendingPose(LivingEntity entity, float walkPosition, float walkSpeed, float age,
			float headYaw, float headPitch, CallbackInfo info) {
		HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
		WaterSurfEffect.turnHead(entity, model);
		elementalmod$bent = BendingAnimations.pose(entity, model, age);
	}
}
