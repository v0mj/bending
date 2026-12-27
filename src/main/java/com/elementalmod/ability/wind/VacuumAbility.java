package com.elementalmod.ability.wind;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.VacuumEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A clap takes the air out of one place. Everyone around it is yanked in, then the air slams back and throws
 * them out.
 *
 * <p>Beats in ticks: 0 the arms open, 4 the clap, 22 the air slams back.
 */
public class VacuumAbility extends Ability {
	private static final double RANGE = 16.0;
	private static final double LONG_BREATH_RANGE = 6.0;
	/** The middle is this far above the ground, so nobody is pulled into it. */
	private static final double ABOVE_GROUND = 1.3;

	public VacuumAbility(ResourceLocation id) {
		super(id, 40, 240);
	}

	@Override
	public Element element() {
		return Element.WIND;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		Vec3 place = place(player);
		player.level().addFreshEntity(new VacuumEntity(player, place));
		BendingMotion.VACUUM.play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.VACUUM_CLAP, SoundSource.PLAYERS, 0.9f, 1.0f);
		return true;
	}

	private static Vec3 place(ServerPlayer player) {
		double range = RANGE + (BendingManager.has(player, Skill.LONG_BREATH) ? LONG_BREATH_RANGE : 0.0);
		LivingEntity target = Targeting.find(player, range);
		if (target != null) {
			return target.getBoundingBox().getCenter().add(0.0, 0.4, 0.0);
		}
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		BlockHitResult hit = clip(player, eye, eye.add(look.scale(range)));
		// A little off a wall, or everyone would only be pressed against it.
		Vec3 place = hit.getType() == HitResult.Type.MISS ? hit.getLocation() : hit.getLocation().subtract(look.scale(0.6));
		double ground = clip(player, place, place.subtract(0.0, ABOVE_GROUND, 0.0)).getLocation().y;
		return new Vec3(place.x, Math.max(place.y, ground + ABOVE_GROUND), place.z);
	}

	private static BlockHitResult clip(ServerPlayer player, Vec3 from, Vec3 to) {
		return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
	}
}
