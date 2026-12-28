package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * A long dragon of cloud that flies where its owner looks and rams whoever is in its way. The owner can ride
 * it. This entity is the place behind its head where the rider sits; the body behind it follows its way and is
 * only drawn. While the key is held it circles above the owner and grows longer.
 */
public class CloudDragonEntity extends WindEntity {
	private static final float LENGTH = 10.0f;
	private static final float LENGTH_FULL = 20.0f;
	private static final float SCALE_FULL = 1.35f;
	private static final int LASTING_TICKS = 180;
	private static final int LASTING_TICKS_FULL = 280;
	/** After a tap it still circles until it is there. */
	private static final int RISE_TICKS = 14;
	private static final double SPEED = 0.85;
	/** Share of the way toward where it should go that it turns in a tick. */
	private static final double TURN = 0.15;
	private static final double CIRCLE = 3.0;
	private static final double CIRCLE_TURN = 0.2;
	private static final double CIRCLE_HEIGHT = 2.6;
	private static final double AIM_RANGE = 34.0;
	/** This close to where it should go it flies on for a while before it turns, or it would only spin. */
	private static final double CLOSE = 3.5;
	private static final int OVERSHOOT_TICKS = 9;
	private static final double LEASH = 80.0;
	/** Above the feet of this entity, which is as high as the dragon and its rider together. */
	public static final double MIDDLE = 1.0;
	/** Where the feet of the rider are. A larger dragon has a higher back. */
	private static final double SEAT = 1.05;
	private static final double SEAT_FULL = 1.35;

	private static final float DAMAGE = 7.0f;
	private static final float DAMAGE_FULL = 12.0f;
	private static final float PLAYER_SHARE = 0.6f;
	private static final int STRIKE_INTERVAL_TICKS = 20;

	private static final EntityDataAccessor<Float> SIZE =
			SynchedEntityData.defineId(CloudDragonEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> HELD =
			SynchedEntityData.defineId(CloudDragonEntity.class, EntityDataSerializers.BOOLEAN);

	/** Whom it has rammed, and in which tick. */
	private final Map<Integer, Integer> struck = new HashMap<>();
	private Vec3 ahead = new Vec3(0.0, 0.0, 1.0);
	private double angle;
	private int freeTick = -1;
	private int overshoot;
	private float shownSize;
	private float oldSize;

	public CloudDragonEntity(EntityType<? extends CloudDragonEntity> type, Level level) {
		super(type, level);
	}

	public CloudDragonEntity(LivingEntity owner) {
		this(ModEntities.CLOUD_DRAGON, owner.level());
		setOwner(owner);
		// Unlike other wind it does not go through walls.
		noPhysics = false;
		angle = (owner.getYRot() + 90.0f) * Mth.DEG_TO_RAD;
		setPos(owner.position().add(0.0, 0.2, 0.0));
	}

	@Nullable
	public static CloudDragonEntity of(Player player) {
		return player.level().getEntitiesOfClass(CloudDragonEntity.class, player.getBoundingBox().inflate(LEASH + 4.0),
				dragon -> dragon.owner() == player && !dragon.isRemoved()).stream().findFirst().orElse(null);
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	/** The key was let go. */
	public void letGo() {
		entityData.set(HELD, false);
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public static float length(float size) {
		return Mth.lerp(size, LENGTH, LENGTH_FULL);
	}

	/** How much larger everything on it is than on one that was only tapped. */
	public static float scale(float size) {
		return Mth.lerp(size, 1.0f, SCALE_FULL);
	}

	/** Lets the owner climb on, or ends it if they already ride. */
	public void use(ServerPlayer owner) {
		if (owner.getVehicle() == this) {
			end();
		} else if (freeTick >= 0 && !owner.isPassenger()) {
			owner.startRiding(this, true);
			BendingMotion.DRAGON_MOUNT.play(owner);
			play(ModSounds.CLOUD_DRAGON_MOUNT, 0.8f, 1.2f);
		}
	}

	@Override
	public void tick() {
		super.tick();
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.level() != level() || distanceTo(owner) > LEASH
				|| freeTick >= 0 && tickCount - freeTick > Mth.lerpInt(shownSize, LASTING_TICKS, LASTING_TICKS_FULL)) {
			end();
			return;
		}
		if (isHeld() && !BendingManager.isHolding(owner, Abilities.CLOUD_DRAGON)) {
			letGo();
		}
		if (freeTick < 0) {
			circle(owner);
			if (!isHeld() && tickCount >= RISE_TICKS) {
				freeTick = tickCount;
				play(ModSounds.CLOUD_DRAGON_ROAR, 1.0f, 1.7f - 0.4f * shownSize);
			}
			return;
		}
		steer(owner);
		move(MoverType.SELF, ahead.scale(SPEED));
		resetFallDistance();
		strike(owner);
	}

	private void circle(ServerPlayer owner) {
		angle += CIRCLE_TURN;
		double risen = Math.min(1.0, tickCount / (double) RISE_TICKS);
		Vec3 place = owner.position().add(Math.cos(angle) * CIRCLE, CIRCLE_HEIGHT * risen + 0.3 * Math.sin(angle * 1.7), Math.sin(angle) * CIRCLE);
		Vec3 way = place.subtract(position());
		if (way.lengthSqr() > 1.0e-4) {
			ahead = way.normalize();
		}
		move(MoverType.SELF, way.length() > 1.0 ? way.normalize() : way);
	}

	private void steer(ServerPlayer owner) {
		Vec3 wish;
		if (owner.getVehicle() == this) {
			wish = owner.getLookAngle();
		} else {
			wish = aim(owner).subtract(position().add(0.0, MIDDLE, 0.0));
			if (wish.length() < CLOSE) {
				overshoot = OVERSHOOT_TICKS;
			}
			if (overshoot > 0) {
				overshoot--;
				// Up a little, so it loops instead of scraping over the ground.
				wish = ahead.add(0.0, 0.25, 0.0);
			}
			wish = wish.normalize();
		}
		if (wish.dot(ahead) < -0.9) {
			// Straight back it needs a side to turn to.
			wish = wish.add(new Vec3(-ahead.z, 0.1, ahead.x)).normalize();
		}
		ahead = ahead.lerp(wish, TURN).normalize();
	}

	/** Whoever the owner looks at, or else the place. */
	private Vec3 aim(ServerPlayer owner) {
		LivingEntity target = Targeting.find(owner, AIM_RANGE);
		if (target != null) {
			return target.getBoundingBox().getCenter();
		}
		Vec3 eye = owner.getEyePosition();
		return level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
	}

	private void strike(ServerPlayer owner) {
		AABB head = getBoundingBox().inflate(0.9, 0.3, 0.9).expandTowards(ahead.scale(2.6));
		for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, head, target -> canHurt(owner, target) && target.getVehicle() != this
				&& tickCount - struck.getOrDefault(target.getId(), -STRIKE_INTERVAL_TICKS) >= STRIKE_INTERVAL_TICKS)) {
			struck.put(target.getId(), tickCount);
			target.hurt(damageSources().thrown(this, owner), Mth.lerp(shownSize, DAMAGE, DAMAGE_FULL) * (target instanceof Player ? PLAYER_SHARE : 1.0f));
			if (!Targeting.isHeld(target)) {
				blowAway(target, new Vec3(ahead.x, 0.0, ahead.z).scale(1.0).add(0.0, 0.5, 0.0));
			}
			play(ModSounds.CLOUD_DRAGON_STRIKE, 1.0f, 0.9f);
		}
	}

	/** It dissolves, and whoever rides it falls softly. The cooldown starts now. */
	private void end() {
		ejectPassengers();
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.CLOUD_DRAGON);
		}
		play(ModSounds.CLOUD_DRAGON_END, 1.0f, 0.8f);
		discard();
	}

	/** How high above this entity the feet of the rider are. */
	public double seat() {
		return Mth.lerp(shownSize, SEAT, SEAT_FULL);
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction moveFunction) {
		moveFunction.accept(passenger, getX(), getY() + seat(), getZ());
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return position().add(0.0, seat(), 0.0);
	}

	/** Whoever gets off keeps the speed, and the fall does not hurt, however high it is. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer player) {
			RideEntity.releaseKeys(player);
			push(player, ahead.scale(SPEED).multiply(1.0, 0.3, 1.0).add(0.0, 0.25, 0.0));
			player.resetFallDistance();
			// The game only counts what somebody falls below this place, so it has to be below any ground.
			player.currentImpulseImpactPos = new Vec3(player.getX(), level().getMinBuildHeight() - 1.0, player.getZ());
			player.setIgnoreFallDamageFromCurrentImpulse(true);
		}
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(LENGTH_FULL);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(HELD, true);
	}
}
