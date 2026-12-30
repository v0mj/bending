package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.ShadowClawsEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws Shadow Claws: three hooks of shadow that curl around the hand, and then three long slashes that tear ahead. */
final class ShadowClawsEffect {
	private static final int PLACES = 15;
	private static final float SWIPE_TICKS = 3.0f;

	private ShadowClawsEffect() {
	}

	/** Whether a player holds them back in the fist. */
	static boolean isGathering(Player player) {
		return ShadowEffects.all(ShadowClawsEntity.class).stream().anyMatch(claws -> claws.owner() == player && !claws.isLetGo());
	}

	static void tick(ShadowClawsEntity claws) {
		if (claws.isLetGo()) {
			double reach = ShadowClawsEntity.reach(claws.charge());
			for (int i = 0; i < 3 + Math.round(5 * claws.charge()); i++) {
				Motes.SHADE.add(claws.position().add(Motes.spread3(0.6 * reach)), Motes.spread3(0.04), 0.14 + 0.16 * claws.charge(), 12);
			}
		} else if (claws.owner() != null && Motes.chance() < 0.3f + 0.7f * claws.charge()) {
			Motes.SHADE.add(hand(claws.owner(), 1.0f).add(Motes.spread3(0.25)), new Vec3(0.0, 0.03, 0.0), 0.07 + 0.08 * claws.charge(), 12);
		}
	}

	private static Vec3 hand(LivingEntity owner, float partialTick) {
		return Bolts.isOwnView(owner) ? Bolts.inView(owner, 0.62, -0.3, 1.05, partialTick) : Bolts.beside(owner, 0.5, 1.35, 0.25, partialTick);
	}

	static void draw(PictureBrush brush, ShadowClawsEntity claws, float partialTick) {
		LivingEntity owner = claws.owner();
		if (owner == null) {
			return;
		}
		if (!claws.isLetGo()) {
			gather(brush, owner, claws.charge(), claws.tickCount + partialTick, partialTick);
			return;
		}
		Vec3 way = Vec3.directionFromRotation(claws.getXRot(), claws.getYRot());
		double reach = ShadowClawsEntity.reach(claws.charge());
		float ticks = claws.flownTicks() - 1 + partialTick;
		slashes(brush, claws.getPosition(partialTick), way, reach, claws.isCrossed(), Mth.clamp(ticks / SWIPE_TICKS, 0.0f, 1.0f), 1.0f);
	}

	private static void gather(PictureBrush brush, LivingEntity owner, float charge, float ticks, float partialTick) {
		boolean inView = Bolts.isOwnView(owner);
		Vec3 hand = hand(owner, partialTick);
		Vec3 ahead = inView ? owner.getViewVector(partialTick) : Vec3.directionFromRotation(0.0f, owner.yBodyRot);
		Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x).normalize();
		Vec3 above = side.cross(ahead).normalize();
		double size = (inView ? 0.34 : 0.55) * (0.35 + 0.65 * charge) * Math.min(1.0f, ticks / 4.0f);
		brush.glow();
		brush.sprite(hand, size * 1.5, ticks * 0.1, PictureBrush.WISP, ShadowEffects.VIOLET, 0.7f);
		for (int i = -1; i <= 1; i++) {
			// Like the claws of a cat: out of the fist, up and ahead.
			double shake = charge >= 1.0f ? 0.02 * Math.sin(ticks * 2.3 + i) : 0.0;
			Vec3 root = hand.add(side.scale(0.42 * i * size));
			Vec3[] line = PictureBrush.curve(root.subtract(ahead.scale(0.5 * size)), root.add(above.scale(0.9 * size)), root.add(above.scale(1.1 * size)).add(ahead.scale(0.9 * size)),
					root.add(ahead.scale(1.7 * size)).add(above.scale((0.1 + shake) * size)).add(side.scale(0.18 * i * size)), PLACES);
			slash(brush, line, 0.2 * size, 1.0f);
		}
		brush.solid();
		brush.sprite(hand, size * 1.0, -ticks * 0.07, PictureBrush.WISP, ShadowEffects.DARK, 0.9f);
	}

	/** Three slashes side by side that lean to one side and bulge ahead. */
	static void slashes(PictureBrush brush, Vec3 middle, Vec3 way, double reach, boolean crossed, float drawn, float share) {
		Vec3 side = Math.abs(way.y) > 0.98 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(-way.z, 0.0, way.x).normalize();
		Vec3 above = side.cross(way).normalize();
		double lean = crossed ? -0.75 : 0.75;
		// From the upper right to the lower left, or the other way for the second ones.
		Vec3 along = above.scale(-Math.sin(0.95)).subtract(side.scale(Math.cos(0.95) * Math.signum(lean)));
		Vec3 apart = along.cross(way).normalize();
		for (int i = -1; i <= 1; i++) {
			double length = reach * (i == 0 ? 1.12 : 0.9);
			Vec3[] line = new Vec3[PLACES];
			for (int j = 0; j < PLACES; j++) {
				double t = -1.0 + 2.0 * drawn * j / (PLACES - 1.0);
				line[j] = middle.add(along.scale(t * length)).add(apart.scale(i * 0.42 * reach * (1.0 - 0.18 * t))).add(way.scale(0.6 * reach * (1.0 - t * t) - 0.3 * reach));
			}
			slash(brush, line, 0.21 * reach * (0.45 + 0.55 * drawn), share);
		}
	}

	/** Pointed at both ends, also while it is still growing. */
	private static void slash(PictureBrush brush, Vec3[] line, double half, float share) {
		brush.glow();
		brush.ribbon(beside(brush, line, half, true), taper(line.length, half * 1.5), PictureBrush.LINE, 0.0f, 1.0f, ShadowEffects.VIOLET, 0.75f * share, 0.95f * share);
		brush.solid();
		brush.ribbon(line, PictureBrush.wide(line.length, half), PictureBrush.CLAW, 0.0f, 1.0f, ShadowEffects.DARK, share, share);
		brush.glow();
		// The edge of the blade.
		brush.ribbon(beside(brush, line, half, false), taper(line.length, half * 0.2), PictureBrush.LINE, 0.0f, 1.0f, ShadowEffects.PALE, 0.4f * share, 0.95f * share);
	}

	/** The claw is bent within its picture. This is the way through the middle of it, or along its inner edge. */
	private static Vec3[] beside(PictureBrush brush, Vec3[] line, double half, boolean middle) {
		Vec3[] way = new Vec3[line.length];
		for (int i = 0; i < line.length; i++) {
			Vec3 along = line[Math.min(line.length - 1, i + 1)].subtract(line[Math.max(0, i - 1)]);
			Vec3 across = along.cross(line[i].subtract(brush.camera())).normalize();
			double off = (i / (line.length - 1.0) - 0.45) / 0.55;
			double center = 0.6 + 0.27 * off * off;
			double place = middle ? center : 2.0 * center - 0.96;
			way[i] = line[i].subtract(across.scale((place - 0.5) * 2.0 * half));
		}
		return way;
	}

	private static double[] taper(int count, double half) {
		double[] widths = new double[count];
		for (int i = 0; i < count; i++) {
			widths[i] = half * Math.pow(Math.sin(Math.PI * Math.max(0.0, Math.min(1.0, i / (count - 1.0)))), 0.7);
		}
		return widths;
	}
}
