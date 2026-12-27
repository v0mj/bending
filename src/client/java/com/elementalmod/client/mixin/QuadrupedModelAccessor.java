package com.elementalmod.client.mixin;

import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(QuadrupedModel.class)
public interface QuadrupedModelAccessor {
	@Accessor("body")
	ModelPart elementalmod$body();

	@Accessor("rightHindLeg")
	ModelPart elementalmod$rightHindLeg();

	@Accessor("leftHindLeg")
	ModelPart elementalmod$leftHindLeg();

	@Accessor("rightFrontLeg")
	ModelPart elementalmod$rightFrontLeg();

	@Accessor("leftFrontLeg")
	ModelPart elementalmod$leftFrontLeg();
}
