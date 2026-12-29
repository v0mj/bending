package com.elementalmod.client.mixin;

import com.elementalmod.client.bending.ObsidianEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends Input {
	/** Nobody can walk inside of a shell of obsidian. */
	@Inject(method = "tick", at = @At("TAIL"))
	private void elementalmod$standInShell(boolean slowly, float share, CallbackInfo info) {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null && client.player.input == (Object) this && ObsidianEffect.isInside(client.player)) {
			up = false;
			down = false;
			left = false;
			right = false;
			forwardImpulse = 0.0f;
			leftImpulse = 0.0f;
			jumping = false;
		}
	}
}
