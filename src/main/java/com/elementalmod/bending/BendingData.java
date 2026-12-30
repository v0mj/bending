package com.elementalmod.bending;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Ability;
import com.elementalmod.ability.Art;
import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A player's bending state. Immutable, so every change goes through BendingManager and gets synced.
 *
 * @param water        water left to spend, 0 to maxWater()
 * @param cooldownEnds ability id to the game time at which it can be used again
 * @param practice     the cost of all moves ever used, before any discount. It decides the level of each element and sub bending
 * @param skills       what the player has learned in the skill trees
 */
public record BendingData(int water, Map<ResourceLocation, Long> cooldownEnds, Map<Art, Integer> practice, Set<Skill> skills) {
	/** The size of the meter without any skills. */
	public static final int MAX_WATER = 100;
	private static final int DEEP_BREATH_WATER = 25;
	private static final int BOTTOMLESS_WATER = 25;
	/** Every level gives one point, so at the last level everything can be learned. */
	public static final int MAX_LEVEL = Skill.TREE_COST;
	public static final BendingData DEFAULT = new BendingData(MAX_WATER, Map.of(), 0, Set.of());

	/** Old saves have a single number for all elements. Nobody loses it: every element starts with it. */
	private static final Codec<Map<Art, Integer>> PRACTICE_CODEC = Codec.either(Codec.INT, Codec.unboundedMap(Art.CODEC, Codec.INT))
			.xmap(either -> either.map(BendingData::inAll, Function.identity()), Either::right);

	/** Skills that no longer exist are skipped, so an old save still loads. Long Blaze and Quick Wings once had other names. */
	private static final Codec<Set<Skill>> SKILLS_CODEC = Codec.STRING.listOf().xmap(
			names -> Arrays.stream(Skill.values()).filter(skill -> names.contains(skill.id()) || skill == Skill.LONG_BLAZE && names.contains("blue_heart")
					|| skill == Skill.QUICK_WINGS && names.contains("quick_sunrise")).collect(Collectors.toSet()),
			skills -> List.copyOf(skills.stream().map(Skill::id).toList()));
	private static final StreamCodec<ByteBuf, Set<Skill>> SKILLS_STREAM_CODEC =
			Skill.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new));

	public static final Codec<BendingData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.intRange(0, MAX_WATER + DEEP_BREATH_WATER + BOTTOMLESS_WATER).fieldOf("water").forGetter(BendingData::water),
			Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG).fieldOf("cooldown_ends").forGetter(BendingData::cooldownEnds),
			PRACTICE_CODEC.optionalFieldOf("practice", Map.of()).forGetter(BendingData::practice),
			SKILLS_CODEC.optionalFieldOf("skills", Set.of()).forGetter(BendingData::skills)
	).apply(instance, BendingData::new));

	public static final StreamCodec<ByteBuf, BendingData> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, BendingData::water,
			ByteBufCodecs.<ByteBuf, ResourceLocation, Long, Map<ResourceLocation, Long>>map(
					HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_LONG), BendingData::cooldownEnds,
			ByteBufCodecs.<ByteBuf, Art, Integer, Map<Art, Integer>>map(
					HashMap::new, Art.STREAM_CODEC, ByteBufCodecs.VAR_INT), BendingData::practice,
			SKILLS_STREAM_CODEC, BendingData::skills,
			BendingData::new);

	public BendingData {
		cooldownEnds = Map.copyOf(cooldownEnds);
		practice = Map.copyOf(practice);
		skills = Set.copyOf(skills);
	}

	/** With the same practice in every element. */
	public BendingData(int water, Map<ResourceLocation, Long> cooldownEnds, int practice, Set<Skill> skills) {
		this(water, cooldownEnds, inAll(practice), skills);
	}

	private static Map<Art, Integer> inAll(int practice) {
		return Arrays.stream(Element.values()).collect(Collectors.<Element, Art, Integer>toMap(element -> element, element -> practice));
	}

	public BendingData withWater(int newWater) {
		return new BendingData(Math.clamp(newWater, 0, maxWater()), cooldownEnds, practice, skills);
	}

	/** Starts the cooldown of a move and drops the ones that have already run out. */
	public BendingData withCooldown(Ability ability, long now) {
		return withCooldown(ability, now, 0);
	}

	/** The same with some more ticks to wait. */
	public BendingData withCooldown(Ability ability, long now, int extraTicks) {
		Map<ResourceLocation, Long> ends = new HashMap<>(cooldownEnds);
		ends.values().removeIf(end -> end <= now);
		ends.put(ability.id(), now + cooldownOf(ability) + extraTicks);
		return new BendingData(water, ends, practice, skills);
	}

	/** Makes all moves of an element or a sub bending ready again at once. */
	public BendingData withoutCooldowns(Art art) {
		Map<ResourceLocation, Long> ends = new HashMap<>(cooldownEnds);
		ends.keySet().removeIf(id -> Abilities.get(id) != null && Abilities.get(id).art() == art);
		return new BendingData(water, ends, practice, skills);
	}

	/** Takes this many ticks off every wait. */
	public BendingData withFasterCooldowns(int ticks, long now) {
		Map<ResourceLocation, Long> ends = new HashMap<>(cooldownEnds);
		ends.replaceAll((id, end) -> end - ticks);
		ends.values().removeIf(end -> end <= now);
		return new BendingData(water, ends, practice, skills);
	}

	public BendingData withPractice(Art art, int more) {
		Map<Art, Integer> after = new HashMap<>(practice);
		after.put(art, Math.min(practiceIn(art) + more, practiceFor(MAX_LEVEL)));
		return new BendingData(water, cooldownEnds, after, skills);
	}

	public BendingData withSkill(Skill skill) {
		Set<Skill> more = new HashSet<>(skills);
		more.add(skill);
		return new BendingData(water, cooldownEnds, practice, more);
	}

	public long cooldownRemaining(ResourceLocation ability, long now) {
		return Math.max(0, cooldownEnds.getOrDefault(ability, 0L) - now);
	}

	public boolean has(Skill skill) {
		return skills.contains(skill);
	}

	public int practiceIn(Art art) {
		return practice.getOrDefault(art, 0);
	}

	/** All the practice it takes to reach a level. Each level needs a bit more than the one before. */
	public static int practiceFor(int level) {
		return 60 * level + 10 * level * (level - 1);
	}

	public int level(Art art) {
		int level = 0;
		while (level < MAX_LEVEL && practiceIn(art) >= practiceFor(level + 1)) {
			level++;
		}
		return level;
	}

	/** Skill points of an element or a sub bending that have not been spent yet. */
	public int points(Art art) {
		return level(art) - skills.stream().filter(skill -> skill.art() == art).mapToInt(Skill::cost).sum();
	}

	/** Whether the way to this skill is open, even if there are too few points for it. */
	public boolean isWithinReach(Skill skill) {
		return !has(skill) && (skill.parent() == null || has(skill.parent()));
	}

	public boolean canLearn(Skill skill) {
		return isWithinReach(skill) && points(skill.art()) >= skill.cost();
	}

	public int maxWater() {
		return MAX_WATER + (has(Skill.DEEP_BREATH) ? DEEP_BREATH_WATER : 0) + (has(Skill.BOTTOMLESS) ? BOTTOMLESS_WATER : 0);
	}

	/** Share of the normal amount that the moves of an art cost this player. */
	public float costShare(Art art) {
		if (art == SubBending.BLOOD) {
			return 1.0f - (has(Skill.FIRST_DROP) ? 0.1f : 0.0f) - (has(Skill.THIN_BLOOD) ? 0.2f : 0.0f);
		}
		return 1.0f - (has(Skill.WATER_SENSE) ? 0.1f : 0.0f) - (has(Skill.LIGHT_TOUCH) ? 0.1f : 0.0f)
				- (has(Skill.ONE_WITH_WATER) ? 0.2f : 0.0f);
	}

	public int costOf(Ability ability) {
		return Math.round(ability.cost() * costShare(ability.art()));
	}

	public int cooldownOf(Ability ability) {
		float share = 1.0f - switch (ability.art()) {
			case Element.WATER -> (has(Skill.QUICK_HANDS) ? 0.15f : 0.0f) + (has(Skill.PERFECT_RHYTHM) ? 0.25f : 0.0f);
			case Element.WIND -> (has(Skill.FIRST_BREEZE) ? 0.1f : 0.0f) + (has(Skill.QUICK_BREATH) ? 0.2f : 0.0f);
			case Element.FIRE -> (has(Skill.QUICK_SPARK) ? 0.15f : 0.0f) + (has(Skill.FLASH_FIRE) ? 0.2f : 0.0f);
			case Element.EARTH -> (has(Skill.FIRM_STANCE) ? 0.1f : 0.0f) + (has(Skill.QUICK_STONE) ? 0.2f : 0.0f);
			case Element.INK -> (has(Skill.FAST_HAND) ? 0.2f : 0.0f) + (has(Skill.FIRST_STROKE) ? 0.1f : 0.0f);
			case Element.SHADOW -> (has(Skill.FIRST_SHADE) ? 0.1f : 0.0f) + (has(Skill.QUICK_SHADE) ? 0.2f : 0.0f);
			case Element.TIME -> (has(Skill.FIRST_TICK) ? 0.1f : 0.0f) + (has(Skill.QUICK_TICK) ? 0.2f : 0.0f);
			case SubBending.BLOOD -> (has(Skill.QUICK_PULSE) ? 0.15f : 0.0f) + (has(Skill.RACING_HEART) ? 0.2f : 0.0f);
			case SubBending.LIGHTNING -> (has(Skill.SHORT_FUSE) ? 0.15f : 0.0f) + (has(Skill.QUICK_NERVES) ? 0.2f : 0.0f);
			case SubBending.SOUND -> (has(Skill.UPBEAT) ? 0.15f : 0.0f) + (has(Skill.ALLEGRO) ? 0.2f : 0.0f);
			case SubBending.LAVA -> (has(Skill.WARM_STONE) ? 0.15f : 0.0f) + (has(Skill.RESTLESS_EARTH) ? 0.2f : 0.0f);
		};
		return Math.round(ability.cooldownTicks() * share);
	}

	/** Ticks a held move needs to grow fully. */
	public int chargeTicksOf(ChargedAbility ability) {
		boolean faster = switch (ability.art()) {
			case Element.WATER -> has(Skill.SWIFT_CURRENT);
			case Element.WIND -> false;
			case Element.FIRE -> has(Skill.QUICK_WINGS);
			case Element.EARTH -> has(Skill.QUICK_DIG);
			case Element.INK -> has(Skill.WET_BRUSH);
			case Element.SHADOW -> has(Skill.GROWING_DARK);
			case Element.TIME -> has(Skill.WINDING);
			// A heart cannot be hurried.
			case SubBending.BLOOD -> false;
			case SubBending.LIGHTNING -> has(Skill.QUICK_CHARGE);
			case SubBending.SOUND -> has(Skill.WARM_UP);
			case SubBending.LAVA -> has(Skill.QUICK_MELT);
		};
		return Math.round(ability.chargeTicks() * (faster ? 0.65f : 1.0f));
	}
}
