package com.elementalmod.entity;

import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Heat;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** The two lashes of Fire Dance. They turn around their owner, and then come down ahead of them as one. */
public class FireDanceEntity extends FireEntity {
	public static final double RADIUS = 5.5;
	/** How far ahead the last blow reaches. */
	public static final double LENGTH = 9.0;
	public static final int LONGEST_DANCE = 56;
	/** Even a tap is one whole turn. */
	private static final int SHORTEST_DANCE = 14;
	/** Radians per tick, and in how many ticks they get up to that. */
	private static final float SPIN = 0.5f;
	private static final float SPIN_UP_TICKS = 4.0f;
	/** The tips are this late. */
	private static final float LAG_TICKS = 3.2f;
	private static final int UNROLL_TICKS = 5;
	/** From letting go to the blow, and until the flames on the ground are out. */
	public static final int CRACK_TICKS = 6;
	public static final int END_TICKS = CRACK_TICKS + 7;
	private static final int HIT_INTERVAL_TICKS = 10;
	private static final int WHIRL_INTERVAL_TICKS = 6;
	private static final double THICKNESS = 0.9;
	private static final double CRACK_WIDTH = 1.1;
	private static final float LASH_DAMAGE = 2.5f;
	private static final float SHORT_CRACK_DAMAGE = 5.0f;
	private static final float FULL_CRACK_DAMAGE = 11.0f;
	private static final float PLAYER_SHARE = 0.6f;

	private static final EntityDataAccessor<Float> START = SynchedEntityData.defineId(FireDanceEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> AIM = SynchedEntityData.defineId(FireDanceEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> CRACKING = SynchedEntityData.defineId(FireDanceEntity.class, EntityDataSerializers.BOOLEAN);

	private final Map<LivingEntity, Integer> nextHit = new HashMap<>();
	private boolean letGo;
	/** Ticks since both lashes began to come together. Each side counts for itself. */
	private int crackTicks;
	private float crackDamage;

	public FireDanceEntity(EntityType<? extends FireDanceEntity> type, Level level) {
		super(type, level);
	}

	public FireDanceEntity(LivingEntity owner) {
		super(ModEntities.FIRE_DANCE, owner);
		setPos(owner.position());
		entityData.set(START, owner.getYRot());
	}

	@Nullable
	public static FireDanceEntity of(Player player) {
		return player.level().getEntitiesOfClass(FireDanceEntity.class, player.getBoundingBox().inflate(6.0),
				dance -> dance.owner() == player && !dance.isRemoved()).stream().findFirst().orElse(null);
	}

	/** Where the first lash points, as an angle from x to z. It starts to the right of its owner. The other one is opposite. */
	public float angle(float ticks, float share) {
		float late = Math.max(0.0f, ticks - LAG_TICKS * share);
		float turned = late < SPIN_UP_TICKS ? late * late / (2.0f * SPIN_UP_TICKS) : late - SPIN_UP_TICKS / 2.0f;
		return (entityData.get(START) + 180.0f) * Mth.DEG_TO_RAD + SPIN * turned;
	}

	public static float unrolled(float ticks) {
		float share = Mth.clamp(ticks / UNROLL_TICKS, 0.0f, 1.0f);
		return share * (2.0f - share);
	}

	public boolean isCracking() {
		return entityData.get(CRACKING);
	}

	public int crackTicks() {
		return crackTicks;
	}

	/** Where the last blow goes, level with the ground. */
	public Vec3 ahead() {
		return Vec3.directionFromRotation(0.0f, entityData.get(AIM));
	}

	public void letGo() {
		letGo = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (isCracking()) {
			crackTicks++;
		}
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		if (level().isClientSide) {
			return;
		}
		if (owner == null || !owner.isAlive() || owner.isSpectator() || crackTicks >= END_TICKS) {
			discard();
			return;
		}
		if (!isCracking()) {
			whirl(owner);
			if (tickCount >= SHORTEST_DANCE && letGo || tickCount >= LONGEST_DANCE) {
				crackDamage = Mth.lerp((tickCount - SHORTEST_DANCE) / (float) (LONGEST_DANCE - SHORTEST_DANCE), SHORT_CRACK_DAMAGE, FULL_CRACK_DAMAGE);
				entityData.set(AIM, owner.getYRot());
				entityData.set(CRACKING, true);
				if (owner instanceof ServerPlayer player) {
					BendingMotion.FIRE_DANCE_CRACK.play(player);
				}
			}
		} else if (crackTicks == CRACK_TICKS) {
			crack(owner);
		}
	}

	private void whirl(LivingEntity owner) {
		if (tickCount % WHIRL_INTERVAL_TICKS == 1) {
			play(ModSounds.FIRE_DANCE_WHIRL, 0.7f, 1.0f + 0.004f * tickCount);
		}
		double radius = RADIUS * unrolled(tickCount);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(RADIUS + 1.0), other -> canHurt(owner, other))) {
			if (tickCount < nextHit.getOrDefault(other, 0)) {
				continue;
			}
			Vec3 way = other.position().subtract(owner.position());
			double distance = way.horizontalDistance();
			if (distance > radius + other.getBbWidth() / 2.0 || way.y > 1.1 + THICKNESS || way.y + other.getBbHeight() < 1.1 - THICKNESS) {
				continue;
			}
			float share = (float) Math.min(1.0, distance / RADIUS);
			// How far a lash is past them, with two lashes in each turn.
			float past = Mth.positiveModulo(angle(tickCount, share) - (float) Mth.atan2(way.z, way.x), Mth.PI);
			if (past > SPIN + 0.3f || !owner.hasLineOfSight(other)) {
				continue;
			}
			nextHit.put(other, tickCount + HIT_INTERVAL_TICKS);
			Heat.strike(this, owner, other, LASH_DAMAGE, PLAYER_SHARE, 2.0f);
			Vec3 out = way.multiply(1.0, 0.0, 1.0).normalize();
			push(other, new Vec3(out.x * 0.28, 0.12, out.z * 0.28));
			level().playSound(null, other.getX(), other.getY(), other.getZ(), ModSounds.FIRE_WHIP_HIT, owner.getSoundSource(), 0.7f, 1.1f + 0.1f * random.nextFloat());
		}
	}

	private void crack(LivingEntity owner) {
		Vec3 ahead = ahead();
		Vec3 end = owner.position().add(ahead.scale(LENGTH));
		level().playSound(null, end.x, end.y, end.z, ModSounds.FIRE_DANCE_CRACK, owner.getSoundSource(), 1.4f, 1.0f);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(LENGTH + 1.0, 3.0, LENGTH + 1.0), other -> canHurt(owner, other))) {
			Vec3 way = other.position().subtract(owner.position());
			double along = way.dot(ahead);
			double beside = Math.abs(way.x * ahead.z - way.z * ahead.x);
			double wide = other.getBbWidth() / 2.0;
			if (along < 0.0 || along > LENGTH + wide || beside > CRACK_WIDTH + wide || !owner.hasLineOfSight(other)) {
				continue;
			}
			// It may come right after a lash.
			other.invulnerableTime = 0;
			Heat.strike(this, owner, other, crackDamage, PLAYER_SHARE, 4.0f);
			push(other, ahead.scale(0.55).add(0.0, 0.42, 0.0));
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(START, 0.0f);
		builder.define(AIM, 0.0f);
		builder.define(CRACKING, false);
	}
}
