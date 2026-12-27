package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.BentFire;
import com.elementalmod.entity.StormEyeEntity;
import com.elementalmod.entity.WaterShotEntity;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Draws the wind that circles around somebody: streaks of puffs that race around them in the shape of a
 * barrel. What the wind has caught pulls its own trail: water a long tongue of water, fire its flames.
 */
public final class StormEyeEffect {
	private static final int STREAKS = 20;
	private static final int STREAK_PUFFS = 17;
	private static final int FLOOR_STREAKS = 4;
	private static final float FORM_TICKS = 8.0f;
	private static final double THROW_TURN = 0.6;
	/** The wind reaches from below to above the middle this far. */
	private static final double LOWEST = -0.8;
	private static final double HIGHEST = 1.45;
	/** Between these heights streaks would be right before the eyes of the player themself. */
	private static final double VIEW_LOW = 0.05;
	private static final double VIEW_HIGH = 1.2;
	private static final float VIEW_ALPHA = 0.3f;
	/** How far back a trail reaches, in ticks. */
	private static final double WATER_TRAIL = 9.0;
	private static final double WIND_TRAIL = 7.0;
	private static final int SOUND_INTERVAL_TICKS = 24;

	private static final Map<StormEyeEntity, Whirl> WHIRLS = new HashMap<>();

	private StormEyeEffect() {
	}

	public static void reset() {
		WHIRLS.clear();
	}

	public static boolean isAround(Player player) {
		return WHIRLS.keySet().stream().anyMatch(eye -> eye.owner() == player);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof StormEyeEntity eye) {
				WHIRLS.computeIfAbsent(eye, Whirl::new).tick(client);
			}
		}
	}

	public static void onRemoved(StormEyeEntity eye) {
		if (WHIRLS.remove(eye) != null && Minecraft.getInstance().level != null) {
			Vec3 up = new Vec3(0.0, 1.0, 0.0);
			WindFlecks.ring(eye.position().add(0.0, 0.2, 0.0), up, 3.4f, 10);
			WindFlecks.ring(eye.position().add(0.0, 1.3, 0.0), up, 2.9f, 12);
			for (int i = 0; i < 24; i++) {
				Vec3 out = WaterBlobs.onBall(i, 24);
				Vec3 around = new Vec3(-out.z, 0.0, out.x);
				WindFlecks.puff(eye.position().add(0.0, StormEyeEntity.MIDDLE, 0.0).add(out.scale(1.7)), out.scale(0.1).add(around.scale(0.22)), 0.15f);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (WHIRLS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		for (Whirl whirl : WHIRLS.values()) {
			LivingEntity owner = whirl.eye.owner();
			if (owner != null) {
				boolean ownEyes = owner == Minecraft.getInstance().player && !context.camera().isDetached();
				whirl.drawWater(buffers, owner, partialTick);
				buffers.endBatch(WaterBlobs.RENDER_TYPE);
				whirl.drawWind(buffers, owner, partialTick, ownEyes);
			}
		}
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	private static final class Whirl {
		private final StormEyeEntity eye;
		private final Set<Entity> caught = new HashSet<>();
		private int age;
		/** How far the wind has gone around, in radians. */
		private double turned;
		private double oldTurned;
		/** Swells when something flies into it. */
		private float struck;

		private Whirl(StormEyeEntity eye) {
			this.eye = eye;
		}

		private void tick(Minecraft client) {
			age++;
			eye.carry();
			oldTurned = turned;
			turned += eye.isThrowing() ? THROW_TURN : StormEyeEntity.TURN;
			struck *= 0.8f;
			for (Entity passenger : eye.getPassengers()) {
				if (caught.add(passenger)) {
					struck = 1.0f;
					Vec3 out = passenger.position().subtract(eye.position()).multiply(1.0, 0.0, 1.0);
					WindFlecks.ring(passenger.position(), out.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : out, 0.9f, 7);
				}
				if (passenger instanceof Fireball || passenger instanceof BentFire || passenger.isOnFire()) {
					burn(client, passenger);
				}
			}
			LivingEntity owner = eye.owner();
			if (owner != null && owner.onGround()) {
				double angle = WindFlecks.chance() * Math.PI * 2.0;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				WindFlecks.lift(client.level, eye.position().add(out.scale(StormEyeEntity.RADIUS)).add(0.0, 0.1, 0.0),
						new Vec3(-out.z, 0.0, out.x).scale(0.32).add(0.0, 0.1, 0.0));
			}
			if (age % SOUND_INTERVAL_TICKS == 1) {
				client.level.playLocalSound(eye.getX(), eye.getY(), eye.getZ(), ModSounds.STORM_EYE_BLOW, SoundSource.PLAYERS, 0.5f, 1.0f, false);
			}
		}

		/** Flames stay behind along the way, so they lie around the player like a ring. */
		private void burn(Minecraft client, Entity passenger) {
			for (int i = 0; i < 5; i++) {
				Vec3 place = eye.trail(passenger, i * 0.6);
				if (place != null) {
					place = eye.position().add(0.0, StormEyeEntity.MIDDLE, 0.0).add(place);
					client.level.addParticle(ParticleTypes.FLAME, place.x + WindFlecks.spread(0.25), place.y + 0.1 + WindFlecks.spread(0.25),
							place.z + WindFlecks.spread(0.25), 0.0, 0.01, 0.0);
				}
			}
		}

		private void drawWind(MultiBufferSource buffers, LivingEntity owner, float partialTick, boolean ownEyes) {
			float formed = BendingClip.smooth((age + partialTick) / FORM_TICKS);
			double around = Mth.lerp(partialTick, oldTurned, turned);
			Vec3 middle = owner.getPosition(partialTick).add(0.0, StormEyeEntity.MIDDLE, 0.0);
			WindPuffs wind = WindPuffs.at(buffers, middle);
			int seed = eye.getId() * 307;
			double size = (0.45 + 0.55 * formed) * (1.0 + 0.07 * struck);

			for (int i = 0; i < STREAKS; i++) {
				int id = seed + i * 41;
				double height = Mth.lerp((i + 0.5) / STREAKS, LOWEST, HIGHEST);
				double bulge = (height - 0.3) / 1.3;
				double radius = StormEyeEntity.RADIUS * size * (0.6 + 0.4 * Math.sqrt(Math.max(0.0, 1.0 - bulge * bulge))) * (0.95 + 0.12 * WaterBlobs.random(id, 20));
				double head = around * (0.8 + 0.45 * WaterBlobs.random(id, 21)) + i * 2.399963;
				double length = 1.3 + 1.0 * WaterBlobs.random(id, 22);
				double tilt = 0.16 * WaterBlobs.random(id, 23);
				boolean inView = ownEyes && height > VIEW_LOW && height < VIEW_HIGH;
				wind.mixed().alpha(formed * (0.75f + 0.25f * struck) * (inView ? VIEW_ALPHA : 1.0f)).strand(share -> {
					double angle = head - (1.0 - share) * length;
					return middle.add(Math.cos(angle) * radius, height * size + tilt * Math.sin(angle + id), Math.sin(angle) * radius);
				}, 0.0f, 1.0f, STREAK_PUFFS, 0.1f + 0.05f * WaterBlobs.random(id, 24), 0.0f, id);
			}
			if (owner.onGround()) {
				for (int i = 0; i < FLOOR_STREAKS; i++) {
					double head = around * 0.9 + i * Math.PI * 2.0 / FLOOR_STREAKS;
					wind.pale().alpha(0.8f * formed).strand(share -> {
						double angle = head - (1.0 - share) * 1.25;
						double radius = (2.25 - 0.3 * share) * size;
						return middle.add(Math.cos(angle) * radius, 0.1 - StormEyeEntity.MIDDLE, Math.sin(angle) * radius);
					}, 0.0f, 1.0f, 9, 0.13f, 0.0f, seed + 9000 + i * 50);
				}
			}

			// Arrows and the like show the way they went.
			for (Entity passenger : eye.getPassengers()) {
				if (passenger instanceof WaterShotEntity) {
					continue;
				}
				wind.pale().alpha(0.9f);
				for (int i = 1; i <= 16; i++) {
					Vec3 place = eye.trail(passenger, 1.0 - partialTick + i / 16.0 * WIND_TRAIL);
					if (place != null) {
						wind.puff(middle.add(place).add(0.0, passenger.getBbHeight() * 0.5, 0.0), 0.12f * (1.0f - i / 20.0f), seed + 12000 + passenger.getId() * 20 + i);
					}
				}
			}
		}

		private void drawWater(MultiBufferSource buffers, LivingEntity owner, float partialTick) {
			Vec3 middle = owner.getPosition(partialTick).add(0.0, StormEyeEntity.MIDDLE, 0.0);
			for (Entity passenger : eye.getPassengers()) {
				if (!(passenger instanceof WaterShotEntity shot)) {
					continue;
				}
				float charge = shot.charge();
				WaterBlobs water = WaterBlobs.at(buffers, middle);
				int puffs = 44 + Math.round(40 * charge);
				float thick = Mth.lerp(charge, 0.16f, 0.27f);
				for (int i = 0; i < puffs; i++) {
					float share = (i + 1) / (float) puffs;
					Vec3 place = eye.trail(shot, 1.0 - partialTick + share * WATER_TRAIL);
					if (place == null) {
						break;
					}
					int seed = shot.getId() * 53 + i;
					Vec3 beside = WaterBlobs.onBall(i, puffs).yRot((age + partialTick) * 0.2f).scale(thick * 0.75 * (1.0 - 0.5 * share));
					water.blob(middle.add(place).add(0.0, shot.getBbHeight() * 0.5, 0.0).add(beside),
							thick * (0.75f + 0.5f * WaterBlobs.random(seed, 5)) * (1.0f - 0.75f * share), seed);
				}
			}
		}
	}
}
