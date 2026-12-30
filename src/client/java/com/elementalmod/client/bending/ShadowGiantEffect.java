package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.ShadowGiantEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws the Shadow Giant: the shadow of the player themself, as tall as a house, that does whatever they do. Its arm reaches as far as it has to. */
public final class ShadowGiantEffect {
	private static final float VIEW_BEHIND = 10.5f;
	private static final double SHOULDER = 1.38;
	private static final double SHOULDER_ASIDE = 0.34;
	private static final float BACK_TICKS = 9.0f;

	private ShadowGiantEffect() {
	}

	/** How far the view stands behind a player. Usually it would be between the legs of the giant. */
	public static float viewDistance(Entity viewer, float usual) {
		for (ShadowGiantEntity giant : ShadowEffects.all(ShadowGiantEntity.class)) {
			if (giant.owner() == viewer) {
				float there = giant.isLeaving() ? 1.0f - giant.leaveTicks() / (float) ShadowGiantEntity.LEAVE_TICKS : giant.tickCount / (float) ShadowGiantEntity.RISE_TICKS;
				return Mth.lerp(PictureBrush.smooth(there), usual, Math.max(usual, VIEW_BEHIND));
			}
		}
		return usual;
	}

	static void tick(ShadowGiantEntity giant) {
		for (int i = 0; i < 3; i++) {
			Motes.SHADE.add(giant.position().add(Motes.spread(1.3), 0.3 + 5.5 * Motes.chance(), Motes.spread(1.3)), new Vec3(0.0, 0.05, 0.0), 0.45, 20);
		}
	}

	static void draw(PictureBrush brush, ShadowGiantEntity giant, float partialTick) {
		if (!(giant.owner() instanceof Player owner)) {
			return;
		}
		BodyCopy body = BodyCopy.of(owner, partialTick);
		if (body == null) {
			return;
		}
		float ticks = giant.tickCount + partialTick;
		float gone = giant.isLeaving() ? Mth.clamp((giant.leaveTicks() + partialTick) / ShadowGiantEntity.LEAVE_TICKS, 0.0f, 1.0f) : 0.0f;
		double up = PictureBrush.pop(ticks / ShadowGiantEntity.RISE_TICKS) * (1.0 - PictureBrush.smooth(gone));
		Vec3 place = giant.getPosition(partialTick);
		boolean mine = owner == Minecraft.getInstance().getCameraEntity();
		// From behind its owner nobody could see anything through it.
		float share = mine ? 0.6f : 0.95f;
		ShadowEffects.pool(brush, place, 2.9 * PictureBrush.pop(ticks / 7.0f) * (1.0 - gone), 20.0f, 1.0f);
		ShadowEffects.silhouette(brush, body, new BodyCopy.Look(place.add(0.0, 0.05, 0.0), 0.0f, ShadowGiantEntity.SIZE, Math.max(0.02, up), 0.0), share, mine ? 0.0f : 1.0f);
		float facing = body.turn();
		Vec3 ahead = Vec3.directionFromRotation(0.0f, facing);
		if (up > 0.5) {
			ShadowEffects.eyes(brush, place.add(ahead.scale(0.27 * ShadowGiantEntity.SIZE)).add(0.0, 1.6 * ShadowGiantEntity.SIZE * up, 0.0), facing, 0.42, 0.36, (float) Math.min(1.0, (up - 0.5) * 3.0));
		}
		float blow = giant.sinceBlow() + partialTick;
		if (blow < ShadowGiantEntity.BLOW_TICKS + BACK_TICKS) {
			double out = blow < ShadowGiantEntity.BLOW_TICKS ? Math.pow(blow / ShadowGiantEntity.BLOW_TICKS, 1.7) : 1.0 - PictureBrush.smooth((blow - ShadowGiantEntity.BLOW_TICKS - 2.0f) / (BACK_TICKS - 2.0f));
			Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x).scale(giant.isRight() ? 1.0 : -1.0);
			Vec3 shoulder = place.add(side.scale(SHOULDER_ASIDE * ShadowGiantEntity.SIZE)).add(0.0, SHOULDER * ShadowGiantEntity.SIZE * up, 0.0).add(ahead.scale(0.4));
			Vec3 goal = giant.goal().add(0.0, 0.7, 0.0);
			arm(brush, shoulder, shoulder.lerp(goal, out), side.scale(-1.0));
		}
	}

	/** An arm like that of a player, only endlessly long, with a fist at its end. */
	private static void arm(PictureBrush brush, Vec3 shoulder, Vec3 fist, Vec3 inward) {
		Vec3 way = fist.subtract(shoulder);
		if (way.length() < 0.5) {
			return;
		}
		Vec3 along = way.normalize();
		Vec3 side = along.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
		Vec3 above = side.cross(along).normalize();
		brush.glow();
		brush.ribbon(new Vec3[] {shoulder, shoulder.lerp(fist, 0.5), fist.add(along.scale(0.9))}, new double[] {0.9, 1.0, 1.5}, PictureBrush.LINE, 0.0f, 1.0f, ShadowEffects.VIOLET, 0.6f, 1.0f);
		brush.sprite(fist, 2.3, 0.0, PictureBrush.GLOW, ShadowEffects.VIOLET, 0.8f);
		brush.solid();
		box(brush, shoulder, fist, side, above, 0.42, 0.55);
		box(brush, fist.subtract(along.scale(0.75)), fist.add(along.scale(0.75)), side, above, 0.85, 0.85);
		// The thumb.
		Vec3 thumb = fist.add(side.scale(side.dot(inward) > 0.0 ? 0.9 : -0.9)).add(above.scale(0.25));
		box(brush, thumb.subtract(along.scale(0.35)), thumb.add(along.scale(0.5)), side, above, 0.24, 0.24);
	}

	private static void box(PictureBrush brush, Vec3 from, Vec3 to, Vec3 side, Vec3 above, double thick, double thickEnd) {
		Vec3[][] corners = new Vec3[2][4];
		for (int i = 0; i < 4; i++) {
			Vec3 out = side.scale(i == 0 || i == 3 ? -1.0 : 1.0).add(above.scale(i < 2 ? -1.0 : 1.0));
			corners[0][i] = from.add(out.scale(thick));
			corners[1][i] = to.add(out.scale(thickEnd));
		}
		int[] tones = {0x07030F, 0x140A28, 0x201040, 0x140A28};
		// Those that face away come first.
		for (int pass = 0; pass < 2; pass++) {
			for (int i = 0; i < 4; i++) {
				int next = (i + 1) % 4;
				Vec3 out = corners[0][i].add(corners[0][next]).scale(0.5).subtract(from);
				if (out.dot(brush.camera().subtract(from.add(out))) > 0.0 == (pass == 1)) {
					brush.face(corners[0][i], corners[0][next], corners[1][next], corners[1][i], tones[i], 1.0f, tones[i], 1.0f);
				}
			}
			int end = pass;
			boolean front = to.subtract(from).dot(brush.camera().subtract(from)) > 0.0;
			int which = front == (end == 1) ? 1 : 0;
			brush.face(corners[which][0], corners[which][1], corners[which][2], corners[which][3], 0x110822, 1.0f, 0x1B0D36, 1.0f);
		}
	}
}
