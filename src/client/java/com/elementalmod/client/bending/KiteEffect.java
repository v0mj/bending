package com.elementalmod.client.bending;

import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindStrands;
import com.elementalmod.entity.KiteEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Draws the kite somebody hangs on: a diamond of wind behind them, a string to the owner's hand and a
 * tail with bows. It is drawn after all entities, because wind drawn first would hide them.
 */
public final class KiteEffect {
	private static final float FORM_TICKS = 9.0f;
	private static final int ROWS = 15;
	private static final int BOWS = 5;

	/** The kites that are in the world, and the players who fly them. */
	private static final Set<KiteEntity> KITES = new HashSet<>();
	private static final Set<Entity> OWNERS = new HashSet<>();

	private KiteEffect() {
	}

	public static void reset() {
		KITES.clear();
		OWNERS.clear();
	}

	public static boolean isFlying(Player player) {
		return OWNERS.contains(player);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		KITES.clear();
		OWNERS.clear();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof KiteEntity kite) {
				KITES.add(kite);
				if (!kite.isYanked()) {
					OWNERS.add(kite.owner());
				}
				Vec3 fall = kite.isYanked() ? new Vec3(0.0, -0.5, 0.0) : new Vec3(0.0, kite.tickCount < 12 ? 0.35 : 0.04, 0.0);
				for (int i = 0; i < (kite.tickCount < 12 ? 4 : 1); i++) {
					WindFlecks.lift(client.level, kite.position().add(WindFlecks.spread(1.8), WindFlecks.spread(0.8), WindFlecks.spread(1.8)), fall);
				}
			}
		}
	}

	public static void onRemoved(KiteEntity kite) {
		KITES.remove(kite);
		if (Minecraft.getInstance().level != null) {
			// Where the target is seen, not where the kite is, which lags behind.
			Vec3 place = kite.target() == null ? kite.position() : kite.target().position();
			Vec3 up = new Vec3(0.0, 1.0, 0.0);
			if (kite.isYanked()) {
				WindFlecks.burst(Minecraft.getInstance().level, place.add(0.0, 0.15, 0.0), up, 46, 0.42, 4.2f);
				WindFlecks.ring(place.add(0.0, 0.5, 0.0), up, 2.6f, 12);
			} else {
				WindFlecks.burst(Minecraft.getInstance().level, place.add(0.0, 1.0, 0.0), up, 14, 0.16, 1.6f);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (KITES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		for (KiteEntity kite : KITES) {
			LivingEntity target = kite.target();
			LivingEntity owner = kite.owner();
			if (target != null && owner != null) {
				Vec3 body = target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.55, 0.0);
				draw(WindStrands.at(buffers, body), kite, body, hand(owner, context.camera(), partialTick),
						0.85f + 0.65f * Math.max(target.getBbHeight(), 1.3f * target.getBbWidth()), kite.tickCount + partialTick);
			}
		}
		buffers.endBatch(WindStrands.RENDER_TYPE);
	}

	/** The hand that holds the string is up in the air, see the clip kite_stance. */
	private static Vec3 hand(LivingEntity owner, Camera camera, float partialTick) {
		float side = owner.getMainArm() == HumanoidArm.RIGHT ? 1.0f : -1.0f;
		if (owner == Minecraft.getInstance().player && !camera.isDetached()) {
			return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(0.9))
					.add(new Vec3(camera.getLeftVector()).scale(-0.42 * side)).add(new Vec3(camera.getUpVector()).scale(-0.1));
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot));
		return owner.getPosition(partialTick).add(ahead.scale(0.33)).add(new Vec3(-ahead.z, 0.0, ahead.x).scale(0.5 * side)).add(0.0, 1.76, 0.0);
	}

	private static void draw(WindStrands wind, KiteEntity kite, Vec3 body, Vec3 hand, float size, float age) {
		float time = age / 20.0f;
		int seed = kite.getId() * 211;
		float formed = BendingClip.smooth(age / FORM_TICKS);
		Vec3 away = body.subtract(hand);
		Vec3 flat = new Vec3(away.x, 0.0, away.z).normalize();
		// It leans back into the wind and rocks from side to side.
		float rock = 0.16f * Mth.sin(age * 0.11f + 1.2f);
		Vec3 side = new Vec3(-flat.z, 0.0, flat.x);
		Vec3 up = new Vec3(0.0, 1.0, 0.0).add(flat.scale(0.32)).normalize();
		Vec3 x = side.scale(Mth.cos(rock)).add(up.scale(Mth.sin(rock))).scale(size * formed);
		Vec3 y = up.scale(Mth.cos(rock)).subtract(side.scale(Mth.sin(rock))).scale(size * formed);
		Vec3 center = body.add(flat.scale(0.45));

		// The sail: rows of dashes that stream outward from the middle.
		for (int row = 0; row < ROWS; row++) {
			float height = Mth.lerp((row + 0.5f) / ROWS, -1.45f, 1.0f);
			float half = height > 0.25f ? 0.98f * (1.0f - height) / 0.75f : 0.98f * (height + 1.45f) / 1.7f;
			for (int way = -1; way <= 1; way += 2) {
				int direction = way;
				// Two tones in turn, like a kite sewn from four pieces.
				(height > 0.25f == direction > 0 ? wind.pale() : wind.deep()).alpha(0.85f).strand(share -> center.add(x.scale(direction * half * share))
								.add(y.scale(height + 0.05f * Mth.sin(share * 4.0f - age * 0.5f + height * 3.0f))).add(flat.scale(0.22 * share * share)),
						0.0f, 1.0f, 3, 0.18f * size * formed, time * 5.0f, seed + row * 70 + (way + 1) * 2000);
			}
		}
		// The frame around it and the cross inside.
		wind.pale();
		Vec3[] corners = {y.scale(1.0), x.scale(0.98).add(y.scale(0.25)).add(flat.scale(0.22)), y.scale(-1.45), x.scale(-0.98).add(y.scale(0.25)).add(flat.scale(0.22))};
		for (int i = 0; i < 4; i++) {
			line(wind, center.add(corners[i]), center.add(corners[(i + 1) % 4]), 8, 0.22f * formed, time * 7.0f, seed + 5000 + i * 300);
		}
		line(wind, center.add(corners[2]), center.add(corners[0]), 8, 0.13f * formed, time * 6.0f, seed + 6500);
		wind.mixed();

		drawTail(wind, center.add(corners[2]), x, flat, size * formed, age, kite.isYanked(), seed + 7000);
		drawString(wind, hand, center, time, formed, seed + 8000);
	}

	private static void line(WindStrands wind, Vec3 from, Vec3 to, int dashes, float width, float flow, int seed) {
		wind.alpha(1.0f).strand(share -> from.lerp(to, share), 0.0f, 1.0f, dashes, width, flow, seed);
	}

	/** Hangs down, waves, and flies up while the kite is yanked down. */
	private static void drawTail(WindStrands wind, Vec3 start, Vec3 x, Vec3 flat, float size, float age, boolean yanked, int seed) {
		Vec3 side = x.normalize();
		WindStrands.Path path = share -> start.add(0.0, (yanked ? 2.6 : -1.7) * share * size, 0.0).add(flat.scale(0.9 * share * share * size))
				.add(side.scale(0.34 * size * share * Mth.sin(share * 7.5f - age * 0.32f)));
		wind.alpha(1.0f).strand(path, 0.0f, 1.0f, 12, 0.08f * size, age * 0.4f, seed);
		for (int bow = 1; bow <= BOWS; bow++) {
			Vec3 knot = path.at(bow / (float) BOWS);
			float flutter = 0.09f * Mth.sin(age * 0.7f + bow);
			for (int way = -1; way <= 1; way += 2) {
				wind.dash(knot, knot.add(side.scale(way * 0.24 * size)).add(0.0, 0.1 * size + way * flutter, 0.0), 0.19f * size, seed + 100 + bow * 2 + way);
			}
		}
	}

	private static void drawString(WindStrands wind, Vec3 hand, Vec3 kite, float time, float formed, int seed) {
		double length = hand.distanceTo(kite);
		int dashes = Mth.clamp((int) (length * 2.6), 8, 60);
		for (int twist = 0; twist < 2; twist++) {
			float phase = twist * Mth.PI;
			wind.alpha(1.0f - 0.35f * twist).strand(share -> {
				float middle = Mth.sin(share * Mth.PI);
				float angle = phase + share * (float) length * 1.6f - time * 6.0f;
				return hand.lerp(kite, share).add(0.06 * middle * Mth.cos(angle), 0.06 * middle * Mth.sin(angle) - 0.05 * length * middle, 0.06 * middle * Mth.sin(angle));
			}, 0.0f, formed, dashes, 0.06f, time * 16.0f, seed + 700 * twist);
		}
	}
}
