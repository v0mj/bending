package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.bending.Time;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** The player as they were two seconds ago. Every blow of theirs is struck a second time by it. */
public class PastSelfEntity extends TimeEntity {
	/** How far behind it is. */
	public static final int BEHIND_TICKS = 40;
	public static final int FADE_TICKS = 12;
	private static final int TICKS = 400;
	private static final int TICKS_LONG = 600;
	private static final float SHARE = 0.5f;
	private static final float SHARE_LOUD = 0.75f;
	private static final int MOST_BLOWS = 40;
	private static final EntityDataAccessor<Boolean> FADING = SynchedEntityData.defineId(PastSelfEntity.class, EntityDataSerializers.BOOLEAN);
	private final Deque<Blow> blows = new ArrayDeque<>();
	private int fadeTicks;

	public PastSelfEntity(EntityType<? extends PastSelfEntity> type, Level level) {
		super(type, level);
	}

	public PastSelfEntity(LivingEntity owner) {
		super(ModEntities.PAST_SELF, owner, owner.position());
	}

	@Override
	public boolean isEnding() {
		return entityData.get(FADING);
	}

	public int fadeTicks() {
		return fadeTicks;
	}

	public void remember(LivingEntity target, float damage) {
		if (blows.size() < MOST_BLOWS) {
			blows.addLast(new Blow(target, damage, tickCount + BEHIND_TICKS));
		}
	}

	public void end() {
		if (!isEnding()) {
			entityData.set(FADING, true);
			play(ModSounds.PAST_END, 0.9f, 1.0f);
			if (owner() instanceof ServerPlayer owner) {
				BendingManager.startCooldown(owner, Abilities.PAST_SELF);
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (isEnding()) {
			if (++fadeTicks > FADE_TICKS && !level().isClientSide) {
				discard();
			}
			return;
		}
		if (level().isClientSide) {
			return;
		}
		if (isAbandoned(80.0) || !(owner() instanceof ServerPlayer owner) || tickCount > (BendingManager.has(owner, Skill.LOUD_ECHO) ? TICKS_LONG : TICKS)) {
			end();
			return;
		}
		List<Time.Moment> trail = Time.trail(owner, BEHIND_TICKS);
		if (!trail.isEmpty()) {
			setPos(trail.getLast().place());
		}
		while (!blows.isEmpty() && blows.getFirst().at <= tickCount) {
			Blow blow = blows.removeFirst();
			if (blow.target.isAlive() && !blow.target.isRemoved() && blow.target.level() == level() && canHurt(owner, blow.target)) {
				// Its share for players is already in the blow that it repeats.
				blow.target.invulnerableTime = 0;
				if (blow.target.hurt(damageSources().thrown(this, owner), blow.damage * (BendingManager.has(owner, Skill.LOUD_ECHO) ? SHARE_LOUD : SHARE))) {
					Time.spark((ServerLevel) level(), blow.target.getBoundingBox().getCenter(), 12, 0.3, 0.16);
					level().playSound(null, blow.target.getX(), blow.target.getY(0.5), blow.target.getZ(), ModSounds.PAST_HIT, SoundSource.PLAYERS, 0.8f, 1.2f);
				}
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(4.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FADING, false);
	}

	private record Blow(LivingEntity target, float damage, int at) {
	}
}
