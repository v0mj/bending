package com.elementalmod.client.bending;

import com.elementalmod.client.mixin.PlayerAccessor;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.CloudEntity;
import com.elementalmod.entity.CloudStepsEntity;
import com.elementalmod.network.CloudStepPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Cloud Steps on the client: lets the player jump off the air, and draws the clouds and the small puffs
 * around the feet, one for each step that is left.
 */
public final class CloudStepsEffect {
	private static final int CLOUD_PUFFS = 46;
	private static final float FADE_TICKS = 16.0f;

	private static boolean jumpWasDown;
	/** Steps used that the server has not counted yet. */
	private static int ahead;
	private static int lastLeft;

	private CloudStepsEffect() {
	}

	public static void reset() {
		jumpWasDown = false;
		ahead = 0;
	}

	/** Runs before the player moves, so that the step happens in the same tick as the key. */
	public static void beforeTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.isPaused()) {
			return;
		}
		boolean pressed = client.options.keyJump.isDown() && client.screen == null;
		boolean isNew = pressed && !jumpWasDown;
		jumpWasDown = pressed;
		CloudStepsEntity steps = CloudStepsEntity.of(player);
		if (steps == null) {
			ahead = 0;
			return;
		}
		if (steps.left() != lastLeft) {
			ahead = steps.left() > lastLeft ? 0 : Math.max(0, ahead - 1);
			lastLeft = steps.left();
		}
		if (!isNew || steps.left() - ahead <= 0 || !CloudStepsEntity.canStep(player)) {
			return;
		}
		ahead++;
		Vec3 way = player.getDeltaMovement();
		player.setDeltaMovement(way.x * 1.1, CloudStepsEntity.JUMP, way.z * 1.1);
		player.resetFallDistance();
		// In creative the second press would otherwise start to fly.
		((PlayerAccessor) player).elementalmod$setJumpTriggerTime(0);
		WindFlecks.ring(player.position(), new Vec3(0.0, 1.0, 0.0), 1.1f, 8);
		ClientPlayNetworking.send(CloudStepPayload.INSTANCE);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof CloudEntity cloud) {
				Vec3 middle = cloud.position().add(0.0, 0.1, 0.0);
				if (cloud.tickCount == 1) {
					for (int i = 0; i < 12; i++) {
						Vec3 out = new Vec3(Math.cos(i * 0.5236), 0.0, Math.sin(i * 0.5236));
						WindFlecks.puff(middle.add(out.scale(0.6)), out.scale(0.09 + 0.05 * WindFlecks.chance()).add(0.0, -0.02, 0.0), 0.13f);
					}
				} else if (WindFlecks.chance() < 0.12f) {
					WindFlecks.puff(middle.add(WindFlecks.spread(1.8), -0.1, WindFlecks.spread(1.8)), new Vec3(0.0, -0.02, 0.0), 0.08f);
				}
			}
		}
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		boolean drawn = false;
		for (Entity entity : context.world().entitiesForRendering()) {
			if (entity instanceof CloudEntity cloud) {
				drawCloud(WindPuffs.at(buffers, cloud.position().add(0.0, 0.6, 0.0)), cloud, partialTick);
				drawn = true;
			} else if (entity instanceof CloudStepsEntity steps && steps.owner() != null) {
				drawFeet(steps, steps.owner(), buffers, partialTick);
				drawn = true;
			}
		}
		if (drawn) {
			buffers.endBatch(WindPuffs.RENDER_TYPE);
		}
	}

	/** Flat on top where one stands, round and darker below. It springs open and thins out at the end. */
	private static void drawCloud(WindPuffs wind, CloudEntity cloud, float partialTick) {
		float age = cloud.tickCount + partialTick;
		float opened = Math.min(1.0f, age / 4.0f);
		opened = opened * (1.0f + 0.35f * Mth.sin(opened * Mth.PI));
		float left = Mth.clamp((CloudEntity.LIFETIME_TICKS - age) / FADE_TICKS, 0.0f, 1.0f);
		// It gives way a little when somebody lands on it.
		float sunk = 0.12f * Mth.sin(Math.min(1.0f, age / 9.0f) * Mth.PI);
		Vec3 center = cloud.getPosition(partialTick).add(0.0, 0.1 - sunk + 0.03 * Mth.sin(age * 0.12f), 0.0);
		int seed = cloud.getId() * 53;
		for (int i = 0; i < CLOUD_PUFFS; i++) {
			double out = Math.sqrt((i + 0.5) / CLOUD_PUFFS);
			double angle = i * 2.399963 + age * 0.012;
			float random = WaterBlobs.random(seed + i, 11);
			double low = -0.34 * (1.0 - out * out) * random;
			float size = (0.4f - 0.16f * (float) out + 0.08f * WaterBlobs.random(seed + i, 12)) * opened * (0.35f + 0.65f * left);
			Vec3 at = center.add(Math.cos(angle) * out * 0.95 * opened, low + 0.08, Math.sin(angle) * out * 0.95 * opened);
			(random > 0.6f ? wind.deep() : wind.pale()).alpha(0.4f + 0.6f * left).puff(at, size, seed + i);
		}
	}

	private static void drawFeet(CloudStepsEntity steps, LivingEntity owner, MultiBufferSource buffers, float partialTick) {
		Vec3 feet = owner.getPosition(partialTick);
		WindPuffs wind = WindPuffs.at(buffers, feet.add(0.0, 0.5, 0.0)).pale();
		float time = steps.tickCount + partialTick;
		for (int i = 0; i < steps.left(); i++) {
			float angle = i * Mth.TWO_PI / CloudStepsEntity.STEPS + time * 0.2f;
			Vec3 at = feet.add(0.46 * Mth.cos(angle), 0.1 + 0.05 * Mth.sin(time * 0.3f + i * 2.0f), 0.46 * Mth.sin(angle));
			wind.alpha(1.0f).puff(at, 0.12f, 7000 + i);
			wind.alpha(0.6f).puff(at.add(0.09 * Mth.sin(angle), 0.0, -0.09 * Mth.cos(angle)), 0.08f, 7100 + i);
		}
	}
}
