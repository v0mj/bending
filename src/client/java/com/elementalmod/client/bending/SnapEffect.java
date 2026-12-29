package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.SoundRings;
import com.elementalmod.client.render.SoundRings.Tone;
import com.elementalmod.client.render.SoundWaves;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.entity.SnapEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws Snap: rings that are drawn in with the breath, a tight ring that shoots ahead, or the funnel of rings of a shout. */
public final class SnapEffect {
	private static final int INHALED = 4;
	/** Further back than this no ring follows the front. */
	private static final int SHOUT_RINGS = 7;
	private static final double SHOUT_GAP = 1.25;
	/** Closer than this to one's own eyes nothing is drawn. */
	private static final double OWN_VIEW_GAP = 1.6;

	private static final Map<SnapEntity, State> SNAPS = new HashMap<>();

	private SnapEffect() {
	}

	public static void reset() {
		SNAPS.clear();
	}

	/** Whether a player draws breath for a shout. */
	static boolean isInhaling(Player player) {
		return SNAPS.keySet().stream().anyMatch(snap -> snap.owner() == player && !snap.isFlying() && !snap.isRemoved() && snap.isShout());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		SNAPS.keySet().removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof SnapEntity snap) {
				SNAPS.computeIfAbsent(snap, one -> new State()).tick(client, snap);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (SNAPS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		SoundRings sound = SoundRings.in(buffers);
		for (SnapEntity snap : SNAPS.keySet()) {
			LivingEntity owner = snap.owner();
			if (owner == null) {
				continue;
			}
			boolean ownView = Bolts.isOwnView(owner);
			if (!snap.isFlying()) {
				if (snap.isShout()) {
					inhale(sound, snap, owner, ownView, partialTick);
				}
			} else if (snap.isShout()) {
				shout(sound, snap, ownView, partialTick);
			} else {
				snap(sound, snap, ownView, partialTick);
			}
		}
		buffers.endBatch(SoundRings.RENDER_TYPE);
	}

	/** Rings that close around the mouth, one after another, faster and faster. */
	private static void inhale(SoundRings sound, SnapEntity snap, LivingEntity owner, boolean ownView, float partialTick) {
		float size = snap.size();
		Vec3 look = owner.getViewVector(partialTick);
		Vec3 mouth = ownView ? owner.getEyePosition(partialTick).add(look.scale(1.5)) : owner.getEyePosition(partialTick).subtract(0.0, 0.14, 0.0).add(look.scale(0.3));
		float ticks = snap.tickCount + partialTick;
		for (int i = 0; i < INHALED; i++) {
			float share = (ticks * (0.05f + 0.05f * size) + i / (float) INHALED) % 1.0f;
			float left = 1.0f - share;
			sound.tone(i % 2 == 0 ? Tone.ROSE : Tone.DEEP).alpha((ownView ? 0.5f : 0.9f) * Mth.sin(Mth.PI * share));
			sound.ring(mouth.add(look.scale((ownView ? 0.3 : 1.1) * left * (0.4 + size))), look, 0.07 + (0.3 + 0.75 * size) * left, 0.02 + 0.012 * size, 0.05 * size, ticks * 0.9f + i);
		}
	}

	private static void snap(SoundRings sound, SnapEntity snap, boolean ownView, float partialTick) {
		double front = (snap.flownTicks() + partialTick) * snap.speed();
		Vec3 way = snap.way();
		float ticks = snap.tickCount + partialTick;
		for (int i = 0; i < 4; i++) {
			double along = front - 0.7 * i;
			if (along < (ownView ? OWN_VIEW_GAP : 0.5) || along > snap.length()) {
				continue;
			}
			Vec3 place = snap.start().add(way.scale(along));
			sound.tone(Tone.ROSE).alpha(1.0f - 0.24f * i);
			sound.ring(place, way, 0.32 - 0.05 * i, 0.045 - 0.009 * i, 0.035, ticks * 1.5f - i);
			if (i == 0) {
				sound.bars(place, way, 0.36, 10, 0.26, 0.03, ticks, snap.getId(), -0.35);
			}
		}
	}

	private static void shout(SoundRings sound, SnapEntity snap, boolean ownView, float partialTick) {
		float size = snap.size();
		double front = (snap.flownTicks() + partialTick) * snap.speed();
		Vec3 way = snap.way();
		float ticks = snap.tickCount + partialTick;
		int rings = 3 + Math.round((SHOUT_RINGS - 3) * size);
		for (int i = 0; i < rings; i++) {
			double along = front - SHOUT_GAP * i;
			if (along < (ownView ? OWN_VIEW_GAP : 0.4) || along > snap.length()) {
				continue;
			}
			// It runs out toward its end.
			float near = 1.0f - (float) BendingClip.smooth((float) (along / snap.length() - 0.55) / 0.45f) * 0.8f;
			double radius = 0.25 + SnapEntity.SPREAD * along;
			Vec3 place = snap.start().add(way.scale(along));
			sound.tone(i % 2 == 0 ? Tone.ROSE : Tone.DEEP).alpha(near * (1.0f - i / (rings + 1.0f)));
			sound.ring(place, way, radius, (0.05 + 0.035 * size) * (1.0 - 0.08 * i), 0.05 * radius, ticks * 1.6f - 2.0f * i);
			if (i == 0) {
				sound.bars(place, way, radius, 18 + (int) (14 * size), (0.35 + 0.5 * size) * near, 0.05, ticks, snap.getId(), -0.4);
			}
		}
	}

	private static final class State {
		private boolean begun;
		private boolean ended;

		private void tick(Minecraft client, SnapEntity snap) {
			if (!snap.isFlying()) {
				return;
			}
			double front = snap.flownTicks() * snap.speed();
			Vec3 way = snap.way();
			LivingEntity owner = snap.owner();
			if (!begun) {
				begun = true;
				boolean ownView = owner != null && Bolts.isOwnView(owner);
				if (!snap.isShout() && owner != null && snap.start().distanceTo(owner.getEyePosition()) < 1.5) {
					// Where the fingers are.
					SoundWaves.crack(ownView ? Bolts.inView(owner, 0.42, -0.2, 1.1, 1.0f) : Bolts.beside(owner, 0.25, 1.4, 0.85, 1.0f), 0.13, Tone.GOLD);
				}
			}
			if (snap.isShout() && front < snap.length()) {
				// The ground shakes below it.
				for (int i = 0; i < 3 + 5 * snap.size(); i++) {
					double wide = SnapEntity.SPREAD * front;
					Vec3 place = snap.start().add(way.scale(front)).add(WindFlecks.spread(wide), -1.2, WindFlecks.spread(wide));
					WindFlecks.lift(client.level, place, way.scale(0.18).add(WindFlecks.spread(0.08), 0.14 + 0.1 * WindFlecks.chance(), WindFlecks.spread(0.08)));
				}
			}
			if (!ended && front >= snap.length()) {
				ended = true;
				Vec3 end = snap.start().add(way.scale(snap.length()));
				if (!snap.isShout()) {
					SoundWaves.crack(end, 0.42, Tone.ROSE);
					SoundWaves.ring(end, way, 0.2, 1.25, 8, 0.05, 12, Tone.ROSE);
					SoundWaves.ring(end, way, 0.1, 0.75, 9, 0.03, 0, Tone.DEEP);
				}
			}
		}
	}
}
