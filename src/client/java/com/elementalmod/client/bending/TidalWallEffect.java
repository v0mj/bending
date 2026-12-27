package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.TidalWallEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws the wave that stands before a player: water streams up its face, curls over at the top and breaks in foam. */
public final class TidalWallEffect {
	/** Between two columns of puffs, in blocks. */
	private static final double COLUMN = 0.39;
	private static final int ROWS = 11;
	private static final int ALPHA = 225;
	/** Whoever stands right behind it has to see what comes. */
	private static final int ALPHA_OWN_EYES = 105;
	private static final int FADE_TICKS = 5;

	private static final RandomSource RANDOM = RandomSource.create();

	private TidalWallEffect() {
	}

	/** Whether a player still holds the key and makes a wall grow. */
	static boolean isGrowing(Player player) {
		for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
			if (entity instanceof TidalWallEntity wall && wall.isHeld() && wall.isOwnedBy(player)) {
				return true;
			}
		}
		return false;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof TidalWallEntity wall)) {
				continue;
			}
			Wave wave = new Wave(wall, 1.0f);
			for (int i = 0; i < (wall.isRolling() ? 7 : wall.isHeld() ? 4 : 2); i++) {
				double beside = (2.0 * RANDOM.nextDouble() - 1.0) * wave.half;
				WaterDrops.drip(wave.at(beside, 1.0), wave.ahead.scale(wall.isRolling() ? 0.35 : 0.06));
				if (wall.isRolling() || wall.isHeld() || wall.tickCount < TidalWallEntity.RISE_TICKS) {
					WaterDrops.spray(wave.at(beside, 0.05).add(wave.ahead.scale(0.5)),
							wave.ahead.scale(wall.isRolling() ? 0.3 : 0.08).add(0.0, 0.1 + 0.15 * RANDOM.nextDouble(), 0.0), 0.22f);
				}
			}
		}
	}

	/** It breaks along its whole width. */
	public static void onRemoved(TidalWallEntity wall) {
		Wave wave = new Wave(wall, 1.0f);
		for (int i = -3; i <= 3; i++) {
			WaterDrops.burst(wave.at(i * wave.half / 3.5, 0.35), 0.6 * wave.puff, 20, 0.22, 0.34f * wave.puff);
		}
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		Minecraft client = Minecraft.getInstance();
		MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
		boolean drawn = false;
		for (Entity entity : context.world().entitiesForRendering()) {
			if (entity instanceof TidalWallEntity wall) {
				boolean ownEyes = client.options.getCameraType().isFirstPerson() && client.getCameraEntity() != null
						&& wall.isOwnedBy(client.getCameraEntity());
				WaterBlobs water = WaterBlobs.at(buffers, wall.position().add(0.0, 1.0, 0.0));
				draw(water, new Wave(wall, partialTick), ownEyes ? ALPHA_OWN_EYES : ALPHA);
				drawn = true;
			}
		}
		if (drawn) {
			buffers.endBatch(WaterBlobs.RENDER_TYPE);
		}
	}

	private static void draw(WaterBlobs water, Wave wave, int alpha) {
		water.alpha(alpha);
		// A wall that grows gets new columns at its ends. The others keep their place.
		int last = (int) Math.ceil(wave.half / COLUMN);
		for (int column = -last; column <= last; column++) {
			double beside = column * COLUMN;
			float puff = wave.puff * Mth.clamp((float) ((wave.half - Math.abs(beside)) / COLUMN) + 1.0f, 0.0f, 1.0f);
			for (int row = 0; row < ROWS; row++) {
				int seed = column * ROWS + row;
				// Each puff rises along the face again and again.
				float along = Mth.frac((row + 0.6f * WaterBlobs.random(column, 5)) / ROWS + wave.age * 0.022f);
				double thick = 0.45 * (WaterBlobs.random(seed, 6) - 0.5);
				Vec3 at = wave.at(beside + 0.25 * (WaterBlobs.random(seed, 8) - 0.5), along).add(wave.ahead.scale(thick));
				// It is born and dies small, so the loop does not show.
				float size = 0.42f * Math.min(1.0f, 7.0f * Math.min(along, 1.0f - along)) * wave.grown * puff;
				float streak = 0.3f * (WaterBlobs.random(column, 9) - 0.5f) + 0.22f * (WaterBlobs.random(seed, 7) - 0.5f);
				water.shaded(at, size, seed, 0.12f + 0.68f * along * along + streak);
			}
			for (int i = 0; i < 2; i++) {
				int seed = 1000 + column * 4 + i;
				float bob = Mth.sin(wave.age * 0.25f + seed * 2.4f);
				Vec3 crest = wave.at(beside + 0.18 * i, 0.97 + 0.05 * i).add(0.0, 0.07 * bob, 0.0);
				water.foam(crest, (0.25f + 0.08f * bob) * wave.grown * puff, seed);
				Vec3 foot = wave.at(beside + 0.18 * i, 0.0).add(wave.ahead.scale((wave.rolling > 0.0f ? 0.75 : 0.35) + 0.12 * bob));
				water.foam(foot.add(0.0, 0.12, 0.0), (0.24f + 0.07f * bob) * wave.grown * puff, seed + 2);
			}
		}
	}

	/** The shape of the wall at one moment. */
	private static final class Wave {
		private final Vec3 base;
		private final Vec3 ahead;
		private final Vec3 side;
		private final float age;
		/** From 0 to 1 as it leans over and rolls. */
		private final float rolling;
		private final float grown;
		private final double half;
		private final double height;
		/** How much larger the puffs are than those of a wall that was only tapped. */
		private final float puff;

		private Wave(TidalWallEntity wall, float partialTick) {
			float size = wall.size(partialTick);
			half = TidalWallEntity.halfWidth(size);
			height = TidalWallEntity.height(size);
			puff = 1.0f + 0.3f * size;
			base = wall.getPosition(partialTick);
			ahead = wall.ahead();
			side = wall.side();
			age = wall.tickCount - 1 + partialTick;
			float rolled = wall.isRolling() ? wall.rollTicks() - 1 + partialTick : 0.0f;
			rolling = Mth.clamp(rolled / 5.0f, 0.0f, 1.0f);
			float risen = Mth.clamp((age - 1.0f) / (TidalWallEntity.RISE_TICKS - 1), 0.0f, 1.0f);
			// A little too high at first, then it settles.
			float swell = risen * (1.0f + 0.35f * Mth.sin(Mth.PI * risen));
			float left = Mth.clamp((wall.rollLength() + 1 - rolled) / FADE_TICKS, 0.35f, 1.0f);
			grown = swell * left;
		}

		/** A place on its face, so many blocks beside the middle and from 0 at the foot to 1 at the tip of the curl. */
		private Vec3 at(double beside, double along) {
			double edge = beside / half;
			double high = height * grown * (1.0 - 0.3 * edge * edge + 0.05 * Math.sin(age * 0.18 + beside * 1.7));
			double curl = Math.max(0.0, along - 0.45);
			double lean = (0.35 * along * along + 3.4 * curl * curl) * (0.75 + 0.75 * rolling) * grown * height / 3.2;
			return base.add(side.scale(beside)).add(ahead.scale(TidalWallEntity.bow(beside) + lean - 0.25))
					.add(0.0, high * Math.sin(1.95 * along), 0.0);
		}
	}
}
