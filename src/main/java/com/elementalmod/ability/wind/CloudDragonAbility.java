package com.elementalmod.ability.wind;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.CloudDragonEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Calls a dragon of cloud that circles the player, longer the longer the key is held, and then flies where
 * they look. Pressing the key again puts the player on its back, and once more ends it.
 */
public class CloudDragonAbility extends ChargedAbility {
	public CloudDragonAbility(ResourceLocation id) {
		super(id, 90, 100, 700, 40);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		CloudDragonEntity dragon = CloudDragonEntity.of(player);
		if (dragon == null) {
			return false;
		}
		dragon.use(player);
		return true;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		player.level().addFreshEntity(new CloudDragonEntity(player));
		BendingMotion.CLOUD_DRAGON.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.CLOUD_DRAGON_GATHER, SoundSource.PLAYERS, 1.1f, 0.7f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		CloudDragonEntity dragon = CloudDragonEntity.of(player);
		if (dragon != null && dragon.isHeld()) {
			dragon.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		CloudDragonEntity dragon = CloudDragonEntity.of(player);
		if (dragon != null && dragon.isHeld()) {
			dragon.grow(charge);
			dragon.letGo();
			player.displayClientMessage(Component.translatable("message.elementalmod.cloud_dragon.ride"), true);
		}
	}
}
