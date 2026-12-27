package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindStrands;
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

/** Draws the river of air: strands that wind around it, streaks that race through it, and an open mouth. */
public final class SlipstreamEffect {
	private static final int STRANDS = 9;
	private static final int STREAKS = 5;
	private static final float DASHES_PER_BLOCK = 0.95f;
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
				WindFlecks.lift(client.level, stream.at(share).add(out), stream.along(share).scale(0.6).subtract(out.scale(0.04)));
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
				draw(WindStrands.at(buffers, stream.at(0.5)), stream, stream.tickCount + partialTick);
			}
		}
		buffers.endBatch(WindStrands.RENDER_TYPE);
	}

	private static void draw(WindStrands wind, SlipstreamEntity stream, float age) {
		float length = (float) stream.length();
		float head = stream.head(age);
		float tail = stream.tail(age);
		int dashes = Math.max(4, Math.round(length * DASHES_PER_BLOCK));
		// As fast as whoever rides in it.
		float flow = age * (float) SlipstreamEntity.SPEED * dashes / length;
		int seed = stream.getId() * 307;
		for (int strand = 0; strand < STRANDS; strand++) {
			int number = strand;
			float turns = 0.34f + 0.12f * (strand % 3);
			wind.alpha(strand % 3 == 0 ? 1.0f : 0.72f).strand(share -> around(stream, share, number * Mth.TWO_PI / STRANDS + share * length * turns - age * 0.05f,
							radius(share, length) * (0.92f + 0.16f * WaterBlobs.random(seed + number, 8)) + 0.07f * Mth.sin(share * length * 0.9f - age * 0.3f + number)),
					tail, head, dashes, strand % 3 == 0 ? 0.2f : 0.13f, flow * (1.0f + 0.12f * (strand % 3)), seed + 1000 * strand);
		}
		for (int streak = 0; streak < STREAKS; streak++) {
			int number = streak;
			wind.alpha(0.6f).strand(share -> around(stream, share, number * 2.4f + share * 1.5f, 0.35f + 0.1f * number),
					tail, head, Math.max(3, dashes / 2), 0.07f, flow * 0.8f, seed + 20000 + 700 * streak);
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
