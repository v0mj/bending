package com.elementalmod.ability;

import com.elementalmod.entity.Holder;
import com.elementalmod.entity.MirrorEntity;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.function.Predicate;

/** Finds out on the server whom a player is aiming a holding move at. */
public final class Targeting {
	/** How far beside the target the player may aim, in blocks. */
	private static final double AIM_FORGIVENESS = 0.8;
	private static final double HOLDER_SEARCH = 30.0;

	private Targeting() {
	}

	/** The target closest to the middle of the view that may be held, or null. */
	@Nullable
	public static LivingEntity find(ServerPlayer player, double range) {
		return find(player, range, target -> canHold(player, target));
	}

	/** The target closest to the middle of the view that may be hurt, bosses and those somebody holds included, or null. */
	@Nullable
	public static LivingEntity aimedAt(ServerPlayer player, double range) {
		return find(player, range, target -> canHurt(player, target));
	}

	/** The target closest to the middle of the view that is wanted, or null. */
	@Nullable
	public static LivingEntity find(ServerPlayer player, double range, Predicate<LivingEntity> isWanted) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), target -> {
			double along = target.getBoundingBox().getCenter().subtract(eye).dot(look);
			return along > 0.0 && along < range
					&& target.getBoundingBox().inflate(AIM_FORGIVENESS).clip(eye, eye.add(look.scale(range))).isPresent()
					&& isWanted.test(target) && player.hasLineOfSight(target);
		}).stream().min(Comparator.comparingDouble(target -> {
			Vec3 way = target.getBoundingBox().getCenter().subtract(eye);
			return way.cross(look).length() + 0.05 * way.length();
		})).orElse(null);
	}

	/** Tells the player why nothing happened. Returns false, for use in Ability.cast. */
	public static boolean refuse(ServerPlayer player, String message) {
		player.displayClientMessage(Component.translatable("message.elementalmod." + message), true);
		return false;
	}

	/** Whether a move may hold someone who is not held yet. It spares bosses and teammates. */
	public static boolean canHold(ServerPlayer player, LivingEntity target) {
		return target != player && target.isAlive() && target.isAttackable() && !target.isInvulnerable()
				&& !target.isSpectator() && !player.isAlliedTo(target) && !MirrorEntity.isOwn(player, target)
				&& !target.getType().is(ConventionalEntityTypeTags.BOSSES)
				&& !(target instanceof Player other && (other.isCreative() || !player.canHarmPlayer(other)))
				&& !isHeld(target);
	}

	/** Whether a move of this owner may hurt someone. It spares teammates and the owner's own pets. */
	public static boolean canHurt(LivingEntity owner, LivingEntity target) {
		return target != owner && target.isAlive() && target.isAttackable() && !target.isSpectator() && !owner.isAlliedTo(target)
				&& !(target instanceof OwnableEntity pet && owner.equals(pet.getOwner())) && !MirrorEntity.isOwn(owner, target)
				&& !(target instanceof Player other && (other.isCreative() || owner instanceof Player player && !player.canHarmPlayer(other)));
	}

	/** Whether a move of any player is holding the target right now. */
	public static boolean isHeld(LivingEntity target) {
		return !target.level().getEntitiesOfClass(Entity.class, target.getBoundingBox().inflate(HOLDER_SEARCH),
				entity -> entity instanceof Holder holder && holder.isHolding(target)).isEmpty();
	}
}
