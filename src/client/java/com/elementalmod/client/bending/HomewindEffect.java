package com.elementalmod.client.bending;

import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.HomewindEntity;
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

/** Draws Homewind: a spinning vortex ring of puffs with curved vanes inside and winding trails of small puffs behind it. */
public final class HomewindEffect {
	private static final int VANES = 4;
	private static final int VANE_PUFFS = 5;
	private static final int RIM_PUFFS = 24;
	private static final int TRAIL_TICKS = 9;

	private static final Map<HomewindEntity, List<Vec3>> TRAILS = new HashMap<>();

	private HomewindEffect() {
	}

	public static void reset() {
		TRAILS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof HomewindEntity wheel) {
				List<Vec3> trail = TRAILS.computeIfAbsent(wheel, key -> new ArrayList<>());
				trail.addFirst(wheel.position());
				if (trail.size() > TRAIL_TICKS) {
					trail.removeLast();
				}
				float radius = wheel.radius();
				Vec3 way = wheel.position().subtract(trail.size() > 1 ? trail.get(1) : wheel.position());
				WindFlecks.puff(wheel.position().add(WindFlecks.spread(radius), WindFlecks.spread(0.4), WindFlecks.spread(radius)), way.scale(0.15), 0.12f + 0.1f * radius);
				if (wheel.tickCount % 3 == 0) {
					// The rings it leaves behind.
					WindFlecks.ring(wheel.position(), way.lengthSqr() > 0.01 ? way : new Vec3(0.0, 1.0, 0.0), 1.1f * radius, 10);
				}
			}
		}
	}

	public static void onRemoved(HomewindEntity wheel) {
		TRAILS.remove(wheel);
		if (Minecraft.getInstance().level != null) {
			WindFlecks.burst(Minecraft.getInstance().level, wheel.position(), new Vec3(0.0, 1.0, 0.0), 6, 0.1, 0.7f * wheel.radius());
		}
	}

	public static void render(WorldRenderContext context) {
		if (TRAILS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		TRAILS.forEach((wheel, trail) -> {
			Vec3 center = wheel.getPosition(partialTick);
			float time = (wheel.tickCount + partialTick) / 20.0f;
			WindPuffs wind = WindPuffs.at(buffers, center);
			float opened = Math.min(1.0f, 0.5f + time * 2.5f);
			drawTrail(wind, trail, center, partialTick, wheel.radius() * opened, time, wheel.getId() * 101);
			Vec3 back = wheel.owner() == null ? new Vec3(0.0, 0.0, 1.0) : wheel.owner().getPosition(partialTick).subtract(center);
			drawWheel(wind, center, back, wheel.radius() * opened, time, wheel.getId() * 101);
		});
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	/** The wheel leans back, so that whoever threw it sees its face. The one in the hand is the same, only smaller. */
	static void drawWheel(WindPuffs wind, Vec3 center, Vec3 toThrower, float radius, float time, int seed) {
		float lean = 0.95f + 0.14f * Mth.sin(time * 5.0f);
		Vec3 back = new Vec3(toThrower.x, 0.0, toThrower.z).normalize();
		Vec3 side = new Vec3(-back.z, 0.15 * Mth.sin(time * 3.3f), back.x).normalize();
		Vec3 axis = new Vec3(0.0, Mth.cos(lean), 0.0).add(back.scale(Mth.sin(lean)));
		Vec3 up = axis.cross(side);
		float spin = time * 13.0f;
		wind.mixed().alpha(1.0f).strand(share -> center.add(onWheel(side, up, axis, share * Mth.TWO_PI,
						radius * (1.0f + 0.05f * Mth.sin(share * Mth.TWO_PI * 3.0f + spin)), 0.0f)),
				0.0f, 1.0f, RIM_PUFFS, radius * 0.25f, time * RIM_PUFFS * 1.9f, seed);
		for (int vane = 0; vane < VANES; vane++) {
			float start = vane * Mth.TWO_PI / VANES + spin;
			// Curved, like the paper of a toy pinwheel, and thicker toward the rim.
			for (int i = 0; i < VANE_PUFFS; i++) {
				float share = (i + 0.5f) / VANE_PUFFS;
				(vane % 2 == 0 ? wind.pale() : wind.deep()).alpha(0.85f).puff(center.add(onWheel(side, up, axis, start - 1.5f * share, radius * Mth.lerp(share, 0.06f, 0.85f),
						radius * 0.16f * Mth.sin(share * Mth.PI))), radius * Mth.lerp(share, 0.12f, 0.2f), seed + 700 * vane + i + 90);
			}
		}
		wind.mixed().alpha(1.0f);
	}

	private static Vec3 onWheel(Vec3 side, Vec3 up, Vec3 axis, float angle, float radius, float height) {
		return side.scale(Mth.cos(angle) * radius).add(up.scale(Mth.sin(angle) * radius)).add(axis.scale(height));
	}

	private static void drawTrail(WindPuffs wind, List<Vec3> trail, Vec3 center, float partialTick, float radius, float time, int seed) {
		if (trail.size() < 3) {
			return;
		}
		int last = trail.size() - 1;
		for (int ribbon = 0; ribbon < 3; ribbon++) {
			float phase = ribbon * Mth.TWO_PI / 3.0f;
			wind.alpha(0.9f).strand(share -> {
				float index = Math.min(last, share * last + 1.0f - partialTick);
				Vec3 newer = trail.get(Mth.floor(index));
				Vec3 spine = share * last < partialTick ? center.lerp(trail.get(Math.min(1, last)), share * last * 0.5) : newer.lerp(trail.get(Mth.ceil(index)), index - Mth.floor(index));
				float angle = phase + share * 7.0f - time * 9.0f;
				float out = radius * 0.85f * (1.0f - 0.75f * share);
				return spine.add(Mth.cos(angle) * out, Mth.sin(angle) * out * 0.55, Mth.sin(angle) * out);
			}, 0.0f, 1.0f, 13, radius * 0.13f, time * 14.0f, seed + 9000 + 500 * ribbon);
		}
	}
}
