package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.TentaclesEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws the tentacles on a player's back. At rest they arch out behind and come forward past the
 * shoulders, two high and two low. One that grabs shoots out to its target and coils around it.
 */
public final class TentaclesEffect {
	/** Steps along the arch, and then around the target. */
	private static final int ARCH_STEPS = 24;
	private static final int COIL_STEPS = 16;
	private static final int STEPS = ARCH_STEPS + COIL_STEPS;
	private static final float COIL_TURNS = 1.75f;
	private static final float COIL_TICKS = 5.0f;
	private static final float RELEASE_TICKS = 10.0f;
	/** For how long a tentacle swings after someone it has thrown. */
	private static final int FOLLOW_TICKS = 2;
	private static final float SPROUT_TICKS = 11.0f;
	/** Blocks between two slices of water, and how fast these travel to the tip in blocks per second. */
	private static final float SPACING = 0.1f;
	private static final float FLOW_SPEED = 1.3f;
	private static final float CLOSE_LIMIT = 0.13f;
	/** Thinner for the player's own eyes, which are right between the tentacles. */
	private static final float OWN_CLOSE_LIMIT = 0.1f;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final Map<TentaclesEntity, Form> FORMS = new HashMap<>();

	private TentaclesEffect() {
	}

	public static void reset() {
		FORMS.clear();
	}

	public static boolean isOn(@Nullable Entity entity) {
		return entity != null && FORMS.keySet().stream().anyMatch(tentacles -> tentacles.owner() == entity);
	}

	/** Whether any of a player's tentacles reaches for someone or holds them. */
	static boolean isHolding(Entity entity) {
		return FORMS.values().stream().anyMatch(form -> form.entity.owner() == entity
				&& Arrays.stream(form.tentacles).anyMatch(tentacle -> tentacle.target != null && tentacle.released == 0));
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof TentaclesEntity tentacles) {
				FORMS.computeIfAbsent(tentacles, Form::new).tick();
			}
		}
	}

	public static void onRemoved(TentaclesEntity tentacles) {
		Form form = FORMS.remove(tentacles);
		if (form != null) {
			form.collapse();
		}
	}

	public static void render(WorldRenderContext context) {
		if (FORMS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FORMS.values().forEach(form -> form.draw(buffers, partialTick));
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	private static float thickness(float share) {
		return Mth.lerp((float) Math.pow(share, 0.9), 0.25f, 0.115f);
	}

	private static float smooth(float share) {
		float t = Mth.clamp(share, 0.0f, 1.0f);
		return t * t * (3.0f - 2.0f * t);
	}

	private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float t) {
		float rest = 1.0f - t;
		return a.scale(rest * rest * rest).add(b.scale(3 * rest * rest * t)).add(c.scale(3 * rest * t * t)).add(d.scale(t * t * t));
	}

	private static final class Tentacle {
		@Nullable
		private LivingEntity target;
		/** Ticks since it reached out, and since it let go. */
		private int held;
		private int released = (int) RELEASE_TICKS;
		private Vec3 aim = Vec3.ZERO;
		private Vec3 oldAim = Vec3.ZERO;
		private float width;
		private float height;

		private void tick(@Nullable LivingEntity now) {
			if (now != null && now != target) {
				target = now;
				held = 0;
				released = 0;
				aim = now.getBoundingBox().getCenter();
				width = now.getBbWidth();
				height = now.getBbHeight();
			} else if (now != null) {
				held++;
			} else {
				released++;
			}
			oldAim = aim;
			if (target != null && !target.isRemoved() && (now != null || released <= FOLLOW_TICKS)) {
				aim = target.getBoundingBox().getCenter();
			}
			if (released >= RELEASE_TICKS) {
				target = null;
			}
		}

		/** How far a part of it has gone over from the resting shape to the grab. The tip comes last. */
		private float reach(float share, float partialTick) {
			if (target == null) {
				return 0.0f;
			}
			float out = smooth((held + partialTick) / TentaclesEntity.GRAB_TICKS * 1.5f - 0.5f * share);
			return released == 0 ? out : out * (1.0f - smooth((released - 1 + partialTick) / RELEASE_TICKS));
		}

		private float coil(float partialTick) {
			float closed = smooth((held + partialTick - TentaclesEntity.GRAB_TICKS + 1.0f) / COIL_TICKS);
			return released == 0 ? closed : closed * (1.0f - smooth((released - 1 + partialTick) / 3.0f));
		}
	}

	private static final class Form {
		private final TentaclesEntity entity;
		private final Tentacle[] tentacles = new Tentacle[TentaclesEntity.COUNT];
		private int age;
		private Vec3 lastPlace;
		/** Pulls the tips back while the player moves. */
		private Vec3 drag = Vec3.ZERO;
		private Vec3 oldDrag = Vec3.ZERO;

		private Form(TentaclesEntity entity) {
			this.entity = entity;
			lastPlace = body().position();
			for (int i = 0; i < tentacles.length; i++) {
				tentacles[i] = new Tentacle();
			}
		}

		private Entity body() {
			Entity owner = entity.owner();
			return owner == null ? entity : owner;
		}

		private boolean isOwnView() {
			Minecraft client = Minecraft.getInstance();
			return body() == client.player && client.options.getCameraType().isFirstPerson();
		}

		private void tick() {
			age++;
			Vec3 place = body().position();
			oldDrag = drag;
			drag = drag.lerp(place.subtract(lastPlace).multiply(1.0, 0.6, 1.0).scale(-2.2), 0.22);
			lastPlace = place;
			for (int i = 0; i < tentacles.length; i++) {
				tentacles[i].tick(entity.target(i));
			}
			if (age > SPROUT_TICKS) {
				Vec3[] line = line(RANDOM.nextInt(tentacles.length), 1.0f);
				WaterDrops.drip(line[4 + RANDOM.nextInt(line.length - 4)], Vec3.ZERO);
			}
			for (Tentacle tentacle : tentacles) {
				if (tentacle.target != null && tentacle.released == 0 && tentacle.held == TentaclesEntity.GRAB_TICKS) {
					WaterDrops.burst(tentacle.aim, 0.5 * tentacle.width, 14, 0.1, 0.13f);
				}
			}
		}

		private void collapse() {
			for (int i = 0; i < tentacles.length; i++) {
				Vec3[] line = line(i, 1.0f);
				for (int step = 3; step < line.length; step += 5) {
					WaterDrops.burst(line[step], 0.1, 4, 0.06, 0.2f);
				}
			}
		}

		/** The middle of a tentacle, from the back to the tip. */
		private Vec3[] line(int index, float partialTick) {
			Tentacle tentacle = tentacles[index];
			float time = (age + partialTick) / 20.0f;
			boolean ownEyes = isOwnView();
			float yaw = !(body() instanceof LivingEntity living) ? body().getYRot()
					: ownEyes ? living.getViewYRot(partialTick) : WaterSurfEffect.bodyYaw(living, partialTick);
			Vec3 ahead = Vec3.directionFromRotation(0.0f, yaw);
			Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
			double side = index % 2 == 0 ? 1.0 : -1.0;
			boolean high = index < 2;

			Vec3 feet = body().getPosition(partialTick);
			double shoulders = (high ? 1.32 : 1.05) - (body().isCrouching() ? 0.25 : 0.0);
			// They stay on the back while the body turns and leans.
			Vec3 anchor = ownEyes ? new Vec3(0.1 * side, shoulders, -0.35) : BendingAnimations.onBack(body(), partialTick, 0.1 * side, shoulders, -0.16);
			Vec3 root = feet.add(right.scale(anchor.x)).add(0.0, anchor.y, 0.0).add(ahead.scale(anchor.z));
			Vec3 pull = oldDrag.lerp(drag, partialTick);

			// The resting shape: right, up and ahead of the root.
			float slow = time * 1.2f + index * 1.9f;
			Vec3 first = local(root, ahead, right, side * (high ? 0.8 : 1.2), high ? 0.9 : -0.15, -1.15)
					.add(0.0, 0.15 * Mth.sin(slow * 1.3f), 0.0);
			Vec3 second = local(root, ahead, right, side * ((high ? 1.95 : 2.35) + 0.25 * Mth.sin(slow)),
					(high ? 1.95 : 0.55) + 0.3 * Mth.cos(slow * 1.1f), -0.25).add(pull.scale(0.6));
			// Through the player's own eyes the tips reach farther ahead, or they would stay out of view.
			double nearer = ownEyes ? 0.25 : 0.0;
			Vec3 tip = local(root, ahead, right, side * ((high ? 1.55 : 1.6) - nearer + 0.3 * Mth.sin(slow * 1.4f + 1.0f)),
					(high ? 0.72 : -0.4) + 0.28 * Mth.sin(slow * 1.7f), 1.25 + 3.6 * nearer + 0.25 * Mth.cos(slow * 0.9f)).add(pull);

			// The grab: an arch to the side of the target, then around it.
			Vec3 aim = tentacle.oldAim.lerp(tentacle.aim, partialTick);
			Vec3 back = root.subtract(aim);
			double start = Math.atan2(back.z, back.x);
			double wide = 0.5 * tentacle.width + 0.17;
			Vec3 entry = aim.add(Math.cos(start) * wide, 0.24 * tentacle.height, Math.sin(start) * wide);
			double distance = root.distanceTo(entry);
			Vec3 bend = root.lerp(entry, 0.6).add(0.0, 0.25 + 0.12 * distance, 0.0)
					.add(right.scale(side * (0.5 + 0.1 * distance))).add(0.0, 0.12 * Mth.sin(time * 3.0f + index), 0.0);
			Vec3 leave = first;
			if (ownEyes) {
				// Around the head and in from the side, or it would pass right in front of the eyes.
				leave = local(root, ahead, right, side * (high ? 1.5 : 1.7), high ? 0.45 : -0.55, 0.2);
				bend = root.lerp(entry, 0.55).add(right.scale(side * 0.95)).add(0.0, (high ? 0.3 : -0.4) + 0.08 * Mth.sin(time * 3.0f + index), 0.0);
			}
			double turns = side * COIL_TURNS * Mth.TWO_PI * tentacle.coil(partialTick);

			Vec3[] line = new Vec3[STEPS + 1];
			for (int step = 0; step <= STEPS; step++) {
				float share = step / (float) STEPS;
				Vec3 rest = curve(root, first, second, tip, share);
				float reach = tentacle.reach(share, partialTick);
				if (reach > 0.0f) {
					Vec3 grab;
					if (step <= ARCH_STEPS) {
						grab = curve(root, leave, bend, entry, step / (float) ARCH_STEPS);
					} else {
						float around = (step - ARCH_STEPS) / (float) COIL_STEPS;
						double angle = start + turns * around;
						grab = aim.add(Math.cos(angle) * wide, (0.24 - 0.5 * around * tentacle.coil(partialTick)) * tentacle.height,
								Math.sin(angle) * wide);
					}
					rest = rest.lerp(grab, reach);
				}
				line[step] = rest;
			}
			return line;
		}

		private static Vec3 local(Vec3 root, Vec3 ahead, Vec3 right, double sideways, double up, double forward) {
			return root.add(right.scale(sideways)).add(0.0, up, 0.0).add(ahead.scale(forward));
		}

		private void draw(MultiBufferSource buffers, float partialTick) {
			float ticks = age + partialTick;
			WaterBlobs water = WaterBlobs.at(buffers, body().getPosition(partialTick).add(0.0, 1.2, 0.0));
			water.closeLimit(isOwnView() ? OWN_CLOSE_LIMIT : CLOSE_LIMIT);
			float flow = ticks / 20.0f * FLOW_SPEED / SPACING;
			int passed = Mth.floor(flow);
			for (int index = 0; index < tentacles.length; index++) {
				float grown = Mth.clamp((ticks - 1.5f * index) / SPROUT_TICKS, 0.0f, 1.0f);
				if (grown > 0.0f) {
					float rest = grown - 1.0f;
					drawTentacle(water, line(index, partialTick), 1.0f + rest * rest * rest, flow - passed, passed, index);
				}
			}
		}

		/** Slices of water travel along the tentacle. They are placed by distance, so it can stretch. */
		private static void drawTentacle(WaterBlobs water, Vec3[] line, float grown, float offset, int passed, int index) {
			float length = 0.0f;
			for (int step = 1; step < line.length; step++) {
				length += (float) line[step].distanceTo(line[step - 1]);
			}
			length *= grown;
			int step = 1;
			float before = 0.0f;
			float part = (float) line[1].distanceTo(line[0]);
			for (int slot = 0; (slot + offset) * SPACING < length; slot++) {
				float along = (slot + offset) * SPACING;
				while (along > before + part && step < line.length - 1) {
					before += part;
					step++;
					part = (float) line[step].distanceTo(line[step - 1]);
				}
				Vec3 place = line[step - 1].lerp(line[step], part == 0.0f ? 0.0 : Math.min(1.0f, (along - before) / part));
				int seed = (slot - passed) * TentaclesEntity.COUNT + index;
				// Limited here already, or the bumps would float beside a tentacle that is thinner near the eyes.
				float thick = water.limited(place, thickness(along / length) * Math.min(1.0f, (length - along) * 4.0f + 0.35f));
				water.blob(place, thick * (0.95f + 0.2f * WaterBlobs.random(seed, 3)), seed + 20000);
				if (((slot - passed) & 1) == 0) {
					Vec3 bump = WaterBlobs.onBall((int) (WaterBlobs.random(seed, 4) * 40.0f), 40).scale(thick * 0.75);
					water.blob(place.add(bump), thick * (0.4f + 0.25f * WaterBlobs.random(seed, 5)), seed + 27000);
				}
			}
		}
	}
}
