package com.elementalmod.entity;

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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Redirect. For a moment the open hand of the player takes in the first blow that somebody deals them. It runs through
 * the body, and leaves through the other hand as a bolt that goes back to where it came from.
 */
public class RedirectEntity extends FireEntity implements BentLightning {
	private static final int WINDOW_TICKS = 26;
	/** What Open Palm adds. */
	private static final int OPEN_PALM_TICKS = 10;
	/** From the blow until it leaves again. Meanwhile nothing else hurts the player either. */
	public static final int THROUGH_TICKS = 6;
	private static final int SAFE_TICKS = 12;
	private static final float SHARE = 1.5f;
	private static final float RETURN_STROKE_SHARE = 2.2f;
	private static final float LEAST_DAMAGE = 6.0f;
	private static final float MOST_DAMAGE = 24.0f;
	private static final double RANGE = 36.0;

	private static final EntityDataAccessor<Boolean> LOADED = SynchedEntityData.defineId(RedirectEntity.class, EntityDataSerializers.BOOLEAN);

	private int window = WINDOW_TICKS;
	private int takenAt = -1;
	private float taken;
	@Nullable
	private Entity from;

	public RedirectEntity(EntityType<? extends RedirectEntity> type, Level level) {
		super(type, level);
	}

	public RedirectEntity(LivingEntity owner) {
		super(ModEntities.REDIRECT, owner);
		setPos(owner.position());
		if (BendingManager.has(owner, Skill.OPEN_PALM)) {
			window += OPEN_PALM_TICKS;
		}
	}

	@Nullable
	public static RedirectEntity of(Player player) {
		return player.level().getEntitiesOfClass(RedirectEntity.class, player.getBoundingBox().inflate(6.0),
				redirect -> redirect.owner() == player && !redirect.isRemoved()).stream().findFirst().orElse(null);
	}

	/** Whether a blow runs through the body right now. */
	public boolean isLoaded() {
		return entityData.get(LOADED);
	}

	/** Whether an open hand takes in this blow. Falls, hunger and the like cannot be taken in. */
	public static boolean takesIn(ServerPlayer player, DamageSource source, float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() == null && !source.is(DamageTypeTags.IS_LIGHTNING) || source.getEntity() == player || amount <= 0.0f) {
			return false;
		}
		RedirectEntity redirect = of(player);
		if (redirect == null) {
			return false;
		}
		if (redirect.takenAt < 0) {
			redirect.take(player, source, amount);
		}
		if (source.getDirectEntity() instanceof Projectile projectile) {
			projectile.discard();
		}
		return true;
	}

	private void take(ServerPlayer player, DamageSource source, float amount) {
		takenAt = tickCount;
		taken = amount;
		from = source.getEntity();
		entityData.set(LOADED, true);
		Lightning.fillBattery(player);
		play(ModSounds.REDIRECT_TAKE, 1.2f, 1.0f);
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			discard();
			return;
		}
		if (takenAt < 0) {
			if (tickCount > window) {
				discard();
			}
			return;
		}
		int since = tickCount - takenAt;
		if (since == THROUGH_TICKS - 2) {
			BendingMotion.THUNDERBOLT_SHOOT.play(player);
		} else if (since == THROUGH_TICKS) {
			giveBack(player);
			entityData.set(LOADED, false);
		} else if (since > SAFE_TICKS) {
			discard();
		}
	}

	private void giveBack(ServerPlayer owner) {
		float damage = Math.clamp(taken * (BendingManager.has(owner, Skill.RETURN_STROKE) ? RETURN_STROKE_SHARE : SHARE), LEAST_DAMAGE, MOST_DAMAGE);
		LivingEntity target = from instanceof LivingEntity living && canHurt(owner, living) && living.distanceTo(owner) < RANGE ? living : null;
		Vec3 eye = owner.getEyePosition();
		Vec3 place = level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(RANGE / 2.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		BoltEntity.chain(owner, target, place, 0.6f, damage, 0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LOADED, false);
	}
}
