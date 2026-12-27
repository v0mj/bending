package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Heat;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A small sun that grows above its owner's head until they throw it. Where it lands it bursts. */
public class LittleSunEntity extends FireShotEntity {
	/** The hands are up now. Before that it cannot leave. */
	private static final int READY_TICK = 13;
	/** From when the key is let go until the arms have come down ahead. */
	private static final int THROW_TICKS = 3;
	private static final int LIFETIME_TICKS = 100;
	private static final double AIM_RANGE = 60.0;
	private static final float RADIUS = 0.4f;
	private static final float RADIUS_FULL = 1.5f;
	private static final double SPEED = 1.35;
	private static final double SPEED_FULL = 1.0;
	private static final double BURST = 2.8;
	private static final double BURST_FULL = 6.0;
	private static final float DAMAGE = 7.0f;
	private static final float DAMAGE_FULL = 20.0f;
	private static final float PLAYER_SHARE = 0.5f;
	/** What is left of the damage at the edge. */
	private static final float EDGE_SHARE = 0.4f;
	private static final int CORONA_TICKS = 100;

	private static final EntityDataAccessor<Float> SIZE =
			SynchedEntityData.defineId(LittleSunEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> BENDER =
			SynchedEntityData.defineId(LittleSunEntity.class, EntityDataSerializers.INT);
	/** Whether it is still above the head, and whether the key is still held. */
	private static final EntityDataAccessor<Boolean> CARRIED =
			SynchedEntityData.defineId(LittleSunEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> HELD =
			SynchedEntityData.defineId(LittleSunEntity.class, EntityDataSerializers.BOOLEAN);

	private int throwTick = -1;
	private float shownSize;
	private float oldSize;

	public LittleSunEntity(EntityType<? extends LittleSunEntity> type, Level level) {
		super(type, level);
	}

	public LittleSunEntity(LivingEntity owner) {
		super(ModEntities.LITTLE_SUN, owner);
		entityData.set(BENDER, owner.getId());
		setPos(placeAbove(owner));
	}

	/** The sun above a player's head, or null. */
	@Nullable
	public static LittleSunEntity above(Player player) {
		return player.level().getEntitiesOfClass(LittleSunEntity.class, player.getBoundingBox().inflate(8.0),
				sun -> sun.isCarried() && sun.entityData.get(BENDER) == player.getId() && !sun.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isCarried() {
		return entityData.get(CARRIED);
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	/** From 0 for a tap to 1. */
	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public static float radius(float size) {
		return Mth.lerp(size, RADIUS, RADIUS_FULL);
	}

	public static double burst(float size) {
		return Mth.lerp(size, BURST, BURST_FULL);
	}

	/** Whoever carries it, also on the client. */
	@Nullable
	public LivingEntity bender() {
		return level().getEntity(entityData.get(BENDER)) instanceof LivingEntity living ? living : null;
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	/** The key was let go. It leaves as soon as the arms have come down. */
	public void letGo() {
		entityData.set(HELD, false);
		throwTick = Math.max(READY_TICK, tickCount) + THROW_TICKS;
	}

	/** Its place above the head. Under a ceiling it is lower. */
	private Vec3 placeAbove(LivingEntity owner) {
		float radius = radius(entityData.get(SIZE));
		Vec3 head = owner.position().add(0.0, owner.getBbHeight(), 0.0);
		Vec3 top = head.add(0.0, 2.0 * radius + 0.75, 0.0);
		double room = level().clip(new ClipContext(head, top, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation().y - head.y;
		return head.add(0.0, Math.max(0.2, room - radius - 0.1), 0.0);
	}

	@Override
	public void tick() {
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		if (!isCarried()) {
			super.tick();
			return;
		}
		baseTick();
		LivingEntity owner = bender();
		if (owner != null && owner.isAlive()) {
			setPos(placeAbove(owner));
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			discard();
		} else if (throwTick >= 0 && tickCount >= throwTick) {
			leave(player);
		}
	}

	private void leave(ServerPlayer owner) {
		Vec3 eye = owner.getEyePosition();
		Vec3 aim = level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, owner)).getLocation();
		double speed = Mth.lerp(entityData.get(SIZE), SPEED, SPEED_FULL);
		// It falls a little on its way, so it is thrown higher the further it has to go.
		double ticks = Math.min(40.0, aim.distanceTo(position()) / speed);
		Vec3 way = aim.subtract(position()).normalize().scale(speed).add(0.0, 0.5 * getDefaultGravity() * ticks, 0.0);
		entityData.set(CARRIED, false);
		setDeltaMovement(way);
		hasImpulse = true;
		play(ModSounds.LITTLE_SUN_THROW, 1.2f, 1.1f - 0.4f * entityData.get(SIZE));
	}

	@Override
	protected float reach() {
		return radius(entityData.get(SIZE)) * 0.8f;
	}

	@Override
	protected int lifetime() {
		return LIFETIME_TICKS;
	}

	@Override
	protected double getDefaultGravity() {
		return 0.02;
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (!level().isClientSide) {
			explode(1.0f);
		}
	}

	/** Water takes half of its strength and boils. */
	@Override
	protected void quench() {
		((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 80, 1.5, 0.6, 1.5, 0.12);
		explode(0.5f);
	}

	private void explode(float share) {
		float size = entityData.get(SIZE);
		double radius = burst(size);
		if (getOwner() instanceof LivingEntity owner) {
			for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), other ->
					Targeting.canHurt(owner, other) && other.distanceTo(this) < radius && isSeenBy(other))) {
				float near = 1.0f - (float) (other.distanceTo(this) / radius);
				Heat.strike(this, owner, other, share * Mth.lerp(size, DAMAGE, DAMAGE_FULL) * Mth.lerp(Math.min(1.0f, near * 1.6f), EDGE_SHARE, 1.0f), PLAYER_SHARE, 5.0f);
				double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
				if (kept > 0.0 && !Targeting.isHeld(other)) {
					Vec3 out = other.position().subtract(position()).multiply(1.0, 0.0, 1.0);
					out = out.length() < 0.05 ? getDeltaMovement().multiply(1.0, 0.0, 1.0) : out;
					BentEntity.push(other, out.normalize().scale((0.4 + 0.6 * size) * kept).add(0.0, (0.3 + 0.25 * size) * kept, 0.0));
				}
			}
			if (share == 1.0f && owner instanceof ServerPlayer player && BendingManager.has(player, Skill.CORONA)) {
				level().addFreshEntity(FireWallEntity.corona(player, position(), Mth.lerp(size, 2.0, 4.0), CORONA_TICKS));
			}
		}
		play(ModSounds.LITTLE_SUN_BURST, 1.0f + 0.8f * size, 1.2f - 0.5f * size);
		discard();
	}

	/** From a bit above, or the ground it lies on would hide it from those who stand there. */
	private boolean isSeenBy(LivingEntity other) {
		return level().clip(new ClipContext(position().add(0.0, 0.6, 0.0), other.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
	}

	private void play(SoundEvent sound, float volume, float pitch) {
		level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(BENDER, 0);
		builder.define(CARRIED, true);
		builder.define(HELD, true);
	}
}
