package com.elementalmod.entity;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Shadow;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Somebody who is only a shadow for a moment. Everything goes through them. */
public class FadeEntity extends ShadowEntity {
	private static final int TICKS = 40;
	private static final int TICKS_LONG = 64;
	private static final ResourceLocation SPEED = ElementalMod.id("fade");
	private static final double FASTER = 0.35;
	/** Only on the server. They may be in another world by the time it ends. */
	@Nullable
	private LivingEntity faded;

	public FadeEntity(EntityType<? extends FadeEntity> type, Level level) {
		super(type, level);
	}

	public FadeEntity(LivingEntity owner) {
		super(ModEntities.FADE, owner, owner.position());
		faded = owner;
		owner.getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(new AttributeModifier(SPEED, FASTER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
	}

	@Nullable
	public static FadeEntity of(Entity faded) {
		if (!(faded instanceof Player)) {
			return null;
		}
		return faded.level().getEntitiesOfClass(FadeEntity.class, faded.getBoundingBox().inflate(4.0),
				fade -> fade.owner() == faded && !fade.isRemoved()).stream().findFirst().orElse(null);
	}

	public static boolean isFaded(Entity entity) {
		return of(entity) != null;
	}

	public static void end(LivingEntity faded) {
		FadeEntity fade = of(faded);
		if (fade != null) {
			fade.comeBack();
		}
	}

	private void comeBack() {
		if (faded instanceof ServerPlayer owner) {
			owner.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPEED);
			Shadow.spray(owner.serverLevel(), owner.position().add(0.0, 1.0, 0.0), 24, 0.35, 0.06);
			BendingManager.startCooldown(owner, Abilities.FADE);
			play(ModSounds.FADE_END, 0.9f, 1.0f);
			discard();
			Shadow.surfaced(owner);
			return;
		}
		discard();
	}

	@Override
	public void tick() {
		super.tick();
		if (owner() != null) {
			setPos(owner().position());
		}
		if (level().isClientSide) {
			return;
		}
		if (owner() != faded || isAbandoned(20.0) || tickCount > (BendingManager.has(owner(), Skill.LONG_FADE) ? TICKS_LONG : TICKS)) {
			comeBack();
		} else if (tickCount % 10 == 1) {
			Shadow.loseSight(owner());
			owner().clearFire();
		}
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		// It follows its owner by itself.
	}
}
