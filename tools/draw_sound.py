"""Draws what all sound in the world is made of: a square, three notes and a star, 8x8 each in a row, 40x8.

The shapes are white. The game gives them their colors.

Usage: python tools/draw_sound.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/effect/sound.png"
SIZE = 8

SHAPES = ["""
########
########
########
########
########
########
########
########
""", """
....#...
....##..
....###.
....#.#.
....#...
.####...
.####...
..##....
""", """
..#####.
..#####.
..#...#.
..#...#.
..#...#.
###.###.
###.###.
........
""", """
....#...
....#...
....#...
....#...
....#...
.####...
.####...
..##....
""", """
...##...
...##...
...##...
########
########
...##...
...##...
...##...
"""]


def main():
    image = np.zeros((SIZE, SIZE * len(SHAPES), 4), dtype=np.uint8)
    for i, shape in enumerate(SHAPES):
        for y, row in enumerate(shape.split()):
            for x, kind in enumerate(row):
                if kind == "#":
                    image[y, i * SIZE + x] = 255
    Image.fromarray(image, "RGBA").save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()
