package com.elementalmod.client.bending;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where the parts of the player model are, in its own space: pixels, x to the player's left, y down from the
 * neck, z to the back. Every part also knows how much it replaces what the game does with it.
 */
final class PlayerPose {
	static final int BODY = 0;
	static final int HEAD = 1;
	static final int RIGHT_ARM = 2;
	static final int LEFT_ARM = 3;
	static final int RIGHT_LEG = 4;
	static final int LEFT_LEG = 5;
	static final int PARTS = 6;

	/** The way of the hips from their usual place. The positions of the parts leave it out. */
	final Vector3f hips = new Vector3f();
	final Vector3f[] position = new Vector3f[PARTS];
	final Quaternionf[] rotation = new Quaternionf[PARTS];
	/** Of the elbows and knees, in radians. */
	final float[] bend = new float[PARTS];
	/** How much an arm follows the view. */
	final float[] aim = new float[PARTS];
	final float[] weight = new float[PARTS];

	PlayerPose() {
		for (int part = 0; part < PARTS; part++) {
			position[part] = new Vector3f();
			rotation[part] = new Quaternionf();
		}
	}

	/** Lays another pose on top. */
	void add(PlayerPose top, float amount) {
		for (int part = 0; part < PARTS; part++) {
			float share = amount * top.weight[part];
			if (share <= 0.0f) {
				continue;
			}
			float total = weight[part] * (1.0f - share) + share;
			float change = share / total;
			position[part].lerp(top.position[part], change);
			rotation[part].slerp(top.rotation[part], change);
			bend[part] += (top.bend[part] - bend[part]) * change;
			aim[part] += (top.aim[part] - aim[part]) * change;
			if (part == RIGHT_LEG) {
				hips.lerp(top.hips, change);
			}
			weight[part] = total;
		}
	}

	/** Leaves the rest of the body to the poses below it, for someone who sits. */
	PlayerPose onlyArms() {
		weight[BODY] = 0.0f;
		weight[HEAD] = 0.0f;
		weight[RIGHT_LEG] = 0.0f;
		weight[LEFT_LEG] = 0.0f;
		return this;
	}

	/** The same pose with left and right swapped. */
	PlayerPose mirrored() {
		PlayerPose result = new PlayerPose();
		result.hips.set(-hips.x, hips.y, hips.z);
		for (int part = 0; part < PARTS; part++) {
			// Right and left are neighbors, from the arms on.
			int from = part < RIGHT_ARM ? part : part ^ 1;
			Vector3f place = position[from];
			Quaternionf turn = rotation[from];
			result.position[part].set(-place.x, place.y, place.z);
			result.rotation[part].set(turn.x, -turn.y, -turn.z, turn.w);
			result.bend[part] = bend[from];
			result.aim[part] = aim[from];
			result.weight[part] = weight[from];
		}
		return result;
	}
}
