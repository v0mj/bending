package com.elementalmod.client.bending;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Lets a move color the sky and the fog around it: red below a Blood Moon, dark below a Thunderstorm. */
public final class SkyMood {
	private static final double NEAR = 26.0;
	private static final double FAR = 60.0;

	private static final List<Mood> NEXT = new ArrayList<>();
	private static int color;
	private static float strength;
	private static float oldStrength;

	private SkyMood() {
	}

	/** Has to be called again in every tick. */
	static void add(Vec3 place, int color, float strength) {
		NEXT.add(new Mood(place, color, strength));
	}

	/** Runs after all effects have told what they want. The strongest one wins. */
	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		Vec3 camera = client.gameRenderer.getMainCamera().getPosition();
		oldStrength = strength;
		float best = 0.0f;
		for (Mood mood : NEXT) {
			float here = mood.strength * (1.0f - (float) Mth.clamp((mood.place.distanceTo(camera) - NEAR) / (FAR - NEAR), 0.0, 1.0));
			if (here > best) {
				best = here;
				color = mood.color;
			}
		}
		NEXT.clear();
		strength = best > strength ? best : Math.max(best, strength - 0.08f);
	}

	public static void reset() {
		NEXT.clear();
		strength = 0.0f;
		oldStrength = 0.0f;
	}

	public static float strength(float partialTick) {
		return Mth.lerp(partialTick, oldStrength, strength);
	}

	public static float red() {
		return (color >> 16 & 255) / 255.0f;
	}

	public static float green() {
		return (color >> 8 & 255) / 255.0f;
	}

	public static float blue() {
		return (color & 255) / 255.0f;
	}

	/** A color of the sky under this mood. */
	public static Vec3 on(Vec3 before, float partialTick) {
		float share = strength(partialTick);
		return share == 0.0f ? before : before.lerp(new Vec3(red(), green(), blue()), share);
	}

	private record Mood(Vec3 place, int color, float strength) {
	}
}
