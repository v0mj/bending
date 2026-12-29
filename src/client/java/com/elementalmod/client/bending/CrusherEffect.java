package com.elementalmod.client.bending;

import com.elementalmod.client.render.Steel;
import com.elementalmod.client.render.SteelBits;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.CrusherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws Crusher: riveted plates fly in and fold shut around somebody, in two rows with a lid and a floor. Each squeeze pulls
 * them together and heats them up, and in the end they fly apart.
 */
public final class CrusherEffect {
	private static final int SIDES = 6;
	private static final float THICK = 0.1f;
	/** From where they come. */
	private static final float START = 2.6f;

	private static final Map<CrusherEntity, Shell> SHELLS = new HashMap<>();

	private CrusherEffect() {
	}

	public static void reset() {
		SHELLS.clear();
	}

	static boolean isSqueezing(Player player) {
		return SHELLS.keySet().stream().anyMatch(crusher -> crusher.owner() == player && !crusher.isRemoved() && !crusher.hasBurst());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof CrusherEntity crusher) {
				SHELLS.computeIfAbsent(crusher, Shell::new).tick();
			}
		}
	}

	public static void onRemoved(CrusherEntity crusher) {
		Shell shell = SHELLS.remove(crusher);
		if (shell != null && !shell.burst && Minecraft.getInstance().level != null) {
			shell.flyApart(0.09);
		}
	}

	public static void render(WorldRenderContext context) {
		if (SHELLS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		Steel steel = Steel.in(buffers);
		SHELLS.values().forEach(shell -> shell.draw(steel, partialTick));
		buffers.endBatch(Steel.RENDER_TYPE);
	}

	private static final class Shell {
		private final CrusherEntity crusher;
		private float wide = 0.6f;
		private float tall = 2.0f;
		private Vec3 feet;
		private Vec3 oldFeet;
		private int squeezes;
		/** 1 at a squeeze, and then less. */
		private float pressed;
		private float oldPressed;
		private boolean burst;

		private Shell(CrusherEntity crusher) {
			this.crusher = crusher;
			feet = oldFeet = crusher.position();
		}

		private void tick() {
			LivingEntity target = crusher.target();
			oldFeet = feet;
			if (target != null) {
				feet = target.position();
				wide = target.getBbWidth() * 0.62f + 0.24f;
				tall = target.getBbHeight() + 0.3f;
			}
			oldPressed = pressed;
			pressed *= 0.74f;
			if (burst) {
				return;
			}
			if (crusher.tickCount == CrusherEntity.SHUT_TICK) {
				pressed = 0.7f;
				edgeSparks(16);
			}
			if (crusher.squeezes() != squeezes) {
				squeezes = crusher.squeezes();
				pressed = 1.0f;
				edgeSparks(14 + 4 * squeezes);
			}
			if (crusher.hasBurst()) {
				burst = true;
				flyApart(0.62);
				Vec3 middle = feet.add(0.0, tall / 2.0, 0.0);
				SteelBits.sparks(middle, 60, 0.6);
				SteelBits.splinters(middle, 22, 0.4, 0.5, 0.34f, 0.7f);
				SteelBits.ring(feet.add(0.0, 0.1, 0.0), 0.6, 4.5, 10, 0.3);
			}
		}

		private void edgeSparks(int count) {
			for (int i = 0; i < count; i++) {
				double angle = SteelBits.chance() * Mth.TWO_PI;
				Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
				SteelBits.spark(feet.add(out.scale(wide)).add(0.0, tall * SteelBits.chance(), 0.0), out.scale(0.1 + 0.16 * SteelBits.chance()).add(0.0, 0.1, 0.0), 0.024f, 9 + (int) (8 * SteelBits.chance()));
			}
		}

		private float heat() {
			return Math.min(0.5f, 0.07f * squeezes);
		}

		private void flyApart(double speed) {
			float side = sideWidth();
			for (int row = 0; row < 2; row++) {
				for (int i = 0; i < SIDES; i++) {
					double angle = Mth.TWO_PI * (i + 0.5 * row) / SIDES;
					Vec3 out = new Vec3(Math.sin(angle), 0.0, Math.cos(angle));
					SteelBits.piece(feet.add(out.scale(wide)).add(0.0, tall * (0.25 + 0.5 * row), 0.0),
							out.scale(speed * (0.75 + 0.5 * SteelBits.chance())).add(0.0, 0.12 + 0.35 * speed * SteelBits.chance(), 0.0), side, tall * 0.5f, THICK, 26 + (int) (8 * SteelBits.chance()), heat());
				}
			}
			SteelBits.piece(feet.add(0.0, tall, 0.0), new Vec3(0.0, 0.2 + speed, 0.0), 1.5f * wide, 1.5f * wide, THICK, 30, heat());
		}

		private float sideWidth() {
			return 2.0f * wide * (float) Math.tan(Math.PI / SIDES) * 1.02f;
		}

		private void draw(Steel steel, float partialTick) {
			if (burst) {
				return;
			}
			float ticks = crusher.tickCount + partialTick;
			Vec3 place = oldFeet.lerp(feet, partialTick);
			float press = Mth.lerp(partialTick, oldPressed, pressed);
			steel.lit(place.add(0.0, 1.0, 0.0));
			PoseStack pose = new PoseStack();
			steel.moveTo(pose, place);
			// Under the strain all of it shakes.
			pose.translate(0.03f * press * Mth.sin(ticks * 5.1f), -0.12f, 0.03f * press * Mth.cos(ticks * 4.3f));
			for (int row = 0; row < 2; row++) {
				for (int i = 0; i < SIDES; i++) {
					int seed = row * SIDES + i;
					// One after another, and the last one shuts at the beat.
					float shut = shut(ticks, 2.2f * WaterBlobs.random(crusher.getId() + seed, 1));
					float angle = 360.0f * (i + 0.5f * row) / SIDES + 150.0f * (1.0f - shut);
					pose.pushPose();
					pose.mulPose(Axis.YP.rotationDegrees(angle));
					pose.translate(0.0f, tall * (0.26f + 0.5f * row) * shut + (1.0f - shut) * 0.3f, wide * (1.0f - 0.16f * press) + START * (1.0f - shut) + 0.05f * row);
					pose.mulPose(Axis.XP.rotationDegrees((row == 0 ? 4.0f : -5.0f) - 75.0f * (1.0f - shut)));
					pose.mulPose(Axis.ZP.rotationDegrees(200.0f * (1.0f - shut)));
					plate(steel, pose, sideWidth() * (0.4f + 0.6f * shut), tall * 0.54f * (0.4f + 0.6f * shut), heat() + 0.35f * press);
					pose.popPose();
				}
			}
			for (int end = 0; end < 2; end++) {
				float shut = shut(ticks, 2.4f);
				pose.pushPose();
				pose.translate(0.0f, end == 0 ? 0.02f - 0.4f * (1.0f - shut) : tall * (1.03f - 0.05f * press) + 2.0f * (1.0f - shut), 0.0f);
				pose.mulPose(Axis.YP.rotationDegrees(30.0f + 180.0f * (1.0f - shut)));
				pose.mulPose(Axis.XP.rotationDegrees(end == 0 ? 90.0f : -90.0f));
				plate(steel, pose, 1.62f * wide * shut, 1.62f * wide * shut, heat() + 0.3f * press);
				pose.popPose();
			}
			steel.heat(0.0f);
		}

		/** From 0 far away to 1 shut, with a snap at the end. */
		private static float shut(float ticks, float late) {
			float share = Mth.clamp((ticks - late) / (CrusherEntity.SHUT_TICK - 2.4f), 0.0f, 1.0f);
			return share * share * (1.6f - 0.6f * share);
		}

		/** Its outside looks along the z axis. */
		private static void plate(Steel steel, PoseStack pose, float width, float height, float heat) {
			steel.heat(heat);
			pose.pushPose();
			pose.mulPose(Axis.XP.rotationDegrees(90.0f));
			steel.loft(pose, new float[][] {{-0.5f * THICK, 0.5f * width, 0.5f * height}, {0.2f * THICK, 0.5f * width, 0.5f * height},
					{0.6f * THICK, 0.5f * width - 0.05f, 0.5f * height - 0.05f}}, Steel.RIVETED);
			pose.popPose();
		}
	}
}
