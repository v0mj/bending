package com.elementalmod.entity;

import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Skill;
import com.elementalmod.registry.ModEntities;
import com.elementalmod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * Paper Punch: a sheet of paper that hangs ahead of its owner while they draw on it, and then the drawing, which flies ahead after
 * they punched it, grows, carries everybody along and is printed on whatever it hits.
 *
 * <p>The drawing is a row of marks of two bytes each: to the right and up, from -127 to 127 on the half of the paper. A mark of
 * LIFTED means that the brush left the paper there. Server and clients each work out from the ticks how far it flew.
 */
public class PaperPunchEntity extends InkEntity {
	public static final byte LIFTED = -128;
	public static final int MOST_MARKS = 320;
	/** With fewer marks than that it was no drawing, and a symbol is painted instead. */
	private static final int FEWEST_MARKS = 6;
	/** So long such a symbol takes. */
	public static final int SYMBOL_TICKS = 5;
	/** From the start of the punch until the fist goes through. */
	public static final int PUNCH_TICKS = 3;
	private static final int SYNC_TICKS = 3;

	public static final double SPEED = 1.7;
	private static final double RANGE = 18.0;
	/** Half of the width of the drawing when it is fully grown. */
	private static final float RADIUS = 1.4f;
	private static final float RADIUS_FULL = 2.7f;
	private static final double GROWN_AFTER = 5.0;
	private static final float DAMAGE = 5.0f;
	private static final float DAMAGE_FULL = 14.0f;
	/** For whoever is slammed into a wall by it, and whoever stands where it lands. */
	private static final float SLAM_SHARE = 0.3f;
	private static final float LANDING_SHARE = 0.6f;
	/** What Broad Brush adds. */
	private static final float BROAD_RADIUS = 0.6f;
	private static final float BROAD_SHARE = 1.25f;
	/** Double Stroke: when the second one leaves, and what is left of the damage. */
	public static final int SECOND_TICK = 7;
	private static final float SECOND_SHARE = 0.6f;
	/** How long the print stays, and how long the ink hangs in the air where there is nothing to print on. */
	public static final int PRINT_TICKS = 90;
	public static final int FALL_TICKS = 10;

	/** Symbols for a tap. Each stroke is a row of right, up, right, up and so on. */
	private static final double[][][] SYMBOLS = {
			// Power.
			{{-0.72, 0.36, 0.0, 0.42, 0.62, 0.42, 0.58, -0.1, 0.44, -0.72, 0.12, -0.5}, {-0.06, 0.88, -0.1, 0.3, -0.28, -0.3, -0.76, -0.82}},
			// Large.
			{{-0.8, 0.22, 0.0, 0.28, 0.8, 0.3}, {0.0, 0.88, -0.04, 0.25, -0.3, -0.35, -0.8, -0.82}, {0.04, 0.2, 0.3, -0.35, 0.84, -0.84}},
			// A star in one go.
			{{-0.52, -0.78, 0.0, 0.86, 0.52, -0.78, -0.84, 0.26, 0.84, 0.26, -0.52, -0.78}}};

	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<CompoundTag> DRAWING = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.COMPOUND_TAG);
	/** The fist is on its way. */
	private static final EntityDataAccessor<Boolean> PUNCHING = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Vector3f> START = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.VECTOR3);
	/** Zero until it flies. */
	private static final EntityDataAccessor<Vector3f> WAY = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.FLOAT);
	/** Which way the wall at its end faces, or zero when it ends in the air. */
	private static final EntityDataAccessor<Vector3f> SURFACE = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Float> FULL_RADIUS = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> DOUBLED = SynchedEntityData.defineId(PaperPunchEntity.class, EntityDataSerializers.BOOLEAN);

	private final ByteArrayOutputStream marks = new ByteArrayOutputStream();
	private boolean hasNewMarks;
	private boolean isSymbol;
	private int punchAt = -1;
	private int punchedTicks;
	private int flownTicks;
	private final Set<Integer> struck = new HashSet<>();
	private final Set<Integer> struckAgain = new HashSet<>();

	public PaperPunchEntity(EntityType<? extends PaperPunchEntity> type, Level level) {
		super(type, level);
	}

	public PaperPunchEntity(LivingEntity owner) {
		super(ModEntities.PAPER_PUNCH, owner, owner.position());
	}

	/** The paper a player has ahead of them, or null. */
	@Nullable
	public static PaperPunchEntity of(Player player) {
		return player.level().getEntitiesOfClass(PaperPunchEntity.class, player.getBoundingBox().inflate(8.0),
				paper -> paper.owner() == player && !paper.isRemoved() && !paper.isFlying()).stream().findFirst().orElse(null);
	}

	/** How long it was held, 0 to 1. */
	public float size() {
		return entityData.get(SIZE);
	}

	public byte[] marks() {
		return entityData.get(DRAWING).getByteArray("marks");
	}

	/** Whether the brush is gone and the fist comes. */
	public boolean isPunching() {
		return entityData.get(PUNCHING);
	}

	public int punchedTicks() {
		return punchedTicks;
	}

	public boolean isFlying() {
		return entityData.get(WAY).lengthSquared() > 0.0f;
	}

	/** Ticks since the fist went through. Each side counts for itself. */
	public int flownTicks() {
		return flownTicks;
	}

	public boolean isDoubled() {
		return entityData.get(DOUBLED);
	}

	public Vec3 start() {
		return new Vec3(entityData.get(START));
	}

	public Vec3 way() {
		return new Vec3(entityData.get(WAY));
	}

	public float length() {
		return entityData.get(LENGTH);
	}

	public Vec3 surface() {
		return new Vec3(entityData.get(SURFACE));
	}

	public Vec3 end() {
		return start().add(way().scale(length()));
	}

	/** How far it is after so many ticks. */
	public double front(double ticks) {
		return Mth.clamp(ticks * SPEED, 0.0, length());
	}

	/** When it arrives, in ticks. */
	public double landsAfter() {
		return length() / SPEED;
	}

	/** Half of its width after so many blocks. It pops out a little too large. */
	public double radius(double far) {
		double share = Math.min(1.0, far / GROWN_AFTER);
		return Mth.lerp(1.0 - (1.0 - share) * (1.0 - share), 0.9, entityData.get(FULL_RADIUS)) * (1.0 + 0.18 * Math.sin(share * Math.PI));
	}

	public void grow(float size) {
		entityData.set(SIZE, Math.max(size, size()));
	}

	/** Adds what the owner drew. */
	public void paint(byte[] more) {
		if (isSymbol || isFlying() || more.length == 0 || more.length % 2 != 0 || marks.size() + more.length > 2 * MOST_MARKS) {
			return;
		}
		marks.writeBytes(more);
		hasNewMarks = true;
	}

	public void letGo() {
		if (punchAt >= 0) {
			return;
		}
		punchAt = tickCount;
		if (marks.size() < 2 * FEWEST_MARKS) {
			isSymbol = true;
			punchAt += SYMBOL_TICKS;
			marks.reset();
			marks.writeBytes(symbol(SYMBOLS[random.nextInt(SYMBOLS.length)]));
			showMarks();
		}
	}

	private void showMarks() {
		CompoundTag drawing = new CompoundTag();
		drawing.putByteArray("marks", marks.toByteArray());
		entityData.set(DRAWING, drawing);
		hasNewMarks = false;
	}

	private static byte[] symbol(double[][] strokes) {
		ByteArrayOutputStream all = new ByteArrayOutputStream();
		for (double[] stroke : strokes) {
			if (all.size() > 0) {
				all.write(LIFTED);
				all.write(LIFTED);
			}
			for (int i = 0; i + 3 < stroke.length; i += 2) {
				for (int step = 0; step < 5; step++) {
					all.write((int) (127 * Mth.lerp(step / 5.0, stroke[i], stroke[i + 2])));
					all.write((int) (127 * Mth.lerp(step / 5.0, stroke[i + 1], stroke[i + 3])));
				}
			}
			all.write((int) (127 * stroke[stroke.length - 2]));
			all.write((int) (127 * stroke[stroke.length - 1]));
		}
		return all.toByteArray();
	}

	@Override
	public void tick() {
		super.tick();
		LivingEntity owner = owner();
		if (isFlying()) {
			flownTicks++;
			setPos(start());
		} else {
			if (isPunching()) {
				punchedTicks++;
			}
			if (owner != null) {
				setPos(owner.position());
			}
		}
		if (level().isClientSide) {
			return;
		}
		if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
			if (!isFlying() || flownTicks > landsAfter() + PRINT_TICKS) {
				discard();
			}
			return;
		}
		if (!isFlying()) {
			prepare(player);
			return;
		}
		fly(player, flownTicks, struck, 1.0f);
		if (isDoubled()) {
			if (flownTicks == SECOND_TICK) {
				playAt(start(), ModSounds.PAPER_PUNCH, 0.9f, 1.2f);
			}
			fly(player, flownTicks - SECOND_TICK, struckAgain, SECOND_SHARE);
		}
		if (flownTicks > landsAfter() && flownTicks % 5 == 0 && surface().lengthSqr() > 0.0 && level().getBlockState(BlockPos.containing(end().subtract(surface().scale(0.3)))).isAir()) {
			// The wall with the print on it is gone.
			discard();
		}
		if (flownTicks > landsAfter() + (isDoubled() ? SECOND_TICK : 0) + (surface().lengthSqr() > 0.0 ? PRINT_TICKS : FALL_TICKS)) {
			discard();
		}
	}

	private void prepare(ServerPlayer owner) {
		if (tickCount == 2) {
			play(ModSounds.SCREEN_OPEN, 0.8f, 1.15f);
		}
		if (punchAt < 0 && tickCount > 1 && !BendingManager.isHolding(owner, Abilities.PAPER_PUNCH)) {
			letGo();
		}
		if (hasNewMarks && (tickCount % SYNC_TICKS == 0 || punchAt >= 0)) {
			showMarks();
			if (tickCount % (2 * SYNC_TICKS) == 0) {
				play(ModSounds.PAPER_DRAW, 0.6f, 1.1f);
			}
		}
		if (punchAt >= 0 && tickCount >= punchAt && !isPunching()) {
			entityData.set(PUNCHING, true);
			punchAt = tickCount;
			BendingMotion.PAPER_PUNCH.play(owner);
		} else if (isPunching() && tickCount >= punchAt + PUNCH_TICKS) {
			launch(owner);
		}
	}

	private void launch(ServerPlayer owner) {
		boolean broad = BendingManager.has(owner, Skill.BROAD_BRUSH);
		Vec3 eye = owner.getEyePosition();
		Vec3 look = owner.getLookAngle();
		BlockHitResult hit = level().clip(new ClipContext(eye, eye.add(look.scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		boolean lands = hit.getType() == HitResult.Type.BLOCK;
		double far = hit.getLocation().distanceTo(eye);
		double from = Math.min(0.9, far * 0.5);
		entityData.set(START, eye.add(look.scale(from)).toVector3f());
		entityData.set(LENGTH, (float) Math.max(0.1, far - from));
		entityData.set(SURFACE, lands ? Vec3.atLowerCornerOf(hit.getDirection().getNormal()).toVector3f() : new Vector3f());
		entityData.set(FULL_RADIUS, Mth.lerp(size(), RADIUS, RADIUS_FULL) + (broad ? BROAD_RADIUS : 0.0f));
		entityData.set(DOUBLED, BendingManager.has(owner, Skill.DOUBLE_STROKE) && size() >= 1.0f);
		entityData.set(WAY, look.toVector3f());
		playAt(eye, ModSounds.PAPER_PUNCH, 1.2f, 1.1f - 0.3f * size());
		playAt(eye, ModSounds.PAPER_RIP, 0.9f, 1.0f);
	}

	private float damage(LivingEntity owner) {
		return Mth.lerp(size(), DAMAGE, DAMAGE_FULL) * (BendingManager.has(owner, Skill.BROAD_BRUSH) ? BROAD_SHARE : 1.0f);
	}

	/** One tick of the flight. Hits everybody the drawing passed in it, and takes them along. */
	private void fly(ServerPlayer owner, int ticks, Set<Integer> met, float share) {
		if (ticks < 1 || ticks - 1 >= landsAfter()) {
			return;
		}
		double before = front(ticks - 1);
		double now = front(ticks);
		Vec3 way = way();
		double radius = radius(now);
		AABB around = new AABB(start().add(way.scale(before)), start().add(way.scale(now))).inflate(radius + 1.5);
		for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, around, other -> canHurt(owner, other) && !met.contains(other.getId()))) {
			Vec3 to = other.getBoundingBox().getCenter().subtract(start());
			double far = to.dot(way);
			if (far < before - 0.9 || far > now + 0.6 || to.subtract(way.scale(far)).length() > radius + other.getBbWidth() * 0.5 || !other.hasLineOfSight(owner)) {
				continue;
			}
			met.add(other.getId());
			Ink.strike(this, owner, other, damage(owner) * share);
			playAt(other.position(), ModSounds.BRUSH_HIT, 1.1f, 0.8f);
		}
		boolean lands = ticks >= landsAfter();
		for (int id : met) {
			if (level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
				if (lands) {
					land(owner, target, share);
				} else {
					carry(target, way.scale(Math.min(SPEED * 0.95, Math.max(0.3, now + 0.8 - target.getBoundingBox().getCenter().subtract(start()).dot(way)))).add(0.0, 0.08, 0.0));
				}
			}
		}
		if (lands) {
			Vec3 end = end();
			for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(end, 0.0, 0.0, 0.0).inflate(radius), other -> canHurt(owner, other) && !met.contains(other.getId())
					&& other.getBoundingBox().getCenter().distanceTo(end) < radius + other.getBbWidth() * 0.5 && other.hasLineOfSight(owner))) {
				met.add(other.getId());
				Ink.strike(this, owner, other, damage(owner) * share * LANDING_SHARE);
				Ink.push(other, end, 0.5, 0.3);
			}
			if (surface().lengthSqr() > 0.0) {
				playAt(end, ModSounds.PRINT_SLAM, 0.8f + 0.5f * size(), 1.15f - 0.35f * size());
			}
			Ink.spray((ServerLevel) level(), end, 30, radius * 0.5, 0.15);
		}
	}

	/** Against a wall it is slammed, and in the air it is thrown on. */
	private void land(ServerPlayer owner, LivingEntity target, float share) {
		if (surface().lengthSqr() > 0.0) {
			if (target.getBoundingBox().getCenter().distanceTo(end()) < 3.5) {
				Ink.strike(this, owner, target, damage(owner) * share * SLAM_SHARE);
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false), owner);
				carry(target, surface().scale(0.22).add(0.0, 0.2, 0.0));
			}
		} else {
			carry(target, way().scale(0.9).add(0.0, 0.3, 0.0));
		}
	}

	private static void carry(LivingEntity target, Vec3 velocity) {
		double share = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (share > 0.0 && !Targeting.isHeld(target)) {
			push(target, velocity.scale(share));
		}
	}

	private void playAt(Vec3 place, SoundEvent sound, float volume, float pitch) {
		level().playSound(null, place.x, place.y, place.z, sound, SoundSource.PLAYERS, volume, pitch + 0.08f * (random.nextFloat() - 0.5f));
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(28.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SIZE, 0.0f);
		builder.define(DRAWING, new CompoundTag());
		builder.define(PUNCHING, false);
		builder.define(START, new Vector3f());
		builder.define(WAY, new Vector3f());
		builder.define(LENGTH, 0.0f);
		builder.define(SURFACE, new Vector3f());
		builder.define(FULL_RADIUS, RADIUS);
		builder.define(DOUBLED, false);
	}
}
