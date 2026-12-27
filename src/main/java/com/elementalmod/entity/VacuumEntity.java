package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * A place without air. It yanks everyone around it into its middle, and then the air slams back in and
 * throws them out again. Fire goes out without air.
 *
 * <p>Beats in ticks: 4 the hands clap and the air is gone, 22 it slams back.
 */
public class VacuumEntity extends WindEntity implements Holder {
	public static final int EMPTY_TICK = 4;
	public static final int SLAM_TICK = 22;
	public static final int END_TICK = 34;
	public static final double RADIUS = 6.5;

	private static final float DAMAGE = 9.0f;
	private static final float DAMAGE_PLAYER = 5.5f;
	/** What is left of the damage at the edge. */
	private static final float EDGE_SHARE = 0.4f;
	private static final double PULL = 0.85;
	private static final int FIRE_REACH = 5;

	private final Set<LivingEntity> caught = new HashSet<>();

	public VacuumEntity(EntityType<? extends VacuumEntity> type, Level level) {
		super(type, level);
	}

	public VacuumEntity(LivingEntity owner, Vec3 place) {
		this(ModEntities.VACUUM, owner.level());
		setOwner(owner);
		setPos(place);
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return caught.contains(target);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		LivingEntity owner = owner();
		if (owner == null || !owner.isAlive() || tickCount > END_TICK) {
			discard();
			return;
		}
		if (tickCount == EMPTY_TICK) {
			play(ModSounds.VACUUM_PULL, 1.4f, 0.7f);
			putOutFire(owner);
		}
		if (tickCount >= EMPTY_TICK && tickCount < SLAM_TICK) {
			pull(owner);
		} else if (tickCount == SLAM_TICK) {
			slam(owner);
		}
	}

	private void pull(LivingEntity owner) {
		for (Entity entity : level().getEntities(this, getBoundingBox().inflate(RADIUS))) {
			Vec3 way = position().subtract(entity.getBoundingBox().getCenter());
			if (way.length() > RADIUS || !isFree(entity)) {
				continue;
			}
			if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
				push(entity, way.scale(0.25));
			} else if (entity instanceof LivingEntity target && canPull(owner, target)) {
				caught.add(target);
				target.resetFallDistance();
				double share = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
				// Slow at first and then with a jerk, and still in the middle.
				double strength = Math.min(1.0, (tickCount - EMPTY_TICK + 2) / 6.0);
				push(target, way.normalize().scale(Math.min(PULL * strength, way.length() * 0.4) * share));
			}
		}
	}

	private boolean canPull(LivingEntity owner, LivingEntity target) {
		return caught.contains(target) || canHurt(owner, target) && !(target instanceof ArmorStand)
				&& !target.getType().is(ConventionalEntityTypeTags.BOSSES) && !Targeting.isHeld(target);
	}

	/** It does not pull through walls. */
	private boolean isFree(Entity entity) {
		return level().clip(new ClipContext(position(), entity.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
				.getType() == HitResult.Type.MISS;
	}

	private void slam(LivingEntity owner) {
		caught.clear();
		play(ModSounds.VACUUM_SLAM, 1.6f, 0.8f);
		if (level() instanceof ServerLevel server) {
			server.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, getX(), getY(), getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		}
		for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS),
				target -> canHurt(owner, target) && target.getBoundingBox().getCenter().distanceTo(position()) < RADIUS && isFree(target))) {
			Vec3 out = target.getBoundingBox().getCenter().subtract(position());
			float share = 1.0f - (1.0f - EDGE_SHARE) * (float) (out.length() / RADIUS);
			target.clearFire();
			target.hurt(damageSources().thrown(this, owner), share * (target instanceof Player ? DAMAGE_PLAYER : DAMAGE));
			if (Targeting.isHeld(target) || target.getType().is(ConventionalEntityTypeTags.BOSSES)) {
				continue;
			}
			// In the very middle any side is as good as another.
			double turn = random.nextDouble() * Math.PI * 2.0;
			Vec3 flat = out.horizontalDistance() < 0.3 ? new Vec3(Math.cos(turn), 0.0, Math.sin(turn)) : out.multiply(1.0, 0.0, 1.0).normalize();
			blowAway(target, flat.scale(1.15).add(0.0, 0.55, 0.0));
		}
	}

	private void putOutFire(LivingEntity owner) {
		BlockPos middle = blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-FIRE_REACH, -FIRE_REACH, -FIRE_REACH), middle.offset(FIRE_REACH, FIRE_REACH, FIRE_REACH))) {
			if (level().getBlockState(pos).getBlock() instanceof BaseFireBlock && owner instanceof Player player && level().mayInteract(player, pos)) {
				level().removeBlock(pos, false);
			}
		}
	}
}
