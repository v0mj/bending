package com.elementalmod.registry;

import com.elementalmod.ElementalMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModParticles {
	/** A drop of ink. The client hands it to InkDrops, so the server can throw some too. */
	public static final SimpleParticleType INK = Registry.register(BuiltInRegistries.PARTICLE_TYPE, ElementalMod.id("ink"), FabricParticleTypes.simple());
	/** A scrap of shadow, and a golden spark. The client draws them with its own brushes too. */
	public static final SimpleParticleType SHADE = Registry.register(BuiltInRegistries.PARTICLE_TYPE, ElementalMod.id("shade"), FabricParticleTypes.simple());
	public static final SimpleParticleType SPARK_OF_TIME = Registry.register(BuiltInRegistries.PARTICLE_TYPE, ElementalMod.id("spark_of_time"), FabricParticleTypes.simple());

	private ModParticles() {
	}

	public static void init() {
		// Loads the class, which registers them.
	}
}
