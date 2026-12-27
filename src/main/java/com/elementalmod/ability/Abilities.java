package com.elementalmod.ability;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.water.OctopusAbility;
import com.elementalmod.ability.water.TentaclesAbility;
import com.elementalmod.ability.water.UndertowAbility;
import com.elementalmod.ability.water.WaterPrisonAbility;
import com.elementalmod.ability.water.WaterShotAbility;
import com.elementalmod.ability.water.WaterSurfAbility;
import com.elementalmod.ability.wind.HomewindAbility;
import com.elementalmod.ability.wind.KiteAbility;
import com.elementalmod.ability.wind.SlipstreamAbility;
import com.elementalmod.ability.wind.WhirlballAbility;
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

	public static final Ability HOMEWIND = register(new HomewindAbility(ElementalMod.id("homewind")));
	public static final Ability KITE = register(new KiteAbility(ElementalMod.id("kite")));
	public static final Ability SLIPSTREAM = register(new SlipstreamAbility(ElementalMod.id("slipstream")));
	public static final Ability WHIRLBALL = register(new WhirlballAbility(ElementalMod.id("whirlball")));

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

	/** The moves of one element, in the order of their slots. */
	public static List<Ability> of(Element element) {
		return BY_ID.values().stream().filter(ability -> ability.element() == element).toList();
	}

	public static void init() {
		// Loads the class, which registers the abilities above.
	}
}
