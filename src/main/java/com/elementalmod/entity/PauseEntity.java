package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** The clock around somebody whose time stands still. All blows that hit them until it runs on arrive at once in the end. */
public class PauseEntity extends TimeEntity implements Holder {
	private static final int TICKS = 80;
	private static final int TICKS_PLAYER = 40;
	private static final int MORE_TICKS = 40;
	private static final int MORE_TICKS_PLAYER = 14;
	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(PauseEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TICKS_LEFT = SynchedEntityData.defineId(PauseEntity.class, EntityDataSerializers.INT);

	public PauseEntity(EntityType<? extends PauseEntity> type, Level level) {
		super(type, level);
	}

	public PauseEntity(LivingEntity owner, LivingEntity target) {
		super(ModEntities.PAUSE, owner, target.position());
		entityData.set(TARGET, target.getId());
		boolean more = BendingManager.has(owner, Skill.LONG_PAUSE);
		entityData.set(TICKS_LEFT, target instanceof Player ? TICKS_PLAYER + (more ? MORE_TICKS_PLAYER : 0) : TICKS + (more ? MORE_TICKS : 0));
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	/** How long it lasts in all. */
	public int ticks() {
		return entityData.get(TICKS_LEFT);
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return target() == target;
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity target = target();
		if (!level().isClientSide && (target == null || !target.isAlive() || target.isSpectator() || isAbandoned(64.0) || tickCount > ticks())) {
			discard();
			return;
		}
		if (target != null) {
			setPos(target.position());
			Stoppable.stop(target);
		}
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		// It stays with its target by itself.
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(4.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(TICKS_LEFT, TICKS);
	}
}
