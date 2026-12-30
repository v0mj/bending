package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.FastForwardEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws Fast Forward: the player leaves golden shapes behind that catch up with them. */
public final class FastForwardEffect {
	private static final int[] BEHIND = {10, 7, 5, 3};

	private FastForwardEffect() {
	}

	static void tick(FastForwardEntity hurry) {
		if (hurry.owner() instanceof Player owner) {
			Trails.want(owner);
			Vec3 motion = owner.position().subtract(new Vec3(owner.xOld, owner.yOld, owner.zOld));
			Motes.GOLD.add(owner.position().add(Motes.spread(0.45), 0.1 + 1.7 * Motes.chance(), Motes.spread(0.45)), motion.scale(-0.12), 0.06, 14);
		}
	}

	public static float fieldOfView(Entity entity) {
		return TimeEffects.all(FastForwardEntity.class).stream().anyMatch(hurry -> hurry.owner() == entity) ? 1.06f : 1.0f;
	}

	static void draw(PictureBrush brush, FastForwardEntity hurry, float partialTick) {
		if (!(hurry.owner() instanceof Player owner)) {
			return;
		}
		boolean ownView = Bolts.isOwnView(owner);
		Vec3 now = owner.getPosition(partialTick);
		for (int i = 0; i < BEHIND.length && !ownView; i++) {
			BodyCopy body = Trails.at(owner, BEHIND[i] + 1);
			BodyCopy next = Trails.at(owner, BEHIND[i]);
			if (body != null && next != null && body.place().distanceTo(now) > 0.3) {
				TimeEffects.ghost(brush, body, next, partialTick, 0.16f + 0.13f * i);
			}
		}
		float ticks = hurry.tickCount + partialTick;
		double size = 0.85 * PictureBrush.pop(ticks / 6.0f);
		// Two rings that race around the feet, one against the other.
		brush.solid();
		brush.flat(now.add(0.0, 0.07, 0.0), size, ticks * 34.0f, PictureBrush.HALO, PictureBrush.WHITE, 0.95f);
		brush.flat(now.add(0.0, 0.1, 0.0), size * 0.62, -ticks * 51.0f, PictureBrush.COG, PictureBrush.WHITE, 0.8f);
		brush.glow();
		brush.flat(now.add(0.0, 0.05, 0.0), size * 1.7, 0.0f, PictureBrush.LIGHT, TimeEffects.GOLD, 0.6f);
	}
}
