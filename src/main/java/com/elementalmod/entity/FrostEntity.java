package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.Soaked;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A ring of frost that runs outward over the ground and turns everything wet in its way to ice: open
 * water, enemies who are soaked, and the water that others bend. It stays until the ice on the water has melted.
 */
public class FrostEntity extends Entity {
	/** The ring leaves the hands at this tick, and then grows by a block each tick. */
	public static final int START_TICKS = 4;
	public static final double RADIUS = 10.0;

	private static final double HEIGHT = 5.0;
	private static final int SEARCH_ABOVE = 1;
	private static final int SEARCH_BELOW = 5;
	/** In daylight the ice may melt sooner by itself. */
	private static final int ICE_TICKS = 240;
	private static final int MELT_TICKS = 30;

	@Nullable
	private ServerPlayer owner;
	/** Water that can still freeze, and where it already did. */
	private final List<BlockPos> water = new ArrayList<>();
	private final List<BlockPos> ice = new ArrayList<>();

	public FrostEntity(EntityType<? extends FrostEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public FrostEntity(Level level, ServerPlayer owner) {
		this(ModEntities.FROST, level);
		this.owner = owner;
		setPos(owner.position());
		findWater();
	}

	/** Whether there is anything around that would freeze. */
	public boolean hasWork() {
		return !water.isEmpty() || !level().getEntities(this, getBoundingBox().inflate(RADIUS), this::canFreeze).isEmpty();
	}

	/** How far the ring has come. */
	public static double radius(double age) {
		return Math.max(0.0, age - START_TICKS);
	}

	private void findWater() {
		BlockPos center = blockPosition();
		int reach = (int) RADIUS;
		for (BlockPos column : BlockPos.betweenClosed(center.offset(-reach, 0, -reach), center.offset(reach, 0, reach))) {
			if (distanceTo(column) > RADIUS) {
				continue;
			}
			for (int y = SEARCH_ABOVE; y >= -SEARCH_BELOW; y--) {
				BlockPos pos = column.above(y).immutable();
				if (level().getBlockState(pos).is(Blocks.WATER)) {
					if (level().getFluidState(pos).isSource() && level().getBlockState(pos.above()).isAir()) {
						water.add(pos);
					}
					break;
				}
			}
		}
	}

	private double distanceTo(BlockPos pos) {
		return Math.hypot(pos.getX() + 0.5 - getX(), pos.getZ() + 0.5 - getZ());
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		double radius = radius(tickCount);
		if (radius > 0.0 && radius <= RADIUS) {
			spread(radius);
		}
		if (tickCount > ICE_TICKS) {
			int count = Math.max(1, ice.size() / Math.max(1, ICE_TICKS + MELT_TICKS - tickCount));
			for (int i = 0; i < count && !ice.isEmpty(); i++) {
				melt(ice.removeLast());
			}
		}
		if (tickCount > START_TICKS + RADIUS && ice.isEmpty()) {
			discard();
		}
	}

	private void spread(double radius) {
		BlockState frozen = Blocks.FROSTED_ICE.defaultBlockState();
		water.removeIf(pos -> {
			if (distanceTo(pos) > radius) {
				return false;
			}
			// Not where somebody swims, and only where the player may build.
			if (owner != null && level().getBlockState(pos).is(Blocks.WATER) && owner.mayInteract(level(), pos)
					&& level().isUnobstructed(frozen, pos, CollisionContext.empty())) {
				level().setBlockAndUpdate(pos, frozen);
				ice.add(pos);
			}
			return true;
		});
		if (radius >= RADIUS) {
			Collections.shuffle(ice);
		}
		for (Entity entity : level().getEntities(this, getBoundingBox().inflate(radius, HEIGHT, radius), this::canFreeze)) {
			if (entity.distanceTo(this) > radius + 0.5) {
				continue;
			}
			if (entity instanceof LivingEntity target) {
				freeze(target);
			} else {
				freezeWater(entity);
			}
		}
	}

	private boolean canFreeze(Entity entity) {
		if (owner == null) {
			return false;
		}
		if (entity instanceof WaterShotEntity shot) {
			return shot.getOwner() != owner;
		}
		if (entity instanceof WaterSurfEntity surf) {
			return surf.getFirstPassenger() instanceof LivingEntity rider && Targeting.canHurt(owner, rider);
		}
		return entity instanceof LivingEntity target && !(target instanceof MirrorEntity) && Targeting.canHurt(owner, target)
				&& Soaked.isWet(target) && !target.getType().is(ConventionalEntityTypeTags.BOSSES)
				&& !((Freezable) target).elementalmod$isFrozen()
				// Someone in a Water Prison is wet all over. Other moves keep whom they hold.
				&& (!Targeting.isHeld(target) || prisonAround(target) != null) && owner.hasLineOfSight(target);
	}

	@Nullable
	private static WaterPrisonEntity prisonAround(LivingEntity target) {
		return target.level().getEntitiesOfClass(WaterPrisonEntity.class, target.getBoundingBox().inflate(4.0),
				prison -> prison.isHolding(target)).stream().findFirst().orElse(null);
	}

	private void freeze(LivingEntity target) {
		WaterPrisonEntity prison = prisonAround(target);
		if (prison != null) {
			prison.discard();
		}
		target.stopRiding();
		level().addFreshEntity(new FrozenEntity(level(), target));
		level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.FREEZE_CATCH, SoundSource.PLAYERS, 1.0f, 0.7f);
	}

	/** The water that somebody else bends turns to ice and falls to pieces. */
	private void freezeWater(Entity bent) {
		bent.ejectPassengers();
		bent.discard();
		level().playSound(null, bent.getX(), bent.getY(), bent.getZ(), ModSounds.FREEZE_SHATTER, SoundSource.PLAYERS, 0.8f, 1.2f);
		if (level() instanceof ServerLevel server) {
			server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
					bent.getX(), bent.getY(0.5), bent.getZ(), 40, 0.3, 0.3, 0.3, 0.2);
		}
	}

	private void melt(BlockPos pos) {
		if (level().getBlockState(pos).is(Blocks.FROSTED_ICE)) {
			level().setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
		}
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
