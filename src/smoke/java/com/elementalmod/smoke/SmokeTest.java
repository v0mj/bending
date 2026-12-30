package com.elementalmod.smoke;

import com.elementalmod.bending.Time;
import com.elementalmod.entity.FadeEntity;
import com.elementalmod.entity.ShadowDiveEntity;
import com.elementalmod.entity.NightfallEntity;
import com.elementalmod.entity.ShadowGiantEntity;
import net.minecraft.world.entity.animal.Pig;
import com.elementalmod.ElementalMod;
import com.elementalmod.ability.Abilities;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.SubBending;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingData;
import com.elementalmod.bending.BendingManager;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Heat;
import com.elementalmod.bending.Ink;
import com.elementalmod.bending.Skill;
import com.elementalmod.bending.Soaked;
import com.elementalmod.client.ElementalModClient;
import com.elementalmod.client.bending.BendingAnimations;
import com.elementalmod.client.bending.BendingMode;
import com.elementalmod.client.bending.PaperPunchEffect;
import com.elementalmod.client.render.BendableLimb;
import com.elementalmod.client.render.WorldFilter;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import com.elementalmod.client.bending.Silence;
import com.elementalmod.client.hud.SkillTreeScreen;
import com.elementalmod.entity.BalloonEntity;
import com.elementalmod.entity.CloudDragonEntity;
import com.elementalmod.entity.CloudEntity;
import com.elementalmod.entity.CloudStepsEntity;
import com.elementalmod.entity.DeadAirEntity;
import com.elementalmod.entity.EarwormEntity;
import com.elementalmod.entity.DragonBreathEntity;
import com.elementalmod.entity.BulwarkEntity;
import com.elementalmod.entity.FissureEntity;
import com.elementalmod.entity.GolemEntity;
import com.elementalmod.entity.StoneArmorEntity;
import com.elementalmod.entity.FireJetsEntity;
import com.elementalmod.entity.StoneJawsEntity;
import com.elementalmod.entity.MoleEntity;
import com.elementalmod.entity.FireWallEntity;
import com.elementalmod.entity.FireDanceEntity;
import com.elementalmod.entity.FireWhipEntity;
import com.elementalmod.entity.HeartstopEntity;
import com.elementalmod.entity.HumEntity;
import com.elementalmod.entity.SoundBarrierEntity;
import com.elementalmod.entity.PuppetEntity;
import com.elementalmod.entity.MagmaBombEntity;
import com.elementalmod.entity.MirrorEntity;
import com.elementalmod.entity.CranesEntity;
import com.elementalmod.entity.InkBlotEntity;
import com.elementalmod.entity.InkTigerEntity;
import com.elementalmod.entity.InkwellEntity;
import com.elementalmod.entity.ObsidianEntity;
import com.elementalmod.entity.PaperPunchEntity;
import com.elementalmod.entity.PaperScreenEntity;
import com.elementalmod.entity.VolcanoEntity;
import com.elementalmod.entity.OctopusEntity;
import com.elementalmod.entity.StormEyeEntity;
import com.elementalmod.entity.TentaclesEntity;
import com.elementalmod.entity.TidalWallEntity;
import com.elementalmod.entity.TornadoEntity;
import com.elementalmod.entity.WindTunnelEntity;
import com.elementalmod.entity.VineGrabEntity;
import com.elementalmod.entity.WaterShotEntity;
import com.elementalmod.entity.WaterSurfEntity;
import com.elementalmod.entity.WhaleEntity;
import com.elementalmod.entity.WhirlballEntity;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.JsonOps;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.stream.StreamSupport;

/** Plays the real game: presses the real keys, checks the result, takes screenshots and quits. */
public class SmokeTest implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("smoke");
	private static final int TIMEOUT_TICKS = 16600;
	private static final long LONGEST_WAIT_NANOS = 400_000_000L;
	/** Where to stop, to look at a single scene again. */
	private static final int END_TICK = Integer.parseInt(System.getenv().getOrDefault("ELEMENTAL_SMOKE_TO", "0"));
	/** Set the variable to the first tick of a scene on the lake to play only that scene and the ones after it. */
	private static final int START_TICK = Integer.parseInt(System.getenv().getOrDefault("ELEMENTAL_SMOKE_FROM", "0"));
	/** Starting here records every body movement, a picture per tick, instead of testing the moves. */
	private static final int REEL_TICK = 2000;
	/** Starting here films the moves of wind for a video. */
	private static final int FILM_TICK = 13300;
	/** The last four moves of fire and of earth. */
	private static final int LAST_SLOTS_TICK = 6190;
	/** Fire Dance and blood bending. */
	private static final int DANCE_AND_BLOOD_TICK = 7774;
	private static final int SOUND_TICK = 9340;
	private static final int LAVA_TICK = 10700;
	private static final int INK_TICK = 11900;
	private static final int SHADOW_TICK = 13100;
	private static final int TIME_TICK = 14210;
	/** The scenes with wind. */
	private static final int WIND_TICK = 1470;
	/** Mirror, Tidal Wall and Whale, right after the wind. */
	private static final int NEW_WATER_TICK = 2870;
	/** The five moves that fill the slots of wind. */
	private static final int NEW_WIND_TICK = 3440;
	/** The first five moves of fire, and its skill tree. */
	private static final int FIRE_TICK = 4210;
	/** The first five moves of earth, and its skill tree. */
	private static final int EARTH_TICK = 5260;
	private static final double FLOOR_Y = -60.0;
	/** Ground level around the lake, and the z of its near shore. */
	private static final int LAKE_Y = -49;
	private static final int LAKE_Z = 30;

	private final List<String> failures = new CopyOnWriteArrayList<>();
	private final Map<Integer, Runnable> script = new TreeMap<>();
	private Minecraft client;
	private int totalTicks;
	private int worldTicks = -1;
	/** Both sides count their ticks, so that neither runs ahead when the computer is busy. */
	private volatile int clientSteps;
	private volatile int serverSteps;
	private volatile boolean paced;
	private boolean creatingWorld;
	private boolean skipping;
	private Cow target;
	private Villager victim;
	private Cow dummy;
	private Mob hunter;
	private final List<Husk> husks = new CopyOnWriteArrayList<>();

	@Override
	public void onInitializeClient() {
		at(10, () -> onServer(this::setUpScene));

		at(12, () -> {
			if (START_TICK > 0) {
				onServer(this::digLake);
				key(GLFW.GLFW_KEY_R);
				skipping = true;
				worldTicks = -40;
			}
		});

		// Bending off: number keys and the wheel must work as always.
		at(30, () -> {
			check(!BendingMode.isActive(), "bending mode should start off");
			key(GLFW.GLFW_KEY_3);
		});
		at(32, () -> {
			check(hotbarSlot() == 2, "with bending off, key 3 should pick hotbar slot 3");
			check(ElementalModClient.bending().water() == BendingData.MAX_WATER, "with bending off, keys must not cast");
			scroll(-1);
		});
		at(34, () -> {
			check(hotbarSlot() == 3, "with bending off, the wheel should move the hotbar");
			screenshot("1_off");
			key(GLFW.GLFW_KEY_R);
		});

		// The change between the two.
		at(40, () -> screenshot("2_switching_a"));
		at(42, () -> screenshot("2_switching_b"));
		at(60, () -> {
			check(BendingMode.isActive(), "R should turn bending mode on");
			screenshot("3_on");
			// Two presses at once: the cooldown must swallow the second.
			key(GLFW.GLFW_KEY_1);
			key(GLFW.GLFW_KEY_1);
		});
		at(63, () -> screenshot("4_cast"));
		at(66, () -> {
			screenshot("5_cooldown");
			scroll(-1);
		});
		at(68, () -> {
			check(BendingMode.selected() == 1, "in bending mode the wheel should select the next move");
			scroll(1);
		});
		at(70, () -> {
			check(hotbarSlot() == 3, "in bending mode the hotbar slot must not change");
		});
		// Late enough for the shot to land, also when the game stutters after its start.
		at(78, () -> onServer(() -> checkCow(1)));

		// Left click casts the selected move and must not punch or mine. Right click must not place the block.
		at(80, () -> click(GLFW.GLFW_MOUSE_BUTTON_LEFT));
		at(90, () -> {
			onServer(() -> {
				checkCow(2);
				// Not enough for the wall on the right button, which would stand in the way of the next scenes.
				setWater(4);
			});
			click(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		});
		at(95, () -> onServer(() -> check(player().getMainHandItem().getCount() == 64,
				"in bending mode, right click must not use the held block")));

		// Too little water.
		at(100, () -> onServer(() -> BendingManager.set(player(), BendingManager.get(player()).withWater(4))));
		at(125, () -> key(GLFW.GLFW_KEY_1));
		at(128, () -> {
			check(ElementalModClient.hasMeter(Element.WATER), "away from water the meter should count");
			check(ElementalModClient.bending().water() < 10, "a move must not cast without enough water");
			screenshot("6_too_low");
		});

		// The same HUD at another GUI scale.
		at(135, () -> {
			onServer(() -> setWater(14));
			setGuiScale(3);
		});
		at(138, () -> hold(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_1), true));
		at(160, () -> {
			float charge = ElementalModClient.charge();
			check(charge > 0.05f && charge < 0.5f, "too little water should stop the growth early, got " + charge);
			hold(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_1), false);
			onServer(() -> setWater(60));
		});
		at(165, () -> {
			screenshot("7_scale_3");
			setGuiScale(2);
			key(GLFW.GLFW_KEY_R);
		});

		// Off again: everything is back.
		at(185, () -> {
			check(!BendingMode.isActive(), "R should turn bending mode off");
			key(GLFW.GLFW_KEY_1);
		});
		at(188, () -> {
			check(hotbarSlot() == 0, "after bending, key 1 should pick hotbar slot 1 again");
			screenshot("8_off_again");
		});
		// Recharging without water nearby.
		at(192, () -> {
			onServer(() -> setWater(20));
			key(GLFW.GLFW_KEY_R);
		});
		// The ball in the hand, while it forms.
		for (int step = 0; step < 6; step++) {
			String name = "30_form_" + step;
			at(195 + 3 * step, () -> screenshot(name));
		}
		at(212, () -> screenshot("9_dry_b"));

		// Recharging from a pond, in front of and then behind the player.
		at(214, () -> onServer(() -> {
			digPond();
			setWater(20);
		}));
		at(217, () -> screenshot("10_orb_leaving_a"));
		at(220, () -> screenshot("10_orb_leaving_b"));
		at(222, () -> screenshot("10_orb_leaving_c"));
		at(224, () -> screenshot("10_stream_rising"));
		at(236, () -> {
			screenshot("10_stream");
			onServer(() -> {
				int water = BendingManager.get(player()).water();
				check(water >= 26, "a pond nearby should refill about 6 water per second, got from 20 to " + water);
				check(BendingManager.isFree(player(), Element.WATER), "near the pond, water should be free");
				// The rest is at night, to see whether the water stays readable.
				player().serverLevel().setDayTime(18000);
				player().teleportTo(player().serverLevel(), 0.5, FLOOR_Y, 0.5, 170.0f, 5.0f);
			});
		});
		at(246, () -> {
			screenshot("11_stream_from_behind");
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		at(252, () -> {
			screenshot("12_third_person");
			onServer(() -> setWater(BendingData.MAX_WATER));
		});
		at(258, () -> screenshot("13_draining"));
		at(275, () -> screenshot("14_done"));

		// Undertow: vines drag a villager from the shore of a deep lake and hold it under.
		at(280, () -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			onServer(this::digLake);
		});
		at(305, () -> key(GLFW.GLFW_KEY_2));
		at(308, () -> onServer(() -> {
			check(BendingManager.get(player()).water() == BendingData.MAX_WATER, "without a target, Undertow must cost nothing");
			spawnVictim();
		}));
		at(320, () -> key(GLFW.GLFW_KEY_2));
		at(325, () -> screenshot("20_vines_rise"));
		at(328, () -> screenshot("21_grabbed"));
		at(331, () -> screenshot("22_dragged"));
		at(334, () -> screenshot("23_splash_a"));
		at(337, () -> screenshot("23_splash_b"));
		at(339, () -> screenshot("23_splash_c"));
		at(342, () -> screenshot("23_splash_d"));
		at(344, () -> onServer(() -> {
			check(victim.getHealth() < victim.getMaxHealth(), "the vines should hurt the target");
			player().teleportTo(player().serverLevel(), 0.5, LAKE_Y - 4.6, LAKE_Z + 9.5, 180.0f, 0.0f);
		}));
		at(352, () -> screenshot("24_under"));
		at(364, () -> screenshot("25_held"));
		at(376, () -> {
			screenshot("26_held_b");
			onServer(() -> {
				check(victim.isUnderWater(), "the target should be held under water, is at " + victim.position());
				check(victim.getAirSupply() < victim.getMaxAirSupply() / 2, "the target should be losing air fast, has " + victim.getAirSupply());
			});
		});
		at(415, () -> screenshot("27_letting_go"));
		at(430, () -> onServer(() -> check(player().serverLevel().getEntitiesOfClass(VineGrabEntity.class,
				player().getBoundingBox().inflate(40)).isEmpty(), "the vines should be gone afterwards")));

		// The same move on a target that is already swimming, once the cooldown is over.
		// Early enough that the lake no longer counts as near.
		at(424, () -> onServer(() -> player().teleportTo(player().serverLevel(), 2.5, LAKE_Y, LAKE_Z - 7.5, 12.0f, 8.0f)));
		// Meanwhile, holding Water Shot grows it: first with plenty of water, then with too little.
		at(438, () -> onServer(this::spawnDummy));
		at(446, () -> hold(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_1), true));
		for (int step = 0; step < 5; step++) {
			String name = "50_grow_" + step;
			at(451 + 7 * step, () -> screenshot(name));
		}
		at(487, () -> {
			screenshot("50_grow_full");
			check(ElementalModClient.charge() == 1.0f, "holding should grow the shot fully, got " + ElementalModClient.charge());
			int water = ElementalModClient.bending().water();
			check(water >= 60 && water <= 74, "a full shot should cost 40 water minus the refill, left are " + water);
			hold(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_1), false);
		});
		for (int step = 0; step < 6; step++) {
			String name = "51_fly_" + step;
			at(488 + step, () -> screenshot(name));
		}
		at(502, () -> {
			check(ElementalModClient.charge() < 0.0f, "nothing should be growing after the release");
			onServer(() -> {
				check(dummy.getHealth() == 88.0f, "a full shot should deal 12 damage, left are " + dummy.getHealth());
				dummy.setHealth(100.0f);
				setWater(14);
			});
		});
		at(504, () -> hold(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_1), true));
		at(530, () -> {
			float charge = ElementalModClient.charge();
			check(charge > 0.05f && charge < 0.5f, "too little water should stop the growth early, got " + charge);
			hold(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_1), false);
		});
		at(543, () -> onServer(() -> {
			check(dummy.getHealth() < 96.0f && dummy.getHealth() > 91.0f, "a half grown shot should deal 4 to 9 damage, left are " + dummy.getHealth());
			dummy.discard();
			setWater(BendingData.MAX_WATER);
		}));

		at(550, () -> onServer(() -> {
			player().teleportTo(player().serverLevel(), 0.5, LAKE_Y - 4.6, LAKE_Z + 9.5, 180.0f, 0.0f);
			spawnVictim();
			victim.moveTo(0.5, LAKE_Y - 4.0, LAKE_Z + 3.5, 0.0f, 0.0f);
		}));
		at(556, () -> key(GLFW.GLFW_KEY_2));
		at(561, () -> screenshot("40_swimmer_a"));
		at(565, () -> screenshot("41_swimmer_b"));
		at(572, () -> screenshot("42_swimmer_c"));
		at(590, () -> {
			screenshot("43_swimmer_d");
			onServer(() -> {
				check(victim.getHealth() < victim.getMaxHealth(), "the vines should hurt a swimming target");
				check(victim.getY() < LAKE_Y - 5.0, "the vines should hold a swimmer near the floor, it is at " + victim.position());
			});
		});
		// Holding the left mouse button does the same, seen from the front.
		at(594, () -> {
			onServer(this::spawnDummy);
			scroll(1);
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		at(602, () -> {
			check(BendingMode.selected() == 0, "the wheel should go back to Water Shot");
			hold(InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_LEFT), true);
		});
		at(622, () -> screenshot("52_third_half"));
		at(643, () -> {
			screenshot("52_third_full");
			check(ElementalModClient.charge() == 1.0f, "holding left click should grow the shot fully, got " + ElementalModClient.charge());
			hold(InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_LEFT), false);
		});
		for (int step = 0; step < 4; step++) {
			String name = "53_third_fly_" + step;
			at(645 + 2 * step, () -> screenshot(name));
		}
		at(668, () -> check(ElementalModClient.charge() < 0.0f, "letting go of left click should fire the shot"));
		at(670, () -> onServer(() -> check(dummy.getHealth() == 88.0f, "the second full shot should hit too, left are " + dummy.getHealth())));

		// Water Prison catches a villager on dry land, lifts it and lets it go again.
		at(673, () -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			onServer(() -> {
				spawnDummy();
				dummy.discard();
				spawnVictim();
				victim.moveTo(2.5, LAKE_Y, LAKE_Z - 3.5, 180.0f, 0.0f);
			});
		});
		at(680, () -> key(GLFW.GLFW_KEY_3));
		for (int step = 0; step < 6; step++) {
			String name = "60_prison_" + step;
			at(683 + 3 * step, () -> screenshot(name));
		}
		at(725, () -> {
			screenshot("61_prison_held");
			onServer(() -> {
				check(victim.getHealth() < victim.getMaxHealth(), "the prison should hurt the target");
				check(victim.getY() > LAKE_Y + 0.6, "the prison should lift the target, it is at " + victim.position());
				check(victim.getAirSupply() < 150, "the prisoner should be losing air, has " + victim.getAirSupply());
			});
		});
		for (int step = 0; step < 5; step++) {
			String name = "62_prison_end_" + step;
			at(770 + 3 * step, () -> screenshot(name));
		}
		at(790, () -> onServer(() -> check(victim.getY() < LAKE_Y + 0.1, "the prison should let go, target is at " + victim.position())));

		// Water Surf: over the sand, across the lake, down the hill and over the grass.
		at(796, () -> {
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				if (victim != null) {
					victim.discard();
				}
				setWater(BendingData.MAX_WATER);
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 8.5, 0.0f, 12.0f);
			});
		});
		at(802, () -> key(GLFW.GLFW_KEY_4));
		at(807, () -> screenshot("70_surf_form_a"));
		at(810, () -> screenshot("70_surf_form_b"));
		at(822, () -> {
			screenshot("71_surf_idle");
			check(client.player.getVehicle() instanceof WaterSurfEntity, "key 4 should start surfing");
			check(client.player.getY() > LAKE_Y + 1.0, "the surfer should stand on a crest, is at " + client.player.position());
			hold(client.options.keyJump, true);
		});
		at(842, () -> {
			screenshot("72_surf_high");
			check(client.player.getY() > LAKE_Y + 2.8, "holding jump should lift the surfer, is at " + client.player.position());
			onServer(() -> {
				int water = BendingManager.get(player()).water();
				check(water < BendingData.MAX_WATER, "surfing over dry land should use up water, left are " + water);
			});
			hold(client.options.keyJump, false);
			hold(client.options.keyUp, true);
		});
		at(862, () -> screenshot("73_surf_land"));
		at(872, () -> {
			screenshot("74_surf_lake");
			client.options.setCameraType(CameraType.FIRST_PERSON);
		});
		at(876, () -> {
			screenshot("75_surf_first_person");
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		at(879, () -> {
			screenshot("76_surf_front");
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		at(915, () -> {
			check(client.player.getZ() > LAKE_Z + 12, "the surfer should have crossed the lake, is at " + client.player.position());
			hold(client.options.keyUp, false);
			hold(client.options.keyRight, true);
		});
		at(935, () -> screenshot("77_surf_side"));
		at(942, () -> {
			client.player.setYRot(client.player.getYRot() + 70.0f);
			client.options.setCameraType(CameraType.FIRST_PERSON);
		});
		at(946, () -> {
			screenshot("78_surf_grass_first_person");
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		at(950, () -> {
			screenshot("79_surf_curve");
			hold(client.options.keyRight, false);
			onServer(() -> {
				check(player().getHealth() == player().getMaxHealth(), "surfing must not hurt the surfer, has " + player().getHealth());
			});
			key(GLFW.GLFW_KEY_4);
		});
		at(953, () -> screenshot("80_surf_end"));
		at(966, () -> {
			check(client.player.getVehicle() == null, "key 1 should end the ride");
			onServer(() -> check(player().serverLevel().getEntitiesOfClass(WaterSurfEntity.class,
					player().getBoundingBox().inflate(40)).isEmpty(), "the crest should be gone afterwards"));
		});

		// Octopus: raised at the shore, strikes a villager that comes close, and walks along.
		at(972, () -> {
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 1.5, 180.0f, 35.0f);
				player().serverLevel().getEntitiesOfClass(Mob.class, player().getBoundingBox().inflate(20)).forEach(Mob::discard);
				setWater(BendingData.MAX_WATER);
			});
		});
		at(980, () -> key(GLFW.GLFW_KEY_5));
		for (int step = 0; step < 4; step++) {
			String name = "90_octopus_form_" + step;
			at(983 + 4 * step, () -> screenshot(name));
		}
		at(1012, () -> {
			screenshot("91_octopus_idle");
			onServer(() -> {
				check(OctopusEntity.around(player()) != null, "key 5 should raise the arms");
				spawnVictim();
				victim.moveTo(8.0, LAKE_Y, LAKE_Z - 2.5, 90.0f, 0.0f);
			});
		});
		at(1022, () -> onServer(() -> victim.moveTo(4.8, LAKE_Y, LAKE_Z - 2.5, 90.0f, 0.0f)));
		for (int step = 0; step < 12; step++) {
			String name = "92_octopus_lash_" + (char) ('a' + step);
			at(1023 + step, () -> screenshot(name));
		}
		at(1036, () -> {
			onServer(() -> {
				check(victim.getHealth() < victim.getMaxHealth(), "the arms should strike whoever comes close");
				check(victim.getX() > 5.1, "the strike should push the target away, it is at " + victim.position());
				victim.discard();
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 1.5, 180.0f, 5.0f);
			});
			client.options.setCameraType(CameraType.FIRST_PERSON);
		});
		at(1044, () -> {
			screenshot("93_octopus_first_person");
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			client.player.setXRot(35.0f);
			hold(client.options.keyUp, true);
		});
		at(1056, () -> {
			screenshot("94_octopus_walking");
			hold(client.options.keyUp, false);
			check(client.player.getHealth() == client.player.getMaxHealth(), "the arms must not hurt their owner");
			key(GLFW.GLFW_KEY_5);
		});
		at(1059, () -> screenshot("95_octopus_end"));
		at(1070, () -> onServer(() -> {
			check(OctopusEntity.around(player()) == null, "key 5 should drop the arms");
			check(BendingManager.get(player()).water() == BendingData.MAX_WATER, "at the shore the arms should be free, left are " + BendingManager.get(player()).water());
		}));

		// Tentacles: G brings them out, left click grabs, the target follows the view, right click throws.
		at(1076, () -> {
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 4.5, 180.0f, 8.0f);
				setWater(BendingData.MAX_WATER);
			});
		});
		at(1084, () -> key(GLFW.GLFW_KEY_G));
		at(1088, () -> screenshot("a0_tentacles_form_a"));
		at(1092, () -> screenshot("a0_tentacles_form_b"));
		at(1104, () -> {
			screenshot("a1_tentacles_back");
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			onServer(() -> {
				check(TentaclesEntity.of(player()) != null, "G should bring out the tentacles");
				spawnVictim();
				victim.moveTo(0.5, LAKE_Y, LAKE_Z - 9.3, 0.0f, 0.0f);
			});
		});
		at(1107, () -> screenshot("a1_tentacles_front"));
		at(1108, () -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		at(1112, () -> {
			check(Math.abs(Mth.wrapDegrees(client.player.getYRot() - 180.0f)) < 1.0f, "nothing should have turned the view, it is at " + client.player.getYRot());
			click(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		});
		for (int step = 0; step < 4; step++) {
			String name = "a2_tentacles_grab_" + step;
			at(1114 + 2 * step, () -> screenshot(name));
		}
		at(1130, () -> {
			check(BendingAnimations.isMoving(client.player), "the body should move with the tentacles");
			screenshot("a3_tentacles_held");
			onServer(() -> {
				check(victim.getHealth() < victim.getMaxHealth(), "the grab should hurt a little");
				check(victim.getY() > LAKE_Y + 0.4, "the tentacle should lift the target, it is at " + victim.position());
			});
			client.player.setYRot(client.player.getYRot() + 60.0f);
		});
		at(1144, () -> {
			screenshot("a4_tentacles_carried");
			onServer(() -> check(victim.getX() > 2.5, "the target should follow the view, it is at " + victim.position()));
			client.options.setCameraType(CameraType.FIRST_PERSON);
		});
		at(1148, () -> {
			screenshot("a5_tentacles_first_person");
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		at(1151, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		for (int step = 0; step < 3; step++) {
			String name = "a6_tentacles_throw_" + step;
			at(1153 + 2 * step, () -> screenshot(name));
		}
		at(1180, () -> {
			onServer(() -> check(victim.distanceTo(player()) > 9.0f, "right click should throw the target, it is at " + victim.position()));
			key(GLFW.GLFW_KEY_G);
		});
		at(1183, () -> screenshot("a7_tentacles_end"));
		at(1192, () -> onServer(() -> check(TentaclesEntity.of(player()) == null, "G should take the tentacles back")));

		// Skill tree: K opens it, a click learns what is within reach, and the skills work.
		at(1200, () -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			onServer(() -> {
				check(START_TICK > 0 || BendingManager.get(player()).level(Element.WATER) > 0, "using the moves should have earned a level");
				BendingManager.set(player(), new BendingData(100, Map.of(), BendingData.practiceFor(5) + 90, Set.of()));
				// Away from the lake, so that the moves cost something.
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 9.5, 180.0f, 5.0f);
			});
		});
		at(1206, () -> key(GLFW.GLFW_KEY_K));
		at(1210, () -> screenshot("b0_tree_opening"));
		at(1222, () -> {
			check(client.screen instanceof SkillTreeScreen, "K should open the skill tree");
			check(ElementalModClient.bending().points(Element.WATER) == 5, "level 5 should give 5 points, got " + ElementalModClient.bending().points(Element.WATER));
			clickSkill(Skill.PERFECT_RHYTHM);
		});
		at(1225, () -> {
			check(ElementalModClient.bending().skills().isEmpty(), "a skill out of reach must not be learned");
			screenshot("b1_tree_locked");
			clickSkill(Skill.WATER_SENSE);
		});
		at(1232, () -> screenshot("b2_tree_pouring"));
		at(1246, () -> clickSkill(Skill.LIGHT_TOUCH));
		at(1252, () -> clickSkill(Skill.DEEP_BREATH));
		at(1260, () -> screenshot("b3_tree_pouring"));
		at(1280, () -> {
			hover(Skill.GLIDE);
			check(ElementalModClient.bending().skills().equals(Set.of(Skill.WATER_SENSE, Skill.LIGHT_TOUCH, Skill.DEEP_BREATH)),
					"three clicks should learn three skills, got " + ElementalModClient.bending().skills());
			check(ElementalModClient.bending().points(Element.WATER) == 2, "2 points should be left, got " + ElementalModClient.bending().points(Element.WATER));
		});
		at(1284, () -> {
			screenshot("b4_tree_hover");
			client.screen.onClose();
			onServer(() -> setWater(200));
		});
		at(1290, () -> {
			check(ElementalModClient.bending().water() == 125, "Deep Breath should raise the meter to 125, got " + ElementalModClient.bending().water());
			key(GLFW.GLFW_KEY_1);
		});
		// The shot leaves a few ticks after the key.
		at(1297, () -> {
			int water = ElementalModClient.bending().water();
			check(water >= 117 && water <= 122, "with two skills a tapped Water Shot should cost 8, left are " + water);
			onServer(() -> {
				BendingData data = new BendingData(150, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values()));
				check(data.points(Element.WATER) == 0 && data.points(Element.WIND) == 0 && data.points(Element.FIRE) == 0 && data.points(Element.EARTH) == 0 && data.points(Element.INK) == 0, "the last level should pay for a whole tree");
				check(Skill.of(Element.WATER).size() == 16 && Skill.of(Element.WIND).size() == 16 && Skill.of(Element.FIRE).size() == 16 && Skill.of(Element.EARTH).size() == 16 && Skill.of(Element.INK).size() == 16, "all trees should have the same number of skills");
				BendingManager.set(player(), data);
			});
		});
		at(1300, () -> key(GLFW.GLFW_KEY_K));
		at(1326, () -> {
			screenshot("b5_tree_full");
			ElementalMod.LOGGER.info("(smoke) the full tree of water runs at {} frames per second, at most 60", client.getFps());
			setGuiScale(3);
		});
		at(1328, () -> {
			screenshot("b6_tree_small_screen");
			setGuiScale(1);
		});
		at(1329, () -> {
			screenshot("b7_tree_large_screen");
			setGuiScale(2);
		});
		at(1330, () -> {
			client.screen.onClose();
			hold(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_1), true);
		});
		at(1358, () -> {
			check(ElementalModClient.charge() == 1.0f, "Swift Current should fill the shot within 28 ticks, got " + ElementalModClient.charge());
			int water = ElementalModClient.bending().water();
			check(water >= 126 && water <= 142, "a full shot should cost 24 with every skill, minus the refill, left are " + water);
			hold(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_1), false);
		});

		// Body movements side by side: a row of players on the sand, seen from the front at an angle.
		at(1370, () -> {
			client.options.hideGui = true;
			client.options.fov().set(50);
			onServer(() -> player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 1.0, 180.0f, 6.0f));
		});
		showMotions(1385, "c0", BendingMotion.CHARGE, BendingMotion.SHOT, BendingMotion.BIG_SHOT, BendingMotion.UNDERTOW, BendingMotion.PRISON);
		showMotions(1425, "c1", BendingMotion.SURF, BendingMotion.OCTOPUS, BendingMotion.TENTACLES, BendingMotion.GRAB, BendingMotion.THROW);
		at(1465, () -> {
			check(!BendingAnimations.isMoving(client.player), "the body should be at rest again after bending");
		});
		testWind();

		if (START_TICK == REEL_TICK) {
			recordMovements();
		}
		if (START_TICK == FILM_TICK) {
			filmWind(new Film());
		}

		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		ServerTickEvents.START_SERVER_TICK.register(server -> {
			if (paced && !waitFor(() -> serverSteps - clientSteps < 2)) {
				serverSteps = clientSteps;
			}
			serverSteps++;
		});
	}

	private void testWind() {
		int start = WIND_TICK;
		at(start, () -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			client.options.hideGui = false;
			client.options.fov().set(90);
			onServer(() -> {
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				if (dummy != null) {
					dummy.discard();
				}
			});
		});
		at(start + 6, () -> key(GLFW.GLFW_KEY_V));
		at(start + 8, () -> screenshot("w0_switch"));
		at(start + 14, () -> {
			check(BendingMode.element() == Element.WIND, "V should switch to wind");
			check(!ElementalModClient.hasMeter(Element.WIND), "wind should have no meter");
			screenshot("w0_wind_on");
		});

		testStormEye(start + 20);
		testBalloon(start + 110);
		testDeadAir(start + 260);
		testWindTree(start + 380);
		testWindSkills(start + 470);
		testLastSkills(start + 596);
		testHops(start + 950);
		testWhirlball(start + 1254);
		testNewWater(NEW_WATER_TICK);
		testNewWind(NEW_WIND_TICK);
		testFire(FIRE_TICK);
		testEarth(EARTH_TICK);
		testLastSlots(LAST_SLOTS_TICK);
	}

	private void testLastSlots(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			client.options.hideGui = false;
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
			onServer(() -> {
				player().serverLevel().setDayTime(6000);
				placeHusks();
			});
		});
		at(start + 2, () -> bend(Element.FIRE));
		testPhoenix(start + 10);
		testRebirth(start + 200);
		testHotPotato(start + 270);
		testFireflies(start + 410);
		testFireWhip(start + 530);
		int earth = start + 740;
		at(earth - 4, () -> bend(Element.EARTH));
		testLaunchPad(earth);
		testFissure(earth + 130);
		testStoneArmor(earth + 230);
		testGolem(earth + 370);
		testWindTunnel(earth + 650);
		testDanceAndBlood(DANCE_AND_BLOOD_TICK);
		testSound(SOUND_TICK);
		testLava(LAVA_TICK);
		testInk(INK_TICK);
		testShadow(SHADOW_TICK);
		testTime(TIME_TICK);
		at(TIME_TICK + 1100, this::finish);
	}

	/** Through the tunnel, back from its other end, and then a husk goes through. */
	private void testWindTunnel(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(this::placeHusks);
			bend(Element.WIND);
		});
		at(start + 6, () -> look(0.0f, -5.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_7));
		shots(start + 8, "yt_ride", 1, 41, 4);
		at(start + 56, () -> {
			ElementalMod.LOGGER.info("(smoke) the tunnel took the player to {}", client.player.position());
			check(client.player.getZ() > 82.0, "the tunnel should take the player to its end, they are at " + client.player.position());
		});
		at(start + 60, () -> {
			look(180.0f, 5.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				Vec3 end = player().serverLevel().getEntitiesOfClass(WindTunnelEntity.class, player().getBoundingBox().inflate(80)).getFirst().at(0.97);
				player().teleportTo(player().serverLevel(), end.x, end.y - 0.9, end.z, 180.0f, 5.0f);
			});
		});
		shots(start + 62, "yt_back", 2, 34, 4);
		at(start + 110, () -> check(client.player.getZ() < 46.0, "the tunnel should bring the player back too, they are at " + client.player.position()));
		at(start + 114, () -> {
			onServer(() -> placeHusks(90.5, 42.5));
			watchFrom(new Vec3(122.0, FLOOR_Y + 9.0, 62.0), 90.0f, 8.0f);
		});
		shots(start + 114, "yt_side", 6, 54, 8);
		at(start + 176, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) the tunnel took the husk to {}", husks.getFirst().position());
			check(husks.getFirst().getZ() > 78.0, "the tunnel should take the husk through, it is at " + husks.getFirst().position());
			check(husks.getFirst().getHealth() == 60.0f && player().getHealth() == player().getMaxHealth(), "nobody should be hurt by it");
		}));
	}

	/** The ninth move of fire, and blood bending. */
	private void testDanceAndBlood(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			client.options.hideGui = false;
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
			onServer(() -> {
				player().serverLevel().setDayTime(6000);
				// The scenes before this one leave a golem that fights along and a tunnel that carries everybody off.
				player().serverLevel().getEntitiesOfClass(Entity.class, player().getBoundingBox().inflate(120.0),
						entity -> entity instanceof GolemEntity || entity instanceof WindTunnelEntity).forEach(Entity::discard);
				placeHusks();
			});
			bend(Element.WATER);
		});
		// The orb shrinks away in the look of water, also while wind is already in the slots.
		at(start + 12, () -> key(GLFW.GLFW_KEY_V));
		shots(start + 12, "x0_orb", 1, 7, 2);
		at(start + 22, () -> {
			bend(Element.EARTH);
			key(GLFW.GLFW_KEY_B);
		});
		at(start + 24, () -> {
			check(BendingMode.sub() == SubBending.LAVA && BendingMode.element() == Element.EARTH, "B should switch from earth to lava");
			screenshot("x0_none");
			bend(Element.WATER);
			key(GLFW.GLFW_KEY_B);
		});
		at(start + 26, () -> screenshot("x0_blood_a"));
		at(start + 38, () -> {
			check(BendingMode.sub() == SubBending.BLOOD && BendingMode.element() == Element.WATER, "B should switch to blood");
			screenshot("x0_blood_b");
		});
		testPuppet(start + 44);
		testHeartstop(start + 180);
		testTransfusion(start + 320);
		testRedThorns(start + 424);
		testBloodMoon(start + 490);
		testSubTree(start + 660, SubBending.BLOOD, "x7", Skill.FIRST_DROP, Skill.THIN_BLOOD, Skill.LONG_THORNS);
		testFireDance(start + 750);
		testThunderbolt(start + 950);
		testFlash(start + 1090);
		testRedirect(start + 1150);
		testBallLightning(start + 1220);
		testThunderstorm(start + 1330);
		testSubTree(start + 1460, SubBending.LIGHTNING, "xe", Skill.FIRST_CHARGE, Skill.FAR_FLASH, Skill.OVERLOAD);
	}

	/** Sound bending. */
	private void testSound(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			client.options.hideGui = false;
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
			onServer(() -> {
				player().serverLevel().setDayTime(6000);
				placeHusks(90.5, 48.0);
			});
			bend(Element.WIND);
			key(GLFW.GLFW_KEY_B);
		});
		at(start + 8, () -> {
			check(BendingMode.sub() == SubBending.SOUND && BendingMode.element() == Element.WIND, "B should switch from wind to sound");
			look(0.0f, 2.0f);
		});
		testSnap(start + 10);
		testSoundBarrier(start + 160);
		testHum(start + 300);
		testEarworm(start + 440);
		testGreatBell(start + 620);
		testSilenced(start + 760);
		testSubTree(start + 800, SubBending.SOUND, "yf", Skill.FIRST_NOTE, Skill.LOUD_SNAP, Skill.CATCHY);
		testSoundSkills(start + 890);
	}

	/** Lava bending. */
	private void testLava(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			client.options.hideGui = false;
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
			onServer(() -> {
				player().serverLevel().setDayTime(3000);
				placeHusks(90.5, 50.0);
			});
			bend(Element.EARTH);
			key(GLFW.GLFW_KEY_B);
		});
		at(start + 8, () -> {
			check(BendingMode.sub() == SubBending.LAVA && BendingMode.element() == Element.EARTH, "B should switch from earth to lava");
			look(0.0f, 2.0f);
		});
		testMagmaBomb(start + 10);
		testLavaSurf(start + 170);
		testObsidian(start + 330);
		testLavaFloor(start + 460);
		testVolcano(start + 620);
		testSubTree(start + 860, SubBending.LAVA, "zf", Skill.MOLTEN_CORE, Skill.HEAVY_MAGMA, Skill.LAST_GASP);
		testLavaSkills(start + 960);
		testStraightArms(start + 1114);
	}

	/** The fifth element: all nine moves, its tree and some of its skills. */
	private void testInk(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			client.options.hideGui = false;
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
			onServer(() -> {
				player().serverLevel().setDayTime(3000);
				placeHusks(90.5, 50.0);
			});
			bend(Element.INK);
		});
		at(start + 8, () -> {
			check(BendingMode.element() == Element.INK && BendingMode.sub() == null, "V should reach ink");
			check(!ElementalModClient.hasMeter(Element.INK), "ink should have no meter");
			look(0.0f, 4.0f);
		});
		testPaperPunch(start + 10);
		testInkTiger(start + 130);
		testPaperScreen(start + 230);
		testInkSlide(start + 340);
		testBlackout(start + 450);
		testCranes(start + 530);
		testInkwell(start + 640);
		testSeal(start + 730);
		testLivingPainting(start + 830);
		testInkTree(start + 980);
		testInkSkills(start + 1070);
	}

	/** Tapped a symbol flies out of the paper. Held, the player draws a face with the mouse and slams it into a wall. */
	private void testPaperPunch(int start) {
		int floor = (int) FLOOR_Y;
		at(start, () -> key(GLFW.GLFW_KEY_1));
		at(start + 1, () -> watchFrom(new Vec3(95.0, FLOOR_Y + 2.0, 42.0), 55.0f, 6.0f));
		shots(start, "n1_tap", 3, 22, 1);
		at(start + 24, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				ElementalMod.LOGGER.info("(smoke) paper punch: the husk has {} health at {}", husks.getFirst().getHealth(), husks.getFirst().position());
				check(husks.getFirst().getHealth() < 57.0f && Ink.isStained(husks.getFirst()), "a Paper Punch should hurt and stain");
				check(husks.getFirst().getZ() > 53.0, "a Paper Punch should take whoever it hits along");
				placeHusks(90.5, 48.0, 92.0, 50.0);
				fill(84, floor, 56, 97, floor + 7, 56, Blocks.QUARTZ_BLOCK);
			});
		});
		at(start + 28, () -> look(0.0f, 0.0f));
		at(start + 30, () -> hold(numberKey(1), true));
		at(start + 31, () -> pen = new double[] {0.0, 0.0});
		at(start + 35, () -> hold(client.options.keyShift, true));
		at(start + 38, () -> drawTo(0.0, 0.8));
		at(start + 39, () -> hold(client.options.keyShift, false));
		for (int tick = 0; tick < 12; tick++) {
			int from = tick;
			at(start + 41 + tick, () -> {
				for (int step = 1; step <= 4; step++) {
					double angle = Mth.HALF_PI - (from * 4 + step) * Mth.TWO_PI / 47.0;
					drawTo(0.82 * Math.cos(angle), 0.8 * Math.sin(angle));
				}
			});
		}
		at(start + 53, () -> screenshot("n1_draw_1"));
		stroke(start + 54, -0.3, 0.45, -0.32, 0.12);
		stroke(start + 60, 0.3, 0.45, 0.32, 0.12);
		stroke(start + 66, -0.45, -0.2, -0.2, -0.48, 0.2, -0.48, 0.45, -0.2);
		at(start + 65, () -> screenshot("n1_draw_2"));
		at(start + 73, () -> {
			screenshot("n1_draw_3");
			check(Math.abs(client.player.getYRot()) < 0.5f && Math.abs(client.player.getXRot()) < 0.5f, "the view should stand still while drawing");
			onServer(() -> check(PaperPunchEntity.of(player()).marks().length > 80, "the server should know the drawing"));
			hold(numberKey(1), false);
		});
		shots(start + 73, "n1_out", 1, 15, 1);
		at(start + 90, () -> watchFrom(new Vec3(94.0, FLOOR_Y + 2.6, 49.0), 25.0f, 4.0f));
		at(start + 94, () -> screenshot("n1_print"));
		at(start + 114, () -> {
			screenshot("n1_print_runs");
			watchFrom(null, 0.0f, 0.0f);
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) paper punch: a husk has {} health at {}", husk.getHealth(), husk.position()));
				check(husks.stream().allMatch(husk -> husk.getHealth() < 48.0f), "the drawing should hit everybody on its way and slam them");
				fill(84, floor, 56, 97, floor + 7, 56, Blocks.AIR);
			});
		});
	}

	/** Lifts the brush, goes to the first place and paints through the others. Takes 5 ticks. */
	private void stroke(int start, double... places) {
		at(start, () -> hold(client.options.keyShift, true));
		at(start + 2, () -> {
			drawTo(places[0], places[1]);
			hold(client.options.keyShift, false);
		});
		at(start + 4, () -> {
			for (int i = 2; i < places.length; i += 2) {
				for (int step = 0; step < 6; step++) {
					drawTo(pen[0] + (places[i] - pen[0]) / (6 - step), pen[1] + (places[i + 1] - pen[1]) / (6 - step));
				}
			}
		});
	}

	/** Moves the mouse so that the brush gets to a place on the paper. */
	private void drawTo(double x, double y) {
		double scale = 1.05 / (0.15 * Mth.DEG_TO_RAD * 1.75 * 1.25);
		client.player.input.shiftKeyDown = client.options.keyShift.isDown();
		check(PaperPunchEffect.moveBrush((x - pen[0]) * scale, -(y - pen[1]) * scale), "the mouse should move the brush");
		pen = new double[] {x, y};
	}
	private void testInkTiger(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 54.0));
		});
		at(start + 4, () -> look(0.0f, 6.0f));
		at(start + 6, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 6, "n2_paint", 2, 12, 2);
		at(start + 19, () -> watchFrom(new Vec3(84.5, FLOOR_Y + 2.0, 48.0), -75.0f, 8.0f));
		shots(start + 19, "n2_run", 1, 25, 2);
		at(start + 48, () -> {
			onServer(() -> {
				ElementalMod.LOGGER.info("(smoke) tiger: the husk has {} health", husks.getFirst().getHealth());
				check(husks.getFirst().getHealth() < 53.0f, "the tiger should bite");
				check(Targeting.isHeld(husks.getFirst()), "the tiger should hold whoever it caught");
			});
			watchFrom(new Vec3(93.4, FLOOR_Y + 2.2, 50.4), 38.0f, 22.0f);
		});
		at(start + 51, () -> screenshot("n2_pin"));
		at(start + 80, () -> screenshot("n2_after"));
		at(start + 92, () -> watchFrom(null, 0.0f, 0.0f));
	}

	/** On the right mouse button. It keeps arrows, and sends them back as drawings. */
	private void testPaperScreen(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 52.0));
		});
		at(start + 4, () -> look(0.0f, 6.0f));
		at(start + 6, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 6, "n3_open", 2, 12, 2);
		at(start + 24, () -> onServer(() -> {
			for (int i = 0; i < 4; i++) {
				Arrow arrow = new Arrow(player().serverLevel(), husks.getFirst(), new ItemStack(Items.ARROW), null);
				arrow.setPos(89.6 + 0.6 * i, FLOOR_Y + 1.5, 50.0);
				arrow.shoot(0.0, 0.0, -1.0, 1.6f, 0.0f);
				player().serverLevel().addFreshEntity(arrow);
			}
		}));
		at(start + 34, () -> {
			screenshot("n3_caught");
			onServer(() -> {
				PaperScreenEntity screen = PaperScreenEntity.of(player());
				check(screen != null && screen.caught() == 4, "the paper should keep all four arrows, but has " + (screen == null ? "no screen" : screen.caught()));
				check(player().getHealth() == player().getMaxHealth(), "no arrow should get through");
			});
			watchFrom(new Vec3(93.6, FLOOR_Y + 2.0, 46.4), 128.0f, 8.0f);
		});
		at(start + 38, () -> screenshot("n3_outside"));
		at(start + 40, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 44, () -> screenshot("n3_eyes"));
		at(start + 46, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 50, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 50, "n3_throw", 1, 13, 2);
		at(start + 80, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) paper screen: the husk has {} health", husks.getFirst().getHealth());
			check(husks.getFirst().getHealth() < 57.0f, "the drawings should hit");
			check(PaperScreenEntity.of(player()) == null, "the screen should be gone");
		}));
	}

	private void testInkSlide(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 58.0));
		});
		at(start + 4, () -> look(0.0f, 10.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		at(start + 12, () -> hold(client.options.keyUp, true));
		shots(start + 8, "n4_ride", 2, 26, 4);
		at(start + 36, () -> {
			look(-55.0f, 10.0f);
			hold(client.options.keyJump, true);
		});
		at(start + 40, () -> hold(client.options.keyJump, false));
		shots(start + 36, "n4_turn", 2, 18, 4);
		at(start + 58, () -> view(CameraType.THIRD_PERSON_FRONT));
		at(start + 62, () -> screenshot("n4_front"));
		at(start + 64, () -> view(CameraType.FIRST_PERSON));
		at(start + 68, () -> screenshot("n4_eyes"));
		at(start + 70, () -> {
			check(client.player.position().distanceTo(new Vec3(90.5, FLOOR_Y, 40.0)) > 20.0, "the slide should have come far, but is at " + client.player.position());
			key(GLFW.GLFW_KEY_4);
		});
		at(start + 78, () -> {
			hold(client.options.keyUp, false);
			view(CameraType.THIRD_PERSON_BACK);
			check(client.player.getVehicle() == null, "the same key should end the slide");
			look(125.0f, 16.0f);
		});
		at(start + 86, () -> screenshot("n4_left"));
	}

	private void testBlackout(int start) {
		at(start, () -> onServer(() -> placeHusks(90.5, 45.0, 92.4, 46.0)));
		at(start + 4, () -> look(0.0f, 6.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 8, "n5_throw", 2, 14, 1);
		at(start + 28, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) blackout: a husk has {} health", husk.getHealth()));
				check(husks.stream().allMatch(husk -> husk.getHealth() < 60.0f && Ink.isLostTo(husk, player())), "Blackout should blind everybody ahead");
			});
			watchFrom(new Vec3(91.4, FLOOR_Y + 1.9, 43.2), 0.0f, 4.0f);
		});
		at(start + 34, () -> screenshot("n5_blind"));
		at(start + 36, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			// What a player sees who was hit.
			onServer(() -> player().serverLevel().addFreshEntity(new InkBlotEntity(player(), player(), 40)));
		});
		at(start + 48, () -> screenshot("n5_eyes"));
		at(start + 68, () -> screenshot("n5_eyes_late"));
	}

	private void testCranes(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 52.0));
		});
		at(start + 4, () -> look(0.0f, 2.0f));
		at(start + 6, () -> key(GLFW.GLFW_KEY_6));
		shots(start + 6, "n6_rise", 3, 24, 3);
		at(start + 34, () -> watchFrom(new Vec3(86.5, FLOOR_Y + 2.4, 48.4), -48.0f, 2.0f));
		shots(start + 34, "n6_peck", 4, 24, 5);
		at(start + 62, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				ElementalMod.LOGGER.info("(smoke) cranes: the husk has {} health", husks.getFirst().getHealth());
				check(husks.getFirst().getHealth() < 58.0f, "the cranes should peck");
			});
		});
		at(start + 66, () -> key(GLFW.GLFW_KEY_6));
		shots(start + 66, "n6_dive", 1, 13, 1);
		at(start + 90, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) cranes: after the dive the husk has {} health", husks.getFirst().getHealth());
			check(husks.getFirst().getHealth() < 50.0f, "the dive should hurt");
			check(CranesEntity.of(player()) == null, "the flock should be gone");
		}));
	}

	private void testInkwell(int start) {
		at(start, () -> onServer(() -> placeHusks(92.0, 54.0)));
		at(start + 4, () -> look(0.0f, 7.0f));
		at(start + 6, () -> key(GLFW.GLFW_KEY_7));
		shots(start + 6, "n7_pour", 3, 12, 3);
		at(start + 24, () -> {
			Vec3 well = StreamSupport.stream(client.level.entitiesForRendering().spliterator(), false).filter(InkwellEntity.class::isInstance).map(Entity::position).findFirst().orElse(Vec3.ZERO);
			ElementalMod.LOGGER.info("(smoke) the inkwell is at {}", well);
			watchFrom(well.add(-3.5, 2.8, -3.5), -45.0f, 28.0f);
		});
		at(start + 27, () -> screenshot("n7_well"));
		at(start + 29, () -> watchFrom(new Vec3(87.6, FLOOR_Y + 2.0, 42.8), -134.0f, 14.0f));
		at(start + 31, () -> key(GLFW.GLFW_KEY_7));
		at(start + 32, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		shots(start + 32, "n7_sink", 1, 13, 1);
		at(start + 56, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			check(client.player.getZ() > 46.0, "the ink should have brought the player over, but they are at " + client.player.position());
			onServer(() -> {
				ElementalMod.LOGGER.info("(smoke) inkwell: the husk has {} health", husks.getFirst().getHealth());
				check(InkwellEntity.of(player()) != null, "the ink should stay for the way back");
			});
		});
		at(start + 60, () -> screenshot("n7_after"));
	}

	private void testSeal(int start) {
		at(start, () -> onServer(() -> placeHusks(90.5, 53.0, 93.0, 54.0)));
		at(start + 4, () -> look(0.0f, 7.0f));
		at(start + 8, () -> hold(numberKey(8), true));
		shots(start + 8, "n8_paint", 6, 36, 6);
		at(start + 52, () -> {
			screenshot("n8_done");
			hold(numberKey(8), false);
		});
		shots(start + 52, "n8_fall", 1, 14, 1);
		at(start + 72, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) seal: a husk has {} health", husk.getHealth()));
				check(husks.stream().allMatch(husk -> husk.getHealth() < 46.0f), "the seal should crush everybody below it");
			});
			watchFrom(new Vec3(90.5, FLOOR_Y + 7.0, 45.0), 0.0f, 42.0f);
		});
		at(start + 76, () -> screenshot("n8_mark"));
		at(start + 80, () -> watchFrom(null, 0.0f, 0.0f));
	}

	/** The world as a picture, the mountains, and the last stroke. */
	private void testLivingPainting(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 48.0, 95.0, 50.0));
		});
		at(start + 6, () -> look(0.0f, 4.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 8, "n9_spread", 4, 34, 5);
		at(start + 46, () -> look(140.0f, 0.0f));
		at(start + 50, () -> screenshot("n9_around"));
		at(start + 52, () -> look(0.0f, 4.0f));
		at(start + 60, () -> screenshot("n9_peaks"));
		at(start + 68, () -> {
			screenshot("n9_peaks2");
			view(CameraType.FIRST_PERSON);
		});
		at(start + 74, () -> screenshot("n9_eyes"));
		at(start + 76, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) living painting: a husk has {} health", husk.getHealth()));
				check(husks.stream().allMatch(husk -> husk.getHealth() < 58.0f), "the mountains should hurt");
			});
			check(WorldFilter.INK.works(), "the picture should run on the graphics card");
		});
		at(start + 84, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 84, "n9_finish", 2, 38, 3);
		at(start + 130, () -> {
			screenshot("n9_over");
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) last stroke: a husk has {} health", husk.getHealth()));
				check(husks.stream().allMatch(husk -> husk.getHealth() < 45.0f), "the last stroke should hit everybody");
			});
		});
	}

	private void testInkTree(int start) {
		at(start, () -> {
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				placeHusks();
				BendingManager.set(player(), new BendingData(100, Map.of(), Map.of(Element.INK, BendingData.practiceFor(5) + 90), Set.of()));
			});
		});
		at(start + 4, () -> key(GLFW.GLFW_KEY_K));
		at(start + 22, () -> {
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == Element.INK, "K should open the tree of ink");
			screenshot("no_tree_locked");
			clickSkill(Skill.FIRST_STROKE);
		});
		at(start + 29, () -> screenshot("no_tree_learning"));
		at(start + 34, () -> clickSkill(Skill.BROAD_BRUSH));
		at(start + 38, () -> clickSkill(Skill.STRONG_PAPER));
		at(start + 56, () -> hover(Skill.SHARP_CLAWS));
		at(start + 59, () -> {
			screenshot("no_tree_some");
			check(ElementalModClient.bending().skills().equals(Set.of(Skill.FIRST_STROKE, Skill.BROAD_BRUSH, Skill.STRONG_PAPER)),
					"clicks should learn in the tree of ink too, got " + ElementalModClient.bending().skills());
			client.screen.onClose();
			learnInk();
		});
		at(start + 62, () -> key(GLFW.GLFW_KEY_K));
		at(start + 80, () -> {
			screenshot("no_tree_full");
			client.screen.onClose();
		});
	}

	private void learnInk() {
		onServer(() -> BendingManager.set(player(), new BendingData(100, Map.of(), Map.of(Element.INK, BendingData.practiceFor(BendingData.MAX_LEVEL)), Set.of(Skill.values()))));
	}

	/** Double Stroke, Tiger Twins and Broad Brush. */
	private void testInkSkills(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 46.0, 94.0, 52.0));
			learnInk();
		});
		at(start + 4, () -> look(0.0f, 6.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 8, "np_broad", 9, 15, 2);
		at(start + 25, () -> {
			onServer(() -> player().serverLevel().setDayTime(18000));
			watchFrom(new Vec3(94.5, FLOOR_Y + 1.9, 43.0), 100.0f, 2.0f);
			pen = new double[] {0.0, 0.0};
		});
		at(start + 26, () -> hold(numberKey(1), true));
		stroke(start + 32, 0.3, 0.9, -0.4, 0.0, 0.3, 0.05, -0.3, -0.9);
		at(start + 45, () -> screenshot("np_night_hold"));
		at(start + 54, () -> watchFrom(new Vec3(99.0, FLOOR_Y + 2.6, 45.0), 90.0f, 4.0f));
		at(start + 56, () -> hold(numberKey(1), false));
		shots(start + 56, "np_double", 3, 19, 2);
		at(start + 76, () -> {
			watchFrom(null, 0.0f, 0.0f);
			onServer(() -> placeHusks(90.5, 48.0, 94.0, 52.0));
			// Placing them forgets the skills.
			learnInk();
		});
		at(start + 80, () -> key(GLFW.GLFW_KEY_2));
		at(start + 93, () -> onServer(() -> check(player().serverLevel().getEntitiesOfClass(InkTigerEntity.class, player().getBoundingBox().inflate(40.0)).size() == 2, "there should be two tigers")));
		at(start + 94, () -> screenshot("np_twins"));
		at(start + 104, () -> {
			screenshot("np_twins2");
			onServer(() -> player().serverLevel().setDayTime(3000));
		});
	}
	/** The sixth element: all nine moves, its tree and some of its skills. */
	private void testShadow(int start) {
		startElement(start, Element.SHADOW);
		testShadowClaws(start + 10);
		testShadowSpikes(start + 120);
		testFade(start + 190);
		testShadowDive(start + 280);
		testShadowStep(start + 390);
		testShadowHands(start + 450);
		testShadowRip(start + 550);
		testNightfall(start + 670);
		testShadowGiant(start + 790);
		testElementTree(start + 950, Element.SHADOW, "so", Skill.FIRST_SHADE, Skill.SHARP_DARK, Skill.PITCH_DARK, Skill.QUICK_SHADE);
		testShadowSkills(start + 1030);
	}

	private void startElement(int start, Element element) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			client.options.hideGui = false;
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
			onServer(() -> {
				player().serverLevel().setDayTime(3000);
				placeHusks(90.5, 50.0);
			});
			bend(element);
		});
		at(start + 8, () -> {
			check(BendingMode.element() == element && BendingMode.sub() == null, "V should reach " + element);
			check(!ElementalModClient.hasMeter(element), element + " should have no meter");
		});
	}

	private void scene(int start, float pitch, double... places) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(places));
		});
		at(start + 4, () -> look(0.0f, pitch));
	}

	private void checkHurt(String move, float below) {
		onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) {}: a husk has {} health at {}", move, husk.getHealth(), husk.position()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < below), move + " should hurt everybody to below " + below);
		});
	}

	private void testShadowClaws(int start) {
		scene(start, 4.0f, 90.5, 47.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 8, "s1_tap", 2, 12, 2);
		at(start + 24, () -> checkHurt("shadow claws", 58.0f));
		at(start + 30, () -> onServer(() -> placeHusks(89.0, 47.0, 92.0, 50.0)));
		at(start + 34, () -> look(0.0f, 4.0f));
		at(start + 36, () -> hold(numberKey(1), true));
		at(start + 50, () -> screenshot("s1_hold_1"));
		at(start + 72, () -> {
			screenshot("s1_hold_2");
			hold(numberKey(1), false);
		});
		shots(start + 72, "s1_out", 2, 16, 2);
		at(start + 98, () -> checkHurt("large shadow claws", 52.0f));
	}

	private void testShadowSpikes(int start) {
		scene(start, 6.0f, 90.5, 46.0, 91.5, 50.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 8, "s2_run", 2, 24, 2);
		at(start + 40, () -> checkHurt("shadow spikes", 57.0f));
	}

	private void testFade(int start) {
		scene(start, 6.0f, 90.5, 52.0);
		at(start + 8, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 8, "s3_fade", 1, 11, 2);
		at(start + 22, () -> {
			onServer(() -> {
				check(FadeEntity.isFaded(player()), "the right mouse button should fade the player");
				player().hurt(player().damageSources().mobAttack(husks.getFirst()), 6.0f);
				check(player().getHealth() == player().getMaxHealth(), "nothing should hurt who has faded");
			});
			view(CameraType.FIRST_PERSON);
		});
		at(start + 26, () -> screenshot("s3_eyes"));
		at(start + 28, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 56, () -> {
			screenshot("s3_over");
			onServer(() -> check(!FadeEntity.isFaded(player()), "fading should end by itself"));
		});
	}

	private void testShadowDive(int start) {
		scene(start, 10.0f, 90.5, 60.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		at(start + 10, () -> hold(client.options.keyUp, true));
		shots(start + 8, "s4_sink", 1, 9, 2);
		shots(start + 8, "s4_ride", 14, 24, 5);
		at(start + 34, () -> {
			check(ShadowDiveEntity.isDiving(client.player), "4 should let the player dive");
			check(client.player.getZ() > 46.0, "the dive should go somewhere, but is at " + client.player.position());
			view(CameraType.FIRST_PERSON);
		});
		at(start + 36, () -> screenshot("s4_eyes"));
		at(start + 37, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 38, () -> key(GLFW.GLFW_KEY_4));
		shots(start + 38, "s4_out", 1, 11, 2);
		at(start + 60, () -> {
			hold(client.options.keyUp, false);
			check(!ShadowDiveEntity.isDiving(client.player), "the same key should end the dive");
			check(client.player.getY() > FLOOR_Y - 0.5, "the player should be out of the ground, but is at " + client.player.position());
			screenshot("s4_after");
			onServer(() -> husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) shadow dive: the husk has {} health, the player is at {}", husk.getHealth(), player().position())));
		});
	}

	private void testShadowStep(int start) {
		scene(start, 4.0f, 90.5, 54.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 8, "s5_step", 1, 13, 2);
		at(start + 30, () -> {
			check(client.player.getZ() > 54.0, "the player should stand behind the husk, but is at " + client.player.position());
			checkHurt("shadow step", 55.0f);
		});
	}

	private void testShadowHands(int start) {
		scene(start, 6.0f, 90.5, 48.0, 92.5, 49.0, 88.5, 49.5);
		at(start + 8, () -> key(GLFW.GLFW_KEY_6));
		shots(start + 8, "s6_grab", 2, 14, 2);
		at(start + 30, () -> {
			onServer(() -> check(husks.stream().allMatch(Targeting::isHeld), "the hands should hold all three"));
			watchFrom(new Vec3(87.0, FLOOR_Y + 2.0, 45.4), -42.0f, 14.0f);
		});
		at(start + 34, () -> screenshot("s6_close"));
		at(start + 88, () -> checkHurt("shadow hands", 58.0f));
	}

	private void testShadowRip(int start) {
		scene(start, 6.0f, 90.5, 48.0, 94.0, 48.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_7));
		shots(start + 8, "s7_rip", 2, 18, 2);
		at(start + 34, () -> watchFrom(new Vec3(86.6, FLOOR_Y + 2.0, 45.0), -52.0f, 8.0f));
		shots(start + 34, "s7_fight", 3, 27, 6);
		at(start + 106, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) stolen shadow: a husk has {} health", husk.getHealth()));
			check(husks.getFirst().getHealth() < 54.0f, "their own shadow should hit them");
		}));
	}

	private void testNightfall(int start) {
		scene(start, 4.0f, 90.5, 47.0, 95.0, 49.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_8));
		shots(start + 8, "s8_fall", 4, 22, 3);
		at(start + 40, () -> look(120.0f, -4.0f));
		at(start + 43, () -> screenshot("s8_around"));
		at(start + 45, () -> look(0.0f, 4.0f));
		at(start + 48, () -> view(CameraType.FIRST_PERSON));
		at(start + 52, () -> screenshot("s8_eyes"));
		at(start + 54, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 70, () -> {
			check(WorldFilter.SHADOW.works(), "the night should run on the graphics card");
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) nightfall: a husk has {} health", husk.getHealth()));
				check(husks.stream().anyMatch(husk -> husk.getHealth() < 58.0f), "the night should bite");
				check(NightfallEntity.of(player()) != null, "the night should last");
			});
			key(GLFW.GLFW_KEY_8);
		});
		at(start + 78, () -> screenshot("s8_lifts"));
		at(start + 100, () -> {
			screenshot("s8_over");
			onServer(() -> check(NightfallEntity.of(player()) == null, "the same key should end the night"));
		});
	}

	private void testShadowGiant(int start) {
		scene(start, 4.0f, 90.5, 48.0, 93.0, 50.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 8, "s9_rise", 4, 28, 4);
		at(start + 42, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 42, "s9_right", 1, 9, 2);
		at(start + 54, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 54, "s9_left", 1, 9, 2);
		at(start + 66, () -> watchFrom(new Vec3(84.0, FLOOR_Y + 3.0, 50.0), -140.0f, -4.0f));
		at(start + 68, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 68, "s9_side", 1, 7, 2);
		at(start + 80, () -> {
			checkHurt("shadow giant", 60.0f);
			onServer(() -> check(husks.getFirst().getHealth() < 45.0f, "three blows should hurt more, but the husk has " + husks.getFirst().getHealth()));
		});
		at(start + 82, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 84, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 84, "s9_eyes", 2, 8, 2);
		at(start + 95, () -> onServer(() -> {
			ShadowGiantEntity giant = ShadowGiantEntity.of(player());
			check(giant != null, "the giant should stay for a while");
			if (giant != null) {
				giant.discard();
			}
		}));
	}

	/** Three skills learned with the mouse, and the whole tree. */
	private void testElementTree(int start, Element element, String name, Skill root, Skill first, Skill second, Skill hovered) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				placeHusks();
				BendingManager.set(player(), new BendingData(100, Map.of(), Map.of(element, BendingData.practiceFor(5) + 90), Set.of()));
			});
		});
		at(start + 4, () -> key(GLFW.GLFW_KEY_K));
		at(start + 22, () -> {
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == element, "K should open the tree of " + element);
			screenshot(name + "_tree_locked");
			clickSkill(root);
		});
		at(start + 29, () -> screenshot(name + "_tree_learning"));
		at(start + 34, () -> clickSkill(first));
		at(start + 38, () -> clickSkill(second));
		at(start + 50, () -> hover(hovered));
		at(start + 53, () -> {
			screenshot(name + "_tree_some");
			check(ElementalModClient.bending().skills().equals(Set.of(root, first, second)), "clicks should learn in the tree of " + element + ", got " + ElementalModClient.bending().skills());
			client.screen.onClose();
			learnElement(element);
		});
		at(start + 56, () -> key(GLFW.GLFW_KEY_K));
		at(start + 74, () -> {
			screenshot(name + "_tree_full");
			client.screen.onClose();
		});
	}

	private void learnElement(Element element) {
		onServer(() -> BendingManager.set(player(), new BendingData(100, Map.of(), Map.of(element, BendingData.practiceFor(BendingData.MAX_LEVEL)), Set.of(Skill.values()))));
	}

	/** Cross Cut and More Hands. */
	private void testShadowSkills(int start) {
		scene(start, 4.0f, 90.5, 46.0, 94.0, 50.0);
		at(start + 5, () -> learnElement(Element.SHADOW));
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 8, "sp_cross", 3, 11, 2);
		at(start + 28, () -> key(GLFW.GLFW_KEY_6));
		at(start + 44, () -> screenshot("sp_hands"));
		at(start + 56, () -> checkHurt("shadow with skills", 58.0f));
	}

	/** The seventh element: all nine moves, its tree and some of its skills. */
	private void testTime(int start) {
		startElement(start, Element.TIME);
		testSecondHand(start + 10);
		testPause(start + 120);
		testSlowZone(start + 220);
		testClockRide(start + 310);
		testRewind(start + 410);
		testFastForward(start + 500);
		testClockFace(start + 590);
		testPastSelf(start + 690);
		testTimeStop(start + 790);
		testElementTree(start + 950, Element.TIME, "to", Skill.FIRST_TICK, Skill.SHARP_HAND, Skill.LONG_PAUSE, Skill.QUICK_TICK);
		testTimeSkills(start + 1030);
	}

	private void testSecondHand(int start) {
		scene(start, 4.0f, 90.5, 48.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 8, "t1_tap", 2, 24, 2);
		at(start + 40, () -> checkHurt("second hand", 57.0f));
		at(start + 42, () -> onServer(() -> placeHusks(89.0, 47.0, 92.0, 50.0)));
		at(start + 46, () -> look(0.0f, 4.0f));
		at(start + 48, () -> hold(numberKey(1), true));
		at(start + 60, () -> screenshot("t1_hold_1"));
		at(start + 84, () -> {
			screenshot("t1_hold_2");
			hold(numberKey(1), false);
		});
		shots(start + 84, "t1_out", 2, 14, 2);
		at(start + 107, () -> checkHurt("large second hand", 54.0f));
	}

	/** A paused target takes nothing until its time runs on, then all of it at once. */
	private void testPause(int start) {
		scene(start, 4.0f, 90.5, 47.0);
		// The hand of the last scene may still have been on its way back.
		at(start + 6, () -> onServer(() -> husks.forEach(husk -> husk.setHealth(60.0f))));
		at(start + 8, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 8, "t2_pause", 2, 10, 2);
		at(start + 22, () -> onServer(() -> {
			Mob husk = husks.getFirst();
			check(Time.isStopped(husk), "the husk should be paused");
			for (int i = 0; i < 3; i++) {
				husk.hurt(player().damageSources().playerAttack(player()), 4.0f);
			}
			check(husk.getHealth() == 60.0f, "the blows should wait, but the husk has " + husk.getHealth());
		}));
		at(start + 26, () -> screenshot("t2_waiting"));
		at(start + 28, () -> watchFrom(new Vec3(88.0, FLOOR_Y + 1.8, 44.6), -46.0f, 4.0f));
		at(start + 31, () -> screenshot("t2_close"));
		at(start + 33, () -> watchFrom(null, 0.0f, 0.0f));
		at(start + 34, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 36, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 36, "t2_all", 1, 7, 2);
		at(start + 50, () -> checkHurt("pause", 51.0f));
	}

	private void testSlowZone(int start) {
		scene(start, 6.0f, 90.5, 53.0);
		at(start + 8, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 8, "t3_grow", 2, 10, 2);
		at(start + 24, () -> onServer(() -> {
			for (int i = 0; i < 4; i++) {
				Arrow arrow = new Arrow(player().serverLevel(), husks.getFirst(), new ItemStack(Items.ARROW), null);
				arrow.setPos(89.6 + 0.6 * i, FLOOR_Y + 1.6, 51.0);
				arrow.shoot(0.0, 0.0, -1.0, 1.6f, 0.0f);
				player().serverLevel().addFreshEntity(arrow);
			}
		}));
		shots(start + 24, "t3_arrows", 4, 24, 5);
		at(start + 52, () -> {
			onServer(() -> check(player().getHealth() == player().getMaxHealth(), "no arrow should get through the slow time"));
			watchFrom(new Vec3(83.0, FLOOR_Y + 3.6, 47.0), -132.0f, 12.0f);
		});
		at(start + 55, () -> screenshot("t3_outside"));
		at(start + 58, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 60, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 60, "t3_end", 2, 8, 3);
	}

	private void testClockRide(int start) {
		scene(start, 10.0f, 90.5, 60.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		at(start + 12, () -> hold(client.options.keyUp, true));
		shots(start + 8, "t4_ride", 2, 26, 4);
		at(start + 36, () -> {
			look(-55.0f, -14.0f);
			hold(client.options.keyJump, true);
		});
		shots(start + 36, "t4_turn", 2, 14, 4);
		at(start + 52, () -> {
			hold(client.options.keyJump, false);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 56, () -> screenshot("t4_front"));
		at(start + 58, () -> view(CameraType.FIRST_PERSON));
		at(start + 62, () -> screenshot("t4_eyes"));
		at(start + 64, () -> {
			check(client.player.position().distanceTo(new Vec3(90.5, FLOOR_Y, 40.0)) > 20.0, "the clock should have come far, but is at " + client.player.position());
			key(GLFW.GLFW_KEY_4);
		});
		at(start + 74, () -> {
			hold(client.options.keyUp, false);
			view(CameraType.THIRD_PERSON_BACK);
			check(client.player.getVehicle() == null, "the same key should end the ride");
		});
	}

	/** Runs away and loses health, and gets both back. */
	private void testRewind(int start) {
		scene(start, 8.0f, 86.0, 44.0);
		// Nothing from before this scene.
		at(start + 5, () -> onServer(() -> Time.forget(player())));
		at(start + 6, () -> {
			hold(client.options.keyUp, true);
			client.player.setSprinting(true);
		});
		at(start + 34, () -> onServer(() -> player().setHealth(8.0f)));
		at(start + 40, () -> hold(client.options.keyUp, false));
		at(start + 46, () -> {
			ElementalMod.LOGGER.info("(smoke) rewind: from {}", client.player.position());
			key(GLFW.GLFW_KEY_5);
		});
		shots(start + 46, "t5_back", 1, 25, 3);
		at(start + 76, () -> {
			check(client.player.getZ() < 42.5, "the player should be back, but is at " + client.player.position());
			onServer(() -> check(player().getHealth() > 15.0f, "their health should be back, but is " + player().getHealth()));
		});
	}

	private void testFastForward(int start) {
		double[] from = {0.0};
		scene(start, 8.0f, 90.5, 66.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_6));
		at(start + 12, () -> hold(client.options.keyUp, true));
		at(start + 20, () -> from[0] = client.player.getZ());
		shots(start + 8, "t6_run", 2, 26, 4);
		at(start + 40, () -> {
			double far = client.player.getZ() - from[0];
			ElementalMod.LOGGER.info("(smoke) fast forward: {} blocks in 20 ticks", far);
			check(far > 6.0, "Fast Forward should be faster than walking, but came " + far + " blocks far in a second");
			look(-70.0f, 8.0f);
		});
		at(start + 46, () -> screenshot("t6_turn"));
		at(start + 50, () -> view(CameraType.FIRST_PERSON));
		at(start + 53, () -> screenshot("t6_eyes"));
		at(start + 56, () -> {
			hold(client.options.keyUp, false);
			key(GLFW.GLFW_KEY_6);
		});
	}

	private void testClockFace(int start) {
		scene(start, 14.0f, 90.5, 47.0, 92.5, 48.5);
		at(start + 8, () -> key(GLFW.GLFW_KEY_7));
		shots(start + 8, "t7_lay", 2, 14, 3);
		at(start + 26, () -> watchFrom(new Vec3(90.5, FLOOR_Y + 6.4, 42.0), 0.0f, 48.0f));
		shots(start + 26, "t7_run", 3, 33, 6);
		at(start + 62, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		shots(start + 62, "t7_twelve", 6, 16, 2);
		at(start + 88, () -> checkHurt("clock face", 50.0f));
	}

	private void testPastSelf(int start) {
		scene(start, 4.0f, 90.5, 47.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_8));
		shots(start + 8, "t8_split", 2, 10, 2);
		at(start + 22, () -> key(GLFW.GLFW_KEY_1));
		at(start + 26, () -> hold(client.options.keyRight, true));
		at(start + 46, () -> hold(client.options.keyRight, false));
		at(start + 50, () -> onServer(() -> ElementalMod.LOGGER.info("(smoke) past self: the husk has {} health before the echo", husks.getFirst().getHealth())));
		at(start + 52, () -> screenshot("t8_there"));
		shots(start + 60, "t8_echo", 1, 13, 2);
		at(start + 90, () -> {
			checkHurt("past self", 55.0f);
			key(GLFW.GLFW_KEY_8);
		});
	}

	/** Everything stands still but the player. Blows and shots of theirs arrive when time runs on. */
	private void testTimeStop(int start) {
		double[] fallen = {0.0};
		scene(start, 4.0f, 90.5, 47.0, 94.0, 49.0);
		at(start + 8, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 8, "t9_stop", 3, 19, 2);
		at(start + 30, () -> onServer(() -> {
			Pig pig = EntityType.PIG.create(player().serverLevel());
			pig.moveTo(86.5, FLOOR_Y + 4.0, 47.0);
			player().serverLevel().addFreshEntity(pig);
			hunter = pig;
			fallen[0] = pig.getY();
			check(husks.stream().allMatch(Time::isStopped), "Time Stop should stop everybody");
			husks.forEach(husk -> husk.hurt(player().damageSources().playerAttack(player()), 6.0f));
		}));
		at(start + 34, () -> key(GLFW.GLFW_KEY_1));
		at(start + 40, () -> hold(client.options.keyRight, true));
		at(start + 48, () -> {
			hold(client.options.keyRight, false);
			check(client.player.getX() < 90.0, "the player should still walk, but is at " + client.player.position());
			screenshot("t9_still");
		});
		at(start + 52, () -> view(CameraType.FIRST_PERSON));
		at(start + 56, () -> {
			screenshot("t9_eyes");
			onServer(() -> check(Math.abs(hunter.getY() - fallen[0]) < 0.1, "who falls should hang in the air, but fell " + (fallen[0] - hunter.getY())));
		});
		at(start + 58, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 62, () -> {
			check(WorldFilter.TIME.works(), "stopped time should run on the graphics card");
			key(GLFW.GLFW_KEY_9);
		});
		shots(start + 62, "t9_resume", 2, 18, 4);
		at(start + 100, () -> {
			checkHurt("time stop", 55.0f);
			onServer(() -> {
				check(husks.stream().noneMatch(Time::isStopped), "time should run on");
				check(hunter.getY() < fallen[0] - 1.0, "the pig should have come down");
			});
		});
	}

	/** Once More and Triple Pause. */
	private void testTimeSkills(int start) {
		scene(start, 4.0f, 90.5, 46.0, 93.0, 48.0);
		at(start + 5, () -> learnElement(Element.TIME));
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 8, "tp_twice", 4, 20, 4);
		at(start + 36, () -> key(GLFW.GLFW_KEY_2));
		at(start + 46, () -> {
			screenshot("tp_pause");
			onServer(() -> check(husks.stream().allMatch(Time::isStopped), "Triple Pause should stop both"));
		});
	}

	private void learnLava() {
		onServer(() -> BendingManager.set(player(), new BendingData(100, Map.of(), Map.of(SubBending.LAVA, BendingData.practiceFor(BendingData.MAX_LEVEL)), Set.of(Skill.values()))));
	}

	/** Tapped it is a small splash, held a bomb that bursts into drops. */
	private void testMagmaBomb(int start) {
		at(start, () -> key(GLFW.GLFW_KEY_1));
		shots(start, "z1_tap", 1, 18, 1);
		at(start + 24, () -> screenshot("z1_puddle"));
		at(start + 30, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) magma bomb: the husk has {} health", husks.getFirst().getHealth());
			check(husks.getFirst().getHealth() < 56.0f && husks.getFirst().isOnFire(), "a Magma Bomb should hurt and burn");
			placeHusks(90.5, 52.0, 93.0, 53.0, 99.0, 60.0);
		}));
		at(start + 34, () -> {
			look(0.0f, 2.0f);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 38, () -> hold(numberKey(1), true));
		shots(start + 38, "z1_grow", 3, 33, 5);
		at(start + 73, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 76, () -> {
			screenshot("z1_big");
			hold(numberKey(1), false);
		});
		shots(start + 76, "z1_throw", 1, 26, 1);
		at(start + 116, () -> {
			screenshot("z1_after");
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) magma bomb: a husk has {} health at {}", husk.getHealth(), husk.position()));
				check(husks.stream().limit(2).allMatch(husk -> husk.getHealth() < 52.0f), "a large bomb should hurt everybody around");
				placeHusks(90.5, 52.0);
			});
			view(CameraType.FIRST_PERSON);
		});
		at(start + 122, () -> hold(numberKey(1), true));
		at(start + 144, () -> {
			screenshot("z1_eyes");
			hold(numberKey(1), false);
		});
		shots(start + 144, "z1_eyes", 2, 10, 2);
	}

	/** Through one husk, and a second one stands in the river behind. */
	private void testLavaSurf(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 58.0));
		});
		at(start + 4, () -> look(0.0f, 10.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_2));
		at(start + 12, () -> hold(client.options.keyUp, true));
		shots(start + 8, "z2_ride", 2, 42, 4);
		at(start + 40, () -> watchFrom(new Vec3(98.0, FLOOR_Y + 3.2, 72.0), 70.0f, 14.0f));
		at(start + 52, () -> {
			watchFrom(null, 0.0f, 0.0f);
			check(husks.getFirst().getHealth() < 55.0f, "the slab should ram whoever is in its way");
			check(client.player.getZ() > 58.0, "the surfer should be far by now, but is at " + client.player.position());
			hold(client.options.keyRight, true);
		});
		shots(start + 52, "z2_turn", 2, 14, 3);
		at(start + 68, () -> {
			hold(client.options.keyRight, false);
			hold(client.options.keyJump, true);
		});
		shots(start + 68, "z2_hop", 2, 14, 3);
		at(start + 72, () -> hold(client.options.keyJump, false));
		at(start + 84, () -> view(CameraType.THIRD_PERSON_FRONT));
		at(start + 88, () -> screenshot("z2_front"));
		at(start + 90, () -> view(CameraType.FIRST_PERSON));
		at(start + 94, () -> screenshot("z2_eyes"));
		at(start + 96, () -> key(GLFW.GLFW_KEY_2));
		at(start + 104, () -> {
			hold(client.options.keyUp, false);
			view(CameraType.THIRD_PERSON_BACK);
			check(client.player.getVehicle() == null, "the same key should end the ride");
			look(180.0f, 14.0f);
		});
		at(start + 112, () -> screenshot("z2_left"));
	}

	/** On the right mouse button. A blow and an arrow do nothing, nobody can walk in it, and it bursts. */
	private void testObsidian(int start) {
		at(start, () -> onServer(() -> placeHusks(90.5, 42.4)));
		at(start + 4, () -> look(0.0f, 12.0f));
		at(start + 6, () -> watchFrom(new Vec3(85.6, FLOOR_Y + 2.2, 43.6), -127.0f, 10.0f));
		at(start + 8, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 8, "z3_close", 1, 17, 2);
		at(start + 30, () -> {
			hold(client.options.keyUp, true);
			onServer(() -> {
				check(ObsidianEntity.of(player()) != null, "the right mouse button should close the shell");
				check(!player().hurt(player().damageSources().mobAttack(husks.getFirst()), 8.0f), "a blow should not get through");
			});
		});
		shots(start + 30, "z3_hit", 1, 5, 2);
		at(start + 42, () -> {
			hold(client.options.keyUp, false);
			check(client.player.getZ() < 40.3, "nobody should walk in the shell, but the player is at " + client.player.position());
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				check(player().getHealth() == player().getMaxHealth(), "nothing should have hurt");
				check(husks.getFirst().getHealth() < 60.0f, "whoever hits it should burn their hand");
			});
		});
		at(start + 45, () -> screenshot("z3_back"));
		at(start + 46, () -> view(CameraType.FIRST_PERSON));
		at(start + 49, () -> screenshot("z3_eyes"));
		at(start + 50, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 54, () -> {
			onServer(() -> {
				husks.getFirst().setHealth(60.0f);
				husks.getFirst().teleportTo(90.5, FLOOR_Y, 43.0);
			});
			click(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		});
		shots(start + 54, "z3_burst", 1, 13, 1);
		at(start + 72, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) obsidian: the husk has {} health at {}", husks.getFirst().getHealth(), husks.getFirst().position());
			check(husks.getFirst().getHealth() < 55.0f, "the shards should hurt");
			check(ObsidianEntity.of(player()) == null, "the shell should be gone");
		}));
	}

	private void testLavaFloor(int start) {
		Vec3[] place = {Vec3.ZERO};
		at(start, () -> onServer(() -> placeHusks(90.5, 50.0, 93.0, 52.0, 100.0, 50.0)));
		at(start + 4, () -> look(0.0f, 9.5f));
		at(start + 6, () -> watchFrom(new Vec3(82.5, FLOOR_Y + 4.6, 43.0), -48.0f, 24.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		shots(start + 8, "z4_melt", 2, 20, 2);
		at(start + 50, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 54, () -> screenshot("z4_back"));
		at(start + 56, () -> {
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) floor: a husk has {} health at {}", husk.getHealth(), husk.position()));
				check(husks.stream().limit(2).allMatch(husk -> husk.getHealth() < 56.0f), "the lake should burn whoever stands in it");
				check(husks.getLast().getHealth() == 60.0f, "it should not burn who stands beside it");
			});
		});
		at(start + 59, () -> screenshot("z4_eyes"));
		at(start + 62, () -> {
			watchFrom(new Vec3(84.5, FLOOR_Y + 3.4, 45.0), -50.0f, 22.0f);
			key(GLFW.GLFW_KEY_4);
		});
		shots(start + 62, "z4_harden", 1, 17, 2);
		at(start + 84, () -> onServer(() -> {
			place[0] = husks.getFirst().position();
			check(Targeting.isHeld(husks.getFirst()), "the stone should hold them");
			husks.getFirst().setDeltaMovement(0.8, 0.3, 0.0);
		}));
		at(start + 96, () -> onServer(() -> check(husks.getFirst().position().distanceTo(place[0]) < 0.8, "nobody should get out of the stone")));
		shots(start + 140, "z4_break", 0, 14, 2);
		at(start + 156, () -> watchFrom(null, 0.0f, 0.0f));
	}

	private void testVolcano(int start) {
		at(start, () -> {
			watchFrom(new Vec3(74.0, FLOOR_Y + 5.0, 42.0), -58.0f, 2.0f);
			onServer(() -> placeHusks(90.5, 53.0, 96.0, 58.0, 84.0, 56.0, 97.0, 46.0));
		});
		at(start + 4, () -> look(0.0f, 7.4f));
		at(start + 8, () -> hold(numberKey(5), true));
		shots(start + 8, "z5_grow", 2, 51, 7);
		at(start + 66, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 72, () -> {
			screenshot("z5_behind");
			hold(numberKey(5), false);
		});
		shots(start + 72, "z5_erupt", 1, 13, 1);
		at(start + 87, () -> watchFrom(new Vec3(68.0, FLOOR_Y + 6.0, 36.0), -55.0f, 0.0f));
		shots(start + 87, "z5_rain", 3, 45, 7);
		at(start + 140, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 143, () -> {
			screenshot("z5_eyes");
			view(CameraType.THIRD_PERSON_BACK);
		});
		shots(start + 225, "z5_sink", 8, 26, 6);
		at(start + 200, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) volcano: a husk has {} health at {}", husk.getHealth(), husk.position()));
			check(husks.getFirst().getHealth() < 45.0f, "the volcano should hurt whoever stands beside it");
			check(husks.stream().filter(husk -> husk.getHealth() < 57.0f).count() > 2, "its bombs should find those further away");
		}));
	}

	/** Chain Eruption, Breaking Wave and Last Gasp. */
	private void testLavaSkills(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 50.0));
			learnLava();
		});
		at(start + 4, () -> look(0.0f, 2.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		at(start + 22, () -> {
			screenshot("zg_chain");
			onServer(() -> check(!player().serverLevel().getEntitiesOfClass(MagmaBombEntity.class, player().getBoundingBox().inflate(24.0)).isEmpty(), "a small bomb should burst into drops"));
		});
		at(start + 40, () -> {
			onServer(() -> placeHusks());
			learnLava();
		});
		at(start + 46, () -> key(GLFW.GLFW_KEY_2));
		at(start + 48, () -> hold(client.options.keyUp, true));
		at(start + 70, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 70, "zg_wave", 2, 8, 2);
		at(start + 75, () -> onServer(() -> check(player().serverLevel().getEntitiesOfClass(MagmaBombEntity.class, player().getBoundingBox().inflate(24.0)).size() > 3, "jumping off should throw drops ahead")));
		at(start + 80, () -> hold(client.options.keyUp, false));
		at(start + 100, () -> {
			onServer(() -> placeHusks(90.5, 58.0));
			learnLava();
		});
		at(start + 104, () -> look(0.0f, 9.0f));
		at(start + 106, () -> key(GLFW.GLFW_KEY_5));
		at(start + 130, () -> onServer(() -> check(!player().serverLevel().getEntitiesOfClass(VolcanoEntity.class, player().getBoundingBox().inflate(40.0)).isEmpty(), "a tap should be enough for a small volcano")));
		at(start + 150, () -> screenshot("zg_small"));
	}

	/** A movement that is cut off in first person must not leave its elbows on the model that everybody sees. */
	private void testStraightArms(int start) {
		at(start, () -> {
			view(CameraType.FIRST_PERSON);
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
			bend(Element.WATER);
		});
		at(start + 4, () -> hold(numberKey(1), true));
		at(start + 18, () -> {
			check(BendingAnimations.isMoving(client.player), "the arms should hold the ball");
			key(GLFW.GLFW_KEY_R);
			hold(numberKey(1), false);
		});
		at(start + 56, () -> {
			view(CameraType.THIRD_PERSON_FRONT);
			hold(client.options.keyShift, true);
		});
		at(start + 62, () -> {
			screenshot("zh_straight");
			check(!BendingAnimations.isMoving(client.player), "the movement should be over");
			hold(client.options.keyShift, false);
			view(CameraType.THIRD_PERSON_BACK);
			check(elbows() == 0.0f, "the arms should hang straight again, but are bent by " + elbows());
		});
	}

	/** How much both elbows of the player model are bent. */
	private float elbows() {
		PlayerRenderer renderer = (PlayerRenderer) client.getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(client.player);
		return Math.abs(((BendableLimb) (Object) renderer.getModel().rightArm).elementalmod$bend())
				+ Math.abs(((BendableLimb) (Object) renderer.getModel().leftArm).elementalmod$bend());
	}

	/** The skills at the ends of the branches, and Fourth Bell. */
	private void testSoundSkills(int start) {
		SoundBarrierEntity[] run = {null};
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 48.0, 93.0, 51.0, 88.0, 53.0));
			learnSound();
		});
		at(start + 4, () -> look(0.0f, 2.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 8, "yg_canon", 6, 14, 2);
		at(start + 32, () -> {
			onServer(() -> {
				check(husks.stream().allMatch(husk -> husk.getHealth() < 60.0f), "with Canon a snap should leap on to two more");
				placeHusks(90.5, 47.0, 93.0, 49.0);
			});
			learnSound();
		});
		at(start + 36, () -> look(0.0f, 2.0f));
		at(start + 40, () -> key(GLFW.GLFW_KEY_4));
		at(start + 210, () -> {
			onServer(() -> {
				ElementalMod.LOGGER.info("(smoke) catchy: {} and {} health", husks.getFirst().getHealth(), husks.getLast().getHealth());
				check(husks.getFirst().getHealth() < 52.0f && EarwormEntity.isIn(husks.getLast()), "with Catchy the tune should jump to the next one");
				placeHusks();
			});
			learnSound();
		});
		at(start + 214, () -> look(0.0f, 2.0f));
		at(start + 218, () -> key(GLFW.GLFW_KEY_2));
		at(start + 260, () -> onServer(() -> {
			check(player().getVehicle() instanceof SoundBarrierEntity, "the run should go on");
			run[0] = player().getVehicle() instanceof SoundBarrierEntity one ? one : null;
			check(run[0] != null && run[0].booms() == 1, "with Quick Step the barrier should be broken by now");
		}));
		at(start + 312, () -> {
			onServer(() -> {
				check(run[0] != null && run[0].booms() == 2, "with Encore the end of the run should bang too");
				placeHusks(90.5, 60.0);
			});
			learnSound();
		});
		at(start + 316, () -> look(0.0f, 2.0f));
		at(start + 320, () -> key(GLFW.GLFW_KEY_5));
		at(start + 418, () -> onServer(() -> check(husks.getFirst().getHealth() == 60.0f, "three rings should not get this far")));
		at(start + 454, () -> onServer(() -> check(husks.getFirst().getHealth() < 60.0f, "the fourth ring should")));
	}

	private void learnSound() {
		onServer(() -> BendingManager.set(player(), new BendingData(100, Map.of(), Map.of(SubBending.SOUND, BendingData.practiceFor(BendingData.MAX_LEVEL)), Set.of(Skill.values()))));
	}

	/** Tapped it cracks on whoever is ahead, held it blasts everybody ahead. */
	private void testSnap(int start) {
		at(start, () -> key(GLFW.GLFW_KEY_1));
		shots(start, "y1_tap", 1, 12, 1);
		at(start + 20, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) snap: the husk has {} health", husks.getFirst().getHealth());
			check(husks.getFirst().getHealth() < 57.0f, "a snap should hit who is ahead");
			placeHusks(90.5, 47.0, 93.0, 48.0, 88.0, 46.0, 97.0, 41.0);
		}));
		at(start + 24, () -> {
			look(0.0f, 2.0f);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 28, () -> hold(numberKey(1), true));
		shots(start + 28, "y1_inhale", 3, 33, 5);
		at(start + 64, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			hold(numberKey(1), false);
		});
		shots(start + 64, "y1_shout", 1, 14, 1);
		at(start + 86, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) shout: a husk has {} health at {}", husk.getHealth(), husk.position()));
			check(husks.stream().limit(3).allMatch(husk -> husk.getHealth() < 50.0f), "a shout should hit everybody ahead");
			check(husks.getLast().getHealth() == 60.0f, "it should not hit who stands beside the player");
			placeHusks(90.5, 48.0);
		}));
		at(start + 90, () -> {
			look(0.0f, 2.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 94, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 94, "y1_eyes", 1, 9, 2);
		at(start + 106, () -> {
			onServer(() -> placeHusks(90.5, 48.0));
			watchFrom(new Vec3(97.0, FLOOR_Y + 2.4, 43.0), 90.0f, 6.0f);
		});
		at(start + 112, () -> hold(numberKey(1), true));
		at(start + 136, () -> hold(numberKey(1), false));
		shots(start + 136, "y1_side", 1, 7, 1);
	}

	/** Two husks stand about where the sound barrier breaks. */
	private void testSoundBarrier(int start) {
		float[] place = {0.0f};
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(94.0, 62.0, 87.0, 63.0));
		});
		at(start + 4, () -> look(0.0f, 6.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 8, "y2_run", 4, 40, 6);
		shots(start + 8, "y2_boom", 42, 62, 1);
		at(start + 31, () -> place[0] = (float) client.player.getZ());
		at(start + 74, () -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) sound barrier: a husk has {} health at {}", husk.getHealth(), husk.position()));
			ElementalMod.LOGGER.info("(smoke) sound barrier: {} after 22 ticks, {} after 66", place[0], client.player.getZ());
			check(husks.stream().anyMatch(husk -> husk.getHealth() < 56.0f), "the boom should hurt who is close");
			check(client.player.getZ() > 75.0, "the runner should be far by now, but is at " + client.player.position());
			view(CameraType.FIRST_PERSON);
		});
		at(start + 78, () -> screenshot("y2_eyes"));
		at(start + 80, () -> view(CameraType.THIRD_PERSON_FRONT));
		at(start + 84, () -> screenshot("y2_front"));
		at(start + 124, () -> check(client.player.getVehicle() == null, "the run should be over"));
	}

	/** On the right mouse button. An arrow shatters, and a blow comes back. */
	private void testHum(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 42.0));
		});
		at(start + 4, () -> look(0.0f, 12.0f));
		at(start + 8, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 8, "y3_start", 2, 14, 2);
		at(start + 30, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_FRONT);
			onServer(() -> {
				check(HumEntity.of(player()) != null, "the right mouse button should start to hum");
				Arrow arrow = EntityType.ARROW.create(player().serverLevel());
				arrow.moveTo(80.5, FLOOR_Y + 1.4, 40.0);
				arrow.setDeltaMovement(1.6, 0.05, 0.0);
				player().serverLevel().addFreshEntity(arrow);
			});
		});
		shots(start + 30, "y3_arrow", 3, 9, 1);
		at(start + 44, () -> onServer(() -> {
			check(player().getHealth() == player().getMaxHealth(), "the arrow should not arrive");
			check(player().serverLevel().getEntitiesOfClass(Arrow.class, player().getBoundingBox().inflate(4.0)).isEmpty(), "the arrow should be gone");
			player().hurt(player().damageSources().mobAttack(husks.getFirst()), 6.0f);
		}));
		shots(start + 44, "y3_blow", 1, 6, 1);
		at(start + 56, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) hum: the husk has {} health at {}, the player {}", husks.getFirst().getHealth(), husks.getFirst().position(), player().getHealth());
			check(husks.getFirst().getHealth() < 60.0f && husks.getFirst().getZ() > 42.5, "whoever hits the player should stagger back");
		}));
		at(start + 60, () -> view(CameraType.FIRST_PERSON));
		at(start + 66, () -> screenshot("y3_eyes"));
		at(start + 70, () -> view(CameraType.THIRD_PERSON_FRONT));
		shots(start + 104, "y3_end", 2, 14, 2);
		at(start + 130, () -> onServer(() -> check(HumEntity.of(player()) == null, "the hum should be over")));
	}

	private void testEarworm(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 47.0));
		});
		at(start + 4, () -> look(0.0f, 2.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		shots(start + 8, "y4_send", 2, 16, 2);
		at(start + 34, () -> watchFrom(new Vec3(92.2, FLOOR_Y + 2.1, 43.4), 25.0f, 4.0f));
		shots(start + 34, "y4_sway", 2, 34, 4);
		at(start + 70, () -> onServer(() -> check(EarwormEntity.isIn(husks.getFirst()), "the tune should still play")));
		shots(start + 100, "y4_burst", 1, 25, 2);
		at(start + 140, () -> {
			watchFrom(null, 0.0f, 0.0f);
			onServer(() -> {
				ElementalMod.LOGGER.info("(smoke) earworm: the husk has {} health", husks.getFirst().getHealth());
				check(husks.getFirst().getHealth() < 52.0f, "the last note should burst");
				check(!EarwormEntity.isIn(husks.getFirst()), "the tune should be over");
			});
		});
	}

	private void testGreatBell(int start) {
		at(start, () -> {
			onServer(() -> placeHusks(90.5, 46.0, 101.0, 44.0, 90.5, 56.0));
			look(0.0f, 4.0f);
			watchFrom(new Vec3(103.0, FLOOR_Y + 5.0, 27.0), 42.0f, 4.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 8, "y5_rise", 3, 24, 3);
		shots(start + 8, "y5_ring", 26, 38, 2);
		at(start + 48, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		shots(start + 48, "y5_back", 4, 24, 2);
		at(start + 78, () -> view(CameraType.FIRST_PERSON));
		shots(start + 78, "y5_eyes", 4, 16, 2);
		at(start + 96, () -> look(0.0f, -62.0f));
		at(start + 98, () -> screenshot("y5_above"));
		at(start + 110, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) great bell: a husk has {} health at {}", husk.getHealth(), husk.position()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < 55.0f), "the last ring should reach everybody");
			check(husks.getFirst().getHealth() < husks.getLast().getHealth(), "who is close should be hit by every ring");
		}));
	}

	/** Air that carries no sound carries none of this. */
	private void testSilenced(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> placeHusks(90.5, 45.0));
			key(GLFW.GLFW_KEY_B);
			look(0.0f, 50.0f);
		});
		at(start + 6, () -> key(GLFW.GLFW_KEY_4));
		at(start + 20, () -> {
			key(GLFW.GLFW_KEY_B);
			look(0.0f, 2.0f);
		});
		at(start + 24, () -> key(GLFW.GLFW_KEY_1));
		at(start + 36, () -> onServer(() -> {
			check(husks.getFirst().getHealth() == 60.0f, "nothing should be heard in Dead Air, the husk has " + husks.getFirst().getHealth());
			player().serverLevel().getEntitiesOfClass(DeadAirEntity.class, player().getBoundingBox().inflate(40.0)).forEach(Entity::discard);
		}));
	}

	/** What the puppet has left before it is wrung. The other husk has struck back by then. */
	private float puppetHealth;

	/** One husk is made to walk over to another and beat it. */
	private void testPuppet(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 46.0, 95.0, 50.0));
		});
		at(start + 4, () -> {
			look(0.0f, 16.0f);
			watchFrom(new Vec3(93.6, FLOOR_Y + 1.9, 47.4), 114.0f, 4.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 8, "x1_seize", 2, 30, 2);
		at(start + 40, () -> {
			look(-24.0f, 2.0f);
			watchFrom(new Vec3(97.6, FLOOR_Y + 2.0, 45.0), 62.0f, 6.0f);
		});
		shots(start + 40, "x1_drag", 2, 14, 1);
		at(start + 56, () -> watchFrom(new Vec3(100.4, FLOOR_Y + 2.2, 49.0), 72.0f, 6.0f));
		shots(start + 56, "x1_close", 1, 30, 1);
		at(start + 88, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 92, () -> screenshot("x1_back"));
		at(start + 96, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) puppet: a husk has {} health at {}", husk.getHealth(), husk.position()));
				check(husks.getFirst().distanceTo(husks.get(1)) < 3.5f, "the puppet should be dragged to the other husk, it is at " + husks.getFirst().position());
				check(husks.get(1).getHealth() < 56.0f, "the puppet should strike the other husk");
				check(husks.get(1).getLastHurtByMob() == husks.getFirst(), "the blow should come from the puppet, so the other one turns on it");
				check(husks.getFirst().getY() > FLOOR_Y + 0.15 && husks.getFirst().getY() < FLOOR_Y + 0.6, "the puppet should float above the ground, it is at " + husks.getFirst().position());
				puppetHealth = husks.getFirst().getHealth();
			});
			view(CameraType.FIRST_PERSON);
			client.options.hideGui = true;
		});
		at(start + 100, () -> screenshot("x1_eyes"));
		at(start + 104, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 104, "x1_wring", 1, 9, 2);
		at(start + 118, () -> onServer(() -> {
			check(husks.getFirst().getHealth() < puppetHealth - 5.0f, "wringing should hurt the puppet, it has " + husks.getFirst().getHealth());
			check(PuppetEntity.of(player()) == null, "the hold should be gone");
		}));
	}

	private void testHeartstop(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 45.5));
		});
		at(start + 4, () -> look(0.0f, -2.0f));
		at(start + 8, () -> hold(numberKey(3), true));
		shots(start + 8, "x2_back", 3, 30, 3);
		at(start + 40, () -> watchFrom(new Vec3(95.6, FLOOR_Y + 2.4, 42.6), 90.0f, 4.0f));
		shots(start + 40, "x2_side", 2, 20, 3);
		at(start + 62, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		shots(start + 62, "x2_eyes", 2, 20, 3);
		at(start + 84, () -> hold(numberKey(3), false));
		shots(start + 84, "x2_fling", 1, 11, 2);
		at(start + 104, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) heartstop: the husk has {} health at {}", husks.getFirst().getHealth(), husks.getFirst().position());
			check(husks.getFirst().getHealth() < 48.0f, "every heartbeat should hurt");
			check(husks.getFirst().getZ() > 48.0, "letting go should fling the husk away");
			check(HeartstopEntity.of(player()) == null, "the heart should be gone");
			placeHusks();
			Mob bones = EntityType.SKELETON.create(player().serverLevel());
			bones.setNoAi(true);
			bones.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			bones.moveTo(90.5, FLOOR_Y, 45.5, 180.0f, 0.0f);
			player().serverLevel().addFreshEntity(bones);
			hunter = bones;
		}));
		at(start + 112, () -> key(GLFW.GLFW_KEY_3));
		at(start + 118, () -> onServer(() -> {
			check(HeartstopEntity.of(player()) == null, "a skeleton has no heart");
			check(BendingManager.get(player()).water() >= 99, "a refused move should cost nothing");
		}));
	}

	/** On the right mouse button. Three husks heal the player. */
	private void testTransfusion(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				placeHusks(90.5, 46.5, 94.0, 45.0, 87.0, 45.0);
				player().setHealth(8.0f);
				player().getFoodData().setFoodLevel(10);
			});
		});
		at(start + 4, () -> look(0.0f, 6.0f));
		at(start + 8, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 8, "x3_back", 3, 27, 4);
		at(start + 38, () -> watchFrom(new Vec3(96.4, FLOOR_Y + 4.4, 37.6), 48.0f, 24.0f));
		shots(start + 38, "x3_side", 1, 25, 4);
		at(start + 70, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) transfusion: a husk has {} health", husk.getHealth()));
			ElementalMod.LOGGER.info("(smoke) transfusion: the player has {} health", player().getHealth());
			check(husks.stream().allMatch(husk -> husk.getHealth() < 54.0f), "all three should lose blood");
			check(player().getHealth() > 14.0f, "the blood should heal the player, they have " + player().getHealth());
		}));
		at(start + 74, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> placeHusks(90.5, 46.5, 94.0, 45.0));
		});
		at(start + 78, () -> key(GLFW.GLFW_KEY_4));
		shots(start + 78, "x3_eyes", 4, 20, 4);
	}

	/** Whoever stands beside the target is stabbed too. */
	private void testRedThorns(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 47.0, 92.0, 47.8));
		});
		at(start + 4, () -> look(0.0f, 4.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 8, "x5_back", 2, 14, 2);
		at(start + 34, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) red thorns: a husk has {} health", husk.getHealth()));
				check(husks.stream().allMatch(husk -> husk.getHealth() < 60.0f), "the thorns should stab both");
				placeHusks(90.5, 47.0, 92.0, 47.8);
			});
			watchFrom(new Vec3(94.4, FLOOR_Y + 1.8, 44.0), 48.0f, 6.0f);
		});
		at(start + 40, () -> {
			look(0.0f, 4.0f);
			key(GLFW.GLFW_KEY_1);
		});
		shots(start + 40, "x5_side", 2, 24, 2);
	}

	private void testBloodMoon(int start) {
		at(start, () -> {
			onServer(() -> {
				placeHusks(88.0, 47.0, 93.5, 46.0);
				player().setHealth(8.0f);
				player().getFoodData().setFoodLevel(10);
			});
			look(0.0f, 0.0f);
			watchFrom(new Vec3(102.0, FLOOR_Y + 3.4, 32.0), 42.0f, -12.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 8, "x6_rise", 4, 30, 4);
		at(start + 60, () -> screenshot("x6_drink_a"));
		at(start + 72, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			look(0.0f, -38.0f);
		});
		at(start + 78, () -> screenshot("x6_eyes_up"));
		at(start + 80, () -> look(0.0f, 4.0f));
		at(start + 86, () -> screenshot("x6_eyes"));
		at(start + 90, () -> view(CameraType.THIRD_PERSON_FRONT));
		at(start + 104, () -> screenshot("x6_drink_b"));
		at(start + 106, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 106, "x6_pour", 3, 39, 4);
		at(start + 156, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) blood moon: a husk has {} health", husk.getHealth()));
			ElementalMod.LOGGER.info("(smoke) blood moon: the player has {} health", player().getHealth());
			check(husks.stream().allMatch(husk -> husk.getHealth() < 58.0f), "the moon should drink from both");
			check(player().getHealth() > 9.5f, "the moon should heal its owner, they have " + player().getHealth());
		}));
	}

	/** A sub bending has a level, points and a tree of its own. */
	private void testSubTree(int start, SubBending sub, String name, Skill root, Skill second, Skill hovered) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			client.options.hideGui = false;
			bend(sub.element());
			if (BendingMode.sub() != sub) {
				key(GLFW.GLFW_KEY_B);
			}
			onServer(() -> {
				placeHusks();
				BendingManager.set(player(), new BendingData(100, Map.of(), Map.of(sub, BendingData.practiceFor(5) + 90), Set.of()));
			});
		});
		at(start + 14, () -> screenshot(name + "_hud"));
		at(start + 16, () -> key(GLFW.GLFW_KEY_K));
		at(start + 34, () -> {
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == sub, "K should open the tree of " + sub.id());
			screenshot(name + "_tree_locked");
			clickSkill(root);
		});
		at(start + 39, () -> screenshot(name + "_tree_learning"));
		at(start + 46, () -> clickSkill(second));
		at(start + 58, () -> hover(hovered));
		at(start + 61, () -> {
			screenshot(name + "_tree_some");
			check(ElementalModClient.bending().skills().equals(Set.of(root, second)), "clicks should learn in the tree of " + sub.id() + ", got " + ElementalModClient.bending().skills());
			client.screen.onClose();
			onServer(() -> BendingManager.set(player(), new BendingData(100, Map.of(), Map.of(sub, BendingData.practiceFor(BendingData.MAX_LEVEL)), Set.of(Skill.values()))));
		});
		at(start + 64, () -> key(GLFW.GLFW_KEY_K));
		at(start + 80, () -> {
			screenshot(name + "_tree_full");
			client.screen.onClose();
		});
	}

	/** Held it goes through to those who stand close by. */
	private void testThunderbolt(int start) {
		at(start, () -> {
			bend(Element.FIRE);
			key(GLFW.GLFW_KEY_B);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 50.0, 94.0, 51.0, 95.5, 54.0));
		});
		at(start + 4, () -> {
			check(BendingMode.sub() == SubBending.LIGHTNING, "B should switch from fire to lightning");
			look(0.0f, 2.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 8, "x8_tap", 1, 15, 1);
		at(start + 30, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) thunderbolt: a husk has {} health after a tap", husk.getHealth()));
			check(husks.getFirst().getHealth() < 58.0f, "a tap should strike who is ahead");
			placeHusks(90.5, 50.0, 94.0, 51.0, 95.5, 54.0);
		}));
		at(start + 34, () -> {
			look(0.0f, 2.0f);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 38, () -> hold(numberKey(1), true));
		shots(start + 38, "x8_gather", 3, 33, 3);
		at(start + 76, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 80, () -> screenshot("x8_eyes"));
		at(start + 82, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			hold(numberKey(1), false);
		});
		shots(start + 82, "x8_strike", 1, 16, 1);
		at(start + 106, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) thunderbolt: a husk has {} health after a full one", husk.getHealth()));
			check(husks.getFirst().getHealth() < 48.0f, "a full bolt should hit hard");
			check(husks.stream().allMatch(husk -> husk.getHealth() < 60.0f), "it should leap on to the others");
			placeHusks(90.5, 50.0);
		}));
		at(start + 110, () -> {
			view(CameraType.FIRST_PERSON);
			look(0.0f, 2.0f);
		});
		at(start + 114, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 114, "x8_eyes_shot", 2, 10, 2);
	}

	/** Through a husk, to where the player looked. */
	private void testFlash(int start) {
		at(start, () -> {
			onServer(() -> placeHusks(90.5, 45.0));
			look(0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 8, "x9_flash", 1, 15, 1);
		at(start + 30, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) flash: the player is at {}, the husk has {} health", player().position(), husks.getFirst().getHealth());
			check(player().getZ() > 48.0, "the flash should carry the player through, they are at " + player().position());
			check(husks.getFirst().getHealth() < 58.0f, "whoever stands in the way should be hurt");
		}));
	}

	/** A husk hits the player and gets it back. */
	private void testRedirect(int start) {
		at(start, () -> {
			onServer(() -> placeHusks(90.5, 43.0));
			look(0.0f, 4.0f);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 8, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 8, "xa_wait", 2, 10, 2);
		at(start + 20, () -> onServer(() -> {
			player().invulnerableTime = 0;
			player().hurt(player().damageSources().mobAttack(husks.getFirst()), 8.0f);
			check(player().getHealth() == player().getMaxHealth(), "an open hand should take in the blow, they have " + player().getHealth());
		}));
		shots(start + 20, "xa_through", 1, 17, 1);
		at(start + 44, () -> {
			onServer(() -> {
				ElementalMod.LOGGER.info("(smoke) redirect: the husk has {} health", husks.getFirst().getHealth());
				check(husks.getFirst().getHealth() < 50.0f, "the blow should go back to who dealt it");
				placeHusks();
			});
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 50, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		at(start + 58, () -> screenshot("xa_eyes"));
	}

	private void testBallLightning(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(89.0, 47.0, 92.5, 48.0));
			look(0.0f, 4.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		shots(start + 8, "xb_form", 1, 13, 2);
		at(start + 30, () -> watchFrom(new Vec3(95.6, FLOOR_Y + 2.6, 43.4), 45.0f, 10.0f));
		shots(start + 30, "xb_zap", 4, 40, 4);
		at(start + 74, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) ball lightning: a husk has {} health", husk.getHealth()));
				check(husks.stream().anyMatch(husk -> husk.getHealth() < 57.0f), "the ball should zap who is near");
			});
			key(GLFW.GLFW_KEY_4);
		});
		shots(start + 74, "xb_burst", 1, 13, 2);
		at(start + 100, () -> onServer(() -> husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) ball lightning: a husk has {} health after the burst", husk.getHealth()))));
	}

	private void testThunderstorm(int start) {
		at(start, () -> {
			onServer(() -> placeHusks(88.5, 49.0, 92.5, 50.0));
			look(0.0f, 4.0f);
			watchFrom(new Vec3(104.0, FLOOR_Y + 3.0, 27.0), 38.0f, -18.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 8, "xc_gather", 3, 27, 3);
		at(start + 44, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 44, "xc_strike", 1, 10, 1);
		at(start + 58, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			look(12.0f, 2.0f);
		});
		at(start + 64, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 64, "xc_eyes", 1, 6, 1);
		at(start + 74, () -> look(0.0f, -50.0f));
		at(start + 80, () -> screenshot("xc_above"));
		at(start + 82, () -> look(0.0f, 2.0f));
		for (int i = 0; i < 4; i++) {
			at(start + 86 + 10 * i, () -> key(GLFW.GLFW_KEY_5));
		}
		at(start + 124, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) thunderstorm: a husk has {} health", husk.getHealth()));
				check(husks.stream().anyMatch(husk -> husk.getHealth() < 52.0f), "the bolts should hit where the player looks");
			});
		});
	}

	private void testFireDance(int start) {
		at(start, () -> {
			bend(Element.FIRE);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(94.0, 42.0, 86.5, 39.0, 90.5, 48.0));
		});
		at(start + 2, () -> check(BendingMode.sub() == null, "the next element should come without blood"));
		at(start + 6, () -> look(0.0f, 10.0f));
		at(start + 8, () -> hold(numberKey(9), true));
		shots(start + 8, "x4_back", 2, 22, 2);
		at(start + 32, () -> watchFrom(new Vec3(100.0, FLOOR_Y + 5.6, 36.0), 55.0f, 28.0f));
		shots(start + 32, "x4_side", 2, 24, 2);
		at(start + 58, () -> hold(numberKey(9), false));
		shots(start + 58, "x4_crack", 1, 19, 1);
		at(start + 84, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) fire dance: a husk has {} health", husk.getHealth()));
			check(husks.stream().limit(2).allMatch(husk -> husk.getHealth() < 56.0f), "the lashes should hit who is close");
			check(husks.get(2).getHealth() < 54.0f, "the crack should hit who is ahead");
			placeHusks(90.5, 46.0);
		}));
		at(start + 88, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			look(0.0f, 5.0f);
		});
		at(start + 92, () -> hold(numberKey(9), true));
		shots(start + 92, "x4_eyes", 4, 22, 3);
		at(start + 116, () -> hold(numberKey(9), false));
		shots(start + 116, "x4_eyes_crack", 2, 12, 2);
		at(start + 136, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks());
		});
		// A tap is still a whole turn.
		at(start + 140, () -> key(GLFW.GLFW_KEY_9));
		at(start + 150, () -> check(FireDanceEntity.of(client.player) != null, "a tap should still dance"));
		at(start + 180, () -> check(FireDanceEntity.of(client.player) == null, "the dance should be over"));
	}

	/** The coal has to jump over to the second husk and burst there. */
	private void testHotPotato(int start) {
		at(start, () -> onServer(() -> placeHusks(90.5, 47.0, 91.6, 47.6)));
		at(start + 4, () -> {
			look(0.0f, 2.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 8, "ya_throw", 1, 9, 2);
		at(start + 20, () -> watchFrom(new Vec3(93.6, FLOOR_Y + 1.9, 44.2), 38.0f, 6.0f));
		shots(start + 20, "ya_carried", 4, 80, 19);
		shots(start + 104, "ya_burst", 1, 15, 2);
		at(start + 126, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the coal a husk has {} health", husk.getHealth()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < 57.0f), "the coal should have been on both husks");
			check(husks.stream().anyMatch(husk -> husk.getHealth() < 52.0f), "the coal should burst");
		}));
	}

	/** The sweep has to hit all three, and only the one in the middle is yanked over. */
	private void testFireWhip(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 48.0, 85.5, 45.0, 95.0, 46.0));
		});
		at(start + 4, () -> look(0.0f, 4.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_8));
		shots(start + 8, "yw_back", 1, 28, 1);
		at(start + 40, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the whip a husk has {} health at {}", husk.getHealth(), husk.position()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < 57.0f), "the whip should hit everybody ahead");
			check(husks.getFirst().distanceTo(player()) < 3.2f, "the whip should yank the one in the middle over, they are at " + husks.getFirst().position());
			check(husks.getFirst().getHealth() < husks.get(1).getHealth() - 2.0f, "the one it yanks should be hurt twice");
			check(husks.stream().skip(1).allMatch(husk -> husk.distanceTo(player()) > 6.0f), "the others should stay away");
			placeHusks(90.5, 48.0, 85.5, 45.0);
		}));
		at(start + 44, () -> {
			look(0.0f, 4.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 50, () -> key(GLFW.GLFW_KEY_8));
		shots(start + 50, "yw_eyes", 2, 26, 2);
		at(start + 90, () -> {
			onServer(() -> placeHusks(90.5, 48.5));
			watchFrom(new Vec3(97.5, FLOOR_Y + 5.4, 37.0), 42.0f, 28.0f);
		});
		at(start + 98, () -> key(GLFW.GLFW_KEY_8));
		shots(start + 98, "yw_side", 2, 26, 2);
		// With nobody there it only cracks.
		at(start + 140, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_FRONT);
			onServer(() -> placeHusks());
		});
		at(start + 146, () -> key(GLFW.GLFW_KEY_8));
		shots(start + 146, "yw_miss", 1, 17, 2);
		at(start + 170, () -> check(StreamSupport.stream(client.level.entitiesForRendering().spliterator(), false).noneMatch(FireWhipEntity.class::isInstance),
				"the whip should be gone"));
	}

	/** By night, because they have to light up the place. The light exists only on the client. */
	private void testFireflies(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				player().serverLevel().setDayTime(18000);
				placeHusks(90.5, 50.0);
			});
		});
		at(start + 4, () -> look(0.0f, 6.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_6));
		shots(start + 8, "yb_rise", 3, 12, 3);
		at(start + 44, () -> {
			screenshot("yb_night");
			view(CameraType.FIRST_PERSON);
			check(client.level.getBrightness(LightLayer.BLOCK, client.player.blockPosition().above()) >= 12, "fireflies should light up the place");
			onServer(() -> check(player().serverLevel().getBlockStates(player().getBoundingBox().inflate(3.0)).noneMatch(state -> state.is(Blocks.LIGHT)),
					"the light should not be in the real world"));
		});
		at(start + 50, () -> {
			screenshot("yb_eyes");
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 54, () -> look(0.0f, 2.0f));
		at(start + 56, () -> key(GLFW.GLFW_KEY_6));
		shots(start + 56, "yb_dive", 2, 26, 4);
		at(start + 104, () -> {
			onServer(() -> {
				ElementalMod.LOGGER.info("(smoke) after the fireflies the husk has {} health", husks.getFirst().getHealth());
				check(husks.getFirst().getHealth() < 50.0f, "all fireflies should sting, health is " + husks.getFirst().getHealth());
				player().serverLevel().setDayTime(6000);
			});
			check(client.level.getBlockStates(client.player.getBoundingBox().inflate(6.0)).noneMatch(state -> state.is(Blocks.LIGHT)), "no light should be left behind");
		});
	}

	private void testPhoenix(int start) {
		at(start, () -> onServer(() -> placeHusks(90.0, 54.0, 92.0, 55.0)));
		at(start + 4, () -> {
			look(0.0f, 2.0f);
			watchFrom(new Vec3(90.5, FLOOR_Y + 3.0, 26.0), 0.0f, -15.0f);
		});
		at(start + 8, () -> hold(numberKey(7), true));
		shots(start + 8, "yd_rise", 6, 46, 8);
		at(start + 58, () -> hold(numberKey(7), false));
		shots(start + 58, "yd_circle", 10, 60, 5);
		at(start + 122, () -> watchFrom(new Vec3(101.0, FLOOR_Y + 4.0, 47.0), 70.0f, 0.0f));
		at(start + 126, () -> key(GLFW.GLFW_KEY_7));
		shots(start + 126, "yd_dive", 2, 40, 2);
		at(start + 172, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the phoenix a husk has {} health at {}", husk.getHealth(), husk.position()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < 48.0f), "the phoenix should hit both husks");
		}));
	}

	/** Whoever would die while it is out comes back instead. */
	private void testRebirth(int start) {
		at(start, () -> {
			onServer(() -> placeHusks());
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 4, () -> key(GLFW.GLFW_KEY_7));
		at(start + 36, () -> onServer(() -> {
			player().invulnerableTime = 0;
			player().hurt(player().damageSources().generic(), 1000.0f);
			check(player().isAlive() && player().getHealth() >= 9.0f, "the phoenix should bring its owner back, health is " + player().getHealth());
			check(BendingManager.get(player()).cooldownRemaining(Abilities.PHOENIX.id(), player().level().getGameTime()) > 2000, "after that it should need much longer");
		}));
		shots(start + 36, "ye_rebirth", 2, 26, 3);
	}

	/** It throws the player high up, and the fall does not hurt. Then it throws a husk. */
	private void testLaunchPad(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks());
		});
		at(start + 4, () -> look(30.0f, 4.0f));
		at(start + 6, () -> key(GLFW.GLFW_KEY_6));
		shots(start + 6, "yf_self", 1, 13, 1);
		at(start + 22, () -> {
			ElementalMod.LOGGER.info("(smoke) the pillar threw the player to {}", client.player.position());
			check(client.player.getY() > FLOOR_Y + 7.0, "the pillar should throw the player far up, they are at " + client.player.position());
		});
		at(start + 74, () -> {
			watchFrom(null, 0.0f, 0.0f);
			onServer(() -> {
				check(player().getHealth() == player().getMaxHealth(), "the fall after it should not hurt, health is " + player().getHealth());
				placeHusks(90.5, 48.0);
			});
		});
		at(start + 78, () -> {
			look(0.0f, 2.0f);
			watchFrom(new Vec3(97.0, FLOOR_Y + 3.0, 43.0), 58.0f, -6.0f);
		});
		at(start + 82, () -> key(GLFW.GLFW_KEY_6));
		shots(start + 82, "yf_husk", 2, 18, 2);
		at(start + 95, () -> onServer(() -> {
			Husk husk = husks.getFirst();
			ElementalMod.LOGGER.info("(smoke) the pillar threw the husk to {}, health {}", husk.position(), husk.getHealth());
			check(husk.getHealth() < 56.0f && husk.getY() > FLOOR_Y + 3.0, "the pillar should throw the husk");
		}));
	}

	private void testFissure(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 46.0, 91.0, 49.0, 90.0, 52.0));
		});
		at(start + 4, () -> {
			look(0.0f, 14.0f);
			view(CameraType.THIRD_PERSON_BACK);
			watchFrom(new Vec3(94.6, FLOOR_Y + 4.6, 39.4), 26.0f, 26.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_7));
		shots(start + 8, "yg_open", 2, 26, 2);
		at(start + 38, () -> {
			onServer(() -> check(husks.stream().allMatch(husk -> husk.getVehicle() instanceof FissureEntity && husk.getY() < FLOOR_Y - 0.6), "all three husks should be in the crack"));
			husks.forEach(husk -> check(client.level.getEntity(husk.getId()).getY() < FLOOR_Y - 0.6, "the client should see them in the crack too"));
		});
		at(start + 40, () -> key(GLFW.GLFW_KEY_7));
		shots(start + 40, "yg_shut", 1, 17, 2);
		at(start + 62, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the crack a husk has {} health at {}", husk.getHealth(), husk.position()));
				check(husks.stream().allMatch(husk -> husk.getHealth() < 50.0f && husk.getY() > FLOOR_Y - 0.1), "the crack should crush all three and spit them out");
				placeHusks(90.5, 48.0);
			});
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 64, () -> look(0.0f, 14.0f));
		at(start + 66, () -> key(GLFW.GLFW_KEY_7));
		at(start + 86, () -> screenshot("yg_eyes"));
	}

	/** It takes most of a blow and loses one rock. The other seven fly at the husk. */
	private void testStoneArmor(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.5, 50.0));
		});
		at(start + 4, () -> {
			look(0.0f, 2.0f);
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_8));
		shots(start + 8, "yh_don", 1, 25, 3);
		at(start + 40, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				player().invulnerableTime = 0;
				player().hurt(player().damageSources().mobAttack(husks.getFirst()), 10.0f);
				StoneArmorEntity armor = StoneArmorEntity.of(player());
				ElementalMod.LOGGER.info("(smoke) with stone armor a blow of 10 leaves {} health", player().getHealth());
				check(armor != null && Integer.bitCount(armor.left()) == StoneArmorEntity.PIECES - 1, "a blow should break one rock");
				check(player().getHealth() > 14.0f, "stone armor should take most of a blow, health is " + player().getHealth());
			});
		});
		at(start + 46, () -> {
			screenshot("yh_back");
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 52, () -> screenshot("yh_eyes"));
		at(start + 54, () -> {
			look(0.0f, 2.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 58, () -> key(GLFW.GLFW_KEY_8));
		shots(start + 58, "yh_shoot", 2, 16, 1);
		at(start + 90, () -> onServer(() -> {
			ElementalMod.LOGGER.info("(smoke) after the rocks the husk has {} health", husks.getFirst().getHealth());
			check(husks.getFirst().getHealth() < 48.0f, "most rocks should hit, health is " + husks.getFirst().getHealth());
			check(StoneArmorEntity.of(player()) == null, "after that no armor should be left");
		}));
	}

	/** Small it fights by itself. Grown its owner rides it and lets it slam. */
	private void testGolem(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(92.5, 50.0, 88.5, 51.0));
		});
		at(start + 4, () -> {
			look(0.0f, 2.0f);
			watchFrom(new Vec3(93.5, FLOOR_Y + 2.4, 48.6), 158.0f, 4.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 8, "yi_rise", 3, 33, 5);
		at(start + 43, () -> watchFrom(new Vec3(97.0, FLOOR_Y + 2.8, 45.0), 52.0f, 8.0f));
		shots(start + 44, "yi_fight", 2, 44, 3);
		at(start + 96, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the fight a husk has {} health at {}", husk.getHealth(), husk.position()));
				check(husks.stream().anyMatch(husk -> husk.getHealth() < 54.0f), "the golem should fight by itself");
				GolemEntity golem = GolemEntity.of(player());
				check(golem != null, "the golem should still be there");
				if (golem != null) {
					golem.kill();
				}
			});
			watchFrom(new Vec3(97.0, FLOOR_Y + 2.8, 43.0), 40.0f, 8.0f);
		});
		shots(start + 96, "yi_crumble", 2, 10, 4);
		at(start + 112, () -> onServer(() -> placeHusks(90.5, 56.0, 92.0, 57.0)));
		at(start + 114, () -> {
			look(0.0f, 2.0f);
			watchFrom(new Vec3(95.0, FLOOR_Y + 2.6, 51.0), 152.0f, -4.0f);
		});
		at(start + 116, () -> hold(numberKey(9), true));
		shots(start + 116, "yi_grow", 10, 50, 10);
		at(start + 170, () -> hold(numberKey(9), false));
		at(start + 176, () -> key(GLFW.GLFW_KEY_9));
		at(start + 184, () -> {
			check(client.player.getVehicle() instanceof GolemEntity, "the same key should put the player on the shoulder");
			screenshot("yi_ride");
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 188, () -> {
			screenshot("yi_ride_eyes");
			view(CameraType.THIRD_PERSON_BACK);
			hold(client.options.keyUp, true);
		});
		at(start + 196, () -> screenshot("yi_ride_behind"));
		at(start + 210, () -> {
			hold(client.options.keyUp, false);
			ElementalMod.LOGGER.info("(smoke) the golem carried the player to {}", client.player.position());
			check(client.player.getZ() > 46.0, "the rider should steer the golem, they are at " + client.player.position());
			watchFrom(client.player.position().add(8.0, 0.0, -2.0), 62.0f, 6.0f);
		});
		at(start + 214, () -> key(GLFW.GLFW_KEY_9));
		shots(start + 214, "yi_slam", 2, 22, 2);
		at(start + 244, () -> {
			onServer(() -> husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the slam a husk has {} health at {}", husk.getHealth(), husk.position())));
			hold(client.options.keyShift, true);
		});
		at(start + 250, () -> {
			hold(client.options.keyShift, false);
			check(!client.player.isPassenger(), "sneak should get off the golem");
			screenshot("yi_off");
		});
	}

	/** Everything that is shot at the player has to circle around them, and then fly where they look. */
	private void testStormEye(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				player().serverLevel().setDayTime(6000);
				spawnDummy();
				player().setHealth(player().getMaxHealth());
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
			});
		});
		at(start + 6, () -> key(GLFW.GLFW_KEY_2));
		for (int tick = 2; tick <= 11; tick += 3) {
			String name = "wa_form_%02d".formatted(tick);
			at(start + 7 + tick, () -> screenshot(name));
		}
		shootAround(start + 20, 1);
		at(start + 30, () -> screenshot("wa_caught_30"));
		at(start + 36, () -> screenshot("wa_caught_36"));
		at(start + 40, () -> {
			screenshot("wa_caught_40");
			onServer(() -> {
				StormEyeEntity eye = StormEyeEntity.around(player());
				check(eye != null && eye.getPassengers().size() == 5, "the wind should carry all five, but it has " + (eye == null ? "ended" : eye.getPassengers()));
				check(player().getHealth() == player().getMaxHealth(), "nothing may reach the player, health is " + player().getHealth());
			});
			view(CameraType.FIRST_PERSON);
		});
		at(start + 43, () -> screenshot("wb_first_43"));
		at(start + 46, () -> {
			screenshot("wb_first_46");
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 49, () -> {
			screenshot("wb_front");
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 50, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		for (int tick = 53; tick <= 68; tick += 3) {
			String name = "wb_throw_%02d".formatted(tick);
			at(start + tick, () -> screenshot(name));
		}
		at(start + 80, () -> onServer(() -> {
			check(StormEyeEntity.around(player()) == null, "the right button should have ended the wind");
			check(dummy.getHealth() <= dummy.getMaxHealth() - 8.0f, "what was caught should hit the cow, its health is " + dummy.getHealth());
			check(player().getHealth() == player().getMaxHealth(), "the throw must not hurt the player, health is " + player().getHealth());
			dummy.discard();
		}));
	}

	/** Two arrows, two water shots and a fireball from all sides. */
	private void shootAround(int start, int pause) {
		at(start, () -> onServer(() -> shoot(new Arrow(player().level(), 0.0, 0.0, 0.0, new ItemStack(Items.ARROW), null), 60.0, 1.8f)));
		at(start + 2 * pause, () -> onServer(() -> shoot(new WaterShotEntity(player().level(), dummy, 0.0f), -50.0, 1.4f)));
		at(start + 4 * pause, () -> onServer(() -> shoot(new WaterShotEntity(player().level(), dummy, 0.7f), 10.0, 1.4f)));
		at(start + 6 * pause, () -> onServer(() -> shoot(new Arrow(player().level(), 0.0, 0.0, 0.0, new ItemStack(Items.ARROW), null), 170.0, 1.8f)));
		at(start + 8 * pause, () -> onServer(() -> shoot(new SmallFireball(player().level(), dummy, new Vec3(0.0, 0.0, -1.0)), 95.0, 1.0f)));
	}

	/** Lets something fly at the player from 6 blocks away. The angle is seen from straight ahead, in degrees. */
	private void shoot(Projectile projectile, double angle, float speed) {
		Vec3 out = Vec3.directionFromRotation(0.0f, (float) angle);
		projectile.setOwner(dummy);
		projectile.setPos(player().position().add(out.scale(6.0)).add(0.0, 1.2, 0.0));
		projectile.shoot(-out.x, 0.0, -out.z, speed, 0.0f);
		player().level().addFreshEntity(projectile);
	}

	private void testBalloon(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 8.5, 0.0f, 0.0f);
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				spawnVictim();
			});
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_3));
		at(start + 9, () -> onServer(() -> {
			// Other bodies swell as well. Their balloons belong to the villager, so the key leaves them alone.
			for (Mob other : List.of(spawn(EntityType.HUSK, -2.5), spawn(EntityType.COW, 4.0), spawn(EntityType.SHEEP, -5.5), spawn(EntityType.CHICKEN, 6.5))) {
				player().level().addFreshEntity(new BalloonEntity(player().level(), victim, other));
			}
		}));
		// So the player does not stand before them.
		at(start + 10, () -> client.player.setYRot(12.0f));
		for (int tick = 11; tick <= 33; tick += 2) {
			String name = "wc_pump_%02d".formatted(tick);
			at(start + tick, () -> screenshot(name));
		}
		at(start + 46, () -> {
			screenshot("wd_float_a");
			client.options.fov().set(30);
		});
		at(start + 49, () -> {
			screenshot("wd_float_close");
			view(CameraType.FIRST_PERSON);
		});
		at(start + 52, () -> screenshot("wd_first"));
		at(start + 54, () -> {
			onServer(() -> check(victim.getY() > LAKE_Y + 1.6, "the villager should float, it is at " + victim.position()));
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 56, () -> key(GLFW.GLFW_KEY_3));
		for (int tick = 58; tick <= 100; tick += 3) {
			String name = "we_fly_%03d".formatted(tick);
			at(start + tick, () -> screenshot(name));
		}
		at(start + 140, () -> onServer(() -> {
			check(!Targeting.isHeld(victim), "the balloon should be over");
			check(victim.getHealth() <= victim.getMaxHealth() - 7.0f, "the landing should hurt the villager, health is " + victim.getHealth());
			player().serverLevel().getEntitiesOfClass(Mob.class, player().getBoundingBox().inflate(40)).forEach(Entity::discard);
		}));
	}

	/** The skill tree of wind: opens for the element in the slots, learns, and V shows the one of water. */
	private void testWindTree(int start) {
		at(start, () -> onServer(() -> BendingManager.set(player(), new BendingData(100, Map.of(), BendingData.practiceFor(5) + 90, Set.of()))));
		at(start + 4, () -> key(GLFW.GLFW_KEY_K));
		at(start + 8, () -> screenshot("t0_opening"));
		at(start + 22, () -> {
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == Element.WIND, "K should open the tree of wind");
			screenshot("t1_locked");
			clickSkill(Skill.FIRST_BREEZE);
		});
		at(start + 29, () -> screenshot("t2_learning"));
		at(start + 38, () -> clickSkill(Skill.TAILWIND));
		at(start + 41, () -> clickSkill(Skill.WIDE_EYE));
		at(start + 49, () -> screenshot("t3_learning"));
		at(start + 58, () -> hover(Skill.SLINGSHOT));
		at(start + 61, () -> {
			screenshot("t4_hover");
			check(ElementalModClient.bending().skills().equals(Set.of(Skill.FIRST_BREEZE, Skill.TAILWIND, Skill.WIDE_EYE)),
					"clicks should learn in the tree of wind too, got " + ElementalModClient.bending().skills());
			client.screen.onClose();
			onServer(() -> BendingManager.set(player(),
					new BendingData(100, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values()))));
		});
		at(start + 64, () -> key(GLFW.GLFW_KEY_K));
		at(start + 78, () -> {
			screenshot("t5_full");
			client.screen.keyPressed(GLFW.GLFW_KEY_V, 0, 0);
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == Element.FIRE, "V should show the tree of fire");
			client.screen.keyPressed(GLFW.GLFW_KEY_V, 0, 0);
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == Element.EARTH, "V should show the tree of earth");
			client.screen.keyPressed(GLFW.GLFW_KEY_V, 0, 0);
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == Element.INK, "V should show the tree of ink");
			client.screen.keyPressed(GLFW.GLFW_KEY_V, 0, 0);
		});
		at(start + 87, () -> {
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == Element.WATER, "V should show the tree of water");
			screenshot("t6_water");
			client.screen.onClose();
			onServer(() -> {
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				testPointsCommand();
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
			});
		});
	}

	/** The command gives points to one element, stops at the last level and is closed to who has no cheats. */
	private void testPointsCommand() {
		command(0, "bending points wind 10");
		check(BendingManager.get(player()).points(Element.WIND) == 0, "without cheats nobody should get points");
		command(2, "bending points wind 10");
		BendingData some = BendingManager.get(player());
		check(some.points(Element.WIND) == 10 && some.points(Element.WATER) == 0, "the command should give wind 10 points, got " + some);
		command(2, "bending points wind 25");
		command(2, "bending points wind 1");
		check(BendingManager.get(player()).points(Element.WIND) == BendingData.MAX_LEVEL, "points should stop at the last level, got "
				+ BendingManager.get(player()));
	}

	private void command(int permission, String command) {
		player().getServer().getCommands().performPrefixedCommand(player().createCommandSourceStack().withPermission(permission), command);
	}

	/** What the skills of wind do, and that nobody loses speed when they get on the ball or off it. */
	private void testWindSkills(int start) {
		double[] slowest = {9.0, 9.0};
		double[] fastestArrow = {0.0};
		double[] highest = {-999.0};
		Vec3[] last = new Vec3[1];
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				BendingData old = BendingData.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
						"{\"water\":80,\"cooldown_ends\":{},\"practice\":500,\"skills\":[\"water_sense\"]}")).getOrThrow();
				check(old.practiceIn(Element.WATER) == 500 && old.practiceIn(Element.WIND) == 500 && old.has(Skill.WATER_SENSE),
						"an old save should keep its practice and skills, got " + old);
				BendingData again = BendingData.CODEC.parse(JsonOps.INSTANCE,
						BendingData.CODEC.encodeStart(JsonOps.INSTANCE, old.withPractice(Element.WIND, 7)).getOrThrow()).getOrThrow();
				check(again.practiceIn(Element.WATER) == 500 && again.practiceIn(Element.WIND) == 507, "a save should keep each element apart, got " + again);
				BendingData all = new BendingData(100, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values()));
				BendingManager.set(player(), all);
				check(all.cooldownOf(Abilities.BALLOON) == 112, "wind should wait 30% less with every skill, got " + all.cooldownOf(Abilities.BALLOON));
				int ground = player().serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, 60, 40);
				player().teleportTo(player().serverLevel(), 60.5, ground, 40.5, 0.0f, 8.0f);
			});
		});
		at(start + 3, () -> {
			hold(client.options.keySprint, true);
			hold(client.options.keyUp, true);
		});
		at(start + 22, () -> key(GLFW.GLFW_KEY_1));
		for (int tick = 23; tick <= 60; tick++) {
			int now = tick;
			at(start + tick, () -> {
				// Against its own place of the last tick. The old position of the game follows when the server sets the player back.
				Vec3 place = client.player.position();
				double moved = last[0] == null ? 1.0 : (place.z - last[0].z);
				last[0] = place;
				highest[0] = Math.max(highest[0], client.player.getY());
				if (now <= 30) {
					slowest[0] = Math.min(slowest[0], moved);
				} else if (now >= 52) {
					slowest[1] = Math.min(slowest[1], moved);
				}
				if (now == 38) {
					check(client.player.getVehicle() instanceof WhirlballEntity, "key 1 should raise the ball during a sprint");
					check(moved > 0.7, "Tailwind should make the ball faster than 0.66 blocks a tick, got " + moved);
					screenshot("s0_ride");
				} else if (now == 39 || now == 46) {
					hold(client.options.keyJump, true);
				} else if (now == 41 || now == 48) {
					hold(client.options.keyJump, false);
				} else if (now == 47) {
					screenshot("s1_sky_step");
				} else if (now == 51) {
					key(GLFW.GLFW_KEY_1);
				} else if (now == 56) {
					screenshot("s2_got_off");
					check(!client.player.isPassenger(), "key 1 should end the ride in the air");
					check(client.player.hasEffect(MobEffects.SLOW_FALLING), "Feather Fall should let the player float down");
				} else if (now == 60) {
					hold(client.options.keyUp, false);
					hold(client.options.keySprint, false);
					ElementalMod.LOGGER.info("(smoke) slowest getting on {}, getting off {}, highest {}", slowest[0], slowest[1], highest[0]);
					check(slowest[0] > 0.2, "getting on the ball should not cost speed, slowest was " + slowest[0]);
					check(slowest[1] > 0.6, "getting off the ball should not cost speed, slowest was " + slowest[1]);
				}
			});
		}
		at(start + 62, () -> onServer(() -> {
			player().removeAllEffects();
			player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 9.0, 0.0f, 14.0f);
		}));
		at(start + 68, () -> key(GLFW.GLFW_KEY_4));
		at(start + 82, () -> {
			screenshot("s3_deep_silence");
			onServer(() -> {
				DeadAirEntity field = DeadAirEntity.of(player(), false);
				check(field != null && field.radius() == 12.0f, "Deep Silence should plant 12 blocks of silence");
				if (field != null) {
					field.discard();
				}
			});
		});
		at(start + 84, () -> key(GLFW.GLFW_KEY_2));
		Arrow[] arrow = new Arrow[1];
		at(start + 90, () -> onServer(() -> {
			arrow[0] = new Arrow(player().level(), player().getX() + 3.4, player().getY() + 1.0, player().getZ() + 7.0, new ItemStack(Items.ARROW), null);
			arrow[0].setNoGravity(true);
			arrow[0].setDeltaMovement(0.0, 0.0, -1.5);
			player().level().addFreshEntity(arrow[0]);
		}));
		at(start + 98, () -> onServer(() -> {
			StormEyeEntity eye = StormEyeEntity.around(player());
			check(eye != null && eye.hasPassenger(arrow[0]), "Wide Eye should catch an arrow that passes 3.4 blocks away");
		}));
		at(start + 100, () -> key(GLFW.GLFW_KEY_2));
		for (int tick = 101; tick <= 116; tick++) {
			at(start + tick, () -> onServer(() -> {
				if (!arrow[0].isPassenger()) {
					fastestArrow[0] = Math.max(fastestArrow[0], arrow[0].getDeltaMovement().length());
				}
			}));
		}
		at(start + 118, () -> onServer(() -> {
			check(fastestArrow[0] > 1.9, "Slingshot should fling the arrow at about 2.1, got " + fastestArrow[0]);
			spawnVictim();
			BendingManager.startCooldown(player(), Abilities.BALLOON);
			victim.hurt(player().damageSources().thrown(new BalloonEntity(player().level(), player(), victim), player()), 1000.0f);
			check(BendingManager.get(player()).cooldownRemaining(Abilities.BALLOON.id(), player().level().getGameTime()) == 0,
					"Second Wind should make the balloon ready again");
			BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
		}));
	}
	/** Silence on the ground and around a head. With ALSOFT_DRIVERS=null it also checks how loud sounds really are. */
	private void testDeadAir(int start) {
		SoundInstance music = SimpleSoundInstance.forMusic(SoundEvents.MUSIC_CREATIVE.value());
		Vec3 inField = new Vec3(2.5, LAKE_Y + 1.0, LAKE_Z - 4.5);
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 9.0, 0.0f, 14.0f);
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
			});
			client.getSoundManager().play(music);
		});
		at(start + 7, () -> checkVolume(music, false, "before the silence"));
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		for (int tick = 10; tick <= 19; tick += 3) {
			String name = "xa_plant_%02d".formatted(tick);
			at(start + tick, () -> screenshot(name));
		}
		at(start + 20, () -> {
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				check(DeadAirEntity.of(player(), false) != null, "key 4 at the ground should plant the silence");
				Mob husk = spawn(EntityType.HUSK, -4.0);
				husk.moveTo(-4.0, LAKE_Y, LAKE_Z - 4.5, 0.0f, 0.0f);
				husk.setYHeadRot(0.0f);
				husk.setTarget(player());
			});
		});
		at(start + 24, () -> client.level.playLocalSound(inField.x, inField.y, inField.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0f, 1.0f, false));
		at(start + 27, () -> screenshot("xa_inside"));
		at(start + 28, () -> {
			checkVolume(music, true, "inside of the field");
			onServer(() -> {
				Mob husk = player().serverLevel().getEntitiesOfClass(Mob.class, player().getBoundingBox().inflate(12)).getFirst();
				check(husk.getTarget() == null, "a husk that hears nothing and looks away should not notice the player");
				check(DeadAirEntity.swallows(player().serverLevel(), inField, null), "a warden should not hear what happens in the field");
				husk.discard();
				player().setNoGravity(true);
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y + 7.0, LAKE_Z - 19.0, 0.0f, 22.0f);
			});
		});
		SoundInstance inside = new SimpleSoundInstance(SoundEvents.MUSIC_DISC_CAT.value(), SoundSource.RECORDS, 4.0f, 1.0f,
				RandomSource.create(), inField.x, inField.y, inField.z);
		at(start + 40, () -> client.getSoundManager().play(inside));
		for (int tick = 42; tick <= 50; tick += 4) {
			String name = "xb_outside_%02d".formatted(tick);
			at(start + tick, () -> screenshot(name));
		}
		at(start + 51, () -> {
			checkVolume(music, false, "outside of the field");
			checkVolume(inside, true, "from inside of the field");
			client.getSoundManager().stop(inside);
			onServer(() -> {
				player().setNoGravity(false);
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 9.0, 0.0f, 14.0f);
			});
		});
		at(start + 56, () -> key(GLFW.GLFW_KEY_4));
		at(start + 59, () -> {
			screenshot("xb_gone");
			onServer(() -> {
				check(DeadAirEntity.of(player(), false) == null, "key 4 should take the silence back");
				spawnVictim();
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 7.5, 0.0f, 2.0f);
			});
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 65, () -> key(GLFW.GLFW_KEY_4));
		at(start + 66, () -> client.player.setYRot(14.0f));
		for (int tick = 68; tick <= 77; tick += 3) {
			String name = "xc_head_%02d".formatted(tick);
			at(start + tick, () -> screenshot(name));
		}
		at(start + 80, () -> {
			view(CameraType.FIRST_PERSON);
			client.options.fov().set(40);
			client.player.setYRot(0.0f);
			client.level.playLocalSound(inField.x, inField.y, inField.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0f, 1.0f, false);
		});
		at(start + 84, () -> screenshot("xc_head_close_a"));
		at(start + 88, () -> {
			screenshot("xc_head_close_b");
			checkVolume(music, false, "with the silence around somebody else");
			onServer(() -> {
				DeadAirEntity worn = DeadAirEntity.of(player(), true);
				check(worn != null && worn.target() == victim, "key 4 at the villager should make it deaf");
				// Now the player gets one. It is somebody else's, so there must be nothing to see.
				player().level().addFreshEntity(new DeadAirEntity(player().level(), victim, player()));
				if (worn != null) {
					worn.discard();
				}
			});
		});
		at(start + 108, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			checkVolume(music, true, "with the silence around the own head");
		});
		at(start + 110, () -> {
			screenshot("xd_deaf_unseen");
			onServer(() -> victim.discard());
		});
		at(start + 119, () -> client.getSoundManager().stop(music));
	}

	private void checkVolume(SoundInstance sound, boolean silent, String when) {
		float silence = Silence.of(sound);
		check(silent ? silence > 0.95f : silence < 0.05f, "a sound " + when + " should be " + (silent ? "silent" : "heard") + ", swallowed is " + silence);
		try {
			if (SoundProbe.device() != null) {
				float volume = SoundProbe.volumeOf(sound);
				ElementalMod.LOGGER.info("(smoke) {} the sound card gets volume {}, device {}", when, volume, SoundProbe.device());
				check(silent ? volume < 0.0002f : volume > 0.001f, "the volume " + when + " should be " + (silent ? "nothing" : "normal") + ", is " + volume);
			}
		} catch (ReflectiveOperationException e) {
			failures.add("could not read the volume: " + e);
		}
	}

	/** Someone who stands beside the villager and stays there. */
	private Mob spawn(EntityType<? extends Mob> type, double x) {
		Mob mob = type.create(player().serverLevel());
		mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
		mob.moveTo(x, LAKE_Y, LAKE_Z - 1.5, 180.0f, 0.0f);
		player().serverLevel().addFreshEntity(mob);
		return mob;
	}

	/** The skills at the ends of the branches, two of them against husks that come at the player. */
	private void testLastSkills(int start) {
		Mob[] husks = new Mob[1];
		double[] most = new double[2];
		Vec3[] from = new Vec3[2];
		boolean[] crashed = new boolean[1];

		// Healing Spring
		at(start, () -> onServer(() -> {
			player().serverLevel().getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, client.getSingleplayerServer());
			learnAll();
			player().setHealth(10.0f);
			player().teleportTo(player().serverLevel(), 0.5, LAKE_Y - 2.0, LAKE_Z + 0.5, 0.0f, 8.0f);
		}));
		at(start + 46, () -> onServer(() -> {
			check(player().isInWater(), "the player should be in the lake, but is at " + player().position());
			check(player().getHealth() >= 11.0f && player().getHealth() <= 12.0f, "Healing Spring should give back 1 or 2 within 46 ticks, health is " + player().getHealth());
			player().setHealth(player().getMaxHealth());

			// Long Arms: a target that five blocks of reach would leave alone.
			husks[0] = husk(6.2);
			husks[0].setNoAi(true);
			BendingManager.tryCast(player(), Abilities.OCTOPUS.id());
		}));
		at(start + 72, () -> screenshot("y0_long_arms"));
		at(start + 82, () -> onServer(() -> {
			check(husks[0].getHealth() < husks[0].getMaxHealth(), "Long Arms should strike someone 6 blocks away");
			BendingManager.tryCast(player(), Abilities.OCTOPUS.id());
			husks[0].discard();
		}));

		// Rip Current, on land, where the wave rides 0.44 without it.
		at(start + 90, () -> onServer(() -> {
			learnAll();
			BendingManager.tryCast(player(), Abilities.WATER_SURF.id());
		}));
		at(start + 93, () -> hold(client.options.keyUp, true));
		for (int tick = 120; tick <= 130; tick++) {
			int now = tick;
			at(start + tick, () -> {
				Vec3 place = client.player.position();
				if (from[0] != null) {
					most[0] = Math.max(most[0], place.z - from[0].z);
				}
				from[0] = place;
				if (now == 130) {
					screenshot("y1_rip_current");
					hold(client.options.keyUp, false);
					check(most[0] > 0.5 && most[0] < 0.62, "Rip Current should ride 0.55 blocks a tick on land, got " + most[0]);
					onServer(() -> BendingManager.tryCast(player(), Abilities.WATER_SURF.id()));
				}
			});
		}

		// Bowl Over
		at(start + 140, () -> onServer(() -> {
			husks[0] = husk(20.0);
		}));
		// Right after the teleport. The way there must not count as speed.
		at(start + 141, () -> onServer(() -> BendingManager.tryCast(player(), Abilities.WHIRLBALL.id())));
		at(start + 145, () -> check(client.player.isPassenger() && client.player.position().distanceTo(new Vec3(90.5, client.player.getY(), 40.5)) < 3.0,
				"the ball must not race off after a teleport, the rider is at " + client.player.position()));
		at(start + 146, () -> hold(client.options.keyUp, true));
		int[] hit = new int[1];
		for (int tick = 147; tick <= 190; tick++) {
			int now = tick;
			at(start + tick, () -> onServer(() -> {
				double speed = husks[0].getDeltaMovement().horizontalDistance();
				if (hit[0] == 0 && speed > 0.6) {
					hit[0] = now;
				}
				if (hit[0] > 0 && (now - hit[0] == 3 || now - hit[0] == 7)) {
					client.execute(() -> screenshot("y2_bowl_over_" + (now - hit[0])));
				}
				most[1] = Math.max(most[1], speed);
			}));
		}
		at(start + 192, () -> {
			hold(client.options.keyUp, false);
			onServer(() -> {
				check(most[1] > 0.6, "Bowl Over should knock the husk away, its highest speed was " + most[1]);
				check(husks[0].getHealth() > husks[0].getMaxHealth() - 3.0f, "Bowl Over should not hurt, health is " + husks[0].getHealth());
				BendingManager.tryCast(player(), Abilities.WHIRLBALL.id());
				husks[0].discard();
			});
		});

		// Storm Wall
		at(start + 205, () -> onServer(() -> {
			husks[0] = husk(2.0);
			BendingManager.tryCast(player(), Abilities.STORM_EYE.id());
			most[1] = 0.0;
		}));
		at(start + 209, () -> screenshot("y3_storm_wall_a"));
		at(start + 212, () -> screenshot("y3_storm_wall_b"));
		for (int tick = 206; tick <= 230; tick++) {
			if (tick != 209 && tick != 212) {
				at(start + tick, () -> onServer(() -> most[1] = Math.max(most[1], husks[0].distanceTo(player()))));
			}
		}
		at(start + 232, () -> onServer(() -> {
			check(most[1] > 3.8, "Storm Wall should throw the husk back, it was at most " + most[1] + " away");
			BendingManager.tryCast(player(), Abilities.STORM_EYE.id());
			husks[0].discard();
		}));

		// Crash Landing: somebody always stands beside where the balloon comes down.
		at(start + 240, () -> onServer(() -> {
			learnAll();
			spawnVictim();
			from[1] = player().position().add(0.0, 0.0, 6.0);
			victim.teleportTo(from[1].x, from[1].y, from[1].z);
			husks[0] = husk(12.0);
			player().level().addFreshEntity(new BalloonEntity(player().level(), player(), victim));
		}));
		at(start + 266, () -> onServer(() -> BalloonEntity.of(player()).prick(player().position())));
		for (int tick = 267; tick <= 345; tick++) {
			at(start + tick, () -> onServer(() -> {
				if (husks[0].getHealth() == husks[0].getMaxHealth()) {
					husks[0].teleportTo(victim.getX() + 1.6, from[1].y, victim.getZ());
				} else if (!crashed[0]) {
					crashed[0] = true;
					client.execute(() -> screenshot("y4_crash_landing"));
				}
			}));
		}
		at(start + 347, () -> onServer(() -> {
			float hurt = husks[0].getMaxHealth() - husks[0].getHealth();
			check(hurt > 2.5f && hurt <= 3.5f, "Crash Landing should hurt who stands beside it by 3.5 less armor, got " + hurt);
			husks[0].discard();
			victim.discard();
			player().setHealth(player().getMaxHealth());
			player().serverLevel().getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(true, client.getSingleplayerServer());
			BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
		}));
	}

	/** Every skill, all water and no waits. */
	private void learnAll() {
		BendingManager.set(player(), new BendingData(150, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values())));
	}

	/** Puts the player on the open field, and a husk that far ahead of them. */
	private Mob husk(double ahead) {
		ServerLevel level = player().serverLevel();
		int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 90, 40);
		player().teleportTo(level, 90.5, ground, 40.5, 0.0f, 8.0f);
		Mob husk = EntityType.HUSK.create(level);
		husk.moveTo(90.5, ground, 40.5 + ahead, 180.0f, 0.0f);
		level.addFreshEntity(husk);
		return husk;
	}

	/** Short presses of jump on a ride over hills, where the ball hardly ever sits still. Every one has to be a hop. */
	private void testHops(int start) {
		int x = 120;
		int presses = 7;
		int[] ground = new int[1];
		double[] highest = new double[presses];
		at(start, () -> onServer(() -> {
			ServerLevel level = player().serverLevel();
			ground[0] = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, 40);
			BlockPos.betweenClosed(x - 3, ground[0], 40, x + 3, ground[0] + 3, 290).forEach(pos -> {
				if (pos.getY() < ground[0] + hill(pos.getZ())) {
					level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			});
			BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of(Skill.FIRST_BREEZE, Skill.TAILWIND, Skill.HIGH_HOP)));
			player().teleportTo(level, x + 0.5, ground[0] + hill(40), 40.5, 0.0f, 8.0f);
		}));
		at(start + 12, () -> key(GLFW.GLFW_KEY_1));
		at(start + 18, () -> hold(client.options.keyUp, true));
		for (int i = 0; i < presses; i++) {
			int press = i;
			int from = start + 36 + press * 35;
			at(from, () -> hold(client.options.keyJump, true));
			for (int tick = 1; tick <= 16; tick++) {
				int now = tick;
				at(from + tick, () -> {
					if (now == 2) {
						hold(client.options.keyJump, false);
					} else if (now == 10 && press == 1) {
						screenshot("x0_hop_hills");
					}
					highest[press] = Math.max(highest[press],
							client.player.getY() - ground[0] - hill(client.player.getBlockZ()) - WhirlballEntity.HEIGHT);
				});
			}
		}
		at(start + 36 + presses * 35, () -> {
			hold(client.options.keyUp, false);
			ElementalMod.LOGGER.info("(smoke) hops over hills went this high: {}", Arrays.stream(highest).mapToObj("%.1f"::formatted).toList());
			check(Arrays.stream(highest).allMatch(height -> height > 2.5), "every press should be a hop, also over hills, heights are " + Arrays.toString(highest));
			onServer(() -> check(player().getHealth() == player().getMaxHealth(), "hops must not hurt, health is " + player().getHealth()));
		});
		at(start + 38 + presses * 35, () -> key(GLFW.GLFW_KEY_1));
	}

	/** Height of the hills at a place: up four blocks and down again, two blocks of way for each. */
	private static int hill(int z) {
		int along = Math.floorMod(z, 16);
		return Math.min(along, 16 - along) / 2;
	}

	/** The ride on a ball of air: up onto it, over the lake with a hop, and off again. */
	private void testWhirlball(int start) {
		at(start, () -> {
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			onServer(() -> {
				player().serverLevel().setDayTime(6000);
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 8.5, 0.0f, 10.0f);
				// The scene before ended with a fall, which must not count here.
				player().resetFallDistance();
				player().setHealth(player().getMaxHealth());
			});
		});
		at(start + 6, () -> key(GLFW.GLFW_KEY_1));
		for (int tick = 1; tick <= 19; tick += 3) {
			String name = "w7_mount_%02d".formatted(tick);
			at(start + 7 + tick, () -> screenshot(name));
		}
		at(start + 30, () -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		at(start + 33, () -> {
			screenshot("w7_sit_back");
			check(client.player.getVehicle() instanceof WhirlballEntity, "key 1 should raise the ball");
			check(Math.abs(client.player.getY() - LAKE_Y - WhirlballEntity.HEIGHT) < 0.3, "the ball should hover, the rider is at " + client.player.position());
			hold(client.options.keyUp, true);
		});
		at(start + 45, () -> screenshot("w8_ride_back"));
		at(start + 50, () -> hold(client.options.keyJump, true));
		at(start + 52, () -> hold(client.options.keyJump, false));
		at(start + 56, () -> screenshot("w8_hop_a"));
		at(start + 60, () -> {
			screenshot("w8_hop_b");
			check(client.player.getY() > LAKE_Y + WhirlballEntity.HEIGHT + 2.0, "jump should make the ball hop, the rider is at " + client.player.position());
		});
		for (int tick = 66; tick <= 76; tick += 2) {
			String name = "w8_land_%02d".formatted(tick);
			at(start + tick, () -> screenshot(name));
		}
		at(start + 77, () -> client.options.setCameraType(CameraType.FIRST_PERSON));
		at(start + 80, () -> {
			screenshot("w8_first_person");
			check(client.player.getZ() > LAKE_Z + 8.0, "the ball should have crossed the lake, the rider is at " + client.player.position());
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			hold(client.options.keyRight, true);
		});
		for (int tick = 82; tick <= 90; tick += 4) {
			String name = "w8_curve_%02d".formatted(tick);
			at(start + tick, () -> {
				client.player.setYRot(client.player.getYRot() + 14.0f);
				screenshot(name);
			});
		}
		at(start + 92, () -> {
			hold(client.options.keyRight, false);
			hold(client.options.keyUp, false);
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		// By now it has come down from the high edge behind the lake.
		at(start + 122, () -> {
			check(client.player.getY() < LAKE_Y - 3.0, "the ball should have dropped off the edge, the rider is at " + client.player.position());
			check(client.player.getVehicle() instanceof WhirlballEntity ball && ball.surfaceBelow(ball.position()) != null
					&& ball.getY() - ball.surfaceBelow(ball.position()).y() < 2.5, "the ball should have landed, the rider is at " + client.player.position());
			onServer(() -> {
				check(BendingManager.get(player()).water() == BendingData.MAX_WATER, "wind must not touch the water, left are " + BendingManager.get(player()).water());
				check(player().getHealth() == player().getMaxHealth(), "the ride must not hurt, health is " + player().getHealth());
			});
			key(GLFW.GLFW_KEY_1);
		});
		at(start + 125, () -> screenshot("w9_end"));
		at(start + 134, () -> {
			check(client.player.getVehicle() == null, "key 1 should end the ride");
			onServer(() -> check(player().serverLevel().getEntitiesOfClass(WhirlballEntity.class, player().getBoundingBox().inflate(40)).isEmpty(), "the ball should be gone afterwards"));
		});
	}

	/** Looks at a scene from any place. The player's own body is not drawn meanwhile. Null goes back to their eyes. */
	private void watchFrom(Vec3 place, float yaw, float pitch) {
		client.options.setCameraType(CameraType.FIRST_PERSON);
		client.options.hideGui = place != null;
		if (place == null) {
			client.setCameraEntity(client.player);
			return;
		}
		ArmorStand camera = new ArmorStand(client.level, place.x, place.y - 1.77, place.z);
		camera.setYRot(yaw);
		camera.setYHeadRot(yaw);
		camera.yHeadRotO = yaw;
		camera.setXRot(pitch);
		camera.setOldPosAndRot();
		client.setCameraEntity(camera);
	}

	/** The three moves of the last slots: the reflection, the wall and the whale. */
	private void testNewWater(int start) {
		// Health grows back, so the damage itself is counted.
		float[] lost = {0.0f};
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof Player) {
				lost[0] += taken;
				ElementalMod.LOGGER.info("(smoke) the player lost {} to {} at {}", taken, source.getMsgId(), entity.position());
			}
		});
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			bend(Element.WATER);
			onServer(() -> {
				player().serverLevel().setDayTime(6000);
				player().setHealth(player().getMaxHealth());
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 5.5, 0.0f, 12.0f);
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				// A mob that is really after the player.
				hunter = EntityType.HUSK.create(player().serverLevel());
				hunter.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0);
				hunter.setHealth(60.0f);
				hunter.moveTo(4.5, LAKE_Y, LAKE_Z - 2.5, 135.0f, 0.0f);
				player().serverLevel().addFreshEntity(hunter);
				hunter.setTarget(player());
			});
		});
		at(start + 8, () -> {
			check(BendingMode.element() == Element.WATER, "the new moves are moves of water");
			key(GLFW.GLFW_KEY_7);
		});
		for (int tick = 1; tick <= 13; tick += 2) {
			String name = "xa_mirror_%02d".formatted(tick);
			at(start + 9 + tick, () -> screenshot(name));
		}
		at(start + 23, () -> onServer(() -> {
			List<MirrorEntity> mirrors = player().serverLevel().getEntitiesOfClass(MirrorEntity.class, player().getBoundingBox().inflate(30));
			check(mirrors.size() == 1 || hunter.getHealth() < 60.0f, "key 7 should leave a reflection");
			check(player().getZ() < LAKE_Z - 8.0, "the player should have slipped away backward, is at " + player().position());
			mirrors.forEach(mirror -> check(hunter.getTarget() == mirror, "the husk should take the reflection for the player, is after " + hunter.getTarget()));
		}));
		at(start + 32, () -> watchFrom(new Vec3(-2.2, LAKE_Y + 2.0, LAKE_Z - 3.4), -135.0f, 14.0f));
		for (int tick = 26; tick <= 54; tick += 2) {
			String name = "xa_mirror_%02d".formatted(tick);
			at(start + 9 + tick, () -> screenshot(name));
		}
		at(start + 74, () -> onServer(() -> {
			check(player().serverLevel().getEntitiesOfClass(MirrorEntity.class, player().getBoundingBox().inflate(30)).isEmpty(), "the husk should have burst the reflection");
			check(hunter.getHealth() < 60.0f, "the bursting reflection should hurt the husk");
			check(Soaked.isWet(hunter), "the burst should soak the husk");
			check(player().getHealth() == player().getMaxHealth(), "the husk should not have reached the player");
			hunter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
			hunter.moveTo(90.5, FLOOR_Y, 45.4, 180.0f, 0.0f);
			hunter.setHealth(60.0f);
			player().teleportTo(player().serverLevel(), 90.5, FLOOR_Y, 40.0, 0.0f, 4.0f);
		}));

		// The wall stops an arrow, then the right mouse button sends it off and it takes the husk along.
		at(start + 76, () -> watchFrom(new Vec3(99.0, FLOOR_Y + 3.0, 44.0), 90.0f, 8.0f));
		at(start + 82, () -> key(GLFW.GLFW_KEY_8));
		for (int tick = 2; tick <= 20; tick += 2) {
			String name = "xb_wall_%02d".formatted(tick);
			at(start + 83 + tick, () -> screenshot(name));
		}
		Arrow[] arrow = new Arrow[1];
		at(start + 92, () -> onServer(() -> {
			arrow[0] = new Arrow(player().level(), 92.0, FLOOR_Y + 1.4, 54.0, new ItemStack(Items.ARROW), null);
			arrow[0].setNoGravity(true);
			arrow[0].setDeltaMovement(0.0, 0.0, -1.8);
			player().level().addFreshEntity(arrow[0]);
		}));
		at(start + 104, () -> watchFrom(null, 0.0f, 0.0f));
		at(start + 106, () -> {
			screenshot("xb_wall_own_eyes");
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 108, () -> {
			screenshot("xb_wall_behind");
			watchFrom(new Vec3(103.0, FLOOR_Y + 3.5, 49.0), 90.0f, 8.0f);
			onServer(() -> {
				check(TidalWallEntity.of(player()) != null, "key 8 should raise the wall");
				check(arrow[0].getZ() > 42.0 && arrow[0].getDeltaMovement().length() < 0.3, "the wall should stop the arrow, it is at " + arrow[0].position());
				check(hunter.getHealth() == 60.0f, "the standing wall should not hurt");
			});
		});
		at(start + 112, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		for (int tick = 1; tick <= 23; tick += 2) {
			String name = "xb_wall_roll_%02d".formatted(tick);
			at(start + 113 + tick, () -> screenshot(name));
		}
		at(start + 138, () -> onServer(() -> {
			check(hunter.getHealth() < 60.0f, "the rolling wall should hurt the husk");
			check(hunter.getZ() > 52.0, "the rolling wall should carry the husk along, it is at " + hunter.position());
			check(TidalWallEntity.of(player()) == null, "the wall should have run out");
		}));

		// The whale, seen from the side and with its rider.
		int later = start + 16;
		at(later + 124, () -> {
			watchFrom(new Vec3(103.0, FLOOR_Y + 3.0, 45.0), 90.0f, -8.0f);
			onServer(() -> {
				hunter.moveTo(90.5, FLOOR_Y, 54.0, 180.0f, 0.0f);
				hunter.setHealth(60.0f);
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				player().teleportTo(player().serverLevel(), 90.5, FLOOR_Y, 40.0, 0.0f, 4.0f);
			});
		});
		at(later + 136, () -> {
			key(GLFW.GLFW_KEY_9);
			client.player.setYRot(0.0f);
		});
		for (int tick = 4; tick <= 70; tick += 3) {
			String name = "xc_whale_%02d".formatted(tick);
			at(later + 137 + tick, () -> {
				screenshot(name);
			});
		}
		at(later + 210, () -> onServer(() -> {
			check(hunter.getHealth() < 50.0f || !hunter.isAlive(), "the whale should hurt whoever it lands on, health is " + hunter.getHealth());
			check(player().serverLevel().getEntitiesOfClass(WhaleEntity.class, player().getBoundingBox().inflate(60)).isEmpty(), "the whale should be gone");
			hunter.discard();
			BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
			player().setHealth(player().getMaxHealth());
			player().teleportTo(player().serverLevel(), 90.5, FLOOR_Y, 40.0, 0.0f, 12.0f);
		}));
		at(later + 212, () -> {
			onServer(() -> lost[0] = 0.0f);
			watchFrom(null, 0.0f, 0.0f);
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		at(later + 218, () -> key(GLFW.GLFW_KEY_9));
		at(later + 243, () -> key(GLFW.GLFW_KEY_9));
		at(later + 249, () -> {
			check(client.player.getVehicle() instanceof WhaleEntity, "the same key should put the player on the whale");
			screenshot("xd_ride_a");
		});
		at(later + 253, () -> screenshot("xd_ride_b"));
		at(later + 256, () -> client.options.setCameraType(CameraType.FIRST_PERSON));
		at(later + 258, () -> screenshot("xd_ride_c"));
		at(later + 261, () -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		at(later + 263, () -> screenshot("xd_ride_d"));
		at(later + 267, () -> screenshot("xd_ride_e"));
		at(later + 272, () -> screenshot("xd_ride_f"));
		at(later + 300, () -> {
			check(client.player.getVehicle() == null, "the ride should end with the landing");
			check(client.player.getZ() > 45.0, "the whale should have carried the player ahead, they are at " + client.player.position());
			onServer(() -> check(lost[0] == 0.0f, "the ride must not hurt, the player lost " + lost[0]));
		});
		testHeldWater(later + 306);
	}

	/** The wall and the whale again, grown to full size by holding their keys. */
	private void testHeldWater(int start) {
		InputConstants.Key eight = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_8);
		InputConstants.Key nine = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_9);
		at(start, () -> {
			watchFrom(new Vec3(103.0, FLOOR_Y + 3.5, 45.0), 90.0f, 4.0f);
			onServer(() -> placeHunter(52.0));
		});
		at(start + 6, () -> hold(eight, true));
		for (int tick = 3; tick <= 48; tick += 9) {
			String name = "xe_held_wall_%02d".formatted(tick);
			at(start + 7 + tick, () -> screenshot(name));
		}
		at(start + 56, () -> {
			watchFrom(null, 0.0f, 0.0f);
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 58, () -> screenshot("xe_held_wall_behind"));
		at(start + 59, () -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			onServer(() -> {
				TidalWallEntity wall = TidalWallEntity.of(player());
				check(wall != null && wall.size(1.0f) == 1.0f, "a held wall should be fully grown");
				int water = BendingManager.get(player()).water();
				check(water >= 20 && water <= 30, "a full wall should cost about 80 water, left are " + water);
			});
		});
		at(start + 61, () -> screenshot("xe_held_wall_own_eyes"));
		at(start + 62, () -> hold(eight, false));
		at(start + 63, () -> watchFrom(new Vec3(110.0, FLOOR_Y + 4.5, 54.0), 90.0f, 6.0f));
		at(start + 66, () -> key(GLFW.GLFW_KEY_8));
		for (int tick = 4; tick <= 34; tick += 6) {
			String name = "xe_held_wall_roll_%02d".formatted(tick);
			at(start + 67 + tick, () -> screenshot(name));
		}
		at(start + 106, () -> onServer(() -> {
			check(Math.abs(hunter.getHealth() - 48.0f) < 0.5f, "a full wall should deal 12 damage, health is " + hunter.getHealth());
			check(hunter.getZ() > 62.0, "a full wall should carry the husk further, it is at " + hunter.position());
			hunter.discard();
			placeHunter(72.0);
		}));

		// The pool from close by, then the leap from far away.
		at(start + 108, () -> watchFrom(new Vec3(98.0, FLOOR_Y + 4.0, 34.5), 90.0f, 22.0f));
		at(start + 114, () -> hold(nine, true));
		for (int tick = 6; tick <= 41; tick += 7) {
			String name = "xf_held_whale_%02d".formatted(tick);
			at(start + 115 + tick, () -> screenshot(name));
		}
		at(start + 158, () -> watchFrom(new Vec3(92.5, FLOOR_Y + 3.0, 46.0), 160.0f, 10.0f));
		at(start + 160, () -> screenshot("xf_held_whale_front"));
		at(start + 162, () -> {
			watchFrom(new Vec3(118.0, FLOOR_Y + 5.0, 53.0), 90.0f, -4.0f);
			hold(nine, false);
		});
		for (int tick = 4; tick <= 68; tick += 4) {
			String name = "xf_held_whale_leap_%02d".formatted(tick);
			at(start + 163 + tick, () -> screenshot(name));
		}
		at(start + 240, () -> {
			onServer(() -> {
				check(hunter.getHealth() < 40.0f, "a full whale should reach 32 blocks and deal more, health is " + hunter.getHealth());
				check(player().serverLevel().getEntitiesOfClass(WhaleEntity.class, player().getBoundingBox().inflate(90)).isEmpty(), "the full whale should be gone");
			});
		});
	}

	/** Pinball, Cloud Steps, Tornado and Cloud Dragon. */
	private void testNewWind(int start) {
		testPinball(start);
		testCloudSteps(start + 110);
		testTornado(start + 280);
		testCloudDragon(start + 500);
		// The bodies in all five movements side by side.
		at(start + 716, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 20.5, 0.0f, 0.0f));
		});
		at(start + 726, () -> watchFrom(new Vec3(0.5, LAKE_Y + 1.6, LAKE_Z - 14.0), 0.0f, 6.0f));
		showMotions(start + 728, "yf", BendingMotion.PINBALL, BendingMotion.CLOUD_STEPS, BendingMotion.WIND_TUNNEL, BendingMotion.TORNADO, BendingMotion.CLOUD_DRAGON);
	}

	/** Presses the key that switches the element until it is this one. */
	private void bend(Element wanted) {
		for (Element now = BendingMode.element(); now != wanted; now = now.next()) {
			key(GLFW.GLFW_KEY_V);
		}
	}

	private void testFire(int start) {
		testFlameFists(start);
		testDragonBreath(start + 76);
		testFireWall(start + 170);
		testFullHeat(start + 396);
		testFireJets(start + 450);
		testFireSkills(start + 566);
		testFireTree(start + 650);
		at(start + 746, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 20.5, 0.0f, 0.0f));
		});
		at(start + 756, () -> watchFrom(new Vec3(0.5, LAKE_Y + 1.6, LAKE_Z - 14.0), 0.0f, 6.0f));
		showMotions(start + 758, "zz", BendingMotion.FIRE_JAB, BendingMotion.FIRE_CROSS, BendingMotion.FIRE_KICK, BendingMotion.FIRE_WALL, BendingMotion.FIRE_WHIP);
		testAttunement(start + 796);
	}

	/** In a small cell full of lava, water and stone: harmless with the right element, and only while bending mode is on. */
	private void testAttunement(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(this::placeHusks);
		});
		testDanger(start + 4, Element.FIRE, Blocks.LAVA, "zz_lava");
		testDanger(start + 84, Element.WATER, Blocks.WATER, "zz_deep");
		testDanger(start + 164, Element.WIND, Blocks.STONE, "zz_stone");
	}

	private void testEarth(int start) {
		testBoulder(start);
		testStoneJaws(start + 190);
		testBulwark(start + 270);
		testMole(start + 400);
		testTitanHand(start + 520);
		testEarthSkills(start + 680);
		testEarthTree(start + 780);
		at(start + 870, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 20.5, 0.0f, 0.0f));
		});
		at(start + 880, () -> watchFrom(new Vec3(0.5, LAKE_Y + 1.6, LAKE_Z - 14.0), 0.0f, 6.0f));
		showMotions(start + 882, "zq", BendingMotion.BOULDER, BendingMotion.STONE_JAWS, BendingMotion.BULWARK, BendingMotion.BULWARK_KICK, BendingMotion.TITAN_HAND);
	}

	/** Tapped it hits one husk. Held it rolls through three. In other places it is made of other ground. */
	private void testBoulder(int start) {
		at(start, () -> {
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				placeHusks(90.5, 49.0);
				player().serverLevel().setDayTime(6000);
			});
		});
		at(start + 2, () -> bend(Element.EARTH));
		at(start + 4, () -> {
			look(0.0f, 3.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 8, () -> {
			check(BendingMode.element() == Element.EARTH, "V should reach earth");
			check(!ElementalModClient.hasMeter(Element.EARTH), "earth should have no meter");
			key(GLFW.GLFW_KEY_1);
		});
		shots(start + 8, "zi_tap", 1, 17, 2);
		at(start + 30, () -> {
			onServer(() -> check(husks.getFirst().getHealth() < 56.5f, "the boulder should hit, health is " + husks.getFirst().getHealth()));
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 32, () -> key(GLFW.GLFW_KEY_1));
		shots(start + 32, "zi_eyes", 2, 12, 2);
		at(start + 50, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.0, 47.0, 91.2, 51.0, 90.4, 55.0));
		});
		at(start + 54, () -> {
			look(0.0f, 6.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 56, () -> hold(numberKey(1), true));
		shots(start + 56, "zi_grow", 4, 28, 6);
		at(start + 87, () -> hold(numberKey(1), false));
		shots(start + 87, "zi_roll", 1, 31, 3);
		at(start + 122, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the boulder a husk has {} health at {}", husk.getHealth(), husk.position()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < 50.0f), "a grown boulder should roll through all three husks");
		}));
		Block[] grounds = {Blocks.SAND, Blocks.STONE, Blocks.NETHERRACK};
		for (int i = 0; i < grounds.length; i++) {
			Block ground = grounds[i];
			String name = "zi_of_" + i;
			at(start + 126 + 20 * i, () -> onServer(() -> {
				fill(84, (int) FLOOR_Y - 1, 36, 98, (int) FLOOR_Y - 1, 60, ground);
				placeHusks();
			}));
			at(start + 129 + 20 * i, () -> {
				look(0.0f, 8.0f);
				view(CameraType.THIRD_PERSON_BACK);
				hold(numberKey(1), true);
			});
			at(start + 142 + 20 * i, () -> {
				screenshot(name);
				hold(numberKey(1), false);
			});
		}
	}

	private void testStoneJaws(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				fill(84, (int) FLOOR_Y - 1, 36, 98, (int) FLOOR_Y - 1, 60, Blocks.GRASS_BLOCK);
				placeHusks(90.5, 47.0);
			});
		});
		at(start + 4, () -> {
			look(0.0f, 2.0f);
			watchFrom(new Vec3(94.4, FLOOR_Y + 1.9, 42.6), 42.0f, 10.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_2));
		shots(start + 8, "zj_jaws", 1, 13, 1);
		at(start + 36, () -> {
			screenshot("zj_jaws_hold");
			onServer(() -> {
				Husk husk = husks.getFirst();
				check(husk.getHealth() < 55.0f, "the jaws should bite, health is " + husk.getHealth());
				check(player().serverLevel().getEntitiesOfClass(StoneJawsEntity.class, husk.getBoundingBox().inflate(2)).stream().anyMatch(jaws -> jaws.isHolding(husk)),
						"the jaws should hold the husk");
			});
		});
		at(start + 79, () -> onServer(() -> check(player().serverLevel().getEntitiesOfClass(StoneJawsEntity.class, player().getBoundingBox().inflate(20)).stream()
				.allMatch(StoneJawsEntity::isSinking), "after 3 seconds the jaws should let go")));
	}

	/** It stops arrows and bodies. The second click sends the slabs through two husks. */
	private void testBulwark(int start) {
		float[] health = new float[1];
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				placeHusks(89.6, 47.0, 92.4, 49.0);
				player().serverLevel().getEntitiesOfClass(Projectile.class, player().getBoundingBox().inflate(30)).forEach(Entity::discard);
				health[0] = player().getHealth();
			});
		});
		at(start + 4, () -> {
			look(0.0f, 14.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 8, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 8, "zk_wall", 1, 11, 2);
		at(start + 24, () -> onServer(() -> {
			check(BulwarkEntity.of(player()) != null, "the right button should raise the slabs");
			for (int angle = -12; angle <= 12; angle += 12) {
				shoot(new Arrow(player().level(), 0.0, 0.0, 0.0, new ItemStack(Items.ARROW), null), angle, 1.8f);
			}
		}));
		shots(start + 24, "zk_shots", 2, 8, 2);
		at(start + 38, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				check(player().getHealth() >= health[0], "the slabs should stop what is shot at the player, health is " + player().getHealth());
				check(player().serverLevel().getEntitiesOfClass(Projectile.class, player().getBoundingBox().inflate(12)).isEmpty(), "nothing should get through the slabs");
			});
		});
		at(start + 42, () -> {
			screenshot("zk_eyes");
			view(CameraType.THIRD_PERSON_BACK);
			watchFrom(new Vec3(99.0, FLOOR_Y + 4.0, 41.0), 65.0f, 14.0f);
		});
		at(start + 46, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 46, "zk_kick", 1, 21, 2);
		at(start + 80, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the slabs a husk has {} health at {}", husk.getHealth(), husk.position()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < 54.0f), "the kicked slabs should hit both husks");
			check(BulwarkEntity.of(player()) == null, "after the kick there should be no wall");
		}));
	}

	/** Under the ground nothing hurts, and coming out throws the husks up. */
	private void testMole(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(89.4, 49.6, 91.8, 49.4));
		});
		at(start + 2, () -> bend(Element.EARTH));
		at(start + 4, () -> {
			look(0.0f, 6.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		shots(start + 8, "zl_dive", 1, 9, 1);
		at(start + 20, () -> hold(client.options.keyUp, true));
		at(start + 24, () -> {
			watchFrom(null, 0.0f, 0.0f);
			onServer(() -> {
				check(MoleEntity.isUnder(player()), "the player should be under the ground");
				double saved = player().saveWithoutId(new CompoundTag()).getList("Pos", Tag.TAG_DOUBLE).getDouble(1);
				check(saved >= FLOOR_Y - 0.01, "a mole should be saved on top of the ground, not at " + saved);
				player().hurt(player().damageSources().generic(), 4.0f);
				check(player().getHealth() == player().getMaxHealth(), "nothing should reach a mole, health is " + player().getHealth());
			});
		});
		at(start + 25, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 28, () -> screenshot("zl_dig_behind"));
		at(start + 30, () -> view(CameraType.FIRST_PERSON));
		at(start + 34, () -> {
			screenshot("zl_dig_eyes");
			view(CameraType.THIRD_PERSON_BACK);
			watchFrom(new Vec3(97.0, FLOOR_Y + 3.0, 45.0), 50.0f, 14.0f);
		});
		at(start + 38, () -> screenshot("zl_dig_side"));
		at(start + 40, () -> {
			ElementalMod.LOGGER.info("(smoke) the mole is at {}", client.player.position());
			hold(client.options.keyUp, false);
			hold(client.options.keyJump, true);
		});
		shots(start + 40, "zl_burst", 1, 17, 2);
		at(start + 60, () -> {
			hold(client.options.keyJump, false);
			check(!client.player.isPassenger(), "jump should end the mole");
			check(client.player.getY() >= FLOOR_Y - 0.01, "the player should come out on top of the ground, they are at " + client.player.position());
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the mole a husk has {} health at {}", husk.getHealth(), husk.position()));
				check(husks.stream().anyMatch(husk -> husk.getHealth() < 56.0f), "coming out should hurt who stands there");
			});
		});
		// Falling is harmless with earth, and only then.
		at(start + 80, () -> {
			// The client only tells where it is while it looks through its own eyes.
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				placeHusks();
				player().teleportTo(player().serverLevel(), 90.5, FLOOR_Y + 9.0, 40.0, 0.0f, 0.0f);
			});
		});
		at(start + 118, () -> onServer(() -> {
			check(player().onGround(), "the player should have landed, and not jump on by themself");
			check(player().getHealth() == player().getMaxHealth(), "a fall should not hurt with earth, health is " + player().getHealth());
		}));
	}

	private void testTitanHand(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> placeHusks(90.0, 52.0, 91.6, 52.6));
		});
		at(start + 4, () -> {
			look(0.0f, 8.0f);
			view(CameraType.THIRD_PERSON_BACK);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 8, "zm_tap", 2, 26, 2);
		at(start + 50, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the hand a husk has {} health at {}", husk.getHealth(), husk.position()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < 54.0f), "the hand should hit both husks");
			placeHusks(90.5, 58.0, 93.0, 59.0, 88.0, 59.0);
		}));
		at(start + 54, () -> {
			look(0.0f, 4.0f);
			watchFrom(new Vec3(100.5, FLOOR_Y + 4.0, 46.5), 58.0f, -8.0f);
		});
		at(start + 58, () -> hold(numberKey(5), true));
		shots(start + 58, "zm_grow", 8, 48, 10);
		at(start + 108, () -> hold(numberKey(5), false));
		shots(start + 108, "zm_slam", 1, 17, 2);
		at(start + 128, () -> {
			onServer(() -> {
				husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the grown hand a husk has {} health at {}", husk.getHealth(), husk.position()));
				check(husks.stream().allMatch(husk -> husk.getHealth() < 50.0f), "the grown hand should hit all three husks");
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
			});
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 132, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 132, "zm_eyes", 8, 23, 5);
	}

	/** With all skills: seven slabs, a second pair of jaws, and a second blow of the hand. */
	private void testEarthSkills(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				placeHusks(90.5, 47.0, 92.8, 48.0);
				BendingManager.set(player(), new BendingData(100, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values())));
			});
		});
		at(start + 4, () -> {
			look(0.0f, 2.0f);
			watchFrom(new Vec3(97.5, FLOOR_Y + 3.0, 41.5), 50.0f, 10.0f);
		});
		at(start + 8, () -> key(GLFW.GLFW_KEY_2));
		at(start + 34, () -> {
			screenshot("zn_second_bite");
			onServer(() -> check(husks.stream().allMatch(husk -> husk.getHealth() < 55.0f), "Second Bite should hold both husks"));
		});
		at(start + 36, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		at(start + 48, () -> {
			screenshot("zn_wide_wall");
			onServer(() -> check(BulwarkEntity.of(player()) != null && BulwarkEntity.of(player()).count() == 7, "Wide Wall should have seven slabs"));
			click(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		});
		at(start + 50, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 50, "zn_second_blow", 24, 46, 11);
	}

	private void testEarthTree(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				placeHusks();
				BendingManager.set(player(), new BendingData(100, Map.of(), BendingData.practiceFor(5) + 90, Set.of()));
			});
		});
		at(start + 4, () -> key(GLFW.GLFW_KEY_K));
		at(start + 22, () -> {
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == Element.EARTH, "K should open the tree of earth");
			screenshot("zo_tree_locked");
			clickSkill(Skill.FIRM_STANCE);
		});
		at(start + 29, () -> screenshot("zo_tree_learning"));
		at(start + 38, () -> clickSkill(Skill.HEAVY_HANDS));
		at(start + 41, () -> clickSkill(Skill.THICK_WALL));
		at(start + 58, () -> hover(Skill.SWIFT_DIGGER));
		at(start + 61, () -> {
			screenshot("zo_tree_some");
			check(ElementalModClient.bending().skills().equals(Set.of(Skill.FIRM_STANCE, Skill.HEAVY_HANDS, Skill.THICK_WALL)),
					"clicks should learn in the tree of earth too, got " + ElementalModClient.bending().skills());
			client.screen.onClose();
			onServer(() -> BendingManager.set(player(),
					new BendingData(100, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values()))));
		});
		at(start + 64, () -> key(GLFW.GLFW_KEY_K));
		at(start + 84, () -> {
			screenshot("zo_tree_full");
			client.screen.onClose();
		});
	}

	private void testDanger(int start, Element element, Block danger, String picture) {
		at(start, () -> {
			if (!BendingMode.isActive()) {
				key(GLFW.GLFW_KEY_R);
			}
		});
		at(start + 2, () -> bend(element));
		at(start + 6, () -> onServer(() -> {
			fill(89, (int) FLOOR_Y, 39, 91, (int) FLOOR_Y + 2, 41, Blocks.GLASS);
			fill(90, (int) FLOOR_Y, 40, 90, (int) FLOOR_Y + 1, 40, danger);
			player().setHealth(player().getMaxHealth());
			player().setAirSupply(20);
			player().teleportTo(player().serverLevel(), 90.5, FLOOR_Y, 40.5, 0.0f, 0.0f);
		}));
		at(start + 46, () -> {
			screenshot(picture);
			check(!client.player.isOnFire(), "no flames should cover the view with " + element);
			onServer(() -> {
				check(player().getHealth() == player().getMaxHealth(), danger + " should not hurt with " + element + ", health is " + player().getHealth());
				check(player().getAirSupply() > 20, "the air should come back with " + element + ", it is " + player().getAirSupply());
				player().setAirSupply(0);
			});
			key(GLFW.GLFW_KEY_R);
		});
		at(start + 74, () -> onServer(() -> {
			check(player().getHealth() < player().getMaxHealth(), danger + " should hurt again without bending mode");
			fill(89, (int) FLOOR_Y, 39, 91, (int) FLOOR_Y + 2, 41, Blocks.AIR);
			player().clearFire();
		}));
	}

	/** Right, left and the kick, each of them on a husk. */
	private void testFlameFists(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			bend(Element.FIRE);
			onServer(() -> {
				placeHusks(90.5, 48.5);
				player().serverLevel().setDayTime(6000);
			});
			watchFrom(new Vec3(97.5, FLOOR_Y + 2.4, 41.0), 62.0f, 8.0f);
		});
		at(start + 4, () -> look(0.0f, 3.0f));
		at(start + 6, () -> {
			check(BendingMode.element() == Element.FIRE, "V should reach fire");
			check(!ElementalModClient.hasMeter(Element.FIRE), "fire should have no meter");
		});
		for (int blow = 0; blow < 3; blow++) {
			at(start + 8 + 10 * blow, () -> key(GLFW.GLFW_KEY_1));
		}
		shots(start + 8, "za_fists", 1, 37, 2);
		at(start + 48, () -> {
			onServer(() -> {
				Husk husk = husks.getFirst();
				check(husk.getHealth() < 51.0f, "all three blows should hit, health is " + husk.getHealth());
				check(husk.isOnFire(), "fists of fire should set a husk on fire");
			});
			check(ElementalModClient.heat() > 0.15f, "hits should heat the player up, heat is " + ElementalModClient.heat());
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		for (int blow = 0; blow < 3; blow++) {
			at(start + 50 + 8 * blow, () -> key(GLFW.GLFW_KEY_1));
		}
		shots(start + 50, "za_eyes", 1, 23, 2);
	}

	private void testDragonBreath(int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				placeHusks(90.5, 45.0, 91.5, 47.5, 89.0, 48.0);
				fill(86, (int) FLOOR_Y, 53, 95, (int) FLOOR_Y + 3, 53, Blocks.STONE_BRICKS);
			});
			watchFrom(new Vec3(99.0, FLOOR_Y + 2.6, 41.0), 60.0f, 8.0f);
		});
		at(start + 4, () -> look(0.0f, 4.0f));
		at(start + 6, () -> hold(numberKey(2), true));
		shots(start + 6, "zb_breath", 2, 30, 4);
		at(start + 38, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		shots(start + 38, "zb_eyes", 2, 14, 4);
		at(start + 54, () -> hold(numberKey(2), false));
		at(start + 60, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the breath a husk has {} health", husk.getHealth()));
			check(husks.stream().allMatch(husk -> husk.getHealth() < 56.0f), "the breath should hurt everyone ahead");
			check(DragonBreathEntity.of(player()) == null, "the breath should end with the key");
		}));
	}

	/** Arrows and water burn up in it, whoever walks in is hurt, and it bursts outward. */
	private void testFireWall(int start) {
		float[] health = new float[1];
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				fill(86, (int) FLOOR_Y, 53, 95, (int) FLOOR_Y + 3, 53, Blocks.AIR);
				placeHusks(93.0, 45.2);
				// Arrows of earlier scenes still stick in the ground here.
				player().serverLevel().getEntitiesOfClass(Projectile.class, player().getBoundingBox().inflate(30)).forEach(Entity::discard);
				health[0] = player().getHealth();
				if (dummy == null || dummy.isRemoved()) {
					dummy = EntityType.COW.create(player().serverLevel());
					dummy.moveTo(90.5, FLOOR_Y, 70.0, 0.0f, 0.0f);
					player().serverLevel().addFreshEntity(dummy);
				}
			});
			watchFrom(new Vec3(98.0, FLOOR_Y + 4.0, 36.5), 47.0f, 18.0f);
		});
		at(start + 4, () -> look(0.0f, 5.0f));
		at(start + 8, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 8, "zc_wall", 2, 20, 3);
		at(start + 30, () -> onServer(() -> {
			check(FireWallEntity.of(player()) != null, "the right button should raise the wall");
			shoot(new Arrow(player().level(), 0.0, 0.0, 0.0, new ItemStack(Items.ARROW), null), 10.0, 1.6f);
			shoot(new WaterShotEntity(player().level(), dummy, 0.3f), -25.0, 1.4f);
		}));
		shots(start + 30, "zc_shots", 1, 9, 2);
		at(start + 42, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				check(player().getHealth() >= health[0], "the wall should burn up what is shot at the player, health is " + player().getHealth());
				check(player().serverLevel().getEntitiesOfClass(Projectile.class, player().getBoundingBox().inflate(12)).isEmpty(), "nothing should get through the flames");
				husks.getFirst().teleportTo(90.5, FLOOR_Y, 43.4);
			});
		});
		at(start + 46, () -> screenshot("zc_eyes"));
		at(start + 48, () -> onServer(() -> check(husks.getFirst().getHealth() < 58.0f && husks.getFirst().isOnFire(),
				"whoever stands in the flames should burn, health is " + husks.getFirst().getHealth())));
		at(start + 50, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			watchFrom(new Vec3(100.0, FLOOR_Y + 5.0, 35.0), 47.0f, 18.0f);
			onServer(() -> {
				husks.getFirst().teleportTo(92.5, FLOOR_Y, 45.0);
				husks.getFirst().setHealth(60.0f);
				husks.getFirst().invulnerableTime = 0;
			});
		});
		at(start + 66, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		shots(start + 66, "zc_burst", 1, 17, 2);
		at(start + 90, () -> onServer(() -> {
			check(FireWallEntity.of(player()) == null, "after the burst the flames should be gone");
			check(husks.getFirst().getHealth() < 55.0f, "the burst should hurt, health is " + husks.getFirst().getHealth());
			check(husks.getFirst().getZ() > 46.5, "the burst should throw a husk back, it is at " + husks.getFirst().position());
		}));
	}

	private void testFullHeat(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				placeHusks(90.5, 46.0);
				// Four hard blows are enough.
				for (int i = 0; i < 4; i++) {
					husks.getFirst().invulnerableTime = 0;
					Heat.strike(new FireWhipEntity(player()), player(), husks.getFirst(), 12.0f, 1.0f, 0.0f);
				}
				placeHusks(90.5, 46.0);
			});
		});
		at(start + 4, () -> check(ElementalModClient.isFierce(), "that many hits should lead to full heat, the heat is " + ElementalModClient.heat()));
		at(start + 3, () -> look(0.0f, 4.0f));
		at(start + 5, () -> key(GLFW.GLFW_KEY_1));
		at(start + 7, () -> screenshot("ze_full_heat_fist"));
		at(start + 14, () -> hold(numberKey(2), true));
		at(start + 24, () -> screenshot("ze_full_heat_breath"));
		at(start + 30, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			watchFrom(new Vec3(97.0, FLOOR_Y + 2.6, 40.0), 60.0f, 8.0f);
		});
		at(start + 34, () -> screenshot("ze_full_heat_breath_side"));
		at(start + 36, () -> hold(numberKey(2), false));
	}

	/** Up, ahead, around a curve and down again without being hurt. */
	private void testFireJets(int start) {
		Vec3[] before = new Vec3[1];
		at(start, () -> {
			onServer(this::placeHusks);
			watchFrom(new Vec3(98.0, FLOOR_Y + 3.0, 42.0), 70.0f, -6.0f);
			before[0] = client.player.position();
		});
		at(start + 4, () -> look(0.0f, -14.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_4));
		shots(start + 8, "zf_lift", 1, 13, 3);
		at(start + 24, () -> {
			check(client.player.getVehicle() instanceof FireJetsEntity, "the player should fly");
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			hold(client.options.keyUp, true);
		});
		shots(start + 24, "zf_fly", 4, 24, 4);
		for (int turn = 0; turn < 10; turn++) {
			// Not on the tick of the pictures.
			at(start + 49 + turn, () -> client.player.setYRot(client.player.getYRot() + 8.0f));
		}
		at(start + 59, () -> screenshot("zf_curve_a"));
		at(start + 60, () -> {
			screenshot("zf_curve_b");
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 63, () -> {
			screenshot("zf_front");
			view(CameraType.FIRST_PERSON);
		});
		at(start + 66, () -> screenshot("zf_eyes"));
		at(start + 68, () -> {
			double flown = client.player.position().distanceTo(before[0]);
			check(flown > 24.0 && client.player.getY() > FLOOR_Y + 5.0, "the jets should carry the player far and high, they flew " + flown);
			hold(client.options.keyUp, false);
			view(CameraType.THIRD_PERSON_BACK);
			key(GLFW.GLFW_KEY_4);
		});
		at(start + 84, () -> check(!client.player.isPassenger(), "the same key should end the flight"));
		at(start + 112, () -> onServer(() -> check(player().getHealth() == player().getMaxHealth(), "the fall after the flight should not hurt, health is " + player().getHealth())));
	}

	/** The kick that explodes, and the ring that Fire Whip leaves. */
	private void testFireSkills(int start) {
		at(start, () -> {
			onServer(() -> {
				placeHusks(90.5, 48.0, 92.6, 48.5);
				BendingManager.set(player(), new BendingData(100, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values())));
			});
			watchFrom(new Vec3(99.0, FLOOR_Y + 4.0, 41.0), 60.0f, 14.0f);
		});
		at(start + 4, () -> look(0.0f, 3.0f));
		for (int blow = 0; blow < 3; blow++) {
			at(start + 6 + 8 * blow, () -> key(GLFW.GLFW_KEY_1));
		}
		at(start + 30, () -> {
			screenshot("zg_powder_kick");
			onServer(() -> check(husks.get(1).getHealth() < 58.0f, "Powder Kick should also hit who stands beside, health is " + husks.get(1).getHealth()));
		});
		// The kicks threw them out of reach.
		at(start + 34, () -> onServer(() -> {
			placeHusks(90.5, 48.0);
			BendingManager.set(player(), new BendingData(100, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values())));
		}));
		at(start + 38, () -> look(0.0f, 3.0f));
		at(start + 42, () -> key(GLFW.GLFW_KEY_8));
		at(start + 76, () -> {
			screenshot("zg_corona");
			onServer(() -> check(player().serverLevel().getEntitiesOfClass(FireWallEntity.class, player().getBoundingBox().inflate(30)).stream()
					.anyMatch(FireWallEntity::isCorona), "Corona should leave a ring of flames"));
		});
	}

	private void testFireTree(int start) {
		at(start, () -> {
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
			onServer(() -> {
				placeHusks();
				BendingManager.set(player(), new BendingData(100, Map.of(), BendingData.practiceFor(5) + 90, Set.of()));
			});
		});
		at(start + 4, () -> key(GLFW.GLFW_KEY_K));
		at(start + 22, () -> {
			check(client.screen instanceof SkillTreeScreen tree && tree.art() == Element.FIRE, "K should open the tree of fire");
			screenshot("zh_tree_locked");
			clickSkill(Skill.FIRST_SPARK);
		});
		at(start + 29, () -> screenshot("zh_tree_learning"));
		at(start + 38, () -> clickSkill(Skill.KINDLING));
		at(start + 41, () -> clickSkill(Skill.QUICK_SPARK));
		at(start + 58, () -> hover(Skill.AFTERBURNER));
		at(start + 61, () -> {
			screenshot("zh_tree_some");
			check(ElementalModClient.bending().skills().equals(Set.of(Skill.FIRST_SPARK, Skill.KINDLING, Skill.QUICK_SPARK)),
					"clicks should learn in the tree of fire too, got " + ElementalModClient.bending().skills());
			client.screen.onClose();
			onServer(() -> BendingManager.set(player(),
					new BendingData(100, Map.of(), BendingData.practiceFor(BendingData.MAX_LEVEL), Set.of(Skill.values()))));
		});
		at(start + 64, () -> key(GLFW.GLFW_KEY_K));
		at(start + 84, () -> {
			screenshot("zh_tree_full");
			client.screen.onClose();
		});
	}

	/** The player with all moves ready, and husks that stand still at these places. */
	private void placeHusks(double... places) {
		ServerLevel level = player().serverLevel();
		husks.forEach(Entity::discard);
		husks.clear();
		if (hunter != null) {
			hunter.discard();
		}
		for (int i = 0; i < places.length; i += 2) {
			Husk husk = EntityType.HUSK.create(level);
			husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0);
			husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
			husk.setHealth(60.0f);
			husk.moveTo(places[i], FLOOR_Y, places[i + 1], 180.0f, 0.0f);
			level.addFreshEntity(husk);
			husks.add(husk);
		}
		BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
		player().setHealth(player().getMaxHealth());
		player().getFoodData().setFoodLevel(20);
		player().teleportTo(level, 90.5, FLOOR_Y, 40.0, 0.0f, 0.0f);
	}

	private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
		BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1).forEach(pos -> player().serverLevel().setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS));
	}

	/** On both sides, because the client says nothing about the view while the camera is somewhere else. */
	private void look(float yaw, float pitch) {
		client.player.setYRot(yaw);
		client.player.setXRot(pitch);
		onServer(() -> {
			player().setYRot(yaw);
			player().setYHeadRot(yaw);
			player().setXRot(pitch);
		});
	}

	private void shots(int from, String name, int first, int last, int step) {
		for (int tick = first; tick <= last; tick += step) {
			String shot = "%s_%02d".formatted(name, tick);
			at(from + tick, () -> screenshot(shot));
		}
	}

	private static InputConstants.Key numberKey(int number) {
		return InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_0 + number);
	}

	/** In a yard with walls on three sides. Both husks stand beside the way, so only a bounce can hit them. */
	private void testPinball(int start) {
		int floor = (int) FLOOR_Y;
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			bend(Element.WIND);
			BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(id -> id.getNamespace().equals(ElementalMod.MOD_ID))
					.forEach(id -> check(client.getSoundManager().getSoundEvent(id) != null, "there should be a sound for " + id));
			onServer(() -> {
				placeHusks(87.0, 46.0, 94.6, 47.5);
				player().serverLevel().setDayTime(6000);
				fill(84, floor, 38, 84, floor + 3, 52, Blocks.STONE_BRICKS);
				fill(97, floor, 38, 97, floor + 3, 52, Blocks.STONE_BRICKS);
				fill(84, floor, 52, 97, floor + 3, 52, Blocks.STONE_BRICKS);
			});
			watchFrom(new Vec3(90.5, FLOOR_Y + 9.0, 36.5), 0.0f, 48.0f);
		});
		at(start + 4, () -> look(-14.0f, 3.0f));
		at(start + 8, () -> key(GLFW.GLFW_KEY_5));
		shots(start + 8, "ya_pinball", 1, 31, 2);
		at(start + 46, () -> {
			onServer(() -> {
				for (Husk husk : husks) {
					ElementalMod.LOGGER.info("(smoke) after the pinball a husk has {} health", husk.getHealth());
				}
				check(husks.stream().anyMatch(husk -> husk.getHealth() < 57.5f), "a pinball that bounced should hit a husk harder");
				// Close together, so it goes back and forth between them faster than the pause of the game between two blows.
				placeHusks(89.0, 47.0, 91.8, 47.0);
				player().teleportTo(player().serverLevel(), 90.5, FLOOR_Y, 40.0, 14.0f, 4.0f);
			});
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.FIRST_PERSON);
		});
		at(start + 50, () -> hold(numberKey(5), true));
		at(start + 62, () -> screenshot("ya_held_half"));
		at(start + 76, () -> screenshot("ya_held_full"));
		at(start + 78, () -> hold(numberKey(5), false));
		shots(start + 78, "ya_held", 2, 22, 2);
		at(start + 108, () -> onServer(() -> {
			husks.forEach(husk -> ElementalMod.LOGGER.info("(smoke) after the held pinball a husk has {} health", husk.getHealth()));
			check(husks.stream().mapToDouble(husk -> 60.0 - husk.getHealth()).sum() > 26.0, "every bounce of the pinball should hurt");
			fill(84, floor, 38, 97, floor + 3, 52, Blocks.AIR);
			placeHusks();
		}));
	}

	/** Three steps up, and the last cloud has to carry the player. */
	private void testCloudSteps(int start) {
		at(start, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 4, () -> key(GLFW.GLFW_KEY_6));
		shots(start + 4, "yb_steps_start", 3, 9, 3);
		for (int jump = 0; jump < 4; jump++) {
			at(start + 20 + 10 * jump, () -> hold(client.options.keyJump, true));
			at(start + 22 + 10 * jump, () -> hold(client.options.keyJump, false));
		}
		shots(start + 20, "yb_steps", 5, 45, 4);
		at(start + 72, () -> {
			check(client.player.onGround() && client.player.getY() > FLOOR_Y + 3.0, "a cloud should carry the player, they are at " + client.player.position());
			onServer(() -> {
				int clouds = player().serverLevel().getEntitiesOfClass(CloudEntity.class, player().getBoundingBox().inflate(12)).size();
				check(clouds == 3, "three jumps in mid-air should make three clouds, there are " + clouds);
				check(player().onGround(), "the server should see the player stand on the cloud");
			});
			screenshot("yb_steps_stand");
			view(CameraType.FIRST_PERSON);
			client.player.setXRot(55.0f);
		});
		at(start + 75, () -> screenshot("yb_steps_own_eyes"));
		at(start + 78, () -> key(GLFW.GLFW_KEY_6));
		at(start + 84, () -> onServer(() -> check(CloudStepsEntity.of(player()) == null, "the same key should end the steps")));
	}

	/** Grown to full size, then through water, then through fire. */
	private void testTornado(int start) {
		int floor = (int) FLOOR_Y;
		boolean[] seen = new boolean[4];
		at(start, () -> {
			onServer(() -> {
				placeHusks(90.5, 53.0, 101.0, 53.0);
				fill(88, floor - 1, 46, 92, floor - 1, 49, Blocks.WATER);
				fill(99, floor - 1, 48, 103, floor - 1, 51, Blocks.MAGMA_BLOCK);
			});
			watchFrom(new Vec3(109.0, FLOOR_Y + 5.5, 34.0), 48.0f, 4.0f);
		});
		at(start + 4, () -> look(0.0f, 6.5f));
		at(start + 8, () -> hold(numberKey(8), true));
		shots(start + 8, "yd_tornado_grow", 4, 40, 6);
		at(start + 55, () -> {
			onServer(() -> check(TornadoEntity.of(player()) != null && TornadoEntity.of(player()).size(1.0f) == 1.0f, "a held tornado should be fully grown"));
			hold(numberKey(8), false);
		});
		shots(start + 56, "yd_tornado", 3, 135, 6);
		at(start + 100, () -> look(-42.0f, 5.3f));
		for (int tick = 59; tick < 195; tick += 4) {
			at(start + tick + 3, () -> onServer(() -> {
				TornadoEntity tornado = TornadoEntity.of(player());
				if (tornado != null) {
					seen[0] |= tornado.load() == TornadoEntity.Load.WATER;
					seen[1] |= tornado.load() == TornadoEntity.Load.FIRE;
				}
				seen[2] |= Soaked.isWet(husks.get(0));
				seen[3] |= husks.stream().anyMatch(Entity::isOnFire);
			}));
		}
		at(start + 200, () -> key(GLFW.GLFW_KEY_8));
		at(start + 206, () -> onServer(() -> {
			check(seen[0], "the tornado should take up water");
			check(seen[1], "the tornado should catch fire");
			check(seen[2], "a tornado with water should soak whoever it carries");
			check(seen[3], "a tornado with fire should burn whoever it carries");
			check(husks.get(0).getHealth() < 56.0f, "the tornado should hurt, health is " + husks.get(0).getHealth());
			check(TornadoEntity.of(player()) == null, "the same key should end the tornado");
			fill(88, floor - 1, 46, 103, floor - 1, 51, Blocks.GRASS_BLOCK);
		}));
	}

	/** Grown to full size it rams a husk, and then the player rides it. */
	private void testCloudDragon(int start) {
		at(start, () -> {
			onServer(() -> placeHusks(90.5, 62.0));
			watchFrom(new Vec3(103.0, FLOOR_Y + 4.0, 40.0), 90.0f, 3.0f);
		});
		at(start + 4, () -> look(0.0f, 1.5f));
		at(start + 8, () -> hold(numberKey(9), true));
		shots(start + 8, "ye_dragon_grow", 4, 40, 6);
		at(start + 55, () -> {
			onServer(() -> check(CloudDragonEntity.of(player()) != null && CloudDragonEntity.of(player()).size(1.0f) == 1.0f, "a held dragon should be fully grown"));
			hold(numberKey(9), false);
			watchFrom(new Vec3(107.0, FLOOR_Y + 5.0, 52.0), 90.0f, 4.0f);
		});
		shots(start + 56, "ye_dragon", 3, 39, 3);
		at(start + 98, () -> {
			onServer(() -> check(husks.getFirst().getHealth() < 50.0f, "the dragon should ram the husk, health is " + husks.getFirst().getHealth()));
			watchFrom(null, 0.0f, 0.0f);
			view(CameraType.THIRD_PERSON_BACK);
			client.player.setXRot(-14.0f);
		});
		at(start + 101, () -> key(GLFW.GLFW_KEY_9));
		at(start + 107, () -> check(client.player.getVehicle() instanceof CloudDragonEntity, "the same key should put the player on the dragon"));
		shots(start + 101, "ye_mount", 1, 13, 2);
		at(start + 122, () -> {
			check(client.player.getY() > FLOOR_Y + 2.0, "the dragon should carry the player up, they are at " + client.player.position());
			client.player.setYRot(80.0f);
			client.player.setXRot(-35.0f);
		});
		shots(start + 122, "ye_ride_turn", 2, 10, 2);
		at(start + 133, () -> {
			client.player.setYRot(20.0f);
			client.player.setXRot(35.0f);
		});
		shots(start + 133, "ye_ride_dive", 2, 6, 2);
		at(start + 140, () -> {
			view(CameraType.FIRST_PERSON);
			client.player.setXRot(6.0f);
		});
		at(start + 142, () -> screenshot("ye_ride_own_eyes_turn"));
		at(start + 145, () -> screenshot("ye_ride_own_eyes"));
		at(start + 146, () -> {
			view(CameraType.THIRD_PERSON_FRONT);
		});
		at(start + 149, () -> screenshot("ye_ride_front"));
		at(start + 151, () -> key(GLFW.GLFW_KEY_9));
		at(start + 154, () -> screenshot("ye_ride_end"));
		at(start + 210, () -> {
			check(client.player.getVehicle() == null, "the same key should end the ride");
			onServer(() -> {
				check(player().onGround(), "the player should have landed, they are at " + player().position());
				check(player().getHealth() == player().getMaxHealth(), "the fall from the dragon must not hurt, health is " + player().getHealth());
			});
		});
	}

	/** A husk that stands still so far ahead, and the player with full water. */
	private void placeHunter(double z) {
		hunter = EntityType.HUSK.create(player().serverLevel());
		hunter.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0);
		hunter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
		hunter.setHealth(60.0f);
		hunter.moveTo(90.5, FLOOR_Y, z, 180.0f, 0.0f);
		player().serverLevel().addFreshEntity(hunter);
		BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
		player().setHealth(player().getMaxHealth());
		player().teleportTo(player().serverLevel(), 90.5, FLOOR_Y, 40.0, 0.0f, 0.0f);
	}

	private void filmWind(Film film) {
		int start = FILM_TICK;
		at(start, () -> onServer(film::slowDown));
		at(start + 4, () -> key(GLFW.GLFW_KEY_V));

		// Whirlball: up onto it, over the lake with a long hop, and through a curve.
		at(start + 6, () -> {
			view(CameraType.THIRD_PERSON_FRONT);
			onServer(() -> {
				player().serverLevel().setDayTime(6000);
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 8.5, 0.0f, 12.0f);
			});
		});
		at(start + 35, () -> film.roll("whirlball"));
		at(start + 39, () -> key(GLFW.GLFW_KEY_1));
		at(start + 67, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			film.look(-12.0f, 16.0f);
			hold(client.options.keyUp, true);
		});
		at(start + 85, () -> hold(client.options.keyJump, true));
		at(start + 101, () -> {
			hold(client.options.keyJump, false);
			film.look(24.0f, 18.0f);
		});
		at(start + 127, () -> film.look(110.0f, 14.0f));
		at(start + 141, () -> {
			view(CameraType.THIRD_PERSON_FRONT);
			film.look(70.0f, 14.0f);
		});
		at(start + 181, () -> {
			film.cut();
			onServer(() -> check(player().getHealth() == player().getMaxHealth(), "the ball should soften the fall, health is " + player().getHealth()));
			hold(client.options.keyUp, false);
		});
		at(start + 187, () -> key(GLFW.GLFW_KEY_1));
		filmStormEye(film, start + 192);
		filmBalloon(film, start + 340);
		at(start + 486, this::finish);
	}

	private void filmStormEye(Film film, int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				spawnDummy();
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				player().teleportTo(player().serverLevel(), 2.5, LAKE_Y, LAKE_Z - 8.5, -20.0f, 18.0f);
			});
		});
		at(start + 25, () -> film.roll("storm_eye"));
		at(start + 29, () -> key(GLFW.GLFW_KEY_2));
		shootAround(start + 42, 4);
		at(start + 52, () -> film.look(35.0f, 22.0f));
		at(start + 84, () -> {
			view(CameraType.FIRST_PERSON);
			film.look(0.0f, 4.0f);
		});
		at(start + 100, () -> view(CameraType.THIRD_PERSON_BACK));
		at(start + 104, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		at(start + 138, () -> {
			film.cut();
			onServer(() -> dummy.discard());
		});
	}

	private void filmBalloon(Film film, int start) {
		at(start, () -> {
			view(CameraType.THIRD_PERSON_BACK);
			onServer(() -> {
				BendingManager.set(player(), new BendingData(100, Map.of(), 0, Set.of()));
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 7.0, 0.0f, 2.0f);
				spawnVictim();
			});
		});
		at(start + 25, () -> film.roll("balloon"));
		at(start + 29, () -> key(GLFW.GLFW_KEY_3));
		at(start + 31, () -> film.look(24.0f, 8.0f));
		at(start + 60, () -> film.look(24.0f, -2.0f));
		at(start + 84, () -> film.look(14.0f, 6.0f));
		at(start + 82, () -> key(GLFW.GLFW_KEY_3));
		at(start + 140, () -> {
			film.cut();
			film.save();
		});
	}

	/** First person as the user plays it, the rest without the HUD. */
	private void view(CameraType camera) {
		client.setCameraEntity(client.player);
		client.options.setCameraType(camera);
		client.options.hideGui = !camera.isFirstPerson();
		client.options.fov().set(camera.isFirstPerson() ? 90 : 75);
	}

	/** The player's own body in every movement: from behind, from the front, walking, in first person and surfing. */
	private void recordMovements() {
		int start = REEL_TICK;
		start += 4;
		List<BendingMotion> motions = List.of(BendingMotion.SHOT, BendingMotion.BIG_SHOT, BendingMotion.UNDERTOW, BendingMotion.PRISON,
				BendingMotion.OCTOPUS, BendingMotion.TENTACLES, BendingMotion.GRAB, BendingMotion.THROW);
		for (BendingMotion motion : motions.subList(0, 4)) {
			start = record(start, "back", CameraType.THIRD_PERSON_BACK, motion, false);
		}
		for (BendingMotion motion : motions) {
			start = record(start, "front", CameraType.THIRD_PERSON_FRONT, motion, false);
		}
		for (BendingMotion motion : motions.subList(1, 3)) {
			start = record(start, "walk", CameraType.THIRD_PERSON_BACK, motion, true);
		}
		for (BendingMotion motion : motions) {
			start = record(start, "first", CameraType.FIRST_PERSON, motion, false);
		}
		recordTentacles(start);
		recordSurfing(start + 90);
	}

	/** Three victims, carried and thrown, mostly through the player's own eyes. */
	private void recordTentacles(int start) {
		at(start, () -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			client.options.hideGui = false;
			client.options.fov().set(90);
			onServer(() -> {
				setWater(BendingData.MAX_WATER);
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 4.5, 180.0f, 5.0f);
				for (int i = -1; i <= 1; i++) {
					spawnVictim();
					victim.moveTo(0.5 + 2.2 * i, LAKE_Y, LAKE_Z - 9.5, 0.0f, 0.0f);
				}
			});
		});
		at(start + 5, () -> key(GLFW.GLFW_KEY_G));
		for (int i = 0; i < 3; i++) {
			float yaw = 180.0f + 24.0f * (i - 1);
			at(start + 18 + 11 * i, () -> client.player.setYRot(yaw));
			at(start + 21 + 11 * i, () -> click(GLFW.GLFW_MOUSE_BUTTON_LEFT));
			String name = "reel_tentacles_grab_" + i;
			at(start + 25 + 11 * i, () -> screenshot(name));
		}
		at(start + 52, () -> client.player.setYRot(180.0f));
		at(start + 60, () -> screenshot("reel_tentacles_hold"));
		at(start + 61, () -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		at(start + 64, () -> screenshot("reel_tentacles_hold_back"));
		at(start + 65, () -> client.options.setCameraType(CameraType.FIRST_PERSON));
		at(start + 68, () -> click(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
		for (int step = 0; step < 3; step++) {
			String name = "reel_tentacles_throw_" + step;
			at(start + 70 + 2 * step, () -> screenshot(name));
		}
		at(start + 82, () -> key(GLFW.GLFW_KEY_G));
	}
	private int record(int start, String view, CameraType camera, BendingMotion motion, boolean walking) {
		at(start, () -> {
			client.options.setCameraType(camera);
			client.options.hideGui = !camera.isFirstPerson();
			client.options.fov().set(camera.isFirstPerson() ? 90 : 50);
			hold(client.options.keyUp, walking);
			onServer(() -> player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, walking ? LAKE_Z - 0.5 : LAKE_Z - 3.5, 180.0f, 12.0f));
		});
		at(start + 6, () -> BendingAnimations.play(client.player, motion));
		for (int tick = 0; tick < 30; tick += 2) {
			String name = "reel_%s_%s_%02d".formatted(view, motion.name().toLowerCase(java.util.Locale.ROOT), tick);
			at(start + 7 + tick, () -> screenshot(name));
		}
		return start + 38;
	}

	/** Straight, sideways and through a curve, from the front and from behind. */
	private void recordSurfing(int start) {
		at(start, () -> {
			client.options.hideGui = true;
			client.options.fov().set(60);
			onServer(() -> {
				setWater(BendingData.MAX_WATER);
				player().teleportTo(player().serverLevel(), 0.5, LAKE_Y, LAKE_Z - 2.5, 0.0f, 0.0f);
			});
		});
		at(start + 5, () -> key(GLFW.GLFW_KEY_4));
		at(start + 24, () -> hold(client.options.keyUp, true));
		for (int step = 0; step < 6; step++) {
			boolean front = step % 2 == 1;
			String name = "reel_surf_" + step;
			at(start + 6 + 3 * step, () -> client.options.setCameraType(front ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK));
			at(start + 8 + 3 * step, () -> screenshot(name));
		}
		at(start + 34, () -> screenshot("reel_ride_ahead"));
		at(start + 35, () -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		at(start + 37, () -> {
			screenshot("reel_ride_ahead_front");
			hold(client.options.keyUp, false);
			hold(client.options.keyRight, true);
			client.player.setXRot(-20.0f);
		});
		at(start + 46, () -> screenshot("reel_ride_right_front"));
		at(start + 54, () -> {
			screenshot("reel_ride_right_front_b");
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			client.player.setXRot(15.0f);
		});
		at(start + 56, () -> {
			screenshot("reel_ride_right_back");
			hold(client.options.keyRight, false);
			hold(client.options.keyLeft, true);
		});
		at(start + 61, () -> screenshot("reel_ride_turning"));
		at(start + 66, () -> {
			screenshot("reel_ride_left_back");
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			client.player.setXRot(-20.0f);
		});
		at(start + 69, () -> {
			screenshot("reel_ride_left_front");
			hold(client.options.keyLeft, false);
			hold(client.options.keyUp, true);
		});
		for (int step = 0; step < 10; step++) {
			String name = "reel_curve_" + step;
			at(start + 72 + 2 * step, () -> {
				client.player.setYRot(client.player.getYRot() + 14.0f);
				screenshot(name);
			});
		}
		at(start + 95, () -> {
			hold(client.options.keyUp, false);
			finish();
		});
	}
	private void showMotions(int start, String name, BendingMotion... motions) {
		at(start, () -> {
			for (int i = 0; i < motions.length; i++) {
				RemotePlayer dancer = new RemotePlayer(client.level, new GameProfile(UUID.randomUUID(), "dancer" + i));
				dancer.setId(-1000 - i);
				dancer.moveTo(0.5 + 1.9 * (i - 2), LAKE_Y, LAKE_Z - 7.5, 40.0f, 0.0f);
				dancer.setYBodyRot(40.0f);
				dancer.yBodyRotO = 40.0f;
				dancer.setYHeadRot(40.0f);
				dancer.yHeadRotO = 40.0f;
				dancer.setOnGround(true);
				client.level.addEntity(dancer);
			}
		});
		at(start + 4, () -> {
			for (int i = 0; i < motions.length; i++) {
				BendingAnimations.play((RemotePlayer) client.level.getEntity(-1000 - i), motions[i]);
			}
		});
		for (int step = 0; step < 9; step++) {
			int ticks = List.of(1, 3, 5, 7, 9, 11, 14, 18, 24).get(step);
			String shot = "%s_motion_%02d".formatted(name, ticks);
			at(start + 4 + ticks, () -> screenshot(shot));
		}
		at(start + 34, () -> {
			for (int i = 0; i < motions.length; i++) {
				client.level.removeEntity(-1000 - i, Entity.RemovalReason.DISCARDED);
			}
		});
	}

	/** Where the brush is on the paper of Paper Punch. */
	private double[] pen = {0.0, 0.0};

	private void at(int tick, Runnable step) {
		if (script.put(tick, step) != null) {
			failures.add("two steps of the test share tick " + tick + ", the first one is lost");
		}
	}

	/** Waits a moment for the other side. Returns false when it does not come, because it has stopped. */
	private static boolean waitFor(BooleanSupplier ready) {
		long end = System.nanoTime() + LONGEST_WAIT_NANOS;
		while (!ready.getAsBoolean()) {
			if (System.nanoTime() > end) {
				return false;
			}
			LockSupport.parkNanos(200_000L);
		}
		return true;
	}

	private void tick(Minecraft minecraft) {
		client = minecraft;
		if (++totalTicks > TIMEOUT_TICKS) {
			failures.add("timed out at world tick " + worldTicks);
			finish();
			return;
		}
		if (client.player == null || client.level == null) {
			if (!creatingWorld && client.screen != null && client.getOverlay() == null) {
				creatingWorld = true;
				createWorld();
			}
			return;
		}
		if (client.mouseHandler.isMouseGrabbed()) {
			// Otherwise the real mouse turns the view during the test.
			client.mouseHandler.releaseMouse();
		}
		if (++worldTicks == 0 && skipping) {
			worldTicks = START_TICK;
		}
		if (client.isPaused() || !waitFor(() -> clientSteps - serverSteps < 2)) {
			clientSteps = serverSteps;
		}
		// Several ticks in one frame would otherwise get to see what the server sent only after the last of them.
		client.managedBlock(() -> client.getPendingTasksCount() == 0);
		if (client.player == null || client.level == null) {
			return;
		}
		clientSteps++;
		paced = !client.isPaused();
		Runnable step = script.get(worldTicks);
		if (step != null) {
			step.run();
		}
		if (END_TICK > 0 && worldTicks >= END_TICK) {
			finish();
		}
	}

	private void createWorld() {
		client.options.pauseOnLostFocus = false;
		client.options.onboardAccessibility = false;
		client.options.renderDistance().set(5);
		// Leaves the computer's power to whatever the user does meanwhile.
		client.options.enableVsync().set(false);
		client.options.framerateLimit().set(60);
		// How the user plays.
		client.options.bobView().set(false);
		client.options.fov().set(90);
		setGuiScale(2);
		client.getTutorial().setStep(TutorialSteps.NONE);
		String name = "smoke-" + System.currentTimeMillis();
		GameRules rules = new GameRules();
		rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
		rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
		rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
		LevelSettings settings = new LevelSettings(name, GameType.SURVIVAL, false, Difficulty.NORMAL, true,
				rules, WorldDataConfiguration.DEFAULT);
		client.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(1L, false, false),
				registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
						.getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
				client.screen);
	}

	private void setUpScene() {
		ServerPlayer player = player();
		ServerLevel level = player.serverLevel();
		level.setDayTime(6000);
		player.teleportTo(level, 0.5, FLOOR_Y, 0.5, 0.0f, 5.0f);
		player.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
		player.getInventory().setItem(3, new ItemStack(Items.STONE, 64));

		target = EntityType.COW.create(level);
		target.setNoAi(true);
		target.moveTo(0.5, FLOOR_Y, 6.0, 90.0f, 0.0f);
		level.addFreshEntity(target);
	}

	private void setWater(int water) {
		BendingManager.set(player(), BendingManager.get(player()).withWater(water));
	}

	private void digPond() {
		for (BlockPos pos : BlockPos.betweenClosed(-4, (int) FLOOR_Y - 1, 3, -2, (int) FLOOR_Y - 1, 5)) {
			player().serverLevel().setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
		}
	}

	/** A sand hill with a lake in it, eight blocks deep, with plants on the floor. */
	private void digLake() {
		ServerLevel level = player().serverLevel();
		level.setDayTime(6000);
		for (BlockPos pos : BlockPos.betweenClosed(-9, (int) FLOOR_Y, LAKE_Z - 10, 9, LAKE_Y - 1, LAKE_Z + 14)) {
			boolean lake = Math.abs(pos.getX()) <= 7 && pos.getZ() >= LAKE_Z && pos.getZ() <= LAKE_Z + 12 && pos.getY() >= LAKE_Y - 8;
			BlockState state = lake ? Blocks.WATER.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState();
			if (lake && pos.getY() == LAKE_Y - 8 && (pos.getX() * 7 + pos.getZ() * 3) % 5 == 0) {
				state = Blocks.SEAGRASS.defaultBlockState();
			}
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}
		player().teleportTo(level, 2.5, LAKE_Y, LAKE_Z - 7.5, 12.0f, 8.0f);
		setWater(BendingData.MAX_WATER);
	}

	private void spawnVictim() {
		ServerLevel level = player().serverLevel();
		victim = EntityType.VILLAGER.create(level);
		// It keeps its AI, because the game does not move mobs without one, but it cannot walk away.
		victim.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
		victim.moveTo(0.5, LAKE_Y, LAKE_Z - 1.5, 180.0f, 0.0f);
		level.addFreshEntity(victim);
	}

	/** A tough cow on the shore, straight ahead of the player. */
	private void spawnDummy() {
		ServerLevel level = player().serverLevel();
		player().teleportTo(level, 2.5, LAKE_Y, LAKE_Z - 8.5, 0.0f, 5.0f);
		setWater(BendingData.MAX_WATER);
		dummy = EntityType.COW.create(level);
		dummy.setNoAi(true);
		dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
		dummy.setHealth(100.0f);
		dummy.moveTo(2.5, LAKE_Y, LAKE_Z - 1.0, 90.0f, 0.0f);
		level.addFreshEntity(dummy);
	}

	private void checkCow(int hits) {
		float expected = target.getMaxHealth() - 4.0f * hits;
		check(target.getHealth() == expected,
				"after " + hits + " casts the cow should have " + expected + " health, has " + target.getHealth());
		int water = BendingManager.get(player()).water();
		int spent = BendingData.MAX_WATER - 10 * hits;
		check(water >= spent && water <= spent + 4, "after " + hits + " casts water should be about " + spent + ", is " + water);
	}

	private void key(int code) {
		KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(code));
	}

	private void click(int button) {
		KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(button));
	}

	private void hold(KeyMapping key, boolean down) {
		key.setDown(down);
	}

	private void hold(InputConstants.Key key, boolean down) {
		KeyMapping.set(key, down);
		if (down) {
			KeyMapping.click(key);
		}
	}

	/** Sends a wheel turn through the game's own handler, which is private. */
	private void scroll(double amount) {
		try {
			Method onScroll = MouseHandler.class.getDeclaredMethod("onScroll", long.class, double.class, double.class);
			onScroll.setAccessible(true);
			onScroll.invoke(client.mouseHandler, client.getWindow().getWindow(), 0.0, amount);
		} catch (ReflectiveOperationException e) {
			failures.add("could not scroll: " + e);
		}
	}

	/** Moves the mouse onto a skill, through the game's own handler. */
	private void hover(Skill skill) {
		Vec2 center = ((SkillTreeScreen) client.screen).center(skill);
		double scale = client.getWindow().getGuiScale();
		try {
			Method onMove = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
			onMove.setAccessible(true);
			onMove.invoke(client.mouseHandler, client.getWindow().getWindow(), center.x * scale, center.y * scale);
		} catch (ReflectiveOperationException e) {
			failures.add("could not move the mouse: " + e);
		}
	}

	private void clickSkill(Skill skill) {
		hover(skill);
		Vec2 center = ((SkillTreeScreen) client.screen).center(skill);
		client.screen.mouseClicked(center.x, center.y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
	}

	private int hotbarSlot() {
		return client.player.getInventory().selected;
	}

	private void setGuiScale(int scale) {
		client.options.guiScale().set(scale);
		client.resizeDisplay();
	}

	private void onServer(Runnable step) {
		client.getSingleplayerServer().execute(step);
	}

	private ServerPlayer player() {
		return client.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
	}

	private void screenshot(String name) {
		Screenshot.grab(client.gameDirectory, "smoke_" + name + ".png", client.getMainRenderTarget(), message -> {
		});
	}

	private void check(boolean passed, String expectation) {
		if (!passed) {
			failures.add(expectation);
		}
	}

	private void finish() {
		if (failures.isEmpty()) {
			LOGGER.info("SMOKE PASS");
			client.stop();
		} else {
			failures.forEach(failure -> LOGGER.error("SMOKE FAIL: {}", failure));
			Runtime.getRuntime().halt(1);
		}
	}
}
