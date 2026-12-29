package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.SoundRings;
import com.elementalmod.client.render.SoundRings.Tone;
import com.elementalmod.client.render.SoundWaves;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.entity.EarwormEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws Earworm: the lines of a sheet of music that circle a head, with the notes of the tune on them. */
public final class EarwormEffect {
	private static final int LINES = 4;
	private static final double LINE_GAP = 0.11;
	private static final int NOTES = 7;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	private static final Map<EarwormEntity, State> TUNES = new HashMap<>();

	private EarwormEffect() {
	}

	public static void reset() {
		TUNES.clear();
	}

	/** 1 on each note, and then it falls to 0. */
	static float beat(float ticks) {
		float since = ((ticks - 1.0f) % EarwormEntity.BEAT_TICKS + EarwormEntity.BEAT_TICKS) % EarwormEntity.BEAT_TICKS;
		float left = 1.0f - since / EarwormEntity.BEAT_TICKS;
		return left * left;
	}

	/** Which side a body sways to, from -1 to 1. */
	static float sway(float ticks) {
		return Mth.sin(Mth.PI * (ticks - 1.0f) / EarwormEntity.BEAT_TICKS);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		TUNES.keySet().removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof EarwormEntity tune) {
				TUNES.computeIfAbsent(tune, one -> new State()).tick(tune);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (TUNES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		SoundRings sound = SoundRings.in(buffers);
		for (EarwormEntity tune : TUNES.keySet()) {
			LivingEntity target = tune.target();
			if (target != null && !tune.hasBurst()) {
				draw(sound, tune, target, partialTick);
			}
		}
		buffers.endBatch(SoundRings.RENDER_TYPE);
	}

	private static void draw(SoundRings sound, EarwormEntity tune, LivingEntity target, float partialTick) {
		float ticks = tune.tickCount + partialTick;
		float there = BendingClip.smooth(ticks / 9.0f);
		float played = tune.played(partialTick);
		float beat = beat(ticks);
		boolean ownView = Bolts.isOwnView(target);
		// The head goes from side to side with the body.
		Vec3 side = Vec3.directionFromRotation(0.0f, target.yBodyRot + 90.0f);
		Vec3 head = target.getEyePosition(partialTick).add(side.scale(0.14 * sway(ticks) * target.getBbHeight() / 1.9)).add(0.0, ownView ? 0.25 : 0.04, 0.0);
		double radius = (ownView ? 1.35 : Math.max(0.62, target.getBbWidth() * 0.95)) * (1.6 - 0.6 * there) * (1.0 + 0.07 * beat - 0.16 * played);
		// The sheet lies askew and turns.
		Vec3 axis = new Vec3(0.22 * Mth.sin(ticks * 0.05f), 1.0, 0.22 * Mth.cos(ticks * 0.05f)).normalize();
		Vec3[] across = SoundRings.across(axis);
		sound.tone(Tone.ROSE).alpha((ownView ? 0.5f : 0.8f) * there);
		for (int i = 0; i < LINES; i++) {
			sound.ring(head.add(axis.scale((i - (LINES - 1) / 2.0) * LINE_GAP)), axis, radius, 0.011 + 0.008 * beat, 0.012 + 0.035 * beat, ticks * 0.8f);
		}
		sound.alpha(there);
		for (int i = 0; i < NOTES; i++) {
			double angle = Mth.TWO_PI * i / NOTES + ticks * (0.09 + 0.08 * played);
			int line = (int) (WaterBlobs.random(tune.getId() + i, 4) * LINES);
			double high = (line - (LINES - 1) / 2.0) * LINE_GAP + 0.07 + 0.05 * beat * (i % 2);
			sound.tone(i % 3 == 0 ? Tone.ROSE : Tone.GOLD);
			sound.note(head.add(across[0].scale(radius * Math.cos(angle))).add(across[1].scale(radius * Math.sin(angle))).add(axis.scale(high)), 0.17 + 0.05 * beat, i);
		}
	}

	private static final class State {
		private boolean begun;
		private boolean burst;

		private void tick(EarwormEntity tune) {
			LivingEntity target = tune.target();
			if (target == null) {
				return;
			}
			Vec3 head = target.getEyePosition();
			LivingEntity owner = tune.owner();
			if (!begun) {
				begun = true;
				if (owner != null && tune.tickCount < 5) {
					// The tune flies over from the hand.
					Vec3 hand = Bolts.isOwnView(owner) ? Bolts.inView(owner, 0.35, -0.25, 0.9, 1.0f) : Bolts.beside(owner, 0.25, 1.45, 0.75, 1.0f);
					Vec3 way = head.subtract(hand);
					for (int i = 0; i < 12; i++) {
						Vec3 place = hand.add(way.scale(0.08 * i)).add(WindFlecks.spread(0.12), 0.25 * Mth.sin(i * 0.9f), WindFlecks.spread(0.12));
						SoundWaves.note(place, way.scale(0.012), 0.17, 9 + i, i % 3 == 0 ? Tone.ROSE : Tone.GOLD);
					}
				}
			}
			if (!tune.hasBurst() && tune.tickCount % EarwormEntity.BEAT_TICKS == 1 && !Bolts.isOwnView(target)) {
				SoundWaves.note(head.add(WindFlecks.spread(0.3), 0.35, WindFlecks.spread(0.3)), new Vec3(WindFlecks.spread(0.03), 0.07, WindFlecks.spread(0.03)), 0.15, 18, Tone.GOLD);
			}
			if (tune.hasBurst() && !burst) {
				burst = true;
				SoundWaves.crack(head, 0.8, Tone.GOLD);
				SoundWaves.ring(head, UP, 0.4, 2.6, 10, 0.07, 22, Tone.GOLD);
				SoundWaves.ring(head, new Vec3(0.6, 1.0, 0.2), 0.3, 1.9, 12, 0.045, 0, Tone.ROSE);
				for (int i = 0; i < 16; i++) {
					Vec3 way = WaterBlobs.onBall(i, 16);
					SoundWaves.note(head.add(way.scale(0.3)), way.scale(0.2 + 0.1 * WindFlecks.chance()), 0.2, 16 + (int) (10 * WindFlecks.chance()), i % 3 == 0 ? Tone.ROSE : Tone.GOLD);
				}
			}
		}
	}
}
