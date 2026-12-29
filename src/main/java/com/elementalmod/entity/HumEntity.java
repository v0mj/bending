package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Resonance;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Hum. A tone so deep that the air around the player trembles. Whatever is shot at them shatters in it, and whoever hits
 * them up close staggers back, with only half of the blow left. Not even the scream of a warden gets in.
 */
public class HumEntity extends SoundEntity {
	public static final double RADIUS = 2.6;
	/** Of the middle above the feet. */
	public static final double MIDDLE = 0.95;
	public static final int FADE_TICKS = 8;
	private static final int LIFE_TICKS = 100;
	/** What Long Hum adds. */
	private static final int LONG_HUM_TICKS = 60;
	private static final double SEARCH = 8.0;
	private static final float BLOW_SHARE = 0.5f;
	private static final float SHOCK_DAMAGE = 2.0f;
	private static final int STAGGER_TICKS = 30;
	/** Fading Note, which ends it. */
	private static final double LAST_RADIUS = 5.5;
	private static final float LAST_DAMAGE = 6.0f;

	/** How often something hit it, for the eyes of the clients. */
	private static final EntityDataAccessor<Integer> HITS = SynchedEntityData.defineId(HumEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> ENDING = SynchedEntityData.defineId(HumEntity.class, EntityDataSerializers.BOOLEAN);
	/** Whether it ends with a blow. */
	private static final EntityDataAccessor<Boolean> LOUD_END = SynchedEntityData.defineId(HumEntity.class, EntityDataSerializers.BOOLEAN);

	private int endTicks;

	public HumEntity(EntityType<? extends HumEntity> type, Level level) {
		super(type, level);
	}

	public HumEntity(LivingEntity owner) {
		super(ModEntities.HUM, owner);
	}

	/** The one that still protects a player, or null. */
	@Nullable
	public static HumEntity of(Player player) {
		return player.level().getEntitiesOfClass(HumEntity.class, player.getBoundingBox().inflate(6.0),
				hum -> hum.owner() == player && !hum.isRemoved() && !hum.isEnding()).stream().findFirst().orElse(null);
	}

	public int hits() {
		return entityData.get(HITS);
	}

	public boolean isEnding() {
		return entityData.get(ENDING);
	}

	public boolean endsLoud() {
		return entityData.get(LOUD_END);
	}

	/** Ticks since it began to end. Each side counts for itself. */
	public int endTicks() {
		return endTicks;
	}

	/** The scream of a warden is only sound. */
	public static boolean drownsOut(ServerPlayer player, DamageSource source) {
		HumEntity hum = source.is(DamageTypes.SONIC_BOOM) ? of(player) : null;
		if (hum != null) {
			hum.tremble();
		}
		return hum != null;
	}

	/** Somebody was hurt. If it was up close and they hum, the one who hit them feels it. */
	public static void onBlow(LivingEntity hurt, DamageSource source, float taken) {
		if (!(hurt instanceof ServerPlayer player) || !(source.getDirectEntity() instanceof LivingEntity attacker) || attacker == player) {
			return;
		}
		HumEntity hum = of(player);
		if (hum == null) {
			return;
		}
		if (player.isAlive()) {
			player.heal(taken * BLOW_SHARE);
		}
		hum.tremble();
		Resonance.strike(hum, player, attacker, SHOCK_DAMAGE);
		Resonance.push(attacker, player.position(), 1.0, 0.32);
		attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STAGGER_TICKS, 3, false, false), player);
	}

	private void tremble() {
		entityData.set(HITS, hits() + 1);
		play(ModSounds.HUM_HIT, 1.0f, 1.0f);
	}

	/** The tone dies away. The cooldown starts now. */
	public void end() {
		if (isEnding()) {
			return;
		}
		entityData.set(ENDING, true);
		if (owner() instanceof ServerPlayer owner) {
			BendingManager.startCooldown(owner, Abilities.HUM);
			if (owner.isAlive() && BendingManager.has(owner, Skill.FADING_NOTE)) {
				burst(owner);
			} else {
				play(ModSounds.HUM_END, 0.7f, 1.0f);
			}
		}
	}

	private void burst(ServerPlayer owner) {
		entityData.set(LOUD_END, true);
		BendingMotion.HUM_END.play(owner);
		play(ModSounds.HUM_BURST, 1.2f, 1.0f);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(LAST_RADIUS),
				other -> canHurt(owner, other) && other.distanceTo(owner) < LAST_RADIUS && owner.hasLineOfSight(other))) {
			if (Resonance.strike(this, owner, other, LAST_DAMAGE)) {
				Resonance.push(other, owner.position(), 1.2, 0.4);
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (owner != null) {
			setPos(owner.position());
		}
		if (isEnding()) {
			endTicks++;
		}
		if (level().isClientSide) {
			return;
		}
		if (owner == null || endTicks > FADE_TICKS) {
			discard();
			return;
		}
		if (isEnding()) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
				|| tickCount > LIFE_TICKS + (BendingManager.has(player, Skill.LONG_HUM) ? LONG_HUM_TICKS : 0)) {
			end();
			return;
		}
		shatterShots(player);
		if (tickCount % 16 == 1) {
			play(ModSounds.HUM, 0.9f, 1.0f);
		}
	}

	private void shatterShots(ServerPlayer owner) {
		for (Projectile shot : level().getEntitiesOfClass(Projectile.class, owner.getBoundingBox().inflate(SEARCH), shot -> isForeign(owner, shot))) {
			Vec3 place = entry(shot);
			if (place == null) {
				continue;
			}
			tremble();
			ServerLevel level = (ServerLevel) level();
			level.playSound(null, place.x, place.y, place.z, ModSounds.HUM_SHATTER, SoundSource.PLAYERS, 0.8f, 1.1f + 0.3f * random.nextFloat());
			if (shot instanceof ThrownTrident) {
				// Nobody should lose one of those. It drops to the ground instead.
				shot.setPos(place);
				shot.setDeltaMovement(shot.getDeltaMovement().scale(-0.05));
				shot.hasImpulse = true;
				continue;
			}
			ItemStack bits = new ItemStack(shot instanceof AbstractArrow ? Items.ARROW : Items.AMETHYST_SHARD);
			level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, bits), place.x, place.y, place.z, 10, 0.1, 0.1, 0.1, 0.12);
			shot.discard();
		}
	}

	private static boolean isForeign(ServerPlayer owner, Projectile shot) {
		Entity shooter = shot.getOwner();
		return !shot.isRemoved() && !shot.isPassenger() && shooter != owner && !(shooter != null && owner.isAlliedTo(shooter))
				&& !(shot instanceof FishingHook) && !(shot instanceof AbstractArrow arrow && arrow.isNoPhysics())
				// Arrows that stick in the ground.
				&& !(shot.tickCount > 1 && shot.position().distanceToSqr(shot.xo, shot.yo, shot.zo) < 1.0e-6);
	}

	/** Where a shot gets into the trembling air in the coming tick, or null. */
	@Nullable
	private Vec3 entry(Projectile shot) {
		Vec3 way = shot.getDeltaMovement();
		Vec3 middle = position().add(0.0, MIDDLE, 0.0);
		if (way.dot(middle.subtract(shot.position())) <= 0.0) {
			return null;
		}
		int steps = Math.max(1, Mth.ceil(way.length() * 3.0));
		for (int step = 0; step <= steps; step++) {
			Vec3 place = shot.position().add(way.scale(step / (double) steps));
			if (place.distanceTo(middle) < RADIUS) {
				return place;
			}
		}
		return null;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(HITS, 0);
		builder.define(ENDING, false);
		builder.define(LOUD_END, false);
	}
}
