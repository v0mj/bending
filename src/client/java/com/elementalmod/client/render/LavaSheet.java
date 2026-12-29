package com.elementalmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lava that lies on the ground: the game's own moving lava, cut into squares of four pixels that follow every step of the
 * ground. Where it cools, plates of black stone swim on it, until all of it is stone.
 */
public final class LavaSheet {
	public static final RenderType RENDER_TYPE = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);

	/** Cells to a block. */
	private static final int FINE = 4;
	private static final double CELL = 1.0 / FINE;
	private static final double SEARCH_ABOVE = 1.3;
	private static final double SEARCH_BELOW = 3.0;
	private static final double THICKNESS = 0.07;
	private static final double PLATE = 0.045;
	private static final double WAVE = 0.028;
	private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
	private static final PoseStack.Pose POSE = new PoseStack().last();

	private final Map<Long, Cell> cells = new HashMap<>();
	private int light = LightTexture.FULL_BRIGHT;

	/** One square of it. */
	public static final class Cell {
		private final int x;
		private final int z;
		private final double ground;
		/** Decides when it turns to stone, together with its neighbors. */
		private final float noise;
		/** Decides when it goes, on its own. */
		private final float own;
		private float born;

		private Cell(int x, int z, double ground, float born) {
			this.x = x;
			this.z = z;
			this.ground = ground;
			this.born = born;
			noise = noise(x * 0.42f, z * 0.42f);
			own = WaterBlobs.random(x * 7919 + z, 4);
		}

		/** The time that stamp was told when it got here. */
		public float born() {
			return born;
		}

		public Vec3 place() {
			return new Vec3((x + 0.5) * CELL, ground + THICKNESS, (z + 0.5) * CELL);
		}
	}

	/** How hot a cell is: 1 is all lava, 0 is all stone, and from there to -1 it goes, bit by bit. */
	public interface Heat {
		float of(Cell cell);
	}

	/** Pours lava around a place. Where there already is some, it is as good as new again. */
	public void pour(ClientLevel level, Vec3 center, double radius, float now) {
		int reach = Mth.ceil(radius * 1.2 * FINE);
		int middleX = Mth.floor(center.x * FINE);
		int middleZ = Mth.floor(center.z * FINE);
		for (int x = middleX - reach; x <= middleX + reach; x++) {
			for (int z = middleZ - reach; z <= middleZ + reach; z++) {
				double atX = (x + 0.5) * CELL;
				double atZ = (z + 0.5) * CELL;
				if (Math.hypot(atX - center.x, atZ - center.z) > radius * (0.78 + 0.42 * noise(x * 0.3f + 40.0f, z * 0.3f))) {
					continue;
				}
				Cell before = cells.get(key(x, z));
				if (before != null) {
					before.born = now;
					continue;
				}
				Vec3 top = new Vec3(atX, center.y + SEARCH_ABOVE, atZ);
				BlockHitResult hit = level.clip(new ClipContext(top, top.subtract(0.0, SEARCH_ABOVE + SEARCH_BELOW, 0.0), ClipContext.Block.COLLIDER,
						ClipContext.Fluid.ANY, CollisionContext.empty()));
				if (hit.getType() != HitResult.Type.MISS && !hit.isInside()) {
					cells.put(key(x, z), new Cell(x, z, hit.getLocation().y, now));
				}
			}
		}
		BlockPos above = BlockPos.containing(center.x, center.y + 0.6, center.z);
		int there = LevelRenderer.getLightColor(level, above);
		// Its own glow falls on the plates.
		light = LightTexture.pack(Math.max(11, LightTexture.block(there)), LightTexture.sky(there));
	}

	public void dropOlder(float time) {
		cells.values().removeIf(cell -> cell.born < time);
	}

	public boolean isEmpty() {
		return cells.isEmpty();
	}

	/** Any cell, for a bubble or a spark, or null. */
	@Nullable
	public Cell any(float chance) {
		if (cells.isEmpty()) {
			return null;
		}
		List<Cell> all = new ArrayList<>(cells.values());
		return all.get(Math.min(all.size() - 1, (int) (chance * all.size())));
	}

	public static VertexConsumer in(MultiBufferSource buffers) {
		return buffers.getBuffer(RENDER_TYPE);
	}

	public void draw(VertexConsumer out, Vec3 camera, float ticks, Heat heat) {
		var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
		TextureAtlasSprite molten = atlas.apply(ResourceLocation.withDefaultNamespace("block/lava_still"));
		TextureAtlasSprite plate = atlas.apply(ResourceLocation.withDefaultNamespace("block/blackstone"));
		Map<Long, Double> tops = new HashMap<>(cells.size() * 2);
		Map<Long, Float> heats = new HashMap<>(cells.size() * 2);
		cells.forEach((key, cell) -> {
			float hot = heat.of(cell);
			if (hot > -cell.own) {
				heats.put(key, hot);
				tops.put(key, cell.ground + THICKNESS * Mth.clamp(1.0f + 0.7f * hot, 0.3f, 1.0f) + (isStone(cell, hot) ? PLATE : 0.0));
			}
		});
		heats.forEach((key, hot) -> {
			Cell cell = cells.get(key);
			boolean stone = isStone(cell, hot);
			TextureAtlasSprite sprite = stone ? plate : molten;
			double low = tops.get(key);
			// The hottest is in the middle, and it gets red toward the edge and the plates.
			int cold = 0;
			for (int[] side : SIDES) {
				Long next = key(cell.x + side[0], cell.z + side[1]);
				cold += !heats.containsKey(next) || isStone(cells.get(next), heats.get(next)) ? 1 : 0;
			}
			float bright = stone ? 0.82f + 0.3f * cell.own : 1.0f;
			float green = stone ? bright : cold == 0 ? 1.0f : cold == 1 ? 0.76f : 0.6f;
			float blue = stone ? bright : cold == 0 ? 1.0f : 0.55f;
			int color = pack(Math.min(1.0f, bright), Math.min(1.0f, green), Math.min(1.0f, blue));
			int lit = stone ? light : LightTexture.FULL_BRIGHT;
			double x0 = cell.x * CELL;
			double z0 = cell.z * CELL;
			double x1 = x0 + CELL;
			double z1 = z0 + CELL;
			float u0 = Math.floorMod(cell.x, FINE) / (float) FINE;
			float v0 = Math.floorMod(cell.z, FINE) / (float) FINE;
			float u1 = u0 + 1.0f / FINE;
			float v1 = v0 + 1.0f / FINE;
			double y00 = low + (stone ? 0.0 : wave(x0, z0, ticks));
			double y01 = low + (stone ? 0.0 : wave(x0, z1, ticks));
			double y11 = low + (stone ? 0.0 : wave(x1, z1, ticks));
			double y10 = low + (stone ? 0.0 : wave(x1, z0, ticks));
			vertex(out, camera, x0, y00, z0, sprite.getU(u0), sprite.getV(v0), color, lit);
			vertex(out, camera, x0, y01, z1, sprite.getU(u0), sprite.getV(v1), color, lit);
			vertex(out, camera, x1, y11, z1, sprite.getU(u1), sprite.getV(v1), color, lit);
			vertex(out, camera, x1, y10, z0, sprite.getU(u1), sprite.getV(v0), color, lit);
			int shadow = pack(Math.min(1.0f, bright * 0.8f), Math.min(1.0f, green * 0.62f), Math.min(1.0f, blue * 0.55f));
			for (int side = 0; side < SIDES.length; side++) {
				Double other = tops.get(key(cell.x + SIDES[side][0], cell.z + SIDES[side][1]));
				double foot = other == null ? cell.ground - 0.03 : other - (stone ? WAVE : 0.0);
				if (foot > low - 0.02) {
					continue;
				}
				double ax = side == 1 ? x1 : x0;
				double az = side == 2 ? z1 : z0;
				double bx = side == 3 ? x0 : x1;
				double bz = side == 0 ? z0 : z1;
				double ay = low + (stone ? 0.0 : wave(ax, az, ticks));
				double by = low + (stone ? 0.0 : wave(bx, bz, ticks));
				float deep = Math.min(1.0f, v0 + (float) Math.min(0.9, low - foot));
				vertex(out, camera, ax, ay, az, sprite.getU(u0), sprite.getV(v0), shadow, lit);
				vertex(out, camera, bx, by, bz, sprite.getU(u1), sprite.getV(v0), shadow, lit);
				vertex(out, camera, bx, foot, bz, sprite.getU(u1), sprite.getV(deep), shadow, lit);
				vertex(out, camera, ax, foot, az, sprite.getU(u0), sprite.getV(deep), shadow, lit);
			}
		});
	}

	private static boolean isStone(Cell cell, float heat) {
		return cell.noise >= heat;
	}

	private static double wave(double x, double z, float ticks) {
		return WAVE * (Math.sin(x * 2.3 + ticks * 0.09) + Math.sin(z * 2.7 - ticks * 0.07 + x)) * 0.5;
	}

	private static int pack(float red, float green, float blue) {
		return 0xFF000000 | Math.round(red * 255.0f) << 16 | Math.round(green * 255.0f) << 8 | Math.round(blue * 255.0f);
	}

	private static void vertex(VertexConsumer out, Vec3 camera, double x, double y, double z, float u, float v, int color, int light) {
		// The normal points up so the game's entity shading leaves it evenly lit.
		out.addVertex(POSE, (float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z)).setColor(color).setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(POSE, 0.0f, 1.0f, 0.0f);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** Smooth patches from 0 to 1. */
	private static float noise(float x, float z) {
		int left = Mth.floor(x);
		int front = Mth.floor(z);
		float shareX = (float) Mth.smoothstep(x - left);
		float shareZ = (float) Mth.smoothstep(z - front);
		return Mth.lerp(shareZ, Mth.lerp(shareX, at(left, front), at(left + 1, front)), Mth.lerp(shareX, at(left, front + 1), at(left + 1, front + 1)));
	}

	private static float at(int x, int z) {
		return WaterBlobs.random(x * 7349 + z * 31, 5);
	}
}
