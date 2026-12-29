package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Lava;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A blob of lava. It hangs above the hand of its owner, is thrown in a bow, and splashes on whatever it meets. A large one
 * bursts into small ones. Volcanoes spit them too.
 */
public class MagmaBombEntity extends ThrowableProjectile implements BentLava {
	/** It has come out of the ground now. Before that it cannot leave. */
	public static final int READY_TICK = 5;
	/** From when the key is let go until it leaves the hand. */
	private static final int THROW_TICKS = 2;
	private static final int LIFETIME_TICKS = 110;
	private static final double AIM_RANGE = 40.0;
	private static final float RADIUS = 0.3f;
	private static final float RADIUS_FULL = 0.95f;
	/** The size of the drops that fly out of a large one. */
	private static final float DROP_SIZE = -0.16f;
	private static final double SPEED = 1.3;
	private static final double SPEED_FULL = 1.05;
	public static final double GRAVITY = 0.055;
	private static final float DAMAGE = 5.0f;
	private static final float DAMAGE_FULL = 14.0f;
	private static final float DROP_DAMAGE = 3.0f;
	private static final float EDGE_SHARE = 0.5f;
	private static final double SPLASH = 2.2;
	private static final double SPLASH_FULL = 4.2;
	private static final double HEAVY_SHARE = 1.35;
	private static final float BURSTS = 0.5f;
	private static final int DROPS = 6;
	private static final int DROPS_MANY = 10;
	private static final int DROPS_SMALL = 3;
	private static final int PUDDLE_TICKS = 60;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(MagmaBombEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> BENDER = SynchedEntityData.defineId(MagmaBombEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> CARRIED = SynchedEntityData.defineId(MagmaBombEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(MagmaBombEntity.class, EntityDataSerializers.BOOLEAN);

	/** Whether it may burst into drops. */
	private boolean bursts = true;
	private int throwTick = -1;
	private int flownTicks;
	private float shownSize;
	private float oldSize;

	public MagmaBombEntity(EntityType<? extends MagmaBombEntity> type, Level level) {
		super(type, level);
	}

	/** In the hand of its owner. */
	public MagmaBombEntity(LivingEntity owner) {
		super(ModEntities.MAGMA_BOMB, owner, owner.level());
		entityData.set(BENDER, owner.getId());
		entityData.set(CARRIED, true);
		entityData.set(HELD, true);
		setPos(placeAbove(owner));
	}

	/** One that already flies. */
	public MagmaBombEntity(LivingEntity owner, Vec3 place, Vec3 velocity, float size, boolean bursts) {
		super(ModEntities.MAGMA_BOMB, owner, owner.level());
		entityData.set(BENDER, owner.getId());
		entityData.set(SIZE, size);
		this.bursts = bursts;
		shownSize = size;
		oldSize = size;
		setPos(place);
		setDeltaMovement(velocity);
		hasImpulse = true;
	}

	/** Small drops that fly out of a place to all sides. */
	public static void drops(LivingEntity owner, Vec3 place, int count) {
		double turned = owner.getRandom().nextDouble() * Mth.TWO_PI;
		for (int i = 0; i < count; i++) {
			double angle = turned + i * Mth.TWO_PI / count;
			double out = 0.17 + 0.13 * owner.getRandom().nextDouble();
			owner.level().addFreshEntity(new MagmaBombEntity(owner, place, new Vec3(Math.cos(angle) * out, 0.4 + 0.14 * owner.getRandom().nextDouble(), Math.sin(angle) * out),
					DROP_SIZE, false));
		}
	}

	/** The one in a player's hand, or null. */
	@Nullable
	public static MagmaBombEntity of(Player player) {
		return player.level().getEntitiesOfClass(MagmaBombEntity.class, player.getBoundingBox().inflate(8.0),
				bomb -> bomb.isCarried() && bomb.entityData.get(BENDER) == player.getId() && !bomb.isRemoved()).stream().findFirst().orElse(null);
	}

	public boolean isCarried() {
		return entityData.get(CARRIED);
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	/** From 0 for a tap to 1, and below 0 for a drop. */
	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public static float radius(float size) {
		return Mth.lerp(size, RADIUS, RADIUS_FULL);
	}

	@Nullable
	private LivingEntity bender() {
		return level().getEntity(entityData.get(BENDER)) instanceof LivingEntity living ? living : null;
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	public void letGo() {
		entityData.set(HELD, false);
		throwTick = Math.max(READY_TICK, tickCount) + THROW_TICKS;
	}

	/** On the raised right hand. It comes there out of the ground. */
	private Vec3 placeAbove(LivingEntity owner) {
		float radius = radius(entityData.get(SIZE));
		Vec3 ahead = Vec3.directionFromRotation(0.0f, owner.getYRot());
		Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
		double risen = Math.min(1.0, tickCount / (double) READY_TICK);
		return owner.position().add(ahead.scale(Mth.lerp(risen, 1.3, 0.55 + 0.45 * radius))).add(right.scale(0.55 + 0.6 * radius))
				.add(0.0, Mth.lerp(risen * (2.0 - risen), -0.4, 1.35 + 0.8 * radius), 0.0);
	}

	@Override
	public void tick() {
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		if (isCarried()) {
			baseTick();
			carry();
			return;
		}
		if (!level().isClientSide && !isPassenger()) {
			if (level().getFluidState(blockPosition()).is(FluidTags.WATER)) {
				quench();
			} else {
				hitBeside();
			}
			if (isRemoved()) {
				return;
			}
		}
		super.tick();
		if (!level().isClientSide && !isPassenger() && ++flownTicks > LIFETIME_TICKS) {
			discard();
		}
	}

	private void carry() {
		LivingEntity owner = bender();
		if (level().isClientSide) {
			if (owner != null) {
				setPos(placeAbove(owner));
			}
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			discard();
			return;
		}
		setPos(placeAbove(owner));
		if (throwTick >= 0 && tickCount >= throwTick) {
			leave(player);
		}
	}

	private void leave(ServerPlayer owner) {
		float size = entityData.get(SIZE);
		Vec3 eye = owner.getEyePosition();
		LivingEntity target = Targeting.aimedAt(owner, AIM_RANGE);
		Vec3 aim = target != null ? target.position().add(0.0, target.getBbHeight() * 0.4, 0.0) : level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		// Somebody who looks at their own feet still throws it ahead.
		Vec3 way = aim.distanceTo(eye) < 2.5 ? owner.getLookAngle() : aim.subtract(position()).normalize();
		double speed = Mth.lerp(size, SPEED, SPEED_FULL);
		double ticks = aim.distanceTo(position()) / speed;
		entityData.set(CARRIED, false);
		setDeltaMovement(way.scale(speed).add(0.0, 0.52 * GRAVITY * ticks, 0.0));
		hasImpulse = true;
		play(ModSounds.MAGMA_THROW, 1.0f, 1.1f - 0.35f * size);
	}

	/** Water turns it to stone. */
	private void quench() {
		ServerLevel level = (ServerLevel) level();
		level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 16, 0.4, 0.2, 0.4, 0.04);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), getX(), getY() + 0.2, getZ(), 20, 0.3, 0.2, 0.3, 0.1);
		play(ModSounds.LAVA_QUENCH, 0.8f, 1.0f);
		discard();
	}

	/** The game only looks along a thin line. This also hits what its sides touch, but not through walls. */
	private void hitBeside() {
		float reach = Math.max(0.3f, 0.8f * radius(entityData.get(SIZE)));
		Vec3 start = position();
		Vec3 way = getDeltaMovement();
		Vec3 end = level().clip(new ClipContext(start, start.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, start, end, getBoundingBox().expandTowards(way).inflate(reach + 0.5), this::canHitEntity, reach);
		if (hit != null) {
			hitTargetOrDeflectSelf(hit);
		}
	}

	@Override
	protected boolean canHitEntity(Entity target) {
		return super.canHitEntity(target) && !(target instanceof MagmaBombEntity)
				&& !(getOwner() instanceof LivingEntity owner && target instanceof LivingEntity living && !Targeting.canHurt(owner, living));
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (level().isClientSide || isRemoved()) {
			return;
		}
		if (getOwner() instanceof LivingEntity owner) {
			LivingEntity struck = result instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living ? living : null;
			// A little back out of the wall it has hit.
			splash(owner, struck, result.getLocation().subtract(getDeltaMovement().normalize().scale(0.25)));
		}
		// The client lets it splash when the entity goes away.
		discard();
	}

	private void splash(LivingEntity owner, @Nullable LivingEntity struck, Vec3 place) {
		float size = entityData.get(SIZE);
		boolean isDrop = size < 0.0f;
		boolean heavy = BendingManager.has(owner, Skill.HEAVY_MAGMA);
		double radius = Mth.lerp(size, SPLASH, SPLASH_FULL) * (heavy ? HEAVY_SHARE : 1.0);
		float damage = isDrop ? DROP_DAMAGE : Mth.lerp(size, DAMAGE, DAMAGE_FULL);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), other -> Targeting.canHurt(owner, other)
				&& (other == struck || other.getBoundingBox().getCenter().distanceTo(place) < radius + other.getBbWidth() / 2.0 && canReach(place, other)))) {
			float near = other == struck ? 1.0f : 1.0f - (float) Math.min(1.0, other.getBoundingBox().getCenter().distanceTo(place) / radius);
			if (Lava.strike(this, owner, other, damage * Mth.lerp(Math.min(1.0f, 1.6f * near), EDGE_SHARE, 1.0f)) && !isDrop) {
				Lava.push(other, place, 0.25 + 0.5 * size, 0.18 + 0.3 * size);
			}
		}
		play(size > BURSTS ? ModSounds.MAGMA_BURST : ModSounds.MAGMA_SPLASH, isDrop ? 0.5f : 1.0f + 0.5f * size, isDrop ? 1.4f : 1.1f - 0.3f * size);
		Vec3 ground = Ground.surface(this, place, 0.2, 2.5);
		if (ground != place) {
			level().addFreshEntity(new LavaPuddleEntity(owner, ground, isDrop ? 0.75f : (float) (radius * 0.6), isDrop ? PUDDLE_TICKS / 2 : PUDDLE_TICKS));
		}
		int drops = !bursts ? 0 : size >= BURSTS ? BendingManager.has(owner, Skill.CLUSTER) ? DROPS_MANY : DROPS
				: BendingManager.has(owner, Skill.CHAIN_ERUPTION) ? DROPS_SMALL : 0;
		if (drops > 0) {
			drops(owner, place.add(0.0, 0.4, 0.0), drops);
		}
	}

	private boolean canReach(Vec3 place, LivingEntity other) {
		return level().clip(new ClipContext(place, other.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
	}

	private void play(SoundEvent sound, float volume, float pitch) {
		level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch + 0.1f * (random.nextFloat() - 0.5f));
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(SIZE, 0.0f);
		builder.define(BENDER, 0);
		builder.define(CARRIED, false);
		builder.define(HELD, false);
	}
}
