package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.BallLightningEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Draws Ball Lightning: a white heart in a dark violet shell, with arcs that crawl over it and lick outward. */
public final class BallLightningEffect {
	private static final float RADIUS = 0.42f;
	private static final int SHELL_PUFFS = 26;
	private static final int CRAWLING = 7;
	private static final int LICKING = 5;
	private static final float FORM_TICKS = 6.0f;

	private static final Set<BallLightningEntity> BALLS = new HashSet<>();

	private BallLightningEffect() {
	}

	public static void reset() {
		BALLS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof BallLightningEntity ball) {
				BALLS.add(ball);
				GhostLights.put(ball, ball.blockPosition(), 13);
				if (Flames.chance() < 0.6f) {
					Flames.electricSpark(ball.position().add(Flames.spread3(0.5)), Flames.spread3(0.2));
				}
			}
		}
		BALLS.removeIf(ball -> {
			if (!ball.isRemoved()) {
				return false;
			}
			GhostLights.remove(ball);
			Flames.electricBurst(ball.position(), ball.isBursting() ? 110 : 18, ball.isBursting() ? 3.6f : 0.8f);
			if (ball.isBursting()) {
				client.level.setSkyFlashTime(2);
				GhostLights.put(ball, BlockPos.containing(ball.position()), 15);
				GhostLights.remove(ball);
			}
			return true;
		});
	}

	public static void render(WorldRenderContext context) {
		if (BALLS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs light = FirePuffs.in(buffers).electric(true);
		BALLS.forEach(ball -> draw(light, ball, partialTick));
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void draw(FirePuffs light, BallLightningEntity ball, float partialTick) {
		float ticks = ball.tickCount + partialTick;
		Vec3 middle = ball.getPosition(partialTick);
		int id = ball.getId() * 97;
		int flicker = ball.tickCount / 2 * 131 + id;
		float radius = RADIUS * BendingClip.smooth(ticks / FORM_TICKS) * (1.0f + 0.07f * Mth.sin(ticks * 0.9f));
		light.alpha(0.55f);
		for (int i = 0; i < SHELL_PUFFS; i++) {
			// The shell turns slowly around the heart.
			Vec3 out = WaterBlobs.onBall(i, SHELL_PUFFS).yRot(ticks * 0.09f).xRot(ticks * 0.05f);
			light.puff(middle.add(out.scale(radius * 0.8)), radius * 0.42f, 0.16f + 0.34f * WaterBlobs.random(id + i, 1), id + i);
		}
		light.alpha(1.0f);
		light.flame(middle, radius * 0.72f, 0.8f, ball.tickCount / 2 + id);
		light.puff(middle, radius * 0.45f, 0.99f, ball.tickCount / 3 + id);
		for (int i = 0; i < CRAWLING; i++) {
			Vec3 from = Bolts.jitter(flicker + 20 * i, 1.0).normalize().scale(radius * 1.05);
			Vec3 to = from.add(Bolts.jitter(flicker + 20 * i + 7, 0.8)).normalize().scale(radius * 1.12);
			Bolts.arc(light, middle.add(from), middle.add(to), flicker + 5 * i, 0.016, 0.09);
		}
		for (int i = 0; i < LICKING; i++) {
			int seed = flicker + 900 + 20 * i;
			if (WaterBlobs.random(seed, 4) < 0.6f) {
				Vec3 way = Bolts.jitter(seed, 1.0).normalize();
				Bolts.arc(light, middle.add(way.scale(radius)), middle.add(way.scale(radius * (1.7 + 0.9 * WaterBlobs.random(seed, 5)))), seed, 0.015, 0.14);
			}
		}
	}
}
