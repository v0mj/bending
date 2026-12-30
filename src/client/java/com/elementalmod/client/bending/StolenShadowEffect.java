package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.entity.StolenShadowEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws a Stolen Shadow: it peels off the ground, gets up, and looks just like whoever it belonged to. */
final class StolenShadowEffect {
	private static final float SWING_TICKS = 7.0f;
	/** The last that was seen of the victims. Their shadows stay when they are gone. */
	private static final Map<StolenShadowEntity, Seen> SEEN = new HashMap<>();

	private StolenShadowEffect() {
	}

	static void reset() {
		SEEN.clear();
	}

	private record Seen(BodyCopy body, double eyes, double ahead) {
	}

	static void tick(StolenShadowEntity shadow) {
		SEEN.keySet().removeIf(Entity::isRemoved);
		if (Motes.chance() < 0.7f) {
			Motes.SHADE.add(shadow.position().add(Motes.spread(0.4), 0.2 + 1.2 * Motes.chance(), Motes.spread(0.4)), new Vec3(0.0, 0.03, 0.0), 0.18, 14);
		}
	}

	static void draw(PictureBrush brush, StolenShadowEntity shadow, float partialTick) {
		LivingEntity victim = shadow.victim();
		if (victim != null && !victim.isRemoved() && victim.isAlive()) {
			float swing = Math.min(1.0f, (shadow.sinceBlow() + partialTick) / SWING_TICKS);
			float before = victim.oAttackAnim;
			float now = victim.attackAnim;
			// Its own blows, and not those of its owner.
			victim.oAttackAnim = swing % 1.0f;
			victim.attackAnim = swing % 1.0f;
			BodyCopy body = BodyCopy.of(victim, partialTick);
			victim.oAttackAnim = before;
			victim.attackAnim = now;
			if (body != null) {
				boolean upright = victim.getBbHeight() > 1.3f * victim.getBbWidth();
				SEEN.put(shadow, new Seen(body, victim.getEyeHeight(), upright ? 0.27 : 0.5 * victim.getBbWidth() + 0.45));
			}
		}
		Seen seen = SEEN.get(shadow);
		if (seen == null) {
			return;
		}
		float ticks = shadow.tickCount + partialTick;
		float gone = shadow.fadeTicks() == 0 ? 0.0f : Mth.clamp((shadow.fadeTicks() + partialTick) / StolenShadowEntity.FADE_TICKS, 0.0f, 1.0f);
		double up = PictureBrush.pop((ticks - 2.0f) / (StolenShadowEntity.RISE_TICKS - 2.0f)) * (1.0 - PictureBrush.smooth(gone));
		Vec3 place = shadow.getPosition(partialTick);
		float facing = shadow.facing();
		Vec3 ahead = Vec3.directionFromRotation(0.0f, facing);
		float lunge = shadow.sinceBlow() + partialTick < SWING_TICKS ? Mth.sin((shadow.sinceBlow() + partialTick) / SWING_TICKS * Mth.PI) : 0.0f;
		Vec3 at = place.add(ahead.scale(0.35 * lunge)).add(0.0, 0.03 + 0.05 * (1.0 + Math.sin(ticks * 0.3)) * up, 0.0);
		ShadowEffects.pool(brush, place, 0.85 + 0.4 * seen.ahead, ticks * 2.0f, 1.0f - gone);
		ShadowEffects.silhouette(brush, seen.body, new BodyCopy.Look(at, facing - seen.body.turn(), 1.03, Math.max(0.03, up), 0.0), 0.96f, 0.9f);
		if (up > 0.6) {
			ShadowEffects.eyes(brush, at.add(ahead.scale(seen.ahead * 1.05)).add(0.0, seen.eyes * up, 0.0), facing, 0.12, 0.1, (float) Math.min(1.0, (up - 0.6) * 4.0));
		}
	}
}
