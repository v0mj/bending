package com.elementalmod.client.bending;

import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.Steel;
import com.elementalmod.client.render.SteelBits;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.MagnetEntity;
import com.elementalmod.entity.SteelShotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Draws Magnet: iron filings hang in the air around its owner along the lines of the field, like on paper above a magnet.
 * Whatever it has caught circles among them, and flies off as a shot.
 */
public final class MagnetEffect {
	private static final int LINES = 12;
	private static final int FILINGS = 11;
	/** How far the field reaches at its waist, and in the owner's own view. */
	private static final double WIDE = 1.75;
	private static final double OWN_WIDE = 2.1;
	private static final float FORM_TICKS = 8.0f;

	private static final Map<MagnetEntity, Field> FIELDS = new HashMap<>();
	private static final Set<SteelShotEntity> SHOTS = new HashSet<>();

	private MagnetEffect() {
	}

	public static void reset() {
		FIELDS.clear();
		SHOTS.clear();
	}

	static boolean isAround(Player player) {
		return FIELDS.keySet().stream().anyMatch(magnet -> magnet.owner() == player && !magnet.isRemoved());
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof MagnetEntity magnet) {
				FIELDS.computeIfAbsent(magnet, Field::new).tick();
			} else if (entity instanceof SteelShotEntity shot && SHOTS.add(shot)) {
				SteelBits.sparks(shot.position(), 3, 0.12);
			}
		}
		for (SteelShotEntity shot : SHOTS) {
			if (shot.tickCount % 2 == 0) {
				SteelBits.spark(shot.position(), shot.getDeltaMovement().scale(0.25).add(SteelBits.spread(0.03)), 0.02f, 8);
			}
		}
	}

	public static void onRemoved(MagnetEntity magnet) {
		if (FIELDS.remove(magnet) == null || Minecraft.getInstance().level == null) {
			return;
		}
		// The filings lose their hold and drop.
		for (int i = 0; i < 46; i++) {
			Vec3 out = WaterBlobs.onBall(i, 46);
			SteelBits.piece(magnet.position().add(out.x * 1.4, 1.0 + out.y * 0.6, out.z * 1.4), out.scale(0.06), 0.035f, 0.17f, 0.0f, 14 + (int) (8 * SteelBits.chance()), 0.0f);
		}
	}

	public static void onRemoved(SteelShotEntity shot) {
		if (SHOTS.remove(shot) && Minecraft.getInstance().level != null) {
			SteelBits.sparks(shot.position(), 14, 0.26);
			SteelBits.splinters(shot.position(), 4, 0.05, 0.16, 0.14f, 0.2f);
		}
	}

	public static void render(WorldRenderContext context) {
		if (FIELDS.isEmpty() && SHOTS.isEmpty()) {
			return;
		}
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		Steel steel = Steel.in(buffers);
		FIELDS.values().forEach(field -> field.drawFilings(steel, partialTick));
		buffers.endBatch(Steel.RENDER_TYPE);
		for (Field field : FIELDS.values()) {
			field.drawCaught(buffers, partialTick);
		}
		for (SteelShotEntity shot : SHOTS) {
			Vec3 way = shot.getDeltaMovement();
			thing(buffers, shot.item(), shot.getPosition(partialTick), way.lengthSqr() < 1.0e-4 ? new Vec3(0.0, 1.0, 0.0) : way.normalize(), 1.0f, shot.getId());
		}
		buffers.endBatch();
	}

	/** Draws something of metal with its tip ahead. */
	private static void thing(MultiBufferSource.BufferSource buffers, ItemStack stack, Vec3 place, Vec3 way, float size, int seed) {
		Minecraft client = Minecraft.getInstance();
		PoseStack pose = new PoseStack();
		Steel steel = Steel.in(buffers).lit(place).heat(0.0f);
		steel.moveTo(pose, place);
		if (stack.is(Items.IRON_NUGGET)) {
			pose.mulPose(new Quaternionf().rotationTo(0.0f, 1.0f, 0.0f, (float) way.x, (float) way.y, (float) way.z));
			steel.splinter(pose, 0.62f * size, 0.17f * size);
			return;
		}
		// Weapons and arrows point to the upper right in their pictures.
		pose.mulPose(new Quaternionf().rotationTo(0.70711f, 0.70711f, 0.0f, (float) way.x, (float) way.y, (float) way.z));
		pose.scale(0.85f * size, 0.85f * size, 0.85f * size);
		client.getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, LevelRenderer.getLightColor(client.level, BlockPos.containing(place)), OverlayTexture.NO_OVERLAY,
				pose, buffers, client.level, seed);
	}

	private static final class Field {
		private final MagnetEntity magnet;
		private int catches;
		private boolean repelled;
		/** Trembles when something hits it. */
		private float struck;
		private float oldStruck;

		private Field(MagnetEntity magnet) {
			this.magnet = magnet;
		}

		private void tick() {
			oldStruck = struck;
			struck *= 0.82f;
			if (magnet.catches() != catches) {
				catches = magnet.catches();
				struck = 1.0f;
				LivingEntity owner = magnet.owner();
				if (owner != null) {
					SteelBits.sparks(owner.position().add(0.0, 1.2, 0.0).add(owner.getLookAngle().multiply(1.1, 0.4, 1.1)), 20, 0.3);
				}
			}
			if (magnet.isRepelling() && !repelled) {
				repelled = true;
				struck = 1.6f;
				SteelBits.ring(magnet.position().add(0.0, 0.9, 0.0), 0.8, 6.0, 9, 0.22);
				SteelBits.sparks(magnet.position().add(0.0, 1.0, 0.0), 40, 0.55);
			}
		}

		private void drawFilings(Steel steel, float partialTick) {
			LivingEntity owner = magnet.owner();
			if (owner == null) {
				return;
			}
			float ticks = magnet.tickCount + partialTick;
			boolean ownView = Bolts.isOwnView(owner);
			float formed = BendingClip.smooth(ticks / FORM_TICKS);
			float shaken = Mth.lerp(partialTick, oldStruck, struck);
			// Its lines jump outward when something hits it.
			double wide = (ownView ? OWN_WIDE : WIDE) * (0.25 + 0.75 * formed) * (1.0 + 0.32 * shaken);
			Vec3 middle = owner.getPosition(partialTick).add(0.0, ownView ? 0.7 : 1.0, 0.0);
			steel.lit(middle).heat(0.0f);
			for (int line = 0; line < LINES; line++) {
				double around = Mth.TWO_PI * line / LINES + 0.035 * ticks;
				Vec3 out = new Vec3(Math.cos(around), 0.0, Math.sin(around));
				double far = wide * (0.86 + 0.28 * WaterBlobs.random(line, 1));
				for (int i = 0; i < FILINGS; i++) {
					int seed = line * 31 + i;
					// They creep along the line and tremble.
					double along = 0.26 + (i + 0.6 * WaterBlobs.random(seed, 2) + 0.02 * ticks) % FILINGS / FILINGS * (Math.PI - 0.52);
					Vec3 place = field(middle, out, far, along);
					Vec3 way = field(middle, out, far, along + 0.02).subtract(place).normalize();
					Vec3 shiver = Bolts.jitter(seed * 7 + (int) ticks, 0.012 + 0.07 * shaken);
					double half = (0.075 + 0.05 * WaterBlobs.random(seed, 3)) * formed * (1.0 + 0.6 * shaken);
					Vec3 tip = way.add(shiver.scale(2.0)).scale(half);
					steel.streak(place.add(shiver).subtract(tip), place.add(shiver).add(tip), 0.017);
				}
			}
		}

		/** A place on a line of the field of a magnet that stands upright. */
		private static Vec3 field(Vec3 middle, Vec3 out, double far, double along) {
			double sine = Math.sin(along);
			double away = far * sine * sine;
			return middle.add(out.scale(away * sine)).add(0.0, away * Math.cos(along) * 1.25, 0.0);
		}

		private void drawCaught(MultiBufferSource.BufferSource buffers, float partialTick) {
			LivingEntity owner = magnet.owner();
			if (owner == null) {
				return;
			}
			float ticks = magnet.tickCount + partialTick;
			boolean ownView = Bolts.isOwnView(owner);
			Vec3 feet = owner.getPosition(partialTick);
			for (int i = 0; i < MagnetEntity.PLACES; i++) {
				ItemStack stack = magnet.caught(i);
				if (stack.isEmpty()) {
					continue;
				}
				Vec3 orbit = MagnetEntity.orbit(i, ticks);
				Vec3 way = MagnetEntity.orbit(i, ticks + 0.5f).subtract(orbit).normalize();
				// Not right before the eyes of the owner.
				Vec3 place = feet.add(ownView ? new Vec3(orbit.x * 1.25, orbit.y - 0.3, orbit.z * 1.25) : orbit);
				thing(buffers, stack, place, way, BendingClip.smooth(ticks / FORM_TICKS), i);
			}
		}
	}
}
