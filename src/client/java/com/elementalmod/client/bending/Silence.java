package com.elementalmod.client.bending;

import com.elementalmod.entity.DeadAirEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * How much of each sound dead air swallows on this client. A sound is quiet when it comes from inside of a
 * field, and all are when the player's own ears are in one. The clicks of menus stay.
 */
public final class Silence {
	/** Quiet enough that nobody hears it. At 0 the game would drop a sound, and music would never come back. */
	private static final float INAUDIBLE = 0.0001f;
	private static final float FADE_PER_TICK = 0.12f;

	private static final List<DeadAirEntity> FIELDS = new ArrayList<>();
	/** How deaf the player is, 0 to 1. */
	private static float deafness;
	private static boolean active;
	private static boolean wasActive;

	private Silence() {
	}

	public static void reset() {
		FIELDS.clear();
		deafness = 0.0f;
	}

	public static void tick(Minecraft client) {
		FIELDS.clear();
		if (client.level == null || client.player == null) {
			deafness = 0.0f;
			return;
		}
		float goal = 0.0f;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof DeadAirEntity field) {
				FIELDS.add(field);
				goal = Math.max(goal, field.silenceFor(client.player));
			}
		}
		deafness += Mth.clamp(goal - deafness, -FADE_PER_TICK, FADE_PER_TICK);
		wasActive = active;
		active = !FIELDS.isEmpty() || deafness > 0.0f;
	}

	/** Whether sounds that already play need a new volume. Once more after the end, to bring them back. */
	public static boolean isActive() {
		return active || wasActive;
	}

	/** The share of a sound that nobody at this computer hears, 0 to 1. */
	public static float of(SoundInstance sound) {
		if (!isActive() || sound.getSource() == SoundSource.MASTER) {
			return 0.0f;
		}
		float heard = 1.0f - deafness;
		if (!sound.isRelative()) {
			Vec3 place = new Vec3(sound.getX(), sound.getY(), sound.getZ());
			for (DeadAirEntity field : FIELDS) {
				heard *= 1.0f - field.silenceAt(place);
			}
		}
		return 1.0f - heard;
	}

	public static float volume(SoundInstance sound, float volume) {
		float silence = of(sound);
		return silence == 0.0f || volume == 0.0f ? volume : Math.max(volume * (1.0f - silence), INAUDIBLE);
	}
}
