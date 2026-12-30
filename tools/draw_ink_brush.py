"""Draws what all ink in the world is made of, 1024x1024. The game gives it its colors and smooths it.

From the top, in rows of 128 pixels: a solid line and a dry one, which both repeat along their length; a splat, a dot, a leaf
and a sheet of paper, 256 each; three strokes of a brush from their wet start to their dry end; and a thin wash.
InkBrush knows the same rows.

Usage: python tools/draw_ink_brush.py [--preview build/ink_brush.png]
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/effect/ink_brush.png"
W = 1024
ROW = 128
PAD = 6


def step(low, high, value):
    share = np.clip((value - low) / (high - low), 0, 1)
    return share * share * (3 - 2 * share)


def noise(rng, shape, wide, high):
    """Soft noise from 0 to 1, evenly spread, which repeats at its edges. The sizes say how large its spots are."""
    fy = np.fft.fftfreq(shape[0])[:, None] * high
    fx = np.fft.fftfreq(shape[1])[None, :] * wide
    soft = np.real(np.fft.ifft2(np.fft.fft2(rng.standard_normal(shape)) * np.exp(-2.0 * np.pi ** 2 * (fx ** 2 + fy ** 2) * 0.25)))
    order = np.argsort(np.argsort(soft, axis=None)).reshape(shape)
    return order / (soft.size - 1)


def across():
    """From -1 to 1 over a row, inside of its empty edge."""
    return (np.arange(ROW) - (ROW - 1) / 2)[:, None] / (ROW / 2 - PAD)


def solid(rng):
    edge = 0.975 - 0.05 * noise(rng, (1, W), 26, 1)
    low = 0.975 - 0.05 * noise(rng, (1, W), 34, 1)
    v = across()
    return step(0, 0.03, edge - v) * step(0, 0.03, low + v)


def hairs(rng):
    """Where a hair of the brush carries ink: long streaks."""
    return 0.62 * noise(rng, (ROW, W), 260, 2.6) + 0.38 * noise(rng, (ROW, W), 70, 1.6)


def dry(rng):
    v = np.abs(across())
    return step(0.0, 0.09, hairs(rng) - 0.36 - 0.34 * v ** 3) * step(0, 0.05, 0.98 - v)


def stroke(rng, wet, split):
    """From a wet, round start to an end where the hairs part and run dry."""
    t = np.linspace(0, 1, W)[None, :]
    v = across()
    # The first tenth is the round start, and the second half the end. In between it can be as long as it likes.
    start = np.sqrt(np.clip(1 - (1 - np.clip(t / 0.085, 0, 1)) ** 2, 0, 1))
    top = start * (0.95 - 0.07 * noise(rng, (1, W), 60, 1) - 0.03 * noise(rng, (1, W), 9, 1))
    low = start * (0.95 - 0.07 * noise(rng, (1, W), 80, 1) - 0.03 * noise(rng, (1, W), 7, 1))
    body = step(0, 0.035, top - v) * step(0, 0.035, low + v)
    run = step(0.45, 1.0, t)
    streaks = hairs(rng)
    thirst = wet + (0.80 - wet) * run ** 1.15 + 0.14 * np.abs(v) ** 2 * run
    ink = step(-0.03, 0.05, streaks - thirst)
    # Each bundle of hairs leaves the paper somewhere else.
    ends = 0.80 + 0.19 * noise(rng, (ROW, 1), 1, split) - 0.10 * np.abs(v) ** 2.5
    return body * ink * step(0, 0.025, ends - t)


def cell():
    y, x = (np.mgrid[0:256, 0:256] - 127.5) / 124.0
    return x, y, np.hypot(x, y), np.arctan2(y, x)


def splat(rng):
    x, y, far, angle = cell()
    ring = noise(rng, (1, 720), 26, 1)[0]
    thin = noise(rng, (1, 720), 9, 1)[0]
    at = ((angle + np.pi) / (2 * np.pi) * 719).astype(int)
    # A round middle, and tongues that shot out of it.
    reach = 0.42 + 0.12 * ring[at] + 0.42 * np.clip(thin[at] - 0.62, 0, 1) ** 1.2 * 1.6
    out = step(0, 0.02, reach - far)
    for _ in range(46):
        turn = rng.random() * 2 * np.pi
        away = 0.55 + 0.4 * rng.random()
        size = 0.012 + 0.045 * rng.random() ** 2.4
        # Drops are longer in the direction in which they flew.
        dx, dy = x - away * np.cos(turn), y - away * np.sin(turn)
        along = dx * np.cos(turn) + dy * np.sin(turn)
        beside = -dx * np.sin(turn) + dy * np.cos(turn)
        out = np.maximum(out, step(0, 0.014, size - np.hypot(along / (1.2 + 1.6 * rng.random()), beside)))
    return out


def shapes(rng):
    x, y, far, angle = cell()
    dot = step(0, 0.025, 0.97 - far - 0.02 * np.sin(3 * angle))
    half = 0.92 * np.sin(np.pi * np.clip((x + 1) / 2, 0, 1) ** 0.55) ** 0.9
    leaf = step(0, 0.03, half - np.abs(y))
    return np.hstack([splat(rng), dot, leaf, np.ones((256, 256))])


def paper(rng):
    """How bright the sheet is: soft clouds and a few long fibers."""
    tone = 0.955 + 0.045 * noise(rng, (256, 256), 60, 60) - 0.035 * noise(rng, (256, 256), 3, 3)
    yy, xx = np.mgrid[0:256, 0:256]
    for _ in range(90):
        turn = rng.random() * np.pi
        px, py = rng.random(2) * 256
        length = 8 + 26 * rng.random()
        dx, dy = xx - px, yy - py
        along = dx * np.cos(turn) + dy * np.sin(turn)
        beside = -dx * np.sin(turn) + dy * np.cos(turn) + 0.02 * along ** 2 * (rng.random() - 0.5)
        tone -= (0.05 if rng.random() < 0.6 else -0.04) * np.exp(-beside ** 2 / 0.7) * (np.abs(along) < length / 2)
    return np.clip(tone, 0, 1)


def wash(rng):
    return 0.6 + 0.4 * noise(rng, (ROW, W), 120, 60)


def main():
    rng = np.random.default_rng(11)
    alpha = np.vstack([solid(rng), dry(rng), shapes(rng), stroke(rng, 0.06, 5), stroke(rng, 0.13, 3), stroke(rng, 0.03, 8), wash(rng)])
    image = np.full((W, W, 4), 255, dtype=np.uint8)
    image[..., 3] = np.round(alpha * 255)
    image[256:512, 768:1024, :3] = np.round(paper(rng) * 255)[..., None]
    Image.fromarray(image, "RGBA").save(OUT, optimize=True)
    print(f"saved {OUT}")
    if "--preview" in sys.argv:
        sheet = np.array([245, 237, 219]) * (1 - alpha[..., None]) + np.array([22, 21, 29]) * alpha[..., None]
        sheet[256:512, 768:1024] = paper(rng)[..., None] * np.array([245, 237, 219])
        Image.fromarray(sheet.astype(np.uint8)).save(sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
