package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Blood;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/** Red Thorns. The blood in somebody turns hard and breaks out of them as thorns, which also stab whoever stands close. */
public class RedThornsEntity extends BentEntity implements BentBlood {
	/** When the thorns break out, when they fall apart again, and when that is over. */
	public static final int OUT_TICK = 5;
	public static final int CRUMBLE_TICK = 17;
	public static final int END_TICK = 24;
	private static final double REACH = 3.5;
	/** What Long Thorns adds. */
	private static final double LONG_THORNS = 2.0;
	private static final int MOST = 5;
	private static final float DAMAGE = 5.0f;
	private static final float STAB_DAMAGE = 3.5f;

	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(RedThornsEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<CompoundTag> STABBED = SynchedEntityData.defineId(RedThornsEntity.class, EntityDataSerializers.COMPOUND_TAG);

	public RedThornsEntity(EntityType<? extends RedThornsEntity> type, Level level) {
		super(type, level);
	}

	public RedThornsEntity(LivingEntity owner, LivingEntity target) {
		this(ModEntities.RED_THORNS, owner.level());
		setOwner(owner);
		setPos(target.position());
		entityData.set(TARGET, target.getId());
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	/** Whoever stands close enough to be stabbed too. */
	public List<LivingEntity> stabbed() {
		return IntStream.of(entityData.get(STABBED).getIntArray("Ids")).mapToObj(level()::getEntity)
				.filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).toList();
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity target = target();
		if (!(owner() instanceof ServerPlayer owner) || tickCount > END_TICK || target == null && tickCount < OUT_TICK) {
			discard();
			return;
		}
		if (target != null && target.isAlive()) {
			setPos(target.position());
		}
		if (tickCount == OUT_TICK) {
			breakOut(owner, Objects.requireNonNull(target));
		}
	}

	private void breakOut(ServerPlayer owner, LivingEntity target) {
		double reach = REACH + (BendingManager.has(owner, Skill.LONG_THORNS) ? LONG_THORNS : 0.0);
		List<LivingEntity> close = level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(reach), other -> other != target && canHurt(owner, other)
						&& other.distanceTo(target) < reach + other.getBbWidth() / 2.0 && target.hasLineOfSight(other)).stream()
				.sorted(Comparator.comparingDouble(target::distanceToSqr)).limit(MOST).toList();
		CompoundTag ids = new CompoundTag();
		ids.putIntArray("Ids", close.stream().mapToInt(LivingEntity::getId).toArray());
		entityData.set(STABBED, ids);
		Blood.strike(this, owner, target, DAMAGE);
		close.forEach(other -> Blood.strike(this, owner, other, STAB_DAMAGE));
		play(ModSounds.RED_THORNS_OUT, 1.0f, 1.0f);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(7.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(STABBED, new CompoundTag());
	}
}
