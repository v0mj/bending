package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.Soaked;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The reflection a player steps out of. It is a living entity, so mobs can go for it. The first blow
 * makes it burst over whoever stands close.
 */
public class MirrorEntity extends LivingEntity {
	private static final int LIFETIME_TICKS = 160;
	private static final double LURE_RANGE = 20.0;
	private static final int LURE_INTERVAL_TICKS = 10;
	private static final double BURST_RADIUS = 3.5;
	private static final float BURST_DAMAGE = 4.0f;
	private static final float BURST_DAMAGE_PLAYER = 2.5f;
	private static final double KNOCKBACK = 0.8;

	private static final EntityDataAccessor<Integer> OWNER =
			SynchedEntityData.defineId(MirrorEntity.class, EntityDataSerializers.INT);

	public MirrorEntity(EntityType<? extends MirrorEntity> type, Level level) {
		super(type, level);
	}

	public MirrorEntity(Level level, LivingEntity owner) {
		this(ModEntities.MIRROR, level);
		moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
		setYHeadRot(owner.getYRot());
		setYBodyRot(owner.getYRot());
		entityData.set(OWNER, owner.getId());
	}

	@Nullable
	public LivingEntity owner() {
		return level().getEntity(entityData.get(OWNER)) instanceof LivingEntity living ? living : null;
	}

	/** Whether this is a player's own reflection, which their moves leave alone. */
	public static boolean isOwn(Entity owner, Entity target) {
		return target instanceof MirrorEntity mirror && mirror.owner() == owner;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		if (owner == null || !owner.isAlive() || tickCount >= LIFETIME_TICKS) {
			fallApart();
		} else if (tickCount % LURE_INTERVAL_TICKS == 1) {
			lure(owner);
		}
	}

	/** Mobs that are after the player take the reflection for them, as long as it is closer. */
	private void lure(LivingEntity owner) {
		for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(LURE_RANGE),
				mob -> mob.getTarget() == owner && mob.distanceToSqr(this) <= mob.distanceToSqr(owner) + 1.0)) {
			mob.setTarget(this);
			if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
				mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, this);
			}
		}
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (level().isClientSide || isRemoved()) {
			return false;
		}
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			discard();
			return true;
		}
		// Fire, falls and the like do nothing to water.
		if (source.getEntity() == null && !source.is(DamageTypeTags.IS_EXPLOSION) || source.getEntity() == owner()) {
			return false;
		}
		burst();
		return true;
	}

	private void burst() {
		LivingEntity owner = owner();
		fallApart();
		if (owner == null) {
			return;
		}
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BURST_RADIUS),
				other -> other != this && other.distanceTo(this) < BURST_RADIUS + 0.5 * other.getBbWidth() && Targeting.canHurt(owner, other))) {
			other.clearFire();
			if (other.hurt(damageSources().thrown(this, owner), other instanceof Player ? BURST_DAMAGE_PLAYER : BURST_DAMAGE)) {
				other.knockback(KNOCKBACK, getX() - other.getX(), getZ() - other.getZ());
			}
			Soaked.soak(other);
		}
	}

	private void fallApart() {
		level().playSound(null, getX(), getY() + 1.0, getZ(), ModSounds.WATER_HIT, SoundSource.PLAYERS, 1.0f, 0.9f);
		// The client lets it burst when the entity goes away.
		discard();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	public boolean isAffectedByPotions() {
		return false;
	}

	@Override
	public Iterable<ItemStack> getArmorSlots() {
		return List.of();
	}

	@Override
	public ItemStack getItemBySlot(EquipmentSlot slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
	}

	@Override
	public HumanoidArm getMainArm() {
		return HumanoidArm.RIGHT;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(OWNER, 0);
	}
}
