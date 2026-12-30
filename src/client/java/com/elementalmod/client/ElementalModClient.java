package com.elementalmod.client;

import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Element;
import com.elementalmod.bending.BendingData;
import com.elementalmod.client.bending.BalloonEffect;
import com.elementalmod.client.bending.BendingAnimations;
import com.elementalmod.client.bending.BendingMode;
import com.elementalmod.client.bending.BoulderEffect;
import com.elementalmod.client.bending.FirefliesEffect;
import com.elementalmod.client.bending.FissureEffect;
import com.elementalmod.client.bending.GolemEffect;
import com.elementalmod.client.bending.FireDanceEffect;
import com.elementalmod.client.bending.FireWhipEffect;
import com.elementalmod.client.bending.HeartstopEffect;
import com.elementalmod.client.bending.PuppetEffect;
import com.elementalmod.client.bending.SeizedBodies;
import com.elementalmod.client.bending.TransfusionEffect;
import com.elementalmod.client.bending.RedThornsEffect;
import com.elementalmod.client.bending.BloodMoonEffect;
import com.elementalmod.client.bending.ThunderstormEffect;
import com.elementalmod.client.bending.EarwormEffect;
import com.elementalmod.client.bending.LavaFloorEffect;
import com.elementalmod.client.bending.BlackoutEffect;
import com.elementalmod.client.bending.InkEffects;
import com.elementalmod.client.bending.InkSlideEffect;
import com.elementalmod.client.bending.LavaSurfEffect;
import com.elementalmod.client.bending.LivingPaintingEffect;
import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.WorldFilter;
import com.elementalmod.client.bending.ShadowEffects;
import com.elementalmod.client.bending.TimeEffects;
import com.elementalmod.client.bending.MagmaBombEffect;
import com.elementalmod.client.bending.ObsidianEffect;
import com.elementalmod.client.bending.VolcanoEffect;
import com.elementalmod.client.bending.GreatBellEffect;
import com.elementalmod.client.bending.HumEffect;
import com.elementalmod.client.bending.SnapEffect;
import com.elementalmod.client.bending.SoundBarrierEffect;
import com.elementalmod.client.bending.BoltEffect;
import com.elementalmod.client.bending.ThunderboltEffect;
import com.elementalmod.client.bending.RedirectEffect;
import com.elementalmod.client.bending.BallLightningEffect;
import com.elementalmod.client.bending.SkyMood;
import com.elementalmod.client.bending.HotPotatoEffect;
import com.elementalmod.client.bending.LaunchPadEffect;
import com.elementalmod.client.bending.PhoenixEffect;
import com.elementalmod.client.bending.StoneArmorEffect;
import com.elementalmod.client.render.GhostLights;
import com.elementalmod.entity.FirefliesEntity;
import com.elementalmod.entity.GolemEntity;
import com.elementalmod.entity.FireDanceEntity;
import com.elementalmod.entity.FireWhipEntity;
import com.elementalmod.entity.HeartstopEntity;
import com.elementalmod.entity.PuppetEntity;
import com.elementalmod.entity.HotPotatoEntity;
import com.elementalmod.entity.PhoenixEntity;
import com.elementalmod.entity.StoneArmorEntity;
import com.elementalmod.client.bending.BulwarkEffect;
import com.elementalmod.client.bending.CloudDragonEffect;
import com.elementalmod.client.bending.CloudStepsEffect;
import com.elementalmod.client.bending.DeadAirEffect;
import com.elementalmod.client.bending.DragonBreathEffect;
import com.elementalmod.client.bending.FireJetsEffect;
import com.elementalmod.client.bending.FireWallEffect;
import com.elementalmod.client.bending.FlameFistEffect;
import com.elementalmod.client.bending.FrostEffect;
import com.elementalmod.client.bending.HomewindEffect;
import com.elementalmod.client.bending.KiteEffect;
import com.elementalmod.client.bending.LittleSunEffect;
import com.elementalmod.client.bending.MirrorEffect;
import com.elementalmod.client.bending.MoleEffect;
import com.elementalmod.client.bending.OctopusEffect;
import com.elementalmod.client.bending.PinballEffect;
import com.elementalmod.client.bending.RechargeEffect;
import com.elementalmod.client.bending.RideMomentum;
import com.elementalmod.client.bending.Rubble;
import com.elementalmod.client.bending.Silence;
import com.elementalmod.client.bending.WindTunnelEffect;
import com.elementalmod.client.bending.StoneJawsEffect;
import com.elementalmod.client.bending.StormEyeEffect;
import com.elementalmod.client.bending.TentaclesEffect;
import com.elementalmod.client.bending.TidalWallEffect;
import com.elementalmod.client.bending.TitanHandEffect;
import com.elementalmod.client.bending.TornadoEffect;
import com.elementalmod.client.bending.UndertowEffect;
import com.elementalmod.client.bending.VacuumEffect;
import com.elementalmod.client.bending.WaterPrisonEffect;
import com.elementalmod.client.bending.WaterSurfEffect;
import com.elementalmod.client.bending.WhaleEffect;
import com.elementalmod.client.bending.WhirlballEffect;
import com.elementalmod.client.render.EarthRenderer;
import com.elementalmod.client.render.Flames;
import com.elementalmod.client.render.FrozenRenderer;
import com.elementalmod.client.render.VineGrabRenderer;
import com.elementalmod.client.render.WaterDrops;
import com.elementalmod.client.render.WaterShotRenderer;
import com.elementalmod.client.render.SoundWaves;
import com.elementalmod.client.render.WindFlecks;
import com.elementalmod.ElementalMod;
import com.elementalmod.entity.BalloonEntity;
import com.elementalmod.entity.BoulderEntity;
import com.elementalmod.entity.BulwarkEntity;
import com.elementalmod.entity.CloudDragonEntity;
import com.elementalmod.entity.DeadAirEntity;
import com.elementalmod.entity.FireJetsEntity;
import com.elementalmod.entity.LavaFloorEntity;
import com.elementalmod.entity.LavaPuddleEntity;
import com.elementalmod.entity.InkSlideEntity;
import com.elementalmod.entity.LavaSurfEntity;
import com.elementalmod.entity.MagmaBombEntity;
import com.elementalmod.entity.ObsidianEntity;
import com.elementalmod.entity.VolcanoEntity;
import com.elementalmod.entity.SoundBarrierEntity;
import com.elementalmod.entity.FireWallEntity;
import com.elementalmod.entity.FlameFistEntity;
import com.elementalmod.entity.HomewindEntity;
import com.elementalmod.entity.KiteEntity;
import com.elementalmod.entity.LittleSunEntity;
import com.elementalmod.entity.MirrorEntity;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.entity.OctopusEntity;
import com.elementalmod.entity.PinballEntity;
import com.elementalmod.entity.StoneJawsEntity;
import com.elementalmod.entity.StormEyeEntity;
import com.elementalmod.entity.TentaclesEntity;
import com.elementalmod.entity.TidalWallEntity;
import com.elementalmod.entity.TitanHandEntity;
import com.elementalmod.entity.TornadoEntity;
import com.elementalmod.entity.VineGrabEntity;
import com.elementalmod.entity.WaterPrisonEntity;
import com.elementalmod.entity.WaterShotEntity;
import com.elementalmod.entity.WaterSurfEntity;
import com.elementalmod.entity.WhirlballEntity;
import com.elementalmod.network.BendingMotionPayload;
import com.elementalmod.network.BendingSyncPayload;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class ElementalModClient implements ClientModInitializer {
	private static final ResourceLocation FIRST = ElementalMod.id("first");

	/** The last state the server sent. Only for display; the server never reads it back. */
	private static BendingData bending = BendingData.DEFAULT;
	private static float charge = BendingSyncPayload.NO_CHARGE;
	private static boolean nearWater;
	private static float heat;
	private static boolean fierce;

	public static BendingData bending() {
		return bending;
	}

	/** How hot the player has become with fire, 0 to 1. At full heat it shows how long that lasts. */
	public static float heat() {
		return heat;
	}

	public static boolean isFierce() {
		return fierce;
	}

	/** Whether moves of this element use up a meter right now. Only water does, and only away from open water. */
	public static boolean hasMeter(Element element) {
		return element.hasMeter() && !nearWater;
	}

	public static boolean canAfford(Ability move) {
		return !hasMeter(move.element()) || bending.water() >= bending.costOf(move);
	}

	/** How far the held move has grown, 0 to 1, or BendingSyncPayload.NO_CHARGE if none is held. */
	public static float charge() {
		return charge;
	}

	@Override
	public void onInitializeClient() {
		BendingMode.init();
		BendingAnimations.init();
		EntityRendererRegistry.register(ModEntities.WATER_SHOT, WaterShotRenderer::new);
		EntityRendererRegistry.register(ModEntities.VINE_GRAB, VineGrabRenderer::new);
		EntityRendererRegistry.register(ModEntities.FROZEN, FrozenRenderer::new);
		// Their effect classes draw these.
		EntityRendererRegistry.register(ModEntities.MIRROR, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.FROST, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.TIDAL_WALL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.WHALE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.TENTACLES, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.OCTOPUS, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.WATER_PRISON, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.WATER_SURF, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.HOMEWIND, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.KITE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.WIND_TUNNEL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.WHIRLBALL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.STORM_EYE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.BALLOON, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.DEAD_AIR, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.PINBALL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.CLOUD_STEPS, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.CLOUD, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.VACUUM, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.TORNADO, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.CLOUD_DRAGON, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.FLAME_FIST, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.DRAGON_BREATH, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.FIRE_WALL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.FIRE_JETS, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.LITTLE_SUN, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.HOT_POTATO, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.FIRE_WHIP, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.FIRE_DANCE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.PUPPET, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.HEARTSTOP, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.TRANSFUSION, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.RED_THORNS, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.BLOOD_MOON, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.BOLT, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.THUNDERBOLT, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.REDIRECT, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.BALL_LIGHTNING, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.THUNDERSTORM, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SNAP, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SOUND_BARRIER, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.HUM, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.EARWORM, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.GREAT_BELL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.LAVA_FLOOR, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.LAVA_PUDDLE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.LAVA_SURF, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.MAGMA_BOMB, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.OBSIDIAN, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.VOLCANO, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.BRUSH_STROKE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.PAPER_PUNCH, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.INK_TIGER, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.PAPER_SCREEN, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.INK_SHOT, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.INK_SLIDE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.BLACKOUT, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.INK_BLOT, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.CRANES, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.INKWELL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SEAL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.LIVING_PAINTING, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.INK_PEAK, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SHADOW_CLAWS, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SHADOW_SPIKES, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.FADE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SHADOW_HANDS, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.STOLEN_SHADOW, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.NIGHTFALL, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SHADOW_GIANT, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SHADOW_DIVE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SECOND_HAND, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.PAUSE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.SLOW_ZONE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.FAST_FORWARD, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.CLOCK_FACE, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.PAST_SELF, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.TIME_STOP, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.REWIND, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.CLOCK_RIDE, NoopRenderer::new);
		WorldFilter.init();
		ParticleFactoryRegistry.getInstance().register(ModParticles.SHADE, (SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) -> {
			Motes.SHADE.add(new Vec3(x, y, z), new Vec3(vx, vy, vz), 0.14 + 0.14 * Math.random(), 14 + (int) (10 * Math.random()));
			return null;
		});
		ParticleFactoryRegistry.getInstance().register(ModParticles.SPARK_OF_TIME, (SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) -> {
			Motes.GOLD.add(new Vec3(x, y, z), new Vec3(vx, vy, vz), 0.05 + 0.05 * Math.random(), 12 + (int) (12 * Math.random()));
			return null;
		});
		ParticleFactoryRegistry.getInstance().register(ModParticles.INK, (SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) -> {
			InkDrops.drop(new Vec3(x, y, z), new Vec3(vx, vy, vz), 0.03f + 0.05f * (float) Math.random(), InkBrush.INK);
			return null;
		});
		HudRenderCallback.EVENT.register(BlackoutEffect::renderScreen);
		EntityRendererRegistry.register(ModEntities.FIREFLIES, NoopRenderer::new);
		EntityRendererRegistry.register(ModEntities.PHOENIX, NoopRenderer::new);
		// Stone Armor is a layer of the player instead.
		EntityRendererRegistry.register(ModEntities.STONE_ARMOR, NoopRenderer::new);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerRenderer players) {
				helper.register(new StoneArmorEffect.Layer(players));
			}
		});
		EntityRendererRegistry.register(ModEntities.STONE_SHARD, context -> new EarthRenderer<>(context, StoneArmorEffect::drawShard));
		EntityRendererRegistry.register(ModEntities.LAUNCH_PAD, context -> new EarthRenderer<>(context, LaunchPadEffect::draw));
		EntityRendererRegistry.register(ModEntities.FISSURE, context -> new EarthRenderer<>(context, FissureEffect::draw));
		EntityRendererRegistry.register(ModEntities.GOLEM, context -> new EarthRenderer<>(context, GolemEffect::draw));
		EntityRendererRegistry.register(ModEntities.BOULDER, context -> new EarthRenderer<>(context, BoulderEffect::draw));
		EntityRendererRegistry.register(ModEntities.STONE_JAWS, context -> new EarthRenderer<>(context, StoneJawsEffect::draw));
		EntityRendererRegistry.register(ModEntities.BULWARK, context -> new EarthRenderer<>(context, BulwarkEffect::draw));
		EntityRendererRegistry.register(ModEntities.MOLE, context -> new EarthRenderer<>(context, MoleEffect::draw));
		EntityRendererRegistry.register(ModEntities.TITAN_HAND, context -> new EarthRenderer<>(context, TitanHandEffect::draw));

		ClientPlayNetworking.registerGlobalReceiver(BendingSyncPayload.TYPE,
				(payload, context) -> {
					if (charge >= 0.0f && payload.charge() < 0.0f) {
						RechargeEffect.onReleased();
					}
					bending = payload.data();
					charge = payload.charge();
					nearWater = payload.nearWater();
					heat = payload.heat();
					fierce = payload.fierce();
				});
		ClientPlayNetworking.registerGlobalReceiver(BendingMotionPayload.TYPE, (payload, context) -> {
			if (context.client().level != null && context.client().level.getEntity(payload.player()) instanceof Player player) {
				BendingAnimations.play(player, payload.motion());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			bending = BendingData.DEFAULT;
			charge = BendingSyncPayload.NO_CHARGE;
			nearWater = false;
			heat = 0.0f;
			fierce = false;
			BendingMode.reset();
			RechargeEffect.reset();
			UndertowEffect.reset();
			WaterSurfEffect.reset();
			OctopusEffect.reset();
			TentaclesEffect.reset();
			BendingAnimations.reset();
			WaterDrops.reset();
			HomewindEffect.reset();
			KiteEffect.reset();
			WindTunnelEffect.reset();
			WhirlballEffect.reset();
			StormEyeEffect.reset();
			BalloonEffect.reset();
			DeadAirEffect.reset();
			PinballEffect.reset();
			SnapEffect.reset();
			SoundBarrierEffect.reset();
			HumEffect.reset();
			EarwormEffect.reset();
			GreatBellEffect.reset();
			LavaFloorEffect.reset();
			InkEffects.reset();
			ShadowEffects.reset();
			TimeEffects.reset();
			LavaSurfEffect.reset();
			MagmaBombEffect.reset();
			ObsidianEffect.reset();
			VolcanoEffect.reset();
			SoundWaves.reset();
			CloudStepsEffect.reset();
			TornadoEffect.reset();
			CloudDragonEffect.reset();
			Silence.reset();
			RideMomentum.reset();
			WindFlecks.reset();
			FlameFistEffect.reset();
			FireWallEffect.reset();
			FireJetsEffect.reset();
			LittleSunEffect.reset();
			HotPotatoEffect.reset();
			FireWhipEffect.reset();
			FireDanceEffect.reset();
			PuppetEffect.reset();
			HeartstopEffect.reset();
			TransfusionEffect.reset();
			RedThornsEffect.reset();
			BloodMoonEffect.reset();
			ThunderstormEffect.reset();
			BoltEffect.reset();
			ThunderboltEffect.reset();
			RedirectEffect.reset();
			BallLightningEffect.reset();
			SkyMood.reset();
			SeizedBodies.reset();
			FirefliesEffect.reset();
				PhoenixEffect.reset();
			GhostLights.reset();
			Flames.reset();
			BoulderEffect.reset();
			StoneJawsEffect.reset();
			BulwarkEffect.reset();
			MoleEffect.reset();
			TitanHandEffect.reset();
			StoneArmorEffect.reset();
			GolemEffect.reset();
			Rubble.reset();
		});
		ClientTickEvents.START_CLIENT_TICK.register(BendingMode::tick);
		// Before everything else at the end of a tick, so it cannot undo a button that was let go there.
		ClientTickEvents.END_CLIENT_TICK.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
		ClientTickEvents.END_CLIENT_TICK.register(FIRST, BendingMode::endTick);
		ClientTickEvents.END_CLIENT_TICK.register(RechargeEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(UndertowEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WaterPrisonEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WaterSurfEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(OctopusEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(TentaclesEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(MirrorEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FrostEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(TidalWallEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WhaleEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(HomewindEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(KiteEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WindTunnelEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WhirlballEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(StormEyeEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(BalloonEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(DeadAirEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(PinballEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(SnapEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(SoundBarrierEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(HumEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(EarwormEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(GreatBellEffect::tick);
		ClientTickEvents.START_CLIENT_TICK.register(CloudStepsEffect::beforeTick);
		ClientTickEvents.END_CLIENT_TICK.register(CloudStepsEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(VacuumEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(TornadoEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(CloudDragonEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FlameFistEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(DragonBreathEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FireWallEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FireJetsEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(LittleSunEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(HotPotatoEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FireWhipEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FireDanceEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(PuppetEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(HeartstopEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(TransfusionEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(RedThornsEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(BloodMoonEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ThunderstormEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(BoltEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ThunderboltEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(RedirectEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(BallLightningEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(SkyMood::tick);
		ClientTickEvents.END_CLIENT_TICK.register(SeizedBodies::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FirefliesEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(PhoenixEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(BoulderEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(StoneJawsEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(BulwarkEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(MoleEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(TitanHandEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(LaunchPadEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FissureEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(StoneArmorEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(GolemEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(Silence::tick);
		ClientTickEvents.START_CLIENT_TICK.register(RideMomentum::beforeTick);
		ClientTickEvents.END_CLIENT_TICK.register(RideMomentum::tick);
		// After the effects, whose arms of water the body follows.
		ClientTickEvents.END_CLIENT_TICK.register(BendingAnimations::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WaterDrops::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WindFlecks::tick);
		ClientTickEvents.END_CLIENT_TICK.register(LavaFloorEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(LavaSurfEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(MagmaBombEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ObsidianEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(VolcanoEffect::tick);
		ClientTickEvents.END_CLIENT_TICK.register(InkEffects::tick);
		ClientTickEvents.END_CLIENT_TICK.register(TimeEffects::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ShadowEffects::tick);
		ClientTickEvents.END_CLIENT_TICK.register(SoundWaves::tick);
		ClientTickEvents.END_CLIENT_TICK.register(Flames::tick);
		ClientTickEvents.END_CLIENT_TICK.register(Rubble::tick);
		ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof WaterShotEntity shot) {
				float size = shot.charge();
				WaterDrops.burst(shot.getBoundingBox().getCenter(), 28 + Math.round(42 * size), 0.15 + 0.17 * size, 0.14f + 0.22f * size);
			} else if (entity instanceof VineGrabEntity grab) {
				UndertowEffect.onRemoved(grab);
			} else if (entity instanceof WaterPrisonEntity prison) {
				WaterPrisonEffect.onRemoved(prison);
			} else if (entity instanceof WaterSurfEntity surf) {
				WaterSurfEffect.onRemoved(surf);
			} else if (entity instanceof OctopusEntity octopus) {
				OctopusEffect.onRemoved(octopus);
			} else if (entity instanceof TentaclesEntity tentacles) {
				TentaclesEffect.onRemoved(tentacles);
			} else if (entity instanceof MirrorEntity mirror) {
				MirrorEffect.onRemoved(mirror);
			} else if (entity instanceof TidalWallEntity wall) {
				TidalWallEffect.onRemoved(wall);
			} else if (entity instanceof HomewindEntity wheel) {
				HomewindEffect.onRemoved(wheel);
			} else if (entity instanceof KiteEntity kite) {
				KiteEffect.onRemoved(kite);
			} else if (entity instanceof WhirlballEntity ball) {
				WhirlballEffect.onRemoved(ball);
			} else if (entity instanceof StormEyeEntity eye) {
				StormEyeEffect.onRemoved(eye);
			} else if (entity instanceof BalloonEntity balloon) {
				BalloonEffect.onRemoved(balloon);
			} else if (entity instanceof DeadAirEntity air) {
				DeadAirEffect.onRemoved(air);
			} else if (entity instanceof PinballEntity ball) {
				PinballEffect.onRemoved(ball);
			} else if (entity instanceof LavaFloorEntity floor) {
				LavaFloorEffect.onRemoved(floor);
			} else if (entity instanceof LavaPuddleEntity puddle) {
				MagmaBombEffect.onRemoved(puddle);
			} else if (entity instanceof InkSlideEntity slide) {
				InkSlideEffect.onRemoved(slide);
			} else if (entity instanceof LavaSurfEntity surf) {
				LavaSurfEffect.onRemoved(surf);
			} else if (entity instanceof MagmaBombEntity bomb) {
				MagmaBombEffect.onRemoved(bomb);
			} else if (entity instanceof ObsidianEntity shell) {
				ObsidianEffect.onRemoved(shell);
			} else if (entity instanceof VolcanoEntity volcano) {
				VolcanoEffect.onRemoved(volcano);
			} else if (entity instanceof SoundBarrierEntity run) {
				SoundBarrierEffect.onRemoved(run);
			} else if (entity instanceof TornadoEntity tornado) {
				TornadoEffect.onRemoved(tornado);
			} else if (entity instanceof CloudDragonEntity dragon) {
				CloudDragonEffect.onRemoved(dragon);
			} else if (entity instanceof FlameFistEntity fist) {
				FlameFistEffect.onRemoved(fist);
			} else if (entity instanceof FireWallEntity flames) {
				FireWallEffect.onRemoved(flames);
			} else if (entity instanceof FireJetsEntity jets) {
				FireJetsEffect.onRemoved(jets);
			} else if (entity instanceof LittleSunEntity sun) {
				LittleSunEffect.onRemoved(sun);
			} else if (entity instanceof BoulderEntity boulder) {
				BoulderEffect.onRemoved(boulder);
			} else if (entity instanceof StoneJawsEntity jaws) {
				StoneJawsEffect.onRemoved(jaws);
			} else if (entity instanceof BulwarkEntity wall) {
				BulwarkEffect.onRemoved(wall);
			} else if (entity instanceof MoleEntity mole) {
				MoleEffect.onRemoved(mole);
			} else if (entity instanceof TitanHandEntity hand) {
				TitanHandEffect.onRemoved(hand);
			} else if (entity instanceof HotPotatoEntity coal) {
				HotPotatoEffect.onRemoved(coal);
			} else if (entity instanceof FireWhipEntity whip) {
				FireWhipEffect.onRemoved(whip);
			} else if (entity instanceof FireDanceEntity dance) {
				FireDanceEffect.onRemoved(dance);
			} else if (entity instanceof PuppetEntity puppet) {
				PuppetEffect.onRemoved(puppet);
			} else if (entity instanceof HeartstopEntity heart) {
				HeartstopEffect.onRemoved(heart);
			} else if (entity instanceof FirefliesEntity swarm) {
				FirefliesEffect.onRemoved(swarm);
			} else if (entity instanceof PhoenixEntity phoenix) {
				PhoenixEffect.onRemoved(phoenix);
			} else if (entity instanceof StoneArmorEntity armor) {
				StoneArmorEffect.onRemoved(armor);
			} else if (entity instanceof GolemEntity golem) {
				GolemEffect.onRemoved(golem);
			}
		});
		// Solid, like the entities.
		WorldRenderEvents.AFTER_ENTITIES.register(Rubble::render);
		// After water blocks, so the stream shows in front of the lake it comes from.
		WorldRenderEvents.AFTER_TRANSLUCENT.register(WaterPrisonEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(WaterSurfEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(OctopusEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(TentaclesEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(MirrorEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(FrostEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(TidalWallEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(WhaleEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(PuppetEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(HeartstopEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(TransfusionEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(RedThornsEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(BloodMoonEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ThunderstormEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(BoltEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ThunderboltEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(RedirectEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(BallLightningEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(RechargeEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(WaterDrops::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(WindTunnelEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(KiteEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(HomewindEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(WhirlballEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(BalloonEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(StormEyeEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(DeadAirEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(TornadoEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(CloudStepsEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(VacuumEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(CloudDragonEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(PinballEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(WindFlecks::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(MagmaBombEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(LavaFloorEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(LavaSurfEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ObsidianEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(VolcanoEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(InkEffects::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ShadowEffects::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(TimeEffects::render);
		WorldRenderEvents.LAST.register(context -> {
			float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
			LivingPaintingEffect.renderScreen(partialTick);
			ShadowEffects.renderScreen(partialTick);
			TimeEffects.renderScreen(partialTick);
		});
		WorldRenderEvents.AFTER_TRANSLUCENT.register(GreatBellEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(HumEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(EarwormEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(SnapEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(SoundBarrierEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(SoundWaves::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(FireWallEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(LittleSunEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(FireJetsEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(FlameFistEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(HotPotatoEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(FireWhipEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(FireDanceEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(FirefliesEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(PhoenixEffect::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(Flames::render);
	}
}
