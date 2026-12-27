package com.elementalmod.smoke;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.blaze3d.audio.Library;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Looks up how loud a sound really plays. Works only with the sound library loaded, see SoundEngineMixin. */
public final class SoundProbe {
	public static final Map<Channel, Float> VOLUMES = new ConcurrentHashMap<>();

	private SoundProbe() {
	}

	/** The volume last sent to the sound card, or NaN if the sound does not play. */
	static float volumeOf(SoundInstance sound) throws ReflectiveOperationException {
		Object handle = ((Map<?, ?>) read(engine(), "instanceToChannel")).get(sound);
		Object channel = handle == null ? null : read(handle, "channel");
		return channel == null ? Float.NaN : VOLUMES.getOrDefault((Channel) channel, Float.NaN);
	}

	static String device() throws ReflectiveOperationException {
		return (boolean) read(engine(), "loaded") ? ((Library) read(engine(), "library")).getCurrentDeviceName() : null;
	}

	private static Object engine() throws ReflectiveOperationException {
		return read(Minecraft.getInstance().getSoundManager(), "soundEngine");
	}

	private static Object read(Object owner, String name) throws ReflectiveOperationException {
		Field field = owner.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(owner);
	}
}
