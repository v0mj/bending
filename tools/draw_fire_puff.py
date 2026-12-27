"""Draws the shapes that all fire in the world is made of: three ragged 8x8 flames, two tongues and a square, 48x8.

A puff has a bright body and a slightly darker rim on its lower right. The game draws every puff twice, a
cool one and a small hot one before it, and gives both the color of their heat. The shapes are nearly white.

Usage: python tools/draw_fire_puff.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/effect/fire_puff.png"
SIZE = 8

# "o" is the lit part, "#" the body, "-" the rim.
SHAPES = ["""
...o....
..ooo.o.
.oooo##.
oooo###.
.ooo####
oo####--
.####--.
..#--...
""", """
....oo..
.o.oooo.
.oooo##.
ooooo###
.ooo###-
.o####--
o.###--.
...--...
""", """
..o..o..
.oooo#..
oooooo#.
.oooo##-
ooo####.
.o####--
..###-.-
...#-...
""", """
...o....
...oo...
..ooo...
..oooo..
.oooo##.
.ooo###-
.o####--
..###-..
""", """
.....o..
...oo...
.o.ooo..
.oooo#..
.ooooo#.
oooo###-
.o####--
..##--..
"""]
COLORS = {"o": 255, "#": 238, "-": 206}


def main():
    image = np.zeros((SIZE, SIZE * (len(SHAPES) + 1), 4), dtype=np.uint8)
    for i, shape in enumerate(SHAPES):
        rows = shape.split()
        assert len(rows) == SIZE and all(len(row) == SIZE for row in rows), i
        for y, row in enumerate(rows):
            for x, kind in enumerate(row):
                if kind in COLORS:
                    tone = COLORS[kind]
                    image[y, i * SIZE + x] = (tone, tone, tone, 255)
    image[:, len(SHAPES) * SIZE:] = 255
    Image.fromarray(image, "RGBA").save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()
