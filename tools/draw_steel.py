"""Draws what all metal in the world is made of: five squares of 16x16 in a row, 80x16.

From left to right: a plate with rivets, a band with bright edges, a twisted cable, plain white for sparks, and a plate
without rivets. They are gray. The game gives them the colors of what they mirror.

Usage: python tools/draw_steel.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/effect/steel.png"
SIZE = 16


def brushed(rng, rows):
    """Fine scratches along one side, in steps of a few grays like the game's own textures."""
    gray = np.full((SIZE, SIZE), 214.0)
    for line in range(SIZE):
        gray[line] += rng.choice([-16, -8, 0, 0, 8, 14])
        start = rng.integers(0, SIZE)
        gray[line, start:start + rng.integers(3, 8)] += rng.choice([-14, 12])
    return gray if rows else gray.T


def plate(rng, rivets):
    gray = brushed(rng, True)
    gray[0, :] = gray[:, 0] = 255
    gray[1, 1:-1] = np.maximum(gray[1, 1:-1], 232)
    gray[-1, :] = gray[:, -1] = 128
    gray[-2, 1:-1] = np.minimum(gray[-2, 1:-1], 176)
    if rivets:
        for y in (3, 11):
            for x in (3, 11):
                gray[y:y + 2, x:x + 2] = [[255, 226], [226, 150]]
                gray[y + 2, x:x + 3] = 140
                gray[y:y + 3, x + 2] = 140
    return gray


def band(rng):
    gray = brushed(rng, True)
    gray[0:2, :] = 255
    gray[2, :] = 150
    gray[-2:, :] = 255
    gray[-3, :] = 150
    gray[7:9, :] -= 34
    return gray


def cable():
    gray = np.zeros((SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            strand = (x + y // 2) % 8
            gray[y, x] = [120, 170, 220, 255, 235, 200, 160, 90][strand]
    gray[0:2, :] *= 0.72
    gray[-2:, :] *= 0.62
    return gray


def main():
    rng = np.random.default_rng(7)
    cells = [plate(rng, True), band(rng), cable(), np.full((SIZE, SIZE), 255.0), plate(rng, False)]
    gray = np.clip(np.concatenate(cells, axis=1), 0, 255).astype(np.uint8)
    image = np.dstack([gray, gray, gray, np.full_like(gray, 255)])
    Image.fromarray(image, "RGBA").save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()
