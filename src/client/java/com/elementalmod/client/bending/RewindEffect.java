package com.elementalmod.client.bending;

import com.elementalmod.bending.Skill;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.RewindEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws a Rewind: all the places the player comes back to wait for them as golden shapes, and a clock runs backward behind them. */
final class RewindEffect {
	private static final int USUAL_TICKS = 100;
	private static final int FAR_TICKS = 160;
	private static final int EVERY = 8;

	private RewindEffect() {
	}

	private static int length(Player owner) {
		boolean far = owner == Minecraft.getInstance().player && ElementalModClient.bending().has(Skill.FAR_BACK);
		return Math.min(Trails.length(owner), far ? FAR_TICKS : USUAL_TICKS);
	}

	/** How far back they are, in ticks. The same as in RewindEntity. */
	private static double back(RewindEntity rewind, Player owner, float partialTick) {
		double share = Mth.clamp((rewind.tickCount - 1 + partialTick) / RewindEntity.TICKS, 0.0, 1.0);
		return (length(owner) - 1) * share * share * (3.0 - 2.0 * share);
	}

	static void tick(RewindEntity rewind) {
		if (rewind.owner() instanceof Player owner) {
			Trails.want(owner);
			Motes.GOLD.burst(owner.position().add(0.0, 1.0, 0.0), 6, 0.08, 0.06);
			if (rewind.tickCount >= RewindEntity.TICKS) {
				Trails.forget(owner);
			}
		}
	}

	static void draw(PictureBrush brush, RewindEntity rewind, float partialTick) {
		if (!(rewind.owner() instanceof Player owner) || Trails.length(owner) == 0) {
			return;
		}
		double back = back(rewind, owner, partialTick);
		boolean ownView = Bolts.isOwnView(owner);
		for (int ago = length(owner) - 1; ago > back; ago -= EVERY) {
			BodyCopy body = Trails.at(owner, ago);
			if (body != null) {
				float share = Mth.clamp(1.0f - (float) (ago - back) / 60.0f, 0.12f, 0.6f);
				// One right before the camera would hide everything.
				TimeEffects.ghost(brush, body, body, 0.0f, share * Mth.clamp((float) (body.place().distanceTo(brush.camera()) - 3.0) / 3.0f, 0.0f, 1.0f));
			}
		}
		// A thread of light along the whole way.
		int count = Math.max(2, length(owner) / 4);
		Vec3[] way = new Vec3[count];
		for (int i = 0; i < count; i++) {
			way[i] = Trails.at(owner, i * 4).place().add(0.0, 0.9, 0.0);
		}
		brush.glow();
		brush.ribbon(way, PictureBrush.wide(count, 0.12), PictureBrush.LINE, 0.0f, 1.0f, TimeEffects.GOLD, 0.3f, 1.0f);
		if (!ownView) {
			float ticks = rewind.tickCount + partialTick;
			Vec3 middle = owner.getPosition(partialTick).add(0.0, 1.0, 0.0);
			Vec3 away = middle.subtract(brush.camera()).normalize().scale(0.6);
			double size = 1.5 * PictureBrush.pop(ticks / 5.0f);
			TimeEffects.clock(brush, middle.add(away), brush.right().scale(size), brush.up().scale(size), -ticks * 0.18, -ticks * 1.1, 0.9f);
			brush.sprite(middle.add(away.scale(0.9)), size * 1.35, ticks * 0.4, PictureBrush.BACK, PictureBrush.WHITE, 0.9f);
		}
	}
}
