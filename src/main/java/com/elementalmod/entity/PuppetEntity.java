package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Blood;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The hold of a blood bender on somebody's body. The server lifts it off the ground and drags it to where the owner looks,
 * and throws it at whoever the owner looked at last.
 */
public class PuppetEntity extends BentEntity implements Holder, BentBlood {
	/** Ticks in which the blood takes hold and tears the target up. */
	public static final int SEIZE_TICKS = 10;
	private static final int HOLD_TICKS = 240;
	private static final int HOLD_TICKS_PLAYER = 60;
	/** What Tight Strings adds. */
	private static final int TIGHT_STRINGS_TICKS = 80;
	private static final int TIGHT_STRINGS_TICKS_PLAYER = 20;
	private static final double MAX_OWNER_DISTANCE = 40.0;
	private static final double AIM_RANGE = 30.0;
	/** Once somebody was looked at, the puppet goes on after them for this long. */
	private static final int GRUDGE_TICKS = 60;
	private static final double SPEED = 0.36;
	private static final double PLAYER_SPEED = 0.26;
	/** How much of the way to a new speed is made each tick, so nobody starts or stops with a jolt. */
	private static final double EASE = 0.22;
	/** How high the feet float above the ground, at first and later. */
	private static final double SEIZE_HEIGHT = 0.8;
	private static final double HEIGHT = 0.35;
	private static final double CLIMB = 0.32;
	/** Nobody falls faster than this. */
	private static final double SLOWEST_FALL = -0.3;
	private static final int STRIKE_INTERVAL_TICKS = 16;
	/** From the start of a blow until it lands. */
	private static final int STRIKE_TICKS = 3;
	private static final double STRIKE_REACH = 1.3;
	private static final double STRIKE_SPEED = 0.42;
	private static final double CREEPER_REACH = 2.5;
	private static final float LEAST_DAMAGE = 5.0f;
	/** A body that is driven like this hits harder than it would by itself. */
	private static final float DAMAGE_SHARE = 1.4f;
	private static final float WRING_DAMAGE = 8.0f;
	/** Cruel Hands. */
	private static final float CRUEL_SHARE = 1.35f;
	/** Burst Vessel: whoever stands beside a puppet when it is wrung out or killed. */
	private static final double BURST_RADIUS = 4.0;
	private static final float BURST_DAMAGE = 8.0f;

	private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(PuppetEntity.class, EntityDataSerializers.INT);

	@Nullable
	private LivingEntity victim;
	private int grudgeUntil;
	private int nextStrike;
	private int landsAt = -1;
	private Vec3 drift = Vec3.ZERO;

	public PuppetEntity(EntityType<? extends PuppetEntity> type, Level level) {
		super(type, level);
	}

	public PuppetEntity(LivingEntity owner, LivingEntity target) {
		this(ModEntities.PUPPET, owner.level());
		setOwner(owner);
		setPos(target.position());
		entityData.set(TARGET, target.getId());
	}

	/** The puppet a player is leading, or null. */
	@Nullable
	public static PuppetEntity of(Player player) {
		return player.level().getEntitiesOfClass(PuppetEntity.class, player.getBoundingBox().inflate(MAX_OWNER_DISTANCE + 4.0),
				puppet -> puppet.owner() == player && !puppet.isRemoved()).stream().findFirst().orElse(null);
	}

	/** Whoever hangs on the strings. */
	@Nullable
	public LivingEntity target() {
		return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return target() == target;
	}

	/** Twists the whole body once and lets it drop. */
	public void wring() {
		if (owner() instanceof ServerPlayer owner && target() != null) {
			Blood.strike(this, owner, target(), WRING_DAMAGE);
			burst(owner, target());
			BendingMotion.PUPPET_WRING.play(owner);
			play(ModSounds.PUPPET_WRING, 1.0f, 1.0f);
		}
		end();
	}

	private void burst(ServerPlayer owner, LivingEntity puppet) {
		if (!BendingManager.has(owner, Skill.BURST_VESSEL)) {
			return;
		}
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, puppet.getBoundingBox().inflate(BURST_RADIUS),
				other -> other != puppet && canHurt(owner, other) && other.distanceTo(puppet) < BURST_RADIUS && puppet.hasLineOfSight(other))) {
			Blood.strike(this, owner, other, BURST_DAMAGE);
		}
		((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
				puppet.getX(), puppet.getY(0.5), puppet.getZ(), 90, 0.3, 0.5, 0.3, 0.6);
	}

	private static int holdTicks(ServerPlayer owner, LivingEntity target) {
		boolean tight = BendingManager.has(owner, Skill.TIGHT_STRINGS);
		return target instanceof Player ? HOLD_TICKS_PLAYER + (tight ? TIGHT_STRINGS_TICKS_PLAYER : 0) : HOLD_TICKS + (tight ? TIGHT_STRINGS_TICKS : 0);
	}

	private void end() {
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.PUPPET);
		}
		discard();
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity target = target();
		if (owner() instanceof ServerPlayer owner && target != null && target.isDeadOrDying()) {
			burst(owner, target);
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || target == null || !target.isAlive() || target.isSpectator()
				|| owner.distanceTo(target) > MAX_OWNER_DISTANCE || tickCount > holdTicks(owner, target)) {
			end();
			return;
		}
		setPos(target.position());
		target.resetFallDistance();
		if (tickCount == 1) {
			target.stopRiding();
		}
		if (target instanceof Mob mob) {
			numb(mob);
		}
		if (tickCount < SEIZE_TICKS) {
			push(target, new Vec3(0.0, rise(target, SEIZE_HEIGHT, Vec3.ZERO), 0.0));
			return;
		}
		lead(owner, target);
	}

	/** Takes away what the mob itself wants. */
	private static void numb(Mob mob) {
		mob.getNavigation().stop();
		mob.setTarget(null);
		mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
		mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
	}

	private void lead(ServerPlayer owner, LivingEntity target) {
		LivingEntity seen = target instanceof Player ? null : Targeting.find(owner, AIM_RANGE, other -> other != target && Targeting.canHurt(owner, other));
		if (seen != null) {
			victim = seen;
			grudgeUntil = tickCount + GRUDGE_TICKS;
		} else if (victim != null && (!victim.isAlive() || victim.isRemoved() || tickCount > grudgeUntil)) {
			victim = null;
		}
		Vec3 goal = victim != null ? victim.position() : lookedAt(owner);
		Vec3 way = goal.subtract(target.position()).multiply(1.0, 0.0, 1.0);
		double left = way.length();
		double near = victim == null ? 0.4 : target.getBbWidth() / 2.0 + victim.getBbWidth() / 2.0 + STRIKE_REACH * (tickCount < landsAt ? 0.1 : 0.7);
		if (left > 0.1) {
			face(target, way);
		}
		double fastest = tickCount < landsAt ? STRIKE_SPEED : target instanceof Player ? PLAYER_SPEED : SPEED;
		// Too close it is pulled back again, which gives the next blow its swing.
		Vec3 wanted = left < 0.01 ? Vec3.ZERO : way.scale(Mth.clamp((left - near) * 0.3, victim == null ? 0.0 : -0.12, fastest) / left);
		drift = drift.lerp(wanted, tickCount < landsAt ? 0.7 : EASE);
		push(target, new Vec3(drift.x, rise(target, HEIGHT, drift), drift.z));
		if (victim != null && target instanceof Mob mob) {
			strike(owner, mob, victim);
		}
	}

	/** The speed up or down that keeps the feet this high above the ground, also above the ground they come to. */
	private double rise(LivingEntity target, double height, Vec3 step) {
		double ground = Math.max(ground(target, Vec3.ZERO), ground(target, step.scale(3.0)));
		double wanted = Mth.clamp((ground + height - target.getY()) * 0.35, SLOWEST_FALL, CLIMB);
		return target.horizontalCollision && step.lengthSqr() > 0.001 ? CLIMB : wanted;
	}

	private double ground(LivingEntity target, Vec3 beside) {
		Vec3 from = target.position().add(beside.x, 1.2, beside.z);
		return level().clip(new ClipContext(from, from.subtract(0.0, 5.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, target)).getLocation().y;
	}

	private Vec3 lookedAt(ServerPlayer owner) {
		Vec3 eye = owner.getEyePosition();
		return level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
	}

	private static void face(LivingEntity target, Vec3 way) {
		if (target instanceof Player) {
			return;
		}
		float yaw = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
		float turned = Mth.approachDegrees(target.getYRot(), yaw, 16.0f);
		target.setYRot(turned);
		target.setYBodyRot(turned);
		target.setYHeadRot(turned);
	}

	private void strike(ServerPlayer owner, Mob puppet, LivingEntity other) {
		double gap = puppet.position().distanceTo(other.position()) - puppet.getBbWidth() / 2.0 - other.getBbWidth() / 2.0;
		if (puppet instanceof Creeper creeper) {
			if (gap < CREEPER_REACH) {
				creeper.ignite();
			}
			return;
		}
		if (tickCount != landsAt) {
			if (gap <= STRIKE_REACH && tickCount >= nextStrike) {
				nextStrike = tickCount + STRIKE_INTERVAL_TICKS;
				landsAt = tickCount + STRIKE_TICKS;
				puppet.swing(InteractionHand.MAIN_HAND);
			}
			return;
		}
		if (gap > STRIKE_REACH) {
			return;
		}
		float own = puppet.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 0.0f : (float) puppet.getAttributeValue(Attributes.ATTACK_DAMAGE);
		// The blow comes from the puppet, so whoever is hit turns on it and not on the owner.
		if (other.hurt(damageSources().mobAttack(puppet), Math.max(LEAST_DAMAGE, own * DAMAGE_SHARE) * Blood.power(owner) * (BendingManager.has(owner, Skill.CRUEL_HANDS) ? CRUEL_SHARE : 1.0f) * (other instanceof Player ? 0.6f : 1.0f))) {
			other.setLastHurtByPlayer(owner);
			Vec3 way = other.position().subtract(puppet.position());
			other.knockback(0.5, -way.x, -way.z);
			play(ModSounds.PUPPET_STRIKE, 1.0f, 0.8f);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, 0);
	}
}
