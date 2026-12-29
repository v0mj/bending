package com.elementalmod.client.bending;

import com.elementalmod.client.render.Steel;
import com.elementalmod.client.render.SteelBits;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.AnvilEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws Anvil. Glowing splinters fly together in the sky and become an anvil that cools down as it grows. A ring on the
 * ground shows where it will land. After the blow it glows once more, and falls apart.
 */
public final class AnvilEffect {
	/** Blocks for each unit of the shape below. */
	private static final float SCALE = 1.7f;
	private static final float SCALE_FULL = 3.1f;
	/** Height, half its length and half its depth, from the foot to the face. */
	private static final float[][] BODY = {{0.0f, 0.86f, 0.56f}, {0.26f, 0.86f, 0.56f}, {0.4f, 0.58f, 0.36f}, {0.62f, 0.4f, 0.26f}, {0.86f, 0.44f, 0.28f},
			{1.06f, 0.84f, 0.42f}, {1.6f, 0.84f, 0.42f}, {1.64f, 0.8f, 0.38f}};
	private static final float[][] HORN = {{0.0f, 0.25f, 0.4f}, {0.3f, 0.22f, 0.34f}, {0.62f, 0.15f, 0.22f}, {0.98f, 0.03f, 0.04f}};
	private static final int RING_PARTS = 64;

	private static final Map<AnvilEntity, Blow> BLOWS = new HashMap<>();

	private AnvilEffect() {
	}

	public static void reset() {
		BLOWS.clear();
	}

	static boolean isGrowing(Player player) {
		return AnvilEntity.of(player) != null;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof AnvilEntity anvil) {
				tick(client.level, anvil, BLOWS.computeIfAbsent(anvil, one -> new Blow()));
			}
		}
	}

	private static void tick(ClientLevel level, AnvilEntity anvil, Blow blow) {
		float size = anvil.size(1.0f);
		float scale = Mth.lerp(size, SCALE, SCALE_FULL);
		blow.oldGlow = blow.glow;
		blow.glow *= 0.94f;
		Vec3 middle = anvil.position().add(0.0, anvil.height() + 0.8 * scale, 0.0);
		int since = (int) anvil.dropTicks(0.0f);
		if (since < 0) {
			// What it is made of comes from all sides.
			int count = anvil.tickCount < AnvilEntity.GATHER_TICKS ? 7 : size > 0.0f && size < 1.0f ? 3 : 0;
			for (int i = 0; i < count; i++) {
				Vec3 out = SteelBits.spread(1.0).normalize();
				SteelBits.piece(middle.add(out.scale(3.6 + 2.0 * scale * 0.5)), out.scale(-0.42 - 0.08 * scale).add(0.0, 0.2, 0.0), 0.12f, 0.6f, 0.0f, 9, 1.0f);
			}
			if (anvil.tickCount % 3 == 0) {
				SteelBits.spark(middle.add(SteelBits.spread(0.7 * scale)), new Vec3(0.0, -0.05, 0.0), 0.05f, 16);
			}
			return;
		}
		BlockState ground = level.getBlockState(BlockPos.containing(anvil.position()).below());
		if (since == AnvilEntity.FALL_TICKS && !blow.landed) {
			blow.landed = true;
			blow.glow = blow.oldGlow = 1.0f;
			double radius = anvil.radius(size);
			SteelBits.sparks(anvil.position().add(0.0, 0.4, 0.0), 90 + Math.round(90 * size), 0.6 + 0.3 * size);
			SteelBits.ring(anvil.position().add(0.0, 0.12, 0.0), 0.5 * scale, radius, 9, 0.5 + 0.3 * size);
			if (!ground.isAir()) {
				Rubble.burst(level, ground, anvil.position(), 34 + Math.round(36 * size), 0.8 * scale, 0.42 + 0.14 * size, 0.36f + 0.2f * size);
				Rubble.crater(ground, anvil.position(), 0.95 * scale, 0.6f + 0.3f * size, 46);
				for (int i = 0; i < 26; i++) {
					double angle = i * Mth.TWO_PI / 26.0;
					Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
					Rubble.dust(level, ground, anvil.position().add(out.scale(0.9 * scale)).add(0.0, 0.2, 0.0), out.scale(0.3 + 0.12 * size));
				}
			}
			if (AnvilEntity.shakesGround(size)) {
				blow.wave = 0;
			}
		}
		if (since == AnvilEntity.FALL_TICKS + AnvilEntity.CLANG_TICK && anvil.clangs()) {
			blow.glow = blow.oldGlow = 1.0f;
			blow.wave = 0;
			SteelBits.sparks(anvil.position().add(0.0, 1.6 * scale, 0.0), 60, 0.5);
			SteelBits.ring(anvil.position().add(0.0, 1.6 * scale, 0.0), 0.4 * scale, 2.2 * scale, 9, 0.3);
		}
		if (blow.wave >= 0) {
			// The shock lifts the ground, further out with every tick.
			double far = Mth.lerp(++blow.wave / 7.0, 0.9 * scale, anvil.shockRadius(size));
			if (blow.wave == 1) {
				SteelBits.ring(anvil.position().add(0.0, 0.14, 0.0), 0.9 * scale, anvil.shockRadius(size), 10, 0.6);
			}
			if (!ground.isAir()) {
				Rubble.crater(ground, anvil.position(), far, 0.42f, 9);
			}
			if (blow.wave >= 7) {
				blow.wave = -1;
			}
		}
	}

	/** It breaks into plates and splinters. */
	public static void onRemoved(AnvilEntity anvil) {
		if (BLOWS.remove(anvil) == null || Minecraft.getInstance().level == null) {
			return;
		}
		float scale = Mth.lerp(anvil.size(1.0f), SCALE, SCALE_FULL);
		Vec3 middle = anvil.position().add(0.0, (anvil.isDropped() ? 0.0 : anvil.height()) + 0.8 * scale, 0.0);
		for (int i = 0; i < 30; i++) {
			Vec3 out = WaterBlobs.onBall(i, 30);
			SteelBits.piece(middle.add(out.scale(0.6 * scale)), out.scale(0.12).add(0.0, 0.08, 0.0), 0.2f * scale, 0.26f * scale, 0.1f * scale, 18 + (int) (8 * SteelBits.chance()), 0.25f);
		}
		SteelBits.splinters(middle, 26, 0.7 * scale, 0.2, 0.3f * scale, 0.4f);
	}

	public static void render(WorldRenderContext context) {
		if (BLOWS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		Steel steel = Steel.in(buffers);
		BLOWS.forEach((anvil, blow) -> draw(steel, anvil, blow, partialTick));
		buffers.endBatch(Steel.RENDER_TYPE);
		Steel fading = Steel.fading(buffers);
		BLOWS.keySet().forEach(anvil -> drawMark(fading, anvil, partialTick));
		buffers.endBatch(Steel.FADING_TYPE);
	}

	private static void draw(Steel steel, AnvilEntity anvil, Blow blow, float partialTick) {
		float ticks = anvil.tickCount + partialTick;
		float size = anvil.size(partialTick);
		float gathered = BendingClip.smooth((ticks - 2.0f) / (AnvilEntity.GATHER_TICKS - 2.0f));
		if (gathered <= 0.0f) {
			return;
		}
		float scale = Mth.lerp(size, SCALE, SCALE_FULL) * gathered;
		float drop = anvil.dropTicks(partialTick);
		float fallen = Mth.clamp(drop / AnvilEntity.FALL_TICKS, 0.0f, 1.0f);
		fallen *= fallen;
		float over = drop - AnvilEntity.FALL_TICKS;
		float heat = drop < 0.0f ? Math.max(1.0f - 0.8f * gathered, size > 0.0f && size < 1.0f ? 0.24f + 0.06f * Mth.sin(ticks * 0.6f) : 0.0f) : 0.0f;
		// The blow heats up its foot, and only a white hot one glows all over.
		float glow = Mth.lerp(partialTick, blow.oldGlow, blow.glow);
		float above = Math.max(drop < 0.0f && gathered >= 1.0f ? 0.3f * heat : heat, 0.3f * glow * glow);
		heat = Math.max(heat, 0.9f * glow);
		if (anvil.isHot() && drop >= 0.0f) {
			heat = Math.max(heat, over < 0.0f ? 0.4f + 0.55f * fallen : 0.94f);
			above = Math.max(above, over < 0.0f ? 0.3f + 0.2f * fallen : 0.42f + 0.05f * Mth.sin(ticks * 0.5f));
		}
		Vec3 place = anvil.getPosition(partialTick).add(0.0, anvil.height() * (1.0f - fallen) + (drop < 0.0f ? 0.12 * Mth.sin(ticks * 0.12f) : 0.0), 0.0);
		PoseStack pose = new PoseStack();
		steel.lit(place.add(0.0, 1.0, 0.0)).heat(heat, above, place.y, place.y + 1.3 * scale);
		steel.moveTo(pose, place);
		pose.mulPose(Axis.YP.rotationDegrees(-anvil.facing() + (drop < 0.0f ? 5.0f * Mth.sin(ticks * 0.05f) + 120.0f * (1.0f - gathered) : 0.0f)));
		// It leans while it hangs, falls straight, digs in and rings.
		float ring = over > 0.0f ? (float) Math.exp(-0.3 * over) * Mth.sin(over * 2.4f) : 0.0f;
		pose.mulPose(Axis.ZP.rotationDegrees(drop < 0.0f ? 4.0f * Mth.sin(ticks * 0.07f) : 2.6f * ring));
		pose.scale(scale, scale * (1.0f + 0.05f * ring), scale);
		pose.translate(0.0f, over > 0.0f ? -0.07f : 0.0f, 0.0f);
		steel.loft(pose, BODY, Steel.PLAIN);
		pose.pushPose();
		pose.translate(0.82f, 1.33f, 0.0f);
		pose.mulPose(Axis.ZP.rotationDegrees(-86.0f));
		steel.loft(pose, HORN, Steel.PLAIN);
		pose.popPose();
		pose.pushPose();
		pose.translate(-0.98f, 1.42f, 0.0f);
		steel.box(pose, 0.32f, 0.38f, 0.6f, Steel.PLAIN);
		pose.popPose();
		for (int side = -1; side <= 1; side += 2) {
			// Riveted plates on its foot.
			pose.pushPose();
			pose.translate(0.0f, 0.15f, 0.56f * side);
			steel.box(pose, 1.3f, 0.2f, 0.06f, Steel.RIVETED);
			pose.popPose();
		}
		steel.heat(0.0f);
	}

	/** Where it will land: a hot ring that burns brighter the closer the blow is. */
	private static void drawMark(Steel steel, AnvilEntity anvil, float partialTick) {
		float drop = anvil.dropTicks(partialTick);
		if (drop > AnvilEntity.FALL_TICKS) {
			return;
		}
		float ticks = anvil.tickCount + partialTick;
		float near = Mth.clamp(drop / AnvilEntity.FALL_TICKS, 0.0f, 1.0f);
		double radius = anvil.radius(anvil.size(partialTick)) * BendingClip.smooth(ticks / 10.0f);
		Vec3 center = anvil.getPosition(partialTick).add(0.0, 0.09, 0.0);
		steel.heat(0.42f + 0.5f * near).alpha(0.55f + 0.4f * near);
		Vec3[] places = new Vec3[RING_PARTS + 1];
		Vec3[] across = new Vec3[RING_PARTS + 1];
		for (int ring = 0; ring < 2; ring++) {
			for (int i = 0; i <= RING_PARTS; i++) {
				double angle = Mth.TWO_PI * i / RING_PARTS + 0.02 * ticks * (ring == 0 ? 1 : -1);
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				// The inner one is broken and closes in.
				places[i] = ring == 1 && i / 4 % 2 == 0 ? null : center.add(out.scale(radius * (ring == 0 ? 1.0 : 0.8 - 0.5 * near)));
				across[i] = out.scale(ring == 0 ? 0.07 + 0.08 * near : 0.05);
			}
			steel.band(places, across, Steel.WHITE);
		}
	}

	private static final class Blow {
		private boolean landed;
		private float glow;
		private float oldGlow;
		/** Ticks since the shock set off, or -1. */
		private int wave = -1;
	}
}
