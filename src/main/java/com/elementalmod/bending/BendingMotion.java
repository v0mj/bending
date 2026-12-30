package com.elementalmod.bending;

import com.elementalmod.network.BendingMotionPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** The body movements of the moves. The server only says which one starts; BendingAnimations draws them. */
public enum BendingMotion {
	/** Goes on until CHARGE_END or one of the shots. */
	CHARGE, CHARGE_END,
	SHOT, BIG_SHOT, UNDERTOW, PRISON, SURF, OCTOPUS, TENTACLES, GRAB, THROW, MIRROR, FREEZE, WHALE, TIDAL_WALL, TIDAL_WALL_ROLL,
	HOMEWIND, KITE, KITE_YANK, WIND_TUNNEL, WHIRLBALL,
	STORM_EYE, STORM_EYE_THROW, BALLOON, BALLOON_PRICK, DEAD_AIR, DEAD_AIR_PLANT,
	PINBALL, CLOUD_STEPS, CLOUD_STEP, VACUUM, TORNADO, CLOUD_DRAGON, DRAGON_MOUNT,
	FIRE_JAB, FIRE_CROSS, FIRE_KICK, DRAGON_BREATH, FIRE_WALL, FIRE_WALL_BURST, FIRE_JETS, LITTLE_SUN,
	HOT_POTATO, FIREFLIES, FIREFLIES_SEND, PHOENIX, PHOENIX_DIVE, PHOENIX_REBIRTH, FIRE_WHIP, FIRE_WHIP_YANK, FIRE_DANCE_CRACK,
	RED_THORNS, PUPPET, PUPPET_WRING, HEARTSTOP, HEARTSTOP_FLING, TRANSFUSION, BLOOD_MOON, BLOOD_MOON_POUR,
	THUNDERBOLT, THUNDERBOLT_SHOOT, FLASH, REDIRECT, BALL_LIGHTNING, THUNDERSTORM, THUNDERSTORM_STRIKE,
	SNAP, SHOUT, SOUND_BARRIER, HUM, HUM_END, EARWORM, GREAT_BELL, BELL_RING,
	BOULDER, STONE_JAWS, BULWARK, BULWARK_KICK, MOLE_DIVE, MOLE_BURST, TITAN_HAND,
	LAUNCH_PAD, FISSURE, FISSURE_SHUT, STONE_ARMOR, STONE_ARMOR_SHOOT, GOLEM,
	MAGMA_BOMB, LAVA_SURF, OBSIDIAN, OBSIDIAN_BURST, FLOOR_IS_LAVA, FLOOR_HARDEN, VOLCANO, VOLCANO_ERUPT,
	BRUSH_STROKE, BRUSH_SWEEP, PAPER_PUNCH, INK_TIGER, PAPER_SCREEN, PAPER_SCREEN_THROW, INK_SLIDE, BLACKOUT, CRANES, CRANES_DIVE, INKWELL, INKWELL_DIVE, INKWELL_RISE,
	SEAL, SEAL_SLAM, LIVING_PAINTING, PAINTING_FINISH,
	SHADOW_CLAWS, SHADOW_SPIKES, FADE, SHADOW_SINK, SHADOW_RISE, SHADOW_STEP, SHADOW_HANDS, SHADOW_RIP, NIGHTFALL, SHADOW_GIANT, GIANT_RIGHT, GIANT_LEFT,
	SECOND_HAND, PAUSE, SLOW_ZONE, SLOW_ZONE_END, REWIND_END, FAST_FORWARD, CLOCK_FACE, PAST_SELF, TIME_STOP, TIME_RESUME;

	/** Shows the movement to the player and to everyone who can see them. */
	public void play(ServerPlayer player) {
		BendingMotionPayload payload = new BendingMotionPayload(player.getId(), this);
		send(player, payload);
		PlayerLookup.tracking(player).stream().filter(other -> other != player).forEach(other -> send(other, payload));
	}

	private static void send(ServerPlayer to, BendingMotionPayload payload) {
		if (to.connection != null && ServerPlayNetworking.canSend(to, BendingMotionPayload.TYPE)) {
			ServerPlayNetworking.send(to, payload);
		}
	}
}
