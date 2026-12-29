package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.SoundRings;
import com.elementalmod.client.render.SoundRings.Tone;
import com.elementalmod.client.render.SoundWaves;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.entity.HumEntity;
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

/** Draws Hum: a ball of deep violet rings that tremble around the player and flare up when something hits them. */
public final class HumEffect {
	private static final int RINGS = 7;
	private static final float RISE_TICKS = 7.0f;
	/** In one's own eyes only the rings below this are drawn, seen from the middle in shares of the radius. */
	private static final double OWN_VIEW_HIGHEST = 0.1;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	private static final Map<HumEntity, State> HUMS = new HashMap<>();

	private HumEffect() {
	}

	public static void reset() {
		HUMS.clear();
	}

	static boolean isHumming(Player player) {
		return HUMS.keySet().stream().anyMatch(hum -> hum.owner() == player && !hum.isEnding() && !hum.isRemoved());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		HUMS.keySet().removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof HumEntity hum) {
				HUMS.computeIfAbsent(hum, one -> new State()).tick(client, hum);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (HUMS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		SoundRings sound = SoundRings.in(buffers);
		HUMS.forEach((hum, state) -> draw(sound, hum, state, partialTick));
		buffers.endBatch(SoundRings.RENDER_TYPE);
	}

	private static void draw(SoundRings sound, HumEntity hum, State state, float partialTick) {
		LivingEntity owner = hum.owner();
		if (owner == null) {
			return;
		}
		boolean ownView = Bolts.isOwnView(owner);
		float ticks = hum.tickCount + partialTick;
		float there = BendingClip.smooth(ticks / RISE_TICKS);
		float ending = hum.isEnding() ? BendingClip.smooth((hum.endTicks() + partialTick) / HumEntity.FADE_TICKS) : 0.0f;
		float hit = Mth.lerp(partialTick, state.oldHit, state.hit);
		double radius = HumEntity.RADIUS * (0.35 + 0.65 * there) * (1.0 + 0.4 * ending);
		Vec3 middle = owner.getPosition(partialTick).add(0.0, HumEntity.MIDDLE, 0.0);
		for (int i = 0; i < RINGS; i++) {
			double high = (i + 0.5) / RINGS * 2.0 - 1.0;
			// The ones below the feet lie in the ground.
			if (high * radius < -HumEntity.MIDDLE || ownView && high > OWN_VIEW_HIGHEST) {
				continue;
			}
			// They swell up and down like the skin of a drum, each a moment after the one below.
			double beat = Mth.sin(ticks * 0.9f - 1.1f * i);
			double wide = Math.sqrt(1.0 - high * high) * radius * (1.0 + 0.025 * beat);
			boolean isBright = i % 3 == 1;
			sound.tone(hit > 0.25f && isBright ? Tone.ROSE : Tone.DEEP);
			sound.alpha(there * (1.0f - ending) * (ownView ? 0.5f : 0.8f) * (float) (0.7 + 0.3 * beat) + 0.25f * hit * (1.0f - ending));
			sound.ring(middle.add(0.0, high * radius, 0.0), UP, wide, (isBright ? 0.04 : 0.024) + 0.03 * hit, 0.035 + 0.02 * beat + 0.12 * hit, ticks * 2.4f + 2.0f * i);
			if (i == RINGS / 2 - 1) {
				sound.bars(middle.add(0.0, high * radius, 0.0), UP, wide, 34, (0.22 + 0.5 * hit) * there, 0.028, ticks, hum.getId(), 0.75);
			}
		}
	}

	private static final class State {
		private int hits;
		private float hit;
		private float oldHit;
		private boolean burst;

		private void tick(Minecraft client, HumEntity hum) {
			oldHit = hit;
			hit = Math.max(0.0f, hit - 0.13f);
			Vec3 feet = hum.position();
			if (hum.hits() > hits) {
				hits = hum.hits();
				hit = 1.0f;
				SoundWaves.ring(feet.add(0.0, HumEntity.MIDDLE, 0.0), UP, HumEntity.RADIUS * 0.8, HumEntity.RADIUS * 1.45, 8, 0.05, 0, Tone.ROSE);
			}
			if (hum.isEnding() && !burst) {
				burst = true;
				if (hum.endsLoud()) {
					SoundWaves.ring(feet.add(0.0, 0.9, 0.0), UP, 1.0, 6.2, 12, 0.1, 32, Tone.DEEP);
					SoundWaves.ring(feet.add(0.0, 0.3, 0.0), UP, 0.8, 5.0, 14, 0.06, 0, Tone.ROSE);
					WindFlecks.burst(client.level, feet.add(0.0, 0.3, 0.0), UP, 26, 0.4, 2.4f);
				}
			}
			if (!hum.isEnding()) {
				// Grit hops on the ground.
				double angle = Mth.TWO_PI * WindFlecks.chance();
				double out = HumEntity.RADIUS * Math.sqrt(WindFlecks.chance());
				WindFlecks.lift(client.level, feet.add(out * Math.cos(angle), 0.08, out * Math.sin(angle)), new Vec3(0.0, 0.1 + 0.08 * WindFlecks.chance(), 0.0));
			}
		}
	}
}
