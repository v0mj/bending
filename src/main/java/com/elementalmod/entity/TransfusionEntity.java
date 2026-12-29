package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Blood;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** One stream of blood from somebody to its owner. Every pull hurts the one and heals the other. */
public class TransfusionEntity extends BentEntity implements BentBlood {
	/** When the head of the stream leaves the target, and when it arrives. */
	public static final int START_TICK = 4;
	public static final int ARRIVE_TICK = 12;
	private static final int PULL_INTERVAL_TICKS = 9;
	private static final int PULLS = 4;
	public static final int END_TICK = ARRIVE_TICK + PULL_INTERVAL_TICKS * PULLS;
	private static final double SNAPS_AT = 16.0;
	private static final float DAMAGE = 2.5f;
	private static final float HEALING = 1.0f;
	private static final float RICH_HEALING = 1.5f;

	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(TransfusionEntity.class, EntityDataSerializers.INT);

	public TransfusionEntity(EntityType<? extends TransfusionEntity> type, Level level) {
		super(type, level);
	}

	public TransfusionEntity(LivingEntity owner, LivingEntity target) {
		this(ModEntities.TRANSFUSION, owner.level());
		setOwner(owner);
		setPos(target.position());
		entityData.set(TARGET, target.getId());
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		LivingEntity target = target();
		if (owner == null || !owner.isAlive() || target == null || !target.isAlive() || target.isSpectator() || owner.distanceTo(target) > SNAPS_AT || tickCount >= END_TICK) {
			discard();
			return;
		}
		setPos(target.position());
		if (tickCount == 1) {
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, END_TICK, 1, false, false));
		}
		if (tickCount >= ARRIVE_TICK && (tickCount - ARRIVE_TICK) % PULL_INTERVAL_TICKS == 0 && Blood.strike(this, owner, target, DAMAGE)) {
			Blood.heal(owner, (BendingManager.has(owner, Skill.RICH_BLOOD) ? RICH_HEALING : HEALING) * Blood.power(owner));
			((ServerLevel) level()).sendParticles(ParticleTypes.HEART, owner.getX(), owner.getY(1.0) + 0.2, owner.getZ(), 1, 0.4, 0.2, 0.4, 0.0);
			level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.TRANSFUSION_HEAL, SoundSource.PLAYERS, 0.6f, 0.8f + 0.012f * tickCount);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
	}
}
