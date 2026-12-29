package com.elementalmod.client.render;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Animals painted with a few strokes: a tiger, and cranes with a red crown. */
public final class InkCreatures {
	private static final int BODY_PLACES = 13;
	private static final int STRIPES = 8;

	private InkCreatures() {
	}

	/** A place in the world and which way something there faces. */
	public record Frame(Vec3 origin, Vec3 side, Vec3 up, Vec3 ahead, double scale) {
		/** Level, for a yaw and a pitch in degrees. A positive pitch lifts the front. */
		public static Frame of(Vec3 origin, float yaw, float pitch, double scale) {
			Vec3 flat = Vec3.directionFromRotation(0.0f, yaw);
			Vec3 side = new Vec3(-flat.z, 0.0, flat.x);
			Vec3 ahead = Vec3.directionFromRotation(-pitch, yaw);
			return new Frame(origin, side, side.cross(ahead), ahead, scale);
		}

		/** Leans to its right by an angle in radians. */
		public Frame banked(double angle) {
			return new Frame(origin, side.scale(Math.cos(angle)).subtract(up.scale(Math.sin(angle))), up.scale(Math.cos(angle)).add(side.scale(Math.sin(angle))), ahead, scale);
		}

		public Vec3 at(double right, double above, double forward) {
			return origin.add(side.scale(right * scale)).add(up.scale(above * scale)).add(ahead.scale(forward * scale));
		}
	}

	/**
	 * A tiger. The stride is an angle that goes on while it runs, the stretch is 1 in the middle of a leap, and it crouches when it
	 * holds somebody. It is painted from the tail to the head, 0 to 1.
	 */
	public static void tiger(InkBrush brush, Frame frame, double stride, double stretch, double crouch, float painted, int seed) {
		double pace = 1.0 - stretch - crouch;
		double sway = Math.sin(stride) * Math.max(0.0, pace);
		double low = 0.2 * crouch;
		Vec3 hip = frame.at(0.0, 0.84 + 0.07 * sway - 0.02 * stretch, -0.66 - 0.12 * stretch);
		Vec3 back = frame.at(0.0, 0.98 - 0.12 * Math.cos(stride) * Math.max(0.0, pace) - 0.06 * stretch, -0.2);
		Vec3 withers = frame.at(0.0, 1.0 - 0.07 * sway - low + 0.06 * stretch, 0.3);
		Vec3 neck = frame.at(0.0, 1.1 - 0.05 * sway - 1.5 * low + 0.1 * stretch, 0.72 + 0.12 * stretch);
		Vec3 headBack = frame.at(0.0, 1.18 - 0.04 * sway - 2.0 * low + 0.08 * stretch, 0.72 + 0.14 * stretch);
		Vec3 nose = frame.at(0.0, 1.03 - 0.04 * sway - 2.6 * low + 0.06 * stretch, 1.16 + 0.16 * stretch);

		if (painted > 0.75f) {
			for (int front = 0; front < 2; front++) {
				for (int hand = -1; hand <= 1; hand += 2) {
					leg(brush, frame, front == 1, hand, stride, stretch, crouch, Math.max(0.0, pace));
				}
			}
		}
		// The tail waves behind it.
		double wave = Math.sin(stride * 0.7 + 1.0);
		Vec3[] tail = InkBrush.curve(hip, frame.at(0.1 * wave, 0.9, -1.05), frame.at(-0.22 * wave, 0.75 + 0.2 * stretch, -1.4), frame.at(0.3 * wave, 1.25, -1.72), 12);
		double[] tailWidths = new double[tail.length];
		for (int i = 0; i < tail.length; i++) {
			tailWidths[i] = frame.scale * (0.062 - 0.012 * i / tail.length);
		}
		brush.body(tail, tailWidths, 0.028 * frame.scale, 0);
		for (int i = 3; i < tail.length - 1; i += 2) {
			bar(brush, tail, i, 0.075 * frame.scale, 0.075 * frame.scale, 3);
		}
		brush.dot(tail[tail.length - 1], 0.075 * frame.scale, InkBrush.INK, 3);

		Vec3[] body = InkBrush.curve(hip, back, withers, neck, BODY_PLACES);
		int done = Mth.clamp(Math.round(painted * 1.3f * BODY_PLACES), 2, BODY_PLACES);
		Vec3[] shown = java.util.Arrays.copyOf(body, done);
		double[] widths = new double[done];
		for (int i = 0; i < done; i++) {
			double t = i / (BODY_PLACES - 1.0);
			widths[i] = frame.scale * (0.2 + 0.075 * Math.sin(t * Math.PI) + 0.03 * Math.sin(t * 2.0 * Math.PI + 3.4));
		}
		brush.body(shown, widths, 0.036 * frame.scale, 2);
		for (int i = 0; i < STRIPES; i++) {
			int at = 1 + i * (BODY_PLACES - 2) / STRIPES;
			if (at < done - 1) {
				bar(brush, body, at, widths[at] * (i % 2 == 0 ? 0.98 : 0.8), 0.075 * frame.scale, 5);
			}
		}
		if (painted < 0.9f) {
			return;
		}
		head(brush, frame, headBack, nose, stretch, low, seed);
	}

	/** A stripe from the back down the side, across whatever way the body goes on the screen. */
	private static void bar(InkBrush brush, Vec3[] body, int at, double half, double thick, int layer) {
		Vec3 along = body[Math.min(body.length - 1, at + 1)].subtract(body[at - 1]).normalize();
		Vec3 across = along.cross(body[at].subtract(brush.camera())).normalize();
		if (across.y < 0.0) {
			across = across.scale(-1.0);
		}
		Vec3 top = body[at].add(across.scale(half));
		Vec3 low = body[at].subtract(across.scale(half * 0.45)).add(along.scale(half * 0.3));
		brush.leaf(low.add(along.scale(thick)), top, thick * 1.5, InkBrush.INK, layer);
	}

	private static void leg(InkBrush brush, Frame frame, boolean front, int hand, double stride, double stretch, double crouch, double pace) {
		double phase = stride + (front ? 0.0 : Math.PI * 0.9) + (hand > 0 ? 0.0 : 0.7);
		double swing = Math.sin(phase) * 0.42 * pace;
		double lift = Math.max(0.0, Math.cos(phase)) * 0.26 * pace;
		double root = front ? 0.36 : -0.58;
		double reach = front ? 0.72 * stretch + 0.34 * crouch : -0.62 * stretch - 0.1 * crouch;
		double high = (front ? 0.72 : 0.46) * stretch + (front ? 0.2 * crouch : 0.0);
		Vec3 shoulder = frame.at(0.15 * hand, 0.82 - 0.16 * crouch, root);
		Vec3 foot = frame.at(0.17 * hand, 0.05 + lift + high * 0.75, root + swing + reach);
		Vec3 knee = frame.at(0.18 * hand, 0.44 + lift * 0.6 + high * 0.6, root + swing * 0.35 + reach * 0.45 + (front ? 0.1 : -0.16));
		Vec3[] way = InkBrush.curve(shoulder, shoulder.lerp(knee, 0.8), knee.lerp(foot, 0.4), foot, 8);
		double[] widths = new double[way.length];
		for (int i = 0; i < way.length; i++) {
			double t = i / (way.length - 1.0);
			widths[i] = frame.scale * (0.135 - 0.075 * Math.min(1.0, 1.5 * t));
		}
		brush.body(way, widths, 0.03 * frame.scale, 0);
		bar(brush, way, 2, 0.1 * frame.scale, 0.055 * frame.scale, 3);
		bar(brush, way, 4, 0.075 * frame.scale, 0.05 * frame.scale, 3);
		Vec3 toes = foot.add(frame.ahead.scale(0.07 * frame.scale));
		brush.dot(toes, 0.105 * frame.scale, InkBrush.INK, 1);
		brush.dot(toes, 0.075 * frame.scale, InkBrush.PAPER, 2);
	}

	private static void head(InkBrush brush, Frame frame, Vec3 back, Vec3 nose, double stretch, double low, int seed) {
		double scale = frame.scale;
		Vec3 up = frame.up.scale(scale);
		Vec3 side = frame.side.scale(scale);
		for (int hand = -1; hand <= 1; hand += 2) {
			Vec3 ear = back.add(side.scale(0.15 * hand)).add(up.scale(0.17));
			brush.dot(ear, 0.085 * scale, InkBrush.INK, 4);
			brush.dot(ear, 0.045 * scale, InkBrush.SHADE, 5);
		}
		// An open mouth when it leaps.
		Vec3 jaw = nose.subtract(up.scale(0.06 + 0.15 * stretch + 0.05 * low));
		brush.ribbon(new Vec3[] {back.lerp(nose, 0.4).subtract(up.scale(0.08)), jaw}, new double[] {0.1 * scale, 0.05 * scale}, 0.03 * scale, InkBrush.INK, 1.0f, 0, 4);
		if (stretch > 0.3) {
			brush.ribbon(new Vec3[] {back.lerp(nose, 0.55).subtract(up.scale(0.07)), jaw.add(up.scale(0.03))}, new double[] {0.05 * scale, 0.03 * scale}, 0.0, InkBrush.RED, 1.0f, 0, 5);
		}
		Vec3[] skull = {back.subtract(frame.ahead.scale(0.1 * scale)), back, back.lerp(nose, 0.45), back.lerp(nose, 0.8), nose};
		brush.body(skull, new double[] {0.12 * scale, 0.2 * scale, 0.195 * scale, 0.12 * scale, 0.08 * scale}, 0.034 * scale, 6);
		for (int hand = -1; hand <= 1; hand += 2) {
			Vec3 eye = back.lerp(nose, 0.42).add(side.scale(0.115 * hand)).add(up.scale(0.065));
			brush.dot(eye, 0.045 * scale, InkBrush.INK, 9);
			brush.dot(eye, 0.026 * scale, InkBrush.RED, 10);
			brush.leaf(back.lerp(nose, 0.2).add(side.scale(0.19 * hand)).subtract(up.scale(0.04)), back.lerp(nose, 0.32).add(side.scale(0.06 * hand)).add(up.scale(0.0)), 0.06 * scale, InkBrush.INK, 9);
		}
		for (int i = 0; i < 3; i++) {
			Vec3 brow = back.lerp(nose, 0.02 + 0.13 * i).add(up.scale(0.15 - 0.012 * i));
			brush.leaf(brow.subtract(side.scale(0.1)), brow.add(side.scale(0.1)), 0.05 * scale, InkBrush.INK, 9);
		}
		brush.dot(nose.add(up.scale(0.03)), 0.045 * scale, InkBrush.INK, 9);
	}

	/** A crane with its neck stretched. The beat is an angle that goes on with its wings, and folded ones let it dive. */
	public static void crane(InkBrush brush, Frame frame, double beat, double folded) {
		double scale = frame.scale;
		Vec3 tail = frame.at(0.0, 0.0, -0.36);
		Vec3 chest = frame.at(0.0, 0.0, 0.2);
		// The legs trail behind.
		for (int hand = -1; hand <= 1; hand += 2) {
			brush.leaf(frame.at(0.04 * hand, -0.04, -0.2), frame.at(0.05 * hand, -0.09, -0.86), 0.035 * scale, InkBrush.INK, 0);
		}
		for (int hand = -1; hand <= 1; hand += 2) {
			wing(brush, frame, hand, beat, folded);
		}
		brush.leaf(chest, frame.at(0.0, 0.02, -0.55), 0.2 * scale, InkBrush.INK, 1);
		brush.body(new Vec3[] {tail, frame.at(0.0, 0.01, -0.1), chest, frame.at(0.0, 0.02, 0.32)}, new double[] {0.05 * scale, 0.115 * scale, 0.1 * scale, 0.05 * scale}, 0.022 * scale, 2);
		Vec3[] neck = InkBrush.curve(frame.at(0.0, 0.02, 0.28), frame.at(0.0, -0.05, 0.45), frame.at(0.0, 0.12, 0.55), frame.at(0.0, 0.08, 0.78), 8);
		double[] thin = new double[neck.length];
		for (int i = 0; i < thin.length; i++) {
			thin[i] = scale * (0.045 - 0.012 * i / thin.length);
		}
		brush.ribbon(neck, thin, 0.02 * scale, InkBrush.PAPER, 1.0f, 0, 3);
		brush.ribbon(neck, thin, 0.0, InkBrush.INK, 1.0f, 0, 4);
		Vec3 head = neck[neck.length - 1];
		brush.dot(head, 0.065 * scale, InkBrush.PAPER, 5);
		brush.dot(head.add(frame.up.scale(0.035 * scale)), 0.042 * scale, InkBrush.RED, 6);
		brush.leaf(head.subtract(frame.ahead.scale(0.02 * scale)), frame.at(0.0, 0.05, 1.05), 0.045 * scale, InkBrush.INK, 5);
	}

	private static void wing(InkBrush brush, Frame frame, int hand, double beat, double folded) {
		double inner = Mth.lerp(folded, 0.55 * Math.sin(beat) + 0.12, 0.5);
		double outer = Mth.lerp(folded, inner + 0.55 * Math.sin(beat - 1.0), 0.9);
		double sweep = 0.7 * folded;
		double open = 1.0 - 0.45 * folded;
		double elbowOut = 0.05 + 0.44 * open * Math.cos(inner);
		double elbowUp = 0.05 + 0.44 * Math.sin(inner);
		double tipOut = elbowOut + 0.55 * open * Math.cos(outer);
		double tipUp = elbowUp + 0.55 * Math.sin(outer);
		Vec3 root = frame.at(0.05 * hand, 0.05, 0.2);
		Vec3 rootLow = frame.at(0.05 * hand, 0.03, -0.2);
		Vec3 elbow = frame.at(elbowOut * hand, elbowUp, 0.26 - 0.3 * sweep);
		Vec3 elbowLow = frame.at(elbowOut * hand, elbowUp - 0.02, -0.24 - 0.4 * sweep);
		Vec3 wrist = frame.at((elbowOut + 0.45 * (tipOut - elbowOut)) * hand, Mth.lerp(0.45, elbowUp, tipUp), 0.2 - 0.6 * sweep);
		Vec3 wristLow = frame.at((elbowOut + 0.45 * (tipOut - elbowOut)) * hand, Mth.lerp(0.45, elbowUp, tipUp) - 0.02, -0.2 - 0.8 * sweep);
		brush.face(root, elbow, elbowLow, rootLow, InkBrush.PAPER, 1.0f);
		brush.face(elbow, wrist, wristLow, elbowLow, InkBrush.PAPER, 1.0f);
		// Black feathers at the end and along the back.
		for (int i = 0; i < 5; i++) {
			double t = i / 4.0;
			Vec3 foot = wrist.lerp(wristLow, t * 0.9);
			Vec3 end = frame.at((tipOut - 0.18 * t) * hand, Mth.lerp(1.0 - 0.25 * t, elbowUp, tipUp), 0.1 - 0.42 * t - sweep);
			brush.leaf(foot, end, 0.11 * frame.scale, InkBrush.INK, 1);
		}
		for (int i = 0; i < 3; i++) {
			Vec3 foot = rootLow.lerp(elbowLow, 0.15 + 0.35 * i);
			brush.leaf(foot, foot.subtract(frame.ahead.scale(0.16 * frame.scale)), 0.1 * frame.scale, i == 0 ? InkBrush.INK : InkBrush.SHADE, 1);
		}
		brush.ribbon(new Vec3[] {root, elbow, wrist, frame.at(tipOut * hand, tipUp, 0.1 - sweep)}, new double[] {0.02 * frame.scale, 0.026 * frame.scale, 0.022 * frame.scale, 0.008 * frame.scale}, 0.0,
				InkBrush.INK, 1.0f, 0, 2);
	}
}
