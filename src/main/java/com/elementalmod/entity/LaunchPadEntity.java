package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.Ground;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A pillar that shoots out of the ground and throws whoever stands on it into the sky. */
public class LaunchPadEntity extends EarthEntity {
	/** Ticks until it is up. The throw comes a tick before that, or the pillar would run into the feet. */
	public static final int RISE_TICKS = 3;
	private static final int THROW_TICK = 2;
	public static final int STAND_TICKS = 12;
	public static final int SINK_TICKS = 9;
	private static final double RADIUS = 1.15;
	private static final float DAMAGE = 6.0f;
	private static final float PLAYER_SHARE = 0.6f;
	private static final double OWN_LIFT = 1.55;
	private static final double OWN_AHEAD = 1.0;
	private static final double LIFT = 1.2;
	private static final double LIFT_PLAYER = 0.95;

	private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(LaunchPadEntity.class, EntityDataSerializers.FLOAT);

	public LaunchPadEntity(EntityType<? extends LaunchPadEntity> type, Level level) {
		super(type, level);
	}

	/** @param reach how high above the surface whoever it throws is right now */
	public LaunchPadEntity(LivingEntity owner, Vec3 place, BlockState ground, double reach) {
		super(ModEntities.LAUNCH_PAD, owner, place, ground);
		entityData.set(HEIGHT, 2.6f + (float) Mth.clamp(reach, 0.0, Ground.REACH));
	}

	public float height() {
		return entityData.get(HEIGHT);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (tickCount == THROW_TICK && owner() instanceof ServerPlayer owner) {
			launch(owner);
		} else if (tickCount > RISE_TICKS + STAND_TICKS + SINK_TICKS) {
			discard();
		}
	}

	private void launch(ServerPlayer owner) {
		AABB column = new AABB(position(), position()).inflate(RADIUS, 0.0, RADIUS).expandTowards(0.0, height() + 0.6, 0.0);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, column, other -> other == owner || canHurt(owner, other))) {
			if (other == owner) {
				Vec3 look = owner.getLookAngle();
				push(owner, new Vec3(look.x * OWN_AHEAD, OWN_LIFT, look.z * OWN_AHEAD));
				owner.resetFallDistance();
				// The game only counts what somebody falls below this place, so it has to be below any ground.
				owner.currentImpulseImpactPos = new Vec3(owner.getX(), level().getMinBuildHeight() - 1.0, owner.getZ());
				owner.setIgnoreFallDamageFromCurrentImpulse(true);
				continue;
			}
			Ground.strike(this, owner, other, DAMAGE, PLAYER_SHARE);
			double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			if (kept > 0.0 && !Targeting.isHeld(other)) {
				push(other, new Vec3(0.0, (other instanceof Player ? LIFT_PLAYER : LIFT) * kept, 0.0));
			}
		}
		play(ModSounds.LAUNCH_PAD, 1.3f, 1.0f);
		Ground.spray((ServerLevel) level(), ground(), position(), 34, 0.8, 0.8, 0.25);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(1.0, 8.0, 1.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(HEIGHT, 2.6f);
	}
}
