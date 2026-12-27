package com.elementalmod.client.bending;

import com.elementalmod.ElementalMod;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

import java.io.Reader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A body movement made in Blender. The sources are in art/player/clips; tools/player_anim.py turns them into
 * poses, two for each tick, which this class reads from assets/elementalmod/player_animations.
 */
final class BendingClip {
	private static final String FOLDER = "player_animations";
	/** In the order of the parts in a pose. */
	private static final List<String> PART_NAMES = List.of("body", "head", "arm_r", "arm_l", "leg_r", "leg_l");
	private static final BendingClip NOTHING = new BendingClip();

	private static Map<String, BendingClip> clips = Map.of();

	private final float length;
	private final boolean loop;
	private final float fadeIn;
	private final float fadeOut;
	private final float samplesPerTick;
	private final PlayerPose[] poses;

	private BendingClip() {
		length = 1.0f;
		loop = false;
		fadeIn = 1.0f;
		fadeOut = 1.0f;
		samplesPerTick = 1.0f;
		poses = new PlayerPose[] {new PlayerPose()};
	}

	private BendingClip(JsonObject json) {
		length = GsonHelper.getAsFloat(json, "length");
		loop = GsonHelper.getAsBoolean(json, "loop", false);
		fadeIn = GsonHelper.getAsFloat(json, "fade_in", 2.0f);
		fadeOut = GsonHelper.getAsFloat(json, "fade_out", 6.0f);
		samplesPerTick = GsonHelper.getAsFloat(json, "samples_per_tick");
		float aim = GsonHelper.getAsFloat(json, "aim", 0.0f);
		boolean[] used = new boolean[PlayerPose.PARTS];
		Arrays.fill(used, !json.has("parts"));
		if (json.has("parts")) {
			json.getAsJsonArray("parts").forEach(part -> used[PART_NAMES.indexOf(part.getAsString())] = true);
		}
		JsonArray samples = GsonHelper.getAsJsonArray(json, "samples");
		poses = new PlayerPose[samples.size()];
		for (int i = 0; i < poses.length; i++) {
			poses[i] = read(samples.get(i).getAsJsonArray(), used, aim);
		}
	}

	private static PlayerPose read(JsonArray row, boolean[] used, float aim) {
		PlayerPose pose = new PlayerPose();
		pose.hips.set(row.get(0).getAsFloat(), row.get(1).getAsFloat(), row.get(2).getAsFloat());
		int at = 3;
		for (int part = 0; part < PlayerPose.PARTS; part++) {
			pose.position[part].set(row.get(at).getAsFloat(), row.get(at + 1).getAsFloat(), row.get(at + 2).getAsFloat());
			pose.rotation[part].set(row.get(at + 3).getAsFloat(), row.get(at + 4).getAsFloat(), row.get(at + 5).getAsFloat(), row.get(at + 6).getAsFloat()).normalize();
			at += 7;
			if (part >= PlayerPose.RIGHT_ARM) {
				pose.bend[part] = row.get(at++).getAsFloat();
			}
			pose.aim[part] = aim;
			pose.weight[part] = used[part] ? 1.0f : 0.0f;
		}
		return pose;
	}

	static BendingClip get(String name) {
		return clips.getOrDefault(name, NOTHING);
	}

	static void init() {
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public ResourceLocation getFabricId() {
				return ElementalMod.id(FOLDER);
			}

			@Override
			public void onResourceManagerReload(ResourceManager resources) {
				Map<String, BendingClip> loaded = new HashMap<>();
				resources.listResources(FOLDER, file -> file.getNamespace().equals(ElementalMod.MOD_ID) && file.getPath().endsWith(".json")).forEach((file, resource) -> {
					String path = file.getPath();
					try (Reader reader = resource.openAsReader()) {
						loaded.put(path.substring(FOLDER.length() + 1, path.length() - 5), new BendingClip(JsonParser.parseReader(reader).getAsJsonObject()));
					} catch (Exception e) {
						ElementalMod.LOGGER.error("Could not read the body movement {}", file, e);
					}
				});
				clips = Map.copyOf(loaded);
			}
		});
	}

	float length() {
		return length;
	}

	/** How much of the body belongs to this movement at a time. */
	float weight(float ticks) {
		return smooth(ticks / fadeIn) * smooth((length - ticks) / fadeOut);
	}

	PlayerPose pose(float ticks) {
		float index = (loop ? Mth.positiveModulo(ticks, length) : Mth.clamp(ticks, 0.0f, length)) * samplesPerTick;
		int before = Math.min(Mth.floor(index), poses.length - 1);
		PlayerPose pose = new PlayerPose();
		pose.add(poses[before], 1.0f);
		pose.add(poses[Math.min(before + 1, poses.length - 1)], index - before);
		return pose;
	}

	static float smooth(float share) {
		float t = Mth.clamp(share, 0.0f, 1.0f);
		return t * t * (3.0f - 2.0f * t);
	}
}
