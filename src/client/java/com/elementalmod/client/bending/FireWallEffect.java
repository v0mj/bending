package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.FireWallEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws the Wall of Flames, and the ring that Little Sun leaves: tongue beside tongue of rising fire. */
public final class FireWallEffect {
	/** Blocks between two columns of flames, and how many flames are on their way up in each. */
	private static final double SPACING = 0.3;
	private static final int RISING = 7;
	/** From inside, the owner has to see whom it keeps away. */
	private static final float SEE_THROUGH = 0.42f;

	private static final Map<FireWallEntity, Wall> WALLS = new HashMap<>();

	private FireWallEffect() {
	}

	public static void reset() {
		WALLS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof FireWallEntity wall) {
				WALLS.computeIfAbsent(wall, Wall::new).tick();
			}
		}
	}

	public static void onRemoved(FireWallEntity entity) {
		Wall wall = WALLS.remove(entity);
		if (wall == null || Minecraft.getInstance().level == null) {
			return;
		}
		// The flames let go of the ground and burn out.
		for (Vec3 foot : wall.feet) {
			for (int i = 0; i < 3; i++) {
				Flames.flame(foot.add(Flames.spread(0.3), entity.height() * 0.6 * Flames.chance(), Flames.spread(0.3)), new Vec3(0.0, 0.05 + 0.08 * Flames.chance(), 0.0),
						0.3f, 8 + (int) (10 * Flames.chance()), entity.isBlue());
			}
			Flames.smoke(foot.add(0.0, 0.8 + Flames.chance(), 0.0), new Vec3(0.0, 0.06, 0.0), 0.3f);
		}
	}

	public static void render(WorldRenderContext context) {
		if (WALLS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		WALLS.values().forEach(wall -> wall.draw(fire, partialTick));
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static final class Wall {
		private final FireWallEntity entity;
		/** Where the columns stand, from one end to the other. */
		private Vec3[] feet = new Vec3[0];
		private Vec3[] oldFeet = feet;
		private float[] angles = new float[0];

		private Wall(FireWallEntity entity) {
			this.entity = entity;
			place();
			oldFeet = feet;
		}

		/** The number of columns stays the same while it bursts, so that no flame jumps. */
		private void place() {
			if (angles.length == 0) {
				double length = 2.0 * entity.halfArc() * Mth.DEG_TO_RAD * entity.radius(0.0f);
				angles = new float[Math.max(2, Mth.ceil(length / SPACING))];
				for (int i = 0; i < angles.length; i++) {
					angles[i] = entity.halfArc() * (2.0f * (i + 0.5f) / angles.length - 1.0f);
				}
			}
			oldFeet = feet;
			feet = new Vec3[angles.length];
			for (int i = 0; i < feet.length; i++) {
				feet[i] = entity.foot(angles[i], entity.radius(0.0f));
			}
		}

		private void tick() {
			if (entity.isBursting() || entity.tickCount % 10 == 0) {
				place();
			} else {
				oldFeet = feet;
			}
			for (int i = 0; i < feet.length; i++) {
				float risen = risen(i, 0.0f);
				if (risen > 0.0f && risen < 1.0f || entity.isBursting() && Flames.chance() < 0.5f) {
					Flames.spark(feet[i].add(0.0, 0.2, 0.0), new Vec3(Flames.spread(0.2), 0.12 + 0.15 * Flames.chance(), Flames.spread(0.2)), entity.isBlue());
				} else if (Flames.chance() < 0.035f) {
					Flames.spark(feet[i].add(0.0, entity.height() * Flames.chance(), 0.0), new Vec3(Flames.spread(0.08), 0.16, Flames.spread(0.08)), entity.isBlue());
				} else if (Flames.chance() < 0.02f) {
					Flames.smoke(feet[i].add(0.0, entity.height(), 0.0), new Vec3(0.0, 0.05, 0.0), 0.25f);
				}
			}
		}

		/** How far a column has grown. They catch fire one after another, from the middle outward. */
		private float risen(int column, float partialTick) {
			float share = Math.abs(angles[column]) / entity.halfArc();
			return Mth.clamp((entity.tickCount + partialTick - share * (FireWallEntity.RISE_TICKS - 2)) / 4.0f, 0.0f, 1.0f);
		}

		private void draw(FirePuffs fire, float partialTick) {
			float time = (entity.tickCount + partialTick) / 20.0f;
			float burst = entity.burstShare(partialTick);
			Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
			boolean fromInside = !entity.isCorona() && camera.subtract(entity.position()).horizontalDistance() < entity.radius(partialTick) - 0.3
					&& Math.abs(camera.y - entity.getY()) < entity.height();
			fire.blue(entity.isBlue());
			for (int i = 0; i < feet.length; i++) {
				float risen = BendingClip.smooth(risen(i, partialTick));
				if (risen == 0.0f) {
					continue;
				}
				int seed = entity.getId() * 1009 + i * 53;
				// The tops go up and down in waves that wander along the wall.
				float lick = 0.72f + 0.2f * Mth.sin(time * 5.0f + i * 0.55f) + 0.16f * Mth.sin(time * 8.3f - i * 0.9f);
				double tall = entity.height() * lick * risen * (1.0 + 0.25 * burst) * (1.0 - 0.65 * burst * burst);
				Vec3 foot = i < oldFeet.length ? oldFeet[i].lerp(feet[i], partialTick) : feet[i];
				for (int k = 0; k < RISING; k++) {
					float run = time * (1.5f + 0.5f * WaterBlobs.random(seed + k, 3)) + k / (float) RISING + WaterBlobs.random(seed, 4);
					float share = Mth.frac(run);
					int id = seed + k + Mth.floor(run) * 17;
					double sway = 0.16 * Math.sin(time * 6.0 + i * 0.8 + share * 5.0);
					Vec3 place = foot.add((WaterBlobs.random(id, 5) - 0.5) * 0.45 + sway, 0.12 + tall * share, (WaterBlobs.random(id, 6) - 0.5) * 0.45);
					fire.alpha(fromInside ? SEE_THROUGH * (1.0f - 0.5f * share) : 1.0f)
							.tongue(place, (0.46f - 0.3f * share) * (0.8f + 0.4f * WaterBlobs.random(id, 7)), 1.0f - 0.82f * share, id);
				}
			}
			fire.alpha(1.0f);
		}
	}
}
