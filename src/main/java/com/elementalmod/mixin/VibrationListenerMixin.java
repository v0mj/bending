package com.elementalmod.mixin;

import com.elementalmod.entity.DeadAirEntity;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VibrationSystem.Listener.class)
abstract class VibrationListenerMixin {
	@Shadow
	public abstract PositionSource getListenerSource();

	/** Wardens and sculk listen, so dead air keeps sounds from them as well. */
	@Inject(method = "handleGameEvent", at = @At("HEAD"), cancellable = true)
	private void elementalmod$missSwallowed(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 place,
			CallbackInfoReturnable<Boolean> info) {
		if (DeadAirEntity.swallows(level, place, getListenerSource().getPosition(level).orElse(null))) {
			info.setReturnValue(false);
		}
	}
}
