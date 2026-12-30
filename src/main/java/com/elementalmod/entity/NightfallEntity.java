package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Shadow;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** A dome of night. Whoever is in it sees nothing, and something bites them in the dark. */
public class NightfallEntity extends ShadowEntity {
	public static final int GROW_TICKS = 14;
	public static final int FADE_TICKS = 16;
	private static final double RADIUS = 10.0;
	private static final double RADIUS_WIDE = 14.0;
	private static final int TICKS = 200;
	private static final int TICKS_LONG = 280;
	private static final int BITE_TICKS = 20;
	private static final float DAMAGE = 2.0f;
	private static final int BLIND_TICKS = 30;
	private static final EntityDataAccessor<Boolean> WIDE = SynchedEntityData.defineId(NightfallEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> FADING = SynchedEntityData.defineId(NightfallEntity.class, EntityDataSerializers.BOOLEAN);
	private int fadeTicks;

	public NightfallEntity(EntityType<? extends NightfallEntity> type, Level level) {
		super(type, level);
	}

	public NightfallEntity(LivingEntity owner) {
		super(ModEntities.NIGHTFALL, owner, owner.position());
		entityData.set(WIDE, BendingManager.has(owner, Skill.WIDE_NIGHT));
	}

	@Nullable
	public static NightfallEntity of(Player player) {
		return player.level().getEntitiesOfClass(NightfallEntity.class, player.getBoundingBox().inflate(48.0),
				night -> night.owner() == player && !night.isFading() && !night.isRemoved()).stream().findFirst().orElse(null);
	}

	public double radius() {
		return entityData.get(WIDE) ? RADIUS_WIDE : RADIUS;
	}

	public boolean isFading() {
		return entityData.get(FADING);
	}

	public int fadeTicks() {
		return fadeTicks;
	}

	public void end() {
		if (!isFading()) {
			entityData.set(FADING, true);
			play(ModSounds.NIGHT_END, 1.2f, 1.0f);
			if (owner() instanceof ServerPlayer owner) {
				BendingManager.startCooldown(owner, Abilities.NIGHTFALL);
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (isFading()) {
			if (++fadeTicks > FADE_TICKS && !level().isClientSide) {
				discard();
			}
			return;
		}
		if (level().isClientSide) {
			return;
		}
		if (isAbandoned(60.0) || tickCount > (entityData.get(WIDE) ? TICKS_LONG : TICKS) || !(owner() instanceof ServerPlayer owner)) {
			end();
			return;
		}
		if (tickCount < GROW_TICKS || tickCount % (BITE_TICKS / 2) != 0) {
			return;
		}
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius()), other -> canHurt(owner, other) && other.distanceTo(this) < radius())) {
			Ink.blind(owner, other, BLIND_TICKS);
			if (tickCount % BITE_TICKS == 0 && (other instanceof Enemy || other instanceof Player) && Shadow.strike(this, owner, other, DAMAGE)) {
				level().playSound(null, other.getX(), other.getY(0.5), other.getZ(), ModSounds.CLAWS_HIT, SoundSource.PLAYERS, 0.5f, 1.3f);
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(16.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(WIDE, false);
		builder.define(FADING, false);
	}
}
