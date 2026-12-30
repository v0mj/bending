package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.client.render.WorldFilter;
import com.elementalmod.entity.BentTime;
import com.elementalmod.entity.ClockFaceEntity;
import com.elementalmod.entity.FastForwardEntity;
import com.elementalmod.entity.PastSelfEntity;
import com.elementalmod.entity.PauseEntity;
import com.elementalmod.entity.RewindEntity;
import com.elementalmod.entity.SecondHandEntity;
import com.elementalmod.entity.SlowZoneEntity;
import com.elementalmod.entity.TimeStopEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Finds everything made of time and hands it to the class that draws it, all with one brush. */
public final class TimeEffects {
	static final int GOLD = 0xFFB23C;
	static final int LIGHT = 0xFFF0B8;
	static final int TEAL = 0x46D9CC;
	private static final List<Entity> CLOCKS = new ArrayList<>();
	private static float warp;
	private static float oldWarp;

	private TimeEffects() {
	}

	public static void reset() {
		CLOCKS.clear();
		Motes.GOLD.reset();
		SecondHandEffect.reset();
		ClockRideEffect.reset();
		Trails.reset();
		warp = 0.0f;
		oldWarp = 0.0f;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		CLOCKS.clear();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof BentTime) {
				CLOCKS.add(entity);
			}
		}
		for (Entity entity : CLOCKS) {
			switch (entity) {
				case SecondHandEntity hand -> SecondHandEffect.tick(hand);
				case PauseEntity pause -> PauseEffect.tick(pause);
				case SlowZoneEntity zone -> SlowZoneEffect.tick(zone);
				case RewindEntity rewind -> RewindEffect.tick(rewind);
				case FastForwardEntity hurry -> FastForwardEffect.tick(hurry);
				case ClockFaceEntity face -> ClockFaceEffect.tick(face);
				case PastSelfEntity past -> PastSelfEffect.tick(past);
				case TimeStopEntity stop -> TimeStopEffect.tick(stop);
				default -> {
				}
			}
		}
		ClockRideEffect.tick(client);
		Trails.tick(client);
		Motes.GOLD.tick();
		oldWarp = warp;
		warp = Mth.clamp(warp + (RewindEntity.isTurningBack(client.player) ? 0.25f : -0.2f), 0.0f, 1.0f);
	}

	/** Everything of one kind that is there right now. */
	static <T extends Entity> List<T> all(Class<T> kind) {
		return CLOCKS.stream().filter(entity -> kind.isInstance(entity) && !entity.isRemoved()).map(kind::cast).toList();
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		PictureBrush brush = PictureBrush.time(buffers);
		for (Entity entity : CLOCKS) {
			if (entity.isRemoved()) {
				continue;
			}
			brush.alpha(1.0f);
			switch (entity) {
				case SecondHandEntity hand -> SecondHandEffect.draw(brush, hand, partialTick);
				case PauseEntity pause -> PauseEffect.draw(brush, pause, partialTick);
				case SlowZoneEntity zone -> SlowZoneEffect.draw(brush, zone, partialTick);
				case RewindEntity rewind -> RewindEffect.draw(brush, rewind, partialTick);
				case FastForwardEntity hurry -> FastForwardEffect.draw(brush, hurry, partialTick);
				case ClockFaceEntity face -> ClockFaceEffect.draw(brush, face, partialTick);
				case PastSelfEntity past -> PastSelfEffect.draw(brush, past, partialTick);
				case TimeStopEntity stop -> TimeStopEffect.draw(brush, stop, partialTick);
				default -> {
				}
			}
		}
		brush.alpha(1.0f);
		ClockRideEffect.draw(brush, partialTick);
		Motes.GOLD.draw(brush, partialTick);
		buffers.endLastBatch();
	}

	/** The world while it stands still, or while the player turns back in it. */
	public static void renderScreen(float partialTick) {
		WorldFilter.TIME.render(TimeStopEffect.strength(partialTick), PictureBrush.smooth(Mth.lerp(partialTick, oldWarp, warp)), partialTick);
	}

	/** A whole clock in the plane of two directions as long as its radius. The hands say how far they have turned from twelve, in radians. */
	static void clock(PictureBrush brush, Vec3 middle, Vec3 side, Vec3 above, double hour, double minute, float share) {
		Vec3 nearer = side.cross(above).normalize().scale(0.012 * side.length());
		if (nearer.dot(brush.camera().subtract(middle)) < 0.0) {
			nearer = nearer.scale(-1.0);
		}
		brush.glow();
		brush.plate(middle, side.scale(1.25), above.scale(1.25), PictureBrush.LIGHT, GOLD, 0.35f * share);
		brush.solid();
		brush.plate(middle, side, above, PictureBrush.DIAL, PictureBrush.WHITE, share);
		brush.turned(middle.add(nearer), side.scale(1.15), above.scale(1.15), hour, PictureBrush.HOUR, PictureBrush.WHITE, share);
		brush.turned(middle.add(nearer.scale(2.0)), side, above, minute, PictureBrush.MINUTE, PictureBrush.WHITE, share);
	}

	/** Somebody out of the past: their own body, golden and shining. */
	static void ghost(PictureBrush brush, BodyCopy body, BodyCopy next, float partialTick, float share) {
		BodyCopy.Look look = BodyCopy.Look.at(body.place().lerp(next.place(), partialTick));
		body.draw(brush.buffers(), brush.camera(), look.thicker(0.04), GOLD, 0.5f * share, true, next, partialTick);
		body.draw(brush.buffers(), brush.camera(), look, 0xFFCE74, share, false, next, partialTick);
		body.draw(brush.buffers(), brush.camera(), look.thicker(0.004), GOLD, 0.35f * share, true, next, partialTick);
		// The brush has to ask for its own buffer again.
		brush.solid();
	}
}
