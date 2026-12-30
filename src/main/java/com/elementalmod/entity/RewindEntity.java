package com.elementalmod.entity;

import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Time;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Carries a player back along the way they came, much faster than they went it. In the end they are as healthy as they were there. */
public class RewindEntity extends TimeEntity {
	public static final int TICKS = 18;
	private static final float DAMAGE = 6.0f;
	private static final double WIDTH = 1.3;
	private final Set<Entity> hit = new HashSet<>();
	/** The newest place first. */
	private List<Time.Moment> way = List.of();

	public RewindEntity(EntityType<? extends RewindEntity> type, Level level) {
		super(type, level);
	}

	public RewindEntity(LivingEntity owner, List<Time.Moment> way) {
		super(ModEntities.REWIND, owner, owner.position());
		this.way = way;
	}

	public static boolean isTurningBack(@Nullable Entity entity) {
		return entity != null && entity.getVehicle() instanceof RewindEntity;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || way.isEmpty() || tickCount > 1 && owner.getVehicle() != this) {
			discard();
			return;
		}
		double share = Math.min(1.0, tickCount / (double) TICKS);
		Time.Moment there = way.get((int) Math.round((way.size() - 1) * share * share * (3.0 - 2.0 * share)));
		Vec3 before = position();
		setPos(there.place());
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, new AABB(before, position()).inflate(WIDTH, 1.0, WIDTH).expandTowards(0.0, 1.0, 0.0),
				other -> canHurt(owner, other) && !hit.contains(other) && (other.getBoundingBox().inflate(WIDTH).clip(before.add(0.0, 0.9, 0.0), position().add(0.0, 0.9, 0.0)).isPresent() || other.distanceTo(this) < WIDTH + 0.5))) {
			hit.add(other);
			if (Time.strike(this, owner, other, DAMAGE)) {
				level().playSound(null, other.getX(), other.getY(0.5), other.getZ(), ModSounds.HAND_HIT, SoundSource.PLAYERS, 0.9f, 1.2f);
			}
		}
		if (tickCount >= TICKS) {
			owner.stopRiding();
			owner.setDeltaMovement(Vec3.ZERO);
			owner.hurtMarked = true;
			owner.resetFallDistance();
			// They may have been in the air back then.
			owner.currentImpulseImpactPos = new Vec3(owner.getX(), level().getMinBuildHeight() - 1.0, owner.getZ());
			owner.setIgnoreFallDamageFromCurrentImpulse(true);
			owner.clearFire();
			float best = (float) way.stream().mapToDouble(Time.Moment::health).max().orElse(0.0);
			if (best > owner.getHealth()) {
				owner.heal(best - owner.getHealth());
			}
			Time.forget(owner);
			Time.spark((ServerLevel) level(), owner.position().add(0.0, 1.0, 0.0), 34, 0.4, 0.16);
			BendingMotion.REWIND_END.play(owner);
			play(ModSounds.REWIND_END, 1.0f, 1.0f);
			discard();
		}
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		moveFunction.accept(passenger, getX(), getY(), getZ());
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return position();
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(4.0);
	}
}
