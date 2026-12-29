package com.elementalmod.ability.metal;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.CableEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Shoots a steel cable. On a wall the player swings from it, and somebody else it pulls them over to. The same key lets go. */
public class CablesAbility extends Ability {
	private static final double RANGE = 36.0;
	private static final double LONG_CABLE_RANGE = 14.0;
	private static final double ENEMY_RANGE = 26.0;
	/** Whoever looks just past a wall still hooks into it. Rings of tries around the aim, in degrees. */
	private static final float[] BESIDE = {4.0f, 8.0f, 13.0f};
	private static final int TRIES = 8;

	public CablesAbility(ResourceLocation id) {
		super(id, 20, 12);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public SubBending sub() {
		return SubBending.METAL;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		if (player.getVehicle() instanceof CableEntity) {
			player.stopRiding();
			return true;
		}
		return false;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (player.isPassenger() || player.isSleeping() || Targeting.isHeld(player)) {
			return false;
		}
		double more = BendingManager.has(player, Skill.LONG_CABLE) ? LONG_CABLE_RANGE : 0.0;
		LivingEntity target = Targeting.aimedAt(player, ENEMY_RANGE + more);
		BlockHitResult wall = target == null ? wall(player, RANGE + more) : null;
		if (target == null && wall == null) {
			return Targeting.refuse(player, "cables.no_hold");
		}
		CableEntity cable = target != null ? new CableEntity(player, target.getBoundingBox().getCenter(), null, target)
				: new CableEntity(player, wall.getLocation(), wall.getBlockPos(), null);
		player.level().addFreshEntity(cable);
		player.startRiding(cable, true);
		BendingMotion.CABLES.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.CABLE_SHOOT, SoundSource.PLAYERS, 1.0f, 1.0f);
		return true;
	}

	@Nullable
	private static BlockHitResult wall(ServerPlayer player, double range) {
		BlockHitResult hit = look(player, 0.0f, 0.0f, range);
		for (int ring = 0; hit == null && ring < BESIDE.length; ring++) {
			for (int i = 0; hit == null && i < TRIES; i++) {
				// Upward first, because from there one swings best.
				double angle = Math.PI * 2.0 * ((i + 1) / 2 * (i % 2 == 0 ? 1 : -1)) / TRIES;
				hit = look(player, (float) (-Math.cos(angle) * BESIDE[ring]), (float) (Math.sin(angle) * BESIDE[ring]), range);
			}
		}
		return hit;
	}

	@Nullable
	private static BlockHitResult look(ServerPlayer player, float pitch, float yaw, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 way = Vec3.directionFromRotation(player.getXRot() + pitch, player.getYRot() + yaw);
		BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(way.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		// Not into the ground right before the feet.
		return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(eye) < 3.0 ? null : hit;
	}
}
