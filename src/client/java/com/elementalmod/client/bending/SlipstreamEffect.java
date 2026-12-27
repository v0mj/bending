package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.SlipstreamEntity;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Draws the river of air: rings of puffs that travel along it, trails that wind around it, and an open mouth. */
public final class SlipstreamEffect {
	private static final int STRANDS = 4;
	private static final float PUFFS_PER_BLOCK = 2.4f;
	/** Blocks between the rings that travel along the stream. */
	private static final float RING_DISTANCE = 3.6f;
	private static final int RING_PUFFS = 20;
	private static final float RADIUS = 1.3f;
	private static final int RIDE_SOUND_TICKS = 14;

	private static final Set<SlipstreamEntity> STREAMS = new HashSet<>();
	private static final Set<Player> RIDERS = new HashSet<>();
	/** How much the own view is widened by speed, 0 to 1. */
	private static float rush;

	private SlipstreamEffect() {
	}

	public static void reset() {
		STREAMS.clear();
		RIDERS.clear();
		rush = 0.0f;
	}

	public static boolean isRiding(Entity entity) {
		return entity instanceof Player player && RIDERS.contains(player);
	}

	/** How much wider the view gets in the stream. */
	public static float fieldOfView(Entity entity) {
		return entity == Minecraft.getInstance().player ? 1.0f + 0.2f * rush : 1.0f;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		STREAMS.clear();
		RIDERS.clear();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof SlipstreamEntity stream) {
				STREAMS.add(stream);
				stir(client, stream);
				client.level.players().stream().filter(player -> stream.shareOf(player) >= 0.0).forEach(RIDERS::add);
			}
		}
		boolean riding = isRiding(client.player);
		rush += ((riding ? 1.0f : 0.0f) - rush) * 0.25f;
		if (riding && client.player.tickCount % RIDE_SOUND_TICKS == 0) {
			client.level.playLocalSound(client.player.getX(), client.player.getY(), client.player.getZ(), ModSounds.SLIPSTREAM_RIDE, SoundSource.PLAYERS, 0.8f, 1.4f, false);
		}
	}

	/** Bits of the ground that the air takes along. */
	private static void stir(Minecraft client, SlipstreamEntity stream) {
		if (stream.tickCount == 1) {
			WindFlecks.burst(client.level, stream.position(), stream.along(0.0), 20, 0.25, 2.4f);
		}
		for (int i = 0; i < 3; i++) {
			float share = WindFlecks.chance() * stream.head(stream.tickCount);
			if (share > stream.tail(stream.tickCount)) {
				Vec3 out = new Vec3(WindFlecks.spread(2.4), WindFlecks.spread(2.4), WindFlecks.spread(2.4));
				Vec3 drift = stream.along(share).scale(0.6).subtract(out.scale(0.04));
				WindFlecks.puff(stream.at(share).subtract(out.scale(0.7)), drift.scale(0.8), 0.09f);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (STREAMS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		for (SlipstreamEntity stream : STREAMS) {
			if (!stream.isRemoved()) {
				draw(WindPuffs.at(buffers, stream.at(0.5)), stream, stream.tickCount + partialTick);
			}
		}
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	private static void draw(WindPuffs wind, SlipstreamEntity stream, float age) {
		float length = (float) stream.length();
		float head = stream.head(age);
		float tail = stream.tail(age);
		int seed = stream.getId() * 307;
		// As fast as whoever rides in it.
		float moved = age * (float) SlipstreamEntity.SPEED;
		int rings = Math.max(2, Math.round(length / RING_DISTANCE));
		float flow = moved * rings / length;
		int passed = Mth.floor(flow);
		for (int slot = 0; slot < rings; slot++) {
			float share = (slot + flow - passed) / rings;
			if (share < tail || share > head) {
				continue;
			}
			float wide = radius(share, length);
			float fade = Math.min(1.0f, length * Math.min(share - tail, head - share));
			wind.alpha(fade).strand(round -> around(stream, share, round * Mth.TWO_PI + age * 0.2f, wide), 0.0f, 1.0f, RING_PUFFS, 0.17f, 0.0f, seed + 700 * (slot - passed));
		}
		int puffs = Math.max(6, Math.round(length * PUFFS_PER_BLOCK));
		for (int strand = 0; strand < STRANDS; strand++) {
			int number = strand;
			wind.alpha(1.0f).strand(share -> around(stream, share, number * Mth.TWO_PI / STRANDS + share * length * 0.42f - age * 0.05f, radius(share, length) * 0.96f),
					tail, head, puffs, strand % 2 == 0 ? 0.17f : 0.12f, moved * puffs / length, seed + 20000 + 1000 * strand);
		}
	}

	/** Wide at both ends, like the mouth of a horn. */
	private static float radius(float share, float length) {
		return RADIUS + 0.8f * (float) Math.exp(-share * length * 0.9f) + 0.55f * (float) Math.exp((share - 1.0f) * length * 0.7f);
	}

	private static Vec3 around(SlipstreamEntity stream, float share, float angle, float radius) {
		Vec3 along = stream.along(share);
		Vec3 side = along.cross(Math.abs(along.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
		Vec3 up = side.cross(along);
		return stream.at(share).add(side.scale(Mth.cos(angle) * radius)).add(up.scale(Mth.sin(angle) * radius));
	}
}
