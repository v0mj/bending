package com.elementalmod.bending;

import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Targeting;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The rules of metal, the sub bending of earth. Like earth it has no meter, and it needs no ground: the bender carries it.
 * Whoever wears metal feels it more, because their own armor turns against them. Diamond and leather are safe.
 */
public final class Metal {
	/** Weapons, tools and armor that a magnet can hold. */
	private static final TagKey<Item> ITEMS = TagKey.create(Registries.ITEM, ElementalMod.id("metal"));
	/** Creatures that are made of it. */
	private static final TagKey<EntityType<?>> CREATURES = TagKey.create(Registries.ENTITY_TYPE, ElementalMod.id("metal"));
	private static final float ARMORED = 1.25f;
	private static final float COLD_IRON = 1.5f;
	private static final float PLAYER_SHARE = 0.55f;

	private Metal() {
	}

	public static boolean isMetal(ItemStack stack) {
		return stack.is(ITEMS);
	}

	/** Whether somebody wears metal, or is made of it. */
	public static boolean isMetal(LivingEntity target) {
		if (target.getType().is(CREATURES)) {
			return true;
		}
		for (ItemStack armor : target.getArmorSlots()) {
			if (isMetal(armor)) {
				return true;
			}
		}
		return isMetal(target.getItemBySlot(EquipmentSlot.BODY));
	}

	/** One blow with metal. Returns false when it did not hurt. */
	public static boolean strike(Entity metal, LivingEntity bender, LivingEntity target, float damage) {
		target.invulnerableTime = 0;
		float more = !isMetal(target) ? 1.0f : BendingManager.has(bender, Skill.COLD_IRON) ? COLD_IRON : ARMORED;
		return target.hurt(metal.damageSources().thrown(metal, bender), damage * more * (target instanceof Player ? PLAYER_SHARE : 1.0f));
	}

	/** Throws somebody away from a place. Whoever is held stays where they are. */
	public static void push(LivingEntity target, Vec3 from, double speed, double upward) {
		double share = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (share <= 0.0 || Targeting.isHeld(target)) {
			return;
		}
		Vec3 out = target.position().subtract(from).multiply(1.0, 0.0, 1.0);
		out = out.length() < 0.05 ? Vec3.directionFromRotation(0.0f, target.getYRot() + 180.0f) : out.normalize();
		target.setDeltaMovement(out.scale(speed).add(0.0, upward, 0.0).scale(share));
		target.hasImpulse = true;
		target.hurtMarked = target instanceof ServerPlayer;
	}
}
