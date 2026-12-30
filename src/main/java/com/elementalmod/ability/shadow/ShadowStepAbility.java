package com.elementalmod.ability.shadow;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Shadow;
import com.elementalmod.bending.Skill;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.entity.ShadowClawsEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Out of the shadow of whoever the player looks at, right behind them, with a blow. */
public class ShadowStepAbility extends Ability {
	private static final double RANGE = 24.0;
	private static final double RANGE_FAR = 36.0;
	private static final float DAMAGE = 7.0f;
	private static final float DAMAGE_FAR = 10.0f;

	public ShadowStepAbility(ResourceLocation id) {
		super(id, 20, 70);
	}

	@Override
	public Element element() {
		return Element.SHADOW;
	}

	@Override
	public boolean cast(ServerPlayer player) {
		boolean far = BendingManager.has(player, Skill.FAR_STEP);
		LivingEntity target = Targeting.aimedAt(player, far ? RANGE_FAR : RANGE);
		if (target == null) {
			return Targeting.refuse(player, "no_target");
		}
		Vec3 place = behind(player, target);
		if (place == null) {
			return Targeting.refuse(player, "flash.no_room");
		}
		player.displayClientMessage(Component.empty(), true);
		FadeEntity.end(player);
		Vec3 from = player.position();
		Vec3 way = target.getEyePosition().subtract(place.add(0.0, player.getEyeHeight(), 0.0));
		float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
		player.stopRiding();
		Shadow.spray(player.serverLevel(), from.add(0.0, 1.0, 0.0), 30, 0.35, 0.05);
		player.teleportTo(player.serverLevel(), place.x, place.y, place.z, yaw, Mth.clamp(pitch, -50.0f, 50.0f));
		player.resetFallDistance();
		player.setDeltaMovement(Vec3.ZERO);
		player.hurtMarked = true;
		Shadow.spray(player.serverLevel(), place.add(0.0, 1.0, 0.0), 30, 0.35, 0.08);
		player.level().playSound(null, from.x, from.y, from.z, ModSounds.STEP_GO, SoundSource.PLAYERS, 0.8f, 1.0f);
		player.level().playSound(null, place.x, place.y, place.z, ModSounds.STEP_STRIKE, SoundSource.PLAYERS, 1.0f, 1.0f);
		Shadow.surfaced(player);
		// The blow needs something that struck it.
		ShadowClawsEntity blow = new ShadowClawsEntity(player);
		if (Shadow.strike(blow, player, target, far ? DAMAGE_FAR : DAMAGE)) {
			target.knockback(0.3, -way.x, -way.z);
		}
		BendingMotion.SHADOW_STEP.play(player);
		return true;
	}

	/** A place for the feet right behind somebody, or else beside or ahead of them. */
	@Nullable
	private static Vec3 behind(ServerPlayer player, LivingEntity target) {
		double away = target.getBbWidth() / 2.0 + 1.0;
		for (int turn : new int[] {180, 145, 215, 110, 250, 70, 290, 0}) {
			Vec3 aside = target.position().add(Vec3.directionFromRotation(0.0f, target.getYRot() + turn).scale(away));
			for (double up : new double[] {0.02, 1.02, -0.98}) {
				Vec3 place = aside.add(0.0, up, 0.0);
				if (player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(place).deflate(1.0e-4))) {
					return place;
				}
			}
		}
		return null;
	}
}
