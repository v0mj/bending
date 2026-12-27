package com.elementalmod.client.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Player.class)
public interface PlayerAccessor {
	/** Ticks within which another press of jump makes a creative player fly. */
	@Accessor("jumpTriggerTime")
	void elementalmod$setJumpTriggerTime(int ticks);
}
