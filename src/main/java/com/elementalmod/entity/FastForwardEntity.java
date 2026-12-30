package com.elementalmod.entity;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Lets everything somebody does run twice as fast: walking, blows, digging, and the waits between moves. */
public class FastForwardEntity extends TimeEntity {
	private static final int TICKS = 160;
	private static final int TICKS_LONG = 260;
	private static final int STEP_TICKS = 4;
	private static final ResourceLocation ID = ElementalMod.id("fast_forward");
	private static final List<net.minecraft.core.Holder<Attribute>> FASTER = List.of(Attributes.MOVEMENT_SPEED, Attributes.ATTACK_SPEED, Attributes.BLOCK_BREAK_SPEED);
	private static final double[] SHARES = {0.7, 1.0, 1.0};
	@Nullable
	private ServerPlayer hurried;

	public FastForwardEntity(EntityType<? extends FastForwardEntity> type, Level level) {
		super(type, level);
	}

	public FastForwardEntity(ServerPlayer owner) {
		super(ModEntities.FAST_FORWARD, owner, owner.position());
		hurried = owner;
		for (int i = 0; i < SHARES.length; i++) {
			owner.getAttribute(FASTER.get(i)).addOrUpdateTransientModifier(new AttributeModifier(ID, SHARES[i], AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}

	public void end() {
		if (hurried != null) {
			FASTER.forEach(attribute -> hurried.getAttribute(attribute).removeModifier(ID));
			BendingManager.startCooldown(hurried, Abilities.FAST_FORWARD);
			play(ModSounds.FORWARD_END, 0.9f, 1.0f);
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
		if (owner() != hurried || isAbandoned(24.0) || tickCount > (BendingManager.has(hurried, Skill.LONG_FORWARD) ? TICKS_LONG : TICKS)) {
			end();
		} else if (tickCount % STEP_TICKS == 0) {
			BendingManager.set(hurried, BendingManager.get(hurried).withFasterCooldowns(STEP_TICKS, hurried.level().getGameTime()));
		}
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		// It follows its owner by itself.
	}
}
