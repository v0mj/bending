package com.elementalmod.client.bending;

import com.elementalmod.client.render.FirePuffs;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.HotPotatoEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Draws Hot Potato: a coal with a dark crust whose glow beats faster and faster until it bursts. */
public final class HotPotatoEffect {
	private static final int CRUST = 26;
	private static final float RADIUS = 0.17f;
	private static final float RADIUS_BURNT = 0.34f;

	private static final Set<HotPotatoEntity> COALS = new HashSet<>();

	private HotPotatoEffect() {
	}

	public static void reset() {
		COALS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof HotPotatoEntity coal)) {
				continue;
			}
			COALS.add(coal);
			Vec3 place = coal.place(1.0f);
			boolean flies = coal.leapt(1.0f) < 1.0f;
			for (int i = 0; i < (flies ? 5 : 1); i++) {
				Vec3 at = flies ? coal.place(Flames.chance()) : place;
				Flames.flame(at.add(Flames.spread3(0.14)), new Vec3(Flames.spread(0.03), 0.03, Flames.spread(0.03)), 0.12f + 0.1f * Flames.chance(), 7 + (int) (6 * Flames.chance()), coal.isBlue());
			}
			if (Flames.chance() < 0.25f + 0.6f * coal.burnt(1.0f)) {
				Flames.spark(place, new Vec3(Flames.spread(0.2), 0.08 + 0.12 * Flames.chance(), Flames.spread(0.2)), coal.isBlue());
			}
			if (coal.leapt(0.0f) < 1.0f && coal.leapt(1.0f) >= 1.0f) {
				Flames.burst(client.level, place, 14, 0.9f, coal.isBlue());
			}
		}
	}

	public static void onRemoved(HotPotatoEntity coal) {
		ClientLevel level = Minecraft.getInstance().level;
		if (!COALS.remove(coal) || level == null) {
			return;
		}
		Vec3 place = coal.place(1.0f);
		if (coal.burnt(1.0f) < 0.9f && coal.carrier() != null && coal.carrier().isAlive()) {
			// Its owner is gone, so it only burns out.
			Flames.burst(level, place, 12, 0.7f, coal.isBlue());
			return;
		}
		float radius = (float) HotPotatoEntity.RADIUS;
		Flames.burst(level, place, 110, radius, coal.isBlue());
		Flames.ring(place, new Vec3(0.0, 1.0, 0.0), radius * 1.2f, 34, coal.isBlue());
		Flames.ring(place, new Vec3(Flames.spread(1.0), 0.3, Flames.spread(1.0)).normalize(), radius * 0.9f, 22, coal.isBlue());
		for (int i = 0; i < 14; i++) {
			level.addParticle(ParticleTypes.LAVA, place.x, place.y, place.z, 0.0, 0.0, 0.0);
		}
	}

	public static void render(WorldRenderContext context) {
		if (COALS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FirePuffs fire = FirePuffs.in(buffers);
		for (HotPotatoEntity coal : COALS) {
			float burnt = coal.burnt(partialTick);
			float ticks = coal.tickCount + partialTick;
			// The time runs faster the more of it is over, so the beat does too.
			float beat = 0.5f + 0.5f * Mth.sin(ticks * 0.25f + 0.0042f * ticks * ticks);
			float radius = Mth.lerp(burnt, RADIUS, RADIUS_BURNT) * (1.0f + 0.22f * beat * (0.4f + burnt));
			Vec3 place = coal.place(partialTick);
			fire.blue(coal.isBlue()).alpha(0.32f);
			fire.puff(place, radius * (2.1f + 0.5f * beat), 0.5f + 0.2f * beat, coal.getId());
			fire.alpha(1.0f);
			for (int i = 0; i < CRUST; i++) {
				Vec3 out = WaterBlobs.onBall(i, CRUST).yRot(ticks * 0.16f).xRot(ticks * 0.09f);
				// Plates of crust, with the glow in the cracks between them.
				boolean plate = i % 3 != 0;
				float heat = plate ? 0.14f + 0.56f * burnt * beat * beat : 0.7f + 0.27f * beat;
				fire.puff(place.add(out.scale(radius * (plate ? 0.82 : 0.68))), radius * (plate ? 0.42f : 0.5f), heat, coal.getId() * 31 + i);
			}
			for (int i = 0; i < 5; i++) {
				float share = Mth.frac(ticks * 0.09f + i * 0.2f);
				fire.tongue(place.add(0.12 * Math.sin(i * 2.4 + ticks * 0.2) * share, radius * (0.6 + 2.6 * share), 0.12 * Math.cos(i * 2.4 + ticks * 0.2) * share),
						radius * 0.85f * (1.0f - share), 0.9f - 0.6f * share, coal.getId() * 17 + i);
			}
		}
		buffers.endBatch(FirePuffs.RENDER_TYPE);
	}
}
