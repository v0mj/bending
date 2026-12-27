package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Heat;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A stream of fire out of its owner's mouth. It follows their look for as long as they hold the key and have breath. */
public class DragonBreathEntity extends FireEntity {
	/** The owner breathes in before the fire comes. */
	public static final int START_TICK = 6;
	private static final int BREATH_TICKS = 70;
	private static final double RANGE = 9.0;
	private static final double RANGE_DEEP = 12.0;
	/** Radius of the stream at the mouth, and how much wider it gets with every block. */
	private static final double WIDTH = 0.5;
	private static final double WIDENING = 0.17;
	private static final int HIT_INTERVAL_TICKS = 10;
	private static final int WARM_INTERVAL_TICKS = 4;
	private static final int SOUND_INTERVAL_TICKS = 7;
	private static final float DAMAGE = 4.0f;
	private static final float PLAYER_SHARE = 0.6f;

	private static final EntityDataAccessor<Boolean> DEEP =
			SynchedEntityData.defineId(DragonBreathEntity.class, EntityDataSerializers.BOOLEAN);

	private boolean letGo;

	public DragonBreathEntity(EntityType<? extends DragonBreathEntity> type, Level level) {
		super(type, level);
	}

	public DragonBreathEntity(LivingEntity owner) {
		super(ModEntities.DRAGON_BREATH, owner);
		entityData.set(DEEP, BendingManager.has(owner, Skill.DEEP_LUNGS));
		setPos(owner.position());
	}

	@Nullable
	public static DragonBreathEntity of(Player player) {
		return player.level().getEntitiesOfClass(DragonBreathEntity.class, player.getBoundingBox().inflate(8.0),
				breath -> breath.owner() == player && !breath.isRemoved()).stream().findFirst().orElse(null);
	}

	public double range() {
		return entityData.get(DEEP) ? RANGE_DEEP : RANGE;
	}

	public void letGo() {
		letGo = true;
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		if (level().isClientSide) {
			return;
		}
		int breath = tickCount - START_TICK;
		// Even a tap is a short puff of fire.
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator() || player.isUnderWater()
				|| breath > (entityData.get(DEEP) ? BREATH_TICKS * 3 / 2 : BREATH_TICKS) || letGo && breath > HIT_INTERVAL_TICKS) {
			discard();
			return;
		}
		if (breath < 0) {
			return;
		}
		if (breath % SOUND_INTERVAL_TICKS == 0) {
			play(ModSounds.DRAGON_BREATH, 0.9f, 0.9f);
		}
		if (breath % HIT_INTERVAL_TICKS == 3) {
			burn(player);
		}
		if (breath % WARM_INTERVAL_TICKS == 2) {
			warm(player);
		}
	}

	private void burn(ServerPlayer owner) {
		Vec3 mouth = owner.getEyePosition();
		Vec3 look = owner.getLookAngle();
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(range() + 1.0),
				other -> canHurt(owner, other) && owner.hasLineOfSight(other))) {
			Vec3 middle = other.getBoundingBox().getCenter();
			double along = middle.subtract(mouth).dot(look);
			if (along < 0.0 || along > range() + other.getBbWidth() / 2.0) {
				continue;
			}
			// The place in the middle of the stream that is closest to them has to be close enough to their body.
			Vec3 stream = mouth.add(look.scale(along));
			if (other.getBoundingBox().distanceToSqr(stream) > Math.pow(WIDTH + WIDENING * along, 2.0)) {
				continue;
			}
			if (Heat.strike(this, owner, other, DAMAGE, PLAYER_SHARE, 4.0f) && !Targeting.isHeld(other)) {
				other.knockback(0.2, -look.x, -look.z);
			}
		}
	}

	/** Melts snow and ice where the stream ends, and lights candles and campfires. It never sets the world on fire. */
	private void warm(ServerPlayer owner) {
		Vec3 mouth = owner.getEyePosition();
		BlockHitResult hit = level().clip(new ClipContext(mouth, mouth.add(owner.getLookAngle().scale(range())), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, owner));
		if (hit.getType() == HitResult.Type.MISS) {
			return;
		}
		for (BlockPos pos : BlockPos.betweenClosed(hit.getBlockPos().offset(-1, -1, -1), hit.getBlockPos().offset(1, 1, 1))) {
			if (!owner.mayBuild() || !level().mayInteract(owner, pos)) {
				continue;
			}
			BlockState state = level().getBlockState(pos);
			if (state.is(Blocks.SNOW)) {
				level().removeBlock(pos, false);
			} else if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
				level().setBlockAndUpdate(pos, level().dimensionType().ultraWarm() ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState());
			} else if (CampfireBlock.canLight(state) || CandleBlock.canLight(state)) {
				level().setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, true));
			}
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DEEP, false);
	}
}
