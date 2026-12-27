package com.elementalmod.client.bending;

import com.elementalmod.client.render.Flames;
import com.elementalmod.entity.DragonBreathEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws Dragon Breath: flames that leave the mouth, swell on their way and lick along whatever they meet. */
public final class DragonBreathEffect {
	private static final int FLAMES_PER_TICK = 16;
	private static final int FLIGHT_TICKS = 13;
	/** What the first tick of the flight is of the whole way. The flames lose speed on it. */
	private static final double SPEED_SHARE = 0.1;

	private DragonBreathEffect() {
	}

	public static boolean isBreathing(Player player) {
		return DragonBreathEntity.of(player) != null;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof DragonBreathEntity breath && breath.owner() != null) {
				breathe(client, breath, breath.owner());
			}
		}
	}

	private static void breathe(Minecraft client, DragonBreathEntity breath, LivingEntity owner) {
		Vec3 look = owner.getLookAngle();
		boolean ownEyes = owner == client.player && !client.gameRenderer.getMainCamera().isDetached();
		// From one's own eyes the mouth is just below the view.
		Vec3 mouth = owner.getEyePosition().add(look.scale(ownEyes ? 0.55 : 0.35)).add(0.0, ownEyes ? -0.3 : -0.12, 0.0);
		if (breath.tickCount < DragonBreathEntity.START_TICK) {
			// The air glows as it is drawn in.
			for (int i = 0; i < 2; i++) {
				Vec3 from = mouth.add(look.scale(1.3)).add(Flames.spread3(1.4));
				Flames.spark(from, mouth.subtract(from).scale(0.22).add(0.0, 0.05, 0.0), breath.isBlue());
			}
			return;
		}
		double speed = breath.range() * SPEED_SHARE;
		Vec3 motion = owner.getDeltaMovement().multiply(1.0, 0.0, 1.0);
		for (int i = 0; i < FLAMES_PER_TICK; i++) {
			double part = Flames.chance();
			Vec3 way = look.add(Flames.spread3(0.3)).scale(speed * (0.85 + 0.3 * Flames.chance()));
			Flames.stream(mouth.add(way.scale(part)), way.add(motion.scale(0.5)), 0.3f + 0.32f * Flames.chance(), FLIGHT_TICKS + (int) (3 * Flames.chance()), breath.isBlue());
		}
		for (int i = 0; i < 2; i++) {
			Flames.spark(mouth.add(look), look.scale(speed * 0.9).add(Flames.spread3(0.3)), breath.isBlue());
		}
		if (breath.tickCount % 3 == 0) {
			Flames.smoke(mouth.add(look.scale(breath.range() * 0.85)).add(Flames.spread3(1.0)), new Vec3(0.0, 0.05, 0.0), 0.35f);
		}
	}
}
