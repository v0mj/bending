package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.PastSelfEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws the Past Self: the player as they were two seconds ago, golden, on the ring of a clock. */
final class PastSelfEffect {
	private PastSelfEffect() {
	}

	static void tick(PastSelfEntity past) {
		if (past.owner() instanceof Player owner) {
			Trails.want(owner);
			BodyCopy body = Trails.at(owner, PastSelfEntity.BEHIND_TICKS);
			if (body != null && Motes.chance() < 0.7f) {
				Motes.GOLD.add(body.place().add(Motes.spread(0.4), 1.8 * Motes.chance(), Motes.spread(0.4)), new Vec3(0.0, 0.02, 0.0), 0.06, 16);
			}
		}
	}

	static void draw(PictureBrush brush, PastSelfEntity past, float partialTick) {
		if (!(past.owner() instanceof Player owner)) {
			return;
		}
		// It starts where they stood when they called it, and then goes every step after them.
		int behind = Math.min(PastSelfEntity.BEHIND_TICKS, Trails.length(owner) - 2);
		BodyCopy body = behind < 0 ? null : Trails.at(owner, behind + 1);
		BodyCopy next = behind < 0 ? null : Trails.at(owner, behind);
		if (body == null || next == null) {
			return;
		}
		float ticks = past.tickCount + partialTick;
		float gone = past.isEnding() ? (past.fadeTicks() + partialTick) / PastSelfEntity.FADE_TICKS : 0.0f;
		float share = PictureBrush.smooth(ticks / 8.0f) * (1.0f - PictureBrush.smooth(gone));
		Vec3 place = body.place().lerp(next.place(), partialTick);
		// Not while they stand in the same place, or the player would see nothing else.
		if (Bolts.isOwnView(owner)) {
			share *= Mth.clamp((float) (place.distanceTo(owner.getPosition(partialTick)) - 0.5) / 0.8f, 0.0f, 1.0f);
		}
		brush.solid();
		brush.flat(place.add(0.0, 0.06, 0.0), 0.8, -ticks * 3.0f, PictureBrush.HALO, PictureBrush.WHITE, share);
		TimeEffects.ghost(brush, body, next, partialTick, 0.8f * share);
	}
}
