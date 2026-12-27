"""Draws the texture of the water vine, 32x32, for art/vine/vine.bbmodel. One pixel is one model unit.

Areas (x, y, width, height):
  stem    0, 0, 12x16, the four sides of a stem 3 wide, next to each other
  leaves  12, 0 | 17, 0 | 22, 0, each 5x8, tip at the top
  blade   27, 0, 3x10, for the end of the vine

Usage: python tools/draw_vine_texture.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "art/vine/vine.png"
RAMP = [(34, 62, 34), (50, 88, 42), (70, 116, 50), (96, 150, 58), (130, 180, 68), (168, 208, 92)]

LEAVES = ["""
..5..
.54..
.445.
5434.
.4344
.334.
.323.
..2..
""", """
..5..
..45.
544..
.4445
.434.
43344
.33..
..2..
""", """
.5...
.45..
.4445
543..
.4344
.434.
..33.
..2..
"""]

BLADE = """
.5.
.5.
54.
.45
.4.
543
.43
434
.33
.2.
"""


def main():
    image = np.zeros((32, 32, 4), dtype=np.uint8)

    def put(x, y, rows):
        for j, row in enumerate(rows):
            for i, tone in enumerate(row):
                if tone != ".":
                    image[y + j, x + i] = (*RAMP[int(tone)], 255)

    # Three fibers wind around the stem like a rope. The pattern repeats every 8 pixels.
    put(0, 0, ["".join("3210"[(x + y // 2) % 4] for x in range(12)) for y in range(16)])
    for i, leaf in enumerate(LEAVES):
        put(12 + 5 * i, 0, leaf.split())
    put(27, 0, BLADE.split())

    OUT.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(image, "RGBA").save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()