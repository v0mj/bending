package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.OctopusEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the octopus form: a ring of water on the ground with eight arms that sway and curl. An arm that
 * strikes coils back, whips out straight at its target and swings back. The arms leave a gap where the
 * player looks.
 */
public final class OctopusEffect {
	private static final int ARMS = 8;
	private static final float ARM_DEGREES = 360.0f / ARMS;
	private static final int ARM_PUFFS = 26;
	private static final int ARM_STEPS = 14;
	private static final double ARM_LENGTH = 2.9;
	private static final int RING_PUFFS = 84;
	private static final double RING_RADIUS = 2.1;
	private static final float RING_TICKS = 8.0f;
	private static final float ARM_TICKS = 9.0f;
	private static final float CLOSE_LIMIT = 0.18f;

	/** The beats of a lash, in ticks: it coils back, lands at LASH_TICKS, stays a moment and swings back. */
	private static final float COIL_END = 1.8f;
	private static final float STAY_END = OctopusEntity.LASH_TICKS + 1.5f;
	private static final float LASH_END = 13.0f;

	private static final RandomSource RANDOM = RandomSource.create();
	private static final Map<OctopusEntity, Form> FORMS = new HashMap<>();

	private OctopusEffect() {
	}

	public static void reset() {
		FORMS.clear();
	}

	public static boolean isAround(@Nullable Entity entity) {
		return entity != null && FORMS.keySet().stream().anyMatch(octopus -> octopus.owner() == entity);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof OctopusEntity octopus) {
				FORMS.computeIfAbsent(octopus, Form::new).tick();
			}
		}
	}

	public static void onRemoved(OctopusEntity octopus) {
		Form form = FORMS.remove(octopus);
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

	/** Radius of an arm from its root, 0, to its tip, 1. */
	private static float thickness(float share) {
		return Mth.lerp((float) Math.pow(share, 0.85), 0.4f, 0.13f);
	}

	private static float smooth(float share) {
		float t = Mth.clamp(share, 0.0f, 1.0f);
		return t * t * (3.0f - 2.0f * t);
	}

	private static double spread(double width) {
		return (RANDOM.nextDouble() - 0.5) * width;
	}

	private static final class Arm {
		private double ground;
		private double oldGround;
		/** Ticks since this arm began to lash, or -1 if it is idle. */
		private int lash = -1;
		@Nullable
		private Entity target;
		/** Where the lash goes. It stays there once it has landed, even when the target flies off. */
		private Vec3 aim = Vec3.ZERO;
		private Vec3 oldAim = Vec3.ZERO;
	}

	private static final class Form {
		private final OctopusEntity octopus;
		private final Arm[] arms = new Arm[ARMS];
		private int age;
		private int seenLashes;
		private Vec3 lastPlace;
		/** Pulls the tips back while the player walks. */
		private Vec3 drag = Vec3.ZERO;
		private Vec3 oldDrag = Vec3.ZERO;
		private float turn;
		private float oldTurn;

		private Form(OctopusEntity octopus) {
			this.octopus = octopus;
			seenLashes = octopus.lashes();
			lastPlace = body().position();
			turn = body().getYRot();
			oldTurn = turn;
			for (int i = 0; i < ARMS; i++) {
				arms[i] = new Arm();
				arms[i].ground = groundAt(lastPlace.add(direction(i, turn).scale(RING_RADIUS)));
				arms[i].oldGround = arms[i].ground;
			}
		}

		private Entity body() {
			Entity owner = octopus.owner();
			return owner == null ? octopus : owner;
		}

		private static Vec3 direction(float arm, float turn) {
			return Vec3.directionFromRotation(0.0f, turn + (arm + 0.5f) * ARM_DEGREES);
		}

		/** Height of the ground or water at the root of an arm, near the feet of the player. */
		private double groundAt(Vec3 place) {
			Vec3 from = place.add(0.0, 1.2, 0.0);
			BlockHitResult hit = octopus.level().clip(new ClipContext(from, from.subtract(0.0, 4.0, 0.0),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, octopus));
			return hit.getType() == HitResult.Type.MISS ? place.y - 0.5 : hit.getLocation().y;
		}

		private void tick() {
			age++;
			Vec3 place = body().position();
			oldDrag = drag;
			drag = drag.lerp(place.subtract(lastPlace).multiply(1.0, 0.3, 1.0).scale(-3.5), 0.2);
			lastPlace = place;

			// Turns to the nearest position that has a gap in front of the player.
			float off = Mth.wrapDegrees(body().getYRot() - turn);
			off -= ARM_DEGREES * Math.round(off / ARM_DEGREES);
			oldTurn = turn;
			turn += off * 0.14f;

			for (int i = 0; i < ARMS; i++) {
				Arm arm = arms[i];
				arm.oldGround = arm.ground;
				arm.ground = Mth.lerp(0.35, arm.ground, groundAt(place.add(direction(i, turn).scale(RING_RADIUS))));
				tickLash(arm);
			}
			if (octopus.lashes() != seenLashes) {
				seenLashes = octopus.lashes();
				startLash(place);
			}

			for (int i = 0; i < 3 && age > RING_TICKS + ARM_TICKS; i++) {
				Vec3[] line = line(RANDOM.nextInt(ARMS), 1.0f);
				WaterDrops.drip(line[RANDOM.nextInt(line.length)].add(spread(0.4), 0.0, spread(0.4)), Vec3.ZERO);
			}
			int splashing = RANDOM.nextInt(ARMS);
			Vec3 root = place.add(direction(splashing + RANDOM.nextFloat(), turn).scale(RING_RADIUS));
			octopus.level().addParticle(ParticleTypes.SPLASH, root.x, arms[splashing].ground + 0.15, root.z, 0.0, 0.0, 0.0);
		}

		private void tickLash(Arm arm) {
			arm.oldAim = arm.aim;
			if (arm.lash < 0) {
				return;
			}
			arm.lash++;
			if (arm.lash < OctopusEntity.LASH_TICKS && isJustHurt(arm.target)) {
				// The hit came early, because of lag. The arm must be there when the target flinches.
				arm.lash = OctopusEntity.LASH_TICKS;
			}
			if (arm.lash <= OctopusEntity.LASH_TICKS && arm.target != null && !arm.target.isRemoved()) {
				arm.aim = arm.target.getBoundingBox().getCenter();
			}
			if (arm.lash == OctopusEntity.LASH_TICKS) {
				WaterDrops.burst(arm.aim, 0.25, 16, 0.14, 0.17f);
			} else if (arm.lash >= LASH_END) {
				arm.lash = -1;
				arm.target = null;
			}
		}

		private static boolean isJustHurt(@Nullable Entity target) {
			return target instanceof LivingEntity living && living.hurtTime > 0 && living.hurtTime >= living.hurtDuration - 2;
		}

		/** The idle arm that points most directly at the target takes the lash. */
		private void startLash(Vec3 place) {
			Entity target = octopus.target();
			if (target == null) {
				return;
			}
			Vec3 way = target.position().subtract(place).multiply(1.0, 0.0, 1.0).normalize();
			Arm best = null;
			double bestFit = -2.0;
			for (int i = 0; i < ARMS; i++) {
				double fit = direction(i, turn).dot(way);
				if (arms[i].lash < 0 && fit > bestFit) {
					best = arms[i];
					bestFit = fit;
				}
			}
			BendingAnimations.lash(body(), way);
			if (best != null) {
				best.lash = 0;
				best.target = target;
				best.aim = target.getBoundingBox().getCenter();
				best.oldAim = best.aim;
			}
		}

		private void collapse() {
			for (int i = 0; i < ARMS; i++) {
				Vec3[] line = line(i, 1.0f);
				for (int step = 1; step < line.length; step += 4) {
					float share = step / (float) ARM_STEPS;
					WaterDrops.burst(line[step], 0.5 * thickness(share), 4, 0.07, 1.1f * thickness(share));
				}
			}
		}

		/** The middle of an arm, from its root to its tip. */
		private Vec3[] line(int index, float partialTick) {
			Arm arm = arms[index];
			float time = (age + partialTick) / 20.0f;
			float grown = Mth.clamp((age + partialTick - RING_TICKS * 0.6f - index % 3) / ARM_TICKS, 0.0f, 1.0f);
			float rest = grown - 1.0f;
			// Shoots a little too far when it rises.
			double length = ARM_LENGTH * (1.0 + rest * rest * (2.7 * rest + 1.7));

			Vec3 out = direction(index, Mth.rotLerp(partialTick, oldTurn, turn));
			Vec3 side = new Vec3(-out.z, 0.0, out.x);
			Vec3 middle = body().getPosition(partialTick);
			Vec3 root = new Vec3(middle.x, Mth.lerp(partialTick, arm.oldGround, arm.ground) + 0.1, middle.z).add(out.scale(RING_RADIUS));
			Vec3 pull = oldDrag.lerp(drag, partialTick);

			float lash = arm.lash < 0 ? LASH_END : arm.lash + partialTick;
			float coil = lash < LASH_END ? Mth.sin(Mth.PI * Mth.clamp(lash / (COIL_END * 1.6f), 0.0f, 1.0f)) : 0.0f;
			Vec3 aim = arm.oldAim.lerp(arm.aim, partialTick);

			Vec3[] line = new Vec3[ARM_STEPS + 1];
			Vec3 point = root;
			float curl = 1.15f + 0.95f * Mth.sin(time * 1.1f + index * 2.1f);
			for (int step = 0; step <= ARM_STEPS; step++) {
				float share = step / (float) ARM_STEPS;
				Vec3 swayed = point.add(pull.scale(share * share))
						.add(out.scale(-0.9 * coil * share * share)).add(0.0, 0.25 * coil * share, 0.0);
				line[step] = lash < LASH_END ? swayed.lerp(whip(root, aim, share), reach(lash, share)) : swayed;

				float upward = 1.38f - 0.45f * share - curl * share * share * share;
				float sideways = 0.75f * share * Mth.sin(time * 1.7f + index * 1.7f - share * 2.8f);
				Vec3 flat = out.scale(Mth.cos(sideways)).add(side.scale(Mth.sin(sideways)));
				point = point.add(flat.scale(Mth.cos(upward)).add(0.0, Mth.sin(upward), 0.0).scale(length / ARM_STEPS));
			}
			return line;
		}

		/** The shape of a landed lash: a low arc from the root to the target. */
		private static Vec3 whip(Vec3 root, Vec3 aim, float share) {
			Vec3 high = root.lerp(aim, 0.35).add(0.0, 0.7, 0.0);
			return root.lerp(high, share).lerp(high.lerp(aim, share), share);
		}

		/** How far a part of the arm has gone over into the lash. The root leads and the tip whips after it. */
		private static float reach(float lash, float share) {
			if (lash < STAY_END) {
				float out = (lash - COIL_END) / (OctopusEntity.LASH_TICKS - COIL_END);
				return smooth(out * 1.5f - 0.5f * share);
			}
			return 1.0f - smooth((lash - STAY_END) / (LASH_END - STAY_END));
		}

		private void draw(MultiBufferSource buffers, float partialTick) {
			float ticks = age + partialTick;
			float time = ticks / 20.0f;
			Vec3 middle = body().getPosition(partialTick);
			WaterBlobs water = WaterBlobs.at(buffers, middle.add(0.0, 0.5, 0.0));
			water.closeLimit(CLOSE_LIMIT);
			drawRing(water, middle, ticks, time, partialTick);

			float flow = time * ARM_PUFFS * 0.4f;
			int passed = Mth.floor(flow);
			for (int index = 0; index < ARMS; index++) {
				float grown = Mth.clamp((ticks - RING_TICKS * 0.6f - index % 3) / ARM_TICKS, 0.0f, 1.0f);
				if (grown == 0.0f) {
					continue;
				}
				Vec3[] line = line(index, partialTick);
				// Slices of water travel from the root to the tip and shrink on the way.
				for (int slot = 0; slot < ARM_PUFFS; slot++) {
					float share = (slot + flow - passed) / ARM_PUFFS;
					int seed = (slot - passed) * ARMS + index;
					float thick = thickness(share) * Math.min(1.0f, grown * 2.0f);
					Vec3 place = along(line, share);
					water.blob(place, thick * (0.95f + 0.2f * WaterBlobs.random(seed, 3)) * Math.min(1.0f, (1.0f - share) * 8.0f + 0.3f), seed);
					if (slot % 2 == Math.floorMod(passed, 2)) {
						Vec3 bump = WaterBlobs.onBall((int) (WaterBlobs.random(seed, 4) * 40.0f), 40).scale(thick * 0.75);
						water.blob(place.add(bump), thick * (0.4f + 0.25f * WaterBlobs.random(seed, 5)), seed + 7000);
					}
				}
			}
		}

		/** The ring spreads out from the feet and then keeps flowing around the player. */
		private void drawRing(WaterBlobs water, Vec3 middle, float ticks, float time, float partialTick) {
			float spread = smooth(ticks / RING_TICKS);
			float facing = Mth.rotLerp(partialTick, oldTurn, turn);
			for (int i = 0; i < RING_PUFFS; i++) {
				// In arms instead of degrees, so the height can be taken from the two arms next to it.
				float around = (i * (ARMS / (float) RING_PUFFS) + time * 0.45f) % ARMS;
				int before = (int) around;
				float between = around - before;
				Arm left = arms[before];
				Arm right = arms[(before + 1) % ARMS];
				double ground = Mth.lerp(between, Mth.lerp(partialTick, left.oldGround, left.ground),
						Mth.lerp(partialTick, right.oldGround, right.ground));
				double wide = RING_RADIUS * spread + 0.16 * (WaterBlobs.random(i, 6) - 0.5) + 0.06 * Mth.sin(time * 3.0f + i * 1.3f);
				Vec3 out = direction(around, facing).scale(wide);
				double lift = 0.12 + 0.2 * WaterBlobs.random(i, 7) + 0.05 * Mth.sin(time * 4.0f + i * 2.1f);
				water.blob(new Vec3(middle.x + out.x, ground + lift, middle.z + out.z),
						(0.24f + 0.14f * WaterBlobs.random(i, 8)) * Math.min(1.0f, 0.3f + spread), i * 9 + 9000);
			}
		}

		private static Vec3 along(Vec3[] line, float share) {
			float exact = Mth.clamp(share, 0.0f, 1.0f) * ARM_STEPS;
			int step = Math.min((int) exact, ARM_STEPS - 1);
			return line[step].lerp(line[step + 1], exact - step);
		}
	}
}
