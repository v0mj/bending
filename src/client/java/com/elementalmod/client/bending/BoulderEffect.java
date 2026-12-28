package com.elementalmod.client.bending;

import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.entity.BoulderEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** Draws the Boulder: it turns slowly beside its owner while pieces of ground fly to it, then tumbles or rolls. */
public final class BoulderEffect {
	private static final int PIECES = 7;
	private static final int PIECES_FULL = 18;
	private static final float IDLE_TURN = 0.05f;

	private static final Map<BoulderEntity, Turn> TURNS = new HashMap<>();

	private BoulderEffect() {
	}

	public static void reset() {
		TURNS.clear();
	}

	public static boolean isGrowing(Player player) {
		BoulderEntity boulder = BoulderEntity.beside(player);
		return boulder != null && boulder.isHeld();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof BoulderEntity boulder) {
				tick(client.level, boulder, TURNS.computeIfAbsent(boulder, any -> new Turn()));
			}
		}
	}

	private static void tick(ClientLevel level, BoulderEntity boulder, Turn turn) {
		turn.old.set(turn.now);
		float size = boulder.size(1.0f);
		float radius = BoulderEntity.radius(size);
		Vec3 middle = boulder.getBoundingBox().getCenter();
		if (boulder.isCarried()) {
			turn.now.rotateLocalY(IDLE_TURN);
			if (boulder.isHeld() && boulder.tickCount > 6 && Rubble.chance() < 0.7f) {
				// Pieces jump out of the ground and up to it.
				double angle = Rubble.chance() * Mth.TWO_PI;
				double far = radius + 0.4 + 0.8 * Rubble.chance();
				Vec3 from = new Vec3(middle.x + Math.cos(angle) * far, boulder.getY() - 0.7, middle.z + Math.sin(angle) * far);
				Rubble.fling(boulder.ground(), from, middle.subtract(from).scale(0.09).add(0.0, 0.26, 0.0), 0.1f + 0.16f * Rubble.chance());
			}
			return;
		}
		Vec3 way = boulder.position().subtract(boulder.xOld, boulder.yOld, boulder.zOld);
		double level2d = way.horizontalDistance();
		if (level2d > 0.01) {
			// Rolls the way it goes.
			turn.now.rotateLocalX((float) (way.z / radius)).rotateLocalZ((float) (-way.x / radius));
		}
		if (Rubble.chance() < 0.35f + 0.5f * size) {
			Rubble.fling(boulder.ground(), middle.add(Rubble.spread(radius * 0.6), Rubble.spread(radius * 0.5), Rubble.spread(radius * 0.6)),
					way.scale(0.35).add(Rubble.spread(0.06), 0.1 * Rubble.chance(), Rubble.spread(0.06)), 0.08f + 0.14f * Rubble.chance() + 0.06f * size);
		}
		if (size > 0.3f && !boulder.isPassenger() && isLow(level, boulder)) {
			// A furrow of broken ground behind it.
			Vec3 side = new Vec3(-way.z, 0.0, way.x).normalize().scale(radius * 0.55);
			for (int hand = -1; hand <= 1; hand += 2) {
				Rubble.heave(boulder.ground(), boulder.position().add(side.scale(hand)).add(Rubble.spread(0.15), 0.0, Rubble.spread(0.15)), 0.26f + 0.24f * size * Rubble.chance(), 30);
			}
			Rubble.dust(level, boulder.ground(), boulder.position().add(Rubble.spread(radius), 0.15, Rubble.spread(radius)), way.scale(0.1).add(0.0, 0.04, 0.0));
		}
	}

	private static boolean isLow(ClientLevel level, BoulderEntity boulder) {
		return !level.noCollision(boulder, boulder.getBoundingBox().move(0.0, -0.12, 0.0));
	}

	public static void onRemoved(BoulderEntity boulder) {
		TURNS.remove(boulder);
		ClientLevel level = Minecraft.getInstance().level;
		if (level != null) {
			float size = boulder.size(1.0f);
			Rubble.burst(level, boulder.ground(), boulder.getBoundingBox().getCenter(), 9 + Math.round(20 * size), BoulderEntity.radius(size) * 0.7, 0.26 + 0.14 * size, 0.24f + 0.22f * size);
		}
	}

	public static void draw(BoulderEntity boulder, EarthBlocks blocks, PoseStack pose, float partialTick) {
		float size = boulder.size(partialTick);
		float radius = BoulderEntity.radius(size);
		float ticks = boulder.tickCount + partialTick;
		pose.translate(0.0f, 0.85f * radius + (boulder.isCarried() ? 0.05f * Mth.sin(ticks * 0.18f) : 0.0f), 0.0f);
		Turn turn = TURNS.get(boulder);
		if (turn != null) {
			pose.mulPose(turn.old.slerp(turn.now, partialTick, new Quaternionf()));
		}
		blocks.ball(boulder.ground(), radius, Math.round(Mth.lerp(size, PIECES, PIECES_FULL)), boulder.getId());
	}

	private static final class Turn {
		private final Quaternionf now = new Quaternionf();
		private final Quaternionf old = new Quaternionf();
	}
}
