package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Heat;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A bird of fire that circles above its owner. Sent off, it dives where they look and bursts there. While it
 * is out its owner does not die: it burns up in their place.
 */
public class PhoenixEntity extends FireEntity {
	/** After a tap it still climbs until it is up. */
	private static final int RISE_TICKS = 16;
	private static final int LASTING_TICKS = 400;
	private static final int LASTING_TICKS_FULL = 600;
	private static final float SCALE_FULL = 1.6f;
	private static final double CIRCLE = 3.6;
	private static final double CIRCLE_TURN = 0.105;
	private static final double HEIGHT = 5.2;
	private static final double AIM_RANGE = 48.0;
	private static final double LEASH = 90.0;
	private static final double DIVE_SPEED = 0.7;
	private static final double DIVE_SPEED_MOST = 2.3;
	private static final int DIVE_TICKS = 70;
	private static final double BURST = 4.2;
	private static final double BURST_FULL = 6.8;
	private static final float DAMAGE = 14.0f;
	private static final float DAMAGE_FULL = 24.0f;
	private static final float EDGE_SHARE = 0.4f;
	private static final float PLAYER_SHARE = 0.5f;
	private static final double REBIRTH_BURST = 4.5;
	private static final float REBIRTH_DAMAGE = 8.0f;
	/** What its owner comes back with, as a share of all their health. */
	private static final float REBIRTH_HEALTH = 0.5f;
	/** Coming back from death takes this much longer to be ready again. */
	private static final int REBIRTH_WAIT_TICKS = 1800;
	/** It stays this long after the end, so that every client hears of it. */
	private static final int END_TICKS = 3;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(PhoenixEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(PhoenixEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(PhoenixEntity.class, EntityDataSerializers.INT);
	/** Where it ended. */
	private static final EntityDataAccessor<Vector3f> END = SynchedEntityData.defineId(PhoenixEntity.class, EntityDataSerializers.VECTOR3);

	private double angle;
	private int stateTicks;
	private int freeTick = -1;
	private Vec3 aim = Vec3.ZERO;
	@Nullable
	private LivingEntity prey;
	private float shownSize;
	private float oldSize;

	public PhoenixEntity(EntityType<? extends PhoenixEntity> type, Level level) {
		super(type, level);
	}

	public PhoenixEntity(LivingEntity owner) {
		super(ModEntities.PHOENIX, owner);
		angle = (owner.getYRot() + 90.0f) * Mth.DEG_TO_RAD;
		setPos(owner.position().add(owner.getLookAngle().multiply(1.0, 0.0, 1.0).scale(1.2)).add(0.0, 0.4, 0.0));
	}

	@Nullable
	public static PhoenixEntity of(Player player) {
		return player.level().getEntitiesOfClass(PhoenixEntity.class, player.getBoundingBox().inflate(LEASH),
				bird -> bird.owner() == player && bird.state() != State.BURST && bird.state() != State.REBIRTH && !bird.isRemoved()).stream().findFirst().orElse(null);
	}

	/** Burns up in place of a player who would die. Returns whether there was one that could. */
	public static boolean saves(ServerPlayer player, DamageSource source) {
		PhoenixEntity bird = of(player);
		if (bird == null || bird.state() == State.DIVING || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		bird.rebirth(player);
		return true;
	}

	public State state() {
		return State.values()[entityData.get(STATE)];
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public static float scale(float size) {
		return Mth.lerp(size, 1.0f, SCALE_FULL);
	}

	public static double burst(float size) {
		return Mth.lerp(size, BURST, BURST_FULL);
	}

	public Vec3 end() {
		return new Vec3(entityData.get(END));
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	public void letGo() {
		entityData.set(HELD, false);
	}

	/** Lets it dive where the owner looks. Returns whether it left. */
	public boolean dive(ServerPlayer owner) {
		if (freeTick < 0 || state() != State.CIRCLING) {
			return false;
		}
		prey = Targeting.aimedAt(owner, AIM_RANGE);
		Vec3 eye = owner.getEyePosition();
		aim = level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		change(State.DIVING);
		play(ModSounds.PHOENIX_DIVE, 1.4f, 1.0f);
		return true;
	}

	private void change(State next) {
		entityData.set(STATE, next.ordinal());
		stateTicks = 0;
	}

	@Override
	public void tick() {
		super.tick();
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		stateTicks++;
		if (level().isClientSide) {
			return;
		}
		State state = state();
		if (state == State.BURST || state == State.REBIRTH) {
			if (stateTicks > END_TICKS) {
				discard();
			}
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator() || distanceTo(owner) > LEASH) {
			fade();
			return;
		}
		if (state == State.DIVING) {
			fall(owner);
			return;
		}
		if (isHeld() && !BendingManager.isHolding(owner, Abilities.PHOENIX)) {
			letGo();
		}
		circle(owner);
		if (freeTick < 0 && !isHeld() && tickCount >= RISE_TICKS) {
			freeTick = tickCount;
			play(ModSounds.PHOENIX_CRY, 1.6f, 1.25f - 0.3f * shownSize);
		} else if (freeTick >= 0 && tickCount - freeTick > Mth.lerpInt(shownSize, LASTING_TICKS, LASTING_TICKS_FULL)) {
			fade();
		} else if (tickCount % 34 == 0) {
			play(ModSounds.PHOENIX_FLAP, 0.8f, 0.8f);
		}
	}

	/** In a spiral up, and then around the owner. Below a ceiling it stays lower. */
	private void circle(ServerPlayer owner) {
		angle += CIRCLE_TURN;
		double risen = Mth.clamp(tickCount / (double) RISE_TICKS, 0.0, 1.0);
		double wide = CIRCLE * scale(shownSize) * (0.3 + 0.7 * risen);
		Vec3 head = owner.getEyePosition();
		double high = HEIGHT + 1.5 * shownSize;
		double room = level().clip(new ClipContext(head, head.add(0.0, high + 1.2, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation().y - head.y;
		double up = Math.max(0.6, Math.min(high, room - 1.2)) * risen + 0.35 * Math.sin(tickCount * 0.09);
		Vec3 place = head.add(Math.cos(angle) * wide, up, Math.sin(angle) * wide);
		Vec3 way = place.subtract(position());
		// Its owner may be faster, so it hurries when it is far behind.
		double most = 0.75 + 0.12 * way.length();
		setPos(position().add(way.length() > most ? way.normalize().scale(most) : way));
	}

	private void fall(ServerPlayer owner) {
		if (prey != null && prey.isAlive()) {
			aim = prey.getBoundingBox().getCenter();
		}
		Vec3 way = aim.subtract(position());
		double speed = Math.min(DIVE_SPEED_MOST, DIVE_SPEED + 0.16 * stateTicks);
		Vec3 step = way.length() > speed ? way.normalize().scale(speed) : way;
		HitResult hit = level().clip(new ClipContext(position(), position().add(step), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		// From where it circles, a roof may be in between. It only minds what it meets once it is on its way.
		if (stateTicks > 4 && hit.getType() != HitResult.Type.MISS || way.length() <= speed || stateTicks > DIVE_TICKS) {
			setPos(hit.getLocation());
			land(owner);
		} else {
			setPos(position().add(step));
		}
	}

	private void land(ServerPlayer owner) {
		blast(owner, position(), burst(shownSize), Mth.lerp(shownSize, DAMAGE, DAMAGE_FULL));
		entityData.set(END, position().toVector3f());
		change(State.BURST);
		play(ModSounds.PHOENIX_BURST, 1.6f + shownSize, 1.0f - 0.25f * shownSize);
		BendingManager.startCooldown(owner, Abilities.PHOENIX);
	}

	private void blast(ServerPlayer owner, Vec3 center, double radius, float damage) {
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 2.0 * radius, 2.0 * radius, 2.0 * radius), other ->
				canHurt(owner, other) && other.getBoundingBox().getCenter().distanceTo(center) < radius + 0.5)) {
			float near = 1.0f - (float) Math.min(1.0, other.getBoundingBox().getCenter().distanceTo(center) / radius);
			Heat.strike(this, owner, other, damage * Mth.lerp(Math.min(1.0f, near * 1.7f), EDGE_SHARE, 1.0f), PLAYER_SHARE, 6.0f);
			double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			if (kept > 0.0 && !Targeting.isHeld(other)) {
				Vec3 out = other.position().subtract(center).multiply(1.0, 0.0, 1.0);
				push(other, (out.length() < 0.1 ? Vec3.ZERO : out.normalize().scale(0.9)).add(0.0, 0.5, 0.0).scale(kept));
			}
		}
	}

	private void rebirth(ServerPlayer owner) {
		owner.setHealth(Math.max(1.0f, owner.getMaxHealth() * REBIRTH_HEALTH));
		owner.clearFire();
		owner.setAirSupply(owner.getMaxAirSupply());
		owner.resetFallDistance();
		owner.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160));
		owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
		entityData.set(HELD, false);
		entityData.set(END, owner.position().toVector3f());
		change(State.REBIRTH);
		blast(owner, owner.getBoundingBox().getCenter(), REBIRTH_BURST, REBIRTH_DAMAGE);
		BendingMotion.PHOENIX_REBIRTH.play(owner);
		level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.PHOENIX_REBIRTH, SoundSource.PLAYERS, 1.5f, 1.0f);
		BendingManager.startCooldown(owner, Abilities.PHOENIX, REBIRTH_WAIT_TICKS);
	}

	/** Its time is up, or its owner is gone. */
	private void fade() {
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.PHOENIX);
		}
		play(ModSounds.PHOENIX_END, 1.0f, 1.0f);
		discard();
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(8.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(HELD, true);
		builder.define(STATE, State.CIRCLING.ordinal());
		builder.define(END, new Vector3f());
	}

	public enum State {
		CIRCLING, DIVING, BURST, REBIRTH
	}
}
