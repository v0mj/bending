package com.elementalmod.mixin;

import com.elementalmod.entity.CloudDragonEntity;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.entity.RideEntity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
	/**
	 * Whoever gets on something is set back to where the server last saw them. That message can arrive a tick
	 * before the one about the ride, and the player would jerk back. The rider's client moves our rides itself
	 * and says where it is, so it needs no set-back. The dragon only has to keep the view as it is.
	 */
	@WrapWithCondition(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;teleport(DDDFF)V"))
	private boolean elementalmod$getOnWithoutSetBack(ServerGamePacketListenerImpl connection, double x, double y, double z,
			float yRot, float xRot, Entity vehicle, boolean force) {
		return !(vehicle instanceof RideEntity || vehicle instanceof CloudDragonEntity);
	}

	/** Whoever leaves the world as a mole comes back on the ground and not in it. */
	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void elementalmod$saveMoleOnTop(CompoundTag tag, CallbackInfo info) {
		if (((Entity) (Object) this).getVehicle() instanceof MoleEntity mole) {
			ListTag place = new ListTag();
			place.add(DoubleTag.valueOf(mole.getX()));
			place.add(DoubleTag.valueOf(mole.getY()));
			place.add(DoubleTag.valueOf(mole.getZ()));
			tag.put("Pos", place);
		}
	}
}
