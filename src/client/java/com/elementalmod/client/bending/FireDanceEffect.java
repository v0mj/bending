package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.entity.FireDanceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws Fire Dance: two lashes of flame in a leaning ring around a body that spins with them, and then one that crashes down ahead. */
public final class FireDanceEffect {
	private static final int LASHES = 2;
	private static final int PUFFS = 58;
	/** The glow each lash leaves in the air behind it. */
	private static final int ECHOES = 9;
	private static final int ECHO_PUFFS = 22;
	private static final float ECHO_TICKS = 0.32f;
	/** The last blow is so fast that its glow needs more of them, or it falls apart into rows of dots. */
	private static final int CRACK_ECHOES = 20;
	private static final int CRACK_ECHO_PUFFS = 38;
	private static final float CRACK_ECHO_TICKS = 0.09f;
	private static final int SECTORS = 32;
	private static final int GROUND_POINTS = 19;
	private static final double HAND_HEIGHT = 1.12;
	private static final double HAND_REACH = 0.72;
	/** Flames this close to the player's own eyes are left out. */
	private static final double EYE_ROOM = 1.15;
	/** In how many ticks the body turns back to where the player looks. */
	private static final float FACE_TICKS = 3.0f;

	private static final Map<FireDanceEntity, Seen> DANCES = new HashMap<>();

	private FireDanceEffect() {
	}

	public static void reset() {
		DANCES.clear();
	}

	/** Whether the lashes still whirl around a player. */
	public static boolean isDancing(Player player) {
		return DANCES.keySet().stream().anyMatch(dance -> dance.owner() == player && !dance.isCracking());
	}

	/** The body turns with the lashes, so each hand stays on its own. */
	public static void turnBody(Player player, PoseStack pose, float bodyYaw, float partialTick) {
		for (FireDanceEntity dance : DANCES.keySet()) {
			if (dance.owner() != player) {
				continue;
			}
			float turn = dance.angle(dance.tickCount + partialTick, 0.0f) * Mth.RAD_TO_DEG - 180.0f - bodyYaw;
			if (dance.isCracking()) {
				turn = Mth.wrapDegrees(turn) * (1.0f - BendingClip.smooth((dance.crackTicks() + partialTick) / FACE_TICKS));
			}
			pose.mulPose(Axis.YP.rotationDegrees(-turn));
			return;
		}
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof FireDanceEntity dance) || dance.owner() == null) {
				continue;
			}
			Seen seen = DANCES.computeIfAbsent(dance, one -> new Seen());
			if (!dance.isCracking()) {
				look(dance, seen);
				shed(client, dance, seen);
				continue;
			}
			if (seen.ground == null) {
				seen.ground = ground(dance);
			}
			if (dance.crackTicks() < FireDanceEntity.CRACK_TICKS) {
				shed(client, dance, seen);
			} else if (!seen.landed) {
				seen.landed = true;
				land(client, dance, seen);
			}
		}
	}

	/** Loose flames and sparks that fly off along the way of the lashes. */
	private static void shed(Minecraft client, FireDanceEntity dance, Seen seen) {
		for (int lash = 0; lash < LASHES; lash++) {
			for (int i = 0; i < 7; i++) {
				float share = Mth.sqrt(Flames.chance());
				Vec3 now = at(dance, seen, lash, share, 0.0f, 1.0f);
				Vec3 moved = now.subtract(at(dance, seen, lash, share, 0.0f, 0.0f));
				if (isInOwnEyes(client, dance, now)) {
					continue;
				}
				Flames.flame(now.subtract(moved.scale(Flames.chance())).add(Flames.spread3(0.15)), moved.scale(0.16).add(Flames.spread3(0.05)),
						0.11f + 0.13f * Flames.chance(), 6 + (int) (7 * Flames.chance()));
				if (i % 3 == 0) {
					Flames.spark(now, moved.scale(0.35).add(Flames.spread3(0.16)));
				}
			}
		}
	}

	/** How far the lashes get to each side before they meet a wall. */
	private static void look(FireDanceEntity dance, Seen seen) {
		Vec3 from = dance.owner().position().add(0.0, HAND_HEIGHT, 0.0);
		for (int i = 0; i < SECTORS; i++) {
			float angle = i * Mth.TWO_PI / SECTORS;
			Vec3 to = from.add(FireDanceEntity.RADIUS * Mth.cos(angle), 0.0, FireDanceEntity.RADIUS * Mth.sin(angle));
			seen.reach[i] = dance.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dance)).getLocation().distanceTo(from) - 0.15;
		}
	}

	/** Where the last blow lies on the ground, up to the first wall. */
	private static Vec3[] ground(FireDanceEntity dance) {
		Vec3[] points = new Vec3[GROUND_POINTS];
		Vec3 feet = dance.owner().position();
		Vec3 last = feet.add(0.0, 0.1, 0.0);
		for (int i = 0; i < GROUND_POINTS; i++) {
			Vec3 above = feet.add(dance.ahead().scale(FireDanceEntity.LENGTH * i / (GROUND_POINTS - 1.0))).add(0.0, last.y - feet.y + 1.3, 0.0);
			Vec3 over = last.add(0.0, 1.2, 0.0);
			if (dance.level().clip(new ClipContext(over, above, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dance)).getType() == HitResult.Type.MISS) {
				BlockHitResult hit = dance.level().clip(new ClipContext(above, above.subtract(0.0, 4.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, dance));
				last = hit.getLocation().add(0.0, 0.1, 0.0);
			}
			points[i] = last;
		}
		return points;
	}

	/** The ground bursts into flames along the whole line. */
	private static void land(Minecraft client, FireDanceEntity dance, Seen seen) {
		Vec3 side = new Vec3(-dance.ahead().z, 0.0, dance.ahead().x);
		for (int i = 1; i < GROUND_POINTS; i++) {
			Vec3 place = seen.ground[i];
			float share = i / (GROUND_POINTS - 1.0f);
			for (int k = 0; k < 7; k++) {
				double out = Flames.spread(1.0);
				Flames.flame(place.add(side.scale(out * 0.7)).add(Flames.spread3(0.3)), side.scale(out * 0.16).add(dance.ahead().scale(0.05)).add(0.0, 0.1 + (0.16 + 0.16 * share) * Flames.chance(), 0.0),
						0.2f + 0.24f * Flames.chance(), 10 + (int) (11 * Flames.chance()));
			}
			Flames.spark(place, side.scale(Flames.spread(0.5)).add(0.0, 0.3 + 0.2 * Flames.chance(), 0.0));
			Flames.spark(place, side.scale(Flames.spread(0.7)).add(0.0, 0.2 + 0.2 * Flames.chance(), 0.0));
			if (i % 3 == 0) {
				Flames.smoke(place.add(0.0, 0.5, 0.0), new Vec3(0.0, 0.07, 0.0), 0.4f);
			}
		}
		Vec3 end = seen.ground[GROUND_POINTS - 1].add(0.0, 0.25, 0.0);
		Flames.burst(client.level, end, 46, 2.4f);
		Flames.ring(end, new Vec3(0.0, 1.0, 0.0), 2.8f, 26);
	}

	public static void onRemoved(FireDanceEntity dance) {
		Seen seen = DANCES.remove(dance);
		if (seen == null || seen.landed || dance.owner() == null || Minecraft.getInstance().level == null) {
			return;
		}
		// Broken off: both fall apart into loose flames.
		for (int lash = 0; lash < LASHES; lash++) {
			for (int i = 2; i < 24; i++) {
				Flames.flame(at(dance, seen, lash, i / 24.0f, 0.0f, 1.0f), Flames.spread3(0.1), 0.2f, 8 + (int) (8 * Flames.chance()));
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (DANCES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		DANCES.forEach((dance, seen) -> {
			if (dance.owner() != null && !(dance.isCracking() && seen.ground == null)) {
				draw(fire, dance, seen, partialTick);
			}
		});
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void draw(FirePuffs fire, FireDanceEntity dance, Seen seen, float partialTick) {
		Minecraft client = Minecraft.getInstance();
		float ticks = dance.tickCount + partialTick;
		float cracked = dance.isCracking() ? dance.crackTicks() + partialTick : 0.0f;
		float left = 1.0f - BendingClip.smooth((cracked - FireDanceEntity.CRACK_TICKS) / (FireDanceEntity.END_TICKS - FireDanceEntity.CRACK_TICKS));
		int flicker = (int) (ticks * 0.9f) * 17;
		for (int lash = 0; lash < LASHES; lash++) {
			int seed = dance.getId() * 131 + lash * 7000;
			int echoes = dance.isCracking() ? CRACK_ECHOES : ECHOES;
			int echoPuffs = dance.isCracking() ? CRACK_ECHO_PUFFS : ECHO_PUFFS;
			float echoTicks = dance.isCracking() ? CRACK_ECHO_TICKS : ECHO_TICKS;
			for (int echo = echoes; echo > 0 && cracked < FireDanceEntity.CRACK_TICKS; echo--) {
				float age = echo / (float) echoes;
				fire.alpha(0.85f - 0.7f * age);
				for (int i = 3; i < echoPuffs; i++) {
					Vec3 place = at(dance, seen, lash, i / (echoPuffs - 1.0f), echo * echoTicks, partialTick);
					if (!isInOwnEyes(client, dance, place)) {
						fire.puff(place, 0.3f * (1.0f - 0.4f * age), 0.58f - 0.42f * age, seed + 500 * echo + i);
					}
				}
			}
			fire.alpha(1.0f);
			for (int i = 0; i < PUFFS; i++) {
				float share = i / (PUFFS - 1.0f);
				Vec3 place = at(dance, seen, lash, share, 0.0f, partialTick);
				if (isInOwnEyes(client, dance, place)) {
					continue;
				}
				float thick = share < 0.2f ? Mth.lerp(share / 0.2f, 0.08f, 0.21f) : Mth.lerp((share - 0.2f) / 0.8f, 0.21f, 0.13f);
				float beat = Mth.sin(share * 22.0f - ticks * 1.9f);
				fire.flame(place, thick * (1.0f + 0.22f * beat) * left, (0.66f + 0.12f * beat) * (0.5f + 0.5f * left), seed + flicker + i);
			}
			if (cracked < FireDanceEntity.CRACK_TICKS) {
				fire.flame(at(dance, seen, lash, 1.0f, 0.0f, partialTick), 0.32f, 0.95f, seed + flicker);
			}
		}
	}

	private static boolean isInOwnEyes(Minecraft client, FireDanceEntity dance, Vec3 place) {
		return dance.owner() == client.player && !client.gameRenderer.getMainCamera().isDetached()
				&& place.distanceTo(client.gameRenderer.getMainCamera().getPosition()) < EYE_ROOM;
	}

	/** A point of a lash, as it was some ticks ago. */
	private static Vec3 at(FireDanceEntity dance, Seen seen, int lash, float share, float ago, float partialTick) {
		LivingEntity owner = dance.owner();
		Vec3 feet = owner.getPosition(partialTick);
		float ticks = dance.tickCount + partialTick - ago;
		float angle = dance.angle(ticks, share) + lash * Mth.PI;
		int sector = Math.floorMod(Math.round(angle / Mth.TWO_PI * SECTORS), SECTORS);
		double out = Math.min(HAND_REACH + (FireDanceEntity.RADIUS - HAND_REACH) * share * FireDanceEntity.unrolled(ticks), Math.max(0.4, seen.reach[sector]));
		// The ring leans, and slowly turns the side that is up. That makes the lashes swoop.
		double height = HAND_HEIGHT + 0.17 * out * share * Mth.cos(angle - ticks * 0.11f) + 0.16 * share * Mth.sin(share * 9.0f - ticks * 0.9f);
		Vec3 whirling = feet.add(out * Mth.cos(angle), Math.max(0.15, height), out * Mth.sin(angle));
		float cracked = dance.isCracking() ? dance.crackTicks() + partialTick - ago : 0.0f;
		if (cracked <= 0.0f || seen.ground == null) {
			return whirling;
		}
		Vec3 falling = falling(dance, seen, feet, lash, share, cracked);
		return cracked >= 2.0f ? falling : whirling.lerp(falling, BendingClip.smooth(cracked / 2.0f));
	}

	/** Both lashes, wound around each other, from above the head down to the ground. */
	private static Vec3 falling(FireDanceEntity dance, Seen seen, Vec3 feet, int lash, float share, float cracked) {
		float point = share * (GROUND_POINTS - 1);
		int before = Math.min((int) point, GROUND_POINTS - 2);
		Vec3 lying = seen.ground[before].lerp(seen.ground[before + 1], point - before);
		Vec3 side = new Vec3(-dance.ahead().z, 0.0, dance.ahead().x);
		float twist = share * 11.0f + lash * Mth.PI - cracked * 1.4f;
		// The tip comes last, so the whole thing cracks like a whip.
		float fallen = Mth.clamp((cracked - 1.5f - 1.3f * share) / (FireDanceEntity.CRACK_TICKS - 2.8f), 0.0f, 1.0f);
		if (fallen >= 1.0f) {
			return lying.add(side.scale(0.2 * Mth.sin(twist))).add(0.0, 0.1 + 0.1 * Mth.cos(twist), 0.0);
		}
		float up = Mth.lerp(fallen * fallen, 2.1f, 0.0f);
		double length = FireDanceEntity.LENGTH * share;
		double base = Mth.lerp(fallen, 2.0, 0.1);
		return feet.add(dance.ahead().scale(0.3 + length * Mth.cos(up))).add(0.0, base + length * Mth.sin(up) + (lying.y - feet.y) * fallen, 0.0)
				.add(side.scale(0.2 * Mth.sin(twist)));
	}

	private static final class Seen {
		private final double[] reach = new double[SECTORS];
		private Vec3[] ground;
		private boolean landed;
	}
}
