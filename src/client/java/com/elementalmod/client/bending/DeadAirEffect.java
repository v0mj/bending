package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.DeadAirEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws dead air, but only for the player who made it: a dome of rings that slowly sink to the ground, like
 * sound that dies away, or the same in small around a head. Each sound it swallows shows as a ring that closes to nothing.
 */
public final class DeadAirEffect {
	private static final int DOME_RINGS = 6;
	private static final int DOME_RING_TICKS = 200;
	private static final int DOME_RING_PUFFS = 15;
	/** For each block of radius, so that a larger dome is just as dense. */
	private static final int EDGE_PUFFS = 15;
	private static final int EDGE_SEARCH = 6;
	private static final int EDGE_INTERVAL_TICKS = 20;
	private static final int SHELL_RINGS = 4;
	private static final int SHELL_RING_TICKS = 60;
	private static final int SHELL_RING_PUFFS = 32;
	private static final int PULSE_TICKS = 26;
	private static final int SWALLOW_TICKS = 11;
	private static final int MAX_SWALLOWED = 40;
	/** Sounds this close would have reached the ears of whoever wears it. */
	private static final double HEARING = 12.0;

	private static final Map<DeadAirEntity, Field> FIELDS = new HashMap<>();
	private static final List<Swallowed> SWALLOWED = new ArrayList<>();

	private DeadAirEffect() {
	}

	public static void reset() {
		FIELDS.clear();
		SWALLOWED.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		SWALLOWED.removeIf(ring -> ++ring.age >= SWALLOW_TICKS);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof DeadAirEntity air && air.owner() == client.player) {
				FIELDS.computeIfAbsent(air, Field::new).tick(client.level);
			}
		}
	}

	public static void onRemoved(DeadAirEntity air) {
		Field field = FIELDS.remove(air);
		if (field == null || Minecraft.getInstance().level == null) {
			return;
		}
		double radius = air.isAroundHead() ? 0.6 : air.radius();
		int puffs = air.isAroundHead() ? 14 : 70;
		for (int i = 0; i < puffs; i++) {
			Vec3 out = WaterBlobs.onBall(i, puffs);
			if (air.isAroundHead() || out.y > 0.0) {
				WindFlecks.puff(air.position().add(out.scale(radius)), out.scale(0.09), air.isAroundHead() ? 0.07f : 0.2f);
			}
		}
	}

	/** Called for every sound this client plays, heard or not. */
	public static void onSound(SoundInstance sound) {
		if (FIELDS.isEmpty() || sound.isRelative() || sound.getSource() == SoundSource.MASTER || SWALLOWED.size() >= MAX_SWALLOWED) {
			return;
		}
		Vec3 place = new Vec3(sound.getX(), sound.getY(), sound.getZ());
		for (DeadAirEntity air : FIELDS.keySet()) {
			if (air.silenceAt(place) > 0.5f) {
				SWALLOWED.add(new Swallowed(null, place.add(0.0, 0.3, 0.0), 1.1f, 0.0f));
			} else if (air.target() != null && place.closerThan(air.position(), HEARING) && SWALLOWED.stream().noneMatch(ring -> ring.air == air && ring.age < 3)) {
				SWALLOWED.add(new Swallowed(air, place, 1.3f, 0.6f));
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (FIELDS.isEmpty() && SWALLOWED.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		Vec3 camera = context.camera().getPosition();
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		for (Field field : FIELDS.values()) {
			if (field.air.isAroundHead()) {
				field.drawShell(buffers, partialTick);
			} else {
				field.drawDome(buffers, camera, partialTick);
			}
		}
		SWALLOWED.forEach(ring -> ring.draw(buffers, camera, partialTick));
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	/** A closed ring. The way is what it faces. */
	private static void ring(WindPuffs wind, Vec3 center, Vec3 way, double radius, double turn, int puffs, float size, int seed) {
		Vec3 u = way.cross(Math.abs(way.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
		Vec3 v = way.cross(u).normalize();
		wind.strand(share -> {
			double angle = share * Mth.TWO_PI + turn;
			return center.add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
		}, 0.0f, 1.0f, puffs, size, 0.0f, seed);
	}

	/** Rings that sink over a ball from its top. The part is how far down they get: 0.5 is a dome. */
	private static void sinkingRings(WindPuffs wind, Vec3 middle, double radius, float part, int rings, int puffs, float size,
			float turns, float alpha, int seed) {
		for (int i = 0; i < rings; i++) {
			float way = Mth.frac(turns + i / (float) rings);
			double down = way * part * Math.PI;
			double around = Math.sin(down);
			// They fade in at the top and out at the bottom, or they would pop.
			wind.alpha(alpha * Math.min(1.0f, Math.min(way, 1.0f - way) * 6.0f));
			ring(wind, middle.add(0.0, Math.cos(down) * radius, 0.0), new Vec3(0.0, 1.0, 0.0), around * radius,
					(i % 2 == 0 ? turns : -turns) * 1.5, Math.max(6, (int) (around * puffs)), size, seed + i * 500);
		}
	}

	private static final class Field {
		private final DeadAirEntity air;
		private final int seed;
		/** Height of the ground below each puff of the edge, or NaN where there is none close by. */
		private final double[] edge;
		private int age;

		private Field(DeadAirEntity air) {
			this.air = air;
			this.edge = new double[Math.round(EDGE_PUFFS * air.radius())];
			this.seed = air.getId() * 811;
		}

		private void tick(ClientLevel level) {
			if (!air.isAroundHead() && age % EDGE_INTERVAL_TICKS == 0) {
				for (int i = 0; i < edge.length; i++) {
					double angle = i * Mth.TWO_PI / edge.length;
					edge[i] = ground(level, air.position().add(Math.cos(angle) * air.radius(), 0.0, Math.sin(angle) * air.radius()));
				}
			}
			if (age++ == 0 && !air.isAroundHead()) {
				WindFlecks.ring(air.position().add(0.0, 0.2, 0.0), new Vec3(0.0, 1.0, 0.0), air.radius(), 12);
			}
		}

		private static double ground(ClientLevel level, Vec3 place) {
			BlockPos.MutableBlockPos pos = BlockPos.containing(place).mutable().move(0, EDGE_SEARCH, 0);
			boolean open = false;
			for (int i = 0; i <= 2 * EDGE_SEARCH; i++, pos.move(0, -1, 0)) {
				VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
				boolean solid = !shape.isEmpty() || !level.getFluidState(pos).isEmpty();
				if (solid && open) {
					return pos.getY() + (shape.isEmpty() ? 0.9 : shape.max(Direction.Axis.Y));
				}
				open = !solid;
			}
			return Double.NaN;
		}

		private void drawDome(MultiBufferSource buffers, Vec3 camera, float partialTick) {
			float time = age + partialTick;
			float grown = BendingClip.smooth(time / DeadAirEntity.FORM_TICKS);
			Vec3 middle = air.position();
			WindPuffs wind = WindPuffs.at(buffers, middle.add(0.0, 1.0, 0.0));
			boolean inside = camera.closerThan(middle, air.radius());
			// From inside they stay faint, so that they are never in the way.
			sinkingRings(wind.mixed(), middle, air.radius() * grown, 0.5f, DOME_RINGS, Math.round(DOME_RING_PUFFS * air.radius()), 0.19f,
					time / DOME_RING_TICKS, grown * (inside ? 0.45f : 0.9f), seed);
			wind.deep().alpha(0.95f * grown);
			for (int i = 0; i < edge.length; i++) {
				double angle = i * Mth.TWO_PI / edge.length;
				double height = edge[i] - middle.y;
				double reach = air.radius() * air.radius() - height * height;
				if (reach > 0.0) {
					double radius = Math.sqrt(reach) * grown;
					wind.puff(new Vec3(middle.x + Math.cos(angle) * radius, edge[i] + 0.12, middle.z + Math.sin(angle) * radius),
							0.14f + 0.08f * WaterBlobs.random(seed + i, 30), seed + 5000 + i);
				}
			}
		}

		private void drawShell(MultiBufferSource buffers, float partialTick) {
			LivingEntity target = air.target();
			if (target == null) {
				return;
			}
			float time = age + partialTick;
			float grown = BendingClip.smooth(time / DeadAirEntity.FORM_TICKS);
			Vec3 middle = target.getEyePosition(partialTick);
			double radius = Math.max(0.6, target.getBbWidth() * 0.7) * (2.0 - grown);
			WindPuffs wind = WindPuffs.at(buffers, middle);
			sinkingRings(wind.mixed(), middle, radius, 1.0f, SHELL_RINGS, SHELL_RING_PUFFS, 0.062f,
					time / SHELL_RING_TICKS, 0.9f * grown, seed);
			// Again and again something closes in on the ears.
			float pulse = time % PULSE_TICKS / PULSE_TICKS;
			wind.pale().alpha(grown * Mth.sin(pulse * Mth.PI));
			ring(wind, middle, new Vec3(0.0, 1.0, 0.0), radius * (2.1 - 1.0 * pulse), -time * 0.03, 22, 0.05f, seed + 900);
		}
	}

	/** A sound that nobody hears: a ring that closes. */
	private static final class Swallowed {
		/** Whose shell it closes on, or null if it stays where the sound was. */
		private final DeadAirEntity air;
		private final Vec3 place;
		private final float from;
		private final float to;
		private final int seed = Math.round(WindFlecks.chance() * 10000.0f);
		private int age;

		private Swallowed(DeadAirEntity air, Vec3 place, float from, float to) {
			this.air = air;
			this.place = place;
			this.from = from;
			this.to = to;
		}

		private void draw(MultiBufferSource buffers, Vec3 camera, float partialTick) {
			float share = Math.min(1.0f, (age + partialTick) / SWALLOW_TICKS);
			Vec3 center = air == null ? place : air.target() == null ? air.position() : air.target().getEyePosition(partialTick);
			Vec3 way = air == null ? camera.subtract(center) : place.subtract(center);
			if (way.lengthSqr() < 0.01) {
				way = new Vec3(0.0, 1.0, 0.0);
			}
			WindPuffs wind = WindPuffs.at(buffers, center).deep().alpha(1.0f);
			for (int band = 0; band < 2; band++) {
				float closed = Mth.clamp(share * 1.3f - 0.3f * band, 0.0f, 1.0f);
				ring(wind, center, way.normalize(), Mth.lerp(closed * closed, from, to), closed * 1.2, 24, 0.085f * (1.0f - 0.6f * closed), seed + band * 40);
			}
		}
	}
}
