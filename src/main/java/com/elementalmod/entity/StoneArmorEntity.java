package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rocks that cling to the body of their owner. They take most of every blow, and one of them breaks each
 * time. What is left can be shot off, one after another.
 */
public class StoneArmorEntity extends EarthEntity {
	/** Chest, back, both shoulders, both thighs and both forearms, in the order in which they break last to first. */
	public static final int PIECES = 8;
	private static final int ALL = (1 << PIECES) - 1;
	/** The rocks have arrived. */
	public static final int DON_TICKS = 12;
	private static final int LASTING_TICKS = 1200;
	private static final int REFRESH_TICKS = 5;
	/** Resistance of this level takes 60 % of a blow. */
	private static final int RESISTANCE = 2;
	/** From when the key is pressed until the arms burst open. */
	private static final int SHOOT_TICKS = 3;

	private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(StoneArmorEntity.class, EntityDataSerializers.INT);

	private int shootTick = -1;

	public StoneArmorEntity(EntityType<? extends StoneArmorEntity> type, Level level) {
		super(type, level);
	}

	public StoneArmorEntity(LivingEntity owner, BlockState ground) {
		super(ModEntities.STONE_ARMOR, owner, owner.position(), ground);
	}

	@Nullable
	public static StoneArmorEntity of(Player player) {
		return player.level().getEntitiesOfClass(StoneArmorEntity.class, player.getBoundingBox().inflate(8.0),
				armor -> armor.owner() == player && !armor.isRemoved()).stream().findFirst().orElse(null);
	}

	public int left() {
		return entityData.get(LEFT);
	}

	public boolean has(int piece) {
		return (left() >> piece & 1) != 0;
	}

	/** Somebody has hit its owner. */
	public static void onBlow(LivingEntity hurt, DamageSource source) {
		if (hurt instanceof ServerPlayer player && source.getEntity() != null && source.getEntity() != hurt) {
			StoneArmorEntity armor = of(player);
			if (armor != null && armor.shootTick < 0) {
				armor.lose();
			}
		}
	}

	private void lose() {
		int highest = 31 - Integer.numberOfLeadingZeros(left());
		if (highest >= 0) {
			entityData.set(LEFT, left() & ~(1 << highest));
			play(ModSounds.ARMOR_BREAK, 1.0f, 1.0f);
			Ground.spray((ServerLevel) level(), ground(), position().add(0.0, 1.0, 0.0), 12, 0.35, 0.4, 0.15);
		}
	}

	/** Lets all that is left fly where the owner looks. Returns whether it began to. */
	public boolean shoot() {
		if (shootTick >= 0 || tickCount < DON_TICKS) {
			return false;
		}
		shootTick = tickCount + SHOOT_TICKS;
		return true;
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
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator() || left() == 0 || tickCount > LASTING_TICKS) {
			end();
			return;
		}
		if (shootTick < 0) {
			if (tickCount % REFRESH_TICKS == 0) {
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2 * REFRESH_TICKS, RESISTANCE, true, false, false));
			}
		} else if (tickCount >= shootTick) {
			int highest = 31 - Integer.numberOfLeadingZeros(left());
			entityData.set(LEFT, left() & ~(1 << highest));
			level().addFreshEntity(new StoneShardEntity(player, ground(), highest));
			play(ModSounds.ARMOR_SHOOT, 0.9f, 1.2f);
		}
	}

	private void end() {
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.STONE_ARMOR);
		}
		if (left() != 0) {
			play(ModSounds.ARMOR_BREAK, 1.0f, 0.8f);
		}
		discard();
	}

	/** About where a piece sits, for what flies off. */
	public static Vec3 place(LivingEntity owner, int piece) {
		Vec3 ahead = Vec3.directionFromRotation(0.0f, owner.yBodyRot);
		Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
		double side = piece < 2 ? 0.0 : piece % 2 == 0 ? 1.0 : -1.0;
		double high = piece < 2 ? 1.15 : piece < 4 ? 1.4 : piece < 6 ? 0.6 : 0.95;
		return owner.position().add(ahead.scale(piece == 0 ? 0.35 : piece == 1 ? -0.3 : 0.1)).add(right.scale(side * (piece < 4 || piece > 5 ? 0.45 : 0.2))).add(0.0, high, 0.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LEFT, ALL);
	}
}
