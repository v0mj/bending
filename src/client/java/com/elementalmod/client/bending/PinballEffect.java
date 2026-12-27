package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.PinballEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws Pinball: a dense little ball of air with a tail that shows its last corners, and a ring where it bounced. */
public final class PinballEffect {
	private static final int SHELL_PUFFS = 26;
	private static final int BAND_PUFFS = 11;
	private static final int TAIL_POINTS = 9;

	private static final Map<PinballEntity, Tail> TAILS = new HashMap<>();

	private PinballEffect() {
	}

	public static void reset() {
		TAILS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof PinballEntity ball) {
				Tail tail = TAILS.computeIfAbsent(ball, key -> new Tail());
				if (tail.bounces != ball.bounces()) {
					tail.bounces = ball.bounces();
					tail.add(ball.lastContact());
					Vec3 mark = ball.lastContact().subtract(ball.lastNormal().scale(ball.radius() * 0.8));
					// Each bounce hits harder, and one can see it.
					float force = 0.8f + 1.1f * ball.size() + 0.1f * Math.min(8, ball.bounces());
					WindFlecks.burst(client.level, mark, ball.lastNormal(), 5 + Math.round(6 * ball.size()), 0.13 + 0.08 * ball.size(), force);
				}
				tail.add(ball.position());
				if (ball.tickCount % 2 == 0) {
					WindFlecks.puff(ball.position().add(WindFlecks.spread(ball.radius()), WindFlecks.spread(ball.radius()), WindFlecks.spread(ball.radius())),
							Vec3.ZERO, 0.05f + 0.09f * ball.radius());
				}
			}
		}
	}

	public static void onRemoved(PinballEntity ball) {
		if (TAILS.remove(ball) != null && Minecraft.getInstance().level != null) {
			WindFlecks.burst(Minecraft.getInstance().level, ball.position(), ball.lastNormal(), 8 + Math.round(8 * ball.size()), 0.16, 1.2f + 1.3f * ball.size());
		}
	}

	public static void render(WorldRenderContext context) {
		if (TAILS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		TAILS.forEach((ball, tail) -> {
			Vec3 center = ball.getPosition(partialTick);
			WindPuffs wind = WindPuffs.at(buffers, center);
			float time = (ball.tickCount + partialTick) / 20.0f;
			drawTail(wind, tail.points, center, ball.radius(), ball.getId() * 101);
			drawBall(wind, center, ball.radius(), time, ball.getId() * 101);
		});
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	/** Pale and packed close, with two darker bands that race around it. The one that grows in the hand is the same. */
	static void drawBall(WindPuffs wind, Vec3 center, float radius, float time, int seed) {
		wind.pale().alpha(1.0f);
		for (int i = 0; i < SHELL_PUFFS; i++) {
			wind.puff(center.add(WaterBlobs.onBall(i, SHELL_PUFFS).yRot(time * 9.0f).scale(radius * 0.58)), radius * 0.5f, seed + i);
		}
		wind.deep();
		for (int band = 0; band < 2; band++) {
			float lean = band == 0 ? 0.5f : -0.9f;
			for (int i = 0; i < BAND_PUFFS; i++) {
				float share = i / (float) BAND_PUFFS;
				float angle = share * 4.4f + time * 17.0f + band * 2.6f;
				Vec3 out = new Vec3(Mth.cos(angle), 0.0, Mth.sin(angle)).xRot(lean).yRot(band * 1.9f);
				wind.puff(center.add(out.scale(radius * 1.02)), radius * Mth.lerp(share, 0.12f, 0.25f), seed + 300 + 40 * band + i);
			}
		}
		wind.mixed();
	}

	private static void drawTail(WindPuffs wind, List<Vec3> points, Vec3 center, float radius, int seed) {
		int parts = (points.size() - 1) * 3;
		for (int i = 1; i < parts; i++) {
			float share = i / (float) parts;
			Vec3 newer = i < 3 ? center : points.get(i / 3);
			Vec3 place = newer.lerp(points.get(i / 3 + 1), i % 3 / 3.0);
			wind.alpha(0.95f - 0.6f * share).puff(place, radius * 0.72f * (1.0f - 0.85f * share), seed + 900 + i);
		}
		wind.alpha(1.0f);
	}

	private static final class Tail {
		/** The newest first. */
		private final List<Vec3> points = new ArrayList<>();
		private int bounces;

		private void add(Vec3 point) {
			points.addFirst(point);
			if (points.size() > TAIL_POINTS) {
				points.removeLast();
			}
		}
	}
}
