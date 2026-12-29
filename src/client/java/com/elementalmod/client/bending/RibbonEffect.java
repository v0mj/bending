package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Steel;
import com.elementalmod.client.render.SteelBits;
import com.elementalmod.entity.RibbonEntity;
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

/** Draws Steel Ribbon: a band that winds around its owner, darts ahead like a tongue, or is swung in a wide bow. */
public final class RibbonEffect {
	private static final int POINTS = 56;
	private static final double WIDTH = 0.13;
	private static final double WIDTH_FULL = 0.24;
	/** The shine it leaves behind in a swing. */
	private static final int ECHOES = 7;
	private static final float ECHO_TICKS = 0.32f;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	private static final Map<RibbonEntity, Vec3> TIPS = new HashMap<>();

	private RibbonEffect() {
	}

	public static void reset() {
		TIPS.clear();
	}

	/** Whether a player lets the band wind around them. */
	static boolean isWinding(Player player) {
		return TIPS.keySet().stream().anyMatch(ribbon -> ribbon.owner() == player && !ribbon.isRemoved() && !ribbon.isStriking() && ribbon.isSweep());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		TIPS.keySet().removeIf(Entity::isRemoved);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof RibbonEntity ribbon) || ribbon.owner() == null) {
				continue;
			}
			Vec3 tip = shape(ribbon, 0.0f, 0.0f).places[POINTS - 1];
			Vec3 before = TIPS.put(ribbon, tip);
			if (!ribbon.isStriking() || before == null) {
				continue;
			}
			Vec3 moved = tip.subtract(before);
			if (moved.length() > 0.5) {
				for (int i = 0; i < 3 + 5 * ribbon.size(); i++) {
					SteelBits.spark(before.lerp(tip, SteelBits.chance()), moved.scale(0.16).add(SteelBits.spread(0.07)), 0.02f, 7 + (int) (7 * SteelBits.chance()));
				}
			}
			if (!ribbon.isSweep() && ribbon.strikeTicks() == 4) {
				SteelBits.sparks(tip, 9, 0.22);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (TIPS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		Steel steel = Steel.in(buffers);
		for (RibbonEntity ribbon : TIPS.keySet()) {
			if (ribbon.owner() != null) {
				Shape shape = shape(ribbon, partialTick, 0.0f);
				steel.lit(ribbon.owner().getEyePosition(partialTick)).heat(0.0f).band(shape.places, shape.across);
			}
		}
		buffers.endBatch(Steel.RENDER_TYPE);
		Steel fading = Steel.fading(buffers);
		for (RibbonEntity ribbon : TIPS.keySet()) {
			if (ribbon.owner() == null || !ribbon.isStriking() || !ribbon.isSweep()) {
				continue;
			}
			for (int echo = 1; echo <= ECHOES; echo++) {
				Shape shape = shape(ribbon, partialTick, echo * ECHO_TICKS);
				fading.lit(ribbon.owner().getEyePosition(partialTick)).alpha(0.34f * (1.0f - echo / (ECHOES + 1.0f))).band(shape.places, shape.across);
			}
		}
		buffers.endBatch(Steel.FADING_TYPE);
	}

	private static Shape shape(RibbonEntity ribbon, float partialTick, float ago) {
		LivingEntity owner = ribbon.owner();
		boolean ownView = Bolts.isOwnView(owner);
		if (!ribbon.isStriking()) {
			return wound(ribbon, owner, ownView, partialTick);
		}
		float ticks = Math.max(0.0f, ribbon.strikeTicks() + partialTick - ago);
		return ribbon.isSweep() ? swung(ribbon, owner, ownView, ticks, partialTick) : darted(ribbon, owner, ownView, ticks, partialTick);
	}

	/** Around the body like the band of a gymnast, with more turns the longer it gets. */
	private static Shape wound(RibbonEntity ribbon, LivingEntity owner, boolean ownView, float partialTick) {
		float ticks = ribbon.tickCount + partialTick;
		float size = ribbon.size();
		float turns = 0.7f + 1.9f * size;
		double wide = WIDTH + (WIDTH_FULL - WIDTH) * size;
		Vec3 feet = owner.getPosition(partialTick);
		Vec3 hand = ownView ? Bolts.inView(owner, 0.5, -0.25, 0.9, partialTick) : Bolts.beside(owner, 0.55, 1.75, 0.25, partialTick);
		Shape shape = new Shape();
		for (int i = 0; i < POINTS; i++) {
			float share = i / (POINTS - 1.0f);
			double angle = share * turns * Mth.TWO_PI + ticks * (0.34 + 0.2 * size);
			double far = (ownView ? 1.5 : 0.95) + 0.25 * size + 0.1 * Math.sin(ticks * 0.3 + share * 9.0);
			// In the own view it stays below the eyes.
			double high = Mth.lerp(share, ownView ? 0.95 : 1.65, 0.25) + 0.08 * Math.sin(angle * 2.0 + ticks * 0.2);
			Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
			Vec3 place = feet.add(out.scale(far)).add(0.0, high, 0.0);
			shape.places[i] = hand.lerp(place, BendingClip.smooth(share * 6.0f));
			double twist = 0.5 * Math.sin(angle + ticks * 0.25);
			shape.across[i] = UP.scale(Math.cos(twist)).add(out.scale(Math.sin(twist))).scale(wide * taper(share));
		}
		return shape;
	}

	private static Shape darted(RibbonEntity ribbon, LivingEntity owner, boolean ownView, float ticks, float partialTick) {
		Vec3 ahead = ribbon.ahead();
		Vec3 right = ribbon.right();
		Vec3 up = right.cross(ahead);
		Vec3 hand = ownView ? Bolts.inView(owner, 0.34, -0.3, 0.75, partialTick) : Bolts.beside(owner, 0.22, 1.36, 0.72, partialTick);
		double far = Math.max(0.15, ribbon.length() * RibbonEntity.dart(ticks));
		Vec3 end = owner.getEyePosition(partialTick).add(0.0, -0.3, 0.0).add(ahead.scale(far));
		// It leaves in waves and is pulled straight. On the way back it curls up again.
		double loose = ticks < 4.0f ? 0.55 * (1.0 - ticks / 4.0) + 0.05 : 0.05 + 0.6 * BendingClip.smooth((ticks - 5.0f) / 4.0f);
		Shape shape = new Shape();
		for (int i = 0; i < POINTS; i++) {
			float share = i / (POINTS - 1.0f);
			double wave = share * 13.0 - ticks * 1.5;
			double middle = Math.sin(share * Math.PI);
			shape.places[i] = hand.lerp(end, share).add(up.scale(loose * middle * Math.sin(wave))).add(right.scale(loose * middle * Math.cos(wave)));
			double twist = 0.7 + share * 7.0 - ticks * 0.8;
			shape.across[i] = up.scale(Math.cos(twist)).add(right.scale(Math.sin(twist))).scale(WIDTH * taper(share));
		}
		return shape;
	}

	private static Shape swung(RibbonEntity ribbon, LivingEntity owner, boolean ownView, float ticks, float partialTick) {
		Vec3 ahead = ribbon.ahead();
		Vec3 right = ribbon.right();
		Vec3 up = right.cross(ahead);
		boolean twice = ribbon.cutsTwice();
		float atHand = RibbonEntity.angle(ticks, 0.0f, twice);
		Vec3 hand = ownView ? Bolts.inView(owner, 0.1 + 0.55 * Math.sin(atHand), -0.38, 0.8, partialTick)
				: Bolts.beside(owner, 0.12 + 0.62 * Math.sin(atHand), 1.35, 0.15 + 0.55 * Math.cos(atHand), partialTick);
		Vec3 origin = owner.getEyePosition(partialTick).add(0.0, -0.45, 0.0);
		double wide = Mth.lerp(ribbon.size(), WIDTH, WIDTH_FULL);
		// It unrolls as it sets off and is pulled in at the end.
		float in = 1.0f - BendingClip.smooth((ticks - ribbon.endTick() + 4.0f) / 4.0f);
		double length = ribbon.length() * Mth.lerp(BendingClip.smooth(ticks / 3.5f), 0.2f, 1.0f) * (0.12 + 0.88 * in);
		Shape shape = new Shape();
		for (int i = 0; i < POINTS; i++) {
			float share = i / (POINTS - 1.0f);
			float angle = RibbonEntity.angle(ticks, share, twice);
			Vec3 way = ahead.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
			double wave = 0.4 * share * Math.sin(share * 8.0 - ticks * 0.8);
			Vec3 place = origin.add(way.scale(length * share)).add(up.scale(wave));
			shape.places[i] = hand.lerp(place, Math.min(1.0f, share * 4.0f));
			// The edge leads, and the band turns a little along its length.
			double twist = 1.05 + 0.75 * Math.sin(share * 6.0 - ticks * 0.6);
			Vec3 along = new Vec3(0.0, 0.0, 0.0).add(ahead.scale(-Math.sin(angle))).add(right.scale(Math.cos(angle)));
			shape.across[i] = up.scale(Math.cos(twist)).add(along.scale(Math.sin(twist))).scale(wide * 1.25 * taper(share));
		}
		return shape;
	}

	/** Narrow at the hand and a point at the end. */
	private static double taper(float share) {
		return Math.min(1.0, 0.35 + 3.0 * share) * (share > 0.86f ? Math.max(0.0, (1.0f - share) / 0.14f) : 1.0);
	}

	/** The middle of the band at every point, and from there to its edge. */
	private static final class Shape {
		private final Vec3[] places = new Vec3[POINTS];
		private final Vec3[] across = new Vec3[POINTS];
	}
}
