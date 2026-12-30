package com.elementalmod.registry;

import com.elementalmod.ElementalMod;
import com.elementalmod.entity.BallLightningEntity;
import com.elementalmod.entity.BalloonEntity;
import com.elementalmod.entity.BentEntity;
import com.elementalmod.entity.BlackoutEntity;
import com.elementalmod.entity.BloodMoonEntity;
import com.elementalmod.entity.BoltEntity;
import com.elementalmod.entity.BoulderEntity;
import com.elementalmod.entity.BrushStrokeEntity;
import com.elementalmod.entity.BulwarkEntity;
import com.elementalmod.entity.ClockFaceEntity;
import com.elementalmod.entity.ClockRideEntity;
import com.elementalmod.entity.CloudDragonEntity;
import com.elementalmod.entity.CloudEntity;
import com.elementalmod.entity.CloudStepsEntity;
import com.elementalmod.entity.CranesEntity;
import com.elementalmod.entity.DeadAirEntity;
import com.elementalmod.entity.DragonBreathEntity;
import com.elementalmod.entity.EarwormEntity;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.entity.FastForwardEntity;
import com.elementalmod.entity.FireDanceEntity;
import com.elementalmod.entity.FireJetsEntity;
import com.elementalmod.entity.FireWallEntity;
import com.elementalmod.entity.FireWhipEntity;
import com.elementalmod.entity.FirefliesEntity;
import com.elementalmod.entity.FissureEntity;
import com.elementalmod.entity.FlameFistEntity;
import com.elementalmod.entity.FrostEntity;
import com.elementalmod.entity.FrozenEntity;
import com.elementalmod.entity.GolemEntity;
import com.elementalmod.entity.GreatBellEntity;
import com.elementalmod.entity.HeartstopEntity;
import com.elementalmod.entity.HomewindEntity;
import com.elementalmod.entity.HotPotatoEntity;
import com.elementalmod.entity.HumEntity;
import com.elementalmod.entity.InkBlotEntity;
import com.elementalmod.entity.InkPeakEntity;
import com.elementalmod.entity.InkShotEntity;
import com.elementalmod.entity.InkSlideEntity;
import com.elementalmod.entity.InkTigerEntity;
import com.elementalmod.entity.InkwellEntity;
import com.elementalmod.entity.KiteEntity;
import com.elementalmod.entity.LaunchPadEntity;
import com.elementalmod.entity.LavaFloorEntity;
import com.elementalmod.entity.LavaPuddleEntity;
import com.elementalmod.entity.LavaSurfEntity;
import com.elementalmod.entity.LittleSunEntity;
import com.elementalmod.entity.LivingPaintingEntity;
import com.elementalmod.entity.MagmaBombEntity;
import com.elementalmod.entity.MirrorEntity;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.entity.NightfallEntity;
import com.elementalmod.entity.ObsidianEntity;
import com.elementalmod.entity.OctopusEntity;
import com.elementalmod.entity.PaperPunchEntity;
import com.elementalmod.entity.PaperScreenEntity;
import com.elementalmod.entity.PastSelfEntity;
import com.elementalmod.entity.PauseEntity;
import com.elementalmod.entity.PhoenixEntity;
import com.elementalmod.entity.PinballEntity;
import com.elementalmod.entity.PuppetEntity;
import com.elementalmod.entity.RedThornsEntity;
import com.elementalmod.entity.RedirectEntity;
import com.elementalmod.entity.RewindEntity;
import com.elementalmod.entity.RideEntity;
import com.elementalmod.entity.SealEntity;
import com.elementalmod.entity.SecondHandEntity;
import com.elementalmod.entity.ShadowClawsEntity;
import com.elementalmod.entity.ShadowDiveEntity;
import com.elementalmod.entity.ShadowGiantEntity;
import com.elementalmod.entity.ShadowHandsEntity;
import com.elementalmod.entity.ShadowSpikesEntity;
import com.elementalmod.entity.SlowZoneEntity;
import com.elementalmod.entity.SnapEntity;
import com.elementalmod.entity.SoundBarrierEntity;
import com.elementalmod.entity.StolenShadowEntity;
import com.elementalmod.entity.StoneArmorEntity;
import com.elementalmod.entity.StoneJawsEntity;
import com.elementalmod.entity.StoneShardEntity;
import com.elementalmod.entity.StormEyeEntity;
import com.elementalmod.entity.TentaclesEntity;
import com.elementalmod.entity.ThunderboltEntity;
import com.elementalmod.entity.ThunderstormEntity;
import com.elementalmod.entity.TidalWallEntity;
import com.elementalmod.entity.TimeStopEntity;
import com.elementalmod.entity.TitanHandEntity;
import com.elementalmod.entity.TornadoEntity;
import com.elementalmod.entity.TransfusionEntity;
import com.elementalmod.entity.VacuumEntity;
import com.elementalmod.entity.VineGrabEntity;
import com.elementalmod.entity.VolcanoEntity;
import com.elementalmod.entity.WaterPrisonEntity;
import com.elementalmod.entity.WaterShotEntity;
import com.elementalmod.entity.WaterSurfEntity;
import com.elementalmod.entity.WhaleEntity;
import com.elementalmod.entity.WhirlballEntity;
import com.elementalmod.entity.WindTunnelEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;

public final class ModEntities {
	public static final EntityType<WaterShotEntity> WATER_SHOT = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("water_shot"),
			EntityType.Builder.<WaterShotEntity>of(WaterShotEntity::new, MobCategory.MISC)
					.sized(0.5f, 0.5f)
					.clientTrackingRange(6)
					.updateInterval(2)
					.noSave()
					.build());

	public static final EntityType<VineGrabEntity> VINE_GRAB = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("vine_grab"),
			EntityType.Builder.<VineGrabEntity>of(VineGrabEntity::new, MobCategory.MISC)
					.sized(1.0f, 1.0f)
					.clientTrackingRange(6)
					.updateInterval(20)
					.fireImmune()
					.noSummon()
					.noSave()
					.build());

	public static final EntityType<WaterPrisonEntity> WATER_PRISON = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("water_prison"),
			EntityType.Builder.<WaterPrisonEntity>of(WaterPrisonEntity::new, MobCategory.MISC)
					.sized(1.0f, 1.0f)
					.clientTrackingRange(6)
					.updateInterval(20)
					.fireImmune()
					.noSummon()
					.noSave()
					.build());

	public static final EntityType<WaterSurfEntity> WATER_SURF = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("water_surf"),
			ride(WaterSurfEntity::new));

	public static final EntityType<WhirlballEntity> WHIRLBALL = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("whirlball"),
			ride(WhirlballEntity::new));

	public static final EntityType<OctopusEntity> OCTOPUS = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("octopus"),
			EntityType.Builder.<OctopusEntity>of(OctopusEntity::new, MobCategory.MISC)
					.sized(1.0f, 1.0f)
					.clientTrackingRange(8)
					.updateInterval(5)
					.fireImmune()
					.noSummon()
					.noSave()
					.build());

	public static final EntityType<TentaclesEntity> TENTACLES = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("tentacles"),
			EntityType.Builder.<TentaclesEntity>of(TentaclesEntity::new, MobCategory.MISC)
					.sized(1.0f, 1.0f)
					.clientTrackingRange(8)
					.updateInterval(5)
					.fireImmune()
					.noSummon()
					.noSave()
					.build());

	public static final EntityType<MirrorEntity> MIRROR = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("mirror"),
			EntityType.Builder.<MirrorEntity>of(MirrorEntity::new, MobCategory.MISC)
					.sized(0.6f, 1.8f)
					.eyeHeight(1.62f)
					.clientTrackingRange(8)
					.noSummon()
					.noSave()
					.build());
	public static final EntityType<FrostEntity> FROST = registerWater("frost", FrostEntity::new);
	public static final EntityType<FrozenEntity> FROZEN = registerWater("frozen", FrozenEntity::new);
	public static final EntityType<TidalWallEntity> TIDAL_WALL = registerWater("tidal_wall", TidalWallEntity::new);
	public static final EntityType<WhaleEntity> WHALE = registerWater("whale", WhaleEntity::new);

	public static final EntityType<HomewindEntity> HOMEWIND = registerBent("homewind", HomewindEntity::new);
	public static final EntityType<KiteEntity> KITE = registerBent("kite", KiteEntity::new);
	public static final EntityType<WindTunnelEntity> WIND_TUNNEL = registerBent("wind_tunnel", WindTunnelEntity::new);
	public static final EntityType<StormEyeEntity> STORM_EYE = registerBent("storm_eye", StormEyeEntity::new);
	public static final EntityType<BalloonEntity> BALLOON = registerBent("balloon", BalloonEntity::new);
	public static final EntityType<DeadAirEntity> DEAD_AIR = registerBent("dead_air", DeadAirEntity::new);
	public static final EntityType<PinballEntity> PINBALL = registerBent("pinball", PinballEntity::new);
	public static final EntityType<CloudStepsEntity> CLOUD_STEPS = registerBent("cloud_steps", CloudStepsEntity::new);
	/** Its box carries whoever stands on it. */
	public static final EntityType<CloudEntity> CLOUD = registerBent("cloud", CloudEntity::new, CloudEntity.WIDTH, CloudEntity.HEIGHT);
	public static final EntityType<VacuumEntity> VACUUM = registerBent("vacuum", VacuumEntity::new);
	public static final EntityType<TornadoEntity> TORNADO = registerBent("tornado", TornadoEntity::new);
	/** High enough for its rider too, so they do not hit their head. */
	public static final EntityType<CloudDragonEntity> CLOUD_DRAGON = registerBent("cloud_dragon", CloudDragonEntity::new, 1.3f, 3.1f);

	public static final EntityType<FlameFistEntity> FLAME_FIST = registerShot("flame_fist", FlameFistEntity::new);
	public static final EntityType<LittleSunEntity> LITTLE_SUN = registerShot("little_sun", LittleSunEntity::new);
	public static final EntityType<DragonBreathEntity> DRAGON_BREATH = registerBent("dragon_breath", DragonBreathEntity::new);
	public static final EntityType<FireWallEntity> FIRE_WALL = registerBent("fire_wall", FireWallEntity::new);
	public static final EntityType<HotPotatoEntity> HOT_POTATO = registerBent("hot_potato", HotPotatoEntity::new);
	public static final EntityType<FireWhipEntity> FIRE_WHIP = registerBent("fire_whip", FireWhipEntity::new);
	public static final EntityType<FireDanceEntity> FIRE_DANCE = registerBent("fire_dance", FireDanceEntity::new);
	public static final EntityType<PuppetEntity> PUPPET = registerBent("puppet", PuppetEntity::new);
	public static final EntityType<HeartstopEntity> HEARTSTOP = registerBent("heartstop", HeartstopEntity::new);
	public static final EntityType<TransfusionEntity> TRANSFUSION = registerBent("transfusion", TransfusionEntity::new);
	public static final EntityType<RedThornsEntity> RED_THORNS = registerBent("red_thorns", RedThornsEntity::new);
	public static final EntityType<BloodMoonEntity> BLOOD_MOON = registerBent("blood_moon", BloodMoonEntity::new);
	public static final EntityType<BoltEntity> BOLT = registerBent("bolt", BoltEntity::new);
	public static final EntityType<ThunderboltEntity> THUNDERBOLT = registerBent("thunderbolt", ThunderboltEntity::new);
	public static final EntityType<RedirectEntity> REDIRECT = registerBent("redirect", RedirectEntity::new);
	public static final EntityType<BallLightningEntity> BALL_LIGHTNING = registerBent("ball_lightning", BallLightningEntity::new);
	public static final EntityType<ThunderstormEntity> THUNDERSTORM = registerBent("thunderstorm", ThunderstormEntity::new);
	public static final EntityType<FirefliesEntity> FIREFLIES = registerBent("fireflies", FirefliesEntity::new);
	public static final EntityType<PhoenixEntity> PHOENIX = registerBent("phoenix", PhoenixEntity::new);
	public static final EntityType<FireJetsEntity> FIRE_JETS = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("fire_jets"), ride(FireJetsEntity::new));

	public static final EntityType<BoulderEntity> BOULDER = registerShot("boulder", BoulderEntity::new);
	public static final EntityType<StoneJawsEntity> STONE_JAWS = registerBent("stone_jaws", StoneJawsEntity::new);
	public static final EntityType<BulwarkEntity> BULWARK = registerBent("bulwark", BulwarkEntity::new);
	public static final EntityType<TitanHandEntity> TITAN_HAND = registerBent("titan_hand", TitanHandEntity::new);
	public static final EntityType<LaunchPadEntity> LAUNCH_PAD = registerBent("launch_pad", LaunchPadEntity::new);
	public static final EntityType<FissureEntity> FISSURE = registerBent("fissure", FissureEntity::new);
	public static final EntityType<StoneArmorEntity> STONE_ARMOR = registerBent("stone_armor", StoneArmorEntity::new);
	public static final EntityType<StoneShardEntity> STONE_SHARD = registerShot("stone_shard", StoneShardEntity::new);
	public static final EntityType<GolemEntity> GOLEM = Registry.register(BuiltInRegistries.ENTITY_TYPE, ElementalMod.id("golem"),
			EntityType.Builder.<GolemEntity>of(GolemEntity::new, MobCategory.MISC)
					.sized(1.7f, 3.3f)
					.eyeHeight(2.9f)
					.clientTrackingRange(10)
					.fireImmune()
					.noSummon()
					.noSave()
					.build());
	public static final EntityType<MoleEntity> MOLE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("mole"), ride(MoleEntity::new));

	public static final EntityType<SnapEntity> SNAP = registerBent("snap", SnapEntity::new);
	public static final EntityType<HumEntity> HUM = registerBent("hum", HumEntity::new);
	public static final EntityType<EarwormEntity> EARWORM = registerBent("earworm", EarwormEntity::new);
	public static final EntityType<GreatBellEntity> GREAT_BELL = registerBent("great_bell", GreatBellEntity::new);
	public static final EntityType<SoundBarrierEntity> SOUND_BARRIER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("sound_barrier"), ride(SoundBarrierEntity::new));

	public static final EntityType<MagmaBombEntity> MAGMA_BOMB = registerShot("magma_bomb", MagmaBombEntity::new);
	public static final EntityType<LavaPuddleEntity> LAVA_PUDDLE = registerBent("lava_puddle", LavaPuddleEntity::new);
	public static final EntityType<ObsidianEntity> OBSIDIAN = registerBent("obsidian", ObsidianEntity::new);
	public static final EntityType<LavaFloorEntity> LAVA_FLOOR = registerBent("lava_floor", LavaFloorEntity::new);
	public static final EntityType<VolcanoEntity> VOLCANO = registerBent("volcano", VolcanoEntity::new);
	public static final EntityType<LavaSurfEntity> LAVA_SURF = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("lava_surf"), ride(LavaSurfEntity::new));
	public static final EntityType<BrushStrokeEntity> BRUSH_STROKE = registerBent("brush_stroke", BrushStrokeEntity::new);
	public static final EntityType<PaperPunchEntity> PAPER_PUNCH = registerBent("paper_punch", PaperPunchEntity::new);
	public static final EntityType<InkTigerEntity> INK_TIGER = registerBent("ink_tiger", InkTigerEntity::new);
	public static final EntityType<PaperScreenEntity> PAPER_SCREEN = registerBent("paper_screen", PaperScreenEntity::new);
	public static final EntityType<BlackoutEntity> BLACKOUT = registerBent("blackout", BlackoutEntity::new);
	public static final EntityType<InkBlotEntity> INK_BLOT = registerBent("ink_blot", InkBlotEntity::new);
	public static final EntityType<CranesEntity> CRANES = registerBent("cranes", CranesEntity::new);
	public static final EntityType<InkwellEntity> INKWELL = registerBent("inkwell", InkwellEntity::new);
	public static final EntityType<SealEntity> SEAL = registerBent("seal", SealEntity::new);
	public static final EntityType<LivingPaintingEntity> LIVING_PAINTING = registerBent("living_painting", LivingPaintingEntity::new);
	public static final EntityType<InkPeakEntity> INK_PEAK = registerBent("ink_peak", InkPeakEntity::new);
	public static final EntityType<InkShotEntity> INK_SHOT = registerShot("ink_shot", InkShotEntity::new);
	public static final EntityType<InkSlideEntity> INK_SLIDE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("ink_slide"), ride(InkSlideEntity::new));
	public static final EntityType<ShadowClawsEntity> SHADOW_CLAWS = registerBent("shadow_claws", ShadowClawsEntity::new);
	public static final EntityType<ShadowSpikesEntity> SHADOW_SPIKES = registerBent("shadow_spikes", ShadowSpikesEntity::new);
	public static final EntityType<FadeEntity> FADE = registerBent("fade", FadeEntity::new);
	public static final EntityType<ShadowHandsEntity> SHADOW_HANDS = registerBent("shadow_hands", ShadowHandsEntity::new);
	public static final EntityType<StolenShadowEntity> STOLEN_SHADOW = registerBent("stolen_shadow", StolenShadowEntity::new);
	public static final EntityType<NightfallEntity> NIGHTFALL = registerBent("nightfall", NightfallEntity::new);
	public static final EntityType<ShadowGiantEntity> SHADOW_GIANT = registerBent("shadow_giant", ShadowGiantEntity::new);
	public static final EntityType<SecondHandEntity> SECOND_HAND = registerBent("second_hand", SecondHandEntity::new);
	public static final EntityType<PauseEntity> PAUSE = registerBent("pause", PauseEntity::new);
	public static final EntityType<SlowZoneEntity> SLOW_ZONE = registerBent("slow_zone", SlowZoneEntity::new);
	public static final EntityType<FastForwardEntity> FAST_FORWARD = registerBent("fast_forward", FastForwardEntity::new);
	public static final EntityType<ClockFaceEntity> CLOCK_FACE = registerBent("clock_face", ClockFaceEntity::new);
	public static final EntityType<PastSelfEntity> PAST_SELF = registerBent("past_self", PastSelfEntity::new);
	public static final EntityType<TimeStopEntity> TIME_STOP = registerBent("time_stop", TimeStopEntity::new);
	/** As large as a player, whom it carries. */
	public static final EntityType<RewindEntity> REWIND = registerBent("rewind", RewindEntity::new, 0.7f, 1.9f);
	public static final EntityType<ShadowDiveEntity> SHADOW_DIVE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("shadow_dive"), ride(ShadowDiveEntity::new));
	public static final EntityType<ClockRideEntity> CLOCK_RIDE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			ElementalMod.id("clock_ride"), ride(ClockRideEntity::new));

	private ModEntities() {
	}

	/** As large as the player on it. */
	private static <T extends RideEntity> EntityType<T> ride(EntityType.EntityFactory<T> factory) {
		return EntityType.Builder.of(factory, MobCategory.MISC)
				.sized(0.7f, 1.9f)
				.clientTrackingRange(8)
				.updateInterval(1)
				.fireImmune()
				.noSummon()
				.noSave()
				.build();
	}

	/** For moves whose place each client works out by itself. */
	private static <T extends Entity> EntityType<T> registerWater(String name, EntityType.EntityFactory<T> factory) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, ElementalMod.id(name),
				EntityType.Builder.of(factory, MobCategory.MISC)
						.sized(1.0f, 1.0f)
						.clientTrackingRange(8)
						.updateInterval(20)
						.fireImmune()
						.noSummon()
						.noSave()
						.build());
	}

	/** Things that fly by themselves. */
	private static <T extends Projectile> EntityType<T> registerShot(String name, EntityType.EntityFactory<T> factory) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, ElementalMod.id(name),
				EntityType.Builder.of(factory, MobCategory.MISC)
						.sized(0.5f, 0.5f)
						.clientTrackingRange(8)
						.updateInterval(1)
						.fireImmune()
						.noSummon()
						.noSave()
						.build());
	}

	private static <T extends BentEntity> EntityType<T> registerBent(String name, EntityType.EntityFactory<T> factory) {
		return registerBent(name, factory, 1.0f, 1.0f);
	}

	private static <T extends BentEntity> EntityType<T> registerBent(String name, EntityType.EntityFactory<T> factory, float width, float height) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, ElementalMod.id(name),
				EntityType.Builder.of(factory, MobCategory.MISC)
						.sized(width, height)
						.clientTrackingRange(8)
						.updateInterval(1)
						.fireImmune()
						.noSummon()
						.noSave()
						.build());
	}

	public static void init() {
		// Loads the class, which registers the entities above.
		FabricDefaultAttributeRegistry.register(MIRROR, LivingEntity.createLivingAttributes());
		FabricDefaultAttributeRegistry.register(GOLEM, GolemEntity.attributes());
	}
}
