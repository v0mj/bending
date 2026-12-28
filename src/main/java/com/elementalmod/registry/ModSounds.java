package com.elementalmod.registry;

import com.elementalmod.ElementalMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Sound events. The audio files behind them are listed in assets/elementalmod/sounds.json. */
public final class ModSounds {
	public static final SoundEvent WATER_SHOT = register("water_shot");
	public static final SoundEvent WATER_HIT = register("water_hit");
	public static final SoundEvent WATER_GROW = register("water_grow");
	public static final SoundEvent WATER_GROWN = register("water_grown");
	public static final SoundEvent VINE_RISE = register("vine_rise");
	public static final SoundEvent VINE_GRAB = register("vine_grab");
	public static final SoundEvent PRISON_RISE = register("prison_rise");
	public static final SoundEvent PRISON_CLOSE = register("prison_close");
	public static final SoundEvent SURF_START = register("surf_start");
	public static final SoundEvent SURF_RIDE = register("surf_ride");
	public static final SoundEvent OCTOPUS_RISE = register("octopus_rise");
	public static final SoundEvent OCTOPUS_LASH = register("octopus_lash");
	public static final SoundEvent MIRROR_START = register("mirror_start");
	public static final SoundEvent FREEZE_START = register("freeze_start");
	public static final SoundEvent FREEZE_CATCH = register("freeze_catch");
	public static final SoundEvent FREEZE_SHATTER = register("freeze_shatter");
	public static final SoundEvent TIDAL_WALL_RISE = register("tidal_wall_rise");
	public static final SoundEvent TIDAL_WALL_ROLL = register("tidal_wall_roll");
	public static final SoundEvent WHALE_GATHER = register("whale_gather");
	public static final SoundEvent WHALE_RISE = register("whale_rise");
	public static final SoundEvent WHALE_SONG = register("whale_song");
	public static final SoundEvent WHALE_LAND = register("whale_land");
	public static final SoundEvent WIND_GROW = register("wind_grow");
	public static final SoundEvent WIND_GROWN = register("wind_grown");
	public static final SoundEvent HOMEWIND_THROW = register("homewind_throw");
	public static final SoundEvent HOMEWIND_HIT = register("homewind_hit");
	public static final SoundEvent HOMEWIND_CATCH = register("homewind_catch");
	public static final SoundEvent KITE_LIFT = register("kite_lift");
	public static final SoundEvent KITE_YANK = register("kite_yank");
	public static final SoundEvent KITE_LAND = register("kite_land");
	public static final SoundEvent SLIPSTREAM_OPEN = register("slipstream_open");
	public static final SoundEvent SLIPSTREAM_RIDE = register("slipstream_ride");
	public static final SoundEvent WHIRLBALL_START = register("whirlball_start");
	public static final SoundEvent WHIRLBALL_RIDE = register("whirlball_ride");
	public static final SoundEvent WHIRLBALL_END = register("whirlball_end");
	public static final SoundEvent STORM_EYE_START = register("storm_eye_start");
	public static final SoundEvent STORM_EYE_BLOW = register("storm_eye_blow");
	public static final SoundEvent STORM_EYE_CATCH = register("storm_eye_catch");
	public static final SoundEvent STORM_EYE_THROW = register("storm_eye_throw");
	public static final SoundEvent STORM_EYE_END = register("storm_eye_end");
	public static final SoundEvent BALLOON_PUMP = register("balloon_pump");
	public static final SoundEvent BALLOON_PRICK = register("balloon_prick");
	public static final SoundEvent BALLOON_FLY = register("balloon_fly");
	public static final SoundEvent BALLOON_BUMP = register("balloon_bump");
	public static final SoundEvent BALLOON_LAND = register("balloon_land");
	public static final SoundEvent DEAD_AIR_START = register("dead_air_start");
	public static final SoundEvent DEAD_AIR_END = register("dead_air_end");
	public static final SoundEvent PINBALL_SHOOT = register("pinball_shoot");
	public static final SoundEvent PINBALL_BOUNCE = register("pinball_bounce");
	public static final SoundEvent PINBALL_HIT = register("pinball_hit");
	public static final SoundEvent CLOUD_STEPS_START = register("cloud_steps_start");
	public static final SoundEvent CLOUD_STEP = register("cloud_step");
	public static final SoundEvent CLOUD_STEPS_END = register("cloud_steps_end");
	public static final SoundEvent VACUUM_CLAP = register("vacuum_clap");
	public static final SoundEvent VACUUM_PULL = register("vacuum_pull");
	public static final SoundEvent VACUUM_SLAM = register("vacuum_slam");
	public static final SoundEvent TORNADO_START = register("tornado_start");
	public static final SoundEvent TORNADO_BLOW = register("tornado_blow");
	public static final SoundEvent TORNADO_CATCH = register("tornado_catch");
	public static final SoundEvent TORNADO_WATER = register("tornado_water");
	public static final SoundEvent TORNADO_FIRE = register("tornado_fire");
	public static final SoundEvent TORNADO_FLING = register("tornado_fling");
	public static final SoundEvent TORNADO_END = register("tornado_end");
	public static final SoundEvent CLOUD_DRAGON_GATHER = register("cloud_dragon_gather");
	public static final SoundEvent CLOUD_DRAGON_ROAR = register("cloud_dragon_roar");
	public static final SoundEvent CLOUD_DRAGON_MOUNT = register("cloud_dragon_mount");
	public static final SoundEvent CLOUD_DRAGON_STRIKE = register("cloud_dragon_strike");
	public static final SoundEvent CLOUD_DRAGON_END = register("cloud_dragon_end");
	public static final SoundEvent FIRE_GROW = register("fire_grow");
	public static final SoundEvent FIRE_GROWN = register("fire_grown");
	public static final SoundEvent BLUE_FLAMES = register("blue_flames");
	public static final SoundEvent BLUE_FLAMES_END = register("blue_flames_end");
	public static final SoundEvent FLAME_FIST = register("flame_fist");
	public static final SoundEvent FLAME_KICK = register("flame_kick");
	public static final SoundEvent FLAME_FIST_HIT = register("flame_fist_hit");
	public static final SoundEvent DRAGON_BREATH_IN = register("dragon_breath_in");
	public static final SoundEvent DRAGON_BREATH = register("dragon_breath");
	public static final SoundEvent FIRE_WALL_RISE = register("fire_wall_rise");
	public static final SoundEvent FIRE_WALL_BURN = register("fire_wall_burn");
	public static final SoundEvent FIRE_WALL_BURST = register("fire_wall_burst");
	public static final SoundEvent FIRE_JETS_START = register("fire_jets_start");
	public static final SoundEvent FIRE_JETS_FLY = register("fire_jets_fly");
	public static final SoundEvent FIRE_JETS_END = register("fire_jets_end");
	public static final SoundEvent LITTLE_SUN_RISE = register("little_sun_rise");
	public static final SoundEvent LITTLE_SUN_THROW = register("little_sun_throw");
	public static final SoundEvent LITTLE_SUN_BURST = register("little_sun_burst");
	public static final SoundEvent SKILL_LEARN_FIRE = register("skill_learn_fire");
	public static final SoundEvent EARTH_GROW = register("earth_grow");
	public static final SoundEvent EARTH_GROWN = register("earth_grown");
	public static final SoundEvent BOULDER_RISE = register("boulder_rise");
	public static final SoundEvent BOULDER_PUNCH = register("boulder_punch");
	public static final SoundEvent BOULDER_LAND = register("boulder_land");
	public static final SoundEvent BOULDER_ROLL = register("boulder_roll");
	public static final SoundEvent BOULDER_HIT = register("boulder_hit");
	public static final SoundEvent BOULDER_SHATTER = register("boulder_shatter");
	public static final SoundEvent JAWS_RISE = register("jaws_rise");
	public static final SoundEvent JAWS_SHUT = register("jaws_shut");
	public static final SoundEvent JAWS_SINK = register("jaws_sink");
	public static final SoundEvent BULWARK_RISE = register("bulwark_rise");
	public static final SoundEvent BULWARK_BLOCK = register("bulwark_block");
	public static final SoundEvent BULWARK_KICK = register("bulwark_kick");
	public static final SoundEvent BULWARK_CRUMBLE = register("bulwark_crumble");
	public static final SoundEvent MOLE_DIVE = register("mole_dive");
	public static final SoundEvent MOLE_DIG = register("mole_dig");
	public static final SoundEvent MOLE_BURST = register("mole_burst");
	public static final SoundEvent TITAN_RISE = register("titan_rise");
	public static final SoundEvent TITAN_SWING = register("titan_swing");
	public static final SoundEvent TITAN_LAND = register("titan_land");
	public static final SoundEvent SKILL_LEARN_EARTH = register("skill_learn_earth");
	public static final SoundEvent LEVEL_UP = register("level_up");
	public static final SoundEvent SKILL_LEARN = register("skill_learn");
	public static final SoundEvent SKILL_LEARN_WIND = register("skill_learn_wind");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		ResourceLocation id = ElementalMod.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void init() {
		// Loads the class, which registers the sounds above.
	}
}
