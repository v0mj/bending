package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Metal;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.NonNullList;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Magnet. Arrows stick to it, and so does the weapon of whoever strikes its owner, if there is metal in it. All of it circles
 * around the owner, along with a few splinters of steel, until the same key shoots it off.
 *
 * <p>Nobody loses anything for good: the weapon of a player goes into their backpack, and mobs get theirs back. What
 * circles is only a picture of it.
 */
public class MagnetEntity extends MetalEntity {
	/** How much can stick to it. */
	public static final int PLACES = 12;
	private static final int SPLINTERS = 3;
	/** What Strong Magnet adds. */
	private static final int MORE_SPLINTERS = 2;
	private static final int MORE_TICKS = 60;
	private static final int LIFE_TICKS = 140;
	/** From when the key is pressed until the first of it flies. */
	private static final int SHOOT_TICKS = 3;
	private static final double RADIUS = 2.9;
	private static final double SEARCH = 8.0;
	/** Polarity. */
	private static final double REPEL_RADIUS = 6.0;
	private static final float REPEL_DAMAGE = 5.0f;

	private static final List<EntityDataAccessor<ItemStack>> CAUGHT = new ArrayList<>();
	private static final EntityDataAccessor<Integer> CATCHES;
	private static final EntityDataAccessor<Boolean> REPELLING;

	static {
		for (int i = 0; i < PLACES; i++) {
			CAUGHT.add(SynchedEntityData.defineId(MagnetEntity.class, EntityDataSerializers.ITEM_STACK));
		}
		CATCHES = SynchedEntityData.defineId(MagnetEntity.class, EntityDataSerializers.INT);
		REPELLING = SynchedEntityData.defineId(MagnetEntity.class, EntityDataSerializers.BOOLEAN);
	}

	private int life = LIFE_TICKS;
	private int shootAt = -1;
	private final List<Disarmed> disarmed = new ArrayList<>();

	public MagnetEntity(EntityType<? extends MagnetEntity> type, Level level) {
		super(type, level);
	}

	public MagnetEntity(LivingEntity owner) {
		super(ModEntities.MAGNET, owner);
		boolean strong = BendingManager.has(owner, Skill.STRONG_MAGNET);
		life += strong ? MORE_TICKS : 0;
		for (int i = 0; i < SPLINTERS + (strong ? MORE_SPLINTERS : 0); i++) {
			entityData.set(CAUGHT.get(i), new ItemStack(Items.IRON_NUGGET));
		}
	}

	@Nullable
	public static MagnetEntity of(Player player) {
		return player.level().getEntitiesOfClass(MagnetEntity.class, player.getBoundingBox().inflate(6.0),
				magnet -> magnet.owner() == player && !magnet.isRemoved()).stream().findFirst().orElse(null);
	}

	/** What sticks at a place, or an empty stack. */
	public ItemStack caught(int place) {
		return entityData.get(CAUGHT.get(place));
	}

	/** How often something new has stuck to it. */
	public int catches() {
		return entityData.get(CATCHES);
	}

	/** Whether it has turned around and throws everything away. */
	public boolean isRepelling() {
		return entityData.get(REPELLING);
	}

	/** Where something circles, seen from the feet of the owner. */
	public static Vec3 orbit(int place, float ticks) {
		double angle = Mth.TWO_PI * place * 0.382 + ticks * (0.17 + 0.012 * (place % 4));
		double wide = 1.15 + 0.16 * (place % 3);
		return new Vec3(Math.cos(angle) * wide, 1.05 + 0.42 * Math.sin(place * 2.4) + 0.12 * Math.sin(ticks * 0.13 + place), Math.sin(angle) * wide);
	}

	/** Whether the magnet rips the weapon out of the hand of whoever strikes. Then the blow does nothing. */
	public static boolean disarms(ServerPlayer player, DamageSource source) {
		if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker == player || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| !Metal.isMetal(attacker.getMainHandItem())) {
			return false;
		}
		MagnetEntity magnet = of(player);
		if (magnet == null || magnet.shootAt >= 0) {
			return false;
		}
		magnet.rip(attacker);
		Metal.push(attacker, player.position(), 0.5, 0.2);
		return true;
	}

	private void rip(LivingEntity attacker) {
		ItemStack weapon = attacker.getMainHandItem();
		stick(weapon.copyWithCount(1));
		play(ModSounds.MAGNET_RIP, 1.0f, 1.0f);
		if (attacker instanceof ServerPlayer other) {
			stash(other);
		} else if (attacker instanceof Mob mob && !mob.isPersistenceRequired()) {
			// Whoever picked something up keeps it, because it may belong to a player.
			disarmed.add(new Disarmed(mob, weapon.copy()));
			mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		}
	}

	/** Moves the weapon of a player out of their hotbar. */
	private static void stash(ServerPlayer other) {
		Inventory inventory = other.getInventory();
		NonNullList<ItemStack> items = inventory.items;
		int slot = Inventory.getSelectionSize() + other.getRandom().nextInt(items.size() - Inventory.getSelectionSize());
		for (int i = Inventory.getSelectionSize(); i < items.size(); i++) {
			if (items.get(i).isEmpty()) {
				slot = i;
				break;
			}
		}
		ItemStack weapon = items.get(inventory.selected);
		items.set(inventory.selected, items.get(slot));
		items.set(slot, weapon);
		inventory.setChanged();
		other.containerMenu.broadcastChanges();
	}

	private void stick(ItemStack stack) {
		entityData.set(CATCHES, catches() + 1);
		for (int i = 0; i < PLACES; i++) {
			if (caught(i).isEmpty()) {
				entityData.set(CAUGHT.get(i), stack);
				return;
			}
		}
	}

	/** Lets everything fly where the owner looks. */
	public void shoot() {
		if (shootAt < 0 && owner() instanceof ServerPlayer owner) {
			shootAt = tickCount + SHOOT_TICKS;
			BendingMotion.MAGNET_FIRE.play(owner);
		}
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
		} else if (shootAt >= 0) {
			if (tickCount >= shootAt) {
				shootNext(player);
			}
		} else if (tickCount > life) {
			play(ModSounds.MAGNET_END, 0.8f, 1.0f);
			discard();
		} else {
			catchArrows(player);
			if (tickCount % 20 == 1) {
				play(ModSounds.MAGNET_HUM, 0.5f, 1.0f);
			}
		}
	}

	private void shootNext(ServerPlayer owner) {
		if (tickCount == shootAt && BendingManager.has(owner, Skill.POLARITY)) {
			repel(owner);
		}
		for (int i = PLACES - 1; i >= 0; i--) {
			ItemStack stack = caught(i);
			if (!stack.isEmpty()) {
				entityData.set(CAUGHT.get(i), ItemStack.EMPTY);
				level().addFreshEntity(new SteelShotEntity(owner, stack, owner.position().add(orbit(i, tickCount))));
				play(ModSounds.MAGNET_SHOOT, 0.8f, 1.1f);
				return;
			}
		}
		discard();
	}

	private void repel(ServerPlayer owner) {
		entityData.set(REPELLING, true);
		play(ModSounds.MAGNET_REPEL, 1.2f, 1.0f);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(REPEL_RADIUS),
				other -> canHurt(owner, other) && other.distanceTo(owner) < REPEL_RADIUS && owner.hasLineOfSight(other))) {
			if (Metal.isMetal(other)) {
				Metal.strike(this, owner, other, REPEL_DAMAGE);
			}
			Metal.push(other, owner.position(), Metal.isMetal(other) ? 1.7 : 1.0, 0.36);
		}
	}

	private void catchArrows(ServerPlayer owner) {
		for (AbstractArrow arrow : level().getEntitiesOfClass(AbstractArrow.class, owner.getBoundingBox().inflate(SEARCH), arrow -> isForeign(owner, arrow))) {
			Vec3 middle = position().add(0.0, 1.0, 0.0);
			Vec3 way = arrow.getDeltaMovement();
			// The closest it comes to the middle in the coming tick.
			double along = way.lengthSqr() < 1.0e-6 ? 0.0 : Mth.clamp(middle.subtract(arrow.position()).dot(way) / way.lengthSqr(), 0.0, 1.0);
			if (arrow.position().add(way.scale(along)).distanceTo(middle) > RADIUS) {
				continue;
			}
			play(ModSounds.MAGNET_CATCH, 0.9f, 1.0f);
			if (arrow instanceof ThrownTrident) {
				// Nobody should lose one of those. It drops to the ground instead.
				arrow.setDeltaMovement(way.scale(-0.05));
				arrow.hasImpulse = true;
				entityData.set(CATCHES, catches() + 1);
				continue;
			}
			stick(new ItemStack(Items.ARROW));
			arrow.discard();
		}
	}

	private static boolean isForeign(ServerPlayer owner, AbstractArrow arrow) {
		Entity shooter = arrow.getOwner();
		return !arrow.isRemoved() && !arrow.isPassenger() && shooter != owner && !(shooter != null && owner.isAlliedTo(shooter)) && !arrow.isNoPhysics()
				// Those that stick in the ground stay there.
				&& !(arrow.tickCount > 1 && arrow.position().distanceToSqr(arrow.xo, arrow.yo, arrow.zo) < 1.0e-6)
				&& arrow.getDeltaMovement().lengthSqr() > 0.02;
	}

	/** Mobs get their weapons back. The cooldown starts now. */
	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide && !isRemoved()) {
			for (Disarmed one : disarmed) {
				if (one.mob.isAlive() && one.mob.getMainHandItem().isEmpty()) {
					one.mob.setItemSlot(EquipmentSlot.MAINHAND, one.weapon);
				}
			}
			disarmed.clear();
			if (reason == RemovalReason.DISCARDED && owner() instanceof ServerPlayer owner) {
				BendingManager.startCooldown(owner, Abilities.MAGNET);
			}
		}
		super.remove(reason);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		CAUGHT.forEach(place -> builder.define(place, ItemStack.EMPTY));
		builder.define(CATCHES, 0);
		builder.define(REPELLING, false);
	}

	private record Disarmed(Mob mob, ItemStack weapon) {
	}
}
