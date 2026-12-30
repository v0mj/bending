package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.FadeEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws who has faded: a dark, see-through shape that leaves others of itself behind. */
final class FadeEffect {
	private static final int[] BEHIND = {9, 6, 3};

	private FadeEffect() {
	}

	static void tick(FadeEntity fade) {
		if (fade.owner() instanceof Player owner) {
			Trails.want(owner);
			if (!Bolts.isOwnView(owner)) {
				for (int i = 0; i < 2; i++) {
					Motes.SHADE.add(owner.position().add(Motes.spread(0.3), 0.2 + 1.5 * Motes.chance(), Motes.spread(0.3)), new Vec3(Motes.spread(0.02), 0.04, Motes.spread(0.02)), 0.2, 16);
				}
			}
		}
	}

	static void draw(PictureBrush brush, FadeEntity fade, float partialTick) {
		if (!(fade.owner() instanceof Player owner) || Bolts.isOwnView(owner)) {
			return;
		}
		float there = Math.min(1.0f, (fade.tickCount + partialTick) / 5.0f);
		for (int ago : BEHIND) {
			BodyCopy before = Trails.at(owner, ago);
			if (before != null && before.place().distanceTo(owner.position()) > 0.35) {
				ShadowEffects.silhouette(brush, before, BodyCopy.Look.at(before.place()), 0.07f * (12 - ago) * 0.7f, 0.05f * (12 - ago) * 0.5f);
			}
		}
		BodyCopy now = BodyCopy.of(owner, partialTick);
		if (now != null) {
			float waver = 0.06f * Mth.sin((fade.tickCount + partialTick) * 0.7f);
			ShadowEffects.silhouette(brush, now, BodyCopy.Look.at(now.place()), 1.0f - 0.4f * there + waver, 0.9f);
		}
	}
}
