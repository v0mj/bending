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
