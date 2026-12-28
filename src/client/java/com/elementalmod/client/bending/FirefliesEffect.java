package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.FirefliesEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws Fireflies: glowing sparks that each float their own way around the owner, with a short tail, and light up the place. */
public final class FirefliesEffect {
	private static final int LIGHT = 14;
	private static final int TAIL = 6;
	/** Ticks between two pieces of a tail. */
	private static final float TAIL_STEP = 0.75f;

	/** Which ones of a swarm were left in the tick before. */
	private static final Map<FirefliesEntity, boolean[]> SWARMS = new HashMap<>();

	private FirefliesEffect() {
	}

	public static void reset() {
		SWARMS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof FirefliesEntity swarm) || swarm.owner() == null) {
				continue;
			}
			boolean[] before = SWARMS.computeIfAbsent(swarm, key -> new boolean[FirefliesEntity.COUNT]);
			for (int one = 0; one < FirefliesEntity.COUNT; one++) {
				boolean left = swarm.isLeft(one);
				if (before[one] && !left) {
					LivingEntity target = swarm.target();
					Vec3 place = target == null ? place(swarm, one, 0.0f) : target.getBoundingBox().getCenter().add(aside(one).scale(0.4 * target.getBbHeight()));
					Flames.burst(client.level, place, 12, 0.95f, swarm.isBlue());
				} else if (left && Flames.chance() < (swarm.dived(one, 0.0f) >= 0.0f ? 0.9f : 0.025f)) {
					Flames.spark(place(swarm, one, 0.0f), Flames.spread3(0.05), swarm.isBlue());
				}
				before[one] = left;
			}
			if (swarm.tickCount % 2 == 0) {
				GhostLights.put(swarm, BlockPos.containing(swarm.owner().getEyePosition()), LIGHT);
			}
		}
	}

	public static void onRemoved(FirefliesEntity swarm) {
		GhostLights.remove(swarm);
		boolean[] before = SWARMS.remove(swarm);
		for (int one = 0; before != null && one < before.length && swarm.owner() != null; one++) {
			if (before[one] && swarm.isLeft(one)) {
				Flames.smoke(place(swarm, one, 0.0f), new Vec3(0.0, 0.03, 0.0), 0.1f);
			}
		}
	}

	/** To which side one is off the middle of whoever they dive at. */
	private static Vec3 aside(int one) {
		return WaterBlobs.onBall(one, FirefliesEntity.COUNT);
	}

	/** Where one is, this many ticks from the last one. */
	private static Vec3 place(FirefliesEntity swarm, int one, float ticks) {
		LivingEntity owner = swarm.owner();
		float time = swarm.tickCount + ticks;
		float seed = WaterBlobs.random(one, 21);
		float own = WaterBlobs.random(one, 22);
		// They come out of the hands one after another and spread.
		float spread = BendingClip.smooth((time - one * 0.7f) / 14.0f);
		double angle = one * 2.399963 + time * (0.022 + 0.03 * seed) * (one % 3 == 0 ? -1.0 : 1.0);
		double far = (1.45 + 0.8 * own + 0.3 * Math.sin(time * 0.071 + one * 1.7)) * (0.35 + 0.65 * spread);
		double high = 0.55 + 1.75 * seed + 0.26 * Math.sin(time * 0.093 + one * 2.9) + 0.1 * Math.sin(time * 0.31 + one);
		Vec3 floats = owner.getPosition(Mth.clamp(ticks, 0.0f, 1.0f)).add(Math.cos(angle) * far, Mth.lerp(spread, 1.1, high), Math.sin(angle) * far);
		float dived = swarm.dived(one, ticks);
		LivingEntity target = swarm.target();
		if (dived < 0.0f || target == null) {
			return floats;
		}
		Vec3 aim = target.getPosition(Mth.clamp(ticks, 0.0f, 1.0f)).add(0.0, target.getBbHeight() * 0.5, 0.0).add(aside(one).scale(0.3 * target.getBbHeight()));
		// Each one comes in its own bow, and faster and faster.
		Vec3 way = aim.subtract(floats);
		Vec3 out = way.cross(aside(one * 5 % FirefliesEntity.COUNT)).normalize();
		float share = dived * dived * (1.6f - 0.6f * dived);
		return floats.add(way.scale(share)).add(out.scale(Math.sin(dived * Math.PI) * (0.5 + 0.13 * way.length())));
	}

	public static void render(WorldRenderContext context) {
		if (SWARMS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		for (FirefliesEntity swarm : SWARMS.keySet()) {
			if (swarm.owner() == null || swarm.isRemoved()) {
				continue;
			}
			fire.blue(swarm.isBlue());
			for (int one = 0; one < FirefliesEntity.COUNT; one++) {
				if (!swarm.isLeft(one)) {
					continue;
				}
				boolean dives = swarm.dived(one, partialTick) >= 0.0f;
				float glow = dives ? 1.0f : 0.72f + 0.28f * Mth.sin((swarm.tickCount + partialTick) * 0.19f + one * 2.3f);
				Vec3 place = place(swarm, one, partialTick);
				fire.alpha(0.24f * glow).puff(place, 0.2f + 0.05f * glow, 0.62f, one * 7);
				fire.alpha(1.0f);
				Vec3 last = place;
				for (int i = 1; i <= TAIL; i++) {
					Vec3 behind = place(swarm, one, partialTick - i * (dives ? 0.5f : TAIL_STEP * 1.6f));
					float share = i / (float) TAIL;
					fire.streak(last, behind, 0.045 * (1.0 - share), 0.85f - 0.5f * share);
					last = behind;
				}
				fire.flame(place, (dives ? 0.13f : 0.085f) * (0.8f + 0.3f * glow), 0.72f + 0.2f * glow, one * 13 + 5);
				fire.spark(place.lerp(context.camera().getPosition(), 0.03), 0.034f, 0.99f);
			}
		}
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}
}
