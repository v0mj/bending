# Body movements of the bender

Style: flowing martial arts, close to tai chi. The body leads and the water follows.

**One big clear pose per move, held long enough to see.** It is seen from behind, a few blocks away, for half a second. Arms
long and away from the body, back leg long, hips mostly at 10 or higher, the chest leans little. Deep crouches with folded arms
and several beats in a second were tried first and looked terrible in play. After the strike the pose keeps drifting a little,
or it looks frozen.

The rig is `tools/player_anim.py` (read its header and `REST`). Every clip is a JSON file in `art/player/clips`:

    {"length": 30, "fade_in": 2, "fade_out": 8, "aim": 0.7, "sheet": [0, 2, 4, 7, 10, 13, 17, 22, 30],
     "tracks": {"hips": [[0, [0, 0, 12]], [4, [-1, -2, 9], "settle"]], "chest": [[0, [0, 0, 0]], [5, [10, -25, 0], "snap"]]}}

- Each control has its own keys `[tick, [a, b, c], ease]`. Eases: smooth (default), linear, hold, accelerate, snap, settle, overshoot.
- Positions are [right, forward, up] in pixels, the ground is 0. Rotations are [pitch forward, yaw right, roll right] in degrees.
- 32 px tall, hips at 12, shoulders at 22 and 5 to each side, eyes at 28. An arm reaches 10 px, a leg 12.
- Hands and feet are places in the world. Lift a foot (up > 0) to step; a foot on the ground must not move and stays at 0.
  The tool puts a tilted sole on its lowest edge by itself.
- `head` is on top of where the player looks. Keep it near 0.
- `aim`: how much the arms follow the view, 0 to 1. `parts`: only these belong to the clip (body, head, arm_r, arm_l, leg_r, leg_l).
- `loop: true`: first and last key of every control are equal, at 0 and at `length`.
- The body blends in and out with `fade_in` and `fade_out`. A single move ends near standing, or near its stance if it has one.

## Stances (loops, slow and alive: breathing, weight drifting, hands drawing slow curves)

| Clip | Length | What |
|---|---|---|
| `charge_small` | 40 | Right hand and left hand turn slowly around a small ball at the right side, centre [7.5, 9, 17], radius 3 |
| `charge_big` | 40 | The same with a grown ball, centre [9.5, 13, 19.5], radius 8. Deeper, heavier stance. Both blend into each other |
| `octopus_stance` | 48 | Wide stance, arms out in waves like the eight arms of water around the player. Aim 0 |
| `tentacles_stance` | 48 | Leaning forward, hands low and open to both sides, as if leading four tentacles from the back. Aim 0.3 |
| `holding_stance` | 40 | One foot ahead, both hands hold somebody up in the air ahead by tentacles. Strain in the body. Aim 1 |
| `surf_stance` | 40 | Riding a wave. The body is already turned 55 degrees to the left of the ride by the game, so the ride goes to the right and ahead of the body. Bent knees, feet wide along the ride (to the right and left), arms balancing. Aim 0 |
| `kite_stance` | 48 | Flying somebody like a kite: one foot ahead, leaning back, right hand high beside the head on the string, left hand reeling at the chest. Aim 0.4 |
| `stream_stance` | 36 | Flying through the Wind Tunnel: chest far ahead, arms and legs trailing behind. Aim 0 |
| `storm_eye_stance` | 40 | Wide stance, the right palm ahead and the left one behind, both stirring the wind around the body. On the ball of air only the arms take part. Aim 0 |
| `whirlball_stance` | 40 | Cross-legged on top of a ball of air, both hands low beside it to keep it whirling. The game leans the whole body. Aim 0 |
| `steer_stance` | 40 | Steering something far away, the tornado or the dragon: the right hand points ahead at it and draws small curves, the left arm is far behind. Aim 0.8 |
| `dragon_stance` | 30 | Riding the Cloud Dragon: a low, long lunge along its back, the chest far ahead, both hands on the ends of its antlers, which bend to wherever the hands are here. The game tilts and banks the whole body. Aim 0 |
| `breath_stance` | 20 | Breathing fire: the chest far ahead, both arms thrown back and out, shaking a little with the force. Aim 0 |
| `fire_dance_stance` | 24 | Whirling with a lash in each hand: both arms wide and long, one low and one high, leaning back. The game spins the whole body with the lashes. Aim 0 |
| `puppet_stance` | 40 | Leading somebody on strings: both hands ahead at the height of the face, going up and down in turn. Aim 0.5 |
| `heartstop_stance` | 16 | A heart above the right fist, which is stretched out and trembles, the left arm far behind. Aim 0.7 |
| `jets_stance` | 30 | Flying on jets of fire: stretched out, both hands down beside the hips with the palms to the ground. The game lays the whole body into the flight. The flames start where the hands and feet are, see `NOZZLES`. Aim 0 |

## Moves

| Clip | Length | Beats |
|---|---|---|
| `shot` | 18 | Small Water Shot, leaves at once: tick 0 already coiled, by tick 3 one straight palm (right), the other hand at the hip, held until 9. Aim 1 |
| `big_shot` | 26 | Starts in `charge_big`. Both palms and the whole body by tick 3.5, held until 13. Aim 1 |
| `undertow` | 34 | Vines rise from a lake floor: 0-3 reach down, 3-7.5 scoop up, tick 8 they grab, 8-11 yank down with the whole weight, hold low until 19, recover. Aim 0.2 |
| `prison` | 36 | 0-5 gather and open wide, tick 10 the hands close as the water does, 12-17 lift, let it hang until 25, recover. Aim 0.7 |
| `surf` | 18 | Jumps on the wave: sinks low and scoops the crest up, rises by tick 9, ends in `surf_stance` (same turned body). Aim 0 |
| `octopus` | 22 | 0-4 gather low, 4-9 fling open as eight arms shoot up, ends in `octopus_stance`. Aim 0 |
| `tentacles` | 22 | 0-4 hunch over, 4-8 throw the chest open as tentacles burst out of the back, ends in `tentacles_stance`. Aim 0 |
| `grab` | 16 | Starts in `tentacles_stance`. Right hand shoots out by tick 3, the tentacle arrives at tick 5, then the hand closes and pulls. Ends in `holding_stance`. Aim 1 |
| `throw` | 20 | Starts in `holding_stance`. Everyone is released right at tick 0-1: a big swing of hips and both arms from the right across to the left. Ends in `tentacles_stance`. Aim 0.8 |
| `mirror` | 22 | 0-2 both arms crossed ahead of the chest, by tick 5.5 flung wide open while the body leans back out of its reflection, held until 13. The legs only join in on the ground. Aim 0 |
| `freeze` | 30 | 0-2 winds up to the right, by tick 4.5 a deep lunge with the right palm ahead as the frost leaves, the left arm far behind, held until 16. Aim 0.3 |
| `tidal_wall` | 32 | 0-2.5 both arms scoop low, by tick 7 they are flung up as the wave rises, held until 18. While the key makes the wave grow, the clip waits at 16. When it is sent off, `big_shot` pushes it. Aim 0 |
| `whale` | 64 | 0-6 both arms scoop low behind, 12-18 they sweep up as the whale breaks out at 14, held high while it flies over, 38-46.5 they press down and it lands at 48. While the key makes it grow, the clip waits at 12, and at 38 for a landing that comes later. Aim 0 |
| `lash` | 12 | Only `"parts": ["arm_r"]`: the right arm whips straight ahead like the arm of water, which lands at tick 4, and curls back into `octopus_stance`. Aim 0 |
| `homewind` | 24 | Starts in `charge_big`. The right arm is flung from the hip across the body like a discus by tick 3.5, held until 12. Aim 0.8 |
| `kite` | 18 | 0-3 scoops low, by tick 7 the right hand is up on the string. Ends in `kite_stance`. Aim 0.4 |
| `kite_yank` | 24 | Starts in `kite_stance`. By tick 3.5 the whole weight has dropped onto the string, held until 12. Aim 0.2 |
| `wind_tunnel` | 9 | Both arms draw the air from the left hip out to where it goes by tick 3, then the ride begins in `stream_stance`. Aim 0.8 |
| `whirlball` | 18 | 0-3 gathers the air low between the hands, 3-7.5 hops up with the legs tucked in, by 11.5 lands cross-legged and sinks in. Ends in `whirlball_stance`. Aim 0 |
| `storm_eye` | 20 | 0-3.5 wraps the wind around the body with crossed arms, by tick 8 both arms fling open. Ends in `storm_eye_stance`. Aim 0 |
| `storm_eye_throw` | 26 | Starts in `storm_eye_stance`. 0-3 winds up far to the right, by tick 6.5 the right hand points where everything flies, held until 16. Aim 0.8 |
| `balloon` | 28 | Three thrusts with both palms at ticks 2, 7 and 12, one for each blast of air, the last one held until 19. Aim 1 |
| `balloon_prick` | 22 | One straight jab with the right hand by tick 2.5, held until 11, the other arm far behind. Aim 1 |
| `dead_air` | 26 | Both hands reach out and close around the target from afar by tick 3.5, held until 15. Aim 0.9 |
| `dead_air_plant` | 28 | Both arms high, by tick 5 they press the air down in a low stance, held until 16. Aim 0 |
| `pinball` | 22 | Starts high beside the head. The right arm throws the ball overhand by tick 3, held until 10. Aim 0.9 |
| `cloud_steps` | 26 | 0-3 gathers the air low, by tick 8 both arms are out like wings, held until 16. Aim 0 |
| `cloud_step` | 13 | Only body and arms: both arms beat down like wings by tick 3, once for each jump. Aim 0 |
| `vacuum` | 40 | 0-2.2 arms wide, the clap lands at tick 4 as the air vanishes. The hands stay shut and are drawn in until 21, by 23.4 they fly apart as the air slams back at 22, held until 29. Aim 0.6 |
| `tornado` | 36 | 0-3 winds up low, by tick 10 the right hand whirls high above the head. While the key makes it grow, the clip waits at 13. By 16.5 the hand sends it off. Ends in `steer_stance`. Aim 0.2 |
| `cloud_dragon` | 40 | 0-3.5 gathers low, by tick 9.5 both arms are up as the dragon rises. While the key makes it grow, the clip waits at 14. By 18 both hands are thrust ahead like jaws, held until 27. Ends in `steer_stance`. Aim 0.3 |
| `dragon_mount` | 18 | The leap on its back: 0-2 in the air with both arms high, by tick 4.5 it lands deep with both hands on the antlers, 9.5 rebounds. Ends in `dragon_stance`. Aim 0 |
| `fire_jab` | 15 | The flames leave at tick 0. The right fist is straight ahead by tick 2, held until 8, the other one at the hip. Aim 1 |
| `fire_cross` | 15 | The same with the left fist, and the body turned the other way. The feet are where `fire_jab` leaves them. Aim 1 |
| `fire_kick` | 22 | The right leg is stretched out at the height of the hips by tick 2.5, held until 10, while the body leans far back with both arms wide. Aim 0 |
| `dragon_breath` | 16 | 0-4.5 breathes in, leaning back with both arms wide, by tick 7 the chest is thrown ahead as the fire comes at 6. Ends in `breath_stance`. Aim 0 |
| `fire_wall` | 30 | 0-2 both arms cross low, by tick 6 they are thrown wide apart as the flames race to both sides, held until 17. Aim 0 |
| `fire_wall_burst` | 24 | Both palms push out ahead and to the sides by tick 3, held until 12. Aim 0.3 |
| `fire_jets` | 12 | Crouched at tick 0, stretched out by tick 3 as the jets lift off. Ends in `jets_stance`. Aim 0 |
| `little_sun` | 36 | 0-3 gathers low, by tick 9.5 both hands carry the sun above the head. While the key makes it grow, the clip waits at 12. By 15.5 both arms have thrown it down ahead, held until 24. Aim 0 |
| `boulder` | 26 | 0-1 a stomp, both hands reach to the ground; by tick 5 the rock is up and the right fist is drawn back. While the key makes it grow, the clip waits at 5. The fist hits it at 7, held until 14. Aim 0.8 |
| `stone_jaws` | 30 | 0-7 both arms open wide, the right one above and the left one below, like jaws. They snap shut ahead at tick 9, when the rock does, held until 18. Aim 0.7 |
| `bulwark` | 30 | 0-2 squats low and wide with both hands at the ground, by tick 6 both arms heave the slabs up, held until 16. Aim 0 |
| `bulwark_kick` | 24 | The knee comes up at tick 1, the right leg kicks straight ahead by tick 3, held until 10. Aim 0 |
| `mole_dive` | 12 | Hands together overhead, by tick 3 a header into the ground, bent double at 7, when the player is gone. Aim 0 |
| `mole_burst` | 24 | Out of the ground with the right fist straight up by tick 2.5, one knee raised, held until 14. The legs only join in on the ground. Aim 0 |
| `titan_hand` | 44 | 0-3 the right hand reaches down, by tick 11 it is high up as the hand of rock rises. While the key makes it grow, the clip waits at 13. 14-19 draws back, slams down at 23, held until 31. Aim 0 |
| `hot_potato` | 24 | The coal leaves at once: 0-1 the right hand is far behind, by tick 3.5 it has tossed it from below, held until 12. Aim 0.8 |
| `fireflies` | 30 | 0-3 both hands are cupped low, by tick 9 they open wide with the palms up as the sparks rise, held until 18. Aim 0 |
| `fireflies_send` | 24 | From high beside the head the right hand points straight at the target by tick 3.5, held until 13, the left arm far behind. Aim 0.8 |
| `phoenix` | 38 | 0-3 crouches with crossed arms, by tick 10 both arms are up and wide like wings, held until 22. While the key makes it grow, the clip waits at 13. Aim 0 |
| `phoenix_dive` | 28 | The wings of the arms fold: by tick 4.5 the right hand is thrust down ahead, held until 15, the left one behind. Aim 0.5 |
| `fire_whip` | 30 | 0-1 coiled far to the right with the right hand behind, 1-7 the arm sweeps flat across to the left with hips and chest, held until 14. Aim 0.3 |
| `fire_whip_yank` | 28 | Starts as the whip wraps around somebody: 0-2.2 both hands reach ahead on the whip, by tick 4.5 the whole weight has hauled it to the right hip, held until 14. The target starts to fly at 3. Aim 0.2 |
| `fire_dance_crack` | 34 | Starts in the whirl: by tick 2 both hands are thrown up behind the head, by tick 6 the whole body has come down in a lunge as the lashes hit the ground, held until 16. Aim 0 |
| `phoenix_rebirth` | 42 | 0-4 sunk down, by tick 10 thrown upright with the chest and both arms wide open, held until 24. Aim 0 |
| `launch_pad` | 24 | 0-1 a deep squat, by tick 3 stretched out with the right fist straight up, held until 12. The legs only join in on the ground. Aim 0 |
| `fissure` | 30 | 0-2.4 the right knee and both arms are high, the foot stomps at tick 4 with both arms pressed down, held until 15. Aim 0 |
| `fissure_shut` | 26 | 0-1.4 arms wide, the clap lands at tick 3 when the ground does, held until 13. Aim 0.3 |
| `stone_armor` | 34 | 0-3 both hands reach down to the sides, by tick 11 they are crossed ahead of the chest as the rocks arrive, held until 21. Aim 0 |
| `stone_armor_shoot` | 26 | Starts crossed. By tick 3 both arms burst open ahead as the rocks fly off one after another, held until 14. Aim 0.6 |
| `golem` | 42 | 0-4 both hands dig into the ground, by tick 11 they have heaved the giant up, held until 24. While the key makes it grow, the clip waits at 13. Aim 0 |
| `puppet` | 20 | By tick 3 both hands reach low ahead, by tick 9 they have pulled the strings up. Ends in `puppet_stance`. Aim 0.5 |
| `puppet_wring` | 26 | Starts in `puppet_stance`: by tick 3.5 both arms cross and twist with the whole chest, held until 13. Aim 0.4 |
| `heartstop` | 18 | By tick 3 the right hand has shot out to grab, by tick 9 it lifts. Ends in `heartstop_stance`. Aim 0.7 |
| `heartstop_fling` | 28 | Starts in `heartstop_stance`: by tick 3 the right arm has thrown somebody across to the left, held until 13. Aim 0.5 |
| `transfusion` | 60 | By tick 3.5 both hands reach ahead, by tick 12 they have torn the blood out and are wide open, the chest up, until 47. The blood arrives at 12 and ends at 48. Aim 0.3 |
| `red_thorns` | 24 | By tick 2.5 crouched with the right hand near the ground, by tick 5 it has torn upward, the whole body stretched as the thorns come out, held until 12. Aim 0.2 |
| `blood_moon` | 46 | By tick 5 both hands reach down, by tick 22 they have heaved the moon up over the head, held until 34. Aim 0 |
| `blood_moon_pour` | 46 | Starts with both arms up: by tick 4 they pull down before the face, by tick 12 the chest is wide open and the head back, until 34. Aim 0 |
| `thunderbolt` | 10 | By tick 4 both arms go out low and wide. Ends in `thunderbolt_stance`. Aim 0 |
| `thunderbolt_stance` | 18 | Both hands circle opposite each other. `ThunderboltEffect.hand` knows the same circles. Aim 0 |
| `thunderbolt_shoot` | 28 | By tick 2.5 the right arm points, the left one is far behind, held until 14. The bolt leaves at 2. Aim 1 |
| `flash` | 20 | Arrives in a deep lunge with the right hand ahead, slowed down by tick 6, held until 9. Aim 0.2 |
| `redirect` | 10 | By tick 3 the open left hand is ahead and the right one at the hip. Ends in `redirect_stance`. Aim 0.8 |
| `redirect_stance` | 20 | Waiting for a blow like that. `RedirectEffect.palm` knows where the hand is. Aim 0.8 |
| `ball_lightning` | 28 | By tick 3.5 both hands hold the ball between them, by tick 6.5 they have pushed it off, held until 14. Aim 0.6 |
| `thunderstorm` | 40 | 4-10 the right hand stirs the sky, by tick 16 it is thrust straight up as the cloud has gathered, held until 27. Aim 0 |
| `thunderstorm_strike` | 22 | The right arm is up and has come down by tick 2 in a lunge. The bolt strikes at 0. Aim 0.5 |
| `snap` | 20 | By tick 2 the right hand snaps ahead in a lunge, held until 9. The ring leaves at 2. Aim 1 |
| `shout_stance` | 20 | Drawing breath: leaned far back with both hands beside the head. Aim 0.3 |
| `shout` | 34 | Starts in `shout_stance`. By tick 2 the whole body is thrown forward, the hands form a funnel at the mouth, held until 15. Aim 0.5 |
| `barrier_run` | 8 | One double step of a run with the arms thrown back. The feet slide in the check, because the ground moves below them. `SoundBarrierEffect.stride` plays it faster with the speed. Aim 0 |
| `hum` | 14 | By tick 3 both arms swing up and out, by tick 6 the palms meet before the chest in a wide stance. Ends in `hum_stance`. Aim 0 |
| `hum_stance` | 40 | Knees bent, head down, the palms tremble before the chest. Aim 0 |
| `hum_end` | 28 | Starts in `hum_stance`. By tick 3 both arms are thrown open, held until 12. Aim 0 |
| `earworm` | 30 | By tick 3 the right hand is drawn back to the ear, by tick 6 it lets the tune fly off, held until 15. Aim 0.7 |
| `great_bell` | 40 | By tick 4 low over the knees, by tick 10 both hands have lifted the bell overhead, held until 28. Aim 0 |
| `bell_ring` | 26 | Both arms pull the rope down from overhead by tick 3, held until 11, and are up again by 20. The bell rings at 0. Aim 0 |
| `magma_bomb` | 26 | Both hands dig low, by tick 5 the right one has heaved the blob back beside the shoulder and waits there while it grows. Overarm throw at 7, held until 14. Aim 0.8 |
| `lava_surf_stance` | 40 | Side-on and deep in the knees on the slab, arms wide. Aim 0 |
| `obsidian` | 30 | Low, then both arms close before the face by tick 7, when the shell is hard. Goes over into `obsidian_stance`. Aim 0 |
| `obsidian_stance` | 40 | Crouched behind both forearms. Aim 0 |
| `obsidian_burst` | 28 | From the crouch both arms are thrown open by tick 2.5, held until 13. Aim 0 |
| `floor_is_lava` | 32 | Hands up by tick 3, both palms press the ground down by 6, held until 17. Aim 0.4 |
| `floor_harden` | 24 | The right fist turns and pulls shut by tick 2.5, held until 12. Aim 0.4 |
| `volcano` | 32 | Deep over the ground by tick 4, then both hands lift the mountain until 13 and wait there while it grows. Aim 0 |
| `volcano_erupt` | 40 | Both arms thrown up and open by tick 3, held until 22. Aim 0 |
| `brush_stroke` | 24 | From the hip into a long lunge, the arm a line with the ink by tick 2, held until 11. Aim 0.9 |
| `brush_sweep` | 32 | From the upper right across to the lower left by tick 5, hips turn along, held until 15. Aim 0.6 |
| `paper_stance` | 40 | Painting on a sheet right ahead: the right arm draws a slow loop at the height of the face, the left hand is at the hip. Aim 0.8 |
| `paper_punch` | 30 | Fist at the hip, then straight through the paper at tick 3 with hips and back leg behind it, one line, held until 14. Aim 1 |
| `brush_stance` | 40 | The right arm held far back like a heavy brush. Aim 0.5 |
| `ink_tiger` | 34 | Back, belly and tail painted until tick 8, then the hand points and lets it go at 9.5, held until 18. Aim 0.5 |
| `paper_screen` | 30 | Both hands part from the chest and pull the paper open by tick 6, held until 15. Aim 0 |
| `paper_screen_throw` | 26 | Both palms push ahead by tick 2.2, held until 12. Aim 0.4 |
| `ink_slide_stance` | 40 | A long, low glide, side-on. The left hand draws the way ahead, the right one trails high. Aim 0 |
| `blackout` | 28 | Scooped from the lower right and thrown up ahead by tick 3, held until 13. Aim 0.7 |
| `cranes` | 34 | The arms beat like wings: up at 8, down at 11, up at 15, held until 22. Aim 0 |
| `cranes_dive` | 28 | Both arms from above down ahead by tick 3, held until 13. Aim 0.5 |
| `inkwell` | 28 | One hand pours toward the ground by tick 5, the other holds the sleeve, until 14. Aim 0.4 |
| `inkwell_dive` | 12 | Straight down, both hands above the head by tick 3. Aim 0 |
| `inkwell_rise` | 28 | From a crouch, one palm to the sky by tick 3, held until 13. Aim 0 |
| `seal` | 30 | Writes above the head, both hands high at tick 11, where it waits while the seal grows. Aim 0 |
| `seal_slam` | 34 | Both hands bring it down to the ground by tick 5, held until 15. Aim 0 |
| `living_painting` | 44 | The right arm paints one large circle until tick 18, both arms open at 21, held until 30. Aim 0 |
| `painting_finish` | 42 | One turn of the whole body from high right to low left until tick 8, held low until 24. Aim 0 |
| `shadow_claws_stance` | 40 | The claw held back above the shoulder, the other hand feels ahead. Aim 0.4 |
| `shadow_claws` | 26 | Torn from the upper right to the lower left by tick 3, held until 12. Aim 0.7 |
| `shadow_spikes` | 32 | One palm on the ground at tick 3, when the first spike breaks out, held until 15. Aim 0.1 |
| `fade` | 22 | The forearm pulls the dark over the face like a cloak by tick 3, held until 9. Aim 0 |
| `shadow_sink` | 12 | Falls forward into the own shadow, hands first, by tick 4. Aim 0 |
| `shadow_rise` | 28 | Shoots up with one claw to the sky by tick 3, held until 13. Aim 0 |
| `shadow_step` | 26 | A long low lunge by tick 2, the hand already through, held until 12. Aim 0.5 |
| `shadow_hands` | 34 | Scoops low at 2, both fists close at tick 6, when the hands take hold, until 17. Aim 0.5 |
| `shadow_rip` | 34 | Reaches ahead by tick 2, tears it off with the whole body by 6, held until 16. Aim 0.5 |
| `nightfall` | 42 | Both hands up at 5, draw the dark down to both sides by tick 14, held until 26. Aim 0 |
| `shadow_giant` | 44 | Rises from the ground with the giant until tick 18, arms wide, held until 28. Aim 0 |
| `giant_right`, `giant_left` | 20 | The fist lands at tick 4, like the one of the giant, held until 9. Aim 0.7 |
| `second_hand_stance` | 20 | Winds the hand of the clock up beside the shoulder. Aim 0.5 |
| `second_hand` | 26 | Thrown flat out of the turn of the hips by tick 3, held until 12. Aim 0.8 |
| `pause` | 28 | One flat palm: halt, by tick 2.5, held until 15. Aim 0.9 |
| `slow_zone` | 32 | Pushes the air apart to both sides by tick 6, held until 16. Aim 0 |
| `time_resume` | 22 | Snaps the fingers beside the head at tick 3, held until 10. Aim 0.3 |
| `rewind_stance` | 24 | Pulled backward by the middle, arms and legs trail. Aim 0 |
| `rewind_end` | 26 | Lands with one hand on the ground by tick 3, held until 10. Aim 0 |
| `fast_forward` | 26 | On your marks, everything points ahead by tick 4, held until 11. Aim 0.3 |
| `clock_face` | 38 | One arm up like the hand at twelve at 4, then both palms lay the clock down at tick 8, held until 20. Aim 0 |
| `past_self` | 32 | Pulls somebody out of the own chest and leaves them behind by tick 6, held until 15. Aim 0 |
| `time_stop` | 48 | Arms crossed at 3, thrown open by 6.5, and the world holds still with them until 28. Aim 0 |
| `clock_ride_stance` | 40 | Side-on like on a board, both arms out for balance. Aim 0 |
