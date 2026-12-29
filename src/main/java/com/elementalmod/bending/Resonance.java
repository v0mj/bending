package com.elementalmod.bending;

import com.elementalmod.ability.Targeting;
import com.elementalmod.entity.DeadAirEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The rules of sound, the sub bending of wind. It has no meter, like wind. Whoever is hit goes on ringing for a while, and
 * the next sound hurts them more. Dead Air swallows it: in there nobody can bend it, and it does nothing to whoever is deaf.
 */
public final class Resonance {
	private static final int RINGING_TICKS = 80;
	private static final int FIRST_NOTE_TICKS = 140;
	private static final float RINGING = 1.25f;
	private static final float BREAKING_POINT = 1.5f;
	private static final float PLAYER_SHARE = 0.55f;

	/** Who is ringing, and until which game time. */
	private static final Map<UUID, Long> RINGING_UNTIL = new HashMap<>();

	private Resonance() {
	}

	/** One blow with sound. Returns false when it did not hurt. */
	public static boolean strike(Entity sound, LivingEntity bender, LivingEntity target, float damage) {
		if (isDeaf(target)) {
			return false;
		}
		target.invulnerableTime = 0;
		long now = target.level().getGameTime();
		boolean rings = RINGING_UNTIL.getOrDefault(target.getUUID(), 0L) > now;
		float more = !rings ? 1.0f : BendingManager.has(bender, Skill.BREAKING_POINT) ? BREAKING_POINT : RINGING;
		if (!target.hurt(sound.damageSources().thrown(sound, bender), damage * more * (target instanceof Player ? PLAYER_SHARE : 1.0f))) {
			return false;
		}
		RINGING_UNTIL.values().removeIf(until -> until <= now);
		RINGING_UNTIL.put(target.getUUID(), now + (BendingManager.has(bender, Skill.FIRST_NOTE) ? FIRST_NOTE_TICKS : RINGING_TICKS));
		return true;
	}

	/** Throws somebody away from a place. Whoever is held stays where they are. */
	public static void push(LivingEntity target, Vec3 from, double speed, double upward) {
		double share = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (share <= 0.0 || isDeaf(target) || Targeting.isHeld(target)) {
			return;
		}
		Vec3 out = target.position().subtract(from).multiply(1.0, 0.0, 1.0);
		out = out.length() < 0.05 ? Vec3.directionFromRotation(0.0f, target.getYRot() + 180.0f) : out.normalize();
		target.setDeltaMovement(out.scale(speed).add(0.0, upward, 0.0).scale(share));
		target.hasImpulse = true;
		target.hurtMarked = target instanceof ServerPlayer;
	}

	/** Whether no sound gets to somebody. */
	public static boolean isDeaf(LivingEntity target) {
		return target.level() instanceof ServerLevel level && DeadAirEntity.swallows(level, target.getEyePosition(), target.getEyePosition());
	}

	/** Whether the player stands in air that carries no sound. Tells them so. */
	public static boolean isMuted(ServerPlayer player) {
		return DeadAirEntity.swallows(player.serverLevel(), player.getEyePosition(), null) && !Targeting.refuse(player, "sound.silence");
	}

	static void reset() {
		RINGING_UNTIL.clear();
	}
}
