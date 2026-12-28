package com.elementalmod.client.bending;

import com.elementalmod.bending.Ground;
import com.elementalmod.client.render.BendableLimb;
import com.elementalmod.client.render.EarthBlocks;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.StoneArmorEntity;
import com.elementalmod.entity.StoneShardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws Stone Armor on the body of its owner. Every rock belongs to a part of the model and follows it, bent
 * elbows and knees included.
 */
public final class StoneArmorEffect {
	private static final int CHEST = 0;
	private static final int BACK = 1;
	private static final int FOREARM = 6;
	/** Ticks a rock needs from the ground to the body. */
	private static final float FLIGHT_TICKS = 6.0f;

	/** What was left of each armor in the tick before. */
	private static final Map<StoneArmorEntity, Integer> ARMORS = new HashMap<>();

	private StoneArmorEffect() {
	}

	public static void reset() {
		ARMORS.clear();
	}

	@Nullable
	private static StoneArmorEntity of(Player player) {
		for (StoneArmorEntity armor : ARMORS.keySet()) {
			if (armor.owner() == player && !armor.isRemoved()) {
				return armor;
			}
		}
		return null;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof StoneArmorEntity armor) || armor.owner() == null) {
				continue;
			}
			Integer before = ARMORS.put(armor, armor.left());
			if (before == null) {
				Rubble.crater(armor.ground(), armor.position(), 1.0, 0.42f, 26);
				Rubble.burst(client.level, armor.ground(), armor.position(), 12, 0.9, 0.3, 0.24f);
				continue;
			}
			for (int piece = 0; piece < StoneArmorEntity.PIECES; piece++) {
				if ((before >> piece & 1) != 0 && !armor.has(piece)) {
					Rubble.burst(client.level, armor.ground(), StoneArmorEntity.place(armor.owner(), piece), 5, 0.15, 0.2, 0.17f);
				}
			}
		}
	}

	public static void onRemoved(StoneArmorEntity armor) {
		Integer before = ARMORS.remove(armor);
		if (before == null || armor.owner() == null || Minecraft.getInstance().level == null) {
			return;
		}
		for (int piece = 0; piece < StoneArmorEntity.PIECES; piece++) {
			if (armor.has(piece)) {
				Rubble.burst(Minecraft.getInstance().level, armor.ground(), StoneArmorEntity.place(armor.owner(), piece), 4, 0.15, 0.12, 0.2f);
			}
		}
	}

	/** One rock on its way to an enemy. */
	public static void drawShard(StoneShardEntity shard, EarthBlocks blocks, PoseStack pose, float partialTick) {
		float ticks = shard.tickCount + partialTick;
		pose.translate(0.0f, 0.12f, 0.0f);
		pose.mulPose(Axis.YP.rotationDegrees(ticks * 31.0f + shard.getId() * 40.0f));
		pose.mulPose(Axis.XP.rotationDegrees(ticks * 43.0f));
		blocks.ball(shard.ground(), 0.24f, 6, shard.getId());
	}

	/** A rock on a forearm in first person. The place is the shoulder of that arm, and the hand is below it. */
	public static void drawFirstPerson(AbstractClientPlayer player, ModelPart arm, boolean isRight, PoseStack pose, MultiBufferSource buffers) {
		StoneArmorEntity armor = of(player);
		if (armor == null) {
			return;
		}
		pose.pushPose();
		BendableLimb.follow(arm, pose);
		draw(armor, EarthBlocks.at(pose, buffers, player.getEyePosition()), pose, FOREARM + (isRight ? 0 : 1), Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
		pose.popPose();
	}

	/** Draws one rock in the space of its part of the model, where down is up and the front is behind. */
	private static void draw(StoneArmorEntity armor, EarthBlocks blocks, PoseStack pose, int piece, float partialTick) {
		float ticks = armor.tickCount + partialTick;
		float come = Mth.clamp((ticks - 0.75f * piece) / FLIGHT_TICKS, 0.0f, 1.0f);
		if (!armor.has(piece) || come <= 0.0f) {
			return;
		}
		int seed = armor.getId() * 7 + piece;
		int side = piece % 2 == 0 ? -1 : 1;
		float far = (1.0f - come) * (1.0f - come);
		pose.pushPose();
		// They come from the ground around the feet and turn until they fit.
		pose.translate(far * 1.2f * (piece < 2 ? 0.0f : side), far * 1.5f + 0.3f * Mth.sin(come * Mth.PI) * -1.0f, far * (piece == CHEST ? -1.4f : piece == BACK ? 1.4f : 0.4f));
		if (piece == CHEST || piece == BACK) {
			int face = piece == CHEST ? -1 : 1;
			pose.translate(0.0f, 0.3f, face * 0.2f);
			spin(pose, far);
			rock(armor, blocks, pose, 0.0f, -0.08f, 0.0f, 0.5f, 0.32f, 0.2f, 5.0f, seed);
			rock(armor, blocks, pose, -0.12f, 0.17f, face * -0.01f, 0.25f, 0.24f, 0.17f, 12.0f, seed + 50);
			rock(armor, blocks, pose, 0.13f, 0.18f, 0.0f, 0.24f, 0.27f, 0.18f, 12.0f, seed + 90);
			rock(armor, blocks, pose, 0.1f, -0.1f, face * 0.06f, 0.2f, 0.18f, 0.14f, 24.0f, seed + 130);
		} else if (piece < 4) {
			// The shoulder rocks sit on top of the arm.
			pose.translate(side * 0.1f, -0.08f, 0.0f);
			spin(pose, far);
			rock(armor, blocks, pose, 0.0f, 0.0f, 0.0f, 0.37f, 0.29f, 0.38f, 14.0f, seed);
			rock(armor, blocks, pose, side * 0.12f, 0.12f, 0.03f, 0.22f, 0.22f, 0.26f, 26.0f, seed + 50);
			rock(armor, blocks, pose, side * 0.06f, -0.14f, -0.05f, 0.17f, 0.19f, 0.17f, 34.0f, seed + 90);
		} else if (piece < FOREARM) {
			pose.translate(side * 0.035f, 0.22f, -0.06f);
			spin(pose, far);
			rock(armor, blocks, pose, 0.0f, 0.0f, 0.0f, 0.29f, 0.32f, 0.25f, 7.0f, seed);
			rock(armor, blocks, pose, side * 0.05f, -0.09f, -0.08f, 0.18f, 0.17f, 0.17f, 28.0f, seed + 50);
		} else {
			pose.translate(side * 0.055f, 0.42f, 0.0f);
			spin(pose, far);
			rock(armor, blocks, pose, 0.0f, 0.0f, 0.0f, 0.32f, 0.28f, 0.33f, 8.0f, seed);
			rock(armor, blocks, pose, side * 0.12f, -0.05f, 0.02f, 0.16f, 0.25f, 0.22f, 22.0f, seed + 50);
		}
		pose.popPose();
	}

	private static void spin(PoseStack pose, float far) {
		pose.mulPose(Axis.XP.rotationDegrees(far * 320.0f));
		pose.mulPose(Axis.YP.rotationDegrees(far * 240.0f));
	}

	private static void rock(StoneArmorEntity armor, EarthBlocks blocks, PoseStack pose, float x, float y, float z, float width, float height, float depth, float turn, int seed) {
		pose.pushPose();
		pose.translate(x, y, z);
		// The model stands on its head, the ground should not.
		pose.mulPose(Axis.ZP.rotationDegrees(180.0f + turn * (WaterBlobs.random(seed, 1) - 0.5f)));
		pose.mulPose(Axis.XP.rotationDegrees(turn * (WaterBlobs.random(seed, 2) - 0.5f)));
		pose.mulPose(Axis.YP.rotationDegrees(turn * (WaterBlobs.random(seed, 3) - 0.5f)));
		blocks.box(WaterBlobs.random(seed, 4) < 0.35f ? armor.ground() : Ground.inside(armor.ground()), width, height, depth);
		pose.popPose();
	}

	/** The part of the player's renderer that draws the rocks. */
	public static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
		public Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
			super(parent);
		}

		@Override
		public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float walkPosition, float walkSpeed, float partialTick,
				float age, float headYaw, float headPitch) {
			StoneArmorEntity armor = of(player);
			if (armor == null || player.isInvisible()) {
				return;
			}
			PlayerModel<AbstractClientPlayer> model = getParentModel();
			EarthBlocks blocks = EarthBlocks.at(pose, buffers, player.position().add(0.0, 1.0, 0.0));
			for (int piece = 0; piece < StoneArmorEntity.PIECES; piece++) {
				boolean isRight = piece % 2 == 0;
				ModelPart part = piece < 2 ? model.body : piece == 4 || piece == 5 ? isRight ? model.rightLeg : model.leftLeg : isRight ? model.rightArm : model.leftArm;
				pose.pushPose();
				part.translateAndRotate(pose);
				if (piece >= FOREARM) {
					BendableLimb.follow(part, pose);
				}
				draw(armor, blocks, pose, piece, partialTick);
				pose.popPose();
			}
		}
	}
}
