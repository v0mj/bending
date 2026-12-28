package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/** Two jaws of rock that come out of the ground on both sides of somebody, snap shut and hold them. */
public class StoneJawsEntity extends EarthEntity implements Holder {
	/** Ticks until they snap shut. */
	public static final int BITE_TICKS = 9;
	/** They sink back into the ground at the end. */
	public static final int SINK_TICKS = 6;
	private static final int HOLD_TICKS = 60;
	private static final int HOLD_TICKS_PLAYER = 36;
	private static final int TIGHT_TICKS = 30;
	/** Whoever is farther away than this when they shut has escaped. */
	private static final double CATCH_DISTANCE = 1.7;
	private static final double MAX_OWNER_DISTANCE = 36.0;
	private static final double SECOND_BITE_RANGE = 5.0;
	private static final float DAMAGE = 7.0f;
	private static final float PLAYER_SHARE = 0.6f;

	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(StoneJawsEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(StoneJawsEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(StoneJawsEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(StoneJawsEntity.class, EntityDataSerializers.FLOAT);
	/** The tick at which they let go, or 0 while they hold. */
	private static final EntityDataAccessor<Integer> SINKS = SynchedEntityData.defineId(StoneJawsEntity.class, EntityDataSerializers.INT);

	/** Whether these may bite somebody else as well. */
	private boolean first = true;

	public StoneJawsEntity(EntityType<? extends StoneJawsEntity> type, Level level) {
		super(type, level);
	}

	public StoneJawsEntity(LivingEntity owner, LivingEntity target, Vec3 place, BlockState ground) {
		super(ModEntities.STONE_JAWS, owner, place, ground);
		entityData.set(TARGET, target.getId());
		entityData.set(WIDTH, target.getBbWidth());
		entityData.set(HEIGHT, target.getBbHeight());
		Vec3 way = target.position().subtract(owner.position());
		entityData.set(FACING, (float) Math.toDegrees(Math.atan2(-way.x, way.z)));
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return !isSinking() && target() == target;
	}

	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	public float width() {
		return entityData.get(WIDTH);
	}

	public float height() {
		return entityData.get(HEIGHT);
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public boolean isSinking() {
		return entityData.get(SINKS) > 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (isSinking()) {
			if (tickCount >= entityData.get(SINKS) + SINK_TICKS) {
				discard();
			}
			return;
		}
		if (tickCount < BITE_TICKS) {
			return;
		}
		LivingEntity owner = owner();
		LivingEntity target = target();
		int held = tickCount - BITE_TICKS;
		if (owner == null || !owner.isAlive() || owner.distanceTo(this) > MAX_OWNER_DISTANCE || target == null || !target.isAlive() || target.isSpectator()
				|| held == 0 && target.position().subtract(position()).horizontalDistance() > CATCH_DISTANCE
				|| held >= (target instanceof Player ? HOLD_TICKS_PLAYER : HOLD_TICKS) + (BendingManager.has(owner, Skill.TIGHT_GRIP) ? TIGHT_TICKS : 0)) {
			play(held == 0 ? ModSounds.JAWS_SHUT : ModSounds.JAWS_SINK, 0.9f, 1.0f);
			entityData.set(SINKS, tickCount);
			return;
		}
		if (held == 0) {
			target.stopRiding();
			Ground.strike(this, owner, target, DAMAGE, PLAYER_SHARE);
			play(ModSounds.JAWS_SHUT, 1.2f, 0.9f);
			Ground.spray((ServerLevel) level(), ground(), position(), 26, 0.7, 0.6, 0.15);
			biteAgain(owner, target);
		}
		Vec3 way = position().subtract(target.position());
		push(target, new Vec3(way.x * 0.6, Math.max(-0.6, Math.min(0.2, way.y * 0.6)), way.z * 0.6));
		target.resetFallDistance();
		if (target instanceof Mob mob) {
			mob.getNavigation().stop();
		}
	}

	/** Second Bite: another pair of jaws goes for whoever is closest to the first one. */
	private void biteAgain(LivingEntity owner, LivingEntity bitten) {
		if (!first || !BendingManager.has(owner, Skill.SECOND_BITE)) {
			return;
		}
		level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SECOND_BITE_RANGE), other -> other != bitten && canHurt(owner, other)
				&& owner instanceof ServerPlayer player && Targeting.canHold(player, other)).stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(other -> {
			BlockState below = Ground.under(other);
			if (below != null) {
				StoneJawsEntity jaws = new StoneJawsEntity(owner, other, Ground.surface(other, other.position(), 0.3, Ground.REACH), below);
				jaws.first = false;
				level().addFreshEntity(jaws);
			}
		});
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
		builder.define(WIDTH, 0.6f);
		builder.define(HEIGHT, 1.8f);
		builder.define(FACING, 0.0f);
		builder.define(SINKS, 0);
	}
}
