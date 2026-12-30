package com.elementalmod.bending;

import com.elementalmod.ability.Art;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The skill trees, one for each element and each sub bending. They make bending better and never lock a move. What a skill of
 * water does is in BendingData, what one of wind, fire or earth does in the entity of its move. RETURNING_TIDE,
 * HEALING_SPRING, SECOND_WIND, RED_HARVEST and OVERLOAD are in BendingManager, the ones about heat in Heat, ROOTED in Ground,
 * NIGHT_BLOOD and IRON_BLOOD in Blood, FIRST_CHARGE in Lightning. All trees have the same number of skills.
 */
public enum Skill {
	WATER_SENSE(Branch.SPRING, 0, 1, null),

	LIGHT_TOUCH(Branch.FLOW, 1, 1, WATER_SENSE),
	GLIDE(Branch.FLOW, 2, 2, LIGHT_TOUCH),
	LONG_EMBRACE(Branch.FLOW, 3, 2, GLIDE),
	ONE_WITH_WATER(Branch.FLOW, 4, 3, LONG_EMBRACE),
	RIP_CURRENT(Branch.FLOW, 5, 3, ONE_WITH_WATER),

	DEEP_BREATH(Branch.SPRING, 1, 1, WATER_SENSE),
	MORNING_DEW(Branch.SPRING, 2, 2, DEEP_BREATH),
	WELLSPRING(Branch.SPRING, 3, 2, MORNING_DEW),
	BOTTOMLESS(Branch.SPRING, 4, 3, WELLSPRING),
	HEALING_SPRING(Branch.SPRING, 5, 3, BOTTOMLESS),

	QUICK_HANDS(Branch.RHYTHM, 1, 1, WATER_SENSE),
	SWIFT_CURRENT(Branch.RHYTHM, 2, 2, QUICK_HANDS),
	RETURNING_TIDE(Branch.RHYTHM, 3, 2, SWIFT_CURRENT),
	PERFECT_RHYTHM(Branch.RHYTHM, 4, 3, RETURNING_TIDE),
	LONG_ARMS(Branch.RHYTHM, 5, 3, PERFECT_RHYTHM),

	FIRST_BREEZE(Branch.BREATH, 0, 1, null),

	TAILWIND(Branch.DRIFT, 1, 1, FIRST_BREEZE),
	FEATHER_FALL(Branch.DRIFT, 2, 2, TAILWIND),
	HIGH_HOP(Branch.DRIFT, 3, 2, FEATHER_FALL),
	SKY_STEP(Branch.DRIFT, 4, 3, HIGH_HOP),
	BOWL_OVER(Branch.DRIFT, 5, 3, SKY_STEP),

	WIDE_EYE(Branch.STILLNESS, 1, 1, FIRST_BREEZE),
	SLINGSHOT(Branch.STILLNESS, 2, 2, WIDE_EYE),
	LONG_SILENCE(Branch.STILLNESS, 3, 2, SLINGSHOT),
	DEEP_SILENCE(Branch.STILLNESS, 4, 3, LONG_SILENCE),
	STORM_WALL(Branch.STILLNESS, 5, 3, DEEP_SILENCE),

	LONG_BREATH(Branch.BREATH, 1, 1, FIRST_BREEZE),
	QUICK_BREATH(Branch.BREATH, 2, 2, LONG_BREATH),
	HOT_AIR(Branch.BREATH, 3, 2, QUICK_BREATH),
	SECOND_WIND(Branch.BREATH, 4, 3, HOT_AIR),
	CRASH_LANDING(Branch.BREATH, 5, 3, SECOND_WIND),

	FIRST_SPARK(Branch.STRIKE, 0, 1, null),

	KINDLING(Branch.HEARTH, 1, 1, FIRST_SPARK),
	SLOW_BURN(Branch.HEARTH, 2, 2, KINDLING),
	LONG_BLAZE(Branch.HEARTH, 3, 2, SLOW_BURN),
	WARM_BLOOD(Branch.HEARTH, 4, 3, LONG_BLAZE),
	REKINDLE(Branch.HEARTH, 5, 3, WARM_BLOOD),

	QUICK_SPARK(Branch.STRIKE, 1, 1, FIRST_SPARK),
	LONG_REACH(Branch.STRIKE, 2, 2, QUICK_SPARK),
	DEEP_LUNGS(Branch.STRIKE, 3, 2, LONG_REACH),
	FLASH_FIRE(Branch.STRIKE, 4, 3, DEEP_LUNGS),
	POWDER_KICK(Branch.STRIKE, 5, 3, FLASH_FIRE),

	AFTERBURNER(Branch.BLAZE, 1, 1, FIRST_SPARK),
	WIDE_FLAMES(Branch.BLAZE, 2, 2, AFTERBURNER),
	MORE_FUEL(Branch.BLAZE, 3, 2, WIDE_FLAMES),
	QUICK_WINGS(Branch.BLAZE, 4, 3, MORE_FUEL),
	CORONA(Branch.BLAZE, 5, 3, QUICK_WINGS),

	FIRM_STANCE(Branch.WALL, 0, 1, null),

	HEAVY_HANDS(Branch.ROCK, 1, 1, FIRM_STANCE),
	QUICK_DIG(Branch.ROCK, 2, 2, HEAVY_HANDS),
	SPLINTERS(Branch.ROCK, 3, 2, QUICK_DIG),
	LANDSLIDE(Branch.ROCK, 4, 3, SPLINTERS),
	SECOND_BLOW(Branch.ROCK, 5, 3, LANDSLIDE),

	THICK_WALL(Branch.WALL, 1, 1, FIRM_STANCE),
	QUICK_STONE(Branch.WALL, 2, 2, THICK_WALL),
	TIGHT_GRIP(Branch.WALL, 3, 2, QUICK_STONE),
	WIDE_WALL(Branch.WALL, 4, 3, TIGHT_GRIP),
	SECOND_BITE(Branch.WALL, 5, 3, WIDE_WALL),

	SWIFT_DIGGER(Branch.DEEP, 1, 1, FIRM_STANCE),
	LONG_DIG(Branch.DEEP, 2, 2, SWIFT_DIGGER),
	STONE_SKIN(Branch.DEEP, 3, 2, LONG_DIG),
	EARTHQUAKE(Branch.DEEP, 4, 3, STONE_SKIN),
	ROOTED(Branch.DEEP, 5, 3, EARTHQUAKE),

	FIRST_DROP(Branch.GRIP, 0, 1, null),

	THIN_BLOOD(Branch.VEIN, 1, 1, FIRST_DROP),
	QUICK_PULSE(Branch.VEIN, 2, 2, THIN_BLOOD),
	NIGHT_BLOOD(Branch.VEIN, 3, 2, QUICK_PULSE),
	RACING_HEART(Branch.VEIN, 4, 3, NIGHT_BLOOD),
	RED_HARVEST(Branch.VEIN, 5, 3, RACING_HEART),

	TIGHT_STRINGS(Branch.GRIP, 1, 1, FIRST_DROP),
	LONG_STRINGS(Branch.GRIP, 2, 2, TIGHT_STRINGS),
	CRUEL_HANDS(Branch.GRIP, 3, 2, LONG_STRINGS),
	CRUSHING_FIST(Branch.GRIP, 4, 3, CRUEL_HANDS),
	BURST_VESSEL(Branch.GRIP, 5, 3, CRUSHING_FIST),

	DEEP_DRAUGHT(Branch.THIRST, 1, 1, FIRST_DROP),
	RICH_BLOOD(Branch.THIRST, 2, 2, DEEP_DRAUGHT),
	LONG_THORNS(Branch.THIRST, 3, 2, RICH_BLOOD),
	LONG_NIGHT(Branch.THIRST, 4, 3, LONG_THORNS),
	IRON_BLOOD(Branch.THIRST, 5, 3, LONG_NIGHT),

	FIRST_CHARGE(Branch.STORM, 0, 1, null),

	FAR_FLASH(Branch.SPEED, 1, 1, FIRST_CHARGE),
	QUICK_CHARGE(Branch.SPEED, 2, 2, FAR_FLASH),
	HOT_TRAIL(Branch.SPEED, 3, 2, QUICK_CHARGE),
	QUICK_NERVES(Branch.SPEED, 4, 3, HOT_TRAIL),
	TWIN_FLASH(Branch.SPEED, 5, 3, QUICK_NERVES),

	CONDUCTOR(Branch.STORM, 1, 1, FIRST_CHARGE),
	SHORT_FUSE(Branch.STORM, 2, 2, CONDUCTOR),
	LONG_ARC(Branch.STORM, 3, 2, SHORT_FUSE),
	HEAVY_CLOUDS(Branch.STORM, 4, 3, LONG_ARC),
	OVERLOAD(Branch.STORM, 5, 3, HEAVY_CLOUDS),

	OPEN_PALM(Branch.CIRCUIT, 1, 1, FIRST_CHARGE),
	LONG_GLOW(Branch.CIRCUIT, 2, 2, OPEN_PALM),
	RETURN_STROKE(Branch.CIRCUIT, 3, 2, LONG_GLOW),
	WIDE_FIELD(Branch.CIRCUIT, 4, 3, RETURN_STROKE),
	LIVING_BATTERY(Branch.CIRCUIT, 5, 3, WIDE_FIELD),

	FIRST_NOTE(Branch.TEMPO, 0, 1, null),

	LOUD_SNAP(Branch.VOICE, 1, 1, FIRST_NOTE),
	WARM_UP(Branch.VOICE, 2, 2, LOUD_SNAP),
	FULL_VOICE(Branch.VOICE, 3, 2, WARM_UP),
	BREAKING_POINT(Branch.VOICE, 4, 3, FULL_VOICE),
	CANON(Branch.VOICE, 5, 3, BREAKING_POINT),

	QUICK_STEP(Branch.TEMPO, 1, 1, FIRST_NOTE),
	UPBEAT(Branch.TEMPO, 2, 2, QUICK_STEP),
	WIDE_BOOM(Branch.TEMPO, 3, 2, UPBEAT),
	ALLEGRO(Branch.TEMPO, 4, 3, WIDE_BOOM),
	ENCORE(Branch.TEMPO, 5, 3, ALLEGRO),

	LONG_HUM(Branch.MELODY, 1, 1, FIRST_NOTE),
	STUCK_TUNE(Branch.MELODY, 2, 2, LONG_HUM),
	FADING_NOTE(Branch.MELODY, 3, 2, STUCK_TUNE),
	FOURTH_BELL(Branch.MELODY, 4, 3, FADING_NOTE),
	CATCHY(Branch.MELODY, 5, 3, FOURTH_BELL),

	MOLTEN_CORE(Branch.RIVER, 0, 1, null),

	HEAVY_MAGMA(Branch.MAGMA, 1, 1, MOLTEN_CORE),
	QUICK_MELT(Branch.MAGMA, 2, 2, HEAVY_MAGMA),
	STICKY_LAVA(Branch.MAGMA, 3, 2, QUICK_MELT),
	CLUSTER(Branch.MAGMA, 4, 3, STICKY_LAVA),
	CHAIN_ERUPTION(Branch.MAGMA, 5, 3, CLUSTER),

	FAST_FLOW(Branch.RIVER, 1, 1, MOLTEN_CORE),
	WARM_STONE(Branch.RIVER, 2, 2, FAST_FLOW),
	BURNING_WAKE(Branch.RIVER, 3, 2, WARM_STONE),
	RESTLESS_EARTH(Branch.RIVER, 4, 3, BURNING_WAKE),
	BREAKING_WAVE(Branch.RIVER, 5, 3, RESTLESS_EARTH),

	THICK_CRUST(Branch.OBSIDIAN, 1, 1, MOLTEN_CORE),
	SHARP_GLASS(Branch.OBSIDIAN, 2, 2, THICK_CRUST),
	WIDE_POOL(Branch.OBSIDIAN, 3, 2, SHARP_GLASS),
	SLOW_COOLING(Branch.OBSIDIAN, 4, 3, WIDE_POOL),
	LAST_GASP(Branch.OBSIDIAN, 5, 3, SLOW_COOLING),

	FIRST_STROKE(Branch.BEASTS, 0, 1, null),

	BROAD_BRUSH(Branch.BRUSH, 1, 1, FIRST_STROKE),
	FAST_HAND(Branch.BRUSH, 2, 2, BROAD_BRUSH),
	DEEP_BLACK(Branch.BRUSH, 3, 2, FAST_HAND),
	WET_BRUSH(Branch.BRUSH, 4, 3, DEEP_BLACK),
	DOUBLE_STROKE(Branch.BRUSH, 5, 3, WET_BRUSH),

	SHARP_CLAWS(Branch.BEASTS, 1, 1, FIRST_STROKE),
	FULL_FLOCK(Branch.BEASTS, 2, 2, SHARP_CLAWS),
	SWIFT_PAWS(Branch.BEASTS, 3, 2, FULL_FLOCK),
	STEEP_PEAKS(Branch.BEASTS, 4, 3, SWIFT_PAWS),
	TIGER_TWINS(Branch.BEASTS, 5, 3, STEEP_PEAKS),

	STRONG_PAPER(Branch.PAPER, 1, 1, FIRST_STROKE),
	SMOOTH_INK(Branch.PAPER, 2, 2, STRONG_PAPER),
	DEEP_WELL(Branch.PAPER, 3, 2, SMOOTH_INK),
	PITCH_BLACK(Branch.PAPER, 4, 3, DEEP_WELL),
	BLANK_PAGE(Branch.PAPER, 5, 3, PITCH_BLACK),

	FIRST_SHADE(Branch.HIDING, 0, 1, null),

	SHARP_DARK(Branch.CLAWS, 1, 1, FIRST_SHADE),
	LONG_SPIKES(Branch.CLAWS, 2, 2, SHARP_DARK),
	GROWING_DARK(Branch.CLAWS, 3, 2, LONG_SPIKES),
	BIG_FISTS(Branch.CLAWS, 4, 3, GROWING_DARK),
	CROSS_CUT(Branch.CLAWS, 5, 3, BIG_FISTS),

	LONG_FADE(Branch.HIDING, 1, 1, FIRST_SHADE),
	QUICK_SHADE(Branch.HIDING, 2, 2, LONG_FADE),
	FAR_STEP(Branch.HIDING, 3, 2, QUICK_SHADE),
	DEEP_DIVE(Branch.HIDING, 4, 3, FAR_STEP),
	AMBUSH(Branch.HIDING, 5, 3, DEEP_DIVE),

	PITCH_DARK(Branch.NIGHT, 1, 1, FIRST_SHADE),
	MORE_HANDS(Branch.NIGHT, 2, 2, PITCH_DARK),
	LONG_SHADOW(Branch.NIGHT, 3, 2, MORE_HANDS),
	WIDE_NIGHT(Branch.NIGHT, 4, 3, LONG_SHADOW),
	SHADOW_FEAST(Branch.NIGHT, 5, 3, WIDE_NIGHT),

	FIRST_TICK(Branch.STILLSTAND, 0, 1, null),

	SHARP_HAND(Branch.HANDS, 1, 1, FIRST_TICK),
	LONG_SWEEP(Branch.HANDS, 2, 2, SHARP_HAND),
	WINDING(Branch.HANDS, 3, 2, LONG_SWEEP),
	LOUD_ECHO(Branch.HANDS, 4, 3, WINDING),
	ONCE_MORE(Branch.HANDS, 5, 3, LOUD_ECHO),

	LONG_PAUSE(Branch.STILLSTAND, 1, 1, FIRST_TICK),
	WIDE_ZONE(Branch.STILLSTAND, 2, 2, LONG_PAUSE),
	INTEREST(Branch.STILLSTAND, 3, 2, WIDE_ZONE),
	LONG_STOP(Branch.STILLSTAND, 4, 3, INTEREST),
	DOUBLE_PAUSE(Branch.STILLSTAND, 5, 3, LONG_STOP),

	FAST_CLOCK(Branch.HASTE, 1, 1, FIRST_TICK),
	QUICK_TICK(Branch.HASTE, 2, 2, FAST_CLOCK),
	FAR_BACK(Branch.HASTE, 3, 2, QUICK_TICK),
	LONG_FORWARD(Branch.HASTE, 4, 3, FAR_BACK),
	LAST_SECOND(Branch.HASTE, 5, 3, LONG_FORWARD);

	/** The highest tier, at the end of each branch. */
	public static final int LAST_TIER = 5;
	/** Points needed to learn everything of one tree. Every tree costs the same. */
	public static final int TREE_COST = of(Element.WATER).stream().mapToInt(Skill::cost).sum();
	public static final StreamCodec<ByteBuf, Skill> STREAM_CODEC =
			ByteBufCodecs.VAR_INT.map(index -> values()[index], Skill::ordinal);

	private final Branch branch;
	private final int tier;
	private final int cost;
	@Nullable
	private final Skill parent;

	Skill(Branch branch, int tier, int cost, @Nullable Skill parent) {
		this.branch = branch;
		this.tier = tier;
		this.cost = cost;
		this.parent = parent;
	}

	/** The tree of an element or a sub bending, from the root outward. */
	public static List<Skill> of(Art art) {
		return Arrays.stream(values()).filter(skill -> skill.art() == art).toList();
	}

	/** Whose tree it is in. */
	public Art art() {
		return branch.art;
	}

	/** Name in save files, translation keys and textures. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Branch branch() {
		return branch;
	}

	/** Steps from the root, which is tier 0. */
	public int tier() {
		return tier;
	}

	/** Skill points. One level gives one point. */
	public int cost() {
		return cost;
	}

	/** The skill that has to be learned first. */
	@Nullable
	public Skill parent() {
		return parent;
	}

	/**
	 * Three for each tree. Water: less water per move, more water, and less waiting. Wind: the ball of air,
	 * the shield and the silence, and the balloon with less waiting. Fire: heat and what it is good for, fists and
	 * breath with less waiting, and the jets, the wall, the Phoenix and the whip. Earth: the boulder and the hand, the wall
	 * and the jaws with less waiting, and the mole with everything that keeps the bender alive. Blood: cost and waiting, holding
	 * others, and drinking. Lightning: Flash and speed, bolts and storms, and what circles and comes back.
	 * Sound: Snap and the shout, the run with less waiting, and everything that hums and rings.
	 * Lava: bombs, the ride with less waiting, and everything that hardens, with the volcano.
	 * Ink: the brush with less waiting, everything painted that comes alive, and paper, the slide and the ink itself.
	 * Shadow: claws, spikes and fists, hiding with less waiting, and the dark with everything that lives in it.
	 * Time: hands of clocks and the echo, everything that stands still, and everything that is fast or goes back, with less waiting.
	 */
	public enum Branch {
		FLOW(Element.WATER, 0), SPRING(Element.WATER, 1), RHYTHM(Element.WATER, 2),
		DRIFT(Element.WIND, 0), STILLNESS(Element.WIND, 1), BREATH(Element.WIND, 2),
		HEARTH(Element.FIRE, 0), STRIKE(Element.FIRE, 1), BLAZE(Element.FIRE, 2),
		ROCK(Element.EARTH, 0), WALL(Element.EARTH, 1), DEEP(Element.EARTH, 2),
		VEIN(SubBending.BLOOD, 0), GRIP(SubBending.BLOOD, 1), THIRST(SubBending.BLOOD, 2),
		SPEED(SubBending.LIGHTNING, 0), STORM(SubBending.LIGHTNING, 1), CIRCUIT(SubBending.LIGHTNING, 2),
		VOICE(SubBending.SOUND, 0), TEMPO(SubBending.SOUND, 1), MELODY(SubBending.SOUND, 2),
		MAGMA(SubBending.LAVA, 0), RIVER(SubBending.LAVA, 1), OBSIDIAN(SubBending.LAVA, 2),
		BRUSH(Element.INK, 0), BEASTS(Element.INK, 1), PAPER(Element.INK, 2),
		CLAWS(Element.SHADOW, 0), HIDING(Element.SHADOW, 1), NIGHT(Element.SHADOW, 2),
		HANDS(Element.TIME, 0), STILLSTAND(Element.TIME, 1), HASTE(Element.TIME, 2);

		private final Art art;
		private final int place;

		Branch(Art art, int place) {
			this.art = art;
			this.place = place;
		}

		/** Which of the three it is, 0 to 2. */
		public int place() {
			return place;
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
