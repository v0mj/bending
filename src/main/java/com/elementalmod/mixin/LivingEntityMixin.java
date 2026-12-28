package com.elementalmod.mixin;

import com.elementalmod.ability.Element;
import com.elementalmod.bending.Attunement;
import com.elementalmod.entity.Freezable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin extends Entity implements Freezable {
	@Unique
	private int elementalmod$frozenUntil = -1;

	private LivingEntityMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Override
	public void elementalmod$keepFrozen() {
		elementalmod$frozenUntil = tickCount + 2;
	}

	@Override
	public boolean elementalmod$isFrozen() {
		return tickCount <= elementalmod$frozenUntil;
	}

	/** Whoever bends water breathes in it. */
	@Inject(method = "canBreatheUnderwater", at = @At("HEAD"), cancellable = true)
	private void elementalmod$atHomeInWater(CallbackInfoReturnable<Boolean> info) {
		if (Attunement.is(this, Element.WATER)) {
			info.setReturnValue(true);
		}
	}

	/** Whoever is frozen neither moves nor thinks. */
	@Inject(method = "isImmobile", at = @At("HEAD"), cancellable = true)
	private void elementalmod$standFrozen(CallbackInfoReturnable<Boolean> info) {
		if (elementalmod$isFrozen()) {
			info.setReturnValue(true);
		}
	}
}
