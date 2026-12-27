package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.client.render.WindPuffs;
import com.elementalmod.entity.TornadoEntity;
import com.elementalmod.entity.TornadoEntity.Load;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the tornado: bands of puffs that wind up a funnel, which sways and drags behind when it moves. With
 * water in it real water winds up between them, with fire it glows and throws sparks.
 */
public final class TornadoEffect {
	private static final int BANDS = 4;
	private static final int BAND_PUFFS = 64;
	private static final int FILL_PUFFS = 150;
	private static final int WATER_PUFFS = 330;
	private static final int FIRE = 0xFF7A1E;
	private static final int FIRE_LIGHT = 0xFFC94A;
	private static final int EMBER = 0xB8321A;

	private static final Map<TornadoEntity, Look> LOOKS = new HashMap<>();

	private TornadoEffect() {
	}

	public static void reset() {
		LOOKS.clear();
	}

	/** Whether a player still holds the key and makes a tornado grow. */
	static boolean isGrowing(Player player) {
		return LOOKS.keySet().stream().anyMatch(tornado -> tornado.owner() == player && tornado.isHeld());
	}

	static boolean isSteering(Player player) {
		return LOOKS.keySet().stream().anyMatch(tornado -> tornado.owner() == player && !tornado.isHeld());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof TornadoEntity tornado) {
				tick(client, tornado, LOOKS.computeIfAbsent(tornado, key -> new Look(tornado.position())));
			}
		}
	}

	private static void tick(Minecraft client, TornadoEntity tornado, Look look) {
		look.tick(tornado);
		float size = tornado.size(1.0f);
		float height = TornadoEntity.height(size);
		Vec3 foot = tornado.position();
		for (int i = 0; i < 4 + Math.round(5 * size); i++) {
			double angle = WindFlecks.chance() * Mth.TWO_PI;
			double out = 0.5 + (0.7 + 0.9 * size) * WindFlecks.chance();
			Vec3 around = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
			Vec3 way = new Vec3(-around.z, 0.0, around.x).scale(0.2 + 0.12 * size).subtract(around.scale(0.03)).add(0.0, 0.07 + 0.14 * WindFlecks.chance(), 0.0);
			WindFlecks.lift(client.level, foot.add(around.scale(out)).add(0.0, 0.1, 0.0), way);
		}
		if (tornado.tickCount % 7 == 0) {
			WindFlecks.ring(foot.add(0.0, 0.15, 0.0), new Vec3(0.0, 1.0, 0.0), 1.5f + 1.1f * size, 9);
		}
		for (int i = 0; i < 3; i++) {
			float share = WindFlecks.chance();
			double angle = WindFlecks.chance() * Mth.TWO_PI;
			Vec3 skin = look.on(tornado, share, angle, 1.05, 1.0f);
			Vec3 way = new Vec3(-Math.sin(angle), 0.1, Math.cos(angle)).scale(0.24);
			if (tornado.load() == Load.WATER) {
				WaterDrops.spray(skin, way, 0.12f);
			} else if (tornado.load() == Load.FIRE) {
				client.level.addParticle(i == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, skin.x, skin.y, skin.z, way.x * 0.6, 0.06, way.z * 0.6);
			} else if (share > 0.4f) {
				WindFlecks.puff(skin, way, 0.12f + 0.08f * size);
			}
		}
		if (tornado.load() == Load.FIRE && tornado.tickCount % 3 == 0) {
			client.level.addParticle(ParticleTypes.LARGE_SMOKE, foot.x, foot.y + height, foot.z, 0.0, 0.08, 0.0);
		}
	}

	public static void onRemoved(TornadoEntity tornado) {
		Look look = LOOKS.remove(tornado);
		if (look == null || Minecraft.getInstance().level == null) {
			return;
		}
		float size = tornado.size(1.0f);
		for (int i = 0; i < 70; i++) {
			float share = (i + 0.5f) / 70.0f;
			double angle = i * 2.399963;
			Vec3 way = new Vec3(-Math.sin(angle) + 0.5 * Math.cos(angle), 0.15, Math.cos(angle) + 0.5 * Math.sin(angle)).scale(0.2 + 0.15 * size);
			WindFlecks.puff(look.on(tornado, share, angle, 1.0, 1.0f), way, 0.2f + 0.2f * share);
		}
		WindFlecks.burst(Minecraft.getInstance().level, tornado.position().add(0.0, 0.3, 0.0), new Vec3(0.0, 1.0, 0.0), 14, 0.3, 2.4f + 2.0f * size);
	}

	public static void render(WorldRenderContext context) {
		if (LOOKS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		LOOKS.forEach((tornado, look) -> {
			if (look.water > 0.0f) {
				drawWater(WaterBlobs.at(buffers, tornado.position().add(0.0, 1.0, 0.0)), tornado, look, partialTick);
			}
		});
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
		LOOKS.forEach((tornado, look) -> drawWind(WindPuffs.at(buffers, tornado.position().add(0.0, 2.0, 0.0)), tornado, look, partialTick));
		buffers.endBatch(WindPuffs.RENDER_TYPE);
	}

	private static void drawWind(WindPuffs wind, TornadoEntity tornado, Look look, float partialTick) {
		float size = tornado.size(partialTick);
		float age = tornado.tickCount + partialTick;
		float opened = Mth.clamp(age / 8.0f, 0.0f, 1.0f);
		float large = Mth.lerp(size, 0.75f, 1.45f);
		if (look.fire > 0.5f) {
			wind.glowing();
		}
		for (int band = 0; band < BANDS; band++) {
			for (int i = 0; i < BAND_PUFFS; i++) {
				int seed = tornado.getId() * 37 + band * 100 + i;
				float share = Mth.frac((i + 0.5f) / BAND_PUFFS + age * 0.004f);
				if (share > opened) {
					continue;
				}
				// Wound up tight at the foot and loose at the top.
				double angle = band * Mth.TWO_PI / BANDS + 7.5 * Math.sqrt(share) - age * 0.42 + 0.34 * (WaterBlobs.random(seed, 6) - 0.5);
				Vec3 at = look.on(tornado, share, angle, 0.88 + 0.22 * WaterBlobs.random(seed, 4), partialTick);
				color(band % 2 == 0 ? wind.pale() : wind.deep(), look.fire, seed, share);
				// Thin at both ends, so nothing appears or ends at once.
				float ends = Math.min(1.0f, Math.min(share * 14.0f, (1.0f - share) * 9.0f));
				wind.alpha(0.95f).puff(at, Mth.lerp(share, 0.17f, 0.5f) * large * ends * (0.75f + 0.5f * WaterBlobs.random(seed, 7)), seed);
			}
		}
		for (int i = 0; i < FILL_PUFFS; i++) {
			int seed = tornado.getId() * 37 + 2000 + i;
			float share = (float) Math.pow((i + 0.5f) / FILL_PUFFS, 0.7);
			if (share > opened) {
				continue;
			}
			double angle = i * 2.399963 - age * (0.5 - 0.2 * share);
			color(wind.mixed(), look.fire, seed, share);
			wind.alpha(0.5f).puff(look.on(tornado, share, angle, 0.55 + 0.4 * WaterBlobs.random(seed, 4), partialTick),
					Mth.lerp(share, 0.2f, 0.62f) * large, seed);
		}
		// A skirt of dust around the foot.
		for (int i = 0; i < 26; i++) {
			int seed = tornado.getId() * 37 + 3000 + i;
			double angle = i * 2.399963 - age * 0.3;
			double out = (0.6 + 0.8 * WaterBlobs.random(seed, 4)) * (0.8 + 0.8 * size) * opened;
			color(wind.deep(), look.fire, seed, 0.0f);
			wind.alpha(0.6f).puff(tornado.getPosition(partialTick).add(Math.cos(angle) * out, 0.15 + 0.2 * WaterBlobs.random(seed, 5), Math.sin(angle) * out), 0.26f * large, seed);
		}
	}

	private static void color(WindPuffs wind, float fire, int seed, float share) {
		float random = WaterBlobs.random(seed, 9);
		// Bright at the foot, dark red toward the top.
		wind.tint(random < 0.4f - 0.3f * share ? FIRE_LIGHT : random > 1.0f - 0.5f * share ? EMBER : FIRE, 0.88f * fire);
	}

	private static void drawWater(WaterBlobs water, TornadoEntity tornado, Look look, float partialTick) {
		float size = tornado.size(partialTick);
		float age = tornado.tickCount + partialTick;
		float large = Mth.lerp(size, 0.75f, 1.4f);
		for (int i = 0; i < WATER_PUFFS; i++) {
			int band = i % 3;
			int seed = tornado.getId() * 41 + i;
			float share = Mth.frac((i / 3 + 0.5f) / (WATER_PUFFS / 3.0f) + age * 0.006f);
			// It climbs up from below as soon as there is some.
			if (share > look.water) {
				continue;
			}
			double angle = band * Mth.TWO_PI / 3.0 + 0.7 + 7.5 * Math.sqrt(share) - age * 0.42 + 0.42 * (WaterBlobs.random(seed, 6) - 0.5);
			Vec3 at = look.on(tornado, share, angle, 0.94 + 0.16 * WaterBlobs.random(seed, 4), partialTick);
			float part = Mth.lerp(share, 0.17f, 0.36f) * large * Math.min(1.0f, (1.0f - share) * 9.0f) * (0.6f + 0.6f * WaterBlobs.random(seed, 7));
			if (WaterBlobs.random(seed, 9) < 0.26f) {
				water.foam(at, part * 0.7f, seed);
			} else {
				water.blob(at, part, seed);
			}
		}
	}

	/** How a tornado looks beyond what the server says: how far it drags behind, and how full of water or fire it is. */
	private static final class Look {
		/** Where its top is, which follows the foot late. */
		private Vec3 top;
		private Vec3 oldTop;
		private float water;
		private float fire;

		private Look(Vec3 foot) {
			top = foot;
			oldTop = foot;
		}

		private void tick(TornadoEntity tornado) {
			oldTop = top;
			top = top.lerp(tornado.position(), 0.13);
			water = Mth.clamp(water + (tornado.load() == Load.WATER ? 0.08f : -0.08f), 0.0f, 1.0f);
			fire = Mth.clamp(fire + (tornado.load() == Load.FIRE ? 0.12f : -0.08f), 0.0f, 1.0f);
		}

		/** A place on the funnel. The share goes from the foot to the top, and out is 1 on its skin. */
		private Vec3 on(TornadoEntity tornado, float share, double angle, double out, float partialTick) {
			float size = tornado.size(partialTick);
			float age = tornado.tickCount + partialTick;
			Vec3 foot = tornado.getPosition(partialTick);
			Vec3 drag = oldTop.lerp(top, partialTick).subtract(foot).multiply(1.0, 0.0, 1.0).scale(share * share);
			double sway = 0.55 * (0.5 + size) * share;
			double reach = TornadoEntity.radius(size, share) * out;
			return foot.add(drag).add(sway * Math.sin(age * 0.09 + share * 3.2) + Math.cos(angle) * reach, share * TornadoEntity.height(size),
					sway * Math.cos(age * 0.075 + share * 2.6) + Math.sin(angle) * reach);
		}
	}
}
