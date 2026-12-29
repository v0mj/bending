package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.RedThornsEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws Red Thorns. First the blood gathers in beads on the skin, then thorns shoot out of the body, dark at the root and
 * bright at the tip, and at last they fall apart into drops.
 */
public final class RedThornsEffect {
	private static final int SHORT_THORNS = 11;
	private static final int BEADS = 26;
	private static final float SHOOT_TICKS = 2.0f;
	private static final double STEP = 0.075;

	private static final Map<RedThornsEntity, Crown> CROWNS = new HashMap<>();

	private RedThornsEffect() {
	}

	public static void reset() {
		CROWNS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		CROWNS.keySet().removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof RedThornsEntity thorns)) {
				continue;
			}
			Crown crown = CROWNS.computeIfAbsent(thorns, key -> new Crown());
			LivingEntity target = thorns.target();
			if (target != null) {
				crown.feet = target.position();
				crown.tall = target.getBbHeight();
				crown.wide = target.getBbWidth();
			}
			crown.age++;
			if (crown.age == RedThornsEntity.OUT_TICK) {
				WaterDrops.burstBlood(crown.middle(), 26, 0.22, 0.16f);
			}
			if (crown.age > RedThornsEntity.OUT_TICK && crown.stabs.isEmpty()) {
				thorns.stabbed().forEach(other -> {
					crown.stabs.add(other.position().add(0.0, other.getBbHeight() * 0.6, 0.0));
					WaterDrops.burstBlood(other.position().add(0.0, other.getBbHeight() * 0.6, 0.0), 12, 0.14, 0.12f);
				});
			}
			if (crown.age == RedThornsEntity.CRUMBLE_TICK) {
				crumble(crown, thorns.getId());
			}
		}
	}

	private static void crumble(Crown crown, int id) {
		for (Vec3[] thorn : crown.thorns(id)) {
			for (int i = 0; i < 4; i++) {
				WaterDrops.bleed(thorn[0].lerp(thorn[1], 0.25 + 0.22 * i), Vec3.ZERO);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (CROWNS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		CROWNS.forEach((thorns, crown) -> draw(WaterBlobs.blood(buffers, crown.middle()), thorns, crown, partialTick));
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	private static void draw(WaterBlobs blood, RedThornsEntity thorns, Crown crown, float partialTick) {
		float ticks = crown.age + partialTick;
		int seed = thorns.getId() * 211;
		LivingEntity target = thorns.target();
		Vec3 shift = target == null ? Vec3.ZERO : target.getPosition(partialTick).subtract(target.position());
		float swell = BendingClip.smooth(ticks / RedThornsEntity.OUT_TICK);
		if (ticks < RedThornsEntity.OUT_TICK + 1) {
			for (int i = 0; i < BEADS; i++) {
				Vec3 out = WaterBlobs.onBall(i, BEADS);
				Vec3 place = crown.middle().add(shift).add(out.x * crown.wide * 0.62, out.y * crown.tall * 0.46, out.z * crown.wide * 0.62);
				blood.blob(place, 0.09f * swell * (0.6f + 0.6f * WaterBlobs.random(seed + i, 1)), seed + i);
			}
		}
		float out = Mth.clamp((ticks - RedThornsEntity.OUT_TICK) / SHOOT_TICKS, 0.0f, 1.0f);
		float left = 1.0f - Mth.clamp((ticks - RedThornsEntity.CRUMBLE_TICK) / 4.0f, 0.0f, 1.0f);
		if (out == 0.0f || left == 0.0f) {
			return;
		}
		int number = 0;
		for (Vec3[] thorn : crown.thorns(thorns.getId())) {
			spike(blood, thorn[0].add(shift), thorn[0].lerp(thorn[1], out).add(shift), left, seed + 100 * ++number);
		}
	}

	/** One thorn, bent a little upward, with a light side. */
	private static void spike(WaterBlobs blood, Vec3 root, Vec3 tip, float left, int seed) {
		double length = root.distanceTo(tip);
		int puffs = Math.max(4, (int) (length / STEP));
		float thick = (float) Math.min(0.17, 0.07 + 0.05 * length) * left;
		for (int i = 0; i <= puffs; i++) {
			float share = i / (float) puffs;
			Vec3 place = root.lerp(tip, share).add(0.0, 0.13 * length * Mth.sin(share * Mth.PI), 0.0);
			float radius = thick * (1.0f - share) + 0.016f;
			blood.shaded(place, radius, seed + i, 0.1f + 0.75f * share * share);
			if (i % 2 == 0 && share > 0.15f) {
				blood.shaded(place.add(0.0, radius * 0.5, 0.0), radius * 0.45f, seed + 50 + i, 0.55f + 0.45f * share);
			}
		}
	}

	private static final class Crown {
		private final List<Vec3> stabs = new ArrayList<>();
		private Vec3 feet = Vec3.ZERO;
		private float tall = 1.8f;
		private float wide = 0.6f;
		private int age;

		private Vec3 middle() {
			return feet.add(0.0, tall * 0.55, 0.0);
		}

		/** Root and tip of every thorn. */
		private List<Vec3[]> thorns(int id) {
			List<Vec3[]> all = new ArrayList<>();
			for (int i = 0; i < SHORT_THORNS; i++) {
				Vec3 out = WaterBlobs.onBall(i, SHORT_THORNS).yRot(id * 1.7f);
				Vec3 root = middle().add(out.x * wide * 0.35, out.y * tall * 0.36, out.z * wide * 0.35);
				all.add(new Vec3[] {root, root.add(out.multiply(1.0, 0.7, 1.0).normalize().scale(0.75 + 0.65 * WaterBlobs.random(id * 31 + i, 7)))});
			}
			for (Vec3 place : stabs) {
				all.add(new Vec3[] {middle(), place});
			}
			return all;
		}
	}
}
