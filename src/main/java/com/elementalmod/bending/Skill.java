package com.elementalmod.bending;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;

/**
 * The skill tree. It makes bending more efficient and never locks a move. What each skill does is in
 * BendingData, except for RETURNING_TIDE, which is in BendingManager.
 */
public enum Skill {
	WATER_SENSE(Branch.SPRING, 0, 1, null),

	LIGHT_TOUCH(Branch.FLOW, 1, 1, WATER_SENSE),
	GLIDE(Branch.FLOW, 2, 2, LIGHT_TOUCH),
	LONG_EMBRACE(Branch.FLOW, 3, 2, GLIDE),
	ONE_WITH_WATER(Branch.FLOW, 4, 3, LONG_EMBRACE),

	DEEP_BREATH(Branch.SPRING, 1, 1, WATER_SENSE),
	MORNING_DEW(Branch.SPRING, 2, 2, DEEP_BREATH),
	WELLSPRING(Branch.SPRING, 3, 2, MORNING_DEW),
	BOTTOMLESS(Branch.SPRING, 4, 3, WELLSPRING),

	QUICK_HANDS(Branch.RHYTHM, 1, 1, WATER_SENSE),
	SWIFT_CURRENT(Branch.RHYTHM, 2, 2, QUICK_HANDS),
	RETURNING_TIDE(Branch.RHYTHM, 3, 2, SWIFT_CURRENT),
	PERFECT_RHYTHM(Branch.RHYTHM, 4, 3, RETURNING_TIDE);

	/** The highest tier, at the end of each branch. */
	public static final int LAST_TIER = 4;
	/** Points needed to learn everything. */
	public static final int TOTAL_COST = Arrays.stream(values()).mapToInt(Skill::cost).sum();
	public static final StreamCodec<ByteBuf, Skill> STREAM_CODEC =
			ByteBufCodecs.VAR_INT.map(index -> values()[index], Skill::ordinal);

	private final Branch branch;
	private final int tier;
	private final int cost;
	@Nullable
	private final Skill parent;

	Skill(Branch branch, int tier, int cost, @Nullable Skill parent) {
		this.branch = branch;
		this.tier = tier;
		this.cost = cost;
		this.parent = parent;
	}

	/** Name in save files, translation keys and textures. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Branch branch() {
		return branch;
	}

	/** Steps from the root, which is tier 0. */
	public int tier() {
		return tier;
	}

	/** Skill points. One level gives one point. */
	public int cost() {
		return cost;
	}

	/** The skill that has to be learned first. */
	@Nullable
	public Skill parent() {
		return parent;
	}

	/** Less water per move, more water, and less waiting. */
	public enum Branch {
		FLOW, SPRING, RHYTHM;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
