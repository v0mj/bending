package com.elementalmod.network;

import com.elementalmod.bending.Attunement;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.entity.CloudStepsEntity;
import com.elementalmod.entity.PaperPunchEntity;
import com.elementalmod.entity.TentaclesEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class ModNetworking {
	private ModNetworking() {
	}

	public static void init() {
		PayloadTypeRegistry.playC2S().register(CastAbilityPayload.TYPE, CastAbilityPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ReleaseAbilityPayload.TYPE, ReleaseAbilityPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(TentaclesPayload.TYPE, TentaclesPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(CloudStepPayload.TYPE, CloudStepPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(LearnSkillPayload.TYPE, LearnSkillPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(AttunePayload.TYPE, AttunePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(PaintPayload.TYPE, PaintPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BendingSyncPayload.TYPE, BendingSyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BendingMotionPayload.TYPE, BendingMotionPayload.CODEC);

		// Fabric runs play payload handlers on the server thread.
		ServerPlayNetworking.registerGlobalReceiver(CastAbilityPayload.TYPE,
				(payload, context) -> BendingManager.tryCast(context.player(), payload.ability()));
		ServerPlayNetworking.registerGlobalReceiver(ReleaseAbilityPayload.TYPE,
				(payload, context) -> BendingManager.release(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(TentaclesPayload.TYPE,
				(payload, context) -> useTentacles(context.player(), payload.throwing()));
		ServerPlayNetworking.registerGlobalReceiver(CloudStepPayload.TYPE, (payload, context) -> {
			CloudStepsEntity steps = CloudStepsEntity.of(context.player());
			if (steps != null) {
				steps.step(context.player());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(LearnSkillPayload.TYPE,
				(payload, context) -> BendingManager.learn(context.player(), payload.skill()));
		ServerPlayNetworking.registerGlobalReceiver(AttunePayload.TYPE,
				(payload, context) -> Attunement.set(context.player(), payload.art().orElse(null)));
		ServerPlayNetworking.registerGlobalReceiver(PaintPayload.TYPE, (payload, context) -> {
			PaperPunchEntity paper = PaperPunchEntity.of(context.player());
			if (paper != null) {
				paper.paint(payload.marks());
			}
		});
	}

	private static void useTentacles(ServerPlayer player, boolean throwing) {
		TentaclesEntity tentacles = TentaclesEntity.of(player);
		if (tentacles == null || !player.isAlive()) {
			return;
		}
		if (throwing) {
			tentacles.throwAll(player);
		} else {
			tentacles.grab(player);
		}
	}
}
