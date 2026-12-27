"""Draws the puffs that all water in the world is made of: four 6x6 shapes in a row, 24x6.

The shapes are gray. The game gives every puff its own shade of the biome's water color. The last
shape is a plain square, for loose drops.

Usage: python tools/draw_water_blob.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/effect/water_blob.png"

SHAPES = ["""
.####.
######
######
######
######
.####.
""", """
..###.
.#####
######
######
#####.
.###..
""", """
..##..
.####.
######
######
######
.####.
""", """
######
######
######
######
######
######
"""]
SIZE = 6

def main():
    image = np.zeros((SIZE, SIZE * len(SHAPES), 4), dtype=np.uint8)
    for i, shape in enumerate(SHAPES):
        mask = np.array([[c == "#" for c in row] for row in shape.split()])
        # Slightly lighter at the top and darker at the bottom, so overlapping puffs stay apart.
        tone = np.repeat(np.array([255, 248, 242, 238, 230, 218])[:, None], SIZE, axis=1)
        cell = image[:, i * SIZE:(i + 1) * SIZE]
        cell[..., :3] = tone[..., None]
        cell[..., 3] = np.where(mask, 255, 0)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(image, "RGBA").save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()
