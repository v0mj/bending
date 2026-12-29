package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.entity.BoltEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws every bolt that strikes. It takes another way every other tick, branches, and gets thinner until it is gone. */
public final class BoltEffect {
	private static final int LIGHT_TICKS = 5;
	private static final int CRACKLE_TICKS = 5;

	private static final Map<BoltEntity, Bolt> BOLTS = new HashMap<>();

	private BoltEffect() {
	}

	public static void reset() {
		BOLTS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof BoltEntity bolt && !BOLTS.containsKey(bolt) && !bolt.path().isEmpty()) {
				BOLTS.put(bolt, strike(client, bolt));
			}
		}
		BOLTS.entrySet().removeIf(entry -> {
			int age = ++entry.getValue().age;
			boolean over = entry.getKey().isRemoved() || age > BoltEntity.GLOW_TICKS;
			if (over || age == LIGHT_TICKS) {
				GhostLights.remove(entry.getKey());
			}
			return over;
		});
	}

	private static Bolt strike(Minecraft client, BoltEntity entity) {
		Bolt bolt = new Bolt();
		List<Vec3> path = entity.path();
		LivingEntity owner = entity.owner();
		bolt.from = entity.isFromHand() && owner != null ? fingers(owner) : path.getFirst();
		bolt.path = entity.isFromHand() ? path : path.subList(1, path.size());
		float size = entity.size();
		if (size < BoltEntity.CRACKLE) {
			for (int i = 0; i < 5; i++) {
				Flames.electricSpark(bolt.path.getLast(), Flames.spread3(0.35));
			}
			return bolt;
		}
		Flames.electricBurst(bolt.from, 10, 0.5f);
		for (Vec3 place : bolt.path) {
			Flames.electricBurst(place, 16 + Math.round(22 * size), 1.0f + 0.9f * size);
		}
		GhostLights.put(entity, BlockPos.containing(bolt.path.getFirst().add(0.0, 0.6, 0.0)), 15);
		if (size > 0.5f) {
			// The sky lights up, as it does for the game's own lightning.
			client.level.setSkyFlashTime(2);
		}
		return bolt;
	}

	/** The tips of the two fingers that point ahead. */
	private static Vec3 fingers(LivingEntity owner) {
		return Bolts.isOwnView(owner) ? Bolts.inView(owner, 0.24, -0.24, 1.1, 1.0f) : Bolts.inView(owner, 0.1, -0.3, 0.95, 1.0f);
	}

	public static void render(WorldRenderContext context) {
		if (BOLTS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs light = FirePuffs.in(buffers).electric(true);
		BOLTS.forEach((entity, bolt) -> draw(light, entity, bolt, partialTick));
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void draw(FirePuffs light, BoltEntity entity, Bolt bolt, float partialTick) {
		float size = entity.size();
		boolean crackle = size < BoltEntity.CRACKLE;
		float share = Mth.clamp((bolt.age - 1 + partialTick) / (crackle ? CRACKLE_TICKS : BoltEntity.GLOW_TICKS), 0.0f, 1.0f);
		if (share == 1.0f) {
			return;
		}
		double width = (0.03 + 0.09 * size) * (1.0 - share * share) + 0.004;
		int flicker = bolt.age / 2 * 733 + entity.getId() * 11;
		double rough = 0.3 + 0.16 * size;
		Vec3 from = bolt.from;
		for (int leap = 0; leap < bolt.path.size(); leap++) {
			Vec3 to = bolt.path.get(leap);
			int seed = flicker + leap * 57;
			double thin = width * Math.pow(0.86, leap);
			if (crackle || share > 0.7f) {
				Bolts.bolt(light, from, to, seed, thin, rough);
			} else {
				Bolts.forked(light, from, to, seed, thin, rough);
			}
			if (!crackle && share < 0.5f) {
				// A second one that goes a way of its own.
				Bolts.bolt(light, from, to, seed + 3000, thin * 0.45, 0.75);
			}
			from = to;
		}
	}

	private static final class Bolt {
		private List<Vec3> path = List.of();
		private Vec3 from = Vec3.ZERO;
		private int age;
	}
}
