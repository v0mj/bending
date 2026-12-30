package com.elementalmod.client.bending;

import com.elementalmod.bending.BendingMotion;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.entity.RewindEntity;
import com.elementalmod.entity.ShadowDiveEntity;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.render.BendableLimb;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * Moves the bodies of benders. Lasting stances and short movements lie on top of each other as layers and
 * blend into the game's own animation. The same poses drive both arms in first person. The movements
 * themselves come from Blender, see BendingClip.
 */
public final class BendingAnimations {
	/** How much a stance fades in or out per tick, and a movement that another one replaces. */
	private static final float STANCE_FADE = 0.2f;
	private static final float REPLACED_FADE = 0.3f;
	/** How long the shot of another player takes to look fully grown. Only the player's own client knows. */
	private static final float OTHERS_CHARGE_TICKS = 34.0f;
	private static final float ELBOW = 4.0f;
	private static final float KNEE = 6.0f;
	/** From the elbow to the middle of the fist. */
	private static final float FIST = 4.6f;
	/** In first person: how far arms are raised, and how far to the side they are left as they are. */
	private static final float VIEW_LIFT = 0.42f;
	private static final float VIEW_SIDE = 0.35f;
	/** How far the hips of a sneaking player are from their usual place. */
	private static final Vector3f SNEAKING_HIPS = new Vector3f(0.0f, 1.5f, 4.5f);
	/** Pixels of the player model in a block. */
	private static final float PIXELS = 16.0f / 0.9375f;

	private static final String DRAGON_STANCE = "dragon_stance";

	private static final Map<Player, Bender> BENDERS = new HashMap<>();
	/** Where the player's own fists were drawn last in first person, the right one first, in the space of that view. */
	private static final Vector3f[] VIEW_FISTS = {new Vector3f(), new Vector3f()};

	private BendingAnimations() {
	}

	public static void init() {
		BendingClip.init();
	}

	public static void reset() {
		BENDERS.clear();
	}

	public static void play(Player player, BendingMotion motion) {
		Bender bender = BENDERS.computeIfAbsent(player, Bender::new);
		bender.charging = motion == BendingMotion.CHARGE;
		String clip = switch (motion) {
			// The run itself is a stance.
			case CHARGE, CHARGE_END, SOUND_BARRIER, LAVA_SURF, INK_SLIDE -> null;
			case SHOT -> "shot";
			case BIG_SHOT -> "big_shot";
			case UNDERTOW -> "undertow";
			case PRISON -> "prison";
			case SURF -> "surf";
			case OCTOPUS -> "octopus";
			case TENTACLES -> "tentacles";
			case GRAB -> "grab";
			case THROW -> "throw";
			case MIRROR -> "mirror";
			case FREEZE -> "freeze";
			case WHALE -> "whale";
			case TIDAL_WALL -> "tidal_wall";
			// The same push with both palms.
			case TIDAL_WALL_ROLL -> "big_shot";
			case HOMEWIND -> "homewind";
			case KITE -> "kite";
			case KITE_YANK -> "kite_yank";
			case WIND_TUNNEL -> "wind_tunnel";
			case WHIRLBALL -> "whirlball";
			case STORM_EYE -> "storm_eye";
			case STORM_EYE_THROW -> "storm_eye_throw";
			case BALLOON -> "balloon";
			case BALLOON_PRICK -> "balloon_prick";
			case DEAD_AIR -> "dead_air";
			case DEAD_AIR_PLANT -> "dead_air_plant";
			case PINBALL -> "pinball";
			case CLOUD_STEPS -> "cloud_steps";
			case CLOUD_STEP -> "cloud_step";
			case VACUUM -> "vacuum";
			case TORNADO -> "tornado";
			case CLOUD_DRAGON -> "cloud_dragon";
			case DRAGON_MOUNT -> "dragon_mount";
			case FIRE_JAB -> "fire_jab";
			case FIRE_CROSS -> "fire_cross";
			case FIRE_KICK -> "fire_kick";
			case DRAGON_BREATH -> "dragon_breath";
			case FIRE_WALL -> "fire_wall";
			case FIRE_WALL_BURST -> "fire_wall_burst";
			case FIRE_JETS -> "fire_jets";
			case LITTLE_SUN -> "little_sun";
			case BOULDER -> "boulder";
			case STONE_JAWS -> "stone_jaws";
			case BULWARK -> "bulwark";
			case BULWARK_KICK -> "bulwark_kick";
			case MOLE_DIVE -> "mole_dive";
			case MOLE_BURST -> "mole_burst";
			case TITAN_HAND -> "titan_hand";
			case HOT_POTATO -> "hot_potato";
			case FIREFLIES -> "fireflies";
			case FIREFLIES_SEND -> "fireflies_send";
			case PHOENIX -> "phoenix";
			case PHOENIX_DIVE -> "phoenix_dive";
			case PHOENIX_REBIRTH -> "phoenix_rebirth";
			case FIRE_WHIP -> "fire_whip";
			case FIRE_WHIP_YANK -> "fire_whip_yank";
			case FIRE_DANCE_CRACK -> "fire_dance_crack";
			case PUPPET -> "puppet";
			case PUPPET_WRING -> "puppet_wring";
			case HEARTSTOP -> "heartstop";
			case HEARTSTOP_FLING -> "heartstop_fling";
			case TRANSFUSION -> "transfusion";
			case RED_THORNS -> "red_thorns";
			case BLOOD_MOON -> "blood_moon";
			case BLOOD_MOON_POUR -> "blood_moon_pour";
			case THUNDERBOLT -> "thunderbolt";
			case THUNDERBOLT_SHOOT -> "thunderbolt_shoot";
			case FLASH -> "flash";
			case REDIRECT -> "redirect";
			case BALL_LIGHTNING -> "ball_lightning";
			case THUNDERSTORM -> "thunderstorm";
			case THUNDERSTORM_STRIKE -> "thunderstorm_strike";
			case SNAP -> "snap";
			case SHOUT -> "shout";
			case HUM -> "hum";
			case HUM_END -> "hum_end";
			case EARWORM -> "earworm";
			case GREAT_BELL -> "great_bell";
			case BELL_RING -> "bell_ring";
			case MAGMA_BOMB -> "magma_bomb";
			case OBSIDIAN -> "obsidian";
			case OBSIDIAN_BURST -> "obsidian_burst";
			case FLOOR_IS_LAVA -> "floor_is_lava";
			case FLOOR_HARDEN -> "floor_harden";
			case VOLCANO -> "volcano";
			case VOLCANO_ERUPT -> "volcano_erupt";
			case BRUSH_STROKE -> "brush_stroke";
			case BRUSH_SWEEP -> "brush_sweep";
			case PAPER_PUNCH -> "paper_punch";
			case INK_TIGER -> "ink_tiger";
			case PAPER_SCREEN -> "paper_screen";
			case PAPER_SCREEN_THROW -> "paper_screen_throw";
			case BLACKOUT -> "blackout";
			case CRANES -> "cranes";
			case CRANES_DIVE -> "cranes_dive";
			case INKWELL -> "inkwell";
			case INKWELL_DIVE -> "inkwell_dive";
			case INKWELL_RISE -> "inkwell_rise";
			case SEAL -> "seal";
			case SEAL_SLAM -> "seal_slam";
			case LIVING_PAINTING -> "living_painting";
			case PAINTING_FINISH -> "painting_finish";
			case LAUNCH_PAD -> "launch_pad";
			case FISSURE -> "fissure";
			case FISSURE_SHUT -> "fissure_shut";
			case STONE_ARMOR -> "stone_armor";
			case STONE_ARMOR_SHOOT -> "stone_armor_shoot";
			case GOLEM -> "golem";
			case SHADOW_CLAWS -> "shadow_claws";
			case SHADOW_SPIKES -> "shadow_spikes";
			case FADE -> "fade";
			case SHADOW_SINK -> "shadow_sink";
			case SHADOW_RISE -> "shadow_rise";
			case SHADOW_STEP -> "shadow_step";
			case SHADOW_HANDS -> "shadow_hands";
			case SHADOW_RIP -> "shadow_rip";
			case NIGHTFALL -> "nightfall";
			case SHADOW_GIANT -> "shadow_giant";
			case GIANT_RIGHT -> "giant_right";
			case GIANT_LEFT -> "giant_left";
			case SECOND_HAND -> "second_hand";
			case PAUSE -> "pause";
			case SLOW_ZONE -> "slow_zone";
			case SLOW_ZONE_END, TIME_RESUME -> "time_resume";
			case REWIND_END -> "rewind_end";
			case FAST_FORWARD -> "fast_forward";
			case CLOCK_FACE -> "clock_face";
			case PAST_SELF -> "past_self";
			case TIME_STOP -> "time_stop";
		};
		if (motion == BendingMotion.SHADOW_STEP) {
			ShadowStepEffect.start(player);
		}
		if (clip != null) {
			boolean onlyArms = WhirlballEffect.isRiding(player) && motion != BendingMotion.WHIRLBALL
					|| FireJetsEffect.isFlying(player) && motion != BendingMotion.FIRE_JETS || SoundBarrierEffect.isRunning(player)
					|| LavaSurfEffect.isSurfing(player) || InkSlideEffect.isSliding(player) || ClockRideEffect.isRiding(player) || CloudDragonEffect.isRiding(player) && motion != BendingMotion.DRAGON_MOUNT;
			bender.start(new Playing(BendingClip.get(clip), false, false, 0.0f, onlyArms, pauses(player, motion)));
		}
	}

	/** At which ticks a movement stands still, because the move it belongs to grows or takes longer. */
	private static IntPredicate pauses(Player player, BendingMotion motion) {
		return switch (motion) {
			case TIDAL_WALL -> age -> age == 16 && TidalWallEffect.isGrowing(player);
			// Low while the whale grows, and with the arms up until it is about to land.
			case WHALE -> age -> age == 12 && WhaleEffect.isGrowing(player) || age == 38 && WhaleEffect.ticksToLanding(player) > 10;
			case TORNADO -> age -> age == 13 && TornadoEffect.isGrowing(player);
			case CLOUD_DRAGON -> age -> age == 14 && CloudDragonEffect.isGrowing(player);
			case LITTLE_SUN -> age -> age == 12 && LittleSunEffect.isGrowing(player);
			case BOULDER -> age -> age == 5 && BoulderEffect.isGrowing(player);
			case MAGMA_BOMB -> age -> age == 5 && MagmaBombEffect.isGrowing(player);
			case VOLCANO -> age -> age == 13 && VolcanoEffect.isGrowing(player);
			case SEAL -> age -> age == 11 && SealEffect.isGrowing(player);
			case TITAN_HAND -> age -> age == 13 && TitanHandEffect.isGrowing(player);
			case PHOENIX -> age -> age == 13 && PhoenixEffect.isGrowing(player);
			case GOLEM -> age -> age == 13 && GolemEffect.isGrowing(player);
			default -> age -> false;
		};
	}

	/** The arm on the target's side whips out together with the arm of water. */
	static void lash(Entity owner, Vec3 toTarget) {
		if (owner instanceof Player player) {
			float direction = Mth.wrapDegrees((float) (Mth.atan2(-toTarget.x, toTarget.z) * Mth.RAD_TO_DEG) - player.getYRot());
			BENDERS.computeIfAbsent(player, Bender::new)
					.start(new Playing(BendingClip.get("lash"), true, direction < 0.0f, Math.abs(direction) * Mth.DEG_TO_RAD, false, age -> false));
		}
	}

	/** Whether a player's body is doing anything right now. */
	public static boolean isMoving(Player player) {
		Bender bender = BENDERS.get(player);
		return bender != null && !bender.isIdle();
	}

	public static void tick(Minecraft client) {
		if (client.level == null || client.isPaused()) {
			return;
		}
		for (Player player : client.level.players()) {
			if (OctopusEffect.isAround(player) || TentaclesEffect.isOn(player) || WaterSurfEffect.isSurfing(player)
					|| KiteEffect.isFlying(player) || WindTunnelEffect.isRiding(player) || WhirlballEffect.isRiding(player)
					|| StormEyeEffect.isAround(player) || isSteering(player)
					|| FireJetsEffect.isFlying(player) || CloudDragonEffect.isRiding(player) || DragonBreathEffect.isBreathing(player)
					|| FireDanceEffect.isDancing(player) || PuppetEffect.isLeading(player) || HeartstopEffect.isClutching(player)
					|| ThunderboltEffect.isGathering(player) || RedirectEffect.isWaiting(player)
					|| SnapEffect.isInhaling(player) || HumEffect.isHumming(player) || SoundBarrierEffect.isRunning(player)
					|| LavaSurfEffect.isSurfing(player) || ObsidianEffect.isInside(player)
					|| BrushStrokeEffect.isGathering(player) || PaperPunchEffect.isPainting(player) || InkSlideEffect.isSliding(player)
					|| ShadowClawsEffect.isGathering(player) || SecondHandEffect.isGathering(player) || ClockRideEffect.isRiding(player) || RewindEntity.isTurningBack(player)) {
				BENDERS.computeIfAbsent(player, Bender::new);
			}
		}
		BENDERS.values().removeIf(bender -> !bender.tick());
	}

	/** Whether a player leads a tornado or a dragon with the look. */
	private static boolean isSteering(Player player) {
		return TornadoEffect.isSteering(player) || CloudDragonEffect.isSteering(player);
	}

	/** 1 for someone whose legs are free: they stand still on the ground, surf on water, lava, ink or a clock, fly, run faster than sound, dive into it, ride the dragon or sit on a ball of air. 0 for someone who walks. */
	private static float standing(Player player, float partialTick) {
		if (WaterSurfEffect.isSurfing(player) || WindTunnelEffect.isRiding(player) || WhirlballEffect.isRiding(player)
				|| FireJetsEffect.isFlying(player) || CloudDragonEffect.isRiding(player) || SoundBarrierEffect.isRunning(player)
				|| player.getVehicle() instanceof MoleEntity || player.getVehicle() instanceof ShadowDiveEntity || LavaSurfEffect.isSurfing(player)
				|| InkSlideEffect.isSliding(player) || ClockRideEffect.isRiding(player) || RewindEntity.isTurningBack(player)) {
			return 1.0f;
		}
		if (!player.onGround() || player.isCrouching() || player.isPassenger() || player.isVisuallySwimming()) {
			return 0.0f;
		}
		return 1.0f - BendingClip.smooth(player.walkAnimation.speed(partialTick) * 2.5f);
	}

	/** How much the chest follows. Someone who walks leans less. */
	private static float chestShare(Player player, PlayerPose pose, float standing) {
		return player.isVisuallySwimming() || player.isFallFlying() ? 0.0f : pose.weight[PlayerPose.BODY] * (0.6f + 0.4f * standing);
	}

	private static Vector3f hips(Player player, PlayerPose pose, float standing) {
		return player.isCrouching() ? new Vector3f(SNEAKING_HIPS) : new Vector3f(pose.hips).mul(standing);
	}

	/**
	 * Runs after the game has posed the model, and before the sleeves copy the arms. Returns whether it
	 * changed anything.
	 */
	public static boolean pose(Entity entity, HumanoidModel<?> model, float age) {
		// The arm in first person is posed with an age of zero.
		float partialTick = age - entity.tickCount;
		PlayerPose pose = age == 0.0f ? null : sample(entity, partialTick);
		if (pose == null) {
			return false;
		}
		Player player = (Player) entity;
		float standing = standing(player, partialTick);
		float chest = chestShare(player, pose, standing);
		Vector3f hips = hips(player, pose, standing);
		float lookYaw = model.head.yRot;
		float lookPitch = model.head.xRot;

		move(model.body, pose, PlayerPose.BODY, hips, chest, chest, null);
		// The eyes stay on the target while the body turns.
		Quaternionf look = pose.rotation[PlayerPose.HEAD].mul(new Quaternionf().rotationZYX(0.0f, lookYaw, lookPitch), new Quaternionf());
		pose.rotation[PlayerPose.HEAD].set(WaterSurfEffect.headLevel(player).mul(FireJetsEffect.headLevel(player)).mul(SoundBarrierEffect.headLevel(player)).mul(CloudDragonEffect.headLevel(player)).mul(look));
		move(model.head, pose, PlayerPose.HEAD, hips, chest, pose.weight[PlayerPose.HEAD], null);
		model.hat.copyFrom(model.head);
		for (int part = PlayerPose.RIGHT_ARM; part <= PlayerPose.LEFT_ARM; part++) {
			ModelPart arm = part == PlayerPose.RIGHT_ARM ? model.rightArm : model.leftArm;
			Quaternionf aim = new Quaternionf().rotationZYX(0.0f, lookYaw * pose.aim[part], lookPitch * pose.aim[part]);
			move(arm, pose, part, hips, chest, pose.weight[part], aim);
			BendableLimb.set(arm, pose.bend[part] * pose.weight[part], ELBOW);
		}
		for (int part = PlayerPose.RIGHT_LEG; part <= PlayerPose.LEFT_LEG; part++) {
			ModelPart leg = part == PlayerPose.RIGHT_LEG ? model.rightLeg : model.leftLeg;
			float share = pose.weight[part] * standing;
			move(leg, pose, part, hips, share, share, null);
			BendableLimb.set(leg, pose.bend[part] * share, KNEE);
		}
		return true;
	}

	private static void move(ModelPart part, PlayerPose pose, int index, Vector3f hips, float placeShare, float turnShare, @Nullable Quaternionf first) {
		if (placeShare > 0.0f) {
			Vector3f place = new Vector3f(part.x, part.y, part.z).lerp(pose.position[index].add(hips, new Vector3f()), placeShare);
			part.setPos(place.x, place.y, place.z);
		}
		if (turnShare > 0.0f) {
			Quaternionf target = first == null ? pose.rotation[index] : first.mul(pose.rotation[index], new Quaternionf());
			setRotation(part, new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).slerp(target, turnShare));
		}
	}

	/**
	 * By hand, because Quaternionf.getEulerAnglesZYX has a wrong sign in the JOML version of the game.
	 * It twists everything that is turned far to the side.
	 */
	private static void setRotation(ModelPart part, Quaternionf turn) {
		Quaternionf q = turn.normalize();
		part.setRotation(
				(float) Mth.atan2(q.y * q.z + q.w * q.x, 0.5f - q.x * q.x - q.y * q.y),
				(float) Math.asin(Mth.clamp(-2.0f * (q.x * q.z - q.w * q.y), -1.0f, 1.0f)),
				(float) Mth.atan2(q.x * q.y + q.w * q.z, 0.5f - q.y * q.y - q.z * q.z));
	}

	/** Where a point on the back is while the body bends: to the right, up and ahead of the feet, in blocks. */
	static Vec3 onBack(Entity entity, float partialTick, double right, double up, double ahead) {
		PlayerPose pose = sample(entity, partialTick);
		if (pose == null) {
			return new Vec3(right, up, ahead);
		}
		Player player = (Player) entity;
		float standing = standing(player, partialTick);
		float chest = chestShare(player, pose, standing);
		Vector3f rest = new Vector3f((float) -right * PIXELS, 24.0f - (float) up * PIXELS, (float) -ahead * PIXELS);
		Vector3f moved = pose.rotation[PlayerPose.BODY].transform(rest, new Vector3f()).add(pose.position[PlayerPose.BODY]);
		if (!player.isCrouching()) {
			moved.add(hips(player, pose, standing));
		}
		Vector3f place = rest.lerp(moved, chest);
		return new Vec3(-place.x / PIXELS, (24.0f - place.y) / PIXELS, -place.z / PIXELS);
	}

	/** Where a fist is on the antler of the dragon: to the right, up and ahead of the feet, in blocks. */
	static Vec3 dragonGrip(Player player, float partialTick, boolean isRight) {
		PlayerPose pose = BendingClip.get(DRAGON_STANCE).pose(player.tickCount + partialTick);
		if (player.getMainArm() == HumanoidArm.LEFT) {
			pose = pose.mirrored();
		}
		int part = isRight ? PlayerPose.RIGHT_ARM : PlayerPose.LEFT_ARM;
		Vector3f fist = fist(pose.bend[part], isRight).rotate(pose.rotation[part]).add(pose.position[part]).add(pose.hips);
		return new Vec3(-fist.x / PIXELS, (24.0f - fist.y) / PIXELS, -fist.z / PIXELS);
	}

	/** Seen from the shoulder, in pixels. The arms of the model are beside their joints. */
	private static Vector3f fist(float bend, boolean isRight) {
		return new Vector3f(isRight ? -1.0f : 1.0f, FIST, 0.0f).rotateX(bend).add(0.0f, ELBOW, 0.0f);
	}

	/** In first person, in blocks: to the right, up and toward the eyes, in a view of 70 degrees. */
	static Vector3f viewFist(boolean isRight) {
		return VIEW_FISTS[isRight ? 0 : 1];
	}

	/** Draws both arms in first person. Returns false when the game should draw its own arm, which is at rest. */
	public static boolean renderFirstPerson(LocalPlayer player, PoseStack pose, MultiBufferSource.BufferSource buffers, int light, float partialTick) {
		if (MoleEntity.isUnder(player) || ShadowDiveEntity.isDiving(player)) {
			// The hands are busy digging, below the ground, or there are none.
			return true;
		}
		PlayerPose sample = BendingMode.isActive() && !player.isInvisible() ? sample(player, partialTick) : null;
		if (sample == null) {
			return false;
		}
		pose.pushPose();
		// Like the game does it: the arms lag a little behind the view.
		float pitchLag = player.getViewXRot(partialTick) - Mth.lerp(partialTick, player.xBobO, player.xBob);
		float yawLag = player.getViewYRot(partialTick) - Mth.lerp(partialTick, player.yBobO, player.yBob);
		pose.mulPose(Axis.XP.rotationDegrees(pitchLag * 0.1f));
		pose.mulPose(Axis.YP.rotationDegrees(yawLag * 0.1f));
		// A surfer stands side-on, but looks ahead.
		float turn = WaterSurfEffect.isSurfing(player)
				? Mth.wrapDegrees(player.getViewYRot(partialTick) - WaterSurfEffect.bodyYaw(player, partialTick)) * Mth.DEG_TO_RAD : 0.0f;
		drawArm(player, pose, buffers, light, sample, PlayerPose.RIGHT_ARM, turn);
		drawArm(player, pose, buffers, light, sample, PlayerPose.LEFT_ARM, turn);
		pose.popPose();
		buffers.endBatch();
		return true;
	}

	private static void drawArm(LocalPlayer player, PoseStack pose, MultiBufferSource buffers, int light, PlayerPose sample, int part, float turn) {
		boolean isRight = part == PlayerPose.RIGHT_ARM;
		float side = isRight ? 1.0f : -1.0f;
		float weight = sample.weight[part];
		boolean main = (player.getMainArm() == HumanoidArm.RIGHT) == isRight;
		if (weight == 0.0f && !main) {
			return;
		}
		Quaternionf toView = new Quaternionf().rotationY(-turn);
		// How far the movement takes the shoulder along. The model is upside down in the space of the camera.
		Vector3f shift = toView.transform(new Vector3f(sample.position[part]).add(sample.hips).sub(-5.0f * side, 2.0f, 0.0f)).mul(0.45f / 16.0f);
		// Real shoulders would be so close to the eyes that the arms look like planks, so these are lower and further ahead.
		Vector3f position = new Vector3f(
				side * 0.4f + Mth.clamp(-shift.x, -0.12f, 0.12f), -0.48f + Mth.clamp(-shift.y, -0.12f, 0.0f), -0.54f + Mth.clamp(shift.z, -0.12f, 0.08f));
		Quaternionf rotation = new Quaternionf().rotationZ(Mth.PI).mul(toView).mul(sample.rotation[part]);
		float bend = sample.bend[part];
		bringIntoView(rotation, bend, side);
		float size = Mth.lerp(weight, 1.0f, 0.8f);
		fist(bend, isRight).mul(size / 16.0f, 1.0f / 16.0f, size / 16.0f).rotate(rotation).add(position, VIEW_FISTS[isRight ? 0 : 1]);
		if (weight < 1.0f) {
			// The other hand has no resting place in the view. It comes from below.
			Matrix4f rest = main ? restingArm(side) : new Matrix4f().translate(side * 0.6f, -1.2f, -0.4f).rotate(rotation);
			position = rest.getTranslation(new Vector3f()).lerp(position, weight);
			rotation = rest.getNormalizedRotation(new Quaternionf()).slerp(rotation, weight);
			bend *= weight;
		}

		PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(player);
		PlayerModel<AbstractClientPlayer> model = renderer.getModel();
		ModelPart arm = isRight ? model.rightArm : model.leftArm;
		ModelPart sleeve = isRight ? model.rightSleeve : model.leftSleeve;
		pose.pushPose();
		pose.translate(position.x, position.y, position.z);
		pose.mulPose(rotation);
		pose.scale(size, 1.0f, size);
		drawPart(arm, bend, pose, buffers, RenderType.entitySolid(player.getSkin().texture()), light);
		if (player.isModelPartShown(isRight ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE)) {
			drawPart(sleeve, bend, pose, buffers, RenderType.entityTranslucent(player.getSkin().texture()), light);
		}
		BendableLimb.set(arm, bend, ELBOW);
		StoneArmorEffect.drawFirstPerson(player, arm, isRight, pose, buffers);
		// Third person draws the same model, and would show this elbow for as long as nothing else moves it.
		BendableLimb.set(arm, 0.0f, ELBOW);
		pose.popPose();
	}

	/** The view is narrower than the reach of the arms. Raises them a little and folds wide ones inward. */
	private static void bringIntoView(Quaternionf rotation, float bend, float side) {
		Vector3f hand = new Vector3f(0.0f, 6.0f, 0.0f).rotateX(bend).add(0.0f, ELBOW, 0.0f).rotate(rotation);
		float out = (float) Mth.atan2(hand.x * side, -hand.z);
		float tooFar = Math.max(0.0f, out - VIEW_SIDE);
		// An arm that points backward stays out of the view.
		float share = 1.0f - BendingClip.smooth((out - Mth.HALF_PI) / 0.6f);
		rotation.rotateLocalY(side * tooFar * 0.6f * share).rotateLocalX(VIEW_LIFT);
	}

	private static void drawPart(ModelPart part, float bend, PoseStack pose, MultiBufferSource buffers, RenderType type, int light) {
		PartPose before = part.storePose();
		boolean visible = part.visible;
		part.loadPose(PartPose.ZERO);
		part.visible = true;
		BendableLimb.set(part, bend, ELBOW);
		part.render(pose, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
		part.visible = visible;
		part.loadPose(before);
	}

	/** Where the game itself holds an empty hand, so that a movement starts from there and ends there. */
	private static Matrix4f restingArm(float side) {
		return new Matrix4f().translate(side * 0.64f, -0.6f, -0.72f).rotateY(side * 45.0f * Mth.DEG_TO_RAD)
				.translate(-side, 3.6f, 3.5f).rotateZ(side * 120.0f * Mth.DEG_TO_RAD).rotateX(200.0f * Mth.DEG_TO_RAD)
				.rotateY(side * -135.0f * Mth.DEG_TO_RAD).translate(side * 5.6f, 0.0f, 0.0f)
				.translate(side * -5.0f / 16.0f, 2.0f / 16.0f, 0.0f).rotateZ(side * 0.1f);
	}

	@Nullable
	private static PlayerPose sample(Entity entity, float partialTick) {
		if (!(entity instanceof Player player) || player.isSleeping()
				// The figure in the inventory screen keeps its normal pose.
				|| Minecraft.getInstance().screen instanceof EffectRenderingInventoryScreen<?>) {
			return null;
		}
		Bender bender = BENDERS.get(player);
		return bender == null ? null : bender.sample(partialTick);
	}

	/** A movement that is going on. */
	private static final class Playing {
		private final BendingClip clip;
		/** Belongs to the side of a target, not to the stronger hand. */
		private final boolean sided;
		private final boolean mirrored;
		/** Radians from straight ahead, for a movement toward a target beside the player. */
		private final float direction;
		/** The player sits on a ball of air or flies, and goes on doing so. */
		private final boolean onlyArms;
		private final IntPredicate pauses;
		private boolean paused;
		private int age;
		private float left = 1.0f;
		private float oldLeft = 1.0f;
		private boolean replaced;

		private Playing(BendingClip clip, boolean sided, boolean mirrored, float direction, boolean onlyArms, IntPredicate pauses) {
			this.clip = clip;
			this.sided = sided;
			this.mirrored = mirrored;
			this.direction = direction;
			this.onlyArms = onlyArms;
			this.pauses = pauses;
		}

		private boolean tick() {
			if (!paused) {
				age++;
			}
			paused = pauses.test(age);
			oldLeft = left;
			if (replaced) {
				left = Math.max(0.0f, left - REPLACED_FADE);
			}
			return age < clip.length() && oldLeft > 0.0f;
		}

		private void addTo(PlayerPose sample, float partialTick) {
			float ticks = paused ? age : age + partialTick;
			PlayerPose pose = onlyArms ? clip.pose(ticks).onlyArms() : clip.pose(ticks);
			if (direction != 0.0f) {
				pose.rotation[PlayerPose.RIGHT_ARM].premul(new Quaternionf().rotationY(direction));
			}
			sample.add(mirrored ? pose.mirrored() : pose, clip.weight(ticks) * Mth.lerp(partialTick, oldLeft, left));
		}
	}

	private static final class Bender {
		private static final int CHARGE = 0;
		private static final int OCTOPUS = 1;
		private static final int TENTACLES = 2;
		private static final int HOLDING = 3;
		private static final int SURFING = 4;
		private static final int KITING = 5;
		private static final int STREAMING = 6;
		private static final int BALLING = 7;
		private static final int WHIRLING = 8;
		private static final int STEERING = 9;
		private static final int BREATHING = 10;
		private static final int FLYING = 11;
		private static final int RIDING = 12;
		private static final int DANCING = 13;
		private static final int LEADING = 14;
		private static final int CLUTCHING = 15;
		private static final int GATHERING = 16;
		private static final int WAITING = 17;
		private static final int INHALING = 18;
		private static final int HUMMING = 19;
		private static final int RUNNING = 20;
		private static final int LAVA_SURFING = 21;
		private static final int ENCLOSED = 22;
		private static final int INK_GATHERING = 23;
		private static final int SLIDING = 24;
		private static final int PAINTING = 25;
		private static final int CLAWING = 26;
		private static final int WINDING = 27;
		private static final int CLOCK_RIDING = 28;
		private static final int TURNING_BACK = 29;
		private static final int STANCES = 30;

		private final Player player;
		private final List<Playing> playing = new ArrayList<>();
		private final float[] stance = new float[STANCES];
		private final float[] oldStance = new float[STANCES];
		private boolean charging;
		private float chargedTicks;

		private Bender(Player player) {
			this.player = player;
		}

		private void start(Playing next) {
			playing.forEach(before -> before.replaced = true);
			playing.add(next);
		}

		private boolean isIdle() {
			float total = 0.0f;
			for (int i = 0; i < STANCES; i++) {
				total += stance[i] + oldStance[i];
			}
			return playing.isEmpty() && !charging && total == 0.0f;
		}

		/** Returns false when there is nothing left to show. */
		private boolean tick() {
			playing.removeIf(one -> !one.tick());
			chargedTicks = charging ? chargedTicks + 1 : 0;
			fade(CHARGE, charging, 0.3f);
			fade(OCTOPUS, OctopusEffect.isAround(player), STANCE_FADE);
			fade(TENTACLES, TentaclesEffect.isOn(player), STANCE_FADE);
			fade(HOLDING, TentaclesEffect.isHolding(player), STANCE_FADE);
			// At once, or the rider would sit like in a boat at first.
			fade(SURFING, WaterSurfEffect.isSurfing(player), 1.0f);
			fade(BALLING, WhirlballEffect.isRiding(player), 1.0f);
			fade(KITING, KiteEffect.isFlying(player), STANCE_FADE);
			fade(STREAMING, WindTunnelEffect.isRiding(player), STANCE_FADE);
			fade(WHIRLING, StormEyeEffect.isAround(player), STANCE_FADE);
			fade(STEERING, isSteering(player), STANCE_FADE);
			fade(BREATHING, DragonBreathEffect.isBreathing(player), STANCE_FADE);
			fade(DANCING, FireDanceEffect.isDancing(player), 0.4f);
			fade(LEADING, PuppetEffect.isLeading(player), STANCE_FADE);
			fade(CLUTCHING, HeartstopEffect.isClutching(player), STANCE_FADE);
			fade(GATHERING, ThunderboltEffect.isGathering(player), STANCE_FADE);
			fade(WAITING, RedirectEffect.isWaiting(player), 0.35f);
			fade(INHALING, SnapEffect.isInhaling(player), STANCE_FADE);
			fade(HUMMING, HumEffect.isHumming(player), STANCE_FADE);
			fade(RUNNING, SoundBarrierEffect.isRunning(player), 1.0f);
			fade(LAVA_SURFING, LavaSurfEffect.isSurfing(player), 1.0f);
			fade(ENCLOSED, ObsidianEffect.isInside(player), STANCE_FADE);
			fade(INK_GATHERING, BrushStrokeEffect.isGathering(player), STANCE_FADE);
			fade(PAINTING, PaperPunchEffect.isPainting(player), 0.34f);
			fade(SLIDING, InkSlideEffect.isSliding(player), 1.0f);
			fade(CLOCK_RIDING, ClockRideEffect.isRiding(player), 1.0f);
			fade(CLAWING, ShadowClawsEffect.isGathering(player), 0.34f);
			fade(WINDING, SecondHandEffect.isGathering(player), 0.34f);
			fade(TURNING_BACK, RewindEntity.isTurningBack(player), 0.34f);
			fade(FLYING, FireJetsEffect.isFlying(player), 1.0f);
			fade(RIDING, CloudDragonEffect.isRiding(player), 1.0f);
			if (!isIdle() && (!player.isPassenger() || WhirlballEffect.isRiding(player) || FireJetsEffect.isFlying(player) || SoundBarrierEffect.isRunning(player)
					|| LavaSurfEffect.isSurfing(player) || InkSlideEffect.isSliding(player) || ClockRideEffect.isRiding(player))) {
				// The game lets the body lag behind the view, but a move must point at its target.
				player.yBodyRot += Mth.wrapDegrees(player.getYHeadRot() - player.yBodyRot) * 0.5f;
			} else if (CloudDragonEffect.isRiding(player)) {
				// Ahead with the dragon, and only the head looks around.
				player.yBodyRot += Mth.wrapDegrees(CloudDragonEffect.heading(player) - player.yBodyRot);
			}
			return !player.isRemoved() && !isIdle();
		}

		private void fade(int which, boolean on, float step) {
			oldStance[which] = stance[which];
			stance[which] = Mth.clamp(stance[which] + (on ? step : -step), 0.0f, 1.0f);
			if (step == 1.0f) {
				oldStance[which] = stance[which];
			}
		}

		private void addStance(PlayerPose sample, int which, String clip, float ticks, float partialTick) {
			float share = BendingClip.smooth(Mth.lerp(partialTick, oldStance[which], stance[which]));
			if (share > 0.0f) {
				PlayerPose pose = BendingClip.get(clip).pose(ticks);
				boolean onlyArms = (which == WHIRLING || which == STEERING || which == BREATHING || which >= DANCING && which != RUNNING && which != LAVA_SURFING && which != SLIDING && which != CLOCK_RIDING) && isCarried();
				sample.add(onlyArms ? pose.onlyArms() : pose, share);
			}
		}

		/** Whoever sits, flies or rides goes on doing so, and only the arms are free for a move. */
		private boolean isCarried() {
			return stance[BALLING] + stance[FLYING] + stance[RIDING] + stance[RUNNING] + stance[LAVA_SURFING] + stance[SLIDING] + stance[CLOCK_RIDING] > 0.0f;
		}

		private PlayerPose sample(float partialTick) {
			float ticks = player.tickCount + partialTick;
			PlayerPose sample = new PlayerPose();
			addStance(sample, SURFING, "surf_stance", ticks, partialTick);
			addStance(sample, BALLING, "whirlball_stance", ticks, partialTick);
			addStance(sample, FLYING, "jets_stance", ticks, partialTick);
			addStance(sample, RIDING, DRAGON_STANCE, ticks, partialTick);
			addStance(sample, RUNNING, "barrier_run", SoundBarrierEffect.stride(player, partialTick), partialTick);
			addStance(sample, LAVA_SURFING, "lava_surf_stance", ticks, partialTick);
			addStance(sample, SLIDING, "ink_slide_stance", ticks, partialTick);
			addStance(sample, CLOCK_RIDING, "clock_ride_stance", ticks, partialTick);
			addStance(sample, CLAWING, "shadow_claws_stance", ticks, partialTick);
			addStance(sample, WINDING, "second_hand_stance", ticks, partialTick);
			addStance(sample, TURNING_BACK, "rewind_stance", ticks, partialTick);
			addStance(sample, ENCLOSED, "obsidian_stance", ticks, partialTick);
			addStance(sample, HUMMING, "hum_stance", ticks, partialTick);
			addStance(sample, INHALING, "shout_stance", ticks, partialTick);
			addStance(sample, INK_GATHERING, "brush_stance", ticks, partialTick);
			addStance(sample, PAINTING, "paper_stance", ticks, partialTick);
			addStance(sample, BREATHING, "breath_stance", ticks, partialTick);
			addStance(sample, STEERING, "steer_stance", ticks, partialTick);
			addStance(sample, LEADING, "puppet_stance", ticks, partialTick);
			addStance(sample, CLUTCHING, "heartstop_stance", ticks, partialTick);
			addStance(sample, GATHERING, "thunderbolt_stance", ticks, partialTick);
			addStance(sample, WAITING, "redirect_stance", ticks, partialTick);
			addStance(sample, DANCING, "fire_dance_stance", ticks, partialTick);
			addStance(sample, WHIRLING, "storm_eye_stance", ticks, partialTick);
			addStance(sample, OCTOPUS, "octopus_stance", ticks, partialTick);
			addStance(sample, TENTACLES, "tentacles_stance", ticks, partialTick);
			addStance(sample, HOLDING, "holding_stance", ticks, partialTick);
			addStance(sample, KITING, "kite_stance", ticks, partialTick);
			addStance(sample, STREAMING, "stream_stance", ticks, partialTick);
			float held = BendingClip.smooth(Mth.lerp(partialTick, oldStance[CHARGE], stance[CHARGE]));
			if (held > 0.0f) {
				float grown = player == Minecraft.getInstance().player ? Math.max(0.0f, ElementalModClient.charge())
						: Math.min(1.0f, (chargedTicks + partialTick) / OTHERS_CHARGE_TICKS);
				PlayerPose charge = BendingClip.get("charge_small").pose(ticks);
				charge.add(BendingClip.get("charge_big").pose(ticks), grown);
				sample.add(isCarried() ? charge.onlyArms() : charge, held);
			}
			playing.stream().filter(one -> !one.sided).forEach(one -> one.addTo(sample, partialTick));
			// Every surfer is turned to the same side, left-handed or not.
			boolean mirrored = player.getMainArm() == HumanoidArm.LEFT && !WaterSurfEffect.isSurfing(player);
			PlayerPose handed = mirrored ? sample.mirrored() : sample;
			playing.stream().filter(one -> one.sided).forEach(one -> one.addTo(handed, partialTick));
			return handed;
		}
	}
}
