package com.elementalmod.client.bending;

import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.BulwarkEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws the Bulwark: slabs that shoot up from the middle outward, and race ahead when they are kicked. */
public final class BulwarkEffect {
	/** Each slab comes this much later than the one nearer to the middle. */
	private static final float RISE_DELAY = 0.9f;
	private static final float THICKNESS = 0.62f;
	/** Their owner has to see over them. In first person only this much of them stands out of the ground. */
	private static final float LOW_HEIGHT = 1.05f;

	/** Which slabs of a wall have been seen to break. */
	private static final Map<BulwarkEntity, Integer> BROKEN = new HashMap<>();

	private BulwarkEffect() {
	}

	public static void reset() {
		BROKEN.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof BulwarkEntity wall) {
				tick(client.level, wall);
			}
		}
	}

	private static void tick(ClientLevel level, BulwarkEntity wall) {
		int broken = BROKEN.getOrDefault(wall, 0);
		for (int slab = 0; slab < wall.count(); slab++) {
			if ((broken >> slab & 1) != 0) {
				continue;
			}
			double travel = wall.travel(slab, 0.0f);
			Vec3 foot = wall.foot(slab, travel);
			if (wall.isBroken(slab)) {
				broken |= 1 << slab;
				Rubble.burst(level, wall.ground(), foot.add(0.0, 1.1, 0.0), 9, 0.6, 0.26, 0.4f);
			} else if (wall.tickCount == 1 + Math.round(RISE_DELAY * wall.fromMiddle(slab))) {
				Rubble.burst(level, wall.ground(), foot, 6, 0.4, 0.24, 0.24f);
				Rubble.heave(wall.ground(), foot.add(wall.ahead().scale(0.5)).add(Rubble.spread(0.3), 0.0, Rubble.spread(0.2)), 0.46f, 90);
				Rubble.heave(wall.ground(), foot.add(wall.ahead().scale(-0.5)).add(Rubble.spread(0.3), 0.0, Rubble.spread(0.2)), 0.4f, 90);
			} else if (travel > 0.0) {
				Rubble.heave(wall.ground(), foot.add(Rubble.spread(0.4), 0.0, Rubble.spread(0.4)), 0.3f + 0.2f * Rubble.chance(), 32);
				Rubble.fling(wall.ground(), foot.add(Rubble.spread(0.5), 0.1, Rubble.spread(0.5)), wall.ahead().scale(0.25).add(Rubble.spread(0.1), 0.18 + 0.14 * Rubble.chance(), Rubble.spread(0.1)),
						0.14f + 0.14f * Rubble.chance());
				Rubble.dust(level, wall.ground(), foot.add(Rubble.spread(0.5), 0.2, Rubble.spread(0.5)), new Vec3(0.0, 0.05, 0.0));
			}
		}
		BROKEN.put(wall, broken);
	}

	public static void onRemoved(BulwarkEntity wall) {
		Integer broken = BROKEN.remove(wall);
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || broken == null) {
			return;
		}
		for (int slab = 0; slab < wall.count(); slab++) {
			if ((broken >> slab & 1) == 0) {
				Rubble.burst(level, wall.ground(), wall.foot(slab, wall.travel(slab, 0.0f)).add(0.0, 1.1, 0.0), 9, 0.7, 0.2, 0.42f);
			}
		}
	}

	public static void draw(BulwarkEntity wall, EarthBlocks blocks, PoseStack pose, float partialTick) {
		Minecraft client = Minecraft.getInstance();
		boolean low = wall.owner() == client.player && client.getCameraEntity() == client.player && !client.gameRenderer.getMainCamera().isDetached() && !wall.isKicked();
		float ticks = wall.tickCount + partialTick;
		Vec3 origin = wall.getPosition(partialTick);
		for (int slab = 0; slab < wall.count(); slab++) {
			if (wall.isBroken(slab)) {
				continue;
			}
			int seed = wall.getId() * 11 + slab;
			int far = wall.fromMiddle(slab);
			float up = EarthBlocks.overshoot((ticks - RISE_DELAY * far) / BulwarkEntity.RISE_TICKS);
			if (up <= 0.0f) {
				continue;
			}
			double travel = wall.travel(slab, partialTick);
			// Between two ticks, so that steps of the ground do not make them jump.
			Vec3 foot = wall.foot(slab, wall.travel(slab, 0.0f)).lerp(wall.foot(slab, wall.travel(slab, 1.0f)), partialTick).subtract(origin);
			float tall = (float) BulwarkEntity.HEIGHT * (1.0f - 0.09f * far + 0.08f * WaterBlobs.random(seed, 1));
			float shown = low ? LOW_HEIGHT : tall;
			boolean flies = travel > 0.0;
			pose.pushPose();
			pose.translate(foot.x, foot.y + shown * up - tall, foot.z);
			pose.mulPose(Axis.YP.rotationDegrees(-wall.facing() + 7.0f * (slab - wall.count() / 2)));
			// They lean back while they stand, and throw themselves ahead when they are kicked.
			pose.translate(0.0f, tall - shown, 0.0f);
			pose.mulPose(Axis.XP.rotationDegrees(flies ? 13.0f + 4.0f * Mth.sin(ticks * 1.9f + slab) : -7.0f));
			pose.mulPose(Axis.ZP.rotationDegrees(5.0f * (WaterBlobs.random(seed, 2) - 0.5f) + (flies ? 3.0f * Mth.sin(ticks * 1.4f + 2.0f * slab) : 0.0f)));
			pose.translate(0.0f, shown - tall, 0.0f);
			blocks.slab(wall.ground(), (float) BulwarkEntity.SPACING * 0.97f, tall, THICKNESS, seed);
			pose.popPose();
		}
	}
}
