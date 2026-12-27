"""Draws the dashes that all wind in the world is made of: three pixel-cut strokes and a square, 16x16.

The strokes are 16x4 and gray. The game stretches them along the lines of flow and gives every dash its
own shade of the sky. The square in the last row is for the bits that wind picks up.

Usage: python tools/draw_wind_dash.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/effect/wind_dash.png"

ROWS = """
....########....
.##############.
################
..############..
..###########...
################
.#############..
....#######.....
...#########.##.
.############.##
##############..
...##########...
####............
####............
####............
####............
"""


def main():
    mask = np.array([[c == "#" for c in row] for row in ROWS.split()])
    image = np.zeros((16, 16, 4), dtype=np.uint8)
    # Lighter at one edge, so that strokes lying on each other stay apart.
    tone = np.tile(np.array([255, 250, 240, 222]), 4)
    image[..., :3] = tone[:, None, None]
    image[12:, :, :3] = 255
    image[..., 3] = np.where(mask, 255, 0)
    Image.fromarray(image, "RGBA").save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()
