package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.VacuumEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the vacuum. All the air around races into one point on winding lanes, a thin shell closes around the
 * empty middle, and then a wall of air bursts out of it.
 */
public final class VacuumEffect {
	private static final int LANES = 30;
	private static final int LANE_PUFFS = 13;
	private static final int SHELL_PUFFS = 44;
	private static final int WALL_PUFFS = 150;
	private static final double RADIUS = VacuumEntity.RADIUS;

	private VacuumEffect() {
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof VacuumEntity vacuum)) {
				continue;
			}
			Vec3 center = vacuum.position();
			int age = vacuum.tickCount;
			if (age >= VacuumEntity.EMPTY_TICK && age < VacuumEntity.SLAM_TICK - 2) {
				for (int i = 0; i < 5; i++) {
					Vec3 out = new Vec3(WindFlecks.spread(2.0), 0.0, WindFlecks.spread(2.0)).normalize().scale(RADIUS * (0.4 + 0.5 * WindFlecks.chance()));
					Vec3 from = center.add(out).add(0.0, -1.0 + 1.6 * WindFlecks.chance(), 0.0);
					WindFlecks.lift(client.level, from, center.subtract(from).scale(0.11));
				}
				if ((age - VacuumEntity.EMPTY_TICK) % 5 == 0) {
					WindFlecks.ring(center, new Vec3(WindFlecks.spread(1.0), 1.0, WindFlecks.spread(1.0)), 0.9f, 6);
				}
			} else if (age == VacuumEntity.SLAM_TICK) {
				WindFlecks.burst(client.level, center, new Vec3(0.0, 1.0, 0.0), 34, 0.62, (float) RADIUS);
				WindFlecks.ring(center, new Vec3(1.0, 0.35, 0.2), 0.75f * (float) RADIUS, 8);
				WindFlecks.ring(center, new Vec3(-0.3, 0.35, 1.0), 0.75f * (float) RADIUS, 8);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		boolean drawn = false;
		for (Entity entity : context.world().entitiesForRendering()) {
			if (entity instanceof VacuumEntity vacuum) {
				Vec3 center = vacuum.position();
				WindPuffs wind = WindPuffs.at(buffers, center);
				float age = vacuum.tickCount + partialTick;
				if (age < VacuumEntity.SLAM_TICK) {
					drawLanes(wind, center, age, vacuum.getId() * 71);
					drawShell(wind, center, age, vacuum.getId() * 71 + 5000);
				} else {
					drawWall(wind, center, (age - VacuumEntity.SLAM_TICK) / (VacuumEntity.END_TICK - VacuumEntity.SLAM_TICK), vacuum.getId() * 71 + 6000);
				}
				drawn = true;
			}
		}
		if (drawn) {
			buffers.endBatch(WindPuffs.RENDER_TYPE);
		}
	}

	/** Air that rushes in from all sides, faster and thinner the closer it gets. */
	private static void drawLanes(WindPuffs wind, Vec3 center, float age, int seed) {
		float shown = Mth.clamp((age - 1.0f) / 4.0f, 0.0f, 1.0f) * Mth.clamp((VacuumEntity.SLAM_TICK - age) / 3.0f, 0.0f, 1.0f);
		if (shown == 0.0f) {
			return;
		}
		for (int lane = 0; lane < LANES; lane++) {
			Vec3 way = WaterBlobs.onBall(lane, LANES);
			// More from the sides than from below, where the ground is.
			Vec3 out = new Vec3(way.x, way.y * 0.5 + 0.22, way.z).normalize();
			float ahead = WaterBlobs.random(seed + lane, 3);
			for (int i = 0; i < LANE_PUFFS; i++) {
				float share = Mth.frac(i / (float) LANE_PUFFS + age * 0.075f + ahead);
				float far = (1.0f - share * share) * 0.97f + 0.03f;
				Vec3 at = out.scale(RADIUS * far).yRot(2.1f * share * share);
				float size = (0.13f + 0.3f * far) * Math.min(1.0f, 6.0f * share) * shown;
				wind.mixed().alpha(0.95f).puff(center.add(at), size, seed + lane * 40 + i);
			}
		}
	}

	/** What is left of the air around the empty middle. It is squeezed smaller until it cannot hold any more. */
	private static void drawShell(WindPuffs wind, Vec3 center, float age, int seed) {
		float share = Mth.clamp((age - VacuumEntity.EMPTY_TICK) / (VacuumEntity.SLAM_TICK - VacuumEntity.EMPTY_TICK), 0.0f, 1.0f);
		float opened = Mth.clamp((age - 2.0f) / 3.0f, 0.0f, 1.0f);
		float radius = Mth.lerp(share * share, 1.25f, 0.45f) * opened * (1.0f + 0.05f * Mth.sin(age * 2.4f) * share);
		wind.pale().alpha(0.55f + 0.45f * share);
		for (int i = 0; i < SHELL_PUFFS; i++) {
			Vec3 out = WaterBlobs.onBall(i, SHELL_PUFFS).yRot(age * 0.35f * (i % 2 == 0 ? 1.0f : 0.8f));
			wind.puff(center.add(out.scale(radius)), 0.17f + 0.08f * share, seed + i);
		}
	}

	private static void drawWall(WindPuffs wind, Vec3 center, float share, int seed) {
		float reach = 1.0f - (1.0f - share) * (1.0f - share) * (1.0f - share);
		float left = 1.0f - share * share;
		for (int i = 0; i < WALL_PUFFS; i++) {
			Vec3 way = WaterBlobs.onBall(i, WALL_PUFFS);
			if (way.y < -0.25) {
				continue;
			}
			double out = (0.6 + (RADIUS - 0.6) * reach) * (0.86 + 0.2 * WaterBlobs.random(seed + i, 4));
			// Low and wide, like a dome that is pressed flat.
			Vec3 at = center.add(way.x * out, way.y * out * 0.7, way.z * out);
			(i % 3 == 0 ? wind.deep() : wind.pale()).alpha(0.9f * left).puff(at, (0.5f + 0.35f * WaterBlobs.random(seed + i, 5)) * left, seed + i);
		}
	}
}
