package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Lava;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * A volcano that breaks out of the ground. It grows while the key is held, then it erupts and throws lava at everybody
 * around, until it sinks back.
 */
public class VolcanoEntity extends LavaEntity {
	/** It is out of the ground. Before that it cannot erupt. */
	public static final int RISE_TICKS = 14;
	public static final int SINK_TICKS = 18;
	private static final double AIM_RANGE = 28.0;
	/** Nobody wants it on their own feet. */
	private static final double NEAREST = 7.5;
	private static final int ERUPT_TICKS = 110;
	private static final int ERUPT_TICKS_FULL = 160;
	private static final int SPIT_INTERVAL = 8;
	private static final int SPIT_INTERVAL_FULL = 5;
	private static final double RANGE = 13.0;
	private static final double RANGE_FULL = 20.0;
	private static final float BLAST_DAMAGE = 8.0f;
	private static final float BLAST_DAMAGE_FULL = 15.0f;
	private static final double BLAST_REACH = 2.5;
	private static final float SLOPE_DAMAGE = 3.0f;
	/** How long a bomb is in the air. */
	private static final double FLIGHT_TICKS = 34.0;

	private static final EntityDataAccessor<BlockState> GROUND = SynchedEntityData.defineId(VolcanoEntity.class, EntityDataSerializers.BLOCK_STATE);
	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(VolcanoEntity.class, EntityDataSerializers.FLOAT);
	/** Its age when it erupted, or 0. */
	private static final EntityDataAccessor<Integer> ERUPTED = SynchedEntityData.defineId(VolcanoEntity.class, EntityDataSerializers.INT);
	/** Its age when it began to sink, or 0. */
	private static final EntityDataAccessor<Integer> SINKS = SynchedEntityData.defineId(VolcanoEntity.class, EntityDataSerializers.INT);
	/** How many bombs it has thrown. */
	private static final EntityDataAccessor<Integer> SPAT = SynchedEntityData.defineId(VolcanoEntity.class, EntityDataSerializers.INT);

	private boolean letGo;
	private float shownSize;
	private float oldSize;

	public VolcanoEntity(EntityType<? extends VolcanoEntity> type, Level level) {
		super(type, level);
	}

	public VolcanoEntity(ServerPlayer owner, Vec3 place, BlockState ground) {
		super(ModEntities.VOLCANO, owner, place);
		entityData.set(GROUND, ground);
	}

	/** Where a player who looks around would put one. */
	public static Vec3 placeFor(ServerPlayer player) {
		Vec3 place = Ground.lookedAt(player, AIM_RANGE);
		Vec3 way = place.subtract(player.position()).multiply(1.0, 0.0, 1.0);
		if (way.length() < NEAREST) {
			Vec3 ahead = way.length() < 0.5 ? Vec3.directionFromRotation(0.0f, player.getYRot()) : way.normalize();
			place = Ground.surface(player, player.position().add(ahead.scale(NEAREST)), 2.0, 12.0);
		}
		return place;
	}

	/** The one a player still lets grow, or null. */
	@Nullable
	public static VolcanoEntity of(Player player) {
		return player.level().getEntitiesOfClass(VolcanoEntity.class, player.getBoundingBox().inflate(64.0),
				volcano -> volcano.owner() == player && !volcano.isRemoved() && !volcano.isErupting()).stream().findFirst().orElse(null);
	}

	public BlockState ground() {
		return entityData.get(GROUND);
	}

	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public static double height(float size) {
		return Mth.lerp(size, 3.4, 6.4);
	}

	public static double radius(float size) {
		return Mth.lerp(size, 2.7, 4.8);
	}

	/** Of the opening at the top. */
	public static double crater(float size) {
		return Mth.lerp(size, 0.75, 1.3);
	}

	public boolean isErupting() {
		return entityData.get(ERUPTED) != 0;
	}

	/** Ticks since it erupted, or a negative number. */
	public float eruptTicks(float partialTick) {
		return isErupting() ? tickCount - entityData.get(ERUPTED) + partialTick : -1.0f;
	}

	/** Ticks since it began to sink, or a negative number. */
	public float sinkTicks(float partialTick) {
		return entityData.get(SINKS) != 0 ? tickCount - entityData.get(SINKS) + partialTick : -1.0f;
	}

	public int spat() {
		return entityData.get(SPAT);
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	public void letGo() {
		letGo = true;
	}

	@Override
	public void tick() {
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator()) {
			discard();
			return;
		}
		if (entityData.get(SINKS) != 0) {
			if (tickCount > entityData.get(SINKS) + SINK_TICKS) {
				discard();
			}
			return;
		}
		float size = entityData.get(SIZE);
		pushAside(owner, size);
		if (!isErupting()) {
			if (tickCount % 10 == 5) {
				play(ModSounds.VOLCANO_RISE, 1.3f, 0.8f);
			}
			if (letGo && tickCount >= RISE_TICKS) {
				entityData.set(ERUPTED, tickCount);
				erupt(owner, size);
			}
			return;
		}
		int since = tickCount - entityData.get(ERUPTED);
		if (since > Mth.lerpInt(size, ERUPT_TICKS, ERUPT_TICKS_FULL)) {
			if (BendingManager.has(owner, Skill.LAST_GASP)) {
				spit(owner, size, 1.0f);
				play(ModSounds.VOLCANO_ERUPT, 1.6f, 1.2f);
			}
			entityData.set(SINKS, tickCount);
			play(ModSounds.VOLCANO_END, 1.3f, 0.8f);
		} else if (since % Mth.lerpInt(size, SPIT_INTERVAL, SPIT_INTERVAL_FULL) == 0) {
			spit(owner, size, 0.05f + 0.3f * size * random.nextFloat());
		}
	}

	private void erupt(ServerPlayer owner, float size) {
		BendingMotion.VOLCANO_ERUPT.play(owner);
		level().playSound(null, getX(), getY(), getZ(), ModSounds.VOLCANO_ERUPT, SoundSource.PLAYERS, 2.6f, 1.0f - 0.25f * size);
		double reach = radius(size) + BLAST_REACH;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position().add(0.0, 2.0, 0.0), 2.0 * reach, 12.0, 2.0 * reach),
				other -> canHurt(owner, other) && other.position().subtract(position()).horizontalDistance() < reach)) {
			if (Lava.strike(this, owner, other, Mth.lerp(size, BLAST_DAMAGE, BLAST_DAMAGE_FULL))) {
				Lava.push(other, position(), 0.7, 0.75);
			}
		}
	}

	/** It is solid, and its slopes burn. */
	private void pushAside(ServerPlayer owner, float size) {
		double height = height(size) * Math.min(1.0, tickCount / (double) RISE_TICKS);
		double radius = radius(size);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position().add(0.0, height / 2.0, 0.0), 2.0 * radius, height, 2.0 * radius))) {
			double up = Mth.clamp((other.getY() - getY()) / height, 0.0, 1.0);
			Vec3 out = other.position().subtract(position()).multiply(1.0, 0.0, 1.0);
			if (out.length() > Mth.lerp(up, radius, crater(size)) || other.isSpectator()) {
				continue;
			}
			boolean hurts = canHurt(owner, other);
			if (!hurts && other != owner) {
				continue;
			}
			if (hurts && tickCount % 10 == 0) {
				Lava.strike(this, owner, other, SLOPE_DAMAGE);
			}
			out = out.length() < 0.05 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
			push(other, out.scale(0.42).add(0.0, 0.16, 0.0));
		}
	}

	/** Throws a bomb at somebody around, or anywhere if there is nobody. */
	private void spit(ServerPlayer owner, float size, float bombSize) {
		double range = Mth.lerp(size, RANGE, RANGE_FULL);
		List<LivingEntity> enemies = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range, 8.0, range),
				other -> canHurt(owner, other) && other.distanceTo(this) < range);
		Vec3 goal;
		if (enemies.isEmpty() || bombSize < 1.0f && random.nextFloat() < 0.3f) {
			double angle = random.nextDouble() * Mth.TWO_PI;
			double far = radius(size) + 1.5 + random.nextDouble() * (range - radius(size) - 1.5);
			goal = position().add(Math.cos(angle) * far, 0.0, Math.sin(angle) * far);
		} else {
			LivingEntity target = bombSize >= 1.0f ? enemies.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElseThrow() : enemies.get(random.nextInt(enemies.size()));
			// Where they will be if they go on like this.
			goal = target.position().add(target.getDeltaMovement().multiply(1.0, 0.0, 1.0).scale(FLIGHT_TICKS * 0.4));
		}
		Vec3 mouth = position().add(0.0, height(size) + 0.3, 0.0);
		Vec3 way = goal.subtract(mouth);
		// The air slows everything that is thrown a little, so it has to start a bit faster.
		Vec3 velocity = new Vec3(way.x / FLIGHT_TICKS * 1.18, way.y / FLIGHT_TICKS + 0.5 * MagmaBombEntity.GRAVITY * FLIGHT_TICKS * 1.05, way.z / FLIGHT_TICKS * 1.18);
		level().addFreshEntity(new MagmaBombEntity(owner, mouth, velocity, bombSize, bombSize >= 1.0f));
		entityData.set(SPAT, spat() + 1);
		level().playSound(null, mouth.x, mouth.y, mouth.z, ModSounds.VOLCANO_SPIT, SoundSource.PLAYERS, 1.2f, 0.85f + 0.3f * random.nextFloat());
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(10.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(GROUND, Blocks.STONE.defaultBlockState());
		builder.define(SIZE, 0.0f);
		builder.define(ERUPTED, 0);
		builder.define(SINKS, 0);
		builder.define(SPAT, 0);
	}
}
