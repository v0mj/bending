package com.elementalmod;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.Attunement;
import com.elementalmod.bending.BendingCommand;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Shadow;
import com.elementalmod.bending.Time;
import com.elementalmod.entity.DeadAirEntity;
import com.elementalmod.network.ModNetworking;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModParticles;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElementalMod implements ModInitializer {
	public static final String MOD_ID = "elementalmod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.init();
		ModEntities.init();
		ModParticles.init();
		Abilities.init();
		ModNetworking.init();
		BendingManager.init();
		Attunement.init();
		Ink.init();
		Shadow.init();
		Time.init();
		BendingCommand.init();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> DeadAirEntity.reset());
		LOGGER.info("Elemental loaded with {} abilities", Abilities.all().size());
	}
}
