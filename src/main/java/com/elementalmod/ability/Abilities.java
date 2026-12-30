package com.elementalmod.ability;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.blood.BloodMoonAbility;
import com.elementalmod.ability.blood.HeartstopAbility;
import com.elementalmod.ability.blood.PuppetAbility;
import com.elementalmod.ability.blood.RedThornsAbility;
import com.elementalmod.ability.blood.TransfusionAbility;
import com.elementalmod.ability.earth.BoulderAbility;
import com.elementalmod.ability.earth.BulwarkAbility;
import com.elementalmod.ability.earth.FissureAbility;
import com.elementalmod.ability.earth.GolemAbility;
import com.elementalmod.ability.earth.LaunchPadAbility;
import com.elementalmod.ability.earth.MoleAbility;
import com.elementalmod.ability.earth.StoneArmorAbility;
import com.elementalmod.ability.earth.StoneJawsAbility;
import com.elementalmod.ability.earth.TitanHandAbility;
import com.elementalmod.ability.fire.DragonBreathAbility;
import com.elementalmod.ability.fire.FireDanceAbility;
import com.elementalmod.ability.fire.FireJetsAbility;
import com.elementalmod.ability.fire.FireWallAbility;
import com.elementalmod.ability.fire.FireWhipAbility;
import com.elementalmod.ability.fire.FirefliesAbility;
import com.elementalmod.ability.fire.FlameFistsAbility;
import com.elementalmod.ability.fire.HotPotatoAbility;
import com.elementalmod.ability.fire.PhoenixAbility;
import com.elementalmod.ability.ink.BlackoutAbility;
import com.elementalmod.ability.ink.CranesAbility;
import com.elementalmod.ability.ink.InkSlideAbility;
import com.elementalmod.ability.ink.InkTigerAbility;
import com.elementalmod.ability.ink.InkwellAbility;
import com.elementalmod.ability.ink.LivingPaintingAbility;
import com.elementalmod.ability.ink.PaperPunchAbility;
import com.elementalmod.ability.ink.PaperScreenAbility;
import com.elementalmod.ability.ink.SealAbility;
import com.elementalmod.ability.lava.FloorIsLavaAbility;
import com.elementalmod.ability.lava.LavaSurfAbility;
import com.elementalmod.ability.lava.MagmaBombAbility;
import com.elementalmod.ability.lava.ObsidianAbility;
import com.elementalmod.ability.lava.VolcanoAbility;
import com.elementalmod.ability.lightning.BallLightningAbility;
import com.elementalmod.ability.lightning.FlashAbility;
import com.elementalmod.ability.lightning.RedirectAbility;
import com.elementalmod.ability.lightning.ThunderboltAbility;
import com.elementalmod.ability.lightning.ThunderstormAbility;
import com.elementalmod.ability.shadow.FadeAbility;
import com.elementalmod.ability.shadow.NightfallAbility;
import com.elementalmod.ability.shadow.ShadowClawsAbility;
import com.elementalmod.ability.shadow.ShadowDiveAbility;
import com.elementalmod.ability.shadow.ShadowGiantAbility;
import com.elementalmod.ability.shadow.ShadowHandsAbility;
import com.elementalmod.ability.shadow.ShadowRipAbility;
import com.elementalmod.ability.shadow.ShadowSpikesAbility;
import com.elementalmod.ability.shadow.ShadowStepAbility;
import com.elementalmod.ability.sound.EarwormAbility;
import com.elementalmod.ability.sound.GreatBellAbility;
import com.elementalmod.ability.sound.HumAbility;
import com.elementalmod.ability.sound.SnapAbility;
import com.elementalmod.ability.sound.SoundBarrierAbility;
import com.elementalmod.ability.time.ClockFaceAbility;
import com.elementalmod.ability.time.ClockRideAbility;
import com.elementalmod.ability.time.FastForwardAbility;
import com.elementalmod.ability.time.PastSelfAbility;
import com.elementalmod.ability.time.PauseAbility;
import com.elementalmod.ability.time.RewindAbility;
import com.elementalmod.ability.time.SecondHandAbility;
import com.elementalmod.ability.time.SlowZoneAbility;
import com.elementalmod.ability.time.TimeStopAbility;
import com.elementalmod.ability.water.MirrorAbility;
import com.elementalmod.ability.water.OctopusAbility;
import com.elementalmod.ability.water.TentaclesAbility;
import com.elementalmod.ability.water.TidalWallAbility;
import com.elementalmod.ability.water.UndertowAbility;
import com.elementalmod.ability.water.WaterPrisonAbility;
import com.elementalmod.ability.water.WaterShotAbility;
import com.elementalmod.ability.water.WaterSurfAbility;
import com.elementalmod.ability.water.WhaleAbility;
import com.elementalmod.ability.wind.BalloonAbility;
import com.elementalmod.ability.wind.CloudDragonAbility;
import com.elementalmod.ability.wind.CloudStepsAbility;
import com.elementalmod.ability.wind.DeadAirAbility;
import com.elementalmod.ability.wind.PinballAbility;
import com.elementalmod.ability.wind.StormEyeAbility;
import com.elementalmod.ability.wind.TornadoAbility;
import com.elementalmod.ability.wind.WhirlballAbility;
import com.elementalmod.ability.wind.WindTunnelAbility;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every move in the mod. To add one, write an Ability subclass and register it here. */
public final class Abilities {
	private static final Map<ResourceLocation, Ability> BY_ID = new LinkedHashMap<>();

	public static final Ability WATER_SHOT = register(new WaterShotAbility(ElementalMod.id("water_shot")));
	public static final Ability UNDERTOW = register(new UndertowAbility(ElementalMod.id("undertow")));
	public static final Ability WATER_PRISON = register(new WaterPrisonAbility(ElementalMod.id("water_prison")));
	public static final Ability WATER_SURF = register(new WaterSurfAbility(ElementalMod.id("water_surf")));
	public static final Ability OCTOPUS = register(new OctopusAbility(ElementalMod.id("octopus")));
	public static final Ability TENTACLES = register(new TentaclesAbility(ElementalMod.id("tentacles")));
	public static final Ability MIRROR = register(new MirrorAbility(ElementalMod.id("mirror")));
	// Freeze is taken out. Ice would be a sub bending of its own.
	public static final Ability TIDAL_WALL = register(new TidalWallAbility(ElementalMod.id("tidal_wall")));
	public static final Ability WHALE = register(new WhaleAbility(ElementalMod.id("whale")));

	// Blood, the sub bending of water. These have slots of their own.
	public static final Ability RED_THORNS = register(new RedThornsAbility(ElementalMod.id("red_thorns")));
	public static final Ability PUPPET = register(new PuppetAbility(ElementalMod.id("puppet")));
	public static final Ability HEARTSTOP = register(new HeartstopAbility(ElementalMod.id("heartstop")));
	public static final Ability TRANSFUSION = register(new TransfusionAbility(ElementalMod.id("transfusion")));
	public static final Ability BLOOD_MOON = register(new BloodMoonAbility(ElementalMod.id("blood_moon")));

	// Homewind, Kite and Vacuum are taken out for now. Registering them here brings them back.
	public static final Ability WHIRLBALL = register(new WhirlballAbility(ElementalMod.id("whirlball")));
	public static final Ability STORM_EYE = register(new StormEyeAbility(ElementalMod.id("storm_eye")));
	public static final Ability BALLOON = register(new BalloonAbility(ElementalMod.id("balloon")));
	public static final Ability DEAD_AIR = register(new DeadAirAbility(ElementalMod.id("dead_air")));
	public static final Ability PINBALL = register(new PinballAbility(ElementalMod.id("pinball")));
	public static final Ability CLOUD_STEPS = register(new CloudStepsAbility(ElementalMod.id("cloud_steps")));
	public static final Ability WIND_TUNNEL = register(new WindTunnelAbility(ElementalMod.id("wind_tunnel")));
	public static final Ability TORNADO = register(new TornadoAbility(ElementalMod.id("tornado")));
	public static final Ability CLOUD_DRAGON = register(new CloudDragonAbility(ElementalMod.id("cloud_dragon")));

	// Sound, the sub bending of wind.
	public static final Ability SNAP = register(new SnapAbility(ElementalMod.id("snap")));
	public static final Ability SOUND_BARRIER = register(new SoundBarrierAbility(ElementalMod.id("sound_barrier")));
	public static final Ability HUM = register(new HumAbility(ElementalMod.id("hum")));
	public static final Ability EARWORM = register(new EarwormAbility(ElementalMod.id("earworm")));
	public static final Ability GREAT_BELL = register(new GreatBellAbility(ElementalMod.id("great_bell")));

	// Little Sun is taken out: together with the Phoenix it was too strong.
	public static final Ability FLAME_FISTS = register(new FlameFistsAbility(ElementalMod.id("flame_fists")));
	public static final Ability DRAGON_BREATH = register(new DragonBreathAbility(ElementalMod.id("dragon_breath")));
	public static final Ability FIRE_WALL = register(new FireWallAbility(ElementalMod.id("fire_wall")));
	public static final Ability FIRE_JETS = register(new FireJetsAbility(ElementalMod.id("fire_jets")));
	public static final Ability HOT_POTATO = register(new HotPotatoAbility(ElementalMod.id("hot_potato")));
	public static final Ability FIREFLIES = register(new FirefliesAbility(ElementalMod.id("fireflies")));
	public static final Ability PHOENIX = register(new PhoenixAbility(ElementalMod.id("phoenix")));
	public static final Ability FIRE_WHIP = register(new FireWhipAbility(ElementalMod.id("fire_whip")));
	public static final Ability FIRE_DANCE = register(new FireDanceAbility(ElementalMod.id("fire_dance")));

	// Lightning, the sub bending of fire.
	public static final Ability THUNDERBOLT = register(new ThunderboltAbility(ElementalMod.id("thunderbolt")));
	public static final Ability FLASH = register(new FlashAbility(ElementalMod.id("flash")));
	public static final Ability REDIRECT = register(new RedirectAbility(ElementalMod.id("redirect")));
	public static final Ability BALL_LIGHTNING = register(new BallLightningAbility(ElementalMod.id("ball_lightning")));
	public static final Ability THUNDERSTORM = register(new ThunderstormAbility(ElementalMod.id("thunderstorm")));

	public static final Ability BOULDER = register(new BoulderAbility(ElementalMod.id("boulder")));
	public static final Ability STONE_JAWS = register(new StoneJawsAbility(ElementalMod.id("stone_jaws")));
	public static final Ability BULWARK = register(new BulwarkAbility(ElementalMod.id("bulwark")));
	public static final Ability MOLE = register(new MoleAbility(ElementalMod.id("mole")));
	public static final Ability TITAN_HAND = register(new TitanHandAbility(ElementalMod.id("titan_hand")));
	public static final Ability LAUNCH_PAD = register(new LaunchPadAbility(ElementalMod.id("launch_pad")));
	public static final Ability FISSURE = register(new FissureAbility(ElementalMod.id("fissure")));
	public static final Ability STONE_ARMOR = register(new StoneArmorAbility(ElementalMod.id("stone_armor")));
	public static final Ability GOLEM = register(new GolemAbility(ElementalMod.id("golem")));

	// Lava, the sub bending of earth.
	public static final Ability MAGMA_BOMB = register(new MagmaBombAbility(ElementalMod.id("magma_bomb")));
	public static final Ability LAVA_SURF = register(new LavaSurfAbility(ElementalMod.id("lava_surf")));
	public static final Ability OBSIDIAN = register(new ObsidianAbility(ElementalMod.id("obsidian")));
	public static final Ability FLOOR_IS_LAVA = register(new FloorIsLavaAbility(ElementalMod.id("floor_is_lava")));
	public static final Ability VOLCANO = register(new VolcanoAbility(ElementalMod.id("volcano")));

	// The nine slots of ink.
	public static final Ability PAPER_PUNCH = register(new PaperPunchAbility(ElementalMod.id("paper_punch")));
	public static final Ability INK_TIGER = register(new InkTigerAbility(ElementalMod.id("ink_tiger")));
	public static final Ability PAPER_SCREEN = register(new PaperScreenAbility(ElementalMod.id("paper_screen")));
	public static final Ability INK_SLIDE = register(new InkSlideAbility(ElementalMod.id("ink_slide")));
	public static final Ability BLACKOUT = register(new BlackoutAbility(ElementalMod.id("blackout")));
	public static final Ability CRANES = register(new CranesAbility(ElementalMod.id("cranes")));
	public static final Ability INKWELL = register(new InkwellAbility(ElementalMod.id("inkwell")));
	public static final Ability SEAL = register(new SealAbility(ElementalMod.id("seal")));
	public static final Ability LIVING_PAINTING = register(new LivingPaintingAbility(ElementalMod.id("living_painting")));

	// The nine slots of shadow.
	public static final Ability SHADOW_CLAWS = register(new ShadowClawsAbility(ElementalMod.id("shadow_claws")));
	public static final Ability SHADOW_SPIKES = register(new ShadowSpikesAbility(ElementalMod.id("shadow_spikes")));
	public static final Ability FADE = register(new FadeAbility(ElementalMod.id("fade")));
	public static final Ability SHADOW_DIVE = register(new ShadowDiveAbility(ElementalMod.id("shadow_dive")));
	public static final Ability SHADOW_STEP = register(new ShadowStepAbility(ElementalMod.id("shadow_step")));
	public static final Ability SHADOW_HANDS = register(new ShadowHandsAbility(ElementalMod.id("shadow_hands")));
	public static final Ability SHADOW_RIP = register(new ShadowRipAbility(ElementalMod.id("shadow_rip")));
	public static final Ability NIGHTFALL = register(new NightfallAbility(ElementalMod.id("nightfall")));
	public static final Ability SHADOW_GIANT = register(new ShadowGiantAbility(ElementalMod.id("shadow_giant")));

	// The nine slots of time.
	public static final Ability SECOND_HAND = register(new SecondHandAbility(ElementalMod.id("second_hand")));
	public static final Ability PAUSE = register(new PauseAbility(ElementalMod.id("pause")));
	public static final Ability SLOW_ZONE = register(new SlowZoneAbility(ElementalMod.id("slow_zone")));
	public static final Ability CLOCK_RIDE = register(new ClockRideAbility(ElementalMod.id("clock_ride")));
	public static final Ability REWIND = register(new RewindAbility(ElementalMod.id("rewind")));
	public static final Ability FAST_FORWARD = register(new FastForwardAbility(ElementalMod.id("fast_forward")));
	public static final Ability CLOCK_FACE = register(new ClockFaceAbility(ElementalMod.id("clock_face")));
	public static final Ability PAST_SELF = register(new PastSelfAbility(ElementalMod.id("past_self")));
	public static final Ability TIME_STOP = register(new TimeStopAbility(ElementalMod.id("time_stop")));

	private Abilities() {
	}

	private static Ability register(Ability ability) {
		if (BY_ID.putIfAbsent(ability.id(), ability) != null) {
			throw new IllegalStateException("Duplicate ability id: " + ability.id());
		}
		return ability;
	}

	@Nullable
	public static Ability get(ResourceLocation id) {
		return BY_ID.get(id);
	}

	public static Collection<Ability> all() {
		return Collections.unmodifiableCollection(BY_ID.values());
	}

	/** The moves of one element, in the order of their slots. Those of its sub bending are not among them. */
	public static List<Ability> of(Element element) {
		return BY_ID.values().stream().filter(ability -> ability.element() == element && ability.sub() == null).toList();
	}

	/** The moves of a sub bending, in the order of their slots. */
	public static List<Ability> of(SubBending sub) {
		return BY_ID.values().stream().filter(ability -> ability.sub() == sub).toList();
	}

	public static void init() {
		// Loads the class, which registers the abilities above.
	}
}
