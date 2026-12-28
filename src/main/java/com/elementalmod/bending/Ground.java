package com.elementalmod.bending;

import com.elementalmod.entity.BentEarth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Earth has no meter. It takes whatever the bender stands on, so it needs ground below. What a move is made
 * of decides how it hits: rock hits harder, and soft ground clings to the feet. Nothing is dug up for it.
 */
public final class Ground {
	/** How far below the feet the ground may be, in blocks. */
	public static final int REACH = 5;
	private static final float HARD_SHARE = 1.2f;
	private static final int CLING_TICKS = 50;
	private static final int ROOTED_INTERVAL_TICKS = 60;

	/** Which block shows inside of ground that has a skin, or once rock is broken. */
	private static final Map<Block, Block> INSIDE = Map.ofEntries(
			Map.entry(Blocks.GRASS_BLOCK, Blocks.DIRT), Map.entry(Blocks.PODZOL, Blocks.DIRT), Map.entry(Blocks.MYCELIUM, Blocks.DIRT),
			Map.entry(Blocks.STONE, Blocks.COBBLESTONE), Map.entry(Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE),
			Map.entry(Blocks.SAND, Blocks.SANDSTONE), Map.entry(Blocks.RED_SAND, Blocks.RED_SANDSTONE),
			Map.entry(Blocks.CRIMSON_NYLIUM, Blocks.NETHERRACK), Map.entry(Blocks.WARPED_NYLIUM, Blocks.NETHERRACK),
			Map.entry(Blocks.MUD, Blocks.PACKED_MUD), Map.entry(Blocks.GRAVEL, Blocks.COBBLESTONE));

	/** Where players with Rooted stood when it was last looked at. */
	private static final Map<UUID, Vec3> STOOD = new HashMap<>();

	private Ground() {
	}

	/** The ground a bender can use at a place, or null if there is none within reach. Wood, wool and the like are passed over. */
	@Nullable
	public static BlockState under(Level level, Vec3 place) {
		BlockPos.MutableBlockPos pos = BlockPos.containing(place.x, place.y + 0.2, place.z).mutable();
		for (int step = 0; step <= REACH; step++) {
			BlockState state = level.getBlockState(pos);
			if (isEarth(level, pos, state)) {
				return bent(state);
			}
			pos.move(0, -1, 0);
		}
		return null;
	}

	@Nullable
	public static BlockState under(Entity entity) {
		return under(entity.level(), entity.position());
	}

	private static boolean isEarth(Level level, BlockPos pos, BlockState state) {
		return (state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.is(BlockTags.MINEABLE_WITH_PICKAXE)) && !state.hasBlockEntity()
				&& state.getRenderShape() == RenderShape.MODEL
				&& (state.isCollisionShapeFullBlock(level, pos) || state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.MUD) || state.is(Blocks.SOUL_SAND));
	}

	private static BlockState bent(BlockState state) {
		return state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH) ? Blocks.DIRT.defaultBlockState() : state.getBlock().defaultBlockState();
	}

	/** What is below the surface. */
	public static BlockState inside(BlockState ground) {
		Block block = INSIDE.get(ground.getBlock());
		return block == null ? ground : block.defaultBlockState();
	}

	public static boolean isHard(BlockState ground) {
		return ground.is(BlockTags.MINEABLE_WITH_PICKAXE);
	}

	/** The surface below or a bit above a place. If there is none, it is the place itself. */
	public static Vec3 surface(Entity asking, Vec3 place, double above, double below) {
		HitResult hit = asking.level().clip(new ClipContext(place.add(0.0, above, 0.0), place.subtract(0.0, below, 0.0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, asking));
		return hit.getType() == HitResult.Type.MISS ? place : hit.getLocation();
	}

	/** The place on the ground where somebody looks, at most so far away. */
	public static Vec3 lookedAt(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(range));
		BlockHitResult view = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		// A bit back from walls, and from there straight down.
		Vec3 place = view.getType() == HitResult.Type.MISS ? end : view.getLocation().subtract(player.getLookAngle().scale(0.3));
		return surface(player, place, 0.3, range + 8.0);
	}

	/** One blow with earth. Returns whether it hurt. */
	public static boolean strike(Entity earth, LivingEntity bender, LivingEntity target, float damage, float playerShare) {
		boolean hard = isHard(((BentEarth) earth).ground());
		if (!target.hurt(earth.damageSources().thrown(earth, bender), damage * (hard ? HARD_SHARE : 1.0f) * (target instanceof Player ? playerShare : 1.0f))) {
			return false;
		}
		if (!hard) {
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CLING_TICKS, 1), bender);
		}
		return true;
	}

	/** Bits of the ground that fly up, in the way the game shows a broken block. */
	public static void spray(ServerLevel level, BlockState ground, Vec3 place, int count, double wide, double high, double speed) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), place.x, place.y + 0.15 + high * 0.6, place.z, count, wide, high * 0.25, wide, speed);
		level.sendParticles(new DustParticleOptions(Vec3.fromRGB24(dustColor(level, ground)).toVector3f(), 1.8f), place.x, place.y + 0.2, place.z, Mth.ceil(count * 0.2), wide, 0.12, wide, 0.03);
	}

	/** What dust of this ground looks like: paler than the ground itself. */
	public static int dustColor(BlockGetter level, BlockState ground) {
		int color = inside(ground).getMapColor(level, BlockPos.ZERO).col;
		return FastColor.ARGB32.lerp(0.4f, FastColor.ARGB32.opaque(color), 0xFFE9DFCF) & 0xFFFFFF;
	}

	/** Rooted: whoever stands still on earth heals. */
	static void tick(MinecraftServer server) {
		if (server.getTickCount() % ROOTED_INTERVAL_TICKS != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!BendingManager.has(player, Skill.ROOTED)) {
				continue;
			}
			Vec3 before = STOOD.put(player.getUUID(), player.position());
			if (player.isAlive() && player.onGround() && player.position().equals(before) && under(player) != null) {
				player.heal(1.0f);
			}
		}
	}

	static void forget(UUID player) {
		STOOD.remove(player);
	}

	static void reset() {
		STOOD.clear();
	}
}
