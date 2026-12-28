package com.elementalmod.client.bending;

import com.elementalmod.ability.Abilities;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.network.CastAbilityPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Draws the Mole: a mound that runs over the ground and leaves a trail of broken earth. Also takes the keys. */
public final class MoleEffect {
	private static final int CLODS = 13;
	private static final float RADIUS = 0.95f;

	/** Jump has to be pressed anew, or whoever holds it while diving comes out at once. */
	private static boolean jumped = true;

	private MoleEffect() {
	}

	public static void reset() {
		jumped = true;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		if (client.player.getVehicle() instanceof MoleEntity mole) {
			boolean jumps = client.player.input.jumping;
			mole.steer(client.player.input.forwardImpulse, client.player.input.leftImpulse, jumps);
			if (jumps && !jumped && mole.tickCount >= MoleEntity.SOONEST_TICKS && ClientPlayNetworking.canSend(CastAbilityPayload.TYPE)) {
				// The same as using the move again.
				ClientPlayNetworking.send(new CastAbilityPayload(Abilities.MOLE.id()));
			}
			jumped = jumps;
		} else {
			jumped = true;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof MoleEntity mole) {
				trail(client.level, mole);
			}
		}
	}

	private static void trail(ClientLevel level, MoleEntity mole) {
		Vec3 motion = mole.motion();
		if (mole.tickCount == 1) {
			Rubble.burst(level, mole.ground(), mole.position(), 18, 0.6, 0.3, 0.26f);
			Rubble.crater(mole.ground(), mole.position(), 1.1, 0.44f, 46);
		}
		if (mole.tickCount < MoleEntity.DIVE_TICKS || motion.horizontalDistance() < 0.05) {
			return;
		}
		Vec3 side = new Vec3(-motion.z, 0.0, motion.x).normalize();
		for (int hand = -1; hand <= 1; hand++) {
			Rubble.heave(mole.ground(), mole.position().subtract(motion).add(side.scale(hand * 0.5)).add(Rubble.spread(0.15), 0.0, Rubble.spread(0.15)),
					0.3f + 0.22f * Rubble.chance(), 34);
		}
		if (Rubble.chance() < 0.8f) {
			Rubble.fling(mole.ground(), mole.position().add(Rubble.spread(0.5), 0.3, Rubble.spread(0.5)), motion.scale(0.4).add(side.scale(Rubble.spread(0.16))).add(0.0, 0.16 + 0.12 * Rubble.chance(), 0.0),
					0.1f + 0.13f * Rubble.chance());
		}
		Rubble.crumbs(level, mole.ground(), mole.position().add(0.0, 0.3, 0.0), 3, 0.5, 0.12);
	}

	public static void onRemoved(MoleEntity mole) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level != null) {
			Rubble.burst(level, mole.ground(), mole.position(), 34, 0.8, 0.46, 0.34f);
			Rubble.crater(mole.ground(), mole.position(), 1.5, 0.62f, 54);
		}
	}

	public static void draw(MoleEntity mole, EarthBlocks blocks, PoseStack pose, float partialTick) {
		Minecraft client = Minecraft.getInstance();
		// The rider looks out from right above it.
		boolean own = mole.getFirstPassenger() == client.player && !client.gameRenderer.getMainCamera().isDetached();
		float up = mole.depth(partialTick) * (own ? 0.42f : 1.0f);
		if (up <= 0.02f) {
			return;
		}
		float ticks = mole.tickCount + partialTick;
		Vec3 motion = mole.motion();
		float speed = (float) Math.min(1.0, motion.horizontalDistance() / MoleEntity.SPEED);
		if (speed > 0.05f) {
			pose.mulPose(Axis.YP.rotation((float) Mth.atan2(motion.x, motion.z)));
		}
		for (int i = 0; i < CLODS; i++) {
			int seed = mole.getId() * 19 + i;
			// The one in the middle is the highest, the others lie around it in two rings.
			int ring = i == 0 ? 0 : i < 6 ? 1 : 2;
			float angle = (i + 0.4f * WaterBlobs.random(seed, 1)) * Mth.TWO_PI / (ring == 1 ? 5.0f : 7.0f);
			float far = RADIUS * (ring == 0 ? 0.0f : ring == 1 ? 0.48f : 0.9f);
			float size = (ring == 0 ? 0.74f : ring == 1 ? 0.62f : 0.44f) * (0.9f + 0.25f * WaterBlobs.random(seed, 2));
			float bob = (0.03f + 0.07f * speed) * Mth.sin(ticks * 0.9f + 2.1f * i);
			float high = (ring == 0 ? 0.3f : ring == 1 ? 0.14f : -0.04f) + bob;
			pose.pushPose();
			pose.translate(Mth.sin(angle) * far, up * (high + 0.32f) - 0.32f, Mth.cos(angle) * far * (1.0f + 0.35f * speed));
			pose.mulPose(Axis.YP.rotation(angle));
			pose.mulPose(Axis.XP.rotationDegrees(ring * 17.0f + 160.0f * bob));
			pose.mulPose(Axis.YP.rotationDegrees(80.0f * WaterBlobs.random(seed, 3)));
			blocks.box(mole.ground(), size, size, size);
			pose.popPose();
		}
	}
}
