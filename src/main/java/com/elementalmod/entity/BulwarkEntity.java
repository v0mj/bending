package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Slabs of ground side by side that stop what is shot and whoever wants to get through. Kicked, they race
 * ahead one after another, from the middle outward, until something higher than a step stops them.
 */
public class BulwarkEntity extends EarthEntity {
	public static final int RISE_TICKS = 6;
	/** From one slab to the next. */
	public static final double SPACING = 1.12;
	public static final double HEIGHT = 2.7;
	private static final int SLABS = 5;
	private static final int SLABS_WIDE = 7;
	private static final double AWAY = 2.3;
	private static final double HALF_THICKNESS = 0.4;
	private static final int STAND_TICKS = 180;
	private static final int STAND_TICKS_LONG = 300;
	/** Each slab leaves this much later than the one nearer to the middle. */
	private static final int KICK_DELAY = 2;
	private static final double SPEED = 0.95;
	private static final double RANGE = 14.0;
	private static final double HIGHEST_STEP = 1.3;
	private static final double LEASH = 40.0;
	private static final float DAMAGE = 9.0f;
	private static final float PLAYER_SHARE = 0.55f;
	private static final double PROJECTILE_SEARCH = 4.0;
	private static final double SLOWEST_SHOT = 0.3;

	private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(BulwarkEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(BulwarkEntity.class, EntityDataSerializers.INT);
	/** One bit for each slab that has broken. */
	private static final EntityDataAccessor<Integer> BROKEN = SynchedEntityData.defineId(BulwarkEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> KICKED = SynchedEntityData.defineId(BulwarkEntity.class, EntityDataSerializers.BOOLEAN);

	private int standTicks = STAND_TICKS;
	private int kickTicks;
	private final Set<Entity> struck = new HashSet<>();

	public BulwarkEntity(EntityType<? extends BulwarkEntity> type, Level level) {
		super(type, level);
	}

	public BulwarkEntity(LivingEntity owner, BlockState ground) {
		super(ModEntities.BULWARK, owner, owner.position().add(Vec3.directionFromRotation(0.0f, owner.getYRot()).scale(AWAY)), ground);
		entityData.set(FACING, owner.getYRot());
		entityData.set(COUNT, BendingManager.has(owner, Skill.WIDE_WALL) ? SLABS_WIDE : SLABS);
		standTicks = BendingManager.has(owner, Skill.THICK_WALL) ? STAND_TICKS_LONG : STAND_TICKS;
	}

	/** The wall a player has raised and not kicked yet, or null. */
	@Nullable
	public static BulwarkEntity of(Player player) {
		return player.level().getEntitiesOfClass(BulwarkEntity.class, player.getBoundingBox().inflate(LEASH),
				wall -> wall.owner() == player && !wall.isKicked() && !wall.isRemoved()).stream().findFirst().orElse(null);
	}

	public int count() {
		return entityData.get(COUNT);
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public boolean isKicked() {
		return entityData.get(KICKED);
	}

	public boolean isBroken(int slab) {
		return (entityData.get(BROKEN) >> slab & 1) != 0;
	}

	public Vec3 ahead() {
		return Vec3.directionFromRotation(0.0f, facing());
	}

	/** How many slabs lie between one and the middle. */
	public int fromMiddle(int slab) {
		return Math.abs(slab - count() / 2);
	}

	public double travel(int slab, float partialTick) {
		return isKicked() ? Mth.clamp((kickTicks + partialTick - KICK_DELAY * fromMiddle(slab)) * SPEED, 0.0, RANGE) : 0.0;
	}

	/** Where a slab stands on the ground. */
	public Vec3 foot(int slab, double travel) {
		Vec3 ahead = ahead();
		Vec3 place = position().add(ahead.scale(travel - 0.13 * fromMiddle(slab) * fromMiddle(slab))).add(new Vec3(-ahead.z, 0.0, ahead.x).scale((slab - count() / 2) * SPACING));
		return Ground.surface(this, place, 1.6, 5.0);
	}

	/** Sends the slabs off. Returns whether they had risen already. */
	public boolean kick() {
		if (isKicked() || tickCount < RISE_TICKS) {
			return false;
		}
		entityData.set(KICKED, true);
		play(ModSounds.BULWARK_KICK, 1.2f, 0.9f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (isKicked()) {
			kickTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		if (owner == null || !owner.isAlive() || distanceTo(owner) > LEASH || tickCount > standTicks && !isKicked()
				|| Integer.bitCount(entityData.get(BROKEN)) == count()) {
			if (owner instanceof ServerPlayer player) {
				BendingManager.startCooldown(player, Abilities.BULWARK);
			}
			if (!isKicked()) {
				play(ModSounds.BULWARK_CRUMBLE, 1.0f, 0.9f);
			}
			discard();
			return;
		}
		stopShots(owner);
		for (int slab = 0; slab < count(); slab++) {
			if (!isBroken(slab)) {
				meet(owner, slab);
			}
		}
	}

	private void meet(LivingEntity owner, int slab) {
		double travel = travel(slab, 0.0f);
		Vec3 foot = foot(slab, travel);
		boolean flies = travel > 0.0;
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, box(foot).inflate(0.2), other -> canHurt(owner, other))) {
			Vec3 way = other.position().subtract(foot);
			double side = way.dot(ahead());
			if (Math.abs(side) > HALF_THICKNESS + other.getBbWidth() / 2.0 + (flies ? SPEED * 0.6 : 0.0)) {
				continue;
			}
			double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			boolean pushes = kept > 0.0 && !Targeting.isHeld(other);
			if (flies) {
				if (struck.add(other) && Ground.strike(this, owner, other, DAMAGE, PLAYER_SHARE) && pushes) {
					push(other, ahead().scale(1.05 * kept).add(0.0, 0.42 * kept, 0.0));
				}
			} else if (pushes) {
				// Back to the side they came from. Somebody it rises under is thrown up.
				push(other, ahead().scale((side < 0.0 ? -0.24 : 0.24) * kept).add(0.0, tickCount < RISE_TICKS ? 0.42 * kept : other.getDeltaMovement().y, 0.0));
			}
		}
		if (flies) {
			Vec3 next = foot(slab, travel + SPEED);
			if (kickTicks % 2 == slab % 2) {
				Ground.spray((ServerLevel) level(), ground(), foot, 4, 0.35, 0.3, 0.1);
			}
			if (travel >= RANGE || next.y > foot.y + HIGHEST_STEP - 0.01 || isInsideRock(next)) {
				entityData.set(BROKEN, entityData.get(BROKEN) | 1 << slab);
				level().playSound(null, foot.x, foot.y, foot.z, ModSounds.BULWARK_CRUMBLE, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.1f);
			}
		}
	}

	/** The ground was looked for from a bit above, so a wall shows as a place without room over it. */
	private boolean isInsideRock(Vec3 foot) {
		return !level().noCollision(this, AABB.ofSize(foot.add(0.0, 1.0, 0.0), 0.3, 1.0, 0.3));
	}

	private static AABB box(Vec3 foot) {
		return new AABB(foot.x - SPACING / 2.0, foot.y - 0.5, foot.z - SPACING / 2.0, foot.x + SPACING / 2.0, foot.y + HEIGHT, foot.z + SPACING / 2.0);
	}

	private void stopShots(LivingEntity owner) {
		if (tickCount < 2) {
			return;
		}
		double reach = count() * SPACING / 2.0 + PROJECTILE_SEARCH + (isKicked() ? RANGE : 0.0);
		for (Projectile shot : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(reach), shot -> isForeign(owner, shot))) {
			Vec3 place = meets(shot);
			if (place == null) {
				continue;
			}
			Ground.spray((ServerLevel) level(), ground(), place, 8, 0.15, 0.15, 0.08);
			level().playSound(null, place.x, place.y, place.z, ModSounds.BULWARK_BLOCK, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.1f);
			if (shot instanceof ThrownTrident) {
				// Nobody should lose one of those. It drops to the ground instead.
				shot.setPos(place);
				shot.setDeltaMovement(shot.getDeltaMovement().scale(-0.05));
				shot.hasImpulse = true;
			} else {
				shot.discard();
			}
		}
	}

	private boolean isForeign(LivingEntity owner, Projectile shot) {
		Entity shooter = shot.getOwner();
		return !shot.isRemoved() && !shot.isPassenger() && shooter != owner && !(shooter != null && owner.isAlliedTo(shooter))
				&& !(shot instanceof FishingHook) && !(shot instanceof AbstractArrow arrow && arrow.isNoPhysics())
				&& !(shot.tickCount > 1 && shot.position().distanceToSqr(shot.xo, shot.yo, shot.zo) < 1.0e-6);
	}

	/** Where a shot meets the wall in the coming tick, or null. */
	@Nullable
	private Vec3 meets(Projectile shot) {
		Vec3 way = shot.getDeltaMovement();
		if (way.length() < SLOWEST_SHOT) {
			return null;
		}
		int steps = Mth.ceil(way.length() * 3.0);
		for (int step = 0; step <= steps; step++) {
			Vec3 place = shot.position().add(way.scale(step / (double) steps));
			for (int slab = 0; slab < count(); slab++) {
				if (!isBroken(slab)) {
					Vec3 out = place.subtract(foot(slab, travel(slab, 0.0f)));
					Vec3 ahead = ahead();
					if (Math.abs(out.dot(ahead)) < HALF_THICKNESS + 0.1 && Math.abs(out.x * -ahead.z + out.z * ahead.x) < SPACING / 2.0 + 0.05
							&& out.y > -0.5 && out.y < HEIGHT + 0.2) {
						return place;
					}
				}
			}
		}
		return null;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(RANGE + 4.0, 6.0, RANGE + 4.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FACING, 0.0f);
		builder.define(COUNT, SLABS);
		builder.define(BROKEN, 0);
		builder.define(KICKED, false);
	}
}
