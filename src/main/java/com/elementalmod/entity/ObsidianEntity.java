package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Lava;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Lava that closes around its owner and hardens. Nothing gets through, and they cannot walk until it bursts, which the same
 * key does early. The pieces cut everybody close.
 */
public class ObsidianEntity extends LavaEntity {
	/** The lava has closed above the head and turns to stone. */
	public static final int HARD_TICKS = 7;
	public static final int FADE_TICKS = 12;
	private static final int SOONEST_BURST = 11;
	private static final int LIFE_TICKS = 64;
	private static final int THICK_TICKS = 40;
	private static final double RADIUS = 5.0;
	private static final double SHARP_RADIUS = 7.0;
	private static final float DAMAGE = 9.0f;
	private static final float SHARP_DAMAGE = 13.0f;
	private static final float TOUCH_DAMAGE = 2.0f;
	private static final double ROOM = 1.5;

	private static final EntityDataAccessor<Integer> HITS = SynchedEntityData.defineId(ObsidianEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(ObsidianEntity.class, EntityDataSerializers.BOOLEAN);

	private int endTicks;

	public ObsidianEntity(EntityType<? extends ObsidianEntity> type, Level level) {
		super(type, level);
	}

	public ObsidianEntity(LivingEntity owner) {
		super(ModEntities.OBSIDIAN, owner, owner.position());
	}

	/** The one that still protects a player, or null. */
	@Nullable
	public static ObsidianEntity of(Player player) {
		return player.level().getEntitiesOfClass(ObsidianEntity.class, player.getBoundingBox().inflate(4.0),
				shell -> shell.owner() == player && !shell.isRemoved() && !shell.isBurst()).stream().findFirst().orElse(null);
	}

	public int hits() {
		return entityData.get(HITS);
	}

	public boolean isBurst() {
		return entityData.get(BURST);
	}

	/** Ticks since it burst. Each side counts for itself. */
	public int endTicks() {
		return endTicks;
	}

	/** Whether a shell keeps this blow away from a player. Whoever hits it up close burns their hand. */
	public static boolean blocks(ServerPlayer player, DamageSource source) {
		ObsidianEntity shell = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? null : of(player);
		if (shell == null) {
			return false;
		}
		shell.entityData.set(HITS, shell.hits() + 1);
		shell.play(ModSounds.OBSIDIAN_BLOCK, 0.9f, 1.0f);
		if (source.getDirectEntity() instanceof LivingEntity attacker && canHurt(player, attacker) && attacker.invulnerableTime == 0) {
			Lava.strike(shell, player, attacker, TOUCH_DAMAGE);
			Lava.push(attacker, player.position(), 0.5, 0.2);
		}
		return true;
	}

	/** Returns whether it was hard enough to burst. */
	public boolean burst() {
		if (isBurst() || tickCount < SOONEST_BURST) {
			return false;
		}
		entityData.set(BURST, true);
		if (!(owner() instanceof ServerPlayer owner)) {
			return true;
		}
		BendingManager.startCooldown(owner, Abilities.OBSIDIAN);
		play(ModSounds.OBSIDIAN_BURST, 1.4f, 1.0f);
		if (!owner.isAlive()) {
			return true;
		}
		BendingMotion.OBSIDIAN_BURST.play(owner);
		boolean sharp = BendingManager.has(owner, Skill.SHARP_GLASS);
		double radius = sharp ? SHARP_RADIUS : RADIUS;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(radius),
				other -> canHurt(owner, other) && other.distanceTo(owner) < radius && owner.hasLineOfSight(other))) {
			float near = 1.0f - (float) (other.distanceTo(owner) / radius);
			if (Lava.strike(this, owner, other, (sharp ? SHARP_DAMAGE : DAMAGE) * Math.min(1.0f, 0.55f + 0.7f * near))) {
				Lava.push(other, owner.position(), 0.7 + 0.5 * near, 0.35);
			}
		}
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (isBurst()) {
			endTicks++;
		} else if (owner != null) {
			setPos(owner.position());
		}
		if (level().isClientSide) {
			return;
		}
		if (owner == null || endTicks > FADE_TICKS) {
			discard();
			return;
		}
		if (isBurst()) {
			return;
		}
		if (tickCount == HARD_TICKS) {
			play(ModSounds.OBSIDIAN_HARDEN, 1.0f, 1.0f);
		}
		if (tickCount <= HARD_TICKS) {
			// Nobody else has room in it.
			level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(ROOM), other -> canHurt(owner, other) && other.distanceTo(owner) < ROOM + 0.4)
					.forEach(other -> Lava.push(other, owner.position(), 0.55, 0.15));
		}
		if (!owner.isAlive() || owner.isSpectator() || owner.isPassenger() || tickCount > LIFE_TICKS + (BendingManager.has(owner, Skill.THICK_CRUST) ? THICK_TICKS : 0)) {
			burst();
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(3.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(HITS, 0);
		builder.define(BURST, false);
	}
}
