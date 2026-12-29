package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.TransfusionEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws Transfusion: blood that is torn out of a chest, swings over in a wide bow and winds around the bender. */
public final class TransfusionEffect {
	private static final int PUFFS = 130;
	private static final float DRAIN_TICKS = 9.0f;
	/** The last share of the way goes around the body of the owner. */
	private static final float COILED = 0.36f;
	private static final float TURNS = 1.4f;

	private static final Map<TransfusionEntity, Flow> FLOWS = new HashMap<>();

	private TransfusionEffect() {
	}

	public static void reset() {
		FLOWS.clear();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof TransfusionEntity stream && stream.target() != null && stream.owner() != null) {
				Flow flow = FLOWS.computeIfAbsent(stream, Flow::new);
				if (stream.tickCount == TransfusionEntity.START_TICK) {
					WaterDrops.burstBlood(chest(flow.target, 1.0f), 22, 0.16, 0.15f);
				} else if (stream.tickCount > TransfusionEntity.START_TICK) {
					Vec3 chest = chest(flow.target, 1.0f);
					WaterDrops.bleed(chest.add((Math.random() - 0.5) * 0.5, -0.2, (Math.random() - 0.5) * 0.5), Vec3.ZERO);
				}
			}
		}
		FLOWS.values().removeIf(flow -> !flow.tick());
	}

	public static void render(WorldRenderContext context) {
		if (FLOWS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		FLOWS.values().forEach(flow -> flow.draw(buffers, context.camera(), partialTick));
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	private static Vec3 chest(LivingEntity target, float partialTick) {
		return target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.62, 0.0);
	}

	private static final class Flow {
		private final TransfusionEntity stream;
		private final LivingEntity owner;
		private final LivingEntity target;
		/** The last blood of somebody still flies over when they are gone. */
		private Vec3 source;
		private int age;
		private int drained;

		private Flow(TransfusionEntity stream) {
			this.stream = stream;
			this.owner = stream.owner();
			this.target = stream.target();
			this.source = chest(target, 1.0f);
		}

		private boolean tick() {
			age++;
			if (stream.isRemoved()) {
				drained++;
			} else {
				source = chest(target, 1.0f);
			}
			return drained <= DRAIN_TICKS && !owner.isRemoved();
		}

		private void draw(MultiBufferSource buffers, Camera camera, float partialTick) {
			float ticks = age + partialTick;
			float head = BendingClip.smooth((ticks - TransfusionEntity.START_TICK) / (TransfusionEntity.ARRIVE_TICK - TransfusionEntity.START_TICK + 3.0f));
			float tail = drained == 0 ? 0.0f : BendingClip.smooth((drained + partialTick) / DRAIN_TICKS);
			boolean ownEyes = owner == Minecraft.getInstance().player && !camera.isDetached();
			Vec3 from = target.isRemoved() || stream.isRemoved() ? source : chest(target, partialTick);
			Vec3 body = owner.getPosition(partialTick).add(0.0, 1.05, 0.0);
			Vec3 to = ownEyes ? PuppetEffect.hands(owner, camera, partialTick) : body;
			Vec3 way = to.subtract(from);
			int seed = stream.getId() * 191;
			// Those on the right swing out to the right, those on the left to the left.
			Vec3 look = owner.getViewVector(partialTick);
			Vec3 right = new Vec3(-look.z, 0.0, look.x).normalize();
			double beside = -way.normalize().dot(right);
			Vec3 bow = right.scale((Math.abs(beside) > 0.12 ? Math.signum(beside) : stream.getId() % 2 == 0 ? 0.5 : -0.5) * 0.3 * way.length()).add(0.0, 0.2 * way.length(), 0.0);
			WaterBlobs blood = WaterBlobs.blood(buffers, from);
			float straight = ownEyes ? 1.0f : 1.0f - COILED;
			double startAngle = Math.atan2(-way.z, -way.x);
			for (int i = 0; i < PUFFS; i++) {
				// The puffs keep their number while they travel.
				float slot = (i + ticks * 2.1f) % PUFFS;
				float share = slot / PUFFS;
				if (share > head || share < tail) {
					continue;
				}
				float angle = Mth.TWO_PI * WaterBlobs.random(seed + i, 3) + ticks * 0.3f;
				float thick = Mth.lerp(share, 0.2f, ownEyes ? 0.07f : 0.1f);
				double loose = thick * 0.9 * WaterBlobs.random(seed + i, 4);
				Vec3 place;
				if (share < straight) {
					float along = share / straight;
					Vec3 end = ownEyes ? to : body.add(0.62 * Math.cos(startAngle), -0.35, 0.62 * Math.sin(startAngle));
					double middle = Mth.sin(along * Mth.PI);
					place = from.lerp(end, along).add(bow.scale(middle)).add(0.0, 0.14 * middle * Mth.sin(along * 9.0f - ticks * 0.5f), 0.0);
				} else {
					float coil = (share - straight) / COILED;
					double turn = startAngle + coil * TURNS * Mth.TWO_PI;
					double around = Mth.lerp(coil, 0.62, 0.3);
					place = body.add(around * Math.cos(turn), -0.35 + 0.75 * coil, around * Math.sin(turn));
					thick *= 1.0f - 0.55f * coil;
				}
				place = place.add(loose * Mth.cos(angle), loose * Mth.sin(angle), loose * Mth.sin(angle + 1.0f));
				blood.blob(place, thick * (0.5f + 0.5f * WaterBlobs.random(seed + i, 5)), seed + i);
			}
		}
	}
}
