package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.CloudDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the Cloud Dragon out of puffs. The body lies on the way the dragon has flown, so it winds through every
 * turn, and slow waves run along it. The neck and the head are ahead of the entity, where the rider sits.
 */
public final class CloudDragonEffect {
	private static final int RING_PUFFS = 9;
	/** Blocks between two rings of puffs along the body. */
	private static final float RING_STEP = 0.24f;
	private static final float NECK = 1.7f;
	private static final float GIRTH = 0.62f;
	private static final int GOLD = 0xFFC23D;
	private static final int PUPIL = 0x2B1D12;
	private static final int HORN = 0xE9CF94;
	/** The ridge on the back and the ends of the mane have a stronger mint than any other wind. */
	private static final int MINT = 0x6FD3C4;
	private static final double MOVED = 0.02;
	/** Degrees it banks for each degree it turns in a tick, and at most. */
	private static final float BANK = 4.5f;
	private static final float MOST_BANK = 34.0f;
	/** So far behind the rider it is level again. */
	private static final float LEVEL_BEHIND = 5.0f;
	/** The feet of the rider are so far above its skin, because the puffs are thick. */
	private static final double FEET = 0.16;
	private static final float HEAD_LIFT = 70.0f;
	private static final float HANDS_VIEW = 70.0f;

	private static final Map<CloudDragonEntity, Trail> TRAILS = new HashMap<>();

	private CloudDragonEffect() {
	}

	public static void reset() {
		TRAILS.clear();
	}

	/** Whether a player still holds the key and makes a dragon grow. */
	static boolean isGrowing(Player player) {
		return TRAILS.keySet().stream().anyMatch(dragon -> dragon.owner() == player && dragon.isHeld());
	}

	static boolean isSteering(Player player) {
		return TRAILS.keySet().stream().anyMatch(dragon -> dragon.owner() == player && !dragon.isHeld() && !dragon.hasPassenger(player));
	}

	static boolean isRiding(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof CloudDragonEntity;
	}

	/** Where the dragon of a rider flies, as the yaw of a body. */
	static float heading(Player rider) {
		Trail trail = trailOf(rider);
		return trail == null ? rider.getYRot() : trail.yaw;
	}

	/** Puts the rider on its back and lets them tilt and bank with it. */
	public static void turnBody(Entity rider, PoseStack pose, float bodyYaw, float partialTick) {
		Trail trail = trailOf(rider);
		if (trail == null || !(rider.getVehicle() instanceof CloudDragonEntity dragon)) {
			return;
		}
		// Around the middle of the dragon.
		pose.translate(0.0, CloudDragonEntity.MIDDLE - dragon.seat(), 0.0);
		pose.mulPose(Axis.YP.rotationDegrees(Mth.wrapDegrees(bodyYaw - Mth.rotLerp(partialTick, trail.oldYaw, trail.yaw))));
		pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, trail.oldClimb, trail.climb)));
		pose.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, trail.oldBank, trail.bank)));
		pose.translate(0.0, feet(CloudDragonEntity.scale(dragon.size(partialTick))), 0.0);
	}

	/** Above the middle of the dragon. */
	private static double feet(float scale) {
		return GIRTH * scale + FEET;
	}

	/** Lifts the head of the rider again, so that it looks where they do. */
	static Quaternionf headLevel(Entity rider) {
		Trail trail = trailOf(rider);
		return trail == null ? new Quaternionf() : new Quaternionf().rotationX(Mth.clamp(trail.climb, -HEAD_LIFT, HEAD_LIFT) * Mth.DEG_TO_RAD);
	}

	/** How much wider the view gets on it. */
	public static float fieldOfView(Entity rider) {
		return isRiding(rider) ? 1.12f : 1.0f;
	}

	@Nullable
	private static Trail trailOf(Entity rider) {
		// The figure in the inventory screen keeps its normal pose.
		return rider.getVehicle() instanceof CloudDragonEntity dragon
				&& !(Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) ? TRAILS.get(dragon) : null;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof CloudDragonEntity dragon) {
				Trail trail = TRAILS.computeIfAbsent(dragon, key -> new Trail(dragon));
				trail.tick(dragon);
				float scale = CloudDragonEntity.scale(dragon.size(1.0f));
				Spine spine = new Spine(dragon, trail, 1.0f);
				for (int i = 0; i < 2; i++) {
					// Bits of cloud that stay behind.
					Body body = new Body(spine, spine.length * WindFlecks.chance());
					WindFlecks.puff(body.skin(WindFlecks.chance() * Mth.TWO_PI, 1.1), body.ahead.scale(0.05), 0.14f * scale);
				}
				if (dragon.tickCount % 5 == 0 && !dragon.isHeld()) {
					WindFlecks.ring(new Body(spine, 0.6f * spine.length).middle, trail.ahead, 0.9f * scale, 9);
				}
			}
		}
	}

	public static void onRemoved(CloudDragonEntity dragon) {
		Trail trail = TRAILS.remove(dragon);
		if (trail == null || Minecraft.getInstance().level == null) {
			return;
		}
		Spine spine = new Spine(dragon, trail, 1.0f);
		for (int i = 0; i < 110; i++) {
			Body body = new Body(spine, Mth.lerp(i / 110.0f, -NECK, spine.length));
			Vec3 skin = body.skin(i * 2.399963, 0.9);
			WindFlecks.puff(skin, skin.subtract(body.middle).scale(0.12).add(body.ahead.scale(0.12)), 0.3f);
		}
		WindFlecks.ring(new Body(spine, 0.0f).middle, trail.ahead, 2.6f, 12);
	}

	public static void render(WorldRenderContext context) {
		if (TRAILS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		TRAILS.forEach((dragon, trail) -> {
			Spine spine = new Spine(dragon, trail, partialTick);
			if (dragon.getFirstPassenger() instanceof Player rider) {
				findGrips(context, spine, rider, partialTick);
			}
			WindPuffs wind = WindPuffs.at(buffers, dragon.position().add(0.0, 1.0, 0.0));
			drawBody(wind, spine);
			drawLegs(wind, spine);
			drawTail(wind, spine);
			drawHead(wind, spine);
		});
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	/** The antlers bend back into the hands of the rider. In first person those are where the view shows them. */
	private static void findGrips(WorldRenderContext context, Spine spine, Player rider, float partialTick) {
		Camera camera = context.camera();
		spine.ownEyes = !camera.isDetached() && camera.getEntity() == rider;
		Body seat = new Body(spine, 0.0f);
		for (int hand = 0; hand < 2; hand++) {
			if (spine.ownEyes) {
				Vector3f fist = BendingAnimations.viewFist(hand == 0);
				// The hands are drawn with a narrower view than the world.
				double wider = 1.0 / context.projectionMatrix().m11() / Math.tan(HANDS_VIEW * 0.5 * Mth.DEG_TO_RAD);
				spine.grips[hand] = camera.getPosition().add(new Vec3(camera.getLookVector()).scale(-fist.z))
						.add(new Vec3(camera.getLeftVector()).scale(-fist.x * wider)).add(new Vec3(camera.getUpVector()).scale(fist.y * wider));
			} else {
				Vec3 fist = BendingAnimations.dragonGrip(rider, partialTick, hand == 0);
				spine.grips[hand] = spine.seat.add(seat.side.scale(fist.x)).add(seat.up.scale(feet(spine.scale) + fist.y)).add(seat.ahead.scale(fist.z));
			}
		}
	}

	private static void drawBody(WindPuffs wind, Spine spine) {
		float step = RING_STEP * spine.scale;
		int rings = Mth.floor((spine.length + NECK * spine.scale) / step);
		for (int ring = 0; ring < rings; ring++) {
			Body body = new Body(spine, ring * step - NECK * spine.scale);
			float size = 0.1f * spine.scale + 0.42f * body.girth;
			for (int i = 0; i < RING_PUFFS; i++) {
				int seed = 100 + ring * 16 + i;
				double angle = (i + (ring % 2) * 0.5) * Mth.TWO_PI / RING_PUFFS;
				double high = Math.sin(angle);
				if (high < -0.35) {
					// A pale belly, in segments like the plates of a snake.
					wind.pale().alpha(ring % 3 == 0 ? 0.7f : 1.0f).tint(0xFFF6DE, 0.6f);
				} else {
					wind.alpha(1.0f).tint(MINT, (float) (0.12 + 0.3 * Math.max(0.0, high)));
					(WaterBlobs.random(seed, 3) < 0.4f ? wind.pale() : wind.deep()).alpha(1.0f);
				}
				wind.puff(body.skin(angle, 1.0), size * (0.85f + 0.3f * WaterBlobs.random(seed, 4)), seed);
			}
			// The ridge: a row of flames of cloud that lean back.
			float distance = ring * step - NECK * spine.scale;
			if (ring % 2 == 0 && ring * step > NECK * spine.scale * 0.4f && !(spine.ridden && distance > -1.1f && distance < 1.3f)) {
				float high = (0.34f + 0.12f * Mth.sin(ring * 1.3f)) * (0.35f + body.girth);
				Vec3 root = body.skin(Mth.HALF_PI, 1.05);
				wind.pale().alpha(1.0f).tint(MINT, 0.55f);
				wind.puff(root.add(body.up.scale(high * 0.4)), 0.2f * spine.scale * (0.4f + body.girth), 5000 + ring);
				wind.tint(MINT, 0.85f).puff(root.add(body.up.scale(high)).subtract(body.ahead.scale(high * 0.7)), 0.13f * spine.scale * (0.4f + body.girth), 5400 + ring);
			}
		}
		wind.tint(0, 0.0f).mixed().alpha(1.0f);
	}

	/** Two pairs of short legs that paddle through the air. */
	private static void drawLegs(WindPuffs wind, Spine spine) {
		for (int pair = 0; pair < 2; pair++) {
			Body body = new Body(spine, spine.length * (pair == 0 ? 0.16f : 0.56f));
			for (int side = -1; side <= 1; side += 2) {
				double swing = 0.4 * Math.sin(spine.age * 0.3 + pair * 1.7 + side);
				Vec3 hip = body.skin(side > 0 ? -0.55 : Math.PI + 0.55, 0.95);
				Vec3 down = body.up.scale(-0.75).add(body.side.scale(side * 0.55));
				Vec3 knee = hip.add(down.scale(0.55 * spine.scale)).add(body.ahead.scale((-0.25 + swing) * spine.scale));
				Vec3 foot = knee.add(body.up.scale(-0.3 * spine.scale)).add(body.ahead.scale((0.35 + swing * 0.5) * spine.scale));
				for (int i = 0; i < 8; i++) {
					float share = i / 7.0f;
					Vec3 at = share < 0.5f ? hip.lerp(knee, share * 2.0) : knee.lerp(foot, share * 2.0 - 1.0);
					wind.alpha(1.0f).tint(MINT, 0.25f).puff(at, Mth.lerp(share, 0.26f, 0.16f) * spine.scale, 6000 + pair * 100 + side * 20 + i);
				}
				for (int claw = -1; claw <= 1; claw++) {
					wind.alpha(1.0f).fleck(foot.add(body.ahead.scale(0.2 * spine.scale)).add(body.side.scale(claw * 0.13 * spine.scale))
							.add(body.up.scale(-0.08 * spine.scale)), 0.05f * spine.scale, HORN);
				}
			}
		}
		wind.tint(0, 0.0f);
	}

	/** The end opens into long wisps, like a brush. */
	private static void drawTail(WindPuffs wind, Spine spine) {
		Body body = new Body(spine, spine.length);
		for (int wisp = 0; wisp < 5; wisp++) {
			double angle = wisp * Mth.TWO_PI / 5.0 + 0.3;
			Vec3 out = body.side.scale(Math.cos(angle)).add(body.up.scale(Math.sin(angle)));
			for (int i = 0; i < 9; i++) {
				float share = i / 8.0f;
				double wave = 0.22 * share * Math.sin(spine.age * 0.35 - share * 4.0 + wisp);
				Vec3 at = body.middle.subtract(body.ahead.scale(1.7 * share * spine.scale)).add(out.scale(0.5 * Mth.sin(share * 2.6f) * spine.scale)).add(body.up.scale(wave));
				wind.pale().alpha(1.0f).tint(MINT, 0.2f + 0.6f * share).puff(at, 0.27f * (1.0f - 0.75f * share) * spine.scale, 6500 + wisp * 20 + i);
			}
		}
		wind.tint(0, 0.0f).mixed();
	}

	private static void drawHead(WindPuffs wind, Spine spine) {
		Body neck = new Body(spine, -NECK * spine.scale);
		float s = spine.scale * 1.12f;
		Vec3 ahead = neck.ahead;
		Vec3 up = neck.up;
		Vec3 side = neck.side;
		// Everything below is in blocks from the middle of the skull: to the right, up and ahead.
		Head head = (right, high, far) -> neck.middle.add(side.scale(right * s)).add(up.scale((high + 0.12) * s)).add(ahead.scale((far + 0.25) * s));
		float open = 0.16f + 0.1f * Mth.sin(spine.age * 0.13f);

		drawMane(wind, spine, head, s);
		for (int i = 0; i < 34; i++) {
			Vec3 out = WaterBlobs.onBall(i, 34);
			wind.alpha(1.0f).tint(MINT, out.y > 0.3 ? 0.3f : 0.1f);
			(i % 3 == 0 ? wind.deep() : wind.pale()).puff(head.at(out.x * 0.5, out.y * 0.42, out.z * 0.5), 0.27f * s, 7000 + i);
		}
		for (int i = 0; i < 9; i++) {
			float share = i / 8.0f;
			float wide = Mth.lerp(share, 0.36f, 0.24f);
			for (int row = -1; row <= 1; row++) {
				int seed = 7100 + i * 4 + row;
				// The upper jaw with a raised nose, and the lower one that hangs open.
				double nose = 0.12 * Math.max(0.0, share - 0.7) / 0.3 - 0.08 * Math.sin(share * Math.PI);
				wind.pale().tint(MINT, 0.12f).puff(head.at(row * wide, 0.02 + nose + (row == 0 ? 0.1 : 0.0), 0.4 + 0.95 * share), 0.21f * s, seed);
				if (i < 8) {
					wind.deep().tint(0xFFF6DE, 0.35f).puff(head.at(row * wide * 0.8, -0.26 - open * share * 1.5, 0.35 + 0.8 * share), 0.16f * s, seed + 60);
				}
			}
		}
		for (int right = -1; right <= 1; right += 2) {
			drawFace(wind, spine, head, s, right, open);
		}
		wind.tint(0, 0.0f).mixed().alpha(1.0f);
	}

	private static void drawFace(WindPuffs wind, Spine spine, Head head, float s, int right, float open) {
		// Brow, eye and nostril.
		for (int i = 0; i < 5; i++) {
			wind.pale().alpha(1.0f).tint(MINT, 0.75f).puff(head.at(right * (0.46 - 0.03 * i), 0.36 + 0.03 * Math.abs(i - 1), 0.52 - 0.14 * i), 0.13f * s, 7300 + right * 10 + i);
		}
		Vec3 eye = head.at(right * 0.56, 0.2, 0.42);
		wind.alpha(1.0f).fleck(eye, 0.125f * s, GOLD);
		wind.fleck(eye.add(head.at(right * 0.06, 0.0, 0.05).subtract(head.at(0.0, 0.0, 0.0))), 0.06f * s, PUPIL);
		wind.fleck(head.at(right * 0.17, 0.27, 1.38), 0.05f * s, PUPIL);
		// Fangs at the front of the upper jaw.
		wind.fleck(head.at(right * 0.24, -0.16, 1.22), 0.055f * s, 0xFFFFFF);
		wind.fleck(head.at(right * 0.24, -0.25, 1.22), 0.035f * s, 0xFFFFFF);
		// The antler sweeps back and has a second point. A rider holds on to its end.
		Vec3 grip = spine.grips[right > 0 ? 0 : 1];
		Vec3 pull = grip == null ? Vec3.ZERO : grip.subtract(head.at(right * 0.6, 1.02, -1.1));
		for (int i = 0; i < 30; i++) {
			float share = i / 29.0f;
			wind.fleck(head.at(right * (0.26 + 0.34 * share), 0.4 + 0.62 * Math.sin(share * 1.5), -0.1 - 1.0 * share).add(pull.scale(share * share)),
					Mth.lerp(share, 0.12f, 0.045f) * s, HORN);
			if (i < 10) {
				wind.fleck(head.at(right * (0.4 + 0.035 * i), 0.78 + 0.035 * i, -0.42 + 0.045 * i).add(pull.scale(0.16)), (0.08f - 0.004f * i) * s, HORN);
			}
		}
		// The long whisker trails behind in waves.
		for (int i = 0; i < 20; i++) {
			float share = i / 19.0f;
			double wave = share * 0.4 * Math.sin(spine.age * 0.28 - share * 6.0 + right);
			wind.pale().alpha(1.0f).tint(MINT, 0.5f * share).puff(head.at(right * (0.3 + 1.1 * Math.sin(share * 2.0)), 0.05 + wave, 1.25 - 2.9 * share),
					Mth.lerp(share, 0.1f, 0.05f) * s, 7500 + right * 40 + i);
		}
		// A beard below the lower jaw.
		for (int i = 0; i < 6; i++) {
			float share = i / 5.0f;
			wind.pale().tint(MINT, 0.3f + 0.5f * share).puff(head.at(right * 0.1, -0.45 - open - 0.35 * share, 0.85 - 0.55 * share + 0.06 * Math.sin(spine.age * 0.3 + i)),
					Mth.lerp(share, 0.17f, 0.07f) * s, 7700 + right * 10 + i);
		}
	}

	/** A thick collar of cloud that streams back from the skull. */
	private static void drawMane(WindPuffs wind, Spine spine, Head head, float s) {
		for (int lock = 0; lock < 13; lock++) {
			double angle = -0.55 + lock * (Math.PI + 1.1) / 12.0;
			boolean top = spine.ridden && Math.sin(angle) > 0.6;
			if (top && spine.ownEyes) {
				// The rider would have these in the face.
				continue;
			}
			for (int i = 0; i < (top ? 4 : 7); i++) {
				float share = i / 6.0f;
				double wave = 0.1 * share * Math.sin(spine.age * 0.32 - share * 3.0 + lock * 1.7);
				double out = 0.42 + 0.5 * Math.sin(share * 2.2) + wave;
				wind.alpha(1.0f).tint(MINT, 0.1f + 0.65f * share);
				(lock % 2 == 0 ? wind.pale() : wind.deep()).puff(head.at(Math.cos(angle) * out, Math.sin(angle) * out, -0.2 - 1.35 * share + 0.2 * (lock % 3) * share),
						Mth.lerp(share, 0.3f, 0.11f) * s, 8000 + lock * 10 + i);
			}
		}
	}

	@FunctionalInterface
	private interface Head {
		Vec3 at(double right, double up, double ahead);
	}

	/** Where the dragon has been and where it is heading. */
	private static final class Trail {
		/** The newest first. */
		private final List<Vec3> places = new ArrayList<>();
		private Vec3 ahead;
		private Vec3 oldAhead;
		/** The same as angles of a body in degrees: where to, how steep up, and how far it leans to the right. */
		private float yaw;
		private float oldYaw;
		private float climb;
		private float oldClimb;
		private float bank;
		private float oldBank;

		private Trail(CloudDragonEntity dragon) {
			places.add(dragon.position());
			ahead = dragon.owner() == null ? new Vec3(0.0, 0.0, 1.0) : Vec3.directionFromRotation(0.0f, dragon.owner().getYRot());
			oldAhead = ahead;
			turn();
			oldYaw = yaw;
		}

		private void turn() {
			if (ahead.horizontalDistance() > 0.1) {
				yaw = (float) (Mth.atan2(-ahead.x, ahead.z) * Mth.RAD_TO_DEG);
			}
			climb = (float) Math.asin(Mth.clamp(ahead.y, -1.0, 1.0)) * Mth.RAD_TO_DEG;
			bank += (Mth.clamp(Mth.wrapDegrees(yaw - oldYaw) * BANK, -MOST_BANK, MOST_BANK) - bank) * 0.25f;
		}

		private void tick(CloudDragonEntity dragon) {
			Vec3 way = dragon.position().subtract(places.getFirst());
			oldAhead = ahead;
			oldYaw = yaw;
			oldClimb = climb;
			oldBank = bank;
			if (way.length() < MOVED) {
				return;
			}
			ahead = ahead.lerp(way.normalize(), 0.4);
			ahead = ahead.length() < 0.05 ? way.normalize() : ahead.normalize();
			turn();
			places.addFirst(dragon.position());
			double length = 0.0;
			for (int i = 1; i < places.size(); i++) {
				length += places.get(i).distanceTo(places.get(i - 1));
				if (length > CloudDragonEntity.length(1.0f) + 3.0) {
					places.subList(i + 1, places.size()).clear();
				}
			}
		}
	}

	/** The line through the middle of the dragon at one moment. */
	private static final class Spine {
		private final Vec3 seat;
		private final Vec3 ahead;
		private final List<Vec3> places;
		/** How far each of the places is behind the rider. */
		private final float[] behind;
		private final float length;
		private final float scale;
		private final float age;
		private final boolean ridden;
		/** Degrees to the right, at the head. */
		private final float bank;
		/** Whether it is seen by its rider in first person. */
		private boolean ownEyes;
		/** Where the hands of the rider hold the antlers, the right one first. */
		private final Vec3[] grips = new Vec3[2];

		private Spine(CloudDragonEntity dragon, Trail trail, float partialTick) {
			Vec3 middle = new Vec3(0.0, CloudDragonEntity.MIDDLE, 0.0);
			seat = dragon.getPosition(partialTick).add(middle);
			ahead = trail.oldAhead.lerp(trail.ahead, partialTick).normalize();
			age = dragon.tickCount + partialTick;
			ridden = dragon.isVehicle();
			bank = Mth.lerp(partialTick, trail.oldBank, trail.bank);
			scale = CloudDragonEntity.scale(dragon.size(partialTick));
			places = new ArrayList<>();
			places.add(seat);
			for (int i = 1; i < trail.places.size(); i++) {
				places.add(trail.places.get(i).add(middle));
			}
			behind = new float[places.size()];
			for (int i = 1; i < behind.length; i++) {
				behind[i] = behind[i - 1] + (float) places.get(i).distanceTo(places.get(i - 1));
			}
			// At first there is only as much of it as has come out.
			length = Math.max(0.4f, Math.min(behind[behind.length - 1], CloudDragonEntity.length(dragon.size(partialTick))));
		}

		private Vec3 on(float distance) {
			if (distance <= 0.0f) {
				// The neck rises a little and then points ahead.
				float share = Math.min(1.0f, -distance / (NECK * scale));
				// With a rider it is stretched ahead, and in their own eyes so low that they can see over it.
				return seat.add(ahead.scale(-distance)).add(0.0, (ownEyes ? -0.45 : ridden ? 0.0 : 0.35) * scale * share * share * (3.0 - 2.0 * share), 0.0);
			}
			for (int i = 1; i < behind.length; i++) {
				if (behind[i] >= distance) {
					return places.get(i - 1).lerp(places.get(i), (distance - behind[i - 1]) / Math.max(1.0e-4f, behind[i] - behind[i - 1]));
				}
			}
			return places.getLast();
		}

		/** Without the corners that the steps between two ticks leave. */
		private Vec3 smooth(float distance) {
			return on(distance - 0.5f).add(on(distance)).add(on(distance + 0.5f)).scale(1.0 / 3.0);
		}
	}

	/** The body at one distance behind the rider: its middle, how thick it is and which way it points. */
	private static final class Body {
		private final Vec3 middle;
		private final Vec3 ahead;
		private final Vec3 up;
		private final Vec3 side;
		private final float girth;

		private Body(Spine spine, float distance) {
			Vec3 way = spine.smooth(distance - 0.3f).subtract(spine.smooth(distance + 0.3f));
			ahead = way.lengthSqr() < 1.0e-6 ? spine.ahead : way.normalize();
			Vec3 across = ahead.cross(new Vec3(0.0, 1.0, 0.0));
			Vec3 level = across.lengthSqr() < 1.0e-4 ? new Vec3(1.0, 0.0, 0.0) : across.normalize();
			Vec3 upright = level.cross(ahead);
			// The front banks into turns, and the rest follows.
			float bank = spine.bank * Mth.DEG_TO_RAD * (1.0f - Mth.clamp(distance / LEVEL_BEHIND, 0.0f, 1.0f));
			side = level.scale(Mth.cos(bank)).subtract(upright.scale(Mth.sin(bank)));
			up = upright.scale(Mth.cos(bank)).add(level.scale(Mth.sin(bank)));
			float share = Mth.clamp(distance / spine.length, 0.0f, 1.0f);
			// The waves start behind the rider, who sits still.
			double wave = 0.5 * Math.min(1.0, Math.max(0.0, distance - 1.0) / 3.0) * spine.scale;
			middle = spine.smooth(distance).add(up.scale(wave * Math.sin(distance * 0.75 - spine.age * 0.2)))
					.add(side.scale(wave * 0.8 * Math.sin(distance * 0.55 - spine.age * 0.16 + 1.0)));
			float neck = distance < 0.0f ? Mth.lerp(Math.min(1.0f, -distance / (NECK * spine.scale)), 1.0f, 0.72f) : 1.0f;
			girth = GIRTH * spine.scale * neck * (1.0f - 0.86f * (float) Math.pow(share, 1.7));
		}

		/** A place on the skin. The angle 0 is on its right side and a quarter turn on top. */
		private Vec3 skin(double angle, double out) {
			return middle.add(side.scale(Math.cos(angle) * girth * out)).add(up.scale(Math.sin(angle) * girth * out));
		}
	}
}
