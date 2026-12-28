package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.LightningEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws Lightning out of straight, jagged bars. While it gathers, small arcs jump between the turning hands.
 * The bolt takes another way every other tick, branches, and gets thinner until it is gone.
 */
public final class LightningEffect {
	/** Ticks of one turn of the arms, the length of lightning_stance. */
	private static final float TURN_TICKS = 18.0f;
	private static final double SEGMENT = 0.8;
	private static final int FLASH_TICKS = 5;

	private static final Map<LightningEntity, Bolt> BOLTS = new HashMap<>();

	private LightningEffect() {
	}

	public static void reset() {
		BOLTS.clear();
	}

	/** Whether a player turns the arms to gather lightning. */
	public static boolean isGathering(Player player) {
		LightningEntity bolt = LightningEntity.of(player);
		return bolt != null && bolt.isHeld();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LightningEntity lightning) || lightning.owner() == null) {
				continue;
			}
			Bolt bolt = BOLTS.computeIfAbsent(lightning, key -> new Bolt());
			LivingEntity owner = lightning.owner();
			if (bolt.path.isEmpty()) {
				for (int hand = 0; hand < 2; hand++) {
					Vec3 place = hand(owner, hand, 1.0f);
					if (Flames.chance() < 0.3f + 0.5f * lightning.size()) {
						Flames.spark(place, Flames.spread3(0.22), lightning.isBlue());
					}
				}
				bolt.path = lightning.path();
				if (!bolt.path.isEmpty()) {
					bolt.start = lightning.tickCount;
					strike(client, lightning, bolt);
				}
			} else if (lightning.tickCount == bolt.start + FLASH_TICKS) {
				GhostLights.remove(lightning);
			}
		}
	}

	private static void strike(Minecraft client, LightningEntity lightning, Bolt bolt) {
		float size = lightning.size();
		bolt.from = muzzle(lightning.owner(), 1.0f);
		Flames.burst(client.level, bolt.from, 10, 0.5f, lightning.isBlue());
		for (Vec3 place : bolt.path) {
			Flames.burst(client.level, place, 20 + Math.round(24 * size), 1.1f + 0.8f * size, lightning.isBlue());
			for (int i = 0; i < 14; i++) {
				Flames.spark(place, Flames.spread3(0.8 + 0.4 * size), lightning.isBlue());
			}
		}
		GhostLights.put(lightning, BlockPos.containing(bolt.path.getFirst().add(0.0, 0.6, 0.0)), 15);
		if (size > 0.4f) {
			// The sky lights up, as it does for the game's own lightning.
			client.level.setSkyFlashTime(2);
		}
	}

	public static void onRemoved(LightningEntity lightning) {
		GhostLights.remove(lightning);
		BOLTS.remove(lightning);
	}

	private static Vec3 beside(LivingEntity owner, float yaw, double right, double up, double ahead, float partialTick) {
		Vec3 front = Vec3.directionFromRotation(0.0f, yaw);
		return owner.getPosition(partialTick).add(front.scale(ahead)).add(new Vec3(-front.z, 0.0, front.x).scale(right)).add(0.0, up, 0.0);
	}

	private static boolean isOwnView(LivingEntity owner) {
		Minecraft client = Minecraft.getInstance();
		return owner == client.player && !client.gameRenderer.getMainCamera().isDetached() && client.getCameraEntity() == owner;
	}

	/** Where a hand is on its circle. The same numbers are in lightning_stance. */
	private static Vec3 hand(LivingEntity owner, int hand, float partialTick) {
		double angle = Mth.TWO_PI * (owner.tickCount + partialTick) / TURN_TICKS + hand * Math.PI;
		double side = hand == 0 ? 1.0 : -1.0;
		if (isOwnView(owner)) {
			Vec3 look = owner.getViewVector(partialTick);
			Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = right.cross(look);
			return owner.getEyePosition(partialTick).add(look.scale(1.15)).add(right.scale(0.55 * side + 0.32 * Math.cos(angle))).add(up.scale(-0.42 + 0.32 * Math.sin(angle)));
		}
		return beside(owner, Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot), (5.5 * side + 4.5 * Math.cos(angle)) / 17.0, (20.5 + 4.5 * Math.sin(angle)) / 17.0, 0.5, partialTick);
	}

	/** The tips of the two fingers. */
	private static Vec3 muzzle(LivingEntity owner, float partialTick) {
		Vec3 look = owner.getViewVector(partialTick);
		Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
		return owner.getEyePosition(partialTick).add(look.scale(isOwnView(owner) ? 1.1 : 0.85)).add(right.scale(0.24)).add(0.0, -0.24, 0.0);
	}

	public static void render(WorldRenderContext context) {
		if (BOLTS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		BOLTS.forEach((lightning, bolt) -> {
			if (lightning.owner() == null) {
				return;
			}
			fire.blue(lightning.isBlue()).alpha(1.0f);
			if (bolt.path.isEmpty()) {
				gather(fire, lightning, partialTick);
			} else {
				draw(fire, lightning, bolt, partialTick);
			}
		});
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void gather(FirePuffs fire, LightningEntity lightning, float partialTick) {
		LivingEntity owner = lightning.owner();
		float size = lightning.size();
		int flicker = lightning.tickCount / 2 * 101 + lightning.getId();
		double width = 0.018 + 0.018 * size;
		for (int hand = 0; hand < 2; hand++) {
			Vec3 place = hand(owner, hand, partialTick);
			fire.flame(place, 0.09f + 0.09f * size, 0.95f, lightning.tickCount / 2 * 7 + hand);
			// The way the hand has come glows on.
			Vec3 last = place;
			int trail = 5 + Math.round(8 * size);
			for (int i = 1; i <= trail; i++) {
				Vec3 behind = hand(owner, hand, partialTick - 0.8f * i).add(jitter(flicker + hand * 50 + i, 0.05 + 0.05 * size));
				float share = i / (float) trail;
				fire.streak(last, behind, width * 1.3 * (1.0 - share), 0.97f - 0.45f * share);
				last = behind;
			}
			if (WaterBlobs.random(flicker, 40 + hand) < 0.45f + 0.5f * size) {
				arc(fire, place, hand(owner, 1 - hand, partialTick), flicker + hand * 9, width, 0.16 + 0.1 * size);
			}
		}
		if (size > 0.25f) {
			// Then it also crawls over the body.
			float yaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot);
			for (int i = 0; i < 1 + Math.round(3 * size) && !isOwnView(owner); i++) {
				double angle = Mth.TWO_PI * WaterBlobs.random(flicker + i, 3);
				double high = 0.2 + 1.5 * WaterBlobs.random(flicker + i, 4);
				Vec3 from = beside(owner, yaw, 0.42 * Math.cos(angle), high, 0.42 * Math.sin(angle), partialTick);
				Vec3 to = beside(owner, yaw, 0.55 * Math.cos(angle + 1.1), high + 0.7 * (WaterBlobs.random(flicker + i, 5) - 0.5), 0.55 * Math.sin(angle + 1.1), partialTick);
				arc(fire, from, to, flicker + 70 + i, width, 0.2);
			}
		}
	}

	private static Vec3 jitter(int seed, double wide) {
		return new Vec3(WaterBlobs.random(seed, 11) - 0.5, WaterBlobs.random(seed, 12) - 0.5, WaterBlobs.random(seed, 13) - 0.5).scale(2.0 * wide);
	}

	private static void draw(FirePuffs fire, LightningEntity lightning, Bolt bolt, float partialTick) {
		float share = Mth.clamp((lightning.tickCount + partialTick - bolt.start) / LightningEntity.GLOW_TICKS, 0.0f, 1.0f);
		float size = lightning.size();
		double width = (0.055 + 0.065 * size) * (1.0 - share * share) + 0.004;
		int flicker = lightning.tickCount / 2 * 733 + lightning.getId() * 11;
		Vec3 from = bolt.from;
		List<Vec3> path = bolt.path;
		for (int leap = 0; leap < path.size(); leap++) {
			Vec3 to = path.get(leap);
			double thin = width * Math.pow(0.86, leap);
			bolt(fire, from, to, flicker + leap * 57, thin, 0.34 + 0.12 * size);
			if (share < 0.5f) {
				// A second one that goes a way of its own.
				bolt(fire, from, to, flicker + leap * 57 + 3000, thin * 0.45, 0.75);
			}
			int branches = 1 + (int) (from.distanceTo(to) / 5.0);
			for (int i = 0; i < branches && share < 0.7f; i++) {
				int seed = flicker + leap * 57 + 600 + i;
				Vec3 root = point(from, to, flicker + leap * 57, 0.34 + 0.12 * size, 0.2 + 0.65 * WaterBlobs.random(seed, 1));
				Vec3 way = to.subtract(from).normalize().scale(0.8).add(jitter(seed, 1.2)).scale(0.9 + 1.1 * WaterBlobs.random(seed, 2));
				bolt(fire, root, root.add(way), seed * 3, thin * 0.45, 0.2);
			}
			from = to;
		}
	}

	/** Where a bolt is after this share of its way. */
	private static Vec3 point(Vec3 from, Vec3 to, int seed, double rough, double share) {
		int count = segments(from, to);
		int index = Mth.clamp((int) Math.round(share * count), 0, count);
		return corner(from, to, seed, rough, index, count);
	}

	private static int segments(Vec3 from, Vec3 to) {
		return Mth.clamp((int) Math.round(from.distanceTo(to) / SEGMENT), 3, 46);
	}

	/** Close to the hand it stays straight, or it would seem to start beside the fingers. */
	private static Vec3 corner(Vec3 from, Vec3 to, int seed, double rough, int index, int count) {
		Vec3 straight = from.lerp(to, index / (double) count);
		return index == 0 || index == count ? straight : straight.add(jitter(seed + index * 7, rough * Math.min(1.0, 0.3 * index)));
	}

	/** A glow, a bright bar and a white core, all along the same corners. */
	private static void bolt(FirePuffs fire, Vec3 from, Vec3 to, int seed, double width, double rough) {
		int count = segments(from, to);
		for (int layer = 0; layer < 3; layer++) {
			Vec3 last = from;
			fire.alpha(layer == 0 ? 0.3f : 1.0f);
			double thick = width * (layer == 0 ? 2.9 : layer == 1 ? 1.25 : 0.55);
			for (int i = 1; i <= count; i++) {
				Vec3 next = corner(from, to, seed, rough, i, count);
				// A little longer on both ends, so the corners close.
				Vec3 over = next.subtract(last).normalize().scale(thick * 0.5);
				fire.streak(last.subtract(over), next.add(over), thick, layer == 0 ? 0.6f : layer == 1 ? 0.8f : 0.99f);
				last = next;
			}
		}
		fire.alpha(1.0f);
	}

	private static void arc(FirePuffs fire, Vec3 from, Vec3 to, int seed, double width, double rough) {
		int count = 5;
		Vec3 last = from;
		for (int i = 1; i <= count; i++) {
			Vec3 next = corner(from, to, seed, rough, i, count);
			fire.streak(last, next, width * 1.5, 0.78f);
			fire.streak(last, next, width * 0.7, 0.99f);
			last = next;
		}
	}

	private static final class Bolt {
		private List<Vec3> path = List.of();
		private Vec3 from = Vec3.ZERO;
		private int start;
	}
}
