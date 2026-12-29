package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.ThunderboltEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Draws a Thunderbolt while it gathers: small arcs that jump between the turning hands, and later over the whole body. */
public final class ThunderboltEffect {
	/** Ticks of one turn of the arms, the length of thunderbolt_stance. */
	private static final float TURN_TICKS = 18.0f;

	private static final Set<ThunderboltEntity> BOLTS = new HashSet<>();

	private ThunderboltEffect() {
	}

	public static void reset() {
		BOLTS.clear();
	}

	/** Whether a player turns the arms to gather lightning. */
	public static boolean isGathering(Player player) {
		return BOLTS.stream().anyMatch(bolt -> bolt.owner() == player && bolt.isHeld());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		BOLTS.removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof ThunderboltEntity bolt) || bolt.owner() == null) {
				continue;
			}
			BOLTS.add(bolt);
			for (int hand = 0; hand < 2; hand++) {
				if (Flames.chance() < 0.3f + 0.5f * bolt.size()) {
					Flames.electricSpark(hand(bolt.owner(), hand, 1.0f), Flames.spread3(0.22));
				}
			}
		}
	}

	/** Where a hand is on its circle. The same numbers are in thunderbolt_stance. */
	private static Vec3 hand(LivingEntity owner, int hand, float partialTick) {
		double angle = Mth.TWO_PI * (owner.tickCount + partialTick) / TURN_TICKS + hand * Math.PI;
		double side = hand == 0 ? 1.0 : -1.0;
		if (Bolts.isOwnView(owner)) {
			return Bolts.inView(owner, 0.55 * side + 0.32 * Math.cos(angle), -0.42 + 0.32 * Math.sin(angle), 1.15, partialTick);
		}
		return Bolts.beside(owner, (5.5 * side + 4.5 * Math.cos(angle)) / 17.0, (20.5 + 4.5 * Math.sin(angle)) / 17.0, 0.5, partialTick);
	}

	public static void render(WorldRenderContext context) {
		if (BOLTS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs light = FirePuffs.in(buffers).electric(true);
		for (ThunderboltEntity bolt : BOLTS) {
			if (bolt.owner() != null) {
				gather(light, bolt, bolt.owner(), partialTick);
			}
		}
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}

	private static void gather(FirePuffs light, ThunderboltEntity bolt, LivingEntity owner, float partialTick) {
		float size = bolt.size();
		int flicker = bolt.tickCount / 2 * 101 + bolt.getId();
		// Close to the own eyes it has to be finer.
		float fine = Bolts.isOwnView(owner) ? 0.5f : 1.0f;
		double width = (0.018 + 0.018 * size) * fine;
		for (int hand = 0; hand < 2; hand++) {
			Vec3 place = hand(owner, hand, partialTick);
			light.flame(place, (0.09f + 0.09f * size) * fine, 0.86f, bolt.tickCount / 2 * 7 + hand);
			// The way the hand has come glows on.
			Vec3 last = place;
			int trail = 5 + Math.round(8 * size);
			for (int i = 1; i <= trail; i++) {
				Vec3 behind = hand(owner, hand, partialTick - 0.8f * i).add(Bolts.jitter(flicker + hand * 50 + i, 0.05 + 0.05 * size));
				float share = i / (float) trail;
				light.streak(last, behind, width * 1.3 * (1.0 - share), 0.97f - 0.6f * share);
				last = behind;
			}
			if (WaterBlobs.random(flicker, 40 + hand) < 0.45f + 0.5f * size) {
				Bolts.arc(light, place, hand(owner, 1 - hand, partialTick), flicker + hand * 9, width, 0.16 + 0.1 * size);
			}
		}
		if (size > 0.25f && !Bolts.isOwnView(owner)) {
			crawl(light, owner, 1 + Math.round(3 * size), flicker, width, partialTick);
		}
	}

	/** Small arcs that run over a body. */
	static void crawl(FirePuffs light, LivingEntity owner, int count, int seed, double width, float partialTick) {
		for (int i = 0; i < count; i++) {
			double angle = Mth.TWO_PI * WaterBlobs.random(seed + i, 3);
			double high = 0.2 + 1.5 * WaterBlobs.random(seed + i, 4);
			Vec3 from = Bolts.beside(owner, 0.42 * Math.cos(angle), high, 0.42 * Math.sin(angle), partialTick);
			Vec3 to = Bolts.beside(owner, 0.55 * Math.cos(angle + 1.1), high + 0.7 * (WaterBlobs.random(seed + i, 5) - 0.5), 0.55 * Math.sin(angle + 1.1), partialTick);
			Bolts.arc(light, from, to, seed + 70 + i, width, 0.2);
		}
	}
}
