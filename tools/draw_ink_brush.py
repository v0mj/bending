"""Draws what all ink in the world is made of, 64x64. The game gives it its colors.

Rows of 16 pixels: a wet stroke and a dry one, which both repeat along their length, then a splat, a dot, a leaf and a square,
and at the bottom a thin wash.

Usage: python tools/draw_ink_brush.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/effect/ink_brush.png"
W = 64
ROW = 16


def smooth(rng, count, step):
    """Noise from 0 to 1 that repeats after count pixels."""
    keys = rng.random(count // step)
    at = np.arange(count) / step
    low = np.floor(at).astype(int)
    share = at - low
    share = share * share * (3 - 2 * share)
    return keys[low % len(keys)] * (1 - share) + keys[(low + 1) % len(keys)] * share


def wet(rng):
    row = np.zeros((ROW, W))
    top = np.round(0.4 + 1.8 * smooth(rng, W, 4) + 0.8 * (rng.random(W) > 0.8)).astype(int)
    low = np.round(0.4 + 1.8 * smooth(rng, W, 8) + 0.8 * (rng.random(W) > 0.8)).astype(int)
    for x in range(W):
        row[top[x]:ROW - low[x], x] = 1
    # A few hairs of the brush leave a gap close to the edge.
    for y, start, length in ((3, 6, 13), (12, 30, 17), (2, 44, 9), (13, 4, 8)):
        row[y, (start + np.arange(length)) % W] = 0
    return row


def dry(rng):
    row = np.zeros((ROW, W))
    for y in range(ROW):
        edge = min(y, ROW - 1 - y)
        hair = smooth(rng, W, 16) * 0.75 + smooth(rng, W, 4) * 0.25
        row[y] = hair > (0.62 if edge < 2 else 0.47 if edge < 4 else 0.34)
    return row


def shapes(rng):
    y, x = np.mgrid[0:ROW, 0:ROW] - 7.5
    far = np.hypot(x, y)
    angle = np.arctan2(y, x)
    splat = far < 4.6 + 1.5 * np.sin(5 * angle + 0.6) + 1.2 * np.sin(8 * angle + 2.0)
    for px, py in ((1, 3), (14, 2), (13, 14), (2, 13), (8, 0)):
        splat[py, px] = True
    dot = far < 6.6 + 0.5 * np.sin(3 * angle)
    leaf = np.abs(y) < 6.4 * np.sqrt(np.clip(1 - (x / 8.2) ** 2, 0, 1)) * np.clip((9 - x) / 13, 0, 1)
    return np.hstack([splat, dot, leaf, np.ones((ROW, ROW))]).astype(float)


def wash(rng):
    row = np.zeros((ROW, W))
    for y in range(ROW):
        row[y] = 0.55 + 0.45 * smooth(rng, W, 8)
    return np.round(row * 5) / 5


def main():
    rng = np.random.default_rng(11)
    alpha = np.vstack([wet(rng), dry(rng), shapes(rng), wash(rng)])
    image = np.full((ROW * 4, W, 4), 255, dtype=np.uint8)
    image[..., 3] = np.round(alpha * 255)
    Image.fromarray(image, "RGBA").save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()
