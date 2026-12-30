package com.elementalmod.ability.time;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.ClockFaceEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Lays the face of a clock on the ground where the player looks. */
public class ClockFaceAbility extends Ability {
	private static final double RANGE = 20.0;

	public ClockFaceAbility(ResourceLocation id) {
		super(id, 45, 260);
	}

	@Override
	public Element element() {
		return Element.TIME;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		LivingEntity target = Targeting.aimedAt(player, RANGE);
		Vec3 place = target == null ? Ground.lookedAt(player, RANGE) : Ground.surface(player, target.position(), 0.5, 6.0);
		player.level().addFreshEntity(new ClockFaceEntity(player, place));
		BendingMotion.CLOCK_FACE.play(player);
		player.level().playSound(null, place.x, place.y, place.z, ModSounds.CLOCK_FACE, SoundSource.PLAYERS, 1.3f, 1.0f);
		return true;
	}
}
