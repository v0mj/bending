package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.Soaked;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * A tornado that goes where its owner looks. It whirls enemies up and flings them out at the top. It takes
 * up what it crosses: water makes it soak everyone, fire and lava make it burn. It grows while the key is held.
 */
public class TornadoEntity extends WindEntity implements Holder {
	private static final float HEIGHT = 5.0f;
	private static final float HEIGHT_FULL = 11.0f;
	private static final float TOP = 1.7f;
	private static final float TOP_FULL = 3.8f;
	private static final float FOOT = 0.45f;
	private static final int LASTING_TICKS = 140;
	private static final int LASTING_TICKS_FULL = 240;
	private static final double SPEED = 0.36;
	private static final double AIM_RANGE = 32.0;
	/** The owner may be this far away from it. */
	private static final double LEASH = 56.0;
	private static final double STEP_UP = 2.2;
	private static final double STEP_DOWN = 5.0;

	private static final double TURN = 0.36;
	private static final double RISE = 0.17;
	private static final int CARRY_TICKS = 70;
	private static final int CARRY_TICKS_PLAYER = 40;
	/** Clients see mobs a few ticks late, so those are carried a bit ahead. */
	private static final double LATE_TICKS = 3.0;
	/** Who was flung out is left alone for a while. */
	private static final int PAUSE_TICKS = 50;
	private static final int DAMAGE_INTERVAL_TICKS = 20;
	private static final float DAMAGE = 2.0f;
	private static final float DAMAGE_FULL = 3.0f;
	private static final float PLAYER_SHARE = 0.6f;
	private static final float BURN_SECONDS = 3.0f;
	/** How long it keeps what it has taken up. */
	private static final int KEEP_TICKS = 120;

	private static final EntityDataAccessor<Float> SIZE =
			SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> HELD =
			SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> LOAD =
			SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.INT);

	private final Map<LivingEntity, Whirl> carried = new HashMap<>();
	/** Who was flung out, and in which tick. */
	private final Map<Integer, Integer> flung = new HashMap<>();
	private Vec3 way = Vec3.ZERO;
	private int letGoTick;
	private int loadedTick;
	private float shownSize;
	private float oldSize;

	public TornadoEntity(EntityType<? extends TornadoEntity> type, Level level) {
		super(type, level);
	}

	public TornadoEntity(LivingEntity owner, Vec3 place) {
		this(ModEntities.TORNADO, owner.level());
		setOwner(owner);
		setPos(place.x, groundAt(place), place.z);
	}

	@Nullable
	public static TornadoEntity of(Player player) {
		return player.level().getEntitiesOfClass(TornadoEntity.class, player.getBoundingBox().inflate(LEASH + 4.0),
				tornado -> tornado.owner() == player && !tornado.isRemoved()).stream().findFirst().orElse(null);
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, entityData.get(SIZE)));
	}

	/** The key was let go. From now on it moves. */
	public void letGo() {
		if (isHeld()) {
			entityData.set(HELD, false);
			letGoTick = tickCount;
		}
	}

	public boolean isHeld() {
		return entityData.get(HELD);
	}

	public Load load() {
		return Load.values()[entityData.get(LOAD)];
	}

	public float size(float partialTick) {
		return Mth.lerp(partialTick, oldSize, shownSize);
	}

	public static float height(float size) {
		return Mth.lerp(size, HEIGHT, HEIGHT_FULL);
	}

	/** How wide it is at a share of its height. */
	public static float radius(float size, float share) {
		return Mth.lerp((float) Math.pow(share, 1.35), FOOT + 0.35f * size, Mth.lerp(size, TOP, TOP_FULL));
	}

	@Override
	public boolean isHolding(LivingEntity target) {
		return carried.containsKey(target);
	}

	@Override
	public void tick() {
		super.tick();
		oldSize = shownSize;
		shownSize = entityData.get(SIZE);
		if (level().isClientSide) {
			return;
		}
		if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.level() != level() || distanceTo(owner) > LEASH) {
			end();
			return;
		}
		if (isHeld() && !BendingManager.isHolding(owner, Abilities.TORNADO)) {
			letGo();
		}
		if (!isHeld()) {
			if (tickCount - letGoTick > Mth.lerpInt(shownSize, LASTING_TICKS, LASTING_TICKS_FULL)) {
				end();
				return;
			}
			move(owner);
		}
		takeUp();
		if (tickCount % 12 == 1) {
			play(ModSounds.TORNADO_BLOW, 0.8f + 0.5f * shownSize, 1.0f - 0.3f * shownSize);
		}
		catchAll(owner);
		carryAll(owner);
	}

	private void move(ServerPlayer owner) {
		Vec3 eye = owner.getEyePosition();
		Vec3 aim = level().clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, owner)).getLocation();
		Vec3 toAim = aim.subtract(position()).multiply(1.0, 0.0, 1.0);
		Vec3 wish = toAim.length() < 0.5 ? Vec3.ZERO : toAim.normalize().scale(Math.min(SPEED, toAim.length() * 0.2));
		way = way.lerp(wish, 0.14);
		Vec3 next = position().add(way);
		double ground = groundAt(next);
		if (ground > getY() + STEP_UP) {
			way = Vec3.ZERO;
			return;
		}
		// It climbs and sinks smoothly.
		setPos(next.x, Mth.lerp(0.45, getY(), ground), next.z);
	}

	/** Water and lava count as ground too. */
	private double groundAt(Vec3 at) {
		BlockHitResult hit = level().clip(new ClipContext(at.add(0.0, STEP_UP + 0.15, 0.0), at.subtract(0.0, STEP_DOWN, 0.0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
		return hit.getType() == HitResult.Type.MISS ? at.y - 0.4 : hit.getLocation().y;
	}

	/** Looks at what is under its foot. */
	private void takeUp() {
		Load found = null;
		BlockPos foot = BlockPos.containing(getX(), getY() + 0.1, getZ());
		for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-1, -1, -1), foot.offset(1, 0, 1))) {
			BlockState state = level().getBlockState(pos);
			if (state.getFluidState().is(FluidTags.LAVA) || state.getBlock() instanceof BaseFireBlock || state.is(Blocks.MAGMA_BLOCK)
					|| CampfireBlock.isLitCampfire(state)) {
				found = Load.FIRE;
			} else if (found == null && state.getFluidState().is(FluidTags.WATER)) {
				found = Load.WATER;
			}
		}
		if (found != null) {
			loadedTick = tickCount;
			if (found != load()) {
				entityData.set(LOAD, found.ordinal());
				play(found == Load.FIRE ? ModSounds.TORNADO_FIRE : ModSounds.TORNADO_WATER, 1.0f, 0.9f);
			}
		} else if (load() != Load.AIR && tickCount - loadedTick > KEEP_TICKS) {
			entityData.set(LOAD, Load.AIR.ordinal());
		}
	}

	private void catchAll(ServerPlayer owner) {
		float height = height(shownSize);
		for (Entity entity : level().getEntities(this, getBoundingBox().inflate(radius(shownSize, 1.0f) + 1.0, 0.0, radius(shownSize, 1.0f) + 1.0)
				.expandTowards(0.0, height, 0.0))) {
			Vec3 from = entity.position().subtract(position());
			float share = Mth.clamp((float) from.y / height, 0.0f, 1.0f);
			if (from.y < -1.5 || from.horizontalDistance() > radius(shownSize, share) + 0.9) {
				continue;
			}
			if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
				Vec3 around = new Vec3(-from.z, 0.0, from.x).normalize();
				push(entity, around.scale(0.4).subtract(from.multiply(0.12, 0.0, 0.12)).add(way).add(0.0, from.y < 0.6 * height ? 0.22 : 0.0, 0.0));
			} else if (entity instanceof LivingEntity target && !carried.containsKey(target) && canHurt(owner, target)
					&& !(target instanceof ArmorStand) && !target.getType().is(ConventionalEntityTypeTags.BOSSES)
					&& tickCount - flung.getOrDefault(target.getId(), -PAUSE_TICKS) >= PAUSE_TICKS && !Targeting.isHeld(target)) {
				target.stopRiding();
				carried.put(target, new Whirl(Math.atan2(from.z, from.x), Math.max(0.0, from.y)));
				play(ModSounds.TORNADO_CATCH, 0.8f, 1.1f);
			}
		}
	}

	private void carryAll(ServerPlayer owner) {
		Iterator<Map.Entry<LivingEntity, Whirl>> all = carried.entrySet().iterator();
		while (all.hasNext()) {
			Map.Entry<LivingEntity, Whirl> entry = all.next();
			LivingEntity target = entry.getKey();
			Whirl whirl = entry.getValue();
			if (!target.isAlive() || target.isRemoved() || target.level() != level()) {
				all.remove();
				continue;
			}
			whirl.ticks++;
			whirl.angle += TURN;
			whirl.height = Math.min(whirl.height + RISE, 0.86 * height(shownSize));
			target.resetFallDistance();
			if (whirl.ticks % DAMAGE_INTERVAL_TICKS == 1) {
				touch(owner, target);
			}
			if (whirl.ticks > (target instanceof Player ? CARRY_TICKS_PLAYER : CARRY_TICKS)) {
				all.remove();
				fling(target, whirl);
				continue;
			}
			double ahead = target instanceof Player ? 0.0 : LATE_TICKS;
			double reach = 0.8 * radius(shownSize, (float) whirl.height / height(shownSize));
			Vec3 place = position().add(way.scale(ahead)).add(Math.cos(whirl.angle) * reach, whirl.height, Math.sin(whirl.angle) * reach);
			Vec3 toPlace = place.subtract(target.position());
			push(target, toPlace.normalize().scale(Math.min(1.3, toPlace.length() * 0.7)));
		}
	}

	/** What it carries itself does to whoever it carries. */
	private void touch(ServerPlayer owner, LivingEntity target) {
		target.hurt(damageSources().thrown(this, owner), Mth.lerp(shownSize, DAMAGE, DAMAGE_FULL) * (target instanceof Player ? PLAYER_SHARE : 1.0f));
		if (load() == Load.WATER) {
			target.clearFire();
			Soaked.soak(target);
		} else if (load() == Load.FIRE) {
			target.igniteForSeconds(BURN_SECONDS);
		}
	}

	private void fling(LivingEntity target, Whirl whirl) {
		flung.put(target.getId(), tickCount);
		blowAway(target, new Vec3(-Math.sin(whirl.angle), 0.0, Math.cos(whirl.angle)).scale(0.85 + 0.4 * shownSize).add(way).add(0.0, 0.4, 0.0));
		play(ModSounds.TORNADO_FLING, 0.9f, 1.0f);
	}

	/** It falls apart and flings out everyone it carries. The cooldown starts now. */
	public void end() {
		Map.copyOf(carried).forEach(this::fling);
		carried.clear();
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.TORNADO);
		}
		play(ModSounds.TORNADO_END, 1.0f, 0.7f);
		discard();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(HELD, true);
		builder.define(LOAD, Load.AIR.ordinal());
	}

	/** What it has taken up from the ground. */
	public enum Load {
		AIR, WATER, FIRE
	}

	private static final class Whirl {
		private double angle;
		private double height;
		private int ticks;

		private Whirl(double angle, double height) {
			this.angle = angle;
			this.height = height;
		}
	}
}
