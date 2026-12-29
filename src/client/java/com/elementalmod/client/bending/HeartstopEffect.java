package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.HeartstopEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws Heartstop: a heart of blood that beats above the fist of the bender, and veins that join it to the chest it belongs to. */
public final class HeartstopEffect {
	private static final int HEART_PUFFS = 120;
	private static final float HEART_SIZE = 0.3f;
	/** In the player's own view it is closer. */
	private static final float VIEW_SIZE = 0.21f;
	private static final int VEINS = 3;
	private static final float GRAB_TICKS = 6.0f;

	private static final Map<HeartstopEntity, Vec3> HEARTS = new HashMap<>();

	private HeartstopEffect() {
	}

	public static void reset() {
		HEARTS.clear();
	}

	public static boolean isClutching(Player player) {
		return HEARTS.keySet().stream().anyMatch(heart -> heart.owner() == player);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof HeartstopEntity heart) || heart.target() == null || heart.owner() == null) {
				continue;
			}
			Vec3 chest = chest(heart.target(), 1.0f);
			Vec3 fist = fist(heart.owner(), client.gameRenderer.getMainCamera(), 1.0f);
			HEARTS.put(heart, fist);
			if (HeartstopEntity.isBeat(heart.tickCount)) {
				WaterDrops.burstBlood(chest, 10 + heart.tickCount / 5, 0.13 + 0.001 * heart.tickCount, 0.13f);
			} else if (heart.tickCount % 3 == 0) {
				WaterDrops.bleed(heart.target().position().add(Math.random() * 0.5 - 0.25, 0.2 + 0.6 * Math.random(), Math.random() * 0.5 - 0.25), Vec3.ZERO);
			}
			if (heart.tickCount % 5 == 0) {
				WaterDrops.bleed(fist.add(0.0, -0.1, 0.0), Vec3.ZERO);
			}
		}
	}

	/** The heart bursts in the hand. */
	public static void onRemoved(HeartstopEntity heart) {
		Vec3 fist = HEARTS.remove(heart);
		if (fist == null || Minecraft.getInstance().level == null) {
			return;
		}
		WaterDrops.burstBlood(fist, 12, 0.08, 0.07f);
		if (heart.target() != null) {
			WaterDrops.burstBlood(chest(heart.target(), 1.0f), 40, 0.24, 0.19f);
		}
	}

	public static void render(WorldRenderContext context) {
		if (HEARTS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		HEARTS.keySet().forEach(heart -> {
			if (heart.target() != null && heart.owner() != null) {
				draw(buffers, context.camera(), heart, partialTick);
			}
		});
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	private static void draw(MultiBufferSource buffers, Camera camera, HeartstopEntity heart, float partialTick) {
		float ticks = heart.tickCount + partialTick;
		float grabbed = BendingClip.smooth(ticks / GRAB_TICKS);
		float beat = HeartstopEntity.beat(ticks);
		int seed = heart.getId() * 211;
		boolean ownEyes = heart.owner() == Minecraft.getInstance().player && !camera.isDetached();
		Vec3 fist = fist(heart.owner(), camera, partialTick);
		Vec3 chest = chest(heart.target(), partialTick);
		WaterBlobs blood = WaterBlobs.blood(buffers, chest);
		for (int vein = 0; vein < VEINS; vein++) {
			vein(blood, chest, fist, vein, grabbed, ticks, beat, ownEyes ? 0.7f : 1.0f, seed + 300 + 200 * vein);
		}
		// Its own blood gathers around the chest.
		for (int i = 0; i < 16; i++) {
			float angle = i * Mth.TWO_PI / 16.0f + ticks * 0.13f;
			double around = heart.target().getBbWidth() * (0.62 + 0.22 * beat);
			blood.blob(chest.add(around * Mth.cos(angle), 0.12 * Mth.sin(angle * 3.0f + ticks * 0.2f), around * Mth.sin(angle)), 0.085f * grabbed, seed + 200 + i);
		}
		drawHeart(blood, camera, fist, (ownEyes ? VIEW_SIZE : HEART_SIZE) * grabbed * (0.88f + 0.34f * beat), beat, seed);
	}

	/** Always faces the camera, because only then it is a heart. */
	private static void drawHeart(WaterBlobs blood, Camera camera, Vec3 place, float size, float beat, int seed) {
		Vec3 right = new Vec3(camera.getLeftVector()).scale(-1.0);
		Vec3 up = new Vec3(camera.getUpVector());
		Vec3 toward = new Vec3(camera.getLookVector()).scale(-1.0);
		blood.closeLimit(0.2f);
		for (int i = 0; i < HEART_PUFFS; i++) {
			// The outline of a heart, filled from the middle to the edge. The last ones lie on the edge.
			float reach = Math.min(1.0f, Mth.sqrt((i + 0.5f) / (HEART_PUFFS * 0.8f)));
			float angle = i * 2.399963f;
			float x = (float) Math.pow(Mth.sin(angle), 3.0) * reach;
			float y = (13.0f * Mth.cos(angle) - 5.0f * Mth.cos(2.0f * angle) - 2.0f * Mth.cos(3.0f * angle) - Mth.cos(4.0f * angle)) / 16.0f * reach;
			double deep = 0.35 * Math.sqrt(1.0 - reach * reach);
			Vec3 puff = place.add(right.scale(size * x)).add(up.scale(size * (y + 0.1))).add(toward.scale(size * deep));
			boolean shines = x < -0.25f && y > 0.15f && reach < 0.8f;
			if (shines || beat > 0.45f && i % 3 == 0) {
				blood.foam(puff, size * 0.2f, seed + i);
			} else {
				blood.blob(puff, size * 0.23f, seed + i);
			}
		}
	}

	private static void vein(WaterBlobs blood, Vec3 chest, Vec3 fist, int vein, float grabbed, float ticks, float beat, float thick, int seed) {
		Vec3 way = fist.subtract(chest);
		Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
		int puffs = Mth.clamp((int) (way.length() * 7.0), 12, 90);
		double out = (vein - 1) * 0.45;
		// Each beat sends a bulge from the chest to the fist.
		float bulge = 1.15f * (1.0f - beat);
		for (int i = 0; i <= puffs * grabbed; i++) {
			float share = i / (float) puffs;
			double middle = Mth.sin(share * Mth.PI);
			float wave = share * 8.0f - ticks * 0.4f + vein * 2.1f;
			Vec3 place = chest.add(way.scale(share)).add(side.scale(middle * (out + 0.1 * Mth.sin(wave)))).add(0.0, middle * (0.25 + 0.12 * Mth.cos(wave)), 0.0);
			float pulse = beat > 0.02f ? (float) Math.exp(-90.0 * Mth.square(share - bulge)) : 0.0f;
			float near = Mth.lerp(share, 1.0f, 0.55f * thick);
			blood.blob(place, near * (0.06f + 0.11f * pulse), seed + i);
		}
	}

	private static Vec3 chest(LivingEntity target, float partialTick) {
		return target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.66, 0.0);
	}

	/** Above the right fist in the clip heartstop_stance. */
	private static Vec3 fist(LivingEntity owner, Camera camera, float partialTick) {
		if (owner == Minecraft.getInstance().player && !camera.isDetached()) {
			return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(1.15)).add(new Vec3(camera.getLeftVector()).scale(-0.42))
					.add(new Vec3(camera.getUpVector()).scale(-0.2));
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot));
		Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
		return owner.getPosition(partialTick).add(ahead.scale(0.86)).add(right.scale(0.24)).add(0.0, 1.72, 0.0);
	}
}
