package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.PhoenixEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Draws the Phoenix out of flames: a slim body with a bent neck and a crest, wide wings whose feathers are
 * white hot in front and cool down toward their tips, and three long tail feathers that trail behind.
 */
public final class PhoenixEffect {
	private static final int LIGHT = 15;
	private static final int BODY_RINGS = 9;
	private static final int RING_PUFFS = 7;
	private static final int FEATHERS = 13;
	private static final int TAIL_PUFFS = 22;
	private static final float SPAN = 2.5f;
	private static final int WAY_TICKS = 24;

	private static final Map<PhoenixEntity, Bird> BIRDS = new HashMap<>();

	private PhoenixEffect() {
	}

	public static void reset() {
		BIRDS.clear();
	}

	/** Whether a player still holds the key and makes a phoenix grow. */
	static boolean isGrowing(Player player) {
		return BIRDS.keySet().stream().anyMatch(bird -> bird.owner() == player && bird.isHeld() && !bird.isRemoved());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof PhoenixEntity phoenix) {
				Bird bird = BIRDS.computeIfAbsent(phoenix, Bird::new);
				bird.tick(phoenix);
				PhoenixEntity.State state = phoenix.state();
				if (state != bird.state) {
					bird.state = state;
					if (state == PhoenixEntity.State.BURST) {
						burst(client.level, phoenix);
					} else if (state == PhoenixEntity.State.REBIRTH) {
						rebirth(client.level, phoenix);
					}
				}
				if (isOver(state)) {
					GhostLights.remove(phoenix);
				} else {
					trail(phoenix, bird);
					GhostLights.put(phoenix, BlockPos.containing(phoenix.position()), LIGHT);
				}
			}
		}
	}

	private static boolean isOver(PhoenixEntity.State state) {
		return state == PhoenixEntity.State.BURST || state == PhoenixEntity.State.REBIRTH;
	}

	/** Loose flames that the wings and the tail leave behind. */
	private static void trail(PhoenixEntity phoenix, Bird bird) {
		Frame frame = new Frame(phoenix, bird, 1.0f);
		boolean dives = phoenix.state() == PhoenixEntity.State.DIVING;
		for (int i = 0; i < (dives ? 12 : 3); i++) {
			int side = Flames.chance() < 0.5f ? -1 : 1;
			float along = 0.2f + 0.8f * Flames.chance();
			Vec3 place = dives ? frame.at(Flames.spread(0.6), Flames.spread(0.6), Flames.spread(1.6)) : frame.wing(side, along).add(frame.ahead.scale(-0.5 * frame.scale));
			Flames.flame(place, frame.ahead.scale(dives ? 0.12 : 0.04).add(0.0, -0.015, 0.0), (dives ? 0.42f : 0.2f) * frame.scale * (0.6f + 0.6f * Flames.chance()),
					9 + (int) (9 * Flames.chance()), phoenix.isBlue());
		}
		if (Flames.chance() < 0.6f) {
			Flames.spark(frame.at(Flames.spread(3.0), 0.0, -0.6), new Vec3(Flames.spread(0.06), 0.0, Flames.spread(0.06)), phoenix.isBlue());
		}
		if (phoenix.isHeld()) {
			// It grows out of the fire that is drawn to it.
			for (int i = 0; i < 4; i++) {
				Vec3 out = WaterBlobs.onBall((int) (Flames.chance() * 50), 50);
				Vec3 from = frame.middle.add(out.scale(1.8 * frame.scale));
				Flames.flame(from, frame.middle.subtract(from).scale(0.1), 0.2f, 8, phoenix.isBlue());
			}
		}
	}

	private static void burst(ClientLevel level, PhoenixEntity phoenix) {
		float size = phoenix.size(1.0f);
		Vec3 end = phoenix.end();
		boolean blue = phoenix.isBlue();
		float radius = (float) PhoenixEntity.burst(size);
		Flames.burst(level, end.add(0.0, 0.4, 0.0), 150 + Math.round(120 * size), radius * 0.95f, blue);
		Flames.ring(end.add(0.0, 0.25, 0.0), new Vec3(0.0, 1.0, 0.0), radius * 1.25f, 54 + Math.round(20 * size), blue);
		Flames.ring(end.add(0.0, 0.6, 0.0), new Vec3(0.0, 1.0, 0.0), radius * 0.8f, 40, blue);
		// Its feathers fly up once more, like two wings.
		for (int i = 0; i < 90; i++) {
			int side = i % 2 == 0 ? 1 : -1;
			double along = Flames.chance();
			Vec3 out = new Vec3(side * (0.15 + 0.5 * along), 0.55 * Math.sin(along * Math.PI * 0.75) + 0.1, 0.0).yRot(-phoenix.getId());
			Flames.flame(end.add(0.0, 0.5, 0.0), out.scale(radius * 0.2 * (0.7 + 0.5 * Flames.chance())), 0.26f + 0.3f * Flames.chance(), 14 + (int) (12 * Flames.chance()), blue);
		}
		for (int i = 0; i < 30; i++) {
			Flames.smoke(end.add(Flames.spread(radius * 1.2), 0.4 + 1.6 * Flames.chance(), Flames.spread(radius * 1.2)), new Vec3(0.0, 0.08, 0.0), 0.7f);
		}
		for (int i = 0; i < 16; i++) {
			level.addParticle(ParticleTypes.LAVA, end.x, end.y + 0.4, end.z, 0.0, 0.0, 0.0);
		}
	}

	/** The fire of the bird winds up around its owner. */
	private static void rebirth(ClientLevel level, PhoenixEntity phoenix) {
		Vec3 end = phoenix.end();
		boolean blue = phoenix.isBlue();
		for (int i = 0; i < 110; i++) {
			float share = i / 110.0f;
			double angle = share * 21.0 + (i % 2) * Math.PI;
			Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
			Flames.flame(end.add(out.scale(0.95 - 0.3 * share)).add(0.0, 2.6 * share, 0.0), out.yRot(1.2f).scale(0.16).add(0.0, 0.1 + 0.12 * share, 0.0),
					0.15f + 0.14f * Flames.chance(), 9 + (int) (12 * share), blue);
		}
		Flames.ring(end.add(0.0, 0.2, 0.0), new Vec3(0.0, 1.0, 0.0), 5.0f, 60, blue);
		Flames.ring(end.add(0.0, 1.1, 0.0), new Vec3(0.0, 1.0, 0.0), 3.6f, 44, blue);
		for (int side = -1; side <= 1; side += 2) {
			// Its wings open once behind them, with long feathers that hang down from the arm.
			for (int feather = 0; feather < 15; feather++) {
				float along = feather / 14.0f;
				double length = 0.7 + 1.5 * Math.sin(0.5 + along * 2.1);
				for (int i = 0; i < 7; i++) {
					float down = i / 6.0f;
					Vec3 place = new Vec3(side * (0.35 + 3.0 * along + 0.7 * along * down), 1.5 + 1.7 * Math.sin(along * 2.0) - length * down, -0.55).yRot(-phoenix.owner().yBodyRot * Mth.DEG_TO_RAD);
					Flames.flame(end.add(place), new Vec3(0.0, 0.018 + 0.02 * along, 0.0), 0.36f - 0.17f * down, 17 + (int) (9 * Flames.chance()) - Math.round(6 * down), blue);
				}
			}
		}
		Flames.burst(level, end.add(0.0, 0.6, 0.0), 24, 2.4f, blue);
	}

	public static void onRemoved(PhoenixEntity phoenix) {
		GhostLights.remove(phoenix);
		Bird bird = BIRDS.remove(phoenix);
		if (bird == null || Minecraft.getInstance().level == null || isOver(phoenix.state())) {
			return;
		}
		Frame frame = new Frame(phoenix, bird, 1.0f);
		for (int i = 0; i < 70; i++) {
			int side = i % 2 == 0 ? 1 : -1;
			Flames.flame(frame.wing(side, Flames.chance()), Flames.spread3(0.05).add(0.0, 0.03, 0.0), 0.24f * frame.scale, 10 + (int) (14 * Flames.chance()), phoenix.isBlue());
		}
		Flames.smoke(frame.middle, new Vec3(0.0, 0.04, 0.0), 0.9f);
	}

	public static void render(WorldRenderContext context) {
		if (BIRDS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		BIRDS.forEach((phoenix, bird) -> {
			if (!isOver(phoenix.state()) && bird.way.size() > 1) {
				Frame frame = new Frame(phoenix, bird, partialTick);
				fire.blue(phoenix.isBlue()).alpha(1.0f);
				drawTail(fire, frame, bird, partialTick);
				drawWing(fire, frame, -1);
				drawWing(fire, frame, 1);
				drawBody(fire, frame);
				drawHead(fire, frame);
			}
		});
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	/** Slim at both ends and pale below, where the fire is hottest. */
	private static void drawBody(FirePuffs fire, Frame frame) {
		for (int ring = 0; ring < BODY_RINGS; ring++) {
			float share = ring / (BODY_RINGS - 1.0f);
			double thick = 0.09 + 0.27 * Math.sin(Math.PI * (0.16 + 0.74 * share));
			for (int i = 0; i < RING_PUFFS; i++) {
				double angle = (i + 0.5 * (ring % 2)) * Mth.TWO_PI / RING_PUFFS;
				float heat = (float) (0.74 - 0.17 * Math.sin(angle) + 0.07 * Math.sin(frame.ticks * 0.4 + ring * 1.3 + i));
				fire.flame(frame.at(Math.cos(angle) * thick, Math.sin(angle) * thick, 0.62 - 1.35 * share), 0.21f * frame.scale, heat, 400 + ring * 10 + i);
			}
		}
	}

	private static void drawHead(FirePuffs fire, Frame frame) {
		double nod = 0.05 * Math.sin(frame.ticks * 0.17);
		double stretch = frame.folded;
		Vec3 crown = Vec3.ZERO;
		for (int i = 0; i <= 7; i++) {
			// The neck bends up and then ahead. In a dive it is straight.
			float share = i / 7.0f;
			double up = Mth.lerp(stretch, 0.1 + 0.5 * Math.sin(share * 1.8), 0.06) + nod * share;
			double out = Mth.lerp(stretch, 0.55 + 0.5 * share, 0.6 + 0.85 * share);
			crown = new Vec3(0.0, up, out);
			fire.flame(frame.at(0.0, up, out), (0.24f - 0.08f * share) * frame.scale, 0.78f + 0.06f * share, 520 + i);
		}
		for (int i = 0; i < 9; i++) {
			Vec3 ball = WaterBlobs.onBall(i, 9).scale(0.13);
			fire.flame(frame.at(ball.x, crown.y + 0.04 + ball.y, crown.z + 0.1 + ball.z), 0.15f * frame.scale, 0.84f, 540 + i);
		}
		// The beak, bent down at its end.
		for (int i = 0; i < 4; i++) {
			fire.puff(frame.at(0.0, crown.y + 0.02 - 0.018 * i * i, crown.z + 0.27 + 0.085 * i), (0.085f - 0.016f * i) * frame.scale, 0.99f, 560 + i);
		}
		for (int side = -1; side <= 1; side += 2) {
			fire.spark(frame.at(side * 0.145, crown.y + 0.09, crown.z + 0.18), 0.062f * frame.scale, 0.99f);
			fire.spark(frame.at(side * 0.175, crown.y + 0.09, crown.z + 0.195), 0.032f * frame.scale, 0.05f);
		}
		// The crest: three feathers that blow back.
		for (int feather = 0; feather < 3; feather++) {
			for (int i = 0; i < 6; i++) {
				float share = i / 5.0f;
				double wave = 0.05 * Math.sin(frame.ticks * 0.45 + feather + share * 3.0) * share;
				fire.flame(frame.at((feather - 1) * (0.06 + 0.16 * share) + wave, crown.y + 0.16 + 0.34 * share - 0.16 * share * share * feather, crown.z + 0.02 - 0.5 * share),
						(0.12f - 0.07f * share) * frame.scale, 0.93f - 0.42f * share, 580 + feather * 8 + i);
			}
		}
	}

	/** Every feather begins at the arm of the wing and reaches back. Those at the end are the longest. */
	private static void drawWing(FirePuffs fire, Frame frame, int side) {
		for (int feather = 0; feather < FEATHERS; feather++) {
			float along = (feather + 0.6f) / FEATHERS;
			Vec3 root = frame.wing(side, along);
			fire.flame(root, (0.25f - 0.08f * along) * frame.scale, 0.92f, 700 + feather);
			fire.flame(frame.wing(side, along - 0.5f / FEATHERS), (0.24f - 0.08f * along) * frame.scale, 0.86f, 720 + feather);
			double length = (0.62 + 0.75 * along * along + 0.12 * Math.sin(feather * 2.0)) * (1.0 - 0.25 * frame.folded);
			// The outer ones spread like fingers.
			Vec3 way = frame.ahead.scale(-1.0 + 0.62 * along * along * (1.0 - frame.folded)).add(frame.right.scale(side * 0.95 * along * along * (1.0 - frame.folded)))
					.add(frame.up.scale(-0.2 - 0.32 * frame.beat * along)).normalize();
			int count = 5 + (feather > FEATHERS / 2 ? 2 : 0);
			for (int i = 1; i <= count; i++) {
				float share = i / (float) count;
				float flicker = 0.05f * Mth.sin(frame.ticks * 0.6f + feather * 1.1f - share * 4.0f);
				fire.flame(root.add(way.scale(length * share * frame.scale)).add(frame.up.scale(flicker * share * frame.scale)),
						(0.23f - 0.13f * share) * frame.scale, 0.88f - 0.55f * share + flicker, 800 + feather * 10 + i);
			}
			if (feather % 2 == 0) {
				// A second, shorter row lies on top.
				for (int i = 1; i <= 3; i++) {
					float share = i / 3.0f;
					fire.flame(root.add(way.scale(0.46 * length * share * frame.scale)).add(frame.up.scale(0.09 * frame.scale)), (0.17f - 0.06f * share) * frame.scale,
							0.97f - 0.25f * share, 960 + feather * 5 + i);
				}
			}
		}
	}

	/** Three long feathers that lie on the way the bird has flown, each with a bright eye at its end. */
	private static void drawTail(FirePuffs fire, Frame frame, Bird bird, float partialTick) {
		for (int feather = -1; feather <= 1; feather++) {
			float length = (feather == 0 ? 3.1f : 2.5f) * frame.scale;
			for (int i = 0; i < TAIL_PUFFS; i++) {
				float share = i / (TAIL_PUFFS - 1.0f);
				Vec3 straight = frame.at(feather * (0.08 + 0.42 * share), 0.0, -0.66 - share * length / frame.scale);
				Vec3 behind = bird.behind(0.7f * frame.scale + share * length, partialTick).add(frame.right.scale(feather * (0.08 + 0.42 * share) * frame.scale));
				double wave = Math.sin(frame.ticks * 0.24 - share * 5.0 + feather * 1.4) * 0.2 * share;
				Vec3 place = straight.lerp(behind, 0.75).add(frame.up.scale(wave * frame.scale));
				fire.flame(place, (0.2f - 0.11f * share) * frame.scale, 0.84f - 0.46f * share, 1100 + feather * 40 + i);
				if (i == TAIL_PUFFS - 1) {
					fire.flame(place, 0.24f * frame.scale, 0.5f, 1240 + feather);
					fire.flame(place.add(frame.up.scale(0.04 * frame.scale)), 0.13f * frame.scale, 0.99f, 1250 + feather);
				}
			}
		}
	}

	/** Where the bird is at one moment, which way it looks and how it holds its wings. */
	private static final class Frame {
		private final Vec3 middle;
		private final Vec3 ahead;
		private final Vec3 right;
		private final Vec3 up;
		private final float scale;
		private final float ticks;
		/** Above 0 the wings are up, and below 0 down. */
		private final double beat;
		/** 0 for open wings, 1 when they are laid back for a dive. */
		private final double folded;

		private Frame(PhoenixEntity phoenix, Bird bird, float partialTick) {
			ticks = phoenix.tickCount + partialTick;
			scale = PhoenixEntity.scale(phoenix.size(partialTick)) * (0.25f + 0.75f * BendingClip.smooth(ticks / 14.0f));
			middle = phoenix.getPosition(partialTick);
			ahead = bird.oldAhead.lerp(bird.ahead, partialTick).normalize();
			float roll = Mth.lerp(partialTick, bird.oldRoll, bird.roll);
			Vec3 flat = ahead.cross(new Vec3(0.0, 1.0, 0.0));
			flat = flat.lengthSqr() < 1.0e-4 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize();
			Vec3 above = flat.cross(ahead);
			right = flat.scale(Mth.cos(roll)).add(above.scale(-Mth.sin(roll)));
			up = above.scale(Mth.cos(roll)).add(flat.scale(Mth.sin(roll)));
			folded = Mth.lerp(partialTick, bird.oldFolded, bird.folded);
			// The wings go down fast and come up slowly.
			float phase = ticks * 0.23f;
			beat = (Math.sin(phase) + 0.28 * Math.sin(2.0 * phase + 0.6)) * (1.0 - folded);
		}

		/** A place to the right, up and ahead of the middle, for a bird of normal size. */
		private Vec3 at(double toRight, double toUp, double toFront) {
			return middle.add(right.scale(toRight * scale)).add(up.scale(toUp * scale)).add(ahead.scale(toFront * scale));
		}

		/** The front edge of a wing, from the shoulder at 0 to the tip at 1. The outer part follows the inner one. */
		private Vec3 wing(int side, float along) {
			double out = SPAN * along;
			double inner = Math.min(along, 0.42f) / 0.42;
			double outer = Math.max(0.0f, along - 0.42f) / 0.58;
			double bend = Math.sin(ticks * 0.23 - 0.9) * (1.0 - folded);
			double high = 0.16 + 0.62 * beat * inner + (0.55 * beat + 0.6 * bend) * outer;
			// The elbow is ahead, and the tip behind it.
			double front = 0.32 + 0.34 * Math.sin(Math.min(1.0, along * 1.25) * Math.PI) - 0.42 * outer * outer;
			return at(side * Mth.lerp(folded, 0.16 + out * (1.0 - 0.1 * Math.abs(beat) * outer), 0.2 + 0.42 * Math.sin(along * 2.4)), Mth.lerp(folded, high, 0.18), Mth.lerp(folded, front, 0.4 - 1.9 * along));
		}
	}

	private static final class Bird {
		private PhoenixEntity.State state = PhoenixEntity.State.CIRCLING;
		/** Where it was, the latest first. */
		private final Deque<Vec3> way = new ArrayDeque<>();
		private Vec3 ahead;
		private Vec3 oldAhead;
		private float roll;
		private float oldRoll;
		private double folded;
		private double oldFolded;

		private Bird(PhoenixEntity phoenix) {
			ahead = phoenix.owner() == null ? new Vec3(0.0, 0.0, 1.0) : phoenix.owner().getLookAngle();
			oldAhead = ahead;
		}

		private void tick(PhoenixEntity phoenix) {
			Vec3 place = phoenix.position();
			Vec3 moved = way.isEmpty() ? Vec3.ZERO : place.subtract(way.peekFirst());
			way.addFirst(place);
			while (way.size() > WAY_TICKS) {
				way.removeLast();
			}
			oldAhead = ahead;
			oldRoll = roll;
			oldFolded = folded;
			boolean dives = phoenix.state() == PhoenixEntity.State.DIVING;
			folded = Mth.clamp(folded + (dives ? 0.2 : -0.12), 0.0, 1.0);
			if (moved.length() > 0.03) {
				Vec3 wish = moved.normalize();
				Vec3 before = ahead;
				ahead = ahead.lerp(wish, dives ? 0.5 : 0.35);
				ahead = ahead.lengthSqr() < 1.0e-4 ? wish : ahead.normalize();
				// It leans into the curve.
				double turn = before.x * ahead.z - before.z * ahead.x;
				roll += (float) ((Mth.clamp(turn * 5.0, -0.8, 0.8) - roll) * 0.2);
			}
		}

		/** A place on the way it has flown, so many blocks back. */
		private Vec3 behind(float distance, float partialTick) {
			Iterator<Vec3> places = way.iterator();
			Vec3 last = places.next();
			Vec3 before = places.next();
			Vec3 from = before.lerp(last, partialTick);
			Vec3 to = before;
			double left = distance;
			while (true) {
				double step = from.distanceTo(to);
				if (step >= left && step > 1.0e-5) {
					return from.lerp(to, left / step);
				}
				left -= step;
				from = to;
				if (!places.hasNext()) {
					return from.subtract(ahead.scale(left));
				}
				to = places.next();
			}
		}
	}
}
