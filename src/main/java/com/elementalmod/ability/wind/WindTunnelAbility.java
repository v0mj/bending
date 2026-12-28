package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.WindTunnelEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Opens a tunnel of air from the player to where they look. It takes them along at once, and brings everybody through in both directions. */
public class WindTunnelAbility extends Ability {
	private static final double RANGE = 48.0;
	private static final double LONG_BREATH_RANGE = 12.0;
	private static final double MIN_LENGTH = 4.0;
	/** Room between the end of the tunnel and a wall. */
	private static final double WALL_DISTANCE = 1.2;

	public WindTunnelAbility(ResourceLocation id) {
		super(id, 30, 160);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		double range = RANGE + (BendingManager.has(player, Skill.LONG_BREATH) ? LONG_BREATH_RANGE : 0.0);
		HitResult hit = player.level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		double length = hit.getType() == HitResult.Type.MISS ? range : eye.distanceTo(hit.getLocation()) - WALL_DISTANCE;
		if (length < MIN_LENGTH) {
			return Targeting.refuse(player, "no_room");
		}
		player.displayClientMessage(Component.empty(), true);
		Vec3 start = player.getBoundingBox().getCenter();
		player.level().addFreshEntity(new WindTunnelEntity(player.level(), player, start, eye.add(look.scale(length))));
		BendingMotion.WIND_TUNNEL.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				ModSounds.WIND_TUNNEL_OPEN, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}
}
