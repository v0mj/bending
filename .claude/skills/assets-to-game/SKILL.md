---
name: assets-to-game
description: Make or change models, textures, model animations and sounds for the Elemental mod and get them into the game. Use for any Blockbench, GeckoLib, texture or sound work in this project, and when a model shows up missing, wrong or untextured in game.
---

# Assets to game

Load `blockbench-mcp:blockbench-use` first for Blockbench work.

## Where things live

| What | Path |
|---|---|
| Editable source | `art/<name>/<name>.bbmodel` with its texture embedded |
| Texture scripts | `tools/draw_<name>_texture.py` |
| Exported, never edit by hand | `src/main/resources/assets/elementalmod/{geo,animations,textures}/entity/` |
| Sounds | `src/main/resources/assets/elementalmod/sounds/` and `sounds.json` |

## Model rules

- Format `geckolib_model`, saved by Blockbench 5. Cubes only, one texture, every cube inside a group, unique group names.
- The front faces north (-Z). A trail goes toward +Z.
- Animation names: `animation.<name>.<clip>`. Keys are `linear` or `catmullrom`; the exporter rejects `step` and `bezier`.
- A looping spin must turn a full 360 degrees, or the texture pops at the loop.
- Water is not a model. It is drawn with `WaterBlobs`; its texture comes from `tools/draw_water_blob.py`.
- To repeat model pieces along a curve, put each piece in its own top-level group with the pivot at its bottom center. `art/vine` and `VineGrabRenderer` are the example.
- `art/archive` holds unused models. The exporter skips it.

## HUD art

- `tools/draw_bending_hud.py` draws every HUD sprite into `textures/gui/sprites/`. Change the script, not the PNGs. `--preview build/hud_preview.png` shows the result on bright and dark backgrounds.
- One texture pixel is one GUI pixel. Animated sprites are vertical strips with an `.mcmeta` file and must loop without a seam.
- `GuiGraphics.fill` and `drawString` switch blending off when they finish, and the next sprite's soft pixels turn solid. Call `RenderSystem.enableBlend()` after them, as `BendingHud.fill` does.
- `tools/hud_sheet.py run/smoke/screenshots build/hud_sheet.png` puts the HUD from every test screenshot on one sheet.

## Which tool

- **Blockbench headless** (`blockbench-headless`): default for building and editing files.
- **Blockbench desktop**: when the user wants to watch or adjust by hand. Never have the same file open in both while writing.
- **Blender**: shapes that are hard to build from cubes, and rendered textures. Check the open scene first. If it holds other work, do not touch it; run a separate `blender --background` instead.

## Steps

1. Build or edit the `.bbmodel`, then run `bbmodel_validate` and `bbmodel_validate_animations`. Expected and harmless: overlap between nested water layers, a missing `geckolib_modid`, and "sinks below ground" on flying things.
2. Look at `bbmodel_contact_sheet`, for animations at several times including the loop seam.
3. Export with
   `& "$env:LOCALAPPDATA\Programs\BlockbenchTools\python\Scripts\python.exe" tools\export_assets.py`
   Add names to export only those.
4. Run `.\gradlew.bat runSmoke` and look at the screenshots. If the user's game is open, use `tools\test_in_copy.ps1 -Copy <folder outside the project>` instead. A Blockbench render does not prove it works in game.

For finished art, not test assets, also have `blockbench-visual-reviewer` review the model before delivery.
