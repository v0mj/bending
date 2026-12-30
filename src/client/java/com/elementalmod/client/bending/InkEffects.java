package com.elementalmod.client.bending;

import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.entity.BentInk;
import com.elementalmod.entity.BlackoutEntity;
import com.elementalmod.entity.BrushStrokeEntity;
import com.elementalmod.entity.CranesEntity;
import com.elementalmod.entity.InkBlotEntity;
import com.elementalmod.entity.InkPeakEntity;
import com.elementalmod.entity.InkShotEntity;
import com.elementalmod.entity.InkSlideEntity;
import com.elementalmod.entity.InkTigerEntity;
import com.elementalmod.entity.InkwellEntity;
import com.elementalmod.entity.LivingPaintingEntity;
import com.elementalmod.entity.PaperPunchEntity;
import com.elementalmod.entity.PaperScreenEntity;
import com.elementalmod.entity.SealEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/** Finds everything painted with ink and hands it to the class that draws it, all with one brush. */
public final class InkEffects {
	private static final List<Entity> PAINTED = new ArrayList<>();

	private InkEffects() {
	}

	public static void reset() {
		PAINTED.clear();
		InkDrops.reset();
		InkSlideEffect.reset();
		PaperPunchEffect.reset();
		LivingPaintingEffect.reset();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		PAINTED.clear();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof BentInk) {
				PAINTED.add(entity);
			}
		}
		for (Entity entity : PAINTED) {
			switch (entity) {
				case BrushStrokeEntity stroke -> BrushStrokeEffect.tick(stroke);
				case PaperPunchEntity paper -> PaperPunchEffect.tick(paper);
				case InkTigerEntity tiger -> InkTigerEffect.tick(tiger);
				case PaperScreenEntity screen -> PaperScreenEffect.tick(screen);
				case InkShotEntity shot -> PaperScreenEffect.tick(shot);
				case BlackoutEntity splash -> BlackoutEffect.tick(splash);
				case InkBlotEntity blot -> BlackoutEffect.tick(blot);
				case CranesEntity flock -> CranesEffect.tick(flock);
				case InkwellEntity well -> InkwellEffect.tick(well);
				case SealEntity seal -> SealEffect.tick(seal);
				case InkPeakEntity peak -> LivingPaintingEffect.tick(peak);
				default -> {
				}
			}
		}
		PaperPunchEffect.send(client);
		PaperPunchEffect.forget();
		InkSlideEffect.tick(client);
		LivingPaintingEffect.tick(client);
		InkDrops.tick(client);
	}

	/** Everything of one kind that is there right now. */
	static <T extends Entity> List<T> all(Class<T> kind) {
		return PAINTED.stream().filter(entity -> kind.isInstance(entity) && !entity.isRemoved()).map(kind::cast).toList();
	}

	public static void render(WorldRenderContext context) {
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		InkBrush brush = InkBrush.in(buffers);
		InkDrops.draw(brush, partialTick);
		for (Entity entity : PAINTED) {
			if (entity.isRemoved()) {
				continue;
			}
			brush.alpha(1.0f).rim(InkBrush.USUAL_RIM);
			switch (entity) {
				case BrushStrokeEntity stroke -> BrushStrokeEffect.draw(brush, stroke, partialTick);
				case PaperPunchEntity paper -> PaperPunchEffect.draw(brush, paper, partialTick);
				case InkTigerEntity tiger -> InkTigerEffect.draw(brush, tiger, partialTick);
				case PaperScreenEntity screen -> PaperScreenEffect.draw(brush, screen, partialTick);
				case InkShotEntity shot -> PaperScreenEffect.draw(brush, shot, partialTick);
				case BlackoutEntity splash -> BlackoutEffect.draw(brush, splash, partialTick);
				case InkBlotEntity blot -> BlackoutEffect.draw(brush, blot, partialTick);
				case CranesEntity flock -> CranesEffect.draw(brush, flock, partialTick);
				case InkwellEntity well -> InkwellEffect.draw(brush, well, partialTick);
				case SealEntity seal -> SealEffect.draw(brush, seal, partialTick);
				case InkPeakEntity peak -> LivingPaintingEffect.draw(brush, peak, partialTick);
				case LivingPaintingEntity painting -> LivingPaintingEffect.draw(brush, painting, partialTick);
				default -> {
				}
			}
		}
		brush.alpha(1.0f).rim(InkBrush.USUAL_RIM);
		InkSlideEffect.draw(brush, partialTick);
		buffers.endBatch(InkBrush.RENDER_TYPE);
	}
}
