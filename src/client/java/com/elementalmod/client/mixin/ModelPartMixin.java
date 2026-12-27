package com.elementalmod.client.mixin;

import com.elementalmod.client.render.BendableLimb;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(ModelPart.class)
abstract class ModelPartMixin implements BendableLimb {
	@Shadow
	public boolean visible;
	@Shadow
	public boolean skipDraw;
	@Shadow
	@Final
	private List<ModelPart.Cube> cubes;
	@Shadow
	@Final
	private Map<String, ModelPart> children;

	@Unique
	private float elementalmod$angle;
	@Unique
	private float elementalmod$jointAt;

	@Shadow
	public abstract void translateAndRotate(PoseStack pose);

	@Override
	public float elementalmod$bend() {
		return elementalmod$angle;
	}

	@Override
	public float elementalmod$joint() {
		return elementalmod$jointAt;
	}

	@Override
	public void elementalmod$setBend(float angle, float joint) {
		elementalmod$angle = angle;
		elementalmod$jointAt = joint;
	}

	/** This is how sleeves, trouser legs and armor follow the limbs. */
	@Inject(method = "copyFrom", at = @At("TAIL"))
	private void elementalmod$copyBend(ModelPart other, CallbackInfo info) {
		BendableLimb limb = (BendableLimb) (Object) other;
		elementalmod$setBend(limb.elementalmod$bend(), limb.elementalmod$joint());
	}

	@Inject(method = "loadPose", at = @At("TAIL"))
	private void elementalmod$straighten(PartPose pose, CallbackInfo info) {
		elementalmod$angle = 0.0f;
	}

	@WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V")
	private void elementalmod$drawBent(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color, Operation<Void> original) {
		if (elementalmod$angle == 0.0f || !visible) {
			original.call(pose, buffer, light, overlay, color);
			return;
		}
		pose.pushPose();
		translateAndRotate(pose);
		if (!skipDraw) {
			BendableLimb.draw(cubes, pose.last(), buffer, light, overlay, color, elementalmod$angle, elementalmod$jointAt);
		}
		for (ModelPart child : children.values()) {
			child.render(pose, buffer, light, overlay, color);
		}
		pose.popPose();
	}
}
