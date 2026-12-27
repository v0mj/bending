package com.elementalmod.smoke;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Films the game for a video. The game runs at half speed meanwhile, so that saving the pictures keeps
 * up. The list of frames says when each was taken, in game ticks.
 */
final class Film {
	private static final float GAME_SPEED = 10.0f;
	private static final long NANOS_PER_FRAME = 1_000_000_000L / 31;
	/** Share of the way that the view turns toward its goal in a tick. */
	private static final double EASE = 0.13;

	private final List<String> frames = new ArrayList<>();
	private boolean rolling;
	private String scene = "";
	private long lastFrame;
	private long lastTurn;
	private float yaw;
	private float pitch;

	Film() {
		WorldRenderEvents.END.register(context -> {
			Minecraft client = Minecraft.getInstance();
			if (client.player == null) {
				return;
			}
			long now = System.nanoTime();
			double ticks = Math.min(2.0, (now - lastTurn) / 1.0e9 * GAME_SPEED);
			lastTurn = now;
			if (rolling) {
				double share = 1.0 - Math.pow(1.0 - EASE, ticks);
				// Mouse movement is 0.15 degrees per step.
				client.player.turn((yaw - client.player.getYRot()) * share / 0.15, (pitch - client.player.getXRot()) * share / 0.15);
				if (now - lastFrame >= NANOS_PER_FRAME) {
					lastFrame = now;
					String name = "film_%05d.png".formatted(frames.size());
					frames.add(name + " " + scene + " " + now / 1.0e9 * GAME_SPEED);
					// The hand and the HUD are not drawn yet. Tasks run before the next frame starts.
					client.tell(() -> Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), message -> {
					}));
				}
			}
		});
	}

	void roll(String newScene) {
		Minecraft client = Minecraft.getInstance();
		scene = newScene;
		look(client.player.getYRot(), client.player.getXRot());
		client.getToasts().clear();
		rolling = true;
	}

	void cut() {
		rolling = false;
	}

	/** Turns the view there gently. */
	void look(float newYaw, float newPitch) {
		yaw = newYaw;
		pitch = newPitch;
	}

	void slowDown() {
		Minecraft.getInstance().getSingleplayerServer().tickRateManager().setTickRate(GAME_SPEED);
	}

	void save() {
		try {
			Files.write(Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots/film.txt"), frames);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
