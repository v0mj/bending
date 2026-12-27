package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.entity.FlameFistEntity;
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

/** Draws Flame Fists: a comet of fire for a punch, a burning crescent for a kick. */
public final class FlameFistEffect {
	private static final int TAIL_POINTS = 5;
	private static final int TAIL_PUFFS = 14;
	private static final int CRESCENT_PUFFS = 21;

	private static final Map<FlameFistEntity, List<Vec3>> TAILS = new HashMap<>();

	private FlameFistEffect() {
	}

	public static void reset() {
		TAILS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof FlameFistEntity fist)) {
				continue;
			}
			List<Vec3> tail = TAILS.get(fist);
			if (tail == null) {
				tail = new ArrayList<>();
				TAILS.put(fist, tail);
				// The flash where it leaves the fist or the foot.
				Vec3 way = fist.getDeltaMovement().normalize();
				Flames.ring(fist.position(), way, fist.isKick() ? 1.1f : 0.6f, fist.isKick() ? 14 : 9, fist.isBlue());
			}
			Vec3 middle = middle(fist, 1.0f);
			tail.addFirst(middle);
			if (tail.size() > TAIL_POINTS) {
				tail.removeLast();
			}
			Vec3 way = fist.getDeltaMovement();
			Vec3 side = sideOf(way);
			int loose = fist.isKick() ? 10 : 6;
			for (int i = 0; i < loose; i++) {
				double beside = fist.isKick() ? Flames.spread(2.0) : Flames.spread(0.25);
				Flames.flame(middle.add(side.scale(beside)).add(way.scale(-(i + Flames.chance()) / loose)).add(0.0, Flames.spread(0.2), 0.0),
						way.scale(0.18).add(Flames.spread3(0.05)), (fist.isKick() ? 0.16f : 0.1f) + 0.14f * Flames.chance(), 7 + (int) (6 * Flames.chance()), fist.isBlue());
			}
			if (Flames.chance() < 0.6f) {
				Flames.spark(middle, way.scale(0.35).add(Flames.spread3(0.16)), fist.isBlue());
			}
		}
	}

	public static void onRemoved(FlameFistEntity fist) {
		if (TAILS.remove(fist) != null && Minecraft.getInstance().level != null) {
			Flames.burst(Minecraft.getInstance().level, middle(fist, 1.0f), fist.isKick() ? 44 : 20, fist.isKick() ? 2.0f : 1.15f, fist.isBlue());
		}
	}

	private static Vec3 middle(Entity entity, float partialTick) {
		return entity.getPosition(partialTick).add(0.0, entity.getBbHeight() / 2.0, 0.0);
	}

	private static Vec3 sideOf(Vec3 way) {
		Vec3 side = new Vec3(-way.z, 0.0, way.x);
		return side.lengthSqr() < 1.0e-6 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
	}

	public static void render(WorldRenderContext context) {
		if (TAILS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		TAILS.forEach((fist, tail) -> {
			fire.blue(fist.isBlue()).alpha(1.0f);
			Vec3 center = middle(fist, partialTick);
			int seed = fist.getId() * 71 + (int) ((fist.tickCount + partialTick) * 0.8f) * 13;
			if (fist.isKick()) {
				drawCrescent(fire, center, fist.getDeltaMovement(), seed);
			} else {
				drawComet(fire, center, tail, seed);
			}
		});
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void drawComet(FirePuffs fire, Vec3 center, List<Vec3> tail, int seed) {
		for (int i = 0; i < TAIL_PUFFS; i++) {
			float share = i / (float) TAIL_PUFFS;
			float at = share * (tail.size() - 1);
			int point = (int) at;
			Vec3 newer = point == 0 ? center : tail.get(point);
			Vec3 place = tail.size() < 2 ? center : newer.lerp(tail.get(point + 1), at - point);
			fire.flame(place, 0.36f * (1.0f - 0.75f * share), 1.0f - 0.7f * share, seed + i);
		}
	}

	/** Hot in the middle, thin and red at both tips, which lag behind. */
	private static void drawCrescent(FirePuffs fire, Vec3 center, Vec3 way, int seed) {
		Vec3 ahead = way.normalize();
		Vec3 side = sideOf(way);
		for (int layer = 0; layer < 2; layer++) {
			for (int i = 0; i < CRESCENT_PUFFS; i++) {
				float share = 2.0f * i / (CRESCENT_PUFFS - 1) - 1.0f;
				float angle = share * 1.35f;
				Vec3 place = center.add(side.scale(Math.sin(angle) * 1.25)).add(ahead.scale(Math.cos(angle) * 1.0 - 0.75 - 0.28 * layer));
				float thick = 1.0f - share * share;
				fire.flame(place, (layer == 0 ? 0.3f : 0.36f) * Mth.lerp(thick, 0.35f, 1.0f), (layer == 0 ? 1.0f : 0.62f) - 0.42f * share * share, seed + i + 50 * layer);
			}
		}
	}
}
