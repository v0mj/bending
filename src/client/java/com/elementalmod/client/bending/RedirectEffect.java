package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.RedirectEntity;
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
 * Draws Redirect: a whirl of arcs before the open left hand. The blow it takes in runs up the arm, through the chest and
 * into the other hand.
 */
public final class RedirectEffect {
	private static final int ARCS = 9;
	private static final float OPEN_TICKS = 4.0f;

	/** The tick at which the blow came, or -1. */
	private static final Map<RedirectEntity, Integer> HANDS = new HashMap<>();

	private RedirectEffect() {
	}

	public static void reset() {
		HANDS.clear();
	}

	/** Whether a player waits for a blow with an open hand. */
	public static boolean isWaiting(Player player) {
		return HANDS.entrySet().stream().anyMatch(entry -> entry.getKey().owner() == player && entry.getValue() < 0);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		HANDS.keySet().removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof RedirectEntity hand && hand.owner() != null) {
				int taken = HANDS.computeIfAbsent(hand, key -> -1);
				if (hand.isLoaded() && taken < 0) {
					HANDS.put(hand, hand.tickCount);
					Flames.electricBurst(palm(hand.owner(), 1.0f), 34, 1.2f);
				} else if (Flames.chance() < 0.5f && taken < 0) {
					Flames.electricSpark(palm(hand.owner(), 1.0f), Flames.spread3(0.2));
				}
			}
		}
	}

	/** The open left hand. The same places are in the clip redirect_stance. */
	private static Vec3 palm(LivingEntity owner, float partialTick) {
		return Bolts.isOwnView(owner) ? Bolts.inView(owner, -0.36, -0.2, 1.15, partialTick) : Bolts.beside(owner, -0.1, 1.38, 1.0, partialTick);
	}

	private static Vec3 otherHand(LivingEntity owner, float partialTick) {
		return Bolts.isOwnView(owner) ? Bolts.inView(owner, 0.6, -0.5, 1.0, partialTick) : Bolts.beside(owner, 0.5, 1.0, -0.15, partialTick);
	}

	public static void render(WorldRenderContext context) {
		if (HANDS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs light = FirePuffs.in(buffers).electric(true);
		HANDS.forEach((hand, taken) -> {
			if (hand.owner() != null) {
				draw(light, hand, hand.owner(), taken, partialTick);
			}
		});
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void draw(FirePuffs light, RedirectEntity hand, LivingEntity owner, int taken, float partialTick) {
		float ticks = hand.tickCount + partialTick;
		int flicker = hand.tickCount / 2 * 113 + hand.getId() * 7;
		Vec3 palm = palm(owner, partialTick);
		Vec3 look = owner.getViewVector(partialTick);
		if (taken < 0) {
			// A shallow whirl that turns inward, toward the middle of the palm.
			float open = BendingClip.smooth(ticks / OPEN_TICKS);
			Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			Vec3 up = side.cross(look);
			double wide = (Bolts.isOwnView(owner) ? 0.34 : 0.62) * open;
			for (int i = 0; i < ARCS; i++) {
				double angle = i * Mth.TWO_PI / ARCS + ticks * 0.32;
				Vec3 rim = palm.add(side.scale(wide * Math.cos(angle))).add(up.scale(wide * Math.sin(angle))).add(look.scale(0.16 * open));
				Vec3 inner = palm.add(side.scale(0.35 * wide * Math.cos(angle + 1.0))).add(up.scale(0.35 * wide * Math.sin(angle + 1.0)));
				Bolts.arc(light, rim, inner, flicker + 9 * i, Bolts.isOwnView(owner) ? 0.007 : 0.012, 0.07);
				light.spark(rim, Bolts.isOwnView(owner) ? 0.014f : 0.035f, 0.9f);
			}
			light.flame(palm, 0.13f * open, 0.9f, hand.tickCount / 2);
			return;
		}
		float since = ticks - taken;
		if (since > RedirectEntity.THROUGH_TICKS) {
			return;
		}
		// In at the palm, through the chest, out at the other hand.
		Vec3 last = otherHand(owner, partialTick);
		Vec3 chest = Bolts.isOwnView(owner) ? Bolts.inView(owner, 0.1, -0.75, 0.9, partialTick) : Bolts.beside(owner, 0.0, 1.25, 0.2, partialTick);
		float through = since / RedirectEntity.THROUGH_TICKS;
		Bolts.bolt(light, palm, chest, flicker, 0.05, 0.12);
		if (through > 0.35f) {
			Bolts.bolt(light, chest, last, flicker + 40, 0.05, 0.12);
			light.flame(last, 0.1f + 0.2f * through, 0.97f, hand.tickCount / 2);
		}
		if (!Bolts.isOwnView(owner)) {
			ThunderboltEffect.crawl(light, owner, 6, flicker + (int) (100 * WaterBlobs.random(flicker, 1)), 0.03, partialTick);
		}
	}
}
