package com.elementalmod.ability.wind;

import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.TornadoEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * Twists the air ahead of the player into a tornado. It grows while the key is held, and then goes where the
 * player looks. The same key ends it early, and it flings out everyone it carries.
 */
public class TornadoAbility extends ChargedAbility {
	private static final double AHEAD = 4.0;

	public TornadoAbility(ResourceLocation id) {
		super(id, 60, 85, 400, 40);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		TornadoEntity tornado = TornadoEntity.of(player);
		if (tornado == null) {
			return false;
		}
		tornado.end();
		return true;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 place = player.level().clip(new ClipContext(eye, eye.add(Vec3.directionFromRotation(0.0f, player.getYRot()).scale(AHEAD)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		player.level().addFreshEntity(new TornadoEntity(player, new Vec3(place.x, player.getY() + 0.1, place.z)));
		BendingMotion.TORNADO.play(player);
		player.level().playSound(null, place.x, player.getY(), place.z, ModSounds.TORNADO_START, SoundSource.PLAYERS, 1.0f, 0.8f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		TornadoEntity tornado = TornadoEntity.of(player);
		if (tornado != null && tornado.isHeld()) {
			tornado.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		TornadoEntity tornado = TornadoEntity.of(player);
		if (tornado != null && tornado.isHeld()) {
			tornado.grow(charge);
			tornado.letGo();
		}
	}
}
