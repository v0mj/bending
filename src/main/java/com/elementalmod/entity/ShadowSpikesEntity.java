package com.elementalmod.entity;

import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Ground;
import com.elementalmod.bending.Shadow;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Spikes that shoot out of the ground one after the other, straight ahead. Server and clients each find their way. */
public class ShadowSpikesEntity extends ShadowEntity {
	public static final int FIRST_TICK = 3;
	/** So long each of them stays, the way up and down included. */
	public static final int STAY_TICKS = 18;
	private static final double STEP = 1.1;
	private static final int COUNT = 14;
	private static final int COUNT_LONG = 21;
	private static final double WIDTH = 1.0;
	private static final double WIDTH_LONG = 1.6;
	private static final float DAMAGE = 7.0f;
	private static final float SHARP = 1.25f;
	private static final EntityDataAccessor<Boolean> LONG = SynchedEntityData.defineId(ShadowSpikesEntity.class, EntityDataSerializers.BOOLEAN);
	private final Set<Entity> hit = new HashSet<>();
	private List<Vec3> places;

	public ShadowSpikesEntity(EntityType<? extends ShadowSpikesEntity> type, Level level) {
		super(type, level);
	}

	public ShadowSpikesEntity(LivingEntity owner) {
		super(ModEntities.SHADOW_SPIKES, owner, owner.position());
		setYRot(owner.getYRot());
		entityData.set(LONG, BendingManager.has(owner, Skill.LONG_SPIKES));
	}

	public double width() {
		return entityData.get(LONG) ? WIDTH_LONG : WIDTH;
	}

	/** Where they come out, from the first to the last. */
	public List<Vec3> places() {
		if (places == null) {
			places = new ArrayList<>();
			Vec3 way = Vec3.directionFromRotation(0.0f, getYRot());
			Vec3 last = position();
			for (int i = 0; i < (entityData.get(LONG) ? COUNT_LONG : COUNT); i++) {
				Vec3 next = Ground.surface(this, last.add(way.scale(STEP)), 1.7, 3.0);
				Vec3 low = last.add(0.0, 1.2, 0.0);
				if (level().clip(new ClipContext(low, next.add(0.0, 1.2, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
					break;
				}
				places.add(next);
				last = next;
			}
		}
		return places;
	}

	@Override
	public void tick() {
		super.tick();
		int index = tickCount - FIRST_TICK;
		if (level().isClientSide || index < 0) {
			return;
		}
		if (index > places().size() + STAY_TICKS || !(owner() instanceof ServerPlayer owner)) {
			discard();
			return;
		}
		if (index >= places().size()) {
			return;
		}
		Vec3 place = places().get(index);
		if (index % 2 == 0) {
			level().playSound(null, place.x, place.y, place.z, ModSounds.SPIKES_RISE, SoundSource.PLAYERS, 0.8f, 0.8f + 0.4f * random.nextFloat());
		}
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(place.add(0.0, 1.0, 0.0), 2.0 * width() + 0.4, 3.0, 2.0 * width() + 0.4),
				other -> canHurt(owner, other) && !hit.contains(other))) {
			hit.add(other);
			if (Shadow.strike(this, owner, other, DAMAGE * (BendingManager.has(owner, Skill.SHARP_DARK) ? SHARP : 1.0f))) {
				Vec3 way = Vec3.directionFromRotation(0.0f, getYRot()).scale(0.2);
				double kept = 1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
				if (!Targeting.isHeld(other)) {
					push(other, new Vec3(way.x, 0.62, way.z).scale(kept));
				}
			}
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(26.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LONG, false);
	}
}
