package com.elementalmod.entity;

import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Lightning;
import com.elementalmod.bending.Skill;
import com.elementalmod.bending.Soaked;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One bolt that has already struck. It only shows which way it went for a moment, and is what hurts whoever it went
 * through. All moves of lightning use it.
 */
public class BoltEntity extends FireEntity implements BentLightning {
	/** How long it is seen. */
	public static final int GLOW_TICKS = 11;
	/** Below this size it is only a crackle, without a flash or sparks all around. */
	public static final float CRACKLE = 0.12f;
	private static final double LEAP = 6.5;
	private static final double LEAP_WET = 11.0;
	/** What Long Arc adds. */
	private static final double LONG_ARC = 3.0;
	/** How close somebody has to be to a place that was struck, for the bolt to go on to them. */
	private static final double GROUND_LEAP = 3.5;
	/** What is left of the damage after each leap. */
	private static final float LEAP_SHARE = 0.8f;
	private static final double VIEW_RANGE = 48.0;

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(BoltEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> FROM_HAND = SynchedEntityData.defineId(BoltEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<CompoundTag> PATH = SynchedEntityData.defineId(BoltEntity.class, EntityDataSerializers.COMPOUND_TAG);

	private boolean overload;

	public BoltEntity(EntityType<? extends BoltEntity> type, Level level) {
		super(type, level);
	}

	/**
	 * @param path     all places it goes through, in their order
	 * @param size     from 0 for a crackle to 1
	 * @param fromHand whether it starts at the fingers of its owner, before the first place
	 */
	public BoltEntity(LivingEntity owner, List<Vec3> path, float size, boolean fromHand) {
		super(ModEntities.BOLT, owner);
		setPos(path.getFirst());
		entityData.set(SIZE, size);
		entityData.set(FROM_HAND, fromHand);
		setPath(path);
	}

	/**
	 * A bolt from the fingers of a player that leaps on from enemy to enemy.
	 *
	 * @param target whom it hits first, or null if it goes into the ground
	 * @param place  where it goes if there is no target. Whoever is close to that is hit too
	 */
	public static void chain(ServerPlayer owner, @Nullable LivingEntity target, Vec3 place, float size, float damage, int leaps) {
		List<Vec3> path = new ArrayList<>();
		Set<LivingEntity> struck = new HashSet<>();
		path.add(target == null ? place : target.getBoundingBox().getCenter());
		BoltEntity bolt = new BoltEntity(owner, path, size, true);
		LivingEntity next = target;
		if (next == null) {
			next = bolt.next(owner, place, GROUND_LEAP, struck);
			if (next != null) {
				path.add(next.getBoundingBox().getCenter());
			}
		}
		double reach = BendingManager.has(owner, Skill.LONG_ARC) ? LONG_ARC : 0.0;
		int most = leaps + (BendingManager.has(owner, Skill.CONDUCTOR) ? 1 : 0);
		for (int leap = 0; next != null; leap++) {
			struck.add(next);
			Vec3 from = next.getBoundingBox().getCenter();
			boolean wet = Soaked.isWet(next);
			Lightning.strike(bolt, owner, next, damage);
			damage *= LEAP_SHARE;
			next = leap < most ? bolt.next(owner, from, (wet ? LEAP_WET : LEAP) + reach, struck) : null;
			if (next != null) {
				path.add(next.getBoundingBox().getCenter());
			}
		}
		bolt.setPath(path);
		owner.level().addFreshEntity(bolt);
		Vec3 first = path.getFirst();
		owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.LIGHTNING_STRIKE, SoundSource.PLAYERS, 1.0f + 0.7f * size, 1.6f - 0.45f * size);
		owner.level().playSound(null, first.x, first.y, first.z, ModSounds.LIGHTNING_HIT, SoundSource.PLAYERS, 0.8f + 0.7f * size, 1.3f - 0.3f * size);
	}

	@Nullable
	private LivingEntity next(ServerPlayer owner, Vec3 from, double range, Set<LivingEntity> struck) {
		return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(from, 2.0 * range, 2.0 * range, 2.0 * range), other -> !struck.contains(other) && canHurt(owner, other)
				&& other.getBoundingBox().getCenter().distanceTo(from) < range && isOpen(from, other)).stream()
				.min(Comparator.comparingDouble(other -> other.getBoundingBox().getCenter().distanceToSqr(from))).orElse(null);
	}

	private boolean isOpen(Vec3 from, LivingEntity other) {
		return level().clip(new ClipContext(from.add(0.0, 0.2, 0.0), other.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
	}

	public float size() {
		return entityData.get(SIZE);
	}

	public boolean isFromHand() {
		return entityData.get(FROM_HAND);
	}

	/** Whether Overload made it. Then nobody it kills passes it on. */
	public boolean isOverload() {
		return overload;
	}

	public void setOverload() {
		overload = true;
	}

	public List<Vec3> path() {
		ListTag places = entityData.get(PATH).getList("Path", Tag.TAG_DOUBLE);
		List<Vec3> path = new ArrayList<>();
		for (int i = 0; i + 2 < places.size(); i += 3) {
			path.add(new Vec3(places.getDouble(i), places.getDouble(i + 1), places.getDouble(i + 2)));
		}
		return path;
	}

	private void setPath(List<Vec3> path) {
		ListTag places = new ListTag();
		for (Vec3 one : path) {
			places.add(DoubleTag.valueOf(one.x));
			places.add(DoubleTag.valueOf(one.y));
			places.add(DoubleTag.valueOf(one.z));
		}
		CompoundTag tag = new CompoundTag();
		tag.put("Path", places);
		entityData.set(PATH, tag);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && tickCount > GLOW_TICKS) {
			discard();
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(VIEW_RANGE);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(FROM_HAND, false);
		builder.define(PATH, new CompoundTag());
	}
}
