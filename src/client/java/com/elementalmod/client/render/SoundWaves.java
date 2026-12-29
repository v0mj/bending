package com.elementalmod.client.render;

import com.elementalmod.client.render.SoundRings.Tone;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Loose sound: rings that run outward and are gone, notes that drift off, and flashes where something cracks. */
public final class SoundWaves {
	private static final float NOTE_DRAG = 0.9f;
	private static final double NOTE_RISE = 0.004;

	private static final List<Ring> RINGS = new ArrayList<>();
	private static final List<Note> NOTES = new ArrayList<>();
	private static final List<Flash> FLASHES = new ArrayList<>();

	private SoundWaves() {
	}

	public static void reset() {
		RINGS.clear();
		NOTES.clear();
		FLASHES.clear();
	}

	/** A ring that faces a way and grows from one radius to another. With bars it is a hard blow. */
	public static void ring(Vec3 center, Vec3 way, double from, double to, int ticks, double width, int bars, Tone tone) {
		RINGS.add(new Ring(center, way.normalize(), from, to, ticks, width, bars, tone));
	}

	public static void note(Vec3 place, Vec3 velocity, double size, int ticks, Tone tone) {
		NOTES.add(new Note(place, velocity, size, ticks, tone));
	}

	/** A star, and splinters of sound that shoot out of it. */
	public static void crack(Vec3 place, double size, Tone tone) {
		FLASHES.add(new Flash(place, size, tone));
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		RINGS.removeIf(ring -> ++ring.age >= ring.ticks);
		NOTES.removeIf(Note::isOver);
		FLASHES.removeIf(flash -> ++flash.age >= Flash.TICKS);
	}

	public static void render(WorldRenderContext context) {
		if (RINGS.isEmpty() && NOTES.isEmpty() && FLASHES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		SoundRings sound = SoundRings.in(buffers);
		RINGS.forEach(ring -> ring.draw(sound, partialTick));
		NOTES.forEach(note -> note.draw(sound, partialTick));
		FLASHES.forEach(flash -> flash.draw(sound, partialTick));
		buffers.endBatch(SoundRings.RENDER_TYPE);
	}

	private static final class Ring {
		private final Vec3 center;
		private final Vec3 way;
		private final double from;
		private final double to;
		private final int ticks;
		private final double width;
		private final int bars;
		private final Tone tone;
		private final int seed = (int) (WindFlecks.chance() * 9999.0f);
		private int age;

		private Ring(Vec3 center, Vec3 way, double from, double to, int ticks, double width, int bars, Tone tone) {
			this.center = center;
			this.way = way;
			this.from = from;
			this.to = to;
			this.ticks = ticks;
			this.width = width;
			this.bars = bars;
			this.tone = tone;
		}

		private void draw(SoundRings sound, float partialTick) {
			float share = Mth.clamp((age + partialTick) / ticks, 0.0f, 1.0f);
			float left = 1.0f - share;
			// Fast at first, and then it runs out.
			double radius = Mth.lerp(1.0f - left * left, from, to);
			sound.tone(tone).alpha(Math.min(1.0f, 1.8f * left));
			sound.ring(center, way, radius, width * (0.35 + 0.65 * left), 0.06 * radius * left, seed + 1.3f * (age + partialTick));
			if (bars > 0) {
				sound.bars(center, way, radius, bars, 0.28 * to * left, width * 0.9, age + partialTick, seed, 0.0);
			}
		}
	}

	private static final class Note {
		private final double size;
		private final int ticks;
		private final Tone tone;
		private final int kind = (int) (WindFlecks.chance() * 3.0f);
		private Vec3 place;
		private Vec3 before;
		private Vec3 velocity;
		private int age;

		private Note(Vec3 place, Vec3 velocity, double size, int ticks, Tone tone) {
			this.place = place;
			this.before = place;
			this.velocity = velocity;
			this.size = size;
			this.ticks = ticks;
			this.tone = tone;
		}

		private boolean isOver() {
			before = place;
			place = place.add(velocity);
			velocity = velocity.scale(NOTE_DRAG).add(0.0, NOTE_RISE, 0.0);
			return ++age >= ticks;
		}

		private void draw(SoundRings sound, float partialTick) {
			float left = 1.0f - Mth.clamp((age + partialTick) / ticks, 0.0f, 1.0f);
			sound.tone(tone).alpha(Math.min(1.0f, 2.5f * left)).note(before.lerp(place, partialTick), size * Math.min(1.0f, 0.4f + 1.5f * left), kind);
		}
	}

	private static final class Flash {
		private static final int TICKS = 6;
		private static final int SPLINTERS = 9;
		private final Vec3 place;
		private final double size;
		private final Tone tone;
		private final int seed = (int) (WindFlecks.chance() * 9999.0f);
		private int age;

		private Flash(Vec3 place, double size, Tone tone) {
			this.place = place;
			this.size = size;
			this.tone = tone;
		}

		private void draw(SoundRings sound, float partialTick) {
			float share = Mth.clamp((age + partialTick) / TICKS, 0.0f, 1.0f);
			float left = 1.0f - share;
			sound.tone(tone).alpha(Math.min(1.0f, 2.0f * left));
			sound.star(place, size * (0.5 + 0.6 * left));
			for (int i = 0; i < SPLINTERS; i++) {
				Vec3 way = WaterBlobs.onBall(i, SPLINTERS).add(Bolts.jitter(seed + i, 0.3)).normalize();
				double near = size * (0.3 + 1.7 * share);
				sound.bar(place.add(way.scale(near)), way, size * (0.3 + 0.7 * WaterBlobs.random(seed + i, 5)) * left + 0.02, 0.035);
			}
		}
	}
}
