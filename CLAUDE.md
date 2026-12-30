# Bending (Minecraft 1.21.1, Fabric)

Bending mod with water, wind, fire, earth, ink, shadow and time. Mod id `elementalmod`, package `com.elementalmod`, official Mojang mappings, GeckoLib for models.

## Design decisions (from the user)

- **Style:** flowing martial arts. Body movements steer streams, whips and waves.
- **Controls:** bending mode. One key toggles it; while on, number keys and mouse buttons use moves instead of items.
- **Water:** a small meter that only counts away from water. Near water, in it or in rain, bending is free and the meter is hidden.
- **Wind:** no meter at all, because air is everywhere. Only the waits between moves limit it.
- **Fire:** no meter that runs out. Hits heat the bender up, and at full heat the flames hit harder.
- **Earth:** no meter and no number. It bends the real ground: every move is made of the blocks it stands on.
- **Ink:** a full element of its own (the user's wish), no meter. The world is paper, and the bender paints.
- **Shadow and time:** full elements too (the user's wish), no meter. Their moves are simple and clear at once, like those of lava, which the user loved for that. No over-invented moves.
- **Sub bending:** strictly forbidden at first, allowed by the user since 2026-12-29. One at a time and only when they ask for it, in slots of its own on the key `B` (`SubBending`). Blood is the first, lightning the second, sound the third and lava the fourth, each with five moves and a skill tree of its own (the user's wish). The nine slots of an element stay plain: no ice, lightning, blue flames, lava, metal and the like among them.
- **Progression:** an item or place unlocks bending, then using moves earns levels that unlock more.
- **Balance:** survival first, with separate damage values against players.
- **Scope:** finish water properly, keep the code open to other elements, aim for a public release.
- **First real move:** water whip. The user left the choice to Claude ("whatever looks best").

`water_shot` started as the pipeline test move. Tapped it is a small shot; held, it grows for 1.7 seconds into a ball that costs 40 water instead of 10 and deals 12 damage instead of 4 (8 against players). `undertow`: vines rise from a lake floor, coil around a target in or near water at least two blocks deep, drag it under and hold it there.

`water_prison` works anywhere: water rises around the target, closes after 10 ticks (moving away in time escapes), lifts it and holds it for 4 seconds, 2.5 for players. Moves that hold someone aim with `Targeting`, and their entities implement `Holder`, so nobody is held twice.

`water_surf` is the riding water spout from the reference video: a crest under the feet whose tail follows the way the rider came. The rider steers it with the movement keys, holds jump to go higher, and leaves with sneak or the same key. It is a vehicle (`WaterSurfEntity`) moved by the rider's client, like a boat. It is free near water and costs 6 water a second on dry land, before the refill.

`octopus` is the octopus form from the reference video: a ring of water and eight arms that walk along with the player and strike whoever comes within 5 blocks, except teammates and the player's own pets. It lasts until the same key or an empty meter ends it. The server only sends whom a lash is aimed at (`OctopusEntity`); each client picks the arm.

`tentacles` is a mode of its own on `G` (also in its slot): four tentacles out of the back. While they are out, left click grabs whoever the player looks at (up to four), they are carried where the player looks, and right click throws them all. `TentaclesEntity` moves the targets, `TentaclesPayload` carries the clicks.

The last three slots, 7 to 9, are `mirror`, `tidal_wall` and `whale`. With them all nine slots of water are full, so a new move of water needs another way in (levels, a second page).

- `mirror`: the player dashes the way they were going, or backward from a stand, and their reflection stays behind for 8 seconds. It is a `LivingEntity` (`MirrorEntity`), because mobs can only go for those. Every mob that is after the player and closer to the reflection takes it for them. The first blow bursts it: 4 damage, 2.5 against players, and everybody close is soaked. The owner's own moves pass through it.
- `tidal_wall`: the shield of water, also on the right mouse button while water is the element. A wave 7 blocks wide rises 3.2 blocks ahead, stays for 8 seconds, swallows what others shoot (`Projectile`s, like Storm Eye) and pushes enemies out without hurting them. The owner's own shots pass. The same key sends it rolling 15 blocks over the ground: 7 damage, 4 against players, and it carries everyone along until it runs out or hits something higher than a block. Server and clients each move it (`TidalWallEntity`). It is see-through for the owner's own eyes. Held for 2 seconds (the user's wish) it grows to 13 blocks wide and 5.6 high, costs 80 instead of 35, rolls about 10 blocks further and deals 12 damage, 7 against players.
- `freeze` (out): ice would be a sub bending, so it stays out of the slots of water. The code, sounds, clip and icon are all there, only its line in `Abilities` is gone. A ring of frost runs 10 blocks outward (`FrostEntity`) and freezes open water, enemies who are wet, and water that others bend. `Soaked` remembers for 8 seconds who was hit by bent water; whoever is in water, rain or a Water Prison is wet too. A frozen target (`FrozenEntity`) stands still for 5 seconds, 2 for players, and the next blow shatters the ice for 14 damage, 7 against players. The lake turns to frosted ice and always melts again after 12 seconds. Ice is solid, so it is drawn with the game's own ice blocks (`FrozenRenderer`).
- `whale`: costs 90 and waits 45 seconds. It breaks out behind the player at tick 14, leaps over them and lands where they look at tick 48, for 16 damage in the middle and half of it at the edge, 9 against players. The same key again puts the player on its back. Its way is a curve that only depends on the time, so server and clients each work it out (`WhaleEntity.spine`), and the body follows the head along it. Held for 2 seconds (the user's wish) its back circles in the pool and it grows to 1.7 times the size, leaps up to 38 instead of 22 blocks, costs 100 and deals 24 damage, 13 against players. It breaks out 4 ticks after the key was let go (`WhaleEntity.emergeTick`).

## Wind as built

Wind is the second element. It is fully original by the user's explicit wish: take nothing from their old Maxi mod.

- `Element` says what a move bends; `Ability.element()` is water unless a move says otherwise. `V` switches the element in bending mode, and the slots and stream follow (`hud/wind_*`).
- Wind has no meter (`Element.hasMeter`). The cost of a wind move is only the practice it gives. Wind has its own level, points and skills.
- In the game now are `whirlball`, `storm_eye`, `balloon`, `dead_air`, `pinball`, `cloud_steps`, `wind_tunnel`, `tornado` and `cloud_dragon`. With them all nine slots of wind are full too. The user had `homewind` and `kite` taken out for now, to be replaced by better ideas, and later `vacuum`, for the Wind Tunnel. Their code, sounds, clips and icons are still there, only their lines in `Abilities` are gone.
- `homewind` (out): a wheel of wind that flies out, turns and comes home. It hits once on each way, pulls enemies back with it and brings items along. Held for 1.2 seconds it is larger, flies 18 instead of 10 blocks and deals 7 instead of 3 per hit.
- `kite` (out): lifts a target into the sky on a string and flies it where the player looks, 4.2 seconds, 2.5 for players. The same key yanks the string and slams it down. The blow waits 5 ticks after the landing, because clients see the target that much later.
- `wind_tunnel`: the user's idea, an air pathway to fly through, built from the older Slipstream. Up to 48 blocks long, it stays for 15 seconds and carries everyone and everything in it, friend or enemy, items and arrows, in both directions: players fly to the end they look at. It rises in a bow, or runs straight where there is no room for one, and never goes through walls. Who sneaks is left alone. Players are moved by their own client. Its rings stand still, so the speed shows. Nobody is hurt by the fall after it.
- `whirlball`: a ball of whirling air to sit on, the user's idea after the show. It rides the same over land and water, 0.66 blocks a tick, hops with jump, floats down while jump is held and rolls up walls it is steered against. Every press of jump has to be a hop, also over hills: a press shortly before landing or after leaving the ground counts, and rising ground does not cut a hop short. Sneak or the same key ends it.
- `storm_eye`: the wind shield, also on the right mouse button while wind is the element. Its pull catches every foreign `Projectile` within 2.9 blocks (arrows, water shots, fireballs, those of other mods), which then rides on `StormEyeEntity` as a passenger and circles until the same key flings all of it where the player looks. It stays until the player ends it. Server and client each move the circling things by themselves (`Orbit`). Caught water pulls a long tongue of water, everything that burns leaves a ring of flames. Fire moves that are `Projectile`s will work with it at once; a stream of fire will need its own way in.
- `balloon`: three pumps blow a target up, it floats for 6 seconds, 2.5 for players. Any blow or the same key lets the air out: it whizzes around for 1.5 seconds, bumps for 2 and lands for 7 damage, 4 against players. Left alone it comes down unhurt. `SwellingBody` turns the belly into a ball of steps, `BalloonEffect` spreads arms and legs; models without a known belly swell as a whole.
- `dead_air`: air that carries no sound, the user's idea. Looking at someone puts it around their head for 20 seconds and only they go deaf. Looking at the ground, or sneaking, plants a dome of 8 blocks for a minute: nobody hears what happens in it, and who stands in it hears nothing at all. The same key takes it back. **Only the caster may see it or hear it come and go**, so `DeadAirEntity` is invisible and sends no particles; `DeadAirEffect` draws it for the owner alone. `Silence` works out the share of a sound that is swallowed, `SoundEngineMixin` applies it to new and playing sounds. It never sets a volume of 0, or music would not come back. Wardens and sculk miss what it swallows, and deaf mobs do not notice who is behind them.
- `pinball`: the basic attack, a hard little ball of air that bounces off walls 4 times and hits harder with each. After a bounce or a hit it goes for the next enemy within 9 blocks. Held for 1.2 seconds it is larger and bounces 10 times. 3 to 6 damage and 1 more for each bounce, 14 at most, 60 % of it against players. Every bounce has to hurt (the user's wish), so it resets the damage pause of the game, and may hit the same target again as soon as it met a wall. Server and clients each fly it (`PinballEntity`).
- `cloud_steps`: for 25 seconds every jump in mid-air sets a cloud under the foot, 8 in a row until the ground gives them back. `CloudStepsEffect` jumps on the client and `CloudStepPayload` asks the server for the cloud. A `CloudEntity` stays for 6 seconds and carries everybody; from below it lets them through (`EntityMixin`). No fall damage while it lasts. The same key ends it.
- `vacuum` (out): a clap empties a spot up to 16 blocks away. From tick 4 everyone within 6.5 blocks is pulled in, at tick 22 the air slams back and throws them out for 9 damage, 5.5 against players, 40 % of it at the edge. Fires in it go out.
- `tornado`: goes where the player looks, over the ground, for 7 to 12 seconds. Held for 2 seconds it grows from 5 to 11 blocks. It carries whoever it crosses for 3.5 seconds, 2 for players, and flings them away. Water it crosses soaks them, fire, lava or magma burns them (`TornadoEntity.Load`).
- `cloud_dragon`: costs 90 or 100 and waits 35 seconds. The body follows the way the head flew, 10 to 20 blocks long. It flies where the player looks and rams for 7 to 12 damage. The same key puts the player on it, then again ends it; sneak gets off and it flies on. The rider stands on its back in a low lunge (`dragon_stance`; sitting like in a boat looked bad to the user) and tilts and banks with it (`CloudDragonEffect.turnBody`). The antlers bend back into their hands (`findGrips`), in first person to where the view shows the fists. In the rider's own eyes the head is stretched low and the top of the mane is left out, or they would see nothing but puffs.
- With the last two, the player steers in `steer_stance`, as long as they do not ride. Whoever sits, flies or rides uses other moves with the arms only (`Bender.isCarried`).
- `RideEntity` is what `WaterSurfEntity` and `WhirlballEntity` share: the rider's client moves it, the server takes the price. Nobody may lose speed when they get on or off (the user's wish): the server would set the player back both times. `ServerPlayerMixin` leaves that out when they get on, because the message could arrive a tick before the ride. `RideMomentum` (client) undoes the rest and lets them fly on afterwards. Measure this against the place of the tick before, not against `xo`, which follows the server. The server only hears about held keys while somebody rides, so every ride has to call `RideEntity.releaseKeys` when they get off, or it lets them jump on the spot forever.
- **Look:** the user's reference is the BendersMC airbending video ("new airspout", the air scooter, the airburst). All wind is a crowd of soft, see-through pixel puffs, each in its own pale tone of mint, ice or cream (`WindPuffs`, texture from `tools/draw_wind_puff.py`). Packed close they are a cloud, like the Whirlball; apart they are rings and trails of small balls of air that race outward and shrink. The game's own `small_gust` sparks and, on a hard blow, the wind charge's `gust` go with them. Not white snowflake puffs, which that video shows as the old look, and no sword arcs. `WindFlecks` throws loose puffs, picks up bits in the color of the ground and draws the rings of an impact.
- Wind is drawn after all entities, like the effects of water that surround somebody.

## Fire as built

Fire is the third element, and as original as wind.

- **Heat** (`Heat`, on the server) is the opposite of a meter. Every hit with bent fire adds to it, at most 30 % each, fire that merely burns on adds nothing. After 6 seconds without a hit it fades. When it is full, all fire deals 1.4 times the damage for 12 seconds (`BentFire.isFierce`). It keeps its normal colors. `BendingSyncPayload` tells the player.
- Whatever is made of bent fire implements `BentFire`: `FireShotEntity` is the base for what flies (a `Projectile`, so Storm Eye catches it, Tidal Wall puts it out, and water does too), `FireEntity` for what lasts. Always hit with `Heat.strike`: it knows full heat, players, wet targets who do not catch fire, and creatures of fire, who take half.
- Bent fire never sets the world on fire. Dragon Breath only melts snow and ice and lights candles and campfires.
- In the game now are nine moves, in this order: `flame_fists`, `dragon_breath`, `fire_wall`, `fire_jets`, `hot_potato`, `fireflies`, `phoenix`, `fire_whip`, `fire_dance`. With them all nine slots of fire are full too. The user had `little_sun` taken out, because it was too strong together with the Phoenix; its code is still there.
- `flame_fists`: the basic attack. Right, left, then a kick with a wide crescent. 3, 3 and 6 damage, 60 % against players, 14 blocks far, no longer waiting than 8 ticks.
- `dragon_breath`: held, up to 3.5 seconds, 9 blocks far, 4 damage every half second. A tap is a short puff.
- `fire_wall`: the shield of fire, also on the right mouse button. A bow of flames 3.4 blocks around the place where it was raised stands for 8 seconds, burns up what others shoot (tridents drop) and whoever walks in, 4 damage. The same key lets it burst outward by 4 blocks for 7 damage. From inside it is see-through.
- `fire_jets`: a `RideEntity`. Flies where the rider looks for 10 seconds, jump goes up, sneak or the same key ends it. The jets sputter for the last 2 seconds, and the fall after it does not hurt. The body is laid into the flight by `FireJetsEffect.turnBody`; `NOZZLES` there has to fit `jets_stance`.
- `little_sun` (out): grows above the head for 2.5 seconds, and is thrown when the key is let go. 7 to 20 damage within 2.8 to 6 blocks, half against players.
- `hot_potato`: a glowing coal that sticks to a target up to 22 blocks away. Whoever touches its carrier has it next, and mobs that carry it run to others. After 5 seconds it bursts for 12 damage and 1.5 more for each leap.
- `fireflies`: 14 sparks float around the player for a minute. The same key lets them dive one after another, 1.2 damage each. They light up the place with `GhostLights`: light blocks that exist only in the world of the client and are taken back when the swarm moves on. The Phoenix uses it too.
- `phoenix`: costs 90 or 100 and waits 45 seconds. It circles above its owner, and the same key lets it dive where they look, 14 to 24 damage. If the owner would die while it circles, it burns up in their place (`PhoenixEntity.saves`, from `ALLOW_DEATH`): half of the health back, and then it needs 90 seconds more.
- `fire_whip`: a lash of flames 10 blocks long sweeps from right to left through everybody ahead, 5 damage. At tick 10 it wraps around whoever of them is closest to the aim (`Holder`), at 13 it yanks them over for another 5, 60 % against players. `FireWhipEntity.angle` says where every part of it is, for the hits and for the drawing; the tip lags behind the hand. It hits nobody through walls.
- `fire_dance`: held for up to 2.8 seconds, two lashes of flame whirl around the player, 5.5 blocks far, who can still walk. 2.5 damage every half second to whoever they cross. Letting go brings both together and cracks them down 9 blocks ahead at tick 6, for 5 to 11 damage. A tap is one whole turn. `FireDanceEntity.angle` says where the lashes are, for the hits, the drawing and the body, which spins with them (`FireDanceEffect.turnBody`).
- **Look:** `FirePuffs` draws all of it: flat, pixel-cut flames that shine by themselves, each a cool puff with a small hot one before it. The color is the heat of the puff, from white over yellow, orange and red to smoke. `Flames` holds the loose ones, which rise, cool and shrink. A round `flame` for what flies, a `tongue` with a tip for what burns upward. The texture comes from `tools/draw_fire_puff.py`.
- **HUD:** the orb shows the heat, without a number, and is always there. At full heat it throws sparks and shows how long that lasts. The icons are pixel maps in `tools/fire_icons.py`.

## Earth as built

Earth is the fourth element, and as original as the others.

- **The ground is real.** `Ground.under` finds the block below the bender, at most 5 blocks down, and the whole move is made of it: turf on a meadow, sand in a desert, netherrack in the Nether. High in the air or over water there is nothing to bend, and the move says so. Hard ground (`Ground.isHard`) deals 1.2 times the damage, soft ground slows whoever it hits. Bent earth never changes blocks in the world.
- Whatever is made of it implements `BentEarth`; `EarthEntity` is the base for what stays. Always hit with `Ground.strike`.
- In the game now are nine moves, in this order: `boulder`, `stone_jaws`, `bulwark`, `mole`, `titan_hand`, `launch_pad`, `fissure`, `stone_armor`, `golem`. With them all nine slots of earth are full too.
- `boulder`: the basic attack. A stomp lifts a rock, a punch sends it off 2 ticks after the key is let go, 5 damage. Held for 1.3 seconds it is larger, rolls over the ground through everybody and deals up to 13. 60 % against players.
- `stone_jaws`: two rows of teeth bite at tick 9 around whoever the player looks at, up to 18 blocks away, 7 damage, and hold them for 3 seconds, 1.8 for players (`Holder`).
- `bulwark`: the shield of earth, also on the right mouse button. Five slabs stand for 9 seconds and stop what others shoot. The same key kicks them 14 blocks ahead for 9 damage. In first person their owner sees only the lower part of them, or they would hide everything.
- `mole`: a `RideEntity` below the surface, 7 seconds. Nobody sees or finds who digs and nothing hurts them. Jump, sneak or the same key bursts out for 9 damage around. `CameraMixin` lifts the view above the turf.
- `titan_hand`: an arm of rock slaps down where the player looks, 12 damage. Held for 2.2 seconds it is larger and deals 24.
- `launch_pad`: a pillar throws the player about 13 blocks up, or whoever they look at, for 6 damage. While they sneak it is always the player.
- `fissure`: a stomp, and a crack runs 16 blocks ahead. Whoever is on it falls in and is held as a passenger of `FissureEntity`, so walls do not push them out; the eyes stay above the ground. The same key, or time, slams it shut for 13 damage. Server and clients each find its way over the ground (`FissureEntity.nodes`). The world has no hole: `FissureEffect` draws a dim and black strip with lifted edges.
- `stone_armor`: eight rocks on the body, for a minute. They take 60 % of every blow and one breaks each time. The same key shoots off the rest (`StoneShardEntity`), 3 damage each. `StoneArmorEffect.Layer` draws them on the parts of the player model, bent joints included.
- `golem`: costs 90 or 100 and waits 45 seconds after it is gone. A real mob (`GolemEntity`), so others can fight it. It goes for monsters, whoever hits its owner and whomever they hit, 8 to 13 damage, and stays 40 to 60 seconds. Held it is 1.5 times the size. The same key puts the owner on its shoulder, who then steers it and slams both fists down with the key; sneak gets off.
- **Look:** `EarthBlocks` draws boxes with the game's own block models and biome colors, and `Rubble` holds the loose pieces that fly, bounce or are heaved up. Dust has a pale tone of the ground (`Ground.dustColor`), never the white of the game.
- **HUD:** the orb shows the block that would be bent right now, or nothing. The icons are pixel maps in `tools/earth_icons.py`.

## Blood as built

Blood is the first sub bending, and belongs to water. `B` switches between an element and its sub bending while bending mode is on, `V` goes on to the next element.

- `SubBending` lists them, `Ability.sub()` says which one a move belongs to, and `Abilities.of(element)` leaves those moves out. `Art` is either of the two, an element or a sub bending: whatever has a level, points and a skill tree of its own is asked for by its `Art` (`Ability.art()`, `Skill.of`, `BendingData.level`). A sub bending only shares the meter and the protection of its element. It has slots and a HUD of its own (`hud/blood_*`, icons in `tools/blood_icons.py`), and the HUD is only as long as it has moves (`BendingMode.slots`).
- `Blood` holds the rules: 1.25 times the damage at night and 1.5 times under a full moon or a Blood Moon (`Blood.power`), 60 % against players, and creatures without blood are refused (tag `elementalmod:bloodless`). Always hit with `Blood.strike` and heal with `Blood.heal`. What is made of it implements `BentBlood`, or it would soak whoever it hits.
- `puppet`: somebody up to 18 blocks away is seized for 12 seconds, 3 for players. They float a little above the ground, limp and with the head down, and go where the player looks. Looking at somebody else makes them attack that one, for 1.4 times their own damage and at least 5, and a creeper ignites beside them. The blow comes from the puppet, so the victim turns on it. The same key wrings the puppet for 8 damage.
- `heartstop`: held, lifts somebody up to 14 blocks away. Their heart beats above the fist of the player, faster and faster (`HeartstopEntity.BEATS`), 2.5 damage each, 7 beats, 4 for players. Letting go flings them where the player looks.
- `transfusion`: also on the right mouse button. Draws blood out of up to 3 enemies ahead within 10 blocks, 4 times 2.5 damage each, and each pull heals 1.
- `blood_moon`: costs 90 and waits 45 seconds. It rises 8.5 blocks above the player and drinks from every enemy within 12 blocks for 15 seconds, 1 damage a second. The same key, or time, pours what it drank into the player, 2 to 12 health. `SkyMood` turns the sky and the fog red around it.
- **Look:** `WaterBlobs.blood` and `WaterDrops.bleed`, puffs like water in dark reds, never pink. `SeizedBodies` poses whoever is held: limp and floating as a puppet, wound in thin dark threads, with drops that drift over to the player and no strings at their hands, arched back around the heart. The user found it "goofy" when a puppet walked and jerked on strings. It works on people, villagers and animals on four legs.

## Lightning as built

Lightning is the second sub bending, and belongs to fire. It shares the heat with it: hits heat the bender up, and at full heat it deals 1.4 times the damage.

- `Lightning.strike` is for every hit. Wet targets take 1.5 times the damage, a thunderstorm of the game gives 1.25 times, players take 55 %, and whoever is hit is slowed for 0.8 seconds. What is made of it implements `BentLightning`.
- In the game now are five moves, in this order: `thunderbolt`, `flash`, `redirect`, `ball_lightning`, `thunderstorm`.
- `thunderbolt`: the basic attack. The hands turn in circles and gather it, then two fingers point and it strikes at once, 24 blocks far, and leaps on to 2 others. Held for 1.7 seconds it reaches 36 blocks, leaps to 5 and deals 15 instead of 5 damage.
- `flash`: the player is lightning for an instant and stands up to 12 blocks further, through whoever is in the way, 4 damage each.
- `redirect`: also on the right mouse button. For 1.3 seconds the open left hand takes in the first blow (`RedirectEntity.takesIn`, from `ALLOW_DAMAGE`), which runs through the body and leaves through the other hand 6 ticks later, 1.5 times as strong, 6 to 24 damage.
- `ball_lightning`: drifts ahead for 8 seconds, goes for whoever is near and zaps 3 of them twice a second for 2. The same key bursts it for 8 within 4 blocks.
- `thunderstorm`: costs 90 and waits 45 seconds. A dark cloud follows above the player for 16 seconds, and each press calls down one of 6 bolts where they look, 9 damage.
- **Look:** `Bolts` draws straight, jagged bars in three layers (glow, blue, white) that take another way every other tick; `FirePuffs.electric` and `Flames.electricBurst` give the sparks. The cloud is made of dark wind puffs.
- **HUD:** the orb is the one of the heat in blue. Icons are put together from shapes in `tools/lightning_icons.py` with `tools/icon_shapes.py`.

## Sound as built

Sound is the third sub bending, and belongs to wind. Like wind it has no meter and no orb.

- `Resonance.strike` is for every hit. Whoever is hit keeps ringing for 4 seconds, and sound deals 1.25 times the damage to them until then. Players take 55 %. What is made of it implements `BentSound`; `SoundEntity` is the base. It does nothing in Dead Air or to somebody whose head is in it (`Resonance.isMuted`, `isDeaf`), so the two counter each other.
- In the game now are five moves, in this order: `snap`, `sound_barrier`, `hum`, `earworm`, `great_bell`.
- `snap`: the basic attack. A tight ring flies 20 blocks and cracks on whoever it hits, 4.5 damage. Held for 1.5 seconds it becomes a shout, a funnel of rings that hits everybody ahead, 8 to 14 blocks far, 5.5 to 14 damage.
- `sound_barrier`: a `RideEntity`. The runner gets faster by themself where they look, breaks through after 46 ticks with a boom of 11 damage within 6.5 blocks, and runs on for 2 seconds, also over water. The body is leaned by `SoundBarrierEffect`.
- `hum`: also on the right mouse button. For 5 seconds projectiles shatter 2.6 blocks around the player, and whoever hits them up close takes 2 damage, staggers back, and only half of the blow arrives.
- `earworm`: a tune plays in the head of somebody up to 22 blocks away, 13 notes, 7 for players, 8 ticks each. They cannot attack or bend (`EarwormEntity.isIn`) and sway to the beat (`SeizedBodies`). The last note bursts for 11 damage.
- `great_bell`: costs 90 and waits 45 seconds after it is gone. It hangs above the player, below a roof lower and smaller, and rings at ticks 26, 52 and 78. Each ring rolls over the ground, 8, 13 and 18 blocks far, for 6, 9 and 13 damage, half of it through walls.
- **Look:** `SoundRings` draws sharp, glowing lines in three layers (glow, color, core) that tremble like a wave on a screen, with bars like an equalizer on them, and notes cut from pixels. `SoundWaves` holds the loose ones. Rose and violet, deep violet for the hum, gold for the bell and the tune. No soft puffs, apart from the dust of the ground. Draw a line through many places with `line(places, ...)`, or it has gaps at the corners.
- The client does not know the height map `MOTION_BLOCKING_NO_LEAVES`; use `MOTION_BLOCKING` there.
- Icons are put together in `tools/sound_icons.py`, the shapes of the notes are in `tools/draw_sound.py`.

## Lava as built

Lava is the fourth sub bending, and belongs to earth. The user had metal first and took it out again the same day ("metal is bad"): stiff steel shapes did not please them. Like earth it has no meter.

- `Lava.strike` is for every hit. It sets whoever is hit on fire, creatures of fire take half, players 60 %, and wet targets are slowed instead of burned. What is made of it implements `BentLava`; `LavaEntity` is the base. It never sets the world on fire and changes no blocks.
- In the game now are five moves, in this order: `magma_bomb`, `lava_surf`, `obsidian`, `floor_is_lava`, `volcano`.
- `magma_bomb`: the basic attack. Drawn out of the ground at tick 5 and thrown in a bow 2 ticks after the key is let go, 5 damage, and a puddle that burns for 3 seconds. Held for 1.6 seconds it deals 14 and bursts into 6 drops.
- `lava_surf`: a `RideEntity`, a slab of the real ground on a river of lava. The river stays behind for 3.5 seconds and burns whoever stands in it, the slab rams for 6.
- `obsidian`: also on the right mouse button. A shell closes around the player and is hard after 7 ticks. Nothing gets through, they cannot walk (`KeyboardInputMixin`), and whoever hits it up close burns. The same key, or time, bursts it for 9 damage within 5 blocks.
- `floor_is_lava`: a lake 4.5 blocks around the place the player looks at, for 7 seconds. Whoever is in it sinks to the knees and burns. The same key hardens it: 7 damage, and it holds them for 4 seconds, 2.2 for players.
- `volcano`: costs 90 or 100 and waits 45 seconds. It breaks out where the player looks, at least 7.5 blocks away, and throws bombs at enemies for 5.5 to 8 seconds, 8 to 15 damage at the eruption.
- **Look:** `LavaSheet` lays the game's own lava on the ground in cells of a quarter block, with plates of blackstone where it cools. `WaterBlobs.lava` and `WaterDrops.sprayLava` draw what flies, `Molten` has the ball, the splash and the steam. Red, orange and yellow side by side in every ball, never one flat orange.
- **HUD:** no orb, like sound. Icons are in `tools/lava_icons.py`.

## Ink as built

Ink is the fifth element, not a sub bending (the user's wish). It has no meter, like wind, and no orb.

- `Ink.strike` is for every hit. It stains whoever is hit for 6 seconds, and stained targets take 1.25 times the damage from ink. Players take 60 %. What is made of it implements `BentInk`; `InkEntity` is the base. With ink in the slots nothing can blind the player (`Attunement`).
- In the game now are nine moves, in this order: `paper_punch`, `ink_tiger`, `paper_screen`, `ink_slide`, `blackout`, `cranes`, `inkwell`, `seal`, `living_painting`. With them all nine slots are full too.
- `paper_punch`: the basic attack, and the user's own idea. Held, a sheet of paper hangs ahead of the player, the view stands still and the mouse draws on it (`MouseHandlerMixin`, `PaperPunchEffect.moveBrush`); sneak lifts the brush. Let go, they punch it at tick 3, the paper is torn to shreds, and their own drawing is slapped out, grows, flies 18 blocks, carries everybody along and is printed on the wall it hits, where it runs down. 5 to 14 damage, 30 % more for whoever is slammed into a wall. Tapped, a symbol paints itself in 5 ticks. The client sends its marks with `PaintPayload`, the server keeps at most 320 and shows them to everybody.
- `brush_stroke` (out, replaced by Paper Punch, its code is still there): Tapped a line 18 blocks far, 4.5 damage. Held it is a wide stroke from the upper right to the lower left, 4.6 to 8 blocks around, 6 to 14 damage.
- `ink_tiger`: painted in 9 ticks, runs after whoever the player looks at, up to 22 blocks away, leaps and pins them on their back for 2 seconds (`Holder`), 8 damage.
- `paper_screen`: the shield of ink, also on the right mouse button. Five folds of paper keep what others shoot as drawings, 10 at most. The same key sends all of them back, 4 damage each.
- `ink_slide`: a `RideEntity` on a stroke that paints itself ahead of the rider and stays behind them. Faster downhill, jump hops, 12 seconds.
- `blackout`: ink in the eyes of everybody within 9 blocks ahead, 4 damage. Mobs lose whoever they are after for 7 seconds (`Ink.isLostTo`), players see blots on their screen for 3 (`BlackoutEffect.renderScreen`).
- `cranes`: seven birds fly where the player looks and peck for 1.5. The same key lets them dive for 8.
- `inkwell`: a pool up to 40 blocks away stays for 35 seconds. The same key sinks the player into the ground and lets them burst out of it, 7 damage around, and leaves a pool behind for the way back, four times.
- `seal`: held, a red mark is painted stroke by stroke 7 blocks above the place the player looks at. Letting go drops it, 9 to 20 damage within 2.4 to 4.8 blocks.
- `living_painting`: costs 90 and waits 45 seconds. For 14 seconds the world within 18 blocks is a picture, and mountains spring up below enemies, who take turns, 5 damage each. The same key, or time, paints one last stroke around everybody, 12 damage.
- **Look:** the user found the first ink, gray pixel strokes with a pale border, "low quality". Now `InkBrush` uses a large, smooth picture (1024 pixels, `SmoothTexture`, from `tools/draw_ink_brush.py`) with whole strokes in it: a round wet start, a deep black body, and hairs that run dry at the end. `stroke` and `flatStroke` lay one of them along a way once, however long it is; never repeat it or fill it with gray. The pale rim depends on how dark it is (`gloom`). Nothing is sorted, so whatever lies on top has to be drawn later. The server throws drops with `ModParticles.INK`, never with block particles. `InkCreatures` has the tiger and the cranes, made of a few strokes each. `InkDrops` holds the loose drops. Red only for the seal, the eyes and small accents. No smooth shapes and no gray fog.
- `InkEffects` finds everything made of ink once a tick and hands it to the class of its move, so a new entity needs one line there and not five in `ElementalModClient`.
- `InkScreen` is a post effect over the finished world, before the hands (`shaders/post/ink.json`). What the game loads as a program has to be in the folder of `minecraft`, or 1.21.1 does not find it.
- Icons are in `tools/ink_icons.py`. They may use two reds, tones 7 and 8.

## Shadow as built

Shadow is the sixth element. No meter and no orb.

- `Shadow.strike` is for every hit. In dark places, at night and inside Nightfall it deals 1.25 times the damage. Players take 60 %. What is made of it implements `BentShadow`; `ShadowEntity` is the base, `HeldEntity` the one for what holds somebody.
- In the game now are nine moves, in this order: `shadow_claws`, `shadow_spikes`, `fade`, `shadow_dive`, `shadow_step`, `shadow_hands`, `shadow_rip`, `nightfall`, `shadow_giant`. With them all nine slots are full.
- `shadow_claws`: the basic attack, three claws that tear through everybody ahead, 11 to 18 blocks far, 5 damage, held for 1.5 seconds 13.
- `shadow_spikes`: 14 spikes shoot out of the ground in a row, the first at tick 3, 7 damage.
- `fade`: the defense of shadow, also on the right mouse button. For 2 seconds the player is smoke: nothing hurts them and mobs lose them. The same key ends it.
- `shadow_dive`: a `RideEntity`. The player sinks into their own shadow, which races over ground and water and up walls for 8 seconds. Nobody can hit them. The same key, jump or sneak bursts out for 8 damage around.
- `shadow_step`: out of the shadow of whoever they look at, up to 24 blocks away, right behind them, with a blow of 7.
- `shadow_hands`: hands hold up to 3 enemies for 3 seconds, 1.7 for players, and squeeze for 3 damage each second.
- `shadow_rip`: tears the shadow off somebody. It stands up and beats them for 10 seconds, 4 damage a blow, and then goes for others.
- `nightfall`: a dome of night, 10 blocks around the player, for 10 seconds. Enemies in it see nothing and are bitten for 2 every second.
- `shadow_giant`: costs 90 and waits 45 seconds. The own shadow stands behind the player as tall as a house, and each press is a blow where they look, 10 damage within 3.2 blocks, 7 of them. In third person the view goes back to 10.5 blocks while it is there (`CameraMixin`), or it would stand between its legs.
- **Look:** `PictureBrush` draws pictures out of one sheet (`effect/shadow.png`, `effect/time.png`, both from `tools/draw_shadow_time.py`), `BodyCopy` draws the body of somebody again as a silhouette, `Motes` holds the loose bits and `Trails` the ones that stay behind. Deep black with a violet edge, white eyes. `ShadowEffects` and `TimeEffects` hand each entity to the class of its move, like `InkEffects`.
- `WorldFilter` is the post effect over the finished world. Ink, time and shadow each have one (`shaders/post/*.json`).

## Time as built

Time is the seventh element. No meter and no orb.

- `Time.strike` is for every hit. Whoever is hit is slowed for a moment. Players take 60 %. What is made of it implements `BentTime`; `TimeEntity` is the base, and `Stoppable` is what stopped time can hold.
- Whoever stands in stopped time takes no damage at first. `Time` keeps all blows, and they arrive at once when time runs on, at most 13 for players.
- In the game now are nine moves, in this order: `second_hand`, `pause`, `slow_zone`, `clock_ride`, `rewind`, `fast_forward`, `clock_face`, `past_self`, `time_stop`. With them all nine slots are full.
- `second_hand`: the basic attack. The hand of a clock flies 12 to 20 blocks, stands still for 6 ticks and comes back the way it went. 3.5 damage each way, held 8.
- `pause`: stops somebody up to 22 blocks away for 4 seconds, 2 for players. The same key lets them run on.
- `slow_zone`: the shield of time, also on the right mouse button. A bubble of 4.5 blocks for 8 seconds in which everything but its owner has a quarter of its speed, and shots stop altogether 1.9 blocks before them. The same key sends the shots in it back; when it runs out they drop.
- `clock_ride`: a `RideEntity`, the face of a clock that hovers over everything for 14 seconds. Jump climbs, whoever is in the way is rammed for 5.
- `rewind`: carries the player back along the way of their last 5 seconds in 18 ticks, and gives them the health they had there. Whoever they cross takes 6.
- `fast_forward`: for 8 seconds walking, blows, digging and the waits between moves run faster.
- `clock_face`: a clock on the ground, 5 blocks around its middle. Its hand goes around 4 times in 62 ticks and cuts for 3, then it strikes twelve for 10.
- `past_self`: the player from 2 seconds ago walks behind them for 20 seconds and strikes every blow a second time, for half of it.
- `time_stop`: costs 90 and waits 45 seconds. Within 22 blocks everything stands still for 6 seconds, 2.8 for players, but not its owner. `TickRateManagerMixin` leaves out the ticks of what is stopped.
- **Look:** gold and bright yellow with teal for the hands. Clock faces are pictures, never models.

## Body movement as built

- The movements are made in Blender: one JSON file with keys per clip in `art/player/clips`, turned into curves, elbows and knees by `tools/player_anim.py`. `art/player/BRIEF.md` lists every clip with its beats and the rules of the rig.
- Look at them: `blender --background --factory-startup --python tools\player_anim.py -- --sheets build\sheets [clip]`. It also prints feet that slide and hands that cannot reach.
- Into the game: the same command with `--export src\client\resources\assets\elementalmod\player_animations`. Never edit the exported files. `--blend art\player\bending.blend` saves a scene per clip to play in Blender; it is an output too.
- `BendingMotion` (server) says which movement starts, to everyone who sees the player. `BendingAnimations` (client) plays it, `BendingClip` loads it. No animation library is needed.
- Lasting stances (charging, octopus, tentacles, holding, surfing) and short movements are layers that blend into the game's own animation. Legs only join in when the player stands still or is carried by a move.
- `BendableLimb` and `ModelPartMixin` give every model part a joint. Sleeves and armor follow because `ModelPart.copyFrom` copies the bend.
- The same clips move both arms in first person, but only in bending mode.
- Good stills prove little. Look at them in the real game, tick by tick: the smoke test with `ELEMENTAL_SMOKE_FROM=2000` records every movement from behind, in front, walking, in first person and on the wave.
- First person draws with the same model as third person. Whatever bends a limb there has to straighten it again, or everybody sees the elbow stay bent after the move (the user: "sometimes shit is just stuck"). `HumanoidModelMixin` clears leftovers too.
- Never use `Quaternionf.getEulerAnglesZYX`: the JOML version of the game has a wrong sign in it. `BendingAnimations.setRotation` does it right.
- Keys sit on the beats of the move: the hands close at tick 10, when the prison does.

## Skill tree as built

- `K` opens it (`SkillTreeScreen`) in the style of the element in the slots, and the key that switches the element (`V`) switches it there too. By the user's wish **every element has a look of its own**: a `SkillTreeLook` decides where the skills are, what joins them, the world around them, the colors and the sound. `WaterSkillTree` is a koi pond by moonlight seen from above (the user found the bubbles under water before it too plain): lily pads on which a lotus opens when a skill is learned, currents between them, and more koi the further a branch is learned, `FireSkillTree` a bonfire at night whose three tongues of flame are the branches, with charcoal for what is not learned and a fire that burns higher with every skill, `WindSkillTree` a whirlwind at dusk above the clouds with a spiral arm for each branch, `EarthSkillTree` a cut through the ground that grows downward from the grass, with veins that lead to cut gems of amber, emerald and amethyst, `InkSkillTree` a hanging scroll with a landscape in ink, on which a pine, a bamboo and a plum tree are painted over a pale sketch and every skill is stamped with a red seal. It is the only light one, so names on it need `nameColor`. `ShadowSkillTree` is a black sun in a violet night with three arms of shadow, on which the skills are eyes that open when learned and follow the mouse, and `TimeSkillTree` the works of a giant clock: the outer branches run around its dial, the third is its long hand, and the skills are gears that turn. A new element needs a class and sprites like these, not a recolored copy. **Every element also has skills, a level and points of its own** (the user's wish), so a new element needs its own in `Skill`, with icons and texts. **All trees always have the same number of skills** (the user's wish): whoever adds one adds one to every tree. Now it is 16 each.
- Sub bendings have trees too, and `B` switches between the tree of an element and that of its sub bending. `BloodSkillTree` is a bare tree of veins in a dark lake before a red moon, with a heartbeat that runs through every learned branch and drops as skills. `LightningSkillTree` is a storm at night that grows from the clouds downward, with a bolt for each branch and globes of plasma as skills. `SoundSkillTree` is a giant golden lyre in the night sky above mountains like an equalizer: the branches are its strings, and it plays a melody in which every learned skill is one note. `LavaSkillTree` is a volcano at night by the sea, and the branches are three rivers of lava that run down from its top; `inRiver` has to fit `lava_river` in `tools/draw_bending_hud.py`.
- It makes bending more efficient and never locks a move; whether levels should unlock moves is still open.
- `Skill` lists them all, `Skill.of(element)` one tree: a root and three branches of five, with the same costs in every tree. Water: Flow (cheaper, at the end a faster Water Surf), Spring (more water, at the end healing in water), Rhythm (shorter waits, at the end longer Octopus arms), numbers in `BendingData`.
- Wind: Drift (Whirlball faster, soft landing, higher hop, a second hop in the air, Bowl Over knocks away without hurting), Stillness (Storm Eye reaches further and flings faster, Dead Air lasts longer and is larger, Storm Wall throws enemies back every 2 seconds), Breath (range, shorter waits, longer Balloon, Second Wind makes all wind moves ready after a kill, Crash Landing hurts who stands beside the landing). The numbers are in the entity of each move. What the client has to know is synched by the entity.
- Fire: Hearth (more heat, that stays longer, longer full heat, healing during it, more time for each defeated enemy), Strike (shorter waits, Flame Fists fly further, longer Dragon Breath, a kick that explodes), Blaze (faster and longer Fire Jets, a wider Wall of Flames, a Phoenix that grows faster, and Corona: whoever Fire Whip yanks over is caged in a ring of flames).
- Earth: Rock (heavier boulders, faster growing, splinters, a further roll, a second blow of the hand), Wall (longer and wider slabs, shorter waits, a longer grip, a second pair of jaws), Deep (faster and longer digging, less damage taken after a burst, a wider burst, healing while standing still).
- Ink: Brush (a larger and harder drawing for Paper Punch, shorter waits, more damage to whoever is stained, faster charging, the drawing slapped out twice), Beasts (a harder bite and a longer grip of the tiger, more cranes, both faster, more and harder mountains, Tiger Twins), Paper (a wider screen, a faster and longer slide, longer inkwells with a wider burst, a wider Blackout, Blank Page heals and washes off bad effects).
- Shadow: Claws (claws and spikes hit harder, longer spikes, faster charging, a harder giant with ten blows, Cross Cut), Hiding (a longer Fade, shorter waits, a further Shadow Step, a faster and longer dive, Ambush makes the next blow after hiding 50 % harder), Night (50 % more damage in the dark, five hands, a longer Stolen Shadow, a wider Nightfall, Shadow Feast heals for each defeated enemy).
- Time: Hands (a harder Second Hand, a much larger Clock Face, faster charging, a louder Past Self, Once More throws the hand twice), Standstill (a longer Pause, a wider Slow Zone, blows that waited hit 25 % harder, a longer Time Stop, Triple Pause), Haste (a faster and longer Clock Ride, shorter waits, a longer Rewind and Fast Forward, Last Second turns back time by itself instead of dying).
- Blood: Vein (cheaper, shorter waits, stronger at night, water and health for each defeated enemy), Grip (Puppet and Heartstop hold longer and reach further, harder blows, Burst Vessel lets a wrung puppet burst), Thirst (more healing, longer thorns, a longer Blood Moon, Iron Blood turns healing at full health into absorption).
- Lightning: Speed (Flash further and harder, shorter waits, a second Flash for free), Storm (more leaps, leaps that go further, faster charging, three more bolts for the storm, Overload passes a death on to everybody around), Circuit (a longer Redirect that gives back more, a longer and wider Ball Lightning, Living Battery makes the next Thunderbolt full after a Redirect).
- Sound: Voice (Snap further and harder, a faster and longer shout, more damage to whoever is ringing, Canon lets a snap leap on to two more), Tempo (the barrier breaks sooner, shorter waits, a wider boom, Encore bangs again at the end of the run), Melody (a longer Hum and Earworm, a blow at the end of the Hum, a fourth ring of the bell, Catchy lets the tune jump to the next enemy).
- Lava: Magma (a wider splash, faster charging, longer puddles, more drops, Chain Eruption lets a small bomb burst too), River (a faster Lava Surf, shorter waits, a longer and hotter river, Breaking Wave throws drops ahead when jumping off), Obsidian (a longer shell, a harder burst, a larger lake, a longer hold, Last Gasp ends a Volcano with one huge bomb).
- Saves from before this had one number of practice. It counts for every element, so nobody lost a level.
- Practice is the cost of the moves of an element used, before discounts and also when they were free. Each level gives one point, and the last level, 34, pays for the whole tree. `/bending points <element> <amount>` gives points to whoever may use cheats (`BendingCommand`). Upkeep gives no practice, or standing still would earn levels.
- Take water during a move with `BendingManager.pay` or `payUpkeep`, never by hand, so discounts apply. Use `data.costOf`, `cooldownOf` and `maxWater` instead of the raw numbers.

## The look of water

The user's reference is the BendersMC update video. All bent water is a crowd of flat, pixel-cut puffs that face the camera, each in its own shade of the biome's water color, with small square drops falling off. No smooth tubes and no solid models for water; the user rejected both.

- `WaterBlobs` draws the puffs. Give each puff a seed that stays the same while it lives, or it flickers.
- `WaterDrops` handles loose drips and splashes (`burst`).
- Solid things such as vines are Blockbench models. `VineGrabRenderer` strings model pieces along a curve.

The user wants the visuals to be amazing. Look at real in-game screenshots and fix what looks weak before calling anything done.

## Bending mode as built

- `R` toggles it (`BendingMode`), `V` switches the element and `B` its sub bending. Number keys cast that slot's move and select it, left click casts the selected move, the wheel selects.
- Right click is for defensive moves: with wind it raises and flings `storm_eye`, with water it raises and sends off `tidal_wall`, with fire it raises and bursts `fire_wall`, with earth it raises and kicks `bulwark`, with ink it unfolds and throws `paper_screen`, with shadow it is `fade`, with time it opens and ends `slow_zone`, with blood it is `transfusion`, with lightning `redirect`, with sound `hum`, with lava `obsidian`. With the tentacles out it throws.
- The element in the slots protects the player from its own danger while the mode is on (the user's wish): fire does not burn them, lava included, water does not drown them, with wind they do not suffocate in a wall, with earth no fall hurts them, with ink nothing blinds them, with shadow they see in the dark and nothing blinds or withers them, and with time nothing slows them down. With lava fire and lava do not burn them either, so `Attunement` knows the `Art` and not only the element. `AttunePayload` tells the server, `Attunement` knows it on both sides. Blows with bent elements still hurt, so `Heat.strike` asks the type of a target and not `fireImmune()`. A new element needs a protection of its own.
- The held item is hidden on your own screen, in first and third person. Other players still see it, because they are not told about the mode yet.
- `BendingHud` replaces the hotbar. Slots follow the registration order in `Abilities` until leveling decides what is unlocked.

## Recharging as built

- `BendingManager.isFree` decides whether a move takes anything from the meter. Every 5 ticks the server looks for open water around each player (`WaterSources`, 6 blocks sideways, in sight), and `BendingSyncPayload.nearWater` tells the client. There, ask `ElementalModClient.hasMeter` and `canAfford`.
- The orb in the HUD bursts when no meter counts and comes back with it. The stream then starts in a point.
- Water refills every half second, also while the meter is hidden: 1 on dry land, 3 with open water in reach (`WaterSources`), 5 in water or rain.
- `RechargeEffect` shows it while bending mode is on and the meter is not full, and for a moment after a free move: a stream from the open water, or small swarms out of the air, into a ball at the hand. Only the player themself sees it so far.
- A held move grows out of the same ball. Other players do not see it grow yet, only the shot that leaves.

## Rules
- The server decides casts, cost, cooldown and damage. The client sends the ability id and draws. `Ability.cast` returns false when nothing happened, which costs nothing.
- Held moves extend `ChargedAbility`. They grow as a ball in the hand, or in the world if `growsInHand` is false (`begin`, `whileHeld`, `release`; Tidal Wall and Whale). `BendingManager` keeps the charge, takes the water bit by bit and syncs it as it grows; the client only reports press and release.
- Common code is in `src/main`, client-only code in `src/client`. Never import client classes from `src/main`.
- The smoke test keeps client and server in step (`waitFor`), because it runs beside the user's own game and stutters. Without that, checks failed at random.
- The smoke test has no sound engine. With `ALSOFT_DRIVERS=null` set it loads one that plays into nothing, and then also checks the volume sounds really get.
- Gradle must run on Java 25 (Loom 1.20 needs it). The mod compiles for Java 21 through the toolchain.
