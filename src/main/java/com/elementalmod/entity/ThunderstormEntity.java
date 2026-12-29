package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Lightning;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Thunderstorm. A dark cloud above the player that goes along with them. Each press of the key calls one bolt down out
 * of it, to where the player looks.
 */
public class ThunderstormEntity extends FireEntity implements BentLightning {
	/** Until the cloud has gathered, and until it is gone again. */
	public static final int GATHER_TICKS = 16;
	public static final int LEAVE_TICKS = 24;
	private static final int LIFE_TICKS = 320;
	private static final int STRIKES = 6;
	/** What Heavy Clouds adds. */
	private static final int HEAVY_CLOUDS_STRIKES = 3;
	private static final int STRIKE_INTERVAL_TICKS = 8;
	private static final double HEIGHT = 13.0;
	private static final double LOWEST = 4.5;
	private static final double FOLLOWING = 0.08;
	private static final double RANGE = 34.0;
	private static final double RADIUS = 3.0;
	private static final float DAMAGE = 9.0f;
	private static final double SEARCH_RADIUS = 40.0;

	private static final EntityDataAccessor<Boolean> LEAVING = SynchedEntityData.defineId(ThunderstormEntity.class, EntityDataSerializers.BOOLEAN);

	private int left = STRIKES;
	private int nextStrike = GATHER_TICKS - 2;
	/** Ticks since it began to leave. Each side counts for itself. */
	private int leaveTicks;

	public ThunderstormEntity(EntityType<? extends ThunderstormEntity> type, Level level) {
		super(type, level);
	}

	public ThunderstormEntity(LivingEntity owner) {
		super(ModEntities.THUNDERSTORM, owner);
		setPos(above(owner));
		if (BendingManager.has(owner, Skill.HEAVY_CLOUDS)) {
			left += HEAVY_CLOUDS_STRIKES;
		}
	}

	/** The storm that still strikes for a player, or null. */
	@Nullable
	public static ThunderstormEntity of(Player player) {
		return player.level().getEntitiesOfClass(ThunderstormEntity.class, player.getBoundingBox().inflate(SEARCH_RADIUS),
				storm -> storm.owner() == player && !storm.isLeaving() && !storm.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isLeaving() {
		return entityData.get(LEAVING);
	}

	public int leaveTicks() {
		return leaveTicks;
	}

	/** Below a roof the cloud hangs lower. */
	private Vec3 above(LivingEntity owner) {
		Vec3 from = owner.getEyePosition();
		HitResult roof = level().clip(new ClipContext(from, from.add(0.0, HEIGHT, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
		double high = roof.getType() == HitResult.Type.MISS ? HEIGHT : Math.max(LOWEST, roof.getLocation().y - from.y - 1.0);
		return new Vec3(from.x, from.y + high, from.z);
	}

	/** Calls one bolt down. Returns how many are left. */
	public void strike() {
		if (!(owner() instanceof ServerPlayer owner) || tickCount < nextStrike) {
			return;
		}
		nextStrike = tickCount + STRIKE_INTERVAL_TICKS;
		LivingEntity target = Targeting.aimedAt(owner, RANGE);
		Vec3 place = target != null ? target.position() : lookedAt(owner);
		double angle = random.nextDouble() * Mth.TWO_PI;
		// It leaves the cloud somewhere on the side of the target.
		Vec3 toward = place.subtract(position()).multiply(1.0, 0.0, 1.0);
		Vec3 from = position().add(toward.normalize().scale(Math.min(4.0, toward.length()))).add(Math.cos(angle), 0.0, Math.sin(angle));
		BoltEntity bolt = new BoltEntity(owner, List.of(from, place), 1.0f, false);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(place, 2.0 * RADIUS, 2.0 * RADIUS, 2.0 * RADIUS), other -> canHurt(owner, other))) {
			double away = Math.max(0.0, other.position().distanceTo(place) - other.getBbWidth() / 2.0);
			if (away < RADIUS && Lightning.strike(bolt, owner, other, DAMAGE * (float) (1.0 - 0.5 * away / RADIUS))) {
				Vec3 out = other.position().subtract(place);
				other.knockback(0.4, -out.x, -out.z);
			}
		}
		level().addFreshEntity(bolt);
		BendingMotion.THUNDERSTORM_STRIKE.play(owner);
		level().playSound(null, place.x, place.y, place.z, ModSounds.STORM_STRIKE, SoundSource.PLAYERS, 2.0f, 0.95f + 0.15f * random.nextFloat());
		if (--left == 0) {
			leave(owner);
		}
	}

	private Vec3 lookedAt(ServerPlayer owner) {
		Vec3 eye = owner.getEyePosition();
		Vec3 end = level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		// Out of the air down to the ground.
		return level().clip(new ClipContext(end.add(0.0, 0.1, 0.0), end.subtract(0.0, 40.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, owner)).getLocation();
	}

	private void leave(ServerPlayer owner) {
		entityData.set(LEAVING, true);
		BendingManager.startCooldown(owner, Abilities.THUNDERSTORM);
	}

	@Override
	public void tick() {
		super.tick();
		if (isLeaving()) {
			leaveTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator() || leaveTicks > LEAVE_TICKS || owner.distanceTo(this) > SEARCH_RADIUS) {
			if (owner() instanceof ServerPlayer owner && !isLeaving()) {
				leave(owner);
			}
			discard();
			return;
		}
		setPos(position().lerp(above(owner), FOLLOWING));
		if (tickCount == LIFE_TICKS && !isLeaving()) {
			leave(owner);
		}
		if (tickCount % 50 == 20 && !isLeaving()) {
			play(ModSounds.STORM_RUMBLE, 1.4f, 0.8f);
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(12.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LEAVING, false);
	}
}
