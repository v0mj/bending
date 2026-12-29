package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.BloodMoonEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Draws Blood Moon: a ball of blood that shines by itself, with dark seas and a light side, and a faint ring around it. Drops
 * rise into it from everybody it drinks from, and at the end it runs dry in one long stream.
 */
public final class BloodMoonEffect {
	private static final int PUFFS = 420;
	private static final int HALO_PUFFS = 46;
	private static final float RADIUS = 1.7f;
	/** How much it grows until it is full. */
	private static final float SWELL = 0.7f;
	private static final int DROPS = 24;
	private static final int STREAM_PUFFS = 190;
	private static final int SKY = 0x5C0A14;
	private static final float SKY_STRENGTH = 0.78f;
	/** The dark seas, as directions and the cosine of their size. */
	private static final Vec3[] SEAS = {new Vec3(0.5, 0.35, 0.8).normalize(), new Vec3(-0.7, -0.1, 0.7).normalize(), new Vec3(0.1, -0.7, 0.7).normalize(),
			new Vec3(0.9, -0.3, -0.3).normalize(), new Vec3(-0.4, 0.5, -0.8).normalize(), new Vec3(-0.9, 0.2, -0.3).normalize(), new Vec3(0.3, -0.5, -0.8).normalize()};
	private static final double[] SEA_SIZE = {0.9, 0.93, 0.95, 0.91, 0.9, 0.95, 0.93};

	private static final Set<BloodMoonEntity> MOONS = new HashSet<>();

	private BloodMoonEffect() {
	}

	public static void reset() {
		MOONS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		MOONS.removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof BloodMoonEntity moon)) {
				continue;
			}
			MOONS.add(moon);
			SkyMood.add(moon.position(), SKY, SKY_STRENGTH * risen(moon, 1.0f) * Math.min(1.0f, 2.0f * left(moon, 1.0f)));
			if (moon.tickCount % 4 == 0 && !moon.isPouring()) {
				WaterDrops.bleed(moon.position().add((Math.random() - 0.5) * RADIUS, -radius(moon, 1.0f) * 0.9, (Math.random() - 0.5) * RADIUS), Vec3.ZERO);
			}
		}
	}

	private static float risen(BloodMoonEntity moon, float partialTick) {
		return BendingClip.smooth((moon.tickCount + partialTick) / BloodMoonEntity.RISE_TICKS);
	}

	/** What is left of it while it pours, 1 to 0. */
	private static float left(BloodMoonEntity moon, float partialTick) {
		return moon.isPouring() ? Mth.clamp(1.0f - (moon.pourTicks() + partialTick) / (BloodMoonEntity.POUR_TICKS - 6.0f), 0.0f, 1.0f) : 1.0f;
	}

	private static float radius(BloodMoonEntity moon, float partialTick) {
		float ticks = moon.tickCount + partialTick;
		// With every pulse it swells a little.
		float beat = Math.max(0.0f, Mth.sin(ticks * Mth.TWO_PI / 20.0f)) * 0.05f;
		return RADIUS * risen(moon, partialTick) * (1.0f + SWELL * moon.fullness() + beat) * (float) Math.cbrt(left(moon, partialTick));
	}

	public static void render(WorldRenderContext context) {
		if (MOONS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		MOONS.forEach(moon -> draw(WaterBlobs.blood(buffers, moon.position()).glowing(), moon, context.camera().getPosition(), partialTick));
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	private static void draw(WaterBlobs blood, BloodMoonEntity moon, Vec3 camera, float partialTick) {
		float ticks = moon.tickCount + partialTick;
		int seed = moon.getId() * 307;
		LivingEntity owner = moon.owner();
		float risen = risen(moon, partialTick);
		Vec3 middle = moon.position();
		if (risen < 1.0f && owner != null) {
			middle = owner.getPosition(partialTick).add(0.0, 2.4, 0.0).lerp(middle, risen);
		}
		float radius = radius(moon, partialTick);
		if (radius > 0.02f) {
			ball(blood, middle, radius, camera, ticks, seed);
		}
		for (LivingEntity victim : moon.victims()) {
			drink(blood, victim, middle, radius, ticks, seed + 5000 + victim.getId() * 40, partialTick);
		}
		if (moon.isPouring() && owner != null) {
			pour(blood, moon, owner, middle, radius, ticks, seed + 9000, partialTick);
		}
	}

	private static void ball(WaterBlobs blood, Vec3 middle, float radius, Vec3 camera, float ticks, int seed) {
		Vec3 toCamera = camera.subtract(middle).normalize();
		Vec3 side = toCamera.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
		Vec3 up = side.cross(toCamera);
		Vec3 light = toCamera.scale(0.55).add(up.scale(0.62)).add(side.scale(0.5)).normalize();
		// A faint ring behind it.
		blood.alpha(46);
		for (int i = 0; i < HALO_PUFFS; i++) {
			double angle = i * Mth.TWO_PI / HALO_PUFFS + ticks * 0.01;
			double out = radius * (1.16 + 0.12 * WaterBlobs.random(seed + i, 1));
			blood.shaded(middle.subtract(toCamera.scale(radius * 0.6)).add(side.scale(out * Math.cos(angle))).add(up.scale(out * Math.sin(angle))), radius * 0.4f, seed + i, 0.8f);
		}
		blood.alpha(255);
		for (int i = 0; i < PUFFS; i++) {
			Vec3 out = WaterBlobs.onBall(i, PUFFS);
			Vec3 turned = out.yRot(ticks * 0.012f);
			// Only the half that can be seen.
			if (turned.dot(toCamera) < -0.15) {
				continue;
			}
			float lit = 0.36f + 0.5f * (float) Math.max(0.0, turned.dot(light)) + 0.14f * (WaterBlobs.random(seed + i, 2) - 0.5f);
			for (int sea = 0; sea < SEAS.length; sea++) {
				if (out.dot(SEAS[sea]) > SEA_SIZE[sea]) {
					lit -= 0.36f;
				}
			}
			blood.shaded(middle.add(turned.scale(radius)), radius * 0.15f, seed + i, lit);
		}
	}

	/** Drops that come loose from somebody, waver and are drawn up faster and faster. */
	private static void drink(WaterBlobs blood, LivingEntity victim, Vec3 moon, float radius, float ticks, int seed, float partialTick) {
		Vec3 from = victim.getPosition(partialTick).add(0.0, victim.getBbHeight() * 0.7, 0.0);
		Vec3 way = moon.subtract(from);
		Vec3 end = moon.subtract(way.normalize().scale(radius));
		Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).add(0.001, 0.0, 0.0).normalize();
		Vec3 other = side.cross(way).normalize();
		for (int i = 0; i < DROPS; i++) {
			float run = i / (float) DROPS + ticks * 0.022f;
			float share = Mth.frac(run);
			int own = seed + i;
			double wide = 0.55 * Mth.sin(share * Mth.PI) * (0.5 + WaterBlobs.random(own, 3));
			double angle = share * 7.0 + Mth.TWO_PI * WaterBlobs.random(own, 4);
			Vec3 place = from.lerp(end, share * share * (0.35 + 0.65 * share) + 0.12 * share * (1.0 - share)).add(side.scale(wide * Math.cos(angle))).add(other.scale(wide * Math.sin(angle)));
			float size = (0.08f + 0.09f * WaterBlobs.random(own, 5)) * Math.min(1.0f, 8.0f * share);
			blood.blob(place, size, own);
			// Each pulls a short tail behind it.
			blood.dark(place.subtract(way.normalize().scale(0.14 + 0.3 * share)), size * 0.6f, own);
			blood.dark(place.subtract(way.normalize().scale(0.26 + 0.55 * share)), size * 0.35f, own);
		}
	}

	/** One thick stream from below the moon that winds around its owner. */
	private static void pour(WaterBlobs blood, BloodMoonEntity moon, LivingEntity owner, Vec3 middle, float radius, float ticks, int seed, float partialTick) {
		float since = moon.pourTicks() + partialTick;
		float head = BendingClip.smooth(since / 11.0f);
		float tail = BendingClip.smooth((since - BloodMoonEntity.POUR_TICKS + 12.0f) / 12.0f);
		boolean ownEyes = owner == Minecraft.getInstance().player && !Minecraft.getInstance().gameRenderer.getMainCamera().isDetached();
		Vec3 body = owner.getPosition(partialTick);
		Vec3 from = middle.subtract(0.0, radius * 0.8, 0.0);
		Vec3 to = body.add(0.0, 2.3, 0.0);
		for (int i = 0; i < STREAM_PUFFS; i++) {
			float share = Mth.frac(i / (float) STREAM_PUFFS + ticks * 0.028f);
			if (share > head || share < tail) {
				continue;
			}
			float angle = Mth.TWO_PI * WaterBlobs.random(seed + i, 3);
			Vec3 place;
			float thick;
			if (share < 0.6f) {
				float along = share / 0.6f;
				thick = Mth.lerp(along, 0.34f, 0.16f);
				place = from.lerp(to, along * (0.5 + 0.5 * along)).add(0.24 * Mth.sin(along * 7.0f - ticks * 0.4f), 0.0, 0.24 * Mth.cos(along * 6.0f - ticks * 0.35f));
			} else {
				// Around the body down to the feet, where it sinks in.
				float along = (share - 0.6f) / 0.4f;
				float turn = along * 2.2f * Mth.TWO_PI + ticks * 0.12f;
				float wide = ownEyes ? 1.15f : 0.62f;
				thick = 0.13f * (1.0f - 0.7f * along);
				place = body.add(wide * Mth.cos(turn), Mth.lerp(along, ownEyes ? 1.2f : 2.0f, 0.2f), wide * Mth.sin(turn));
			}
			double loose = thick * 0.8 * WaterBlobs.random(seed + i, 4);
			blood.blob(place.add(loose * Mth.cos(angle), loose * Mth.sin(angle + 1.0f), loose * Mth.sin(angle)), thick * (0.5f + 0.5f * WaterBlobs.random(seed + i, 5)), seed + i);
		}
	}
}
