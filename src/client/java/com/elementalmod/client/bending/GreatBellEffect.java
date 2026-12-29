package com.elementalmod.client.bending;

import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.SoundRings;
import com.elementalmod.client.render.SoundRings.Tone;
import com.elementalmod.client.render.SoundWaves;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.entity.GreatBellEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws Great Bell: a bell of golden light that swings above the player, and the walls of bars that roll out over the ground. */
public final class GreatBellEffect {
	/** From the crown down to the lip: how wide and how deep, in blocks. */
	private static final double[][] BELL = {{0.0, 0.0}, {0.62, -0.04}, {1.0, -0.28}, {1.16, -0.7}, {1.24, -1.3}, {1.38, -1.95}, {1.68, -2.55}, {2.12, -3.0}, {2.2, -3.3}};
	private static final double[][] CLAPPER = {{0.0, -2.5}, {0.3, -2.62}, {0.4, -2.9}, {0.3, -3.18}, {0.0, -3.3}};
	private static final int SIDES = 20;
	/** How much larger than that it is in the open, and below the lowest roof. */
	private static final double SCALE = 1.65;
	private static final double LEAST_SCALE = 0.9;
	/** How far its hook is above the entity. */
	private static final double HOOK = 1.9;
	/** From the side in the shade to the one in the light. */
	private static final int[] GOLD = {0x9C4A1C, 0xC66E22, 0xE8952F, 0xFFBB45, 0xFFD977, 0xFFF1BD};
	private static final int INSIDE = 0x5B2438;
	private static final int FLASH = 0xFFFBEA;
	private static final Vec3 LIGHT = new Vec3(0.55, 0.45, 0.7).normalize();
	/** Bands around it that glow: at which depth and how wide. */
	private static final double[][] BANDS = {{0.72, -0.1}, {1.27, -1.42}, {1.33, -1.68}, {2.22, -3.3}};
	private static final int SKY = 0x3B2452;
	private static final float SKY_STRENGTH = 0.45f;
	private static final float RISE_TICKS = 20.0f;
	/** Highest step the ring climbs or falls from where it started. */
	private static final double MOST_STEP = 5.0;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	private static final Map<GreatBellEntity, State> BELLS = new HashMap<>();

	private GreatBellEffect() {
	}

	public static void reset() {
		BELLS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		BELLS.keySet().removeIf(bell -> {
			if (bell.isRemoved()) {
				GhostLights.remove(bell);
			}
			return bell.isRemoved();
		});
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof GreatBellEntity bell) {
				BELLS.computeIfAbsent(bell, State::new).tick(client, bell);
			}
		}
	}

	private static float there(GreatBellEntity bell, float ticks) {
		return BendingClip.smooth(ticks / RISE_TICKS) * (1.0f - BendingClip.smooth((ticks - bell.lastRing() - 14.0f) / (GreatBellEntity.LEAVE_TICKS - 14.0f)));
	}

	public static void render(WorldRenderContext context) {
		if (BELLS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		SoundRings sound = SoundRings.in(buffers);
		BELLS.forEach((bell, state) -> {
			float ticks = bell.tickCount + partialTick;
			new Shape(bell, state, ticks, partialTick).draw(sound);
			state.drawRoll(sound, bell, partialTick);
		});
		buffers.endBatch(SoundRings.RENDER_TYPE);
	}

	/** The bell in one moment. */
	private static final class Shape {
		private final Vec3 hook;
		private final Vec3 side;
		private final Vec3 ahead;
		private final double size;
		private final float there;
		private final float flash;
		private final float swing;
		private final float ticks;
		private final Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();

		private Shape(GreatBellEntity bell, State state, float ticks, float partialTick) {
			this.ticks = ticks;
			there = there(bell, ticks);
			flash = Mth.lerp(partialTick, state.oldFlash, state.flash);
			swing = bell.swing(ticks) * Mth.DEG_TO_RAD;
			side = state.side;
			ahead = side.cross(UP);
			// Its metal hums after each blow.
			size = state.scale * (0.55 + 0.45 * there) * (1.0 + 0.02 * flash * Mth.sin(ticks * 5.0f));
			hook = bell.getPosition(partialTick).add(0.0, HOOK - 1.2 * (1.0 - there), 0.0);
		}

		/** A place on it, turned by the swing. */
		private Vec3 at(double angle, double wide, double deep, float turn) {
			double x = wide * Math.cos(angle) * size;
			double z = wide * Math.sin(angle) * size;
			double y = deep * size;
			double sin = Mth.sin(turn);
			double cos = Mth.cos(turn);
			return hook.add(side.scale(x * cos - y * sin)).add(0.0, x * sin + y * cos, 0.0).add(ahead.scale(z));
		}

		private void draw(SoundRings sound) {
			if (there <= 0.0f) {
				return;
			}
			sound.tone(Tone.GOLD).alpha(there);
			lathe(sound, CLAPPER, -0.75f * swing, 0.95f);
			lathe(sound, BELL, swing, 0.8f);
			Vec3 axis = at(0.0, 0.0, 1.0, swing).subtract(hook).normalize();
			for (double[] band : BANDS) {
				sound.ring(at(0.0, 0.0, band[1], swing), axis, (band[0] + 0.03) * size, 0.07 + 0.06 * flash, 0.02 + 0.12 * flash, ticks * 1.8f);
			}
			// The loop on its top.
			sound.ring(at(0.0, 0.0, 0.28, swing), ahead, 0.3 * size, 0.11, 0.0, 0.0f);
			if (flash > 0.0f) {
				sound.bars(at(0.0, 0.0, -3.3, swing), axis, 2.3 * size, 28, 1.8 * flash, 0.08, ticks, 7, -0.5);
			}
		}

		private void lathe(SoundRings sound, double[][] profile, float turn, float share) {
			for (int row = 0; row < profile.length - 1; row++) {
				double[] high = profile[row];
				double[] low = profile[row + 1];
				for (int i = 0; i < SIDES; i++) {
					double from = Mth.TWO_PI * i / SIDES;
					double to = Mth.TWO_PI * (i + 1) / SIDES;
					Vec3 first = at(from, low[0], low[1], turn);
					Vec3 second = at(to, low[0], low[1], turn);
					Vec3 third = at(to, high[0], high[1], turn);
					Vec3 fourth = at(from, high[0], high[1], turn);
					// Across the diagonals, because the top row ends in one point.
					Vec3 normal = third.subtract(first).cross(fourth.subtract(second)).normalize();
					Vec3 outward = first.add(second).scale(0.5).subtract(at(0.0, 0.0, low[1] + 0.4, turn));
					if (normal.dot(outward) < 0.0) {
						normal = normal.scale(-1.0);
					}
					boolean inside = normal.dot(first.subtract(camera)) > 0.0;
					double lit = 0.5 + 0.5 * normal.dot(LIGHT) + 0.12 * ((row + i) % 2 == 0 ? 0.5 : -0.5);
					int color = inside ? INSIDE : GOLD[Mth.clamp((int) (lit * GOLD.length), 0, GOLD.length - 1)];
					sound.face(first, second, third, fourth, FastColor.ARGB32.lerp(0.7f * flash, 0xFF000000 | color, 0xFF000000 | FLASH) & 0xFFFFFF, share);
				}
			}
		}
	}

	private static final class State {
		private final Vec3 side;
		private double scale = SCALE;
		private float flash;
		private float oldFlash;
		private int ring = -1;
		/** Ticks since the last ring began to roll. */
		private int rolled;
		private Vec3 center = Vec3.ZERO;

		private State(GreatBellEntity bell) {
			LivingEntity owner = bell.owner();
			// To the left and right of whoever called it.
			side = Vec3.directionFromRotation(0.0f, (owner == null ? 0.0f : owner.getYRot()) + 90.0f);
		}

		private void tick(Minecraft client, GreatBellEntity bell) {
			oldFlash = flash;
			flash = Math.max(0.0f, flash - 0.09f);
			rolled++;
			float there = there(bell, bell.tickCount);
			SkyMood.add(bell.position(), SKY, SKY_STRENGTH * there);
			GhostLights.put(bell, BlockPos.containing(bell.position().subtract(0.0, 2.0, 0.0)), Math.round(13.0f * there));
			LivingEntity owner = bell.owner();
			if (owner != null) {
				scale = Mth.clamp(SCALE * (bell.getY() - owner.getY()) / GreatBellEntity.HEIGHT, LEAST_SCALE, SCALE);
			}
			if (bell.ring(bell.tickCount) > ring && owner != null) {
				ring = bell.ring(bell.tickCount);
				rolled = 0;
				flash = 1.0f;
				center = owner.position();
				Vec3 lip = bell.position().add(0.0, HOOK - 3.2 * scale, 0.0);
				SoundWaves.ring(lip, UP, 2.2 * scale, 8.0 + 2.0 * ring, 14, 0.12, 30, Tone.GOLD);
				SoundWaves.ring(lip.add(0.0, 1.2, 0.0), UP, 1.8 * scale, 6.0 + 1.6 * ring, 17, 0.07, 0, Tone.ROSE);
				WindFlecks.burst(client.level, center.add(0.0, 0.2, 0.0), UP, 20, 0.35, 2.0f);
			}
			if (ring >= 0 && front(0.0f) < GreatBellEntity.radius(ring)) {
				for (int i = 0; i < 6 + 5 * ring; i++) {
					double angle = Mth.TWO_PI * WindFlecks.chance();
					Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
					Vec3 place = onGround(client, out, front(0.0f));
					WindFlecks.lift(client.level, place.add(0.0, 0.1, 0.0), out.scale(0.16).add(0.0, 0.16 + 0.14 * WindFlecks.chance(), 0.0));
				}
			}
		}

		private double front(float partialTick) {
			return (rolled + partialTick + 1.0) * GreatBellEntity.RING_SPEED;
		}

		/** Where the ring runs. The client does not know the height map without leaves. Below a roof it stays at the height of its start. */
		private Vec3 onGround(Minecraft client, Vec3 out, double radius) {
			Vec3 place = center.add(out.scale(radius));
			double ground = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(place.x), Mth.floor(place.z));
			return Math.abs(ground - center.y) > MOST_STEP ? place : new Vec3(place.x, ground, place.z);
		}

		/** A wall of bars that rolls outward, with a glowing line at its foot and fainter ones behind it. */
		private void drawRoll(SoundRings sound, GreatBellEntity bell, float partialTick) {
			if (ring < 0) {
				return;
			}
			double most = GreatBellEntity.radius(ring);
			double front = front(partialTick);
			Minecraft client = Minecraft.getInstance();
			float ticks = bell.tickCount + partialTick;
			for (int trail = 0; trail < 3; trail++) {
				double radius = Math.min(front - 1.3 * trail, most);
				float left = 1.0f - BendingClip.smooth((float) ((front - 1.3 * trail - most * 0.6) / (most * 0.4 + 3.0)));
				if (radius < 0.6 || left <= 0.0f) {
					continue;
				}
				int count = Mth.clamp((int) (radius * 9.0), 24, 132);
				sound.tone(trail == 1 ? Tone.ROSE : Tone.GOLD).alpha(left * (1.0f - 0.3f * trail));
				Vec3 last = null;
				List<Vec3> line = new ArrayList<>();
				for (int i = 0; i <= count; i++) {
					double angle = Mth.TWO_PI * i / count;
					Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
					Vec3 place = onGround(client, out, radius).add(0.0, 0.1, 0.0);
					// Not up the side of a wall or a step.
					if (last != null && Math.abs(last.y - place.y) >= 0.3) {
						line.add(null);
					}
					line.add(place);
					if (trail == 0 && i < count) {
						double high = (1.1 + 0.45 * ring) * (0.35 + 0.65 * left) * SoundRings.height(i * 7 + ring, ticks);
						sound.bar(place, out.scale(0.25).add(UP).normalize(), high, 0.07);
					}
					last = place;
				}
				sound.line(line.toArray(Vec3[]::new), 0.11 - 0.03 * trail, true);
			}
		}
	}
}
