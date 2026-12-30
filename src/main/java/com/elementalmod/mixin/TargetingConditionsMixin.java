package com.elementalmod.mixin;

import com.elementalmod.bending.Ink;
import com.elementalmod.entity.DeadAirEntity;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.entity.ShadowDiveEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TargetingConditions.class)
abstract class TargetingConditionsMixin {
	/** Mobs usually notice whoever is near, even behind them. Deaf ones have to see them, nobody finds a mole or a shadow, and ink in the eyes hides everybody. */
	@Inject(method = "test", at = @At("HEAD"), cancellable = true)
	private void elementalmod$missWhatIsNotHeard(@Nullable LivingEntity mob, LivingEntity target, CallbackInfoReturnable<Boolean> info) {
		if (mob != null && !mob.level().isClientSide && (DeadAirEntity.isUnnoticed(mob, target) || MoleEntity.isUnder(target)
				|| Ink.isLostTo(mob, target) || ShadowDiveEntity.isDiving(target) || FadeEntity.isFaded(target))) {
			info.setReturnValue(false);
		}
	}
}
