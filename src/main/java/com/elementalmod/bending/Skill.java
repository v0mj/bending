package com.elementalmod.bending;

import com.elementalmod.ability.Element;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The skill trees, one for each element. They make bending better and never lock a move. What a skill of
 * water does is in BendingData, what one of wind or fire does in the entity of its move. RETURNING_TIDE,
 * HEALING_SPRING and SECOND_WIND are in BendingManager, the ones about heat in Heat. All trees have the
 * same number of skills.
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
	BLUE_HEART(Branch.HEARTH, 3, 2, SLOW_BURN),
	WARM_BLOOD(Branch.HEARTH, 4, 3, BLUE_HEART),
	REKINDLE(Branch.HEARTH, 5, 3, WARM_BLOOD),

	QUICK_SPARK(Branch.STRIKE, 1, 1, FIRST_SPARK),
	LONG_REACH(Branch.STRIKE, 2, 2, QUICK_SPARK),
	DEEP_LUNGS(Branch.STRIKE, 3, 2, LONG_REACH),
	FLASH_FIRE(Branch.STRIKE, 4, 3, DEEP_LUNGS),
	POWDER_KICK(Branch.STRIKE, 5, 3, FLASH_FIRE),

	AFTERBURNER(Branch.BLAZE, 1, 1, FIRST_SPARK),
	WIDE_FLAMES(Branch.BLAZE, 2, 2, AFTERBURNER),
	MORE_FUEL(Branch.BLAZE, 3, 2, WIDE_FLAMES),
	QUICK_SUNRISE(Branch.BLAZE, 4, 3, MORE_FUEL),
	CORONA(Branch.BLAZE, 5, 3, QUICK_SUNRISE);

	/** The highest tier, at the end of each branch. */
	public static final int LAST_TIER = 5;
	/** Points needed to learn everything of one element. Every tree costs the same. */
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

	/** The tree of an element, from the root outward. */
	public static List<Skill> of(Element element) {
		return Arrays.stream(values()).filter(skill -> skill.element() == element).toList();
	}

	/** Whose tree it is in. */
	public Element element() {
		return branch.element;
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
	 * Three for each element. Water: less water per move, more water, and less waiting. Wind: the ball of air,
	 * the shield and the silence, and the balloon with less waiting. Fire: heat and blue flames, fists and
	 * breath with less waiting, and the jets, the wall and the sun.
	 */
	public enum Branch {
		FLOW(Element.WATER, 0), SPRING(Element.WATER, 1), RHYTHM(Element.WATER, 2),
		DRIFT(Element.WIND, 0), STILLNESS(Element.WIND, 1), BREATH(Element.WIND, 2),
		HEARTH(Element.FIRE, 0), STRIKE(Element.FIRE, 1), BLAZE(Element.FIRE, 2);

		private final Element element;
		private final int place;

		Branch(Element element, int place) {
			this.element = element;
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
