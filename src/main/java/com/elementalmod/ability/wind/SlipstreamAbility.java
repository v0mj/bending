package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.SlipstreamEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Opens a river of air from the player to where they look. It takes them along at once. */
public class SlipstreamAbility extends Ability {
	private static final double RANGE = 28.0;
	private static final double MIN_LENGTH = 4.0;
	/** Room between the end of the stream and a wall. */
	private static final double WALL_DISTANCE = 1.2;

	public SlipstreamAbility(ResourceLocation id) {
		super(id, 30, 120);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		HitResult hit = player.level().clip(new ClipContext(eye, eye.add(look.scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		double length = hit.getType() == HitResult.Type.MISS ? RANGE : eye.distanceTo(hit.getLocation()) - WALL_DISTANCE;
		if (length < MIN_LENGTH) {
			return Targeting.refuse(player, "no_room");
		}
		player.displayClientMessage(Component.empty(), true);
		Vec3 start = player.getBoundingBox().getCenter();
		player.level().addFreshEntity(new SlipstreamEntity(player.level(), player, start, eye.add(look.scale(length))));
		BendingMotion.SLIPSTREAM.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.SLIPSTREAM_OPEN, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
