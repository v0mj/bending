package com.elementalmod.client.bending;

import com.elementalmod.ability.Element;
import com.elementalmod.bending.WaterSources;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Shows the player's water coming back while bending mode is on. Open water nearby sends a stream to
 * the hand. Without any, small swarms gather out of the air, or out of the rain. In the hand the water
 * collects into a ball that grows with the meter. A held move grows out of the same ball.
 */
public final class RechargeEffect {
	private static final int SEARCH_INTERVAL_TICKS = 5;
	private static final int SWARM_INTERVAL_TICKS = 5;
	private static final int DRAW_TICKS = 30;
	private static final float RISE_SECONDS = 0.7f;
	private static final float DRAIN_SECONDS = 0.5f;
	private static final float FORM_SECONDS = 0.9f;
	private static final float ABSORB_SECONDS = 0.35f;
	private static final float FORM_SECONDS_HELD = 0.45f;
	/** Radius of the ball of a fully grown move, before the scale of the hand. */
	private static final float GROWN_RADIUS = 0.5f;
	/** Puffs that join the ball one after another while a move grows. */
	private static final int GROWN_PUFFS = 64;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Stream> STREAMS = new ArrayList<>();
	private static final List<Swarm> SWARMS = new ArrayList<>();

	@Nullable
	private static BlockPos source;
	private static int ticks;
	/** Ticks for which the hand still draws water after a move that took none from the meter. */
	private static int drawing;
	private static long lastFrame;
	private static float time;
	/** How far the ball in the hand has formed, 0 to 1. */
	private static float formed;
	/** How far the held move has grown, 0 to 1. Follows the server's steps smoothly. */
	private static float grown;
	@Nullable
	private static Vec3 ball;

	private RechargeEffect() {
	}

	public static void reset() {
		STREAMS.clear();
		SWARMS.clear();
		source = null;
		drawing = 0;
		formed = 0;
		grown = 0;
		ball = null;
	}

	/** Near water the meter stays full, but the water of a move still has to come from somewhere. */
	public static void onCast() {
		drawing = DRAW_TICKS;
	}

	/** The ball has left the hand. The next one forms from nothing. */
	public static void onReleased() {
		formed = 0;
		grown = 0;
	}

	private static boolean isHolding() {
		return ElementalModClient.charge() >= 0.0f;
	}

	/** Not while surfing, in octopus form or with tentacles: the water around the player already tells the story then. */
	private static boolean isRecharging() {
		return BendingMode.isActive() && BendingMode.element() == Element.WATER && !WaterSurfEffect.isSurfing(Minecraft.getInstance().player)
				&& !OctopusEffect.isAround(Minecraft.getInstance().player)
				&& !TentaclesEffect.isOn(Minecraft.getInstance().player)
				&& (ElementalModClient.bending().water() < ElementalModClient.bending().maxWater()
				|| !ElementalModClient.hasMeter(Element.WATER) && (drawing > 0 || isHolding()));
	}

	public static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.isPaused()) {
			return;
		}
		ticks++;
		drawing = Math.max(0, drawing - 1);
		boolean recharging = isRecharging();
		if (!recharging || player.isInWater()) {
			source = null;
		} else if (ticks % SEARCH_INTERVAL_TICKS == 0) {
			source = WaterSources.find(player, source);
		}

		STREAMS.stream().filter(stream -> !stream.source.equals(source)).forEach(stream -> stream.draining = true);
		if (source != null && STREAMS.stream().allMatch(stream -> stream.draining)) {
			STREAMS.add(new Stream(source, WaterSources.surface(player.level(), source)));
		}
		STREAMS.forEach(Stream::drip);
		if (isHolding() && ball != null && RANDOM.nextFloat() < grown) {
			if (BendingMode.element() == Element.WIND) {
				WindFlecks.lift(client.level, ball.add(spread(1.4), spread(0.6) - 0.3, spread(1.4)), new Vec3(spread(0.1), 0.06, spread(0.1)));
			} else {
				WaterDrops.drip(ball.add(spread(0.4), -0.2 * grown, spread(0.4)), Vec3.ZERO);
			}
		}
		if (source != null) {
			Vec3 surface = WaterSources.surface(player.level(), source);
			player.level().addParticle(ParticleTypes.SPLASH, surface.x + spread(0.9), surface.y + 0.05,
					surface.z + spread(0.9), 0.0, 0.0, 0.0);
		} else if (recharging && ticks % SWARM_INTERVAL_TICKS == 0) {
			SWARMS.add(new Swarm(player));
		}
	}

	public static void render(WorldRenderContext context) {
		long now = Util.getMillis();
		Minecraft client = Minecraft.getInstance();
		float seconds = client.isPaused() ? 0.0f : Math.min((now - lastFrame) / 1000.0f, 0.1f);
		lastFrame = now;
		if (client.player == null) {
			return;
		}
		time = (time + seconds) % 3600.0f;
		STREAMS.removeIf(stream -> !stream.advance(seconds));
		SWARMS.removeIf(swarm -> !swarm.advance(seconds));
		boolean recharging = isRecharging();
		boolean forming = recharging || isHolding();
		formed = Mth.clamp(formed + (forming ? seconds / (isHolding() ? FORM_SECONDS_HELD : FORM_SECONDS)
				: -seconds / ABSORB_SECONDS), 0.0f, 1.0f);
		grown += (Math.max(0.0f, ElementalModClient.charge()) - grown) * Math.min(1.0f, seconds * 10.0f);
		if (STREAMS.isEmpty() && SWARMS.isEmpty() && formed == 0.0f) {
			return;
		}

		Hand hand = Hand.of(client.player, context.camera(), context.tickCounter().getGameTimeDeltaPartialTick(true));
		MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
		if (BendingMode.element() == Element.WIND) {
			ball = hand.position;
			float size = hand.scale * Mth.lerp(grown, 0.17f, 0.62f) * formed;
			Vec3 toCamera = client.gameRenderer.getMainCamera().getPosition().subtract(ball);
			HomewindEffect.drawWheel(WindPuffs.at(buffers, ball), ball, toCamera, size, time, 77);
			buffers.endBatch(WindPuffs.RENDER_TYPE);
			return;
		}
		WaterBlobs water = WaterBlobs.at(buffers, hand.position);
		STREAMS.forEach(stream -> stream.draw(water, hand));
		SWARMS.forEach(swarm -> swarm.draw(water, hand));
		drawBall(water, hand, forming);
		ball = hand.position;
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	/** Puff after puff spirals in and joins the ball. When the meter is full, the hand pulls it in. */
	private static void drawBall(WaterBlobs water, Hand hand, boolean forming) {
		if (formed == 0.0f) {
			return;
		}
		int inner = 14;
		int puffs = inner + 34;
		float share = ElementalModClient.bending().water() / (float) ElementalModClient.bending().maxWater();
		float radius = hand.scale * Mth.lerp(grown, Mth.lerp(share, 0.075f, 0.135f), GROWN_RADIUS);
		// A full ball strains to be let go.
		radius *= 1.0f + 0.035f * Mth.sin(time * 13.0f) * Mth.clamp(grown * 8.0f - 7.0f, 0.0f, 1.0f);
		if (!forming) {
			radius *= formed;
		}
		for (int i = 0; i < puffs; i++) {
			float joined = forming ? Mth.clamp((formed - 0.62f * i / puffs) / 0.38f, 0.0f, 1.0f) : 1.0f;
			if (joined == 0.0f) {
				continue;
			}
			float away = 1.0f - joined;
			float bob = 0.12f * Mth.sin(time * 3.1f + i * 1.7f);
			// The first puffs make the heart of the ball, the others wrap around it.
			boolean heart = i < inner;
			double reach = radius * ((heart ? 0.42 : 0.88) + bob + 2.6 * away * away);
			Vec3 offset = (heart ? WaterBlobs.onBall(i, inner) : WaterBlobs.onBall(i - inner, puffs - inner)).yRot(time * 1.7f + away * 4.0f).zRot(0.35f).scale(reach);
			float size = radius * (0.3f + 0.2f * WaterBlobs.random(i, 7)) * (forming ? grow(joined) : formed);
			water.blob(hand.position.add(offset), size, i * 7 + 2);
		}
		for (int i = 0; i < GROWN_PUFFS && grown > 0.0f; i++) {
			float joined = Mth.clamp((grown - 0.8f * i / GROWN_PUFFS) / 0.2f, 0.0f, 1.0f);
			if (joined == 0.0f) {
				break;
			}
			float away = 1.0f - joined;
			double reach = radius * (0.97 + 0.09 * Mth.sin(time * 2.7f + i * 2.3f) + 1.6 * away * away);
			// Turns against the ball below it, which makes the water churn.
			Vec3 offset = WaterBlobs.onBall(i, GROWN_PUFFS).yRot(-time * 1.3f - away * 5.0f).zRot(-0.4f).scale(reach);
			water.blob(hand.position.add(offset), radius * (0.19f + 0.15f * WaterBlobs.random(i, 8)) * grow(joined), i * 11 + 500);
		}
		int drops = 5 + Math.round(9 * grown);
		for (int i = 0; i < drops; i++) {
			float angle = time * (2.4f + 0.3f * (i % 5)) + i * 1.257f;
			Vec3 offset = new Vec3(Mth.cos(angle), 0.55 * Mth.sin(time * 2.0f + i * 2.0f), Mth.sin(angle));
			water.drop(hand.position.add(offset.scale(radius * Mth.lerp(grown, 1.75f, 1.45f))), radius * Mth.lerp(grown, 0.13f, 0.07f) * formed, i + 90);
		}
	}

	/** Goes from 0 to 1 and shoots a little past it on the way, like a puff popping into place. */
	private static float grow(float share) {
		float rest = Mth.clamp(share, 0.0f, 1.0f) - 1.0f;
		return 1.0f + rest * rest * (2.7f * rest + 1.7f);
	}

	private static double spread(double width) {
		return (RANDOM.nextDouble() - 0.5) * width;
	}

	private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float t) {
		float rest = 1.0f - t;
		return a.scale(rest * rest * rest).add(b.scale(3 * rest * rest * t)).add(c.scale(3 * rest * t * t)).add(d.scale(t * t * t));
	}

	/**
	 * Where the water goes: over the visible hand in first person, or the hand of the body otherwise.
	 * A growing ball moves away from the hand, so it never covers the crosshair or the body.
	 */
	private record Hand(Vec3 position, Vec3 forward, Vec3 right, float scale) {
		static Hand of(LocalPlayer player, Camera camera, float partialTick) {
			float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0f : -1.0f;
			if (!camera.isDetached()) {
				Vec3 forward = new Vec3(camera.getLookVector());
				Vec3 up = new Vec3(camera.getUpVector());
				Vec3 right = new Vec3(camera.getLeftVector()).scale(-side);
				Vec3 position = camera.getPosition().add(forward.scale(Mth.lerp(grown, 0.85, 1.7)))
						.add(right.scale(Mth.lerp(grown, 0.66, 1.0))).add(up.scale(Mth.lerp(grown, -0.24, -0.18)));
				return new Hand(position, forward, right, 0.75f);
			}
			float yaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
			Vec3 forward = Vec3.directionFromRotation(0.0f, yaw);
			Vec3 right = new Vec3(-forward.z, 0.0, forward.x).scale(side);
			Vec3 position = player.getPosition(partialTick).add(forward.scale(Mth.lerp(grown, 0.5, 0.75)))
					.add(right.scale(Mth.lerp(grown, 0.42, 0.55))).add(0.0, Mth.lerp(grown, 1.0, 1.15), 0.0);
			return new Hand(position, forward, right, Mth.lerp(grown, 1.5f, 1.15f));
		}
	}

	/** One lasting stream from open water to the hand. It rises at first and drains out at the end. */
	private static final class Stream {
		private static final float PUFFS_PER_BLOCK = 8.0f;
		private static final int LAYERS = 3;
		/** Blocks per second. */
		private static final float SPEED = 3.4f;

		private final BlockPos source;
		private final Vec3 start;
		private boolean draining;
		private float head;
		private float tail;
		private float flow;
		private Function<Float, Vec3> path = share -> Vec3.ZERO;

		private Stream(BlockPos source, Vec3 start) {
			this.source = source;
			this.start = start;
		}

		private boolean advance(float seconds) {
			flow += seconds * SPEED * PUFFS_PER_BLOCK;
			head = Math.min(1.0f, head + seconds / RISE_SECONDS);
			if (draining) {
				tail += seconds / DRAIN_SECONDS;
			}
			return tail < head;
		}

		private void drip() {
			float share = RANDOM.nextFloat() * 0.85f;
			if (share > tail && share < head) {
				WaterDrops.drip(path.apply(share), Vec3.ZERO);
			}
		}

		private void draw(WaterBlobs water, Hand hand) {
			Vec3 toSource = start.subtract(hand.position);
			float distance = (float) toSource.length();
			Vec3 flat = new Vec3(toSource.x, 0.0, toSource.z).normalize();
			Vec3 across = new Vec3(-flat.z, 0.0, flat.x);

			// From ahead, the stream sweeps across the view in a wide curve. From behind, it swings around
			// the outside of the arm so it does not pass through the camera.
			float behind = (float) Math.max(0.0, -flat.dot(hand.forward));
			float ahead = (float) Math.max(0.0, flat.dot(hand.forward));
			Vec3 lift = start.subtract(toSource.scale(0.12)).add(0.0, 0.7 + 0.24 * distance, 0.0)
					.add(hand.right.scale(-0.22 * distance * ahead))
					.add(across.scale(0.35 * Mth.sin(time * 1.1f)));
			Vec3 arrive = hand.position
					.add(hand.right.scale(1.35 * behind - 0.95 * ahead))
					.add(flat.scale(0.25 * distance))
					.add(0.0, 0.22 + 0.12 * Mth.sin(time * 1.7f), 0.0);
			path = share -> {
				float middle = Mth.sin(share * Mth.PI);
				float wave = Mth.TWO_PI * (share * 1.6f - time * 0.9f);
				return curve(start, lift, arrive, hand.position, share)
						.add(across.scale(0.15 * middle * Mth.sin(wave)))
						.add(0.0, 0.12 * middle * Mth.cos(wave * 1.3f), 0.0);
			};

			// Every puff keeps its number while it travels, and with it its shade and size.
			int slots = Mth.clamp(Mth.ceil(distance * 1.35f * PUFFS_PER_BLOCK), 12, 90);
			int passed = Mth.floor(flow);
			for (int slot = 0; slot < slots; slot++) {
				float share = (slot + flow - passed) / slots;
				if (share < tail || share > head) {
					continue;
				}
				float thickness = Mth.lerp((float) Math.pow(share, 0.7), 0.2f, 0.075f * hand.scale)
						+ 0.12f * (float) Math.exp(-share * 18.0f);
				float tip = head < 1.0f ? Math.min(1.0f, (head - share) * 7.0f + 0.35f) : 1.0f;
				for (int layer = 0; layer < LAYERS; layer++) {
					int seed = (slot - passed) * LAYERS + layer;
					float angle = Mth.TWO_PI * WaterBlobs.random(seed, 3) + time * 2.0f;
					float out = thickness * 0.95f * WaterBlobs.random(seed, 4);
					Vec3 center = path.apply(share).add(across.scale(out * Mth.cos(angle))).add(0.0, out * Mth.sin(angle), 0.0);
					water.blob(center, thickness * tip * (0.5f + 0.5f * WaterBlobs.random(seed, 5)), seed);
				}
			}
		}
	}

	/** A few puffs that gather out of the air and fly to the hand one behind the other. */
	private static final class Swarm {
		private static final int PUFFS = 6;
		private static final float SPACING = 0.055f;

		private final Vec3 start;
		private final int seed = RANDOM.nextInt();
		private final float seconds = 0.9f + RANDOM.nextFloat() * 0.45f;
		private final float bend = (RANDOM.nextBoolean() ? 1.0f : -1.0f) * (0.5f + RANDOM.nextFloat() * 0.7f);
		private final float radius = 0.06f + RANDOM.nextFloat() * 0.035f;
		private float progress;

		private Swarm(LocalPlayer player) {
			// Mostly ahead of the player, where they can see it.
			float yaw = player.getYRot() + (float) spread(170.0);
			Vec3 direction = Vec3.directionFromRotation(0.0f, yaw);
			boolean rain = player.level().isRainingAt(player.blockPosition().above());
			double height = rain ? 3.4 + RANDOM.nextDouble() : 0.3 + RANDOM.nextDouble() * 2.0;
			start = player.position().add(direction.scale(1.9 + RANDOM.nextDouble() * 1.3)).add(0.0, height, 0.0);
		}

		private boolean advance(float delta) {
			progress += delta / seconds;
			return progress < 1.0f;
		}

		private void draw(WaterBlobs water, Hand hand) {
			Vec3 toHand = hand.position.subtract(start);
			Vec3 across = toHand.cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(bend);
			Vec3 first = start.add(toHand.scale(0.3)).add(across).add(0.0, 0.3, 0.0);
			Vec3 second = hand.position.subtract(toHand.scale(0.25)).add(across.scale(0.45));

			// Condenses in place at first, then speeds up as if pulled in.
			float moved = progress * progress * (1.0f + PUFFS * SPACING);
			float condensed = grow(progress * 4.0f);
			for (int i = 0; i < PUFFS; i++) {
				float share = moved - i * SPACING;
				if (share > 1.0f) {
					continue;
				}
				float waiting = Math.max(0.0f, -share) * 1.6f;
				Vec3 center = curve(start, first, second, hand.position, Math.max(0.0f, share))
						.add(WaterBlobs.onBall(i, PUFFS).scale(radius * 0.8 + waiting * 0.3));
				float near = Mth.lerp(Mth.clamp(share, 0.0f, 1.0f), 1.0f, 0.4f);
				water.blob(center, radius * near * condensed * (1.0f - 0.11f * i), seed + i);
			}
		}
	}
}
