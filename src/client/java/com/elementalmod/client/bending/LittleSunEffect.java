package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.LittleSunEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Draws Little Sun: a churning ball with darker spots, loops of fire that rise from it, and a hot haze around it. */
public final class LittleSunEffect {
	private static final int SURFACE_PUFFS = 90;
	private static final int LOOPS = 6;
	private static final int LOOP_PUFFS = 9;
	private static final int HAZE_PUFFS = 26;

	private static final Set<LittleSunEntity> SUNS = new HashSet<>();

	private LittleSunEffect() {
	}

	public static void reset() {
		SUNS.clear();
	}

	/** Whether the player is still letting a sun grow. */
	public static boolean isGrowing(Player player) {
		LittleSunEntity sun = LittleSunEntity.above(player);
		return sun != null && sun.isHeld();
	}

	private static Vec3 middle(LittleSunEntity sun, float partialTick) {
		return sun.getPosition(partialTick).add(0.0, sun.getBbHeight() / 2.0, 0.0);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LittleSunEntity sun)) {
				continue;
			}
			SUNS.add(sun);
			float radius = LittleSunEntity.radius(sun.size(1.0f));
			Vec3 middle = middle(sun, 1.0f);
			if (sun.isCarried()) {
				if (sun.isHeld()) {
					// Fire out of the air feeds it.
					for (int i = 0; i < 3; i++) {
						Vec3 out = new Vec3(Flames.spread(2.0), Flames.spread(2.0), Flames.spread(2.0)).normalize();
						Vec3 from = middle.add(out.scale(radius * 2.4 + 0.5));
						Flames.flame(from, middle.subtract(from).scale(0.11).add(out.cross(new Vec3(0.0, 0.12, 0.0))), 0.12f + 0.08f * radius, 9, sun.isBlue());
					}
				}
			} else {
				Vec3 way = sun.getDeltaMovement();
				for (int i = 0; i < 6; i++) {
					Vec3 out = new Vec3(Flames.spread(2.0), Flames.spread(2.0), Flames.spread(2.0)).normalize();
					Flames.flame(middle.add(out.scale(radius * 0.8)).subtract(way.scale(Flames.chance())), way.scale(0.25).add(out.scale(0.02)),
							radius * (0.35f + 0.25f * Flames.chance()), 9 + (int) (9 * Flames.chance()), sun.isBlue());
				}
				if (sun.tickCount % 2 == 0) {
					Flames.smoke(middle.subtract(way), way.scale(0.1), radius * 0.6f);
				}
			}
			if (Flames.chance() < 0.4f) {
				Flames.spark(middle.add(0.0, -radius * 0.6, 0.0), Flames.spread3(0.14), sun.isBlue());
			}
		}
	}

	public static void onRemoved(LittleSunEntity sun) {
		ClientLevel level = Minecraft.getInstance().level;
		if (!SUNS.remove(sun) || level == null) {
			return;
		}
		float size = sun.size(1.0f);
		Vec3 middle = middle(sun, 1.0f);
		boolean blue = sun.isBlue();
		if (sun.isCarried()) {
			Flames.burst(level, middle, 26, 1.4f, blue);
			return;
		}
		float radius = (float) LittleSunEntity.burst(size);
		Flames.burst(level, middle, 90 + Math.round(170 * size), radius * 0.95f, blue);
		Flames.ring(middle.add(0.0, 0.15, 0.0), new Vec3(0.0, 1.0, 0.0), radius * 1.25f, 34 + Math.round(40 * size), blue);
		// A pillar of fire and smoke over the place.
		for (int i = 0; i < 24 + 40 * size; i++) {
			double up = Flames.chance() * radius * 0.17;
			Flames.flame(middle.add(Flames.spread(radius * 0.4), 0.0, Flames.spread(radius * 0.4)), new Vec3(Flames.spread(0.08), up, Flames.spread(0.08)),
					radius * (0.13f + 0.1f * Flames.chance()), 14 + (int) (14 * Flames.chance()), blue);
			if (i % 3 == 0) {
				Flames.smoke(middle.add(Flames.spread(radius * 0.7), Flames.chance() * radius * 0.6, Flames.spread(radius * 0.7)), new Vec3(0.0, 0.07 + up * 0.4, 0.0), radius * 0.16f);
			}
		}
		for (int i = 0; i < 6 + 10 * size; i++) {
			level.addParticle(ParticleTypes.LAVA, middle.x, middle.y + 0.3, middle.z, 0.0, 0.0, 0.0);
		}
	}

	public static void render(WorldRenderContext context) {
		if (SUNS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		for (LittleSunEntity sun : SUNS) {
			float ticks = sun.tickCount + partialTick;
			float formed = BendingClip.smooth(ticks / 8.0f);
			// Fully grown it strains to be let go.
			float radius = LittleSunEntity.radius(sun.size(partialTick)) * formed * (1.0f + 0.03f * Mth.sin(ticks * 0.7f));
			draw(fire.blue(sun.isBlue()).alpha(1.0f), middle(sun, partialTick), radius, ticks / 20.0f, sun.getId() * 211);
		}
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void draw(FirePuffs fire, Vec3 center, float radius, float time, int seed) {
		for (int i = 0; i < SURFACE_PUFFS; i++) {
			// Two halves that turn against each other make it churn.
			boolean other = i % 2 == 0;
			Vec3 out = WaterBlobs.onBall(i, SURFACE_PUFFS).yRot(time * (other ? 1.6f : -1.1f)).xRot(other ? 0.35f : -0.3f);
			float boil = Mth.sin(time * 4.0f + i * 2.4f);
			// Some are spots that are a lot darker than the rest.
			float heat = i % 9 == 0 ? 0.5f : 0.86f + 0.1f * boil;
			fire.flame(center.add(out.scale(radius * (0.8 + 0.05 * boil))), radius * (0.32f + 0.08f * WaterBlobs.random(seed + i, 3)), heat, seed + i);
		}
		for (int loop = 0; loop < LOOPS; loop++) {
			// Each rises, bends over and falls back, and then another one starts somewhere else.
			float run = time * 0.7f + loop / (float) LOOPS;
			int turn = seed + 1000 + loop * 37 + Mth.floor(run) * 101;
			float life = Mth.sin(Mth.frac(run) * Mth.PI);
			Vec3 from = WaterBlobs.onBall((int) (WaterBlobs.random(turn, 1) * 60), 60);
			Vec3 to = from.add(WaterBlobs.onBall((int) (WaterBlobs.random(turn, 2) * 60), 60).scale(0.9)).normalize();
			for (int i = 0; i < LOOP_PUFFS; i++) {
				float share = i / (LOOP_PUFFS - 1.0f);
				Vec3 out = from.lerp(to, share).normalize().scale(radius * (0.95 + 0.6 * life * Mth.sin(share * Mth.PI)));
				fire.flame(center.add(out), radius * 0.15f * (0.5f + 0.5f * life), 0.72f - 0.25f * Mth.sin(share * Mth.PI), turn + i);
			}
		}
		for (int i = 0; i < HAZE_PUFFS; i++) {
			float run = time * 0.9f + WaterBlobs.random(seed + i, 11);
			float share = Mth.frac(run);
			Vec3 out = WaterBlobs.onBall(i, HAZE_PUFFS).yRot(time * 0.8f + share);
			fire.tongue(center.add(out.scale(radius * (0.95 + 0.55 * share))).add(0.0, radius * 0.35 * share, 0.0), radius * 0.26f * (1.0f - share), 0.62f - 0.4f * share, seed + 3000 + i);
		}
	}
}
