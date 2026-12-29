package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.ObsidianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws the shell of Obsidian: lava climbs up around the player, turns to black glass with glowing seams, and bursts. */
public final class ObsidianEffect {
	private static final int PIECES = 74;
	private static final int SEAMS = 40;
	private static final double WIDE = 0.98;
	private static final double TALL = 1.28;
	private static final double MIDDLE = 1.02;
	/** In the eyes of whoever is inside, nothing above this height is drawn. */
	private static final double OWN_HEIGHT = 0.72;
	private static final BlockState OBSIDIAN = Blocks.OBSIDIAN.defaultBlockState();
	private static final BlockState MAGMA = Blocks.MAGMA_BLOCK.defaultBlockState();

	private static final Map<ObsidianEntity, Shell> SHELLS = new HashMap<>();

	private ObsidianEffect() {
	}

	public static void reset() {
		SHELLS.clear();
	}

	/** Whether somebody is inside of one. They cannot walk. */
	public static boolean isInside(LivingEntity entity) {
		for (ObsidianEntity shell : SHELLS.keySet()) {
			if (shell.owner() == entity && !shell.isBurst() && !shell.isRemoved()) {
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
			if (entity instanceof ObsidianEntity shell) {
				tick(client.level, shell, SHELLS.computeIfAbsent(shell, one -> new Shell()));
			}
		}
	}

	private static void tick(ClientLevel level, ObsidianEntity shell, Shell state) {
		state.flash = Math.max(0.0f, state.flash - 0.14f);
		if (shell.hits() > state.hits) {
			state.hits = shell.hits();
			state.flash = 1.0f;
			for (int i = 0; i < 10; i++) {
				Flames.spark(skin(i * 7 + state.hits, 1.05), WaterBlobs.onBall(i, 10).scale(0.16));
			}
		}
		Vec3 feet = shell.position();
		if (shell.isBurst()) {
			if (!state.burst) {
				state.burst = true;
				burst(level, feet);
			}
			return;
		}
		if (shell.tickCount <= ObsidianEntity.HARD_TICKS) {
			// It climbs up in streams.
			double height = TALL * 2.0 * shell.tickCount / ObsidianEntity.HARD_TICKS - 0.3;
			for (int i = 0; i < 9; i++) {
				double angle = i * Mth.TWO_PI / 9.0 + shell.tickCount * 0.5;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				WaterDrops.sprayLava(feet.add(out.scale(WIDE)).add(0.0, height, 0.0), out.scale(-0.02).add(0.0, 0.13, 0.0), 0.24f);
				WaterDrops.dripLava(feet.add(out.scale(1.15)).add(0.0, height, 0.0), out.scale(0.05), 0.06f);
			}
		} else if (shell.tickCount < ObsidianEntity.HARD_TICKS + 5) {
			Molten.steam(level, feet.add(0.0, 1.0, 0.0), 1.2, 4);
		} else if (shell.tickCount % 7 == 0) {
			Flames.spark(feet.add(skin(shell.tickCount, 1.0)), new Vec3(0.0, 0.03, 0.0));
		}
	}

	private static Vec3 skin(int seed, double wider) {
		return WaterBlobs.onBall(Math.floorMod(seed, PIECES), PIECES).multiply(WIDE * wider, TALL * wider, WIDE * wider).add(0.0, MIDDLE, 0.0);
	}

	private static void burst(ClientLevel level, Vec3 feet) {
		for (int i = 0; i < PIECES; i++) {
			Vec3 out = WaterBlobs.onBall(i, PIECES);
			Rubble.fling(i % 6 == 0 ? MAGMA : OBSIDIAN, feet.add(skin(i, 1.0)), new Vec3(out.x, 0.55 * out.y + 0.16, out.z).scale(0.42 + 0.34 * Rubble.chance()), 0.14f + 0.26f * Rubble.chance());
		}
		WaterDrops.burstLava(feet.add(0.0, MIDDLE, 0.0), 26, 0.24, 0.26f);
		Flames.ring(feet.add(0.0, 0.4, 0.0), new Vec3(0.0, 1.0, 0.0), 4.6f, 34);
	}

	public static void onRemoved(ObsidianEntity shell) {
		SHELLS.remove(shell);
	}

	public static void render(WorldRenderContext context) {
		if (SHELLS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		Vec3 camera = context.camera().getPosition();
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		PoseStack pose = new PoseStack();
		SHELLS.forEach((shell, state) -> {
			if (!shell.isBurst()) {
				draw(shell, state, pose, buffers, camera, partialTick);
			}
		});
		buffers.endBatch(EarthBlocks.RENDER_TYPE);
	}

	private static void draw(ObsidianEntity shell, Shell state, PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partialTick) {
		LivingEntity owner = shell.owner();
		boolean ownView = owner != null && Bolts.isOwnView(owner);
		Vec3 feet = owner == null ? shell.getPosition(partialTick) : owner.getPosition(partialTick);
		float ticks = shell.tickCount + partialTick;
		pose.pushPose();
		pose.translate(feet.x - camera.x, feet.y - camera.y, feet.z - camera.z);
		// One set for what still glows and one for what is stone, because they are lit differently.
		EarthBlocks glowing = EarthBlocks.at(pose, buffers, feet.add(0.0, 1.0, 0.0));
		glowing.bright();
		EarthBlocks stone = EarthBlocks.at(pose, buffers, feet.add(0.0, 1.0, 0.0));
		float shaking = 0.05f * state.flash;
		for (int i = 0; i < PIECES; i++) {
			int own = shell.getId() * 41 + i;
			Vec3 out = WaterBlobs.onBall(i, PIECES);
			Vec3 place = skin(i, 1.0 + shaking * Mth.sin(ticks * 3.0f + i));
			if (ownView && place.y > OWN_HEIGHT) {
				continue;
			}
			float grown = EarthBlocks.overshoot((ticks - (float) (out.y + 1.0) * 0.5f * ObsidianEntity.HARD_TICKS) / 4.0f);
			if (grown <= 0.0f) {
				continue;
			}
			boolean hard = ticks > ObsidianEntity.HARD_TICKS + 5.0f * WaterBlobs.random(own, 1);
			(hard ? stone : glowing).piece(hard ? OBSIDIAN : MAGMA, place.x, place.y, place.z, (0.44f + 0.2f * WaterBlobs.random(own, 2)) * grown, 42.0f, own);
		}
		for (int i = 0; i < SEAMS; i++) {
			Vec3 out = WaterBlobs.onBall(i, SEAMS);
			Vec3 place = out.multiply(WIDE * (0.92 + 0.05 * state.flash), TALL * 0.93, WIDE * (0.92 + 0.05 * state.flash)).add(0.0, MIDDLE, 0.0);
			if (ticks > (out.y + 1.0) * 0.5 * ObsidianEntity.HARD_TICKS + 2.0 && !(ownView && place.y > OWN_HEIGHT)) {
				glowing.piece(MAGMA, place.x, place.y, place.z, 0.5f, 20.0f, shell.getId() * 43 + i);
			}
		}
		pose.popPose();
	}

	private static final class Shell {
		private int hits;
		private float flash;
		private boolean burst;
	}
}
