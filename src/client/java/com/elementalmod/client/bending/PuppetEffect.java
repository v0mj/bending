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

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the strings of Puppet: from a cross of blood that floats above somebody down to their wrists, knees and
 * head, and one long string from the cross to the hands of whoever leads them.
 */
public final class PuppetEffect {
	private static final double CROSS_HEIGHT = 2.1;
	private static final float BAR = 0.62f;
	private static final int BAR_PUFFS = 9;
	private static final int STRINGS = 5;
	private static final double PUFFS_PER_BLOCK = 14.0;
	private static final float RISE_TICKS = 7.0f;

	private static final Map<PuppetEntity, Cross> CROSSES = new HashMap<>();

	private PuppetEffect() {
	}

	public static void reset() {
		CROSSES.clear();
	}

	public static boolean isLeading(Player player) {
		return CROSSES.keySet().stream().anyMatch(puppet -> puppet.owner() == player);
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof PuppetEntity puppet) || puppet.target() == null) {
				continue;
			}
			LivingEntity target = puppet.target();
			Vec3 above = target.position().add(0.0, target.getBbHeight() + CROSS_HEIGHT, 0.0);
			Cross cross = CROSSES.computeIfAbsent(puppet, one -> new Cross(above));
			cross.before = cross.place;
			// It hurries ahead of the body and drags it along.
			cross.place = cross.place.add(above.add(target.getDeltaMovement().multiply(3.0, 0.0, 3.0)).subtract(cross.place).scale(0.45));
			if (puppet.tickCount < RISE_TICKS) {
				for (int i = 0; i < 4; i++) {
					WaterDrops.bleed(target.position().add(random(target.getBbWidth()), target.getBbHeight() * client.level.random.nextDouble(), random(target.getBbWidth())),
							new Vec3(random(0.1), 0.16, random(0.1)));
				}
			}
			if (puppet.tickCount % 2 == 0) {
				int string = client.level.random.nextInt(STRINGS);
				Vec3 end = end(target, string, 1.0f);
				WaterDrops.bleed(end.lerp(cross.place, client.level.random.nextDouble() * 0.7), Vec3.ZERO);
			}
		}
	}

	private static double random(double width) {
		return (Math.random() - 0.5) * width;
	}

	/** The strings snap. */
	public static void onRemoved(PuppetEntity puppet) {
		Cross cross = CROSSES.remove(puppet);
		LivingEntity target = puppet.target();
		if (cross == null || target == null || Minecraft.getInstance().level == null) {
			return;
		}
		WaterDrops.burstBlood(target.position().add(0.0, target.getBbHeight() * 0.55, 0.0), 34, 0.2, 0.17f);
		WaterDrops.burstBlood(cross.place, 14, 0.1, 0.12f);
		for (int string = 0; string < STRINGS; string++) {
			for (int i = 0; i < 7; i++) {
				WaterDrops.bleed(end(target, string, 1.0f).lerp(cross.place, i / 7.0), new Vec3(random(0.12), 0.05, random(0.12)));
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (CROSSES.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		CROSSES.forEach((puppet, cross) -> {
			if (puppet.target() != null) {
				draw(buffers, context.camera(), puppet, cross, puppet.target(), partialTick);
			}
		});
		buffers.endBatch(WaterBlobs.RENDER_TYPE);
	}

	private static void draw(MultiBufferSource buffers, Camera camera, PuppetEntity puppet, Cross cross, LivingEntity target, float partialTick) {
		float ticks = puppet.tickCount + partialTick;
		float risen = BendingClip.smooth(ticks / RISE_TICKS);
		int seed = puppet.getId() * 173;
		Vec3 place = cross.before.lerp(cross.place, partialTick);
		WaterBlobs blood = WaterBlobs.blood(buffers, target.getPosition(partialTick).add(0.0, target.getBbHeight(), 0.0));
		Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, target.yBodyRotO, target.yBodyRot));
		Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
		// The cross tips like the hand of a puppeteer.
		Vec3 longBar = right.add(0.0, 0.35 * SeizedBodies.jerk(target.getId(), ticks, 1), 0.0);
		Vec3 shortBar = ahead.add(0.0, 0.3 * SeizedBodies.jerk(target.getId(), ticks, 2), 0.0);
		for (int i = 0; i < BAR_PUFFS; i++) {
			float along = 2.0f * i / (BAR_PUFFS - 1.0f) - 1.0f;
			float thick = (0.13f - 0.03f * Math.abs(along)) * risen;
			blood.blob(place.add(longBar.scale(BAR * along)), thick, seed + i);
			blood.blob(place.add(shortBar.scale(0.75 * BAR * along)), thick, seed + 20 + i);
		}
		for (int string = 0; string < STRINGS; string++) {
			Vec3 low = end(target, string, partialTick);
			Vec3 high = switch (string) {
				case 0 -> place.add(longBar.scale(BAR));
				case 1 -> place.subtract(longBar.scale(BAR));
				case 2 -> place.add(shortBar.scale(0.75 * BAR));
				case 3 -> place.add(longBar.scale(0.3 * BAR)).subtract(shortBar.scale(0.75 * BAR));
				default -> place.subtract(longBar.scale(0.3 * BAR)).subtract(shortBar.scale(0.75 * BAR));
			};
			strand(blood, low, high, 0.0, risen, 0.045f, ticks, seed + 100 * string + 50);
			// A cuff of blood where it holds.
			for (int i = 0; i < 6; i++) {
				float angle = i * Mth.TWO_PI / 6.0f + ticks * 0.15f;
				blood.blob(low.add(0.14 * Mth.cos(angle), 0.02 * Mth.sin(angle * 2.0f), 0.14 * Mth.sin(angle)), 0.065f * risen, seed + 100 * string + 90 + i);
			}
		}
		LivingEntity owner = puppet.owner();
		if (owner != null) {
			Vec3 hands = hands(owner, camera, partialTick);
			strand(blood, hands, place, 0.13 * hands.distanceTo(place), BendingClip.smooth(ticks / 4.0f), 0.05f, ticks, seed + 900);
		}
	}

	/** A thin string with thicker beads that run along it. */
	private static void strand(WaterBlobs blood, Vec3 from, Vec3 to, double bow, float grown, float radius, float ticks, int seed) {
		int puffs = Mth.clamp((int) (from.distanceTo(to) * PUFFS_PER_BLOCK), 8, 220);
		for (int i = 0; i <= puffs * grown; i++) {
			float share = i / (float) puffs;
			float bead = Math.max(0.0f, Mth.sin(share * puffs * 0.45f - ticks * 0.7f));
			double shake = 0.025 * Mth.sin(share * 17.0f + ticks * 1.7f);
			blood.blob(from.lerp(to, share).add(shake, bow * Mth.sin(share * Mth.PI), -shake), radius * (1.0f + 0.9f * bead * bead * bead), seed + i);
		}
	}

	/** Where a string holds the body: the right and left wrist, the head, the right and left knee. */
	private static Vec3 end(LivingEntity target, int string, float partialTick) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, target.yBodyRotO, target.yBodyRot));
		Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
		double tall = target.getBbHeight();
		double wide = target.getBbWidth();
		boolean stands = SeizedBodies.isTall(target);
		Vec3 feet = target.getPosition(partialTick);
		return switch (string) {
			case 0 -> feet.add(right.scale(stands ? 1.12 * wide : 0.4 * wide)).add(ahead.scale(stands ? 0.0 : 0.6 * wide)).add(0.0, 0.8 * tall, 0.0);
			case 1 -> feet.add(right.scale(stands ? -1.12 * wide : -0.4 * wide)).add(ahead.scale(stands ? 0.0 : 0.6 * wide)).add(0.0, 0.8 * tall, 0.0);
			case 2 -> feet.add(ahead.scale(stands ? 0.0 : 0.8 * wide)).add(0.0, 1.02 * tall, 0.0);
			case 3 -> feet.add(right.scale(0.22 * wide)).add(ahead.scale(stands ? 0.25 * wide : -0.5 * wide)).add(0.0, 0.22 * tall, 0.0);
			default -> feet.add(right.scale(-0.22 * wide)).add(ahead.scale(stands ? 0.25 * wide : -0.5 * wide)).add(0.0, 0.22 * tall, 0.0);
		};
	}

	/** Between both hands of a blood bender, as others see them or in their own view. */
	static Vec3 hands(LivingEntity owner, Camera camera, float partialTick) {
		if (owner == Minecraft.getInstance().player && !camera.isDetached()) {
			return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(1.0)).add(new Vec3(camera.getUpVector()).scale(-0.42));
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0f, Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot));
		return owner.getPosition(partialTick).add(ahead.scale(0.7)).add(0.0, 1.35, 0.0);
	}

	private static final class Cross {
		private Vec3 place;
		private Vec3 before;

		private Cross(Vec3 place) {
			this.place = place;
			this.before = place;
		}
	}
}
