package com.elementalmod.registry;

import com.elementalmod.ElementalMod;
import com.elementalmod.entity.BalloonEntity;
import com.elementalmod.entity.DeadAirEntity;
import com.elementalmod.entity.HomewindEntity;
import com.elementalmod.entity.KiteEntity;
import com.elementalmod.entity.OctopusEntity;
import com.elementalmod.entity.RideEntity;
import com.elementalmod.entity.SlipstreamEntity;
import com.elementalmod.entity.StormEyeEntity;
import com.elementalmod.entity.TentaclesEntity;
import com.elementalmod.entity.VineGrabEntity;
import com.elementalmod.entity.WaterPrisonEntity;
import com.elementalmod.entity.WaterShotEntity;
import com.elementalmod.entity.WaterSurfEntity;
import com.elementalmod.entity.WhirlballEntity;
import com.elementalmod.entity.WindEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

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

	public static final EntityType<HomewindEntity> HOMEWIND = registerWind("homewind", HomewindEntity::new);
	public static final EntityType<KiteEntity> KITE = registerWind("kite", KiteEntity::new);
	public static final EntityType<SlipstreamEntity> SLIPSTREAM = registerWind("slipstream", SlipstreamEntity::new);
	public static final EntityType<StormEyeEntity> STORM_EYE = registerWind("storm_eye", StormEyeEntity::new);
	public static final EntityType<BalloonEntity> BALLOON = registerWind("balloon", BalloonEntity::new);
	public static final EntityType<DeadAirEntity> DEAD_AIR = registerWind("dead_air", DeadAirEntity::new);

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

	private static <T extends WindEntity> EntityType<T> registerWind(String name, EntityType.EntityFactory<T> factory) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, ElementalMod.id(name),
				EntityType.Builder.of(factory, MobCategory.MISC)
						.sized(1.0f, 1.0f)
						.clientTrackingRange(8)
						.updateInterval(1)
						.fireImmune()
						.noSummon()
						.noSave()
						.build());
	}

	public static void init() {
		// Loads the class, which registers the entities above.
	}
}
