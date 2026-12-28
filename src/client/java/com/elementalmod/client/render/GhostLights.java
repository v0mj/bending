package com.elementalmod.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Lets something that moves shine on its surroundings. It puts the game's invisible light block into the air,
 * but only into the world this client knows. The server never hears of it, so nothing is ever saved.
 */
public final class GhostLights {
	private static final Map<Object, Light> LIGHTS = new HashMap<>();

	private GhostLights() {
	}

	public static void reset() {
		LIGHTS.clear();
	}

	/** Moves the light of something to the block it is in now. Only air can shine. */
	public static void put(Object source, BlockPos place, int strength) {
		ClientLevel level = Minecraft.getInstance().level;
		Light before = LIGHTS.get(source);
		if (level == null || before != null && before.place.equals(place) && level.getBlockState(place).is(Blocks.LIGHT)) {
			return;
		}
		BlockState there = level.getBlockState(place);
		if (!there.isAir()) {
			return;
		}
		// The new one first, so that it does not get dark in between.
		level.setBlock(place, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, strength), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		remove(source);
		LIGHTS.put(source, new Light(level, place.immutable(), there));
	}

	public static void remove(Object source) {
		Light light = LIGHTS.remove(source);
		// Somebody may have placed a block there.
		if (light != null && light.level == Minecraft.getInstance().level && light.level.getBlockState(light.place).is(Blocks.LIGHT)) {
			light.level.setBlock(light.place, light.before, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private record Light(ClientLevel level, BlockPos place, BlockState before) {
	}
}
