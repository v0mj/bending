package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.PictureBrush;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws what a Shadow Step leaves behind: the shadow of the player where they were, and a dark streak to where they are. */
final class ShadowStepEffect {
	private static final int TICKS = 14;
	private static final double FAR = 2.0;
	private static final int WAIT_TICKS = 6;
	private static final Map<Player, Integer> WAITING = new HashMap<>();
	private static final List<Step> STEPS = new ArrayList<>();

	private ShadowStepEffect() {
	}

	static void reset() {
		WAITING.clear();
		STEPS.clear();
	}

	/** Their client may hear of the new place a tick later. */
	static void start(Player player) {
		Trails.want(player);
		WAITING.put(player, WAIT_TICKS);
	}

	static void tick() {
		STEPS.removeIf(step -> ++step.age > TICKS);
		WAITING.entrySet().removeIf(entry -> {
			Player player = entry.getKey();
			for (int ago = 1; ago < 12 && ago < Trails.length(player); ago++) {
				BodyCopy before = Trails.at(player, ago);
				if (before != null && before.place().distanceTo(player.position()) > FAR) {
					STEPS.add(new Step(before, player.position()));
					return true;
				}
			}
			entry.setValue(entry.getValue() - 1);
			return entry.getValue() < 0;
		});
	}

	static void draw(PictureBrush brush, float partialTick) {
		for (Step step : STEPS) {
			float share = 1.0f - Mth.clamp((step.age + partialTick) / TICKS, 0.0f, 1.0f);
			Vec3 from = step.body.place().add(0.0, 1.0, 0.0);
			Vec3 to = step.to.add(0.0, 1.0, 0.0);
			Vec3 lift = new Vec3(0.0, 0.5, 0.0);
			Vec3[] way = PictureBrush.curve(from, from.lerp(to, 0.35).add(lift), from.lerp(to, 0.65).add(lift), to, 16);
			brush.glow();
			brush.ribbon(way, PictureBrush.wide(way.length, 0.75 * share), PictureBrush.LINE, 0.0f, 1.0f, ShadowEffects.VIOLET, 0.0f, 0.8f * share);
			brush.solid();
			brush.ribbon(way, PictureBrush.wide(way.length, 0.55 * share), PictureBrush.SMOKE, 0.0f, 0.6f, ShadowEffects.DARK, 0.1f, share);
			ShadowEffects.silhouette(brush, step.body, new BodyCopy.Look(step.body.place(), 0.0f, 1.0, 0.2 + 0.8 * share, 0.0), 0.9f * share, share);
		}
	}

	private static final class Step {
		private final BodyCopy body;
		private final Vec3 to;
		private int age;

		private Step(BodyCopy body, Vec3 to) {
			this.body = body;
			this.to = to;
		}
	}
}
