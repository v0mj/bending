package com.elementalmod.mixin;

import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.bending.Attunement;
import com.elementalmod.entity.CloudEntity;
import com.elementalmod.entity.Stoppable;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityMixin implements Stoppable {
	@Unique
	private long elementalmod$stoppedUntil = -1L;
	@Unique
	private long elementalmod$slowUntil = -1L;

	@Override
	public void elementalmod$stop(long until) {
		elementalmod$stoppedUntil = until;
	}

	@Override
	public void elementalmod$slow(long until) {
		elementalmod$slowUntil = until;
	}

	@Override
	public boolean elementalmod$isStopped() {
		return elementalmod$stoppedUntil >= 0L && ((Entity) (Object) this).level().getGameTime() <= elementalmod$stoppedUntil;
	}

	@Override
	public boolean elementalmod$isSlow() {
		return elementalmod$slowUntil >= 0L && ((Entity) (Object) this).level().getGameTime() <= elementalmod$slowUntil;
	}

	/** A cloud only carries whoever is above it. From below and from the side everybody passes through. */
	@Inject(method = "canCollideWith", at = @At("HEAD"), cancellable = true)
	private void elementalmod$passThroughClouds(Entity other, CallbackInfoReturnable<Boolean> info) {
		if (other instanceof CloudEntity cloud && !cloud.carries((Entity) (Object) this)) {
			info.setReturnValue(false);
		}
	}

	/** Neither fire nor lava burns whoever bends fire or lava, and no flames cover their view. */
	@Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
	private void elementalmod$atHomeInFire(CallbackInfoReturnable<Boolean> info) {
		if (Attunement.is((Entity) (Object) this, Element.FIRE) || Attunement.is((Entity) (Object) this, SubBending.LAVA)) {
			info.setReturnValue(true);
		}
	}
}
