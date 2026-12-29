package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Lava;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * A slab of the ground that slides on a river of lava. Whoever is in its way is rammed aside, and the river behind it burns
 * everybody who follows. It hugs the ground, and jump takes it over gaps.
 */
public class LavaSurfEntity extends RideEntity implements BentLava {
	/** Blocks per tick. */
	public static final double SPEED = 0.68;
	private static final double FAST_FLOW_SPEED = 0.84;
	/** Height of the rider above the ground. The slab and the lava are in between. */
	public static final double HEIGHT = 0.62;
	public static final double RIVER_RADIUS = 1.05;
	public static final int RIVER_TICKS = 70;
	public static final int LONG_RIVER_TICKS = 130;
	private static final double SPRING_REACH = 0.35;
	private static final double HOP = 0.72;
	private static final int HOP_PATIENCE_TICKS = 6;
	private static final double GRAVITY = 0.075;
	private static final double MAX_FALL_SPEED = 1.2;
	private static final double MAX_CLIMB_SPEED = 0.5;
	private static final double EXTRA_SPEED_KEPT = 0.985;
	private static final double LOOK_AHEAD_TICKS = 2.5;
	private static final double RAM_SPEED = 0.25;
	private static final float RAM_DAMAGE = 6.0f;
	private static final int RAM_INTERVAL_TICKS = 20;
	private static final int BURN_INTERVAL_TICKS = 10;
	private static final float BURN_DAMAGE = 2.0f;
	private static final float WAKE_DAMAGE = 4.0f;
	private static final int WAVE_DROPS = 5;

	private static final EntityDataAccessor<BlockState> GROUND = SynchedEntityData.defineId(LavaSurfEntity.class, EntityDataSerializers.BLOCK_STATE);
	private static final EntityDataAccessor<Boolean> FASTER = SynchedEntityData.defineId(LavaSurfEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> LONG_RIVER = SynchedEntityData.defineId(LavaSurfEntity.class, EntityDataSerializers.BOOLEAN);

	private record Bed(Vec3 place, int tick) {
	}

	/** The river behind the slab, on the server. The newest last. */
	private final Deque<Bed> river = new ArrayDeque<>();
	private final Map<Integer, Integer> rammed = new HashMap<>();
	private final Map<Integer, Integer> burned = new HashMap<>();

	private boolean wasRising;
	private boolean hopping;
	private int ticksSincePress = HOP_PATIENCE_TICKS + 1;
	private int ticksSinceGround;

	public LavaSurfEntity(EntityType<? extends LavaSurfEntity> type, Level level) {
		super(type, level);
	}

	public LavaSurfEntity(LivingEntity rider, BlockState ground) {
		super(ModEntities.LAVA_SURF, rider.level(), rider);
		entityData.set(GROUND, ground);
		entityData.set(FASTER, BendingManager.has(rider, Skill.FAST_FLOW));
		entityData.set(LONG_RIVER, BendingManager.has(rider, Skill.BURNING_WAKE));
	}

	public BlockState ground() {
		return entityData.get(GROUND);
	}

	public int riverTicks() {
		return entityData.get(LONG_RIVER) ? LONG_RIVER_TICKS : RIVER_TICKS;
	}

	@Override
	protected SoundEvent endSound() {
		return ModSounds.LAVA_SURF_END;
	}

	@Override
	protected Vec3 glide(LivingEntity rider) {
		double speed = entityData.get(FASTER) ? FAST_FLOW_SPEED : SPEED;
		double before = getDeltaMovement().horizontalDistance();
		Vec3 flat = steered(rider, speed, 0.12, 0.05);
		if (before > speed && !isBraking() && !horizontalCollision && flat.lengthSqr() > 0.0) {
			flat = flat.normalize().scale(Math.max(flat.length(), Math.max(speed, before * EXTRA_SPEED_KEPT)));
		}
		ticksSincePress = isRising() && !wasRising ? 0 : ticksSincePress + 1;
		wasRising = isRising();
		double upward = getDeltaMovement().y;
		hopping &= upward > 0.0;
		double above = getY() - HEIGHT - Math.max(heightOf(surfaceBelow(position())), heightOf(surfaceBelow(position().add(flat.scale(LOOK_AHEAD_TICKS)).add(0.0, 1.0, 0.0))));
		ticksSinceGround = !hopping && above < SPRING_REACH ? 0 : ticksSinceGround + 1;
		if (!hopping && ticksSinceGround <= HOP_PATIENCE_TICKS && (isRising() || ticksSincePress <= HOP_PATIENCE_TICKS)) {
			upward = HOP;
			hopping = true;
			ticksSinceGround = HOP_PATIENCE_TICKS + 1;
			ticksSincePress = HOP_PATIENCE_TICKS + 1;
		} else if (hopping || above > SPRING_REACH) {
			upward = Math.max(upward - GRAVITY, -MAX_FALL_SPEED);
		} else {
			upward = Mth.clamp((upward - above * 0.26) * 0.7, -MAX_FALL_SPEED, MAX_CLIMB_SPEED);
		}
		return new Vec3(flat.x, upward, flat.z);
	}

	private static double heightOf(Surface surface) {
		return surface == null ? Double.NEGATIVE_INFINITY : surface.y();
	}

	/** The ride costs nothing. This is only the place that runs every tick on the server. */
	@Override
	protected boolean pay(ServerPlayer rider) {
		if (tickCount % 5 == 0) {
			BlockState below = Ground.under(level(), position());
			if (below != null) {
				entityData.set(GROUND, below);
			}
		}
		Surface surface = surfaceBelow(position());
		if (surface != null && getY() - surface.y() < HEIGHT + 0.6) {
			river.addLast(new Bed(new Vec3(getX(), surface.y(), getZ()), tickCount));
		}
		while (!river.isEmpty() && tickCount - river.getFirst().tick() > riverTicks()) {
			river.removeFirst();
		}
		burn(rider);
		Vec3 way = momentum().multiply(1.0, 0.0, 1.0);
		if (way.length() > RAM_SPEED) {
			ram(rider, way);
		}
		if (tickCount % 12 == 1) {
			level().playSound(null, getX(), getY(), getZ(), ModSounds.LAVA_SURF_RIDE, SoundSource.PLAYERS, 0.5f + 0.4f * (float) Math.min(1.0, way.length()), 0.9f + 0.2f * random.nextFloat());
		}
		return true;
	}

	private void burn(ServerPlayer rider) {
		if (river.isEmpty() || tickCount % 2 != 0) {
			return;
		}
		AABB area = new AABB(position(), position());
		for (Bed bed : river) {
			area = area.minmax(new AABB(bed.place(), bed.place()));
		}
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, area.inflate(1.5, 1.5, 1.5), other -> WindEntity.canHurt(rider, other)
				&& tickCount - burned.getOrDefault(other.getId(), -BURN_INTERVAL_TICKS) >= BURN_INTERVAL_TICKS)) {
			if (river.stream().anyMatch(bed -> Lava.covers(bed.place(), RIVER_RADIUS, other))) {
				burned.put(other.getId(), tickCount);
				Lava.strike(this, rider, other, entityData.get(LONG_RIVER) ? WAKE_DAMAGE : BURN_DAMAGE);
			}
		}
	}

	private void ram(ServerPlayer rider, Vec3 way) {
		Vec3 ahead = way.normalize();
		// By the time a client sees somebody, the slab is a bit further on.
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.7, 0.4, 0.7).expandTowards(way.scale(1.5)),
				other -> WindEntity.canHurt(rider, other) && tickCount - rammed.getOrDefault(other.getId(), -RAM_INTERVAL_TICKS) >= RAM_INTERVAL_TICKS)) {
			rammed.put(other.getId(), tickCount);
			burned.put(other.getId(), tickCount);
			if (Lava.strike(this, rider, other, RAM_DAMAGE)) {
				Vec3 beside = other.position().subtract(position()).multiply(1.0, 0.0, 1.0);
				beside = beside.subtract(ahead.scale(beside.dot(ahead)));
				beside = beside.length() < 0.05 ? new Vec3(-ahead.z, 0.0, ahead.x) : beside.normalize();
				if (!Targeting.isHeld(other)) {
					WindEntity.blowAway(other, ahead.scale(0.7).add(beside.scale(0.7)).add(0.0, 0.45, 0.0));
				}
				level().playSound(null, other.getX(), other.getY(), other.getZ(), ModSounds.LAVA_SURF_RAM, SoundSource.PLAYERS, 1.0f, 0.9f + 0.2f * random.nextFloat());
			}
		}
	}

	/** Breaking Wave: whoever jumps off at speed lets the front of the river fly on. */
	@Override
	protected void removePassenger(Entity passenger) {
		Vec3 way = momentum().multiply(1.0, 0.0, 1.0);
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer rider && rider.isAlive() && way.length() > RAM_SPEED && BendingManager.has(rider, Skill.BREAKING_WAVE)) {
			for (int i = 0; i < WAVE_DROPS; i++) {
				Vec3 out = way.normalize().yRot((i - WAVE_DROPS / 2) * 0.24f);
				level().addFreshEntity(new MagmaBombEntity(rider, position().add(out.scale(0.8)), out.scale(0.75).add(0.0, 0.3, 0.0), 0.05f, false));
			}
			level().playSound(null, getX(), getY(), getZ(), ModSounds.MAGMA_BURST, SoundSource.PLAYERS, 1.0f, 1.0f);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(4.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(GROUND, Blocks.STONE.defaultBlockState());
		builder.define(FASTER, false);
		builder.define(LONG_RIVER, false);
	}
}
