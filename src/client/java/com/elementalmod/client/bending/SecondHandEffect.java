package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.SecondHandEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws the Second Hand: a golden blade that whirls, stands still in the air, and whirls back. */
final class SecondHandEffect {
	private static final double SPIN = 0.95;
	private static final Map<SecondHandEntity, double[]> ANGLES = new HashMap<>();

	private SecondHandEffect() {
	}

	static void reset() {
		ANGLES.clear();
	}

	/** Whether a player still winds it up. */
	static boolean isGathering(Player player) {
		return TimeEffects.all(SecondHandEntity.class).stream().anyMatch(hand -> hand.owner() == player && !hand.isLetGo());
	}

	static void tick(SecondHandEntity hand) {
		ANGLES.keySet().removeIf(Entity::isRemoved);
		double[] angle = ANGLES.computeIfAbsent(hand, key -> new double[2]);
		angle[0] = angle[1];
		angle[1] += !hand.isLetGo() ? 0.12 + 0.3 * hand.charge() : hand.isStanding() ? 0.0 : hand.isReturning() ? -1.35 * SPIN : SPIN;
		if (hand.isLetGo()) {
			for (int i = 0; i < 2 + Math.round(3 * hand.charge()); i++) {
				Motes.GOLD.add(hand.position().add(Motes.spread3(0.7 * SecondHandEntity.reach(hand.charge()))), Motes.spread3(0.03), 0.05, 12);
			}
		}
	}

	static void draw(PictureBrush brush, SecondHandEntity hand, float partialTick) {
		LivingEntity owner = hand.owner();
		double[] angles = ANGLES.get(hand);
		if (owner == null || angles == null) {
			return;
		}
		double angle = Mth.lerp(partialTick, angles[0], angles[1]);
		float charge = hand.charge();
		boolean inView = Bolts.isOwnView(owner);
		if (!hand.isLetGo()) {
			float ticks = hand.tickCount + partialTick;
			Vec3 place = inView ? Bolts.inView(owner, 0.72, -0.28, 1.15, partialTick) : Bolts.beside(owner, 0.62, 1.4, 0.45, partialTick);
			Vec3 ahead = inView ? owner.getViewVector(partialTick) : Vec3.directionFromRotation(0.0f, owner.yBodyRot);
			double size = (inView ? 0.3 : 0.55) * (0.45 + 0.75 * charge) * PictureBrush.pop(ticks / 5.0f);
			// Upright beside the hand, turned a little toward the eyes.
			Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x).normalize().add(ahead.scale(0.45)).normalize();
			blade(brush, place, side.scale(size), side.cross(ahead).normalize().scale(size), angle, 1.0f);
			brush.glow();
			brush.plate(place, side.scale(size * 1.06), side.cross(ahead).normalize().scale(size * 1.06), PictureBrush.HALO, PictureBrush.WHITE, 0.35f + 0.6f * charge);
			return;
		}
		Vec3 place = hand.getPosition(partialTick);
		double reach = SecondHandEntity.reach(charge) * Math.min(1.0, (hand.flownTicks() + partialTick + 1.0) / 4.0);
		Vec3 way = Vec3.directionFromRotation(hand.getXRot(), hand.getYRot());
		Vec3 right = new Vec3(-way.z, 0.0, way.x).normalize();
		// Tilted, so that its whole length shows from behind, from the side and from above.
		Vec3 normal = way.scale(-0.62).add(0.0, 0.66, 0.0).add(right.scale(0.3)).normalize();
		Vec3 side = normal.cross(way).normalize().scale(reach);
		Vec3 above = side.cross(normal);
		if (!hand.isStanding()) {
			int count = 14;
			double back = hand.isReturning() ? 1.0 : -1.0;
			for (int end = 0; end < 2; end++) {
				Vec3[] arc = new Vec3[count];
				for (int i = 0; i < count; i++) {
					double at = angle + end * Math.PI + back * 1.9 * (1.0 - i / (count - 1.0));
					arc[i] = place.add(above.scale(0.82 * Math.cos(at))).add(side.scale(0.82 * Math.sin(at)));
				}
				brush.glow();
				brush.ribbon(arc, PictureBrush.wide(count, 0.17 * reach), i -> normal, PictureBrush.STREAK, 0.0f, 0.97f, end == 0 ? TimeEffects.GOLD : TimeEffects.TEAL, 0.0f, 0.9f);
			}
		} else {
			// Time stands still for a moment.
			brush.solid();
			brush.plate(place, side.scale(1.12), above.scale(1.12), PictureBrush.HALO, PictureBrush.WHITE, 1.0f);
			brush.glow();
			brush.plate(place, side.scale(1.5), above.scale(1.5), PictureBrush.RING, TimeEffects.TEAL, 0.6f);
		}
		blade(brush, place, side, above, angle, 1.0f);
	}

	/** Three layers, so that it has an edge and does not vanish from the side. */
	private static void blade(PictureBrush brush, Vec3 place, Vec3 side, Vec3 above, double angle, float share) {
		Vec3 thick = side.cross(above).normalize().scale(0.022 * side.length());
		if (thick.dot(brush.camera().subtract(place)) < 0.0) {
			thick = thick.scale(-1.0);
		}
		brush.glow();
		brush.sprite(place, 0.95 * side.length(), 0.0, PictureBrush.LIGHT, TimeEffects.GOLD, 0.5f * share);
		brush.solid();
		for (int layer = -1; layer <= 1; layer++) {
			brush.turned(place.add(thick.scale(layer)), side, above, angle, PictureBrush.SECOND, layer == 1 ? PictureBrush.WHITE : 0x8A5A20, share);
		}
	}
}
