package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.WindTunnelEntity;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Draws the Wind Tunnel: rings of puffs that stand in the air, streams that wind through them both ways, and a wide mouth at each end. */
public final class WindTunnelEffect {
	private static final int STRANDS = 8;
	private static final float PUFFS_PER_BLOCK = 3.0f;
	private static final float SAMPLES_PER_BLOCK = 4.0f;
	/** Blocks between the rings. They stand still, so whoever flies through sees how fast they are. */
	private static final float RING_DISTANCE = 2.8f;
	private static final int RING_PUFFS = 38;
	private static final int MOUTH_PUFFS = 56;
	private static final float RADIUS = 1.75f;
	private static final int RIDE_SOUND_TICKS = 14;

	private static final Map<WindTunnelEntity, Shape> TUNNELS = new HashMap<>();
	private static final Set<Player> RIDERS = new HashSet<>();
	/** How much the own view is widened by speed, 0 to 1. */
	private static float rush;

	private WindTunnelEffect() {
	}

	public static void reset() {
		TUNNELS.clear();
		RIDERS.clear();
		rush = 0.0f;
	}

	public static boolean isRiding(Entity entity) {
		return entity instanceof Player player && RIDERS.contains(player);
	}

	/** How much wider the view gets in the tunnel. */
	public static float fieldOfView(Entity entity) {
		return entity == Minecraft.getInstance().player ? 1.0f + 0.2f * rush : 1.0f;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		TUNNELS.clear();
		RIDERS.clear();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof WindTunnelEntity tunnel) {
				TUNNELS.put(tunnel, Shape.of(tunnel));
				stir(client, tunnel);
				client.level.players().stream().filter(player -> tunnel.shareOf(player) >= 0.0).forEach(RIDERS::add);
			}
		}
		boolean riding = isRiding(client.player);
		rush += ((riding ? 1.0f : 0.0f) - rush) * 0.25f;
		if (riding && client.player.tickCount % RIDE_SOUND_TICKS == 0) {
			client.level.playLocalSound(client.player.getX(), client.player.getY(), client.player.getZ(), ModSounds.WIND_TUNNEL_RIDE, SoundSource.PLAYERS, 0.8f, 1.4f, false);
		}
	}

	/** Bits of the ground that the air takes along. */
	private static void stir(Minecraft client, WindTunnelEntity tunnel) {
		if (tunnel.tickCount == 1) {
			WindFlecks.burst(client.level, tunnel.position(), tunnel.along(0.0), 20, 0.25, 2.4f);
		}
		for (int i = 0; i < 3; i++) {
			float share = WindFlecks.chance() * tunnel.head(tunnel.tickCount);
			if (share > tunnel.tail(tunnel.tickCount)) {
				Vec3 out = new Vec3(WindFlecks.spread(2.4), WindFlecks.spread(2.4), WindFlecks.spread(2.4));
				Vec3 drift = tunnel.along(share).scale(0.6).subtract(out.scale(0.04));
				WindFlecks.puff(tunnel.at(share).subtract(out.scale(0.7)), drift.scale(0.8), 0.09f);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (TUNNELS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		TUNNELS.forEach((tunnel, shape) -> {
			if (!tunnel.isRemoved()) {
				draw(WindPuffs.at(buffers, tunnel.at(0.5)), tunnel, shape, tunnel.tickCount + partialTick);
			}
		});
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	private static void draw(WindPuffs wind, WindTunnelEntity tunnel, Shape shape, float age) {
		float length = (float) tunnel.length();
		float head = tunnel.head(age);
		float tail = tunnel.tail(age);
		int seed = tunnel.getId() * 307;
		float moved = age * 0.6f;
		int rings = Math.max(2, Math.round(length / RING_DISTANCE));
		for (int ring = 0; ring <= rings; ring++) {
			float share = ring / (float) rings;
			if (share < tail || share > head) {
				continue;
			}
			boolean mouth = ring == 0 || ring == rings;
			// A wave of wider rings runs through it.
			float wide = radius(share, length) * (1.0f + 0.05f * Mth.sin(ring * 0.9f - age * 0.25f));
			float turn = age * (ring % 2 == 0 ? 0.12f : -0.12f);
			wind.alpha(mouth ? 1.0f : 0.85f);
			ring(wind, shape, share, wide, turn, mouth ? MOUTH_PUFFS : RING_PUFFS, mouth ? 0.34f : 0.23f, seed + 700 * ring);
			if (mouth) {
				ring(wind.alpha(0.7f), shape, share, wide * 1.22f, -turn * 1.4f, MOUTH_PUFFS, 0.2f, seed + 700 * ring + 90000);
			}
		}
		int puffs = Math.max(6, Math.round(length * PUFFS_PER_BLOCK));
		for (int strand = 0; strand < STRANDS; strand++) {
			int number = strand;
			// Every second one flows back, because the tunnel does too.
			int way = strand % 2 == 0 ? 1 : -1;
			wind.alpha(0.9f).strand(share -> shape.around(share, number * Mth.TWO_PI / STRANDS + way * share * length * 0.3f, radius(share, length) * 0.98f),
					tail, head, puffs, way > 0 ? 0.24f : 0.18f, way * moved * puffs / length, seed + 20000 + 1000 * strand);
		}
	}

	private static void ring(WindPuffs wind, Shape shape, float share, float radius, float turn, int puffs, float size, int seed) {
		// Without a seam, or the ring would not count as closed.
		wind.strand(round -> shape.around(share, Mth.frac(round) * Mth.TWO_PI + turn, radius), 0.0f, 1.0f, puffs, size, 0.0f, seed);
	}

	/** Wide at both ends, like the mouth of a horn. */
	private static float radius(float share, float length) {
		return RADIUS + 0.75f * (float) Math.exp(-share * length * 0.6f) + 0.75f * (float) Math.exp((share - 1.0f) * length * 0.6f);
	}

	/** The course of a tunnel, worked out once for all of its puffs: its middle, and two ways out from there. */
	private record Shape(Vec3[] middle, Vec3[] side, Vec3[] up) {
		static Shape of(WindTunnelEntity tunnel) {
			int count = Math.max(2, Math.round((float) tunnel.length() * SAMPLES_PER_BLOCK) + 1);
			Shape shape = new Shape(new Vec3[count], new Vec3[count], new Vec3[count]);
			for (int i = 0; i < count; i++) {
				double share = i / (count - 1.0);
				Vec3 along = tunnel.along(share);
				shape.middle[i] = tunnel.at(share);
				shape.side[i] = along.cross(Math.abs(along.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
				shape.up[i] = shape.side[i].cross(along);
			}
			return shape;
		}

		/** A point on its wall. */
		Vec3 around(float share, float angle, float radius) {
			float place = Mth.clamp(share, 0.0f, 1.0f) * (middle.length - 1);
			int index = Math.min(middle.length - 2, (int) place);
			return middle[index].lerp(middle[index + 1], place - index).add(side[index].scale(Mth.cos(angle) * radius)).add(up[index].scale(Mth.sin(angle) * radius));
		}
	}
}