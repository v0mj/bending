package com.elementalmod.client.bending;

import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.entity.LaunchPadEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws Launch Pad: a pillar that shoots up far too fast, stands for a moment and sinks back. */
public final class LaunchPadEffect {
	private static final float WIDTH = 1.55f;

	private LaunchPadEffect() {
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LaunchPadEntity pad)) {
				continue;
			}
			Vec3 foot = pad.position();
			if (pad.tickCount == 1) {
				Rubble.burst(client.level, pad.ground(), foot, 22, 0.9, 0.42, 0.34f);
				Rubble.crater(pad.ground(), foot, 1.35, 0.5f, 34);
			} else if (pad.tickCount == LaunchPadEntity.RISE_TICKS) {
				// The edge of the top breaks off. Whoever flies up from the middle stays in sight.
				Vec3 top = foot.add(0.0, pad.height(), 0.0);
				for (int i = 0; i < 12; i++) {
					double angle = i * Mth.TWO_PI / 12.0 + Rubble.spread(0.2);
					Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
					Rubble.fling(pad.ground(), top.add(out.scale(0.8)), out.scale(0.1 + 0.1 * Rubble.chance()).add(0.0, 0.14 + 0.3 * Rubble.chance(), 0.0), 0.14f + 0.18f * Rubble.chance());
				}
				for (int i = 0; i < 20; i++) {
					double angle = i * Mth.TWO_PI / 20.0;
					Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
					Rubble.dust(client.level, pad.ground(), foot.add(out).add(0.0, 0.2, 0.0), out.scale(0.24));
				}
			} else if (pad.tickCount > LaunchPadEntity.RISE_TICKS + LaunchPadEntity.STAND_TICKS && pad.tickCount % 2 == 0) {
				Rubble.dust(client.level, pad.ground(), foot.add(Rubble.spread(1.0), 0.2, Rubble.spread(1.0)), Vec3.ZERO);
			}
		}
	}

	public static void draw(LaunchPadEntity pad, EarthBlocks blocks, PoseStack pose, float partialTick) {
		float ticks = pad.tickCount + partialTick;
		float sunk = BendingClip.smooth((ticks - LaunchPadEntity.RISE_TICKS - LaunchPadEntity.STAND_TICKS) / LaunchPadEntity.SINK_TICKS);
		float up = Math.min(EarthBlocks.overshoot(ticks / LaunchPadEntity.RISE_TICKS), 1.0f + 0.1f * (1.0f - sunk)) - sunk;
		float height = pad.height();
		if (ticks < LaunchPadEntity.RISE_TICKS + 3.0f) {
			// The push reaches a player a moment later than the pillar. It waits below their feet, or they would be inside.
			for (LivingEntity rider : pad.level().getEntitiesOfClass(LivingEntity.class, pad.getBoundingBox().inflate(0.5, 0.0, 0.5).expandTowards(0.0, height + 1.0, 0.0))) {
				up = Math.min(up, (float) Math.max(0.0, rider.getPosition(partialTick).y - pad.getY()) / height + 0.04f);
			}
		}
		blocks.rim(pad.ground(), 1.0f, 0.58f, 10, Math.min(1.0f, up), pad.getId());
		pose.pushPose();
		// It goes on below the surface, or a gap would open while it overshoots.
		pose.translate(0.0f, height * (up - 1.0f) - 0.6f, 0.0f);
		blocks.slab(pad.ground(), WIDTH, height + 0.6f, WIDTH, pad.getId());
		pose.popPose();
	}
}
