package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.Heat;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Comparator;

/**
 * A glowing coal that dances on somebody's head. It leaps over to whoever they touch, and gets hotter each
 * time. When its time is up it bursts on whoever has it.
 */
public class HotPotatoEntity extends FireEntity {
	public static final int LEAP_TICKS = 7;
	public static final int FUSE_TICKS = 100;
	/** After a leap it stays for a moment, or two people who stand close would only see it flicker. */
	private static final int REST_TICKS = 9;
	private static final double TOUCH = 0.65;
	/** When whoever has it is gone, it goes for somebody else this close. */
	private static final double ORPHAN_RANGE = 6.0;
	private static final double RUN_RANGE = 12.0;
	private static final double RUN_SPEED = 1.45;
	public static final double RADIUS = 3.2;
	private static final float CATCH_DAMAGE = 2.0f;
	private static final float DAMAGE = 12.0f;
	private static final float DAMAGE_PER_LEAP = 1.5f;
	private static final int MOST_LEAPS = 5;
	private static final float BESIDE_SHARE = 0.55f;
	private static final float PLAYER_SHARE = 0.55f;

	private static final EntityDataAccessor<Integer> CARRIER = SynchedEntityData.defineId(HotPotatoEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> LEAP_START = SynchedEntityData.defineId(HotPotatoEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(HotPotatoEntity.class, EntityDataSerializers.VECTOR3);
	/** How many times it has changed hands. */
	private static final EntityDataAccessor<Integer> LEAPS = SynchedEntityData.defineId(HotPotatoEntity.class, EntityDataSerializers.INT);

	public HotPotatoEntity(EntityType<? extends HotPotatoEntity> type, Level level) {
		super(type, level);
	}

	public HotPotatoEntity(LivingEntity owner, LivingEntity target) {
		super(ModEntities.HOT_POTATO, owner);
		Vec3 hand = owner.getEyePosition().add(owner.getLookAngle().scale(0.8)).add(0.0, -0.35, 0.0);
		setPos(hand);
		entityData.set(CARRIER, target.getId());
		entityData.set(FROM, hand.toVector3f());
	}

	@Nullable
	public LivingEntity carrier() {
		return level().getEntity(entityData.get(CARRIER)) instanceof LivingEntity living ? living : null;
	}

	public int leaps() {
		return entityData.get(LEAPS);
	}

	/** How much of its time is over, 0 to 1. */
	public float burnt(float partialTick) {
		return Mth.clamp((tickCount + partialTick) / FUSE_TICKS, 0.0f, 1.0f);
	}

	/** How far it is on its way to whoever gets it, 0 to 1. */
	public float leapt(float partialTick) {
		return Mth.clamp((tickCount + partialTick - entityData.get(LEAP_START)) / LEAP_TICKS, 0.0f, 1.0f);
	}

	/** Where it is: in a bow through the air, or bouncing on top of a head. */
	public Vec3 place(float partialTick) {
		LivingEntity carrier = carrier();
		if (carrier == null) {
			return getPosition(partialTick);
		}
		float ticks = tickCount + partialTick;
		// It dances faster the hotter it gets.
		double hop = Math.abs(Mth.sin(ticks * (0.34f + 0.3f * burnt(partialTick)))) * 0.34;
		Vec3 head = carrier.getPosition(partialTick).add(0.0, carrier.getBbHeight() + 0.24, 0.0);
		float share = leapt(partialTick);
		if (share >= 1.0f) {
			return head.add(0.0, hop, 0.0);
		}
		Vec3 from = new Vec3(entityData.get(FROM));
		double high = 0.5 + 0.09 * from.distanceTo(head);
		return from.lerp(head.add(0.0, hop * share, 0.0), share).add(0.0, high * Mth.sin(share * Mth.PI), 0.0);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		if (owner == null || !owner.isAlive()) {
			discard();
			return;
		}
		LivingEntity carrier = carrier();
		if (carrier == null || !carrier.isAlive() || carrier.isSpectator()) {
			LivingEntity next = closest(owner, ORPHAN_RANGE, null);
			if (next == null) {
				burst(owner, null);
			} else {
				leapTo(next);
			}
			return;
		}
		setPos(place(0.0f));
		int since = tickCount - entityData.get(LEAP_START);
		if (since < LEAP_TICKS) {
			return;
		}
		if (since == LEAP_TICKS) {
			carrier.invulnerableTime = 0;
			// It lies right on them, so the push of the hit would go anywhere, and away from those it could leap to.
			Vec3 before = carrier.getDeltaMovement();
			Heat.strike(this, owner, carrier, CATCH_DAMAGE, PLAYER_SHARE, 2.0f);
			carrier.setDeltaMovement(before);
			play(ModSounds.HOT_POTATO_CATCH, 0.9f, 1.0f + 0.12f * leaps());
		}
		if (tickCount >= FUSE_TICKS) {
			burst(owner, carrier);
			return;
		}
		int left = FUSE_TICKS - tickCount;
		if (left % Math.max(2, left / 7) == 0) {
			play(ModSounds.HOT_POTATO_TICK, 0.7f, 0.8f + 0.9f * burnt(0.0f));
		}
		if (carrier instanceof Mob mob && tickCount % 5 == 0) {
			// Nobody wants to keep it.
			LivingEntity friend = closest(owner, RUN_RANGE, carrier);
			if (friend != null) {
				mob.getNavigation().moveTo(friend, RUN_SPEED);
			}
		}
		if (since >= LEAP_TICKS + REST_TICKS) {
			level().getEntitiesOfClass(LivingEntity.class, carrier.getBoundingBox().inflate(TOUCH, 0.3, TOUCH), other -> other != carrier && canHurt(owner, other))
					.stream().min(Comparator.comparingDouble(carrier::distanceToSqr)).ifPresent(this::leapTo);
		}
	}

	@Nullable
	private LivingEntity closest(LivingEntity owner, double range, @Nullable LivingEntity but) {
		return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), other -> other != but && canHurt(owner, other) && other.distanceTo(this) < range)
				.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
	}

	private void leapTo(LivingEntity next) {
		entityData.set(FROM, position().toVector3f());
		entityData.set(LEAP_START, tickCount);
		entityData.set(LEAPS, leaps() + 1);
		entityData.set(CARRIER, next.getId());
		play(ModSounds.HOT_POTATO_THROW, 0.7f, 1.3f);
	}

	private void burst(LivingEntity owner, @Nullable LivingEntity carrier) {
		float damage = DAMAGE + DAMAGE_PER_LEAP * Math.min(leaps(), MOST_LEAPS);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), other ->
				canHurt(owner, other) && (other == carrier || other.distanceTo(this) < RADIUS))) {
			other.invulnerableTime = 0;
			Heat.strike(this, owner, other, damage * (other == carrier ? 1.0f : BESIDE_SHARE), PLAYER_SHARE, 5.0f);
			double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			if (kept > 0.0 && !Targeting.isHeld(other)) {
				Vec3 out = other.position().subtract(position()).multiply(1.0, 0.0, 1.0);
				push(other, (out.length() < 0.1 ? Vec3.ZERO : out.normalize().scale(0.6)).add(0.0, 0.42, 0.0).scale(kept));
			}
		}
		play(ModSounds.HOT_POTATO_BURST, 1.3f, 1.1f);
		discard();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(CARRIER, 0);
		builder.define(LEAP_START, 0);
		builder.define(FROM, new Vector3f());
		builder.define(LEAPS, 0);
	}
}
