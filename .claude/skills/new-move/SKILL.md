---
name: new-move
description: Add or change a bending move in the Elemental mod - server logic, water cost, cooldown, entity, player animation, particles, sound, HUD and the in-game check. Use for any request to make a new water ability or change how one works.
---

# New bending move

Read the design decisions in `CLAUDE.md` first. The look is flowing martial arts: the body leads and the water follows.

## 1. Fix the beats

Write down, in ticks (20 per second), before any code:

- **Startup:** the body gathers the water. What does the opponent see?
- **Contact:** the first tick that can hit.
- **Recovery:** when the player can act again.

Animation, particles, sound and damage all use these numbers. Then set water cost, cooldown, range, damage to mobs and damage to players.

## 2. Server logic

1. Subclass `Ability` in `src/main/java/com/elementalmod/ability/water/`. Pass id, water cost and cooldown ticks to the constructor.
2. Register it in `Abilities`.
3. `cast(ServerPlayer)` runs on the server only. `BendingManager.tryCast` has already checked water, cooldown and that the player is alive, and it spends the water afterwards if `cast` returns true. Return false when there is no valid target, and tell the player why in the action bar.
   For a move that grows while its key is held, subclass `ChargedAbility` and write `release(player, charge)` instead. `WaterShotAbility` is the example. The keys, the water and the ball in the hand then work by themselves. If the thing already shows in the world while it grows, return false from `growsInHand`, make it in `begin` and grow it in `whileHeld`, like `TidalWallAbility`.
4. Things that fly or last become entities: class in `entity/`, registered in `ModEntities`, renderer registered in `ElementalModClient`. Use `noSave()` for short-lived ones.
5. To move a target, set its velocity every tick on the server, and set `hurtMarked` for players. `VineGrabEntity` is the example.
6. Never trust the client for hits, aim targets or damage.

## 3. Look and sound

- Water is always drawn with `WaterBlobs` and `WaterDrops`; see "The look of water" in `CLAUDE.md`. `WaterShotRenderer` is the small example, `RechargeEffect` the large one.
- Models, textures and model animations: use the `assets-to-game` skill.
- Sounds: register in `ModSounds`, list in `assets/elementalmod/sounds.json`, add a subtitle to `lang/en_us.json`. Files are mono `.ogg` so they fade with distance.
- HUD: registering the move gives it a slot. It also needs a name, `ability.elementalmod.<name>` in `lang/en_us.json`, and a 16x16 icon at `textures/gui/sprites/ability/<name>.png`. Add the icon as a pixel map in `tools/draw_bending_hud.py`, bright, inside a 14 pixel circle.
- Particles: send hit effects from the server with `sendParticles`; spawn trails on the client in the entity's `tick()`.
- Player body animation: made in Blender, never as angles in Java. Add the clip and its beats to `art/player/BRIEF.md` and write `art/player/clips/<name>.json`. Render its sheet with `tools/player_anim.py`, look at it, fix it, then export it (commands in `CLAUDE.md`). Add a value to `BendingMotion` and its line in `BendingAnimations.play`, and call `BendingMotion.X.play(player)` in `cast`. Add it to `showMotions` in the smoke test and look at the row of players.

## 4. Check it

1. `.\gradlew.bat build`
2. Extend `src/smoke/java/com/elementalmod/smoke/SmokeTest.java` to cast the move and check damage, water and cooldown.
3. `.\gradlew.bat runSmoke`, then look at every image in `run/smoke/screenshots`. The log must say `SMOKE PASS`.

Passing checks does not mean the move feels good. Say what was seen in screenshots, and ask the user to judge feel in `.\gradlew.bat runClient`.

The test game has no window and no sound, because the user may be playing. Run it in the background.

To look at one scene of the smoke test again without playing all of it, set `ELEMENTAL_SMOKE_FROM` to the tick at which that scene starts (796 for Water Surf), and `ELEMENTAL_SMOKE_TO` to the tick after it. It works for the scenes on the lake.
