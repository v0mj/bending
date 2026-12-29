package com.elementalmod.ability.lightning;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Lightning;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.BoltEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * The player turns into lightning for an instant and is where they looked, through whoever stands between. With Twin Flash
 * a second one right after it is free.
 */
public class FlashAbility extends Ability {
	private static final double RANGE = 12.0;
	/** What Far Flash adds. */
	private static final double FAR_FLASH = 4.0;
	private static final double SHORTEST = 1.5;
	private static final double STEP = 0.25;
	/** How far beside the way somebody is still hit. */
	private static final double WIDTH = 0.9;
	private static final float DAMAGE = 4.0f;
	/** What Hot Trail adds. */
	private static final float HOT_TRAIL = 3.0f;
	/** The player comes out of it with this speed. */
	private static final double SPEED = 0.55;
	private static final int TWIN_TICKS = 40;

	/** Until when a second flash is free. */
	private final Map<UUID, Long> twins = new HashMap<>();

	public FlashAbility(ResourceLocation id) {
		super(id, 20, 70);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public SubBending sub() {
		return SubBending.LIGHTNING;
	}

	@Override
	public boolean stop(ServerPlayer player) {
		Long until = twins.remove(player.getUUID());
		return until != null && player.level().getGameTime() <= until && flash(player);
	}

	@Override
	public boolean cast(ServerPlayer player) {
		if (!flash(player)) {
			return Targeting.refuse(player, "flash.no_room");
		}
		if (BendingManager.has(player, Skill.TWIN_FLASH)) {
			twins.put(player.getUUID(), player.level().getGameTime() + TWIN_TICKS);
		}
		return true;
	}

	private static boolean flash(ServerPlayer player) {
		Vec3 goal = goal(player);
		if (goal == null) {
			return false;
		}
		Vec3 middle = new Vec3(0.0, player.getBbHeight() * 0.55, 0.0);
		Vec3 from = player.position().add(middle);
		Vec3 to = goal.add(middle);
		BoltEntity trail = new BoltEntity(player, List.of(from, to), 0.35f, false);
		for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(WIDTH + 1.0),
				other -> Targeting.canHurt(player, other) && (other.getBoundingBox().inflate(WIDTH).clip(from, to).isPresent() || other.getBoundingBox().inflate(WIDTH).contains(from)))) {
			Lightning.strike(trail, player, other, DAMAGE + (BendingManager.has(player, Skill.HOT_TRAIL) ? HOT_TRAIL : 0.0f));
		}
		player.level().addFreshEntity(trail);
		player.stopRiding();
		player.level().playSound(null, from.x, from.y, from.z, ModSounds.FLASH, SoundSource.PLAYERS, 1.0f, 1.0f);
		player.teleportTo(goal.x, goal.y, goal.z);
		player.resetFallDistance();
		player.setDeltaMovement(player.getLookAngle().scale(SPEED));
		player.hurtMarked = true;
		player.level().playSound(null, goal.x, goal.y, goal.z, ModSounds.FLASH, SoundSource.PLAYERS, 1.0f, 1.3f);
		BendingMotion.FLASH.play(player);
		return true;
	}

	/** The farthest place in sight along the look where the player fits, for their feet, or null. */
	@Nullable
	private static Vec3 goal(ServerPlayer player) {
		double range = RANGE + (BendingManager.has(player, Skill.FAR_FLASH) ? FAR_FLASH : 0.0);
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		double seen = player.level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation().distanceTo(eye);
		for (double along = seen; along >= SHORTEST; along -= STEP) {
			Vec3 place = eye.add(look.scale(along));
			// With the eyes there, or else standing on the ground they looked at.
			for (Vec3 feet : List.of(place.subtract(0.0, player.getEyeHeight(), 0.0), place.add(0.0, 0.02, 0.0))) {
				if (player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(feet).deflate(1.0e-4))) {
					return feet;
				}
			}
		}
		return null;
	}
}
