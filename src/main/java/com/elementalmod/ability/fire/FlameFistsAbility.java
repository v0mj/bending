package com.elementalmod.ability.fire;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.FlameFistEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Fast punches that throw flames: right, left, and then a kick with a wide crescent of fire. Whoever
 * waits too long starts again with the right hand.
 */
public class FlameFistsAbility extends Ability {
	private static final int COMBO_TICKS = 30;
	private static final double AIM_RANGE = 24.0;
	private static final double NEAREST_AIM = 4.0;

	private static final Map<ServerPlayer, Combo> COMBOS = new WeakHashMap<>();

	public FlameFistsAbility(ResourceLocation id) {
		super(id, 4, 8);
	}

	@Override
	public Element element() {
		return Element.FIRE;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		long now = player.level().getGameTime();
		Combo last = COMBOS.get(player);
		int step = last == null || now - last.time > COMBO_TICKS ? 0 : (last.step + 1) % 3;
		COMBOS.put(player, new Combo(step, now));
		boolean kick = step == 2;

		Vec3 look = player.getLookAngle();
		Vec3 flat = Vec3.directionFromRotation(0.0f, player.getYRot());
		Vec3 right = new Vec3(-flat.z, 0.0, flat.x);
		Vec3 eye = player.getEyePosition();
		Vec3 from = eye.add(look.scale(0.7)).add(right.scale(step == 0 ? 0.28 : step == 1 ? -0.28 : 0.0)).add(0.0, kick ? -0.5 : -0.28, 0.0);
		HitResult view = player.pick(AIM_RANGE, 1.0f, false);
		Vec3 aim = view.getLocation().distanceTo(eye) < NEAREST_AIM ? eye.add(look.scale(NEAREST_AIM)) : view.getLocation();
		player.level().addFreshEntity(new FlameFistEntity(player, from, aim, kick));
		(step == 0 ? BendingMotion.FIRE_JAB : step == 1 ? BendingMotion.FIRE_CROSS : BendingMotion.FIRE_KICK).play(player);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), kick ? ModSounds.FLAME_KICK : ModSounds.FLAME_FIST,
				SoundSource.PLAYERS, 0.8f, 1.0f + 0.12f * step + 0.1f * player.getRandom().nextFloat());
		return true;
	}

	/** Which blow came last, and when. */
	private record Combo(int step, long time) {
	}
}
