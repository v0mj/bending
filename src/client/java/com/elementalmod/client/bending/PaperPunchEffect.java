package com.elementalmod.client.bending;

import com.elementalmod.ability.Abilities;
import com.elementalmod.client.render.Bolts;
import com.elementalmod.client.render.InkBrush;
import com.elementalmod.client.render.InkDrops;
import com.elementalmod.client.render.WaterBlobs;
import com.elementalmod.entity.PaperPunchEntity;
import com.elementalmod.network.PaintPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws Paper Punch: the sheet, on which the player paints with the mouse while the view stands still, the shreds of it, and the
 * drawing that flies out, with everything it leaves behind, up to the print on the wall.
 */
public final class PaperPunchEffect {
	/** How far the paper hangs from the eyes, and half of its size. */
	private static final double AHEAD = 1.75;
	private static final double HALF = 1.05;
	/** The marks reach this far on the paper. */
	private static final double DRAWN = 0.94;
	/** Ticks before the mouse moves the brush, so that a tap does not touch the view. */
	private static final int READY_TICKS = 3;
	private static final int OPEN_TICKS = 5;
	private static final double BRUSH_SPEED = 0.15 * Mth.DEG_TO_RAD * AHEAD * 1.25;
	private static final double MARK_DISTANCE = 0.05;
	private static final double WIDTH = 0.2;
	private static final int SHREDS = 5;
	private static final int SHRED_TICKS = 14;
	private static final int ECHOES = 5;
	private static final float KICK_TICKS = 7.0f;
	private static final int EXPLANATIONS = 5;
	/** The hint goes once so many bytes are drawn. */
	private static final int HINT_SIZE = 40;

	/** What the player themself draws, before the server knows it. */
	private static final ByteArrayOutputStream OWN = new ByteArrayOutputStream();
	private static int sent;
	private static int explained;
	private static boolean explaining;
	private static int ownPaper = -1;
	private static double brushX;
	private static double brushY;
	private static double markX;
	private static double markY;
	private static boolean lifted;
	private static final Map<Integer, Drawing> DRAWINGS = new HashMap<>();

	private PaperPunchEffect() {
	}

	static void reset() {
		DRAWINGS.clear();
		OWN.reset();
		ownPaper = -1;
	}

	/** Whether somebody stands before their paper and paints. */
	static boolean isPainting(Player player) {
		return InkEffects.all(PaperPunchEntity.class).stream().anyMatch(paper -> paper.owner() == player && !paper.isPunching() && !paper.isFlying() && paper.tickCount > 1);
	}

	@Nullable
	private static PaperPunchEntity ownPaper() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || !BendingMode.isGrowing(Abilities.PAPER_PUNCH)) {
			return null;
		}
		return InkEffects.all(PaperPunchEntity.class).stream()
				.filter(paper -> paper.owner() == client.player && !paper.isPunching() && !paper.isFlying() && paper.tickCount >= READY_TICKS).findFirst().orElse(null);
	}

	/** The mouse moved. Returns whether that moved the brush, and not the view. */
	public static boolean moveBrush(double right, double down) {
		PaperPunchEntity paper = ownPaper();
		if (paper == null) {
			return false;
		}
		if (paper.getId() != ownPaper) {
			begin(paper);
		}
		brushX = Mth.clamp(brushX + right * BRUSH_SPEED / HALF, -1.0, 1.0);
		brushY = Mth.clamp(brushY - down * BRUSH_SPEED / HALF, -1.0, 1.0);
		if (Minecraft.getInstance().player.input.shiftKeyDown) {
			lifted = true;
		} else if (lifted || Math.hypot(brushX - markX, brushY - markY) > MARK_DISTANCE) {
			mark();
		}
		return true;
	}

	private static void begin(PaperPunchEntity paper) {
		ownPaper = paper.getId();
		explained++;
		OWN.reset();
		sent = 0;
		brushX = 0.0;
		brushY = 0.0;
		markX = 0.0;
		markY = 0.0;
		lifted = false;
	}

	private static void mark() {
		if (OWN.size() + 4 > 2 * PaperPunchEntity.MOST_MARKS) {
			return;
		}
		if (lifted && OWN.size() > 0) {
			OWN.write(PaperPunchEntity.LIFTED);
			OWN.write(PaperPunchEntity.LIFTED);
		}
		lifted = false;
		markX = brushX;
		markY = brushY;
		OWN.write((int) (127 * brushX));
		OWN.write((int) (127 * brushY));
	}

	/** Tells the server about whatever is new. */
	static void send(Minecraft client) {
		if (OWN.size() > sent && ClientPlayNetworking.canSend(PaintPayload.TYPE)) {
			byte[] all = OWN.toByteArray();
			ClientPlayNetworking.send(new PaintPayload(Arrays.copyOfRange(all, sent, all.length)));
			sent = all.length;
		}
		PaperPunchEntity paper = ownPaper();
		// Only until they know it, and only until the drawing has begun.
		if (paper != null && explained <= EXPLANATIONS && (paper.getId() != ownPaper || OWN.size() < HINT_SIZE)) {
			client.player.displayClientMessage(Component.translatable("message.elementalmod.paper_punch.draw"), true);
			explaining = true;
		} else if (explaining) {
			// It would stay in the way of the punch otherwise.
			client.player.displayClientMessage(Component.empty(), true);
			explaining = false;
		}
	}

	/** The view is pushed back for a moment by the blow. */
	public static float fieldOfView(Entity player) {
		float kick = 0.0f;
		for (PaperPunchEntity paper : InkEffects.all(PaperPunchEntity.class)) {
			if (paper.owner() == player && paper.isFlying()) {
				kick = Math.max(kick, 1.0f - paper.flownTicks() / KICK_TICKS);
			}
		}
		return 1.0f + 0.16f * kick * kick;
	}

	static void tick(PaperPunchEntity paper) {
		if (!paper.isFlying()) {
			return;
		}
		int ticks = paper.flownTicks();
		Frame frame = Frame.of(paper.way());
		if (ticks == 1) {
			for (int i = 0; i < 46; i++) {
				double angle = Math.random() * Mth.TWO_PI;
				Vec3 out = frame.at(Vec3.ZERO, Math.cos(angle), Math.sin(angle), 1.0);
				InkDrops.drop(paper.start().add(out.scale(0.5)), out.scale(0.1 + 0.28 * Math.random()).add(paper.way().scale(0.15 + 0.4 * Math.random())), 0.03f + 0.06f * (float) Math.random(), InkBrush.INK);
			}
		}
		trail(paper, frame, ticks);
		if (paper.isDoubled()) {
			trail(paper, frame, ticks - PaperPunchEntity.SECOND_TICK);
		}
	}

	/** Where the drawing is after so many blocks. It rises on its way, if it would sink into the ground at its end otherwise. */
	private static Vec3 middle(PaperPunchEntity paper, double front) {
		Vec3 place = paper.start().add(paper.way().scale(front));
		if (Math.abs(paper.surface().y) > 0.7) {
			return place;
		}
		double room = 0.95 * paper.radius(paper.length());
		Vec3 end = paper.end().subtract(paper.way().scale(0.3));
		BlockHitResult ground = paper.level().clip(new ClipContext(end, end.subtract(0.0, room, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, paper));
		double lift = ground.getType() == HitResult.Type.MISS ? 0.0 : room - end.distanceTo(ground.getLocation());
		return place.add(0.0, lift * InkBrush.smooth(front / Math.max(0.1, paper.length())), 0.0);
	}

	private static void trail(PaperPunchEntity paper, Frame frame, int ticks) {
		if (ticks < 1 || ticks - 1 >= paper.landsAfter()) {
			return;
		}
		Drawing drawing = drawing(paper);
		double front = paper.front(ticks);
		Vec3 middle = middle(paper, front);
		double radius = paper.radius(front);
		boolean lands = ticks >= paper.landsAfter();
		boolean printed = lands && paper.surface().lengthSqr() > 0.0;
		for (int i = 0; i < (lands ? 90 : 9); i++) {
			double[] place = drawing.any();
			if (place == null) {
				break;
			}
			Vec3 at = frame.at(middle, drawing.x(place, 1.0), drawing.y(place, 1.0), radius);
			if (printed) {
				Vec3 out = frame.at(Vec3.ZERO, drawing.x(place, 1.0), drawing.y(place, 1.0), 1.0);
				InkDrops.drop(at.add(paper.surface().scale(0.2)), out.scale(0.12 + 0.2 * Math.random()).add(paper.surface().scale(0.08 + 0.2 * Math.random())).add(0.0, 0.08, 0.0), 0.04f + 0.08f * (float) Math.random(), InkBrush.INK);
			} else {
				InkDrops.drop(at, paper.way().scale(lands ? 0.35 : 0.5).add(InkDrops.spread(0.06), InkDrops.spread(0.06), InkDrops.spread(0.06)), 0.03f + 0.06f * (float) Math.random(), InkBrush.INK);
			}
		}
	}

	static void forget() {
		DRAWINGS.keySet().removeIf(id -> InkEffects.all(PaperPunchEntity.class).stream().noneMatch(paper -> paper.getId() == id));
	}

	/** What is on the paper. The owner sees their own hand at once. */
	private static Drawing drawing(PaperPunchEntity paper) {
		byte[] marks = paper.marks();
		if (paper.getId() == ownPaper && OWN.size() > marks.length) {
			marks = OWN.toByteArray();
		}
		Drawing drawing = DRAWINGS.get(paper.getId());
		if (drawing == null || drawing.length != marks.length) {
			drawing = new Drawing(marks);
			DRAWINGS.put(paper.getId(), drawing);
		}
		return drawing;
	}

	static void draw(InkBrush brush, PaperPunchEntity paper, float partialTick) {
		if (!paper.isFlying()) {
			hang(brush, paper, partialTick);
			return;
		}
		float ticks = paper.flownTicks() + partialTick;
		shreds(brush, paper, ticks);
		blow(brush, paper, ticks);
		fly(brush, paper, ticks, 0);
		if (paper.isDoubled()) {
			fly(brush, paper, ticks - PaperPunchEntity.SECOND_TICK, 1);
		}
	}

	/** The sheet ahead of its owner, between two wooden rods, with the drawing and the brush. */
	private static void hang(InkBrush brush, PaperPunchEntity paper, float partialTick) {
		LivingEntity owner = paper.owner();
		if (owner == null) {
			return;
		}
		boolean own = Bolts.isOwnView(owner);
		float ticks = paper.tickCount + partialTick;
		double punch = paper.isPunching() ? InkBrush.smooth((paper.punchedTicks() + partialTick) / PaperPunchEntity.PUNCH_TICKS) : 0.0;
		Vec3 look = owner.getViewVector(partialTick);
		Frame frame = Frame.of(look);
		// The fist and the paper meet halfway.
		Vec3 middle = owner.getEyePosition(partialTick).add(look.scale(Mth.lerp(punch, AHEAD, 1.15)));
		if (!own) {
			middle = middle.add(0.0, 0.02 * Mth.sin(ticks * 0.12f), 0.0);
		}
		double open = InkBrush.smooth((ticks - 0.5) / OPEN_TICKS);
		double low = Mth.lerp(open, 0.98, -1.0);
		brush.alpha(own ? 0.9f : 1.0f);
		sheet(brush, frame, middle, low, punch);
		brush.alpha(1.0f);
		for (int end = 0; end < 2; end++) {
			double high = end == 0 ? 1.03 : low - 0.03;
			Vec3[] rod = {frame.at(middle, -1.1, high, HALF), frame.at(middle, 0.0, high, HALF), frame.at(middle, 1.1, high, HALF)};
			brush.ribbon(rod, new double[] {0.034, 0.034, 0.034}, 0.0, InkBrush.INK, 1.0f, 0, 2);
			brush.ribbon(rod, new double[] {0.02, 0.02, 0.02}, 0.0, InkBrush.DARK_RED, 1.0f, 0, 3);
			for (int side = -1; side <= 1; side += 2) {
				brush.dot(frame.at(middle, 1.1 * side, high, HALF), 0.05, InkBrush.INK, 4);
			}
		}
		Drawing drawing = drawing(paper);
		brush.rim(0.0f);
		drawing.draw(brush, frame, middle, HALF * DRAWN, 0.0, WIDTH, 3);
		if (punch <= 0.0 && open > 0.9) {
			double x = own && paper.getId() == ownPaper ? brushX : drawing.lastX();
			double y = own && paper.getId() == ownPaper ? brushY : drawing.lastY();
			boolean up = own && Minecraft.getInstance().player.input.shiftKeyDown;
			tool(brush, frame, frame.at(middle, x, y, HALF * DRAWN), up ? 0.12 : 0.0);
		}
	}

	/** Bulges toward whoever stands behind it as the fist comes. */
	private static void sheet(InkBrush brush, Frame frame, Vec3 middle, double low, double punch) {
		int cells = 6;
		for (int row = 0; row < cells; row++) {
			for (int column = 0; column < cells; column++) {
				double left = -1.0 + 2.0 * column / cells;
				double right = -1.0 + 2.0 * (column + 1) / cells;
				double foot = Mth.lerp(row / (double) cells, low, 1.0);
				double top = Mth.lerp((row + 1.0) / cells, low, 1.0);
				brush.sheet(bulged(frame, middle, left, foot, punch), bulged(frame, middle, right, foot, punch), bulged(frame, middle, right, top, punch), bulged(frame, middle, left, top, punch),
						column / (float) cells, 1.0f - row / (float) cells, 1.0f / cells, InkBrush.PAPER);
			}
		}
	}

	private static Vec3 bulged(Frame frame, Vec3 middle, double x, double y, double punch) {
		return frame.at(middle, x, y, HALF).add(frame.ahead.scale(0.45 * punch * Math.exp(-3.0 * (x * x + y * y))));
	}

	/** The brush: a stick of bamboo that leans to the lower right, with a black tip on the paper. */
	private static void tool(InkBrush brush, Frame frame, Vec3 tip, double off) {
		Vec3 along = frame.at(Vec3.ZERO, 0.42, 0.62, 1.0).subtract(frame.ahead.scale(0.62)).normalize();
		Vec3 foot = tip.subtract(frame.ahead.scale(0.02 + off));
		brush.ribbon(new Vec3[] {foot.add(along.scale(0.2)), foot.add(along.scale(0.86))}, new double[] {0.026, 0.02}, 0.008, InkBrush.INK, 1.0f, 0, 5);
		brush.ribbon(new Vec3[] {foot.add(along.scale(0.2)), foot.add(along.scale(0.86))}, new double[] {0.026, 0.02}, 0.0, 0xC79A5B, 1.0f, 0, 6);
		brush.ribbon(new Vec3[] {foot.add(along.scale(0.17)), foot.add(along.scale(0.24))}, new double[] {0.034, 0.034}, 0.0, InkBrush.RED, 1.0f, 0, 7);
		brush.leaf(foot.add(along.scale(0.2)), foot, 0.1, InkBrush.INK, 6);
	}

	/** What is left of the paper flies off to all sides. */
	private static void shreds(InkBrush brush, PaperPunchEntity paper, float ticks) {
		if (ticks > SHRED_TICKS) {
			return;
		}
		Frame frame = Frame.of(paper.way());
		int seed = paper.getId() * 31;
		brush.alpha(Math.min(1.0f, (SHRED_TICKS - ticks) / 6.0f));
		for (int row = 0; row < SHREDS; row++) {
			for (int column = 0; column < SHREDS; column++) {
				int which = seed + row * SHREDS + column;
				double x = -1.0 + (2.0 * column + 1.0) / SHREDS + 0.22 * (WaterBlobs.random(which, 6) - 0.5);
				double y = -1.0 + (2.0 * row + 1.0) / SHREDS + 0.22 * (WaterBlobs.random(which, 7) - 0.5);
				double far = Math.hypot(x, y);
				// Those in the middle go with the fist, the others are torn to the side.
				Vec3 speed = frame.at(Vec3.ZERO, x, y, 0.2 + 0.22 * WaterBlobs.random(which, 1)).add(frame.ahead.scale(0.42 * Math.exp(-2.0 * far * far) + 0.05));
				double slowed = 6.0 * (1.0 - Math.exp(-ticks / 6.0));
				Vec3 middle = frame.at(paper.start().add(frame.ahead.scale(0.25)), x, y, HALF).add(speed.scale(slowed)).add(0.0, -0.007 * ticks * ticks, 0.0);
				double turn = ticks * (0.22 + 0.4 * WaterBlobs.random(which, 2)) * (which % 2 == 0 ? 1.0 : -1.0);
				double flip = ticks * (0.2 + 0.3 * WaterBlobs.random(which, 3));
				Vec3 side = frame.side.scale(Math.cos(turn)).add(frame.up.scale(Math.sin(turn)));
				Vec3 above = frame.up.scale(Math.cos(turn)).subtract(frame.side.scale(Math.sin(turn))).scale(Math.cos(flip)).add(frame.ahead.scale(Math.sin(flip)));
				double size = HALF / SHREDS * (0.5 + 0.75 * WaterBlobs.random(which, 8)) * (1.0 - 0.3 * ticks / SHRED_TICKS);
				Vec3[] corners = new Vec3[4];
				for (int i = 0; i < 4; i++) {
					double wide = (i == 0 || i == 3 ? -1.0 : 1.0) * size * (0.65 + 0.6 * WaterBlobs.random(which + 97 * i, 4));
					double high = (i < 2 ? -1.0 : 1.0) * size * (0.65 + 0.6 * WaterBlobs.random(which + 97 * i, 5));
					corners[i] = middle.add(side.scale(wide)).add(above.scale(high));
				}
				if (which % 3 == 0) {
					// Torn to a point.
					corners[3] = corners[2].lerp(corners[3], 0.12);
				}
				brush.sheet(corners[0], corners[1], corners[2], corners[3], column / (float) SHREDS, row / (float) SHREDS, 1.0f / SHREDS, which % 4 == 0 ? InkBrush.SHADE : InkBrush.PAPER);
			}
		}
		brush.alpha(1.0f);
	}

	/** Two rings and a crown of splashes where the fist went through. */
	private static void blow(InkBrush brush, PaperPunchEntity paper, float ticks) {
		if (ticks > 9.0f) {
			return;
		}
		Frame frame = Frame.of(paper.way());
		brush.rim(0.0f);
		for (int ring = 0; ring < 2; ring++) {
			double share = Mth.clamp((ticks - ring * 1.5) / 7.0, 0.0, 1.0);
			if (share > 0.0 && share < 1.0) {
				double radius = (0.7 + 2.1 * Math.sqrt(share)) * (1.0 + 0.35 * paper.size());
				ring(brush, frame, paper.start().add(frame.ahead.scale(0.3 + 1.6 * ring * share)), radius, 0.26 * (1.0 - share), ring);
			}
		}
		brush.rim(InkBrush.USUAL_RIM);
	}

	/** A circle drawn in one go, which runs thin where its two ends meet. */
	private static void ring(InkBrush brush, Frame frame, Vec3 middle, double radius, double width, int seed) {
		if (width < 0.04) {
			return;
		}
		Vec3[] way = new Vec3[49];
		double[] widths = new double[way.length];
		for (int i = 0; i < way.length; i++) {
			double angle = 2.2 + 1.9 * seed + i * Mth.TWO_PI / 48.0;
			way[i] = frame.at(middle, Math.cos(angle), Math.sin(angle), radius);
			widths[i] = Math.max(0.002, width * (0.6 + 0.4 * Math.sin(angle * 2.0 + seed * 2.0)) * Math.min(1.0, Math.min(i, 48 - i) / 7.0));
		}
		brush.flat(way, frame.ahead, widths, InkBrush.INK, 1.0f, true, 0);
	}

	private static void fly(InkBrush brush, PaperPunchEntity paper, float ticks, int second) {
		if (ticks <= 0.0f) {
			return;
		}
		Drawing drawing = drawing(paper);
		Frame frame = Frame.of(paper.way());
		double after = ticks - paper.landsAfter();
		double front = paper.front(ticks);
		double radius = paper.radius(front) * (second == 1 ? 0.8 : 1.0);
		double centered = Math.min(1.0, front / 3.0);
		if (after > 0.0 && paper.surface().lengthSqr() > 0.0) {
			print(brush, paper, drawing, (float) after, radius, second);
			return;
		}
		Vec3 middle = middle(paper, front);
		float left = after > 0.0 ? 1.0f - (float) after / PaperPunchEntity.FALL_TICKS : 1.0f;
		if (left <= 0.0f) {
			return;
		}
		double width = WIDTH * 1.35 * radius;
		brush.alpha(left);
		drawing.draw(brush, frame, middle, radius, centered, width, 8);
		// The same again and again behind it, like the picture of a blow in a comic.
		brush.rim(0.0f);
		double stretch = Math.min(1.0, front / 3.0) * left;
		for (int echo = 1; echo <= ECHOES; echo++) {
			double back = 0.42 * echo * stretch;
			if (back > front + 0.3) {
				break;
			}
			brush.alpha(left * (0.5f - 0.085f * echo));
			drawing.draw(brush, frame, middle.subtract(paper.way().scale(back)), radius * (1.0 - 0.035 * echo), centered, width * (1.0 - 0.13 * echo), 0);
		}
		brush.alpha(left * 0.9f);
		for (int i = 0; i < 14; i++) {
			double[] place = drawing.at(WaterBlobs.random(paper.getId() + i, 6 + second));
			if (place == null) {
				break;
			}
			Vec3 from = frame.at(middle, drawing.x(place, centered), drawing.y(place, centered), radius);
			// Never back to the eyes of whoever punched, where they would be thick bars.
			double long_ = Math.min(front - 1.6, 1.6 + 3.4 * WaterBlobs.random(paper.getId() + i, 8)) * left;
			if (long_ < 0.3) {
				continue;
			}
			brush.stroke(new Vec3[] {from, from.subtract(paper.way().scale(long_ * 0.5)), from.subtract(paper.way().scale(long_))}, 0.05 + 0.09 * WaterBlobs.random(paper.getId() + i, 9) * radius, i);
		}
		brush.alpha(1.0f).rim(InkBrush.USUAL_RIM);
	}

	/** Slapped on a wall or the ground, where it stays and runs down. */
	private static void print(InkBrush brush, PaperPunchEntity paper, Drawing drawing, float after, double radius, int second) {
		Vec3 normal = paper.surface();
		Vec3 ahead = paper.way().multiply(1.0, 0.0, 1.0);
		ahead = ahead.lengthSqr() < 1.0e-4 ? new Vec3(0.0, 0.0, 1.0) : ahead.normalize();
		Vec3 up = Math.abs(normal.y) < 0.7 ? new Vec3(0.0, 1.0, 0.0) : ahead.scale(normal.y > 0.0 ? 1.0 : -1.0);
		Frame wall = new Frame(up.cross(normal).normalize(), up, normal.scale(-1.0));
		double squash = 1.0 + 0.3 * Math.exp(-after * 0.8) * Math.cos(after * 1.3);
		Vec3 middle = middle(paper, paper.length()).add(normal.scale(0.03 + 0.02 * second));
		float left = Mth.clamp((PaperPunchEntity.PRINT_TICKS - 4 - after) / 24.0f, 0.0f, 1.0f);
		if (left <= 0.0f) {
			return;
		}
		brush.alpha(left);
		if (after < 6.0f) {
			ring(brush, wall, middle.add(normal.scale(0.05)), radius * (0.9 + 0.17 * after), 0.3 * (1.0 - after / 6.0), 1);
		}
		for (int i = 0; i < 7; i++) {
			int seed = paper.getId() * 7 + i;
			double angle = i * 0.9 + WaterBlobs.random(seed, 1);
			double size = radius * (0.14 + 0.2 * WaterBlobs.random(seed, 2)) * Math.min(1.0, 0.4 + after * 0.3);
			double turn = WaterBlobs.random(seed, 3) * Mth.TWO_PI;
			Vec3 at = wall.at(middle, Math.cos(angle), Math.sin(angle), radius * (0.75 + 0.45 * WaterBlobs.random(seed, 4)));
			brush.stain(at, wall.at(Vec3.ZERO, Math.cos(turn), Math.sin(turn), size), wall.at(Vec3.ZERO, -Math.sin(turn), Math.cos(turn), size), InkBrush.INK, 1.0f, 0);
		}
		drawing.draw(brush, wall, middle, radius * squash, 1.0, WIDTH * 1.5 * radius, 1);
		if (Math.abs(normal.y) < 0.7) {
			for (int i = 0; i < 9; i++) {
				double[] place = drawing.at(WaterBlobs.random(paper.getId() + i, 14));
				if (place == null) {
					break;
				}
				double long_ = radius * (0.25 + 0.75 * WaterBlobs.random(paper.getId() + i, 15)) * (1.0 - Math.exp(-Math.max(0.0, after - 3.0) / 18.0));
				Vec3 top = wall.at(middle, drawing.x(place, 1.0), drawing.y(place, 1.0), radius);
				Vec3 tip = top.subtract(0.0, long_, 0.0);
				double thin = 0.02 + 0.03 * WaterBlobs.random(paper.getId() + i, 16);
				if (long_ > 0.05) {
					brush.flat(new Vec3[] {top, top.lerp(tip, 0.5), tip}, normal, new double[] {thin * 1.6, thin, thin}, InkBrush.INK, 1.0f, false, 2);
					brush.round(tip, wall.side.scale(thin * 1.7), wall.up.scale(thin * 2.3), InkBrush.INK, 1.0f, 2);
				}
			}
		}
		brush.alpha(1.0f);
	}

	/** A flat place in the world: what is right and up on it, and which way it goes. */
	private record Frame(Vec3 side, Vec3 up, Vec3 ahead) {
		private static Frame of(Vec3 way) {
			Vec3 side = Math.abs(way.y) > 0.999 ? new Vec3(1.0, 0.0, 0.0) : way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
			return new Frame(side, side.cross(way), way);
		}

		private Vec3 at(Vec3 middle, double x, double y, double scale) {
			return middle.add(side.scale(x * scale)).add(up.scale(y * scale));
		}
	}

	/** The marks as strokes with round corners, and where the middle of them all is. */
	private static final class Drawing {
		private final int length;
		private final List<double[][]> strokes = new ArrayList<>();
		private final double[] middle = new double[2];
		private double fill = 1.0;

		private Drawing(byte[] marks) {
			length = marks.length;
			List<double[]> stroke = new ArrayList<>();
			for (int i = 0; i + 1 < marks.length; i += 2) {
				if (marks[i] == PaperPunchEntity.LIFTED) {
					add(stroke);
					stroke = new ArrayList<>();
				} else {
					stroke.add(new double[] {marks[i] / 127.0, marks[i + 1] / 127.0});
				}
			}
			add(stroke);
			double left = 1.0;
			double right = -1.0;
			double low = 1.0;
			double top = -1.0;
			for (double[][] one : strokes) {
				for (double[] place : one) {
					left = Math.min(left, place[0]);
					right = Math.max(right, place[0]);
					low = Math.min(low, place[1]);
					top = Math.max(top, place[1]);
				}
			}
			if (!strokes.isEmpty()) {
				middle[0] = (left + right) * 0.5;
				middle[1] = (low + top) * 0.5;
				// A small drawing grows too, but not a mere line to a giant.
				fill = Math.min(2.2, 0.9 / Math.max(0.05, 0.5 * Math.max(right - left, top - low)));
			}
		}

		private void add(List<double[]> places) {
			if (places.isEmpty()) {
				return;
			}
			if (places.size() == 1) {
				places.add(new double[] {places.getFirst()[0] + 0.04, places.getFirst()[1]});
			}
			// Cuts the corners twice, and keeps both ends.
			List<double[]> round = places;
			for (int pass = 0; pass < (length > 360 ? 1 : 2) && round.size() > 2; pass++) {
				List<double[]> next = new ArrayList<>();
				next.add(round.getFirst());
				for (int i = 0; i + 1 < round.size(); i++) {
					double[] first = round.get(i);
					double[] second = round.get(i + 1);
					next.add(new double[] {0.75 * first[0] + 0.25 * second[0], 0.75 * first[1] + 0.25 * second[1]});
					next.add(new double[] {0.25 * first[0] + 0.75 * second[0], 0.25 * first[1] + 0.75 * second[1]});
				}
				next.add(round.getLast());
				round = next;
			}
			strokes.add(round.toArray(double[][]::new));
		}

		/** From where it was painted (0) to the middle and as large as it can be (1). */
		private double x(double[] place, double centered) {
			return Mth.lerp(centered, place[0], (place[0] - middle[0]) * fill);
		}

		private double y(double[] place, double centered) {
			return Mth.lerp(centered, place[1], (place[1] - middle[1]) * fill);
		}

		private double lastX() {
			return strokes.isEmpty() ? 0.0 : strokes.getLast()[strokes.getLast().length - 1][0];
		}

		private double lastY() {
			return strokes.isEmpty() ? 0.0 : strokes.getLast()[strokes.getLast().length - 1][1];
		}

		@Nullable
		private double[] any() {
			return at(Math.random());
		}

		@Nullable
		private double[] at(double share) {
			if (strokes.isEmpty()) {
				return null;
			}
			double scaled = share * strokes.size();
			double[][] stroke = strokes.get((int) Math.min(strokes.size() - 1, scaled));
			return stroke[(int) ((scaled - Math.floor(scaled)) * (stroke.length - 1))];
		}

		private void draw(InkBrush brush, Frame frame, Vec3 center, double scale, double centered, double width, int layer) {
			int seed = 0;
			for (double[][] stroke : strokes) {
				Vec3[] way = new Vec3[stroke.length];
				for (int i = 0; i < way.length; i++) {
					way[i] = frame.at(center, x(stroke[i], centered), y(stroke[i], centered), scale);
				}
				brush.flatStroke(way, frame.ahead, width, InkBrush.INK, seed++, layer);
			}
		}
	}
}
