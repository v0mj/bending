package com.elementalmod.client.bending;

import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.entity.PuppetEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Draws the blood of Puppet: thin threads that wind tight around the whole body, loose ends that strain toward
 * whoever leads them and run out in the air, and single drops that drift over to their hands. There is
 * no string all the way, because the pull itself cannot be seen. SeizedBodies says where the threads lie.
 */
public final class PuppetEffect {
	private static final int END_PUFFS = 24;
	private static final int DRIFTING_DROPS = 22;
	private static final float WIND_TICKS = 9.0f;

	private static final Set<PuppetEntity> PUPPETS = new HashSet<>();

	private PuppetEffect() {
	}

	public static void reset() {
		PUPPETS.clear();
	}

	public static boolean isLeading(Player player) {
		return PUPPETS.stream().anyMatch(puppet -> puppet.owner() == player);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof PuppetEntity puppet) || puppet.target() == null) {
				continue;
			}
			PUPPETS.add(puppet);
			LivingEntity target = puppet.target();
			if (puppet.tickCount < WIND_TICKS) {
				for (int i = 0; i < 5; i++) {
					WaterDrops.bleed(target.position().add(random(target.getBbWidth()), target.getBbHeight() * client.level.random.nextDouble(), random(target.getBbWidth())),
							new Vec3(random(0.1), 0.2, random(0.1)));
				}
			}
			List<Vec3> threads = SeizedBodies.threads(target);
			if (!threads.isEmpty() && puppet.tickCount % 3 == 0) {
				WaterDrops.bleed(target.position().add(threads.get(client.level.random.nextInt(threads.size()))), Vec3.ZERO);
			}
		}
	}

	private static double random(double width) {
		return (Math.random() - 0.5) * width;
	}

	/** The threads burst off the body. */
	public static void onRemoved(PuppetEntity puppet) {
		LivingEntity target = puppet.target();
		if (!PUPPETS.remove(puppet) || target == null || Minecraft.getInstance().level == null) {
			return;
		}
		Vec3 middle = new Vec3(0.0, target.getBbHeight() * 0.55, 0.0);
		WaterDrops.burstBlood(target.position().add(middle), 34, 0.2, 0.17f);
		List<Vec3> threads = SeizedBodies.threads(target);
		for (int i = 0; i < threads.size(); i += 6) {
			Vec3 place = threads.get(i);
			WaterDrops.bleed(target.position().add(place), place.subtract(middle).scale(0.22).add(0.0, 0.08, 0.0));
		}
	}

	public static void render(WorldRenderContext context) {
		if (PUPPETS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		for (PuppetEntity puppet : PUPPETS) {
			if (puppet.target() != null && puppet.owner() != null) {
				draw(buffers, context.camera(), puppet, puppet.target(), puppet.owner(), partialTick);
			}
		}
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	private static void draw(MultiBufferSource buffers, Camera camera, PuppetEntity puppet, LivingEntity target, LivingEntity owner, float partialTick) {
		float ticks = puppet.tickCount + partialTick;
		int seed = puppet.getId() * 173;
		Vec3 feet = target.getPosition(partialTick);
		WaterBlobs blood = WaterBlobs.blood(buffers, feet.add(0.0, target.getBbHeight(), 0.0));
		List<Vec3> threads = SeizedBodies.threads(target);
		// They wind on from the head to the feet, and then swell a little with every pulse.
		int wound = (int) (threads.size() * BendingClip.smooth(ticks / WIND_TICKS));
		for (int i = 0; i < wound; i++) {
			float pulse = Mth.sin(i * 0.16f - ticks * 0.5f);
			blood.dark(feet.add(threads.get(i)), 0.02f + 0.016f * Math.max(0.0f, pulse), seed + i);
		}
		Vec3 hands = hands(owner, camera, partialTick);
		float strain = BendingClip.smooth((ticks - 3.0f) / 6.0f);
		List<Vec3> ends = SeizedBodies.ends(target);
		for (int i = 0; i < ends.size(); i++) {
			Vec3 from = feet.add(ends.get(i));
			Vec3 way = hands.subtract(from).normalize().add(0.0, 0.3, 0.0).normalize();
			end(blood, from, way, (1.1 + 0.9 * WaterBlobs.random(seed + i, 5)) * strain, 0.032f, ticks + 9.0f * i, seed + 1000 + 100 * i);
		}
		// No string at the hands: only drops that rise off the puppet and drift over.
		Vec3 over = feet.add(0.0, target.getBbHeight() * 0.6, 0.0).subtract(hands);
		Vec3 side = over.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
		for (int i = 0; i < DRIFTING_DROPS; i++) {
			float share = (i / (float) DRIFTING_DROPS + ticks * 0.014f) % 1.0f;
			float angle = i * 2.4f + ticks * 0.08f;
			double wide = 0.35 * Mth.sin(share * Mth.PI);
			Vec3 place = hands.add(over.scale(1.0 - share)).add(side.scale(wide * Mth.cos(angle))).add(0.0, wide * Mth.sin(angle), 0.0);
			blood.blob(place, 0.05f * Mth.sin(share * Mth.PI) * strain, seed + 4000 + i);
		}
	}

	/** A thread that strains away from somewhere and gets thinner until it is gone. */
	private static void end(WaterBlobs blood, Vec3 from, Vec3 way, double length, float radius, float ticks, int seed) {
		Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
		for (int i = 0; i < END_PUFFS; i++) {
			float share = i / (END_PUFFS - 1.0f);
			double shake = 0.07 * share * Mth.sin(share * 7.0f - ticks * 0.55f);
			blood.blob(from.add(way.scale(length * share)).add(side.scale(shake)).add(0.0, 0.6 * shake, 0.0), radius * (1.0f - 0.85f * share), seed + i);
		}
	}

	/** Between both hands of a blood bender, as others see them or in their own view. */
	static Vec3 hands(LivingEntity owner, Camera camera, float partialTick) {
		if (owner == Minecraft.getInstance().player && !camera.isDetached()) {
			return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(1.0)).add(new Vec3(camera.getUpVector()).scale(-0.42));
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot));
		return owner.getPosition(partialTick).add(ahead.scale(0.7)).add(0.0, 1.35, 0.0);
	}
}
