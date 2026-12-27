"""Draws the puffs that all wind in the world is made of: three 8x8 shapes in a row and a square, 32x8.

A puff has a bright round body and, below it to the right, a fainter edge that shows through. Laid over
each other they make a soft cloud, and on its own each still reads as a small ball of air. The shapes
are nearly white. The game gives every puff its own pale color.

Usage: python tools/draw_wind_puff.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/effect/wind_puff.png"
SIZE = 8

# "#" is the body, "o" its lighter top, "-" the edge.
SHAPES = ["""
..ooo...
.ooooo..
oooo###.
oo#####-
o######-
.#####--
..###---
...---..
""", """
...oo...
.ooooo..
.oooo##.
ooo####-
o######-
#####---
.###---.
..---...
""", """
..oo....
ooooo...
ooooo##.
.oo####-
.o#####-
.#####--
...##--.
...---..
"""]
COLORS = {"o": (255, 255), "#": (240, 240), "-": (218, 120)}


def main():
    image = np.zeros((SIZE, SIZE * (len(SHAPES) + 1), 4), dtype=np.uint8)
    for i, shape in enumerate(SHAPES):
        for y, row in enumerate(shape.split()):
            for x, kind in enumerate(row):
                if kind in COLORS:
                    tone, alpha = COLORS[kind]
                    image[y, i * SIZE + x] = (tone, tone, tone, alpha)
    # A plain square for the bits of ground that wind picks up.
    image[:, len(SHAPES) * SIZE:] = 255
    Image.fromarray(image, "RGBA").save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()