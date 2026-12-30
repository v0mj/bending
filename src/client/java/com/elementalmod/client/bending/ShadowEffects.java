package com.elementalmod.client.bending;

import com.elementalmod.client.render.BodyCopy;
import com.elementalmod.client.render.Motes;
import com.elementalmod.client.render.PictureBrush;
import com.elementalmod.client.render.WorldFilter;
import com.elementalmod.entity.BentShadow;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.entity.NightfallEntity;
import com.elementalmod.entity.ShadowClawsEntity;
import com.elementalmod.entity.ShadowDiveEntity;
import com.elementalmod.entity.ShadowGiantEntity;
import com.elementalmod.entity.ShadowHandsEntity;
import com.elementalmod.entity.ShadowSpikesEntity;
import com.elementalmod.entity.StolenShadowEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Finds everything made of shadow and hands it to the class that draws it, all with one brush. */
public final class ShadowEffects {
	/** Shadow is never plain black: there is a trace of violet in it, and its edge glows, or nobody would see it at night. */
	static final int DARK = 0x0B0615;
	static final int DUSK = 0x2A1550;
	static final int VIOLET = 0x7A35E8;
	static final int PALE = 0xDDBBFF;
	private static final List<Entity> SHADOWS = new ArrayList<>();
	private static float own;
	private static float oldOwn;

	private ShadowEffects() {
	}

	public static void reset() {
		SHADOWS.clear();
		Motes.SHADE.reset();
		ShadowDiveEffect.reset();
		StolenShadowEffect.reset();
		ShadowStepEffect.reset();
		own = 0.0f;
		oldOwn = 0.0f;
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		SHADOWS.clear();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof BentShadow) {
				SHADOWS.add(entity);
			}
		}
		for (Entity entity : SHADOWS) {
			switch (entity) {
				case ShadowClawsEntity claws -> ShadowClawsEffect.tick(claws);
				case ShadowSpikesEntity spikes -> ShadowSpikesEffect.tick(spikes);
				case FadeEntity fade -> FadeEffect.tick(fade);
				case ShadowHandsEntity hands -> ShadowHandsEffect.tick(hands);
				case StolenShadowEntity shadow -> StolenShadowEffect.tick(shadow);
				case NightfallEntity night -> NightfallEffect.tick(night);
				case ShadowGiantEntity giant -> ShadowGiantEffect.tick(giant);
				default -> {
				}
			}
		}
		ShadowDiveEffect.tick(client);
		ShadowStepEffect.tick();
		Motes.SHADE.tick();
		oldOwn = own;
		float goal = isFaded(client.player) || ShadowDiveEntity.isDiving(client.player) ? 1.0f : 0.0f;
		own = Mth.clamp(own + Math.signum(goal - own) * 0.2f, 0.0f, 1.0f);
	}

	/** Everything of one kind that is there right now. */
	static <T extends Entity> List<T> all(Class<T> kind) {
		return SHADOWS.stream().filter(entity -> kind.isInstance(entity) && !entity.isRemoved()).map(kind::cast).toList();
	}

	static boolean isFaded(Entity entity) {
		return entity instanceof Player && SHADOWS.stream().anyMatch(one -> one instanceof FadeEntity fade && !fade.isRemoved() && fade.owner() == entity);
	}

	/** Whether the body itself is not to be seen. FadeEffect and ShadowDiveEffect draw what is there instead. */
	public static boolean hides(Entity entity) {
		return !BodyCopy.isCopying() && (ShadowDiveEntity.isDiving(entity) || isFaded(entity));
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		PictureBrush brush = PictureBrush.shadow(buffers);
		for (Entity entity : SHADOWS) {
			if (entity.isRemoved()) {
				continue;
			}
			brush.alpha(1.0f);
			switch (entity) {
				case ShadowClawsEntity claws -> ShadowClawsEffect.draw(brush, claws, partialTick);
				case ShadowSpikesEntity spikes -> ShadowSpikesEffect.draw(brush, spikes, partialTick);
				case FadeEntity fade -> FadeEffect.draw(brush, fade, partialTick);
				case ShadowHandsEntity hands -> ShadowHandsEffect.draw(brush, hands, partialTick);
				case StolenShadowEntity shadow -> StolenShadowEffect.draw(brush, shadow, partialTick);
				case NightfallEntity night -> NightfallEffect.draw(brush, night, partialTick);
				case ShadowGiantEntity giant -> ShadowGiantEffect.draw(brush, giant, partialTick);
				default -> {
				}
			}
		}
		brush.alpha(1.0f);
		ShadowDiveEffect.draw(brush, partialTick);
		ShadowStepEffect.draw(brush, partialTick);
		Motes.SHADE.draw(brush, partialTick);
		buffers.endLastBatch();
	}

	/** The world as somebody sees it who is a shadow. */
	public static void renderScreen(float partialTick) {
		WorldFilter.SHADOW.render(PictureBrush.smooth(Mth.lerp(partialTick, oldOwn, own)), partialTick);
	}

	/** A body as nothing but a dark shape with a glowing edge. */
	static void silhouette(PictureBrush brush, BodyCopy body, BodyCopy.Look look, float share, float rim) {
		body.draw(brush.buffers(), brush.camera(), look.thicker(0.045 / Math.sqrt(look.size())), VIOLET, 0.75f * rim, true);
		body.draw(brush.buffers(), brush.camera(), look.thicker(0.018 / Math.sqrt(look.size())), PALE, 0.35f * rim, true);
		body.draw(brush.buffers(), brush.camera(), look, DARK, share, false);
		// The brush has to ask for its own buffer again.
		brush.solid();
	}

	/** Two glowing eyes on something that faces a direction in degrees. */
	static void eyes(PictureBrush brush, Vec3 middle, float facing, double apart, double size, float share) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, facing);
		Vec3 side = new Vec3(-ahead.z, 0.0, ahead.x);
		brush.glow();
		for (int hand = -1; hand <= 1; hand += 2) {
			Vec3 place = middle.add(side.scale(hand * apart));
			brush.plate(place, side.scale(size * 2.2), new Vec3(0.0, size * 2.2, 0.0), PictureBrush.GLOW, VIOLET, 0.8f * share);
			brush.plate(place.add(ahead.scale(0.01)), side.scale(-hand * size), new Vec3(0.0, size, 0.0), PictureBrush.EYE, 0xF4E4FF, share);
		}
	}

	/** A puddle of shadow on the ground with a glowing edge. */
	static void pool(PictureBrush brush, Vec3 place, double size, float turn, float share) {
		brush.glow();
		brush.flat(place.add(0.0, 0.035, 0.0), size * 1.16, turn, PictureBrush.POOL, VIOLET, 0.55f * share);
		brush.solid();
		brush.flat(place.add(0.0, 0.05, 0.0), size, turn, PictureBrush.POOL, DARK, 0.95f * share);
	}
}
