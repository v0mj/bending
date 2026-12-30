"""Draws the two large, smooth pictures that shadow and time are made of. PictureBrush cuts them up.

Both have the same plan: three rows of four shapes, and below them four bands that are laid along ways.
Shadow is white and gets its color in the game. Time has its own gold.

Usage: python tools/draw_shadow_time.py [--sheet build/shadow_time.png]
"""
import argparse
import math
import pathlib

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/elementalmod/textures/effect"


def grid(size):
    axis = (np.arange(size) + 0.5) / size * 2.0 - 1.0
    x, y = np.meshgrid(axis, axis)
    return x, y, np.hypot(x, y), np.arctan2(y, x)


def smooth(low, high, value):
    share = np.clip((value - low) / (high - low), 0.0, 1.0)
    return share * share * (3.0 - 2.0 * share)


def noise(width, height, cells, seed, wrap=False):
    """Soft noise from 0 to 1 in several sizes. It can repeat from left to right."""
    random = np.random.default_rng(seed)
    total = np.zeros((height, width))
    weight = 0.0
    for octave in range(5):
        across = cells * 2 ** octave
        down = max(2, round(across * height / width))
        small = random.random((down + 3, across + 3))
        if wrap:
            small[:, across:] = small[:, :3]
        xs = np.arange(width) / width * across
        ys = np.arange(height) / height * down
        xi, yi = xs.astype(int), ys.astype(int)
        xf, yf = xs - xi, ys - yi
        xf, yf = xf * xf * (3 - 2 * xf), (yf * yf * (3 - 2 * yf))[:, None]
        top = small[yi][:, xi] * (1 - xf) + small[yi][:, xi + 1] * xf
        low = small[yi + 1][:, xi] * (1 - xf) + small[yi + 1][:, xi + 1] * xf
        total += (top * (1 - yf) + low * yf) * 0.55 ** octave
        weight += 0.55 ** octave
    return total / weight


def white(alpha):
    alpha = np.clip(alpha, 0.0, 1.0)
    picture = np.full((*alpha.shape, 4), 255, np.uint8)
    picture[..., 3] = np.round(alpha * 255)
    return Image.fromarray(picture)


def mask(size, draw, blur=0.0, times=4):
    image = Image.new("L", (size * times, size * times), 0)
    draw(ImageDraw.Draw(image), size * times)
    if blur:
        image = image.filter(ImageFilter.GaussianBlur(blur * times))
    return np.asarray(image.resize((size, size), Image.LANCZOS)) / 255.0


# ---------------------------------------------------------------- shadow

def wisp(size, seed):
    """A tuft of smoke with torn edges."""
    x, y, far, _ = grid(size)
    warp = noise(size, size, 3, seed) - 0.5
    other = noise(size, size, 3, seed + 50) - 0.5
    bent = np.hypot(x + 1.1 * warp, y + 1.1 * other)
    body = smooth(0.78, 0.12, bent + 0.5 * (noise(size, size, 6, seed + 9) - 0.5))
    return body * smooth(0.98, 0.72, far) * (0.72 + 0.28 * noise(size, size, 9, seed + 3))


def pool(size, seed):
    """A puddle of shadow from above: solid, with tongues that reach out."""
    x, y, far, angle = grid(size)
    edge = 0.62 + 0.0 * far
    for wave, high, turn in ((5, 0.09, 0.4), (9, 0.07, 2.0), (14, 0.05, 4.1), (23, 0.03, 1.2)):
        edge = edge + high * np.sin(wave * angle + turn + 2.2 * far)
    return smooth(edge + 0.09, edge - 0.05, far) * smooth(0.99, 0.9, far)


def hand(size):
    """A hand with long, crooked fingers that reaches up."""
    def draw(pen, s):
        def limb(places, first, last):
            for i in range(len(places) - 1):
                (ax, ay), (bx, by) = places[i], places[i + 1]
                for step in range(41):
                    t = step / 40
                    at = (i + t) / (len(places) - 1)
                    r = (first + (last - first) * at) * s
                    px, py = (ax + (bx - ax) * t) * s, (ay + (by - ay) * t) * s
                    pen.ellipse((px - r, py - r, px + r, py + r), fill=255)
        limb([(0.5, 1.02), (0.5, 0.82), (0.5, 0.66)], 0.075, 0.1)
        pen.polygon([(x * s, y * s) for x, y in ((0.37, 0.72), (0.36, 0.52), (0.44, 0.47), (0.58, 0.47), (0.65, 0.53), (0.63, 0.72), (0.5, 0.8))], fill=255)
        limb([(0.40, 0.55), (0.33, 0.36), (0.32, 0.22), (0.37, 0.10)], 0.046, 0.007)
        limb([(0.47, 0.50), (0.45, 0.28), (0.45, 0.14), (0.50, 0.02)], 0.048, 0.007)
        limb([(0.55, 0.50), (0.57, 0.29), (0.59, 0.16), (0.65, 0.06)], 0.046, 0.007)
        limb([(0.62, 0.55), (0.68, 0.38), (0.72, 0.27), (0.79, 0.20)], 0.042, 0.007)
        limb([(0.39, 0.70), (0.26, 0.58), (0.19, 0.48), (0.17, 0.36)], 0.046, 0.007)
    return mask(size, draw, 0.8) * smooth(0.0, 0.16, 1.0 - np.linspace(0, 1, size))[:, None]


def eye(size):
    """A slanted eye, white, with a slit."""
    x, y, _, _ = grid(size)
    lid = 0.42 * (1.0 - (x / 0.86) ** 2)
    slant = y + 0.24 * x
    inside = smooth(0.0, 0.05, lid - np.abs(slant + 0.05)) * (np.abs(x) < 0.86)
    slit = smooth(0.07, 0.12, np.hypot((x - 0.02) * 1.0, slant * 0.22))
    glow = 0.35 * np.exp(-((x / 0.62) ** 2 + (slant / 0.4) ** 2) * 1.6)
    return np.maximum(inside * (0.12 + 0.88 * slit), glow * smooth(0.98, 0.7, np.hypot(x, y)))


def spike(size):
    """A tall thorn that comes out of smoke."""
    x, y, _, _ = grid(size)
    up = (1.0 - y) / 2.0
    wide = 0.5 * (1.0 - up) ** 0.8 * (1.0 + 0.18 * np.sin(up * 17)) + 0.0
    body = smooth(wide + 0.02, wide - 0.03, np.abs(x - 0.09 * np.sin(up * 4.0)))
    return body * smooth(0.0, 0.14, up)


def ring(size, at, thick):
    far = grid(size)[2]
    return np.exp(-((far - at) / thick) ** 2) * smooth(1.0, 0.94, far)


def corona(size, seed):
    """Tongues of light around a dark disc."""
    x, y, far, angle = grid(size)
    rays = 0.0 * far
    random = np.random.default_rng(seed)
    for _ in range(18):
        rays += random.random() * np.cos(random.integers(3, 34) * angle + random.random() * 6.3)
    rays = (rays - rays.min()) / (rays.max() - rays.min())
    reach = 0.1 + 0.38 * rays ** 2
    return np.where(far < 0.5, smooth(0.44, 0.5, far), np.exp(-((far - 0.5) / reach) * 1.9)) * smooth(1.0, 0.86, far)


def star(size):
    x, y, far, _ = grid(size)
    beams = np.exp(-(np.abs(x) * 26 + np.abs(y) * 3.6)) + np.exp(-(np.abs(y) * 26 + np.abs(x) * 3.6))
    return np.clip(beams * 1.3 + np.exp(-(far * 7) ** 2), 0, 1) * smooth(1.0, 0.8, far)


def claw(width, height):
    """One slash from its thin start to its sharp end, with hairs of smoke behind the blade."""
    u = np.linspace(0, 1, width)[None, :]
    v = np.linspace(0, 1, height)[:, None]
    thick = np.sin(np.pi * u ** 0.8) ** 0.75
    top = 0.94 - 0.84 * thick
    blade = smooth(-0.01, 0.05, v - top) * smooth(1.0, 0.93, v + 0.0 * u)
    hairs = noise(width, height * 4, 5, 77)[::4]
    lines = np.repeat(noise(height * 2, 1, 14, 5)[0, ::2][:, None], width, axis=1)
    torn = smooth(0.02, 0.5, (v - top) / np.maximum(0.05, 0.95 - top) + 0.55 * (hairs - 0.5) + 0.5 * (lines - 0.5))
    return blade * np.clip(0.25 + 1.1 * torn, 0, 1) * smooth(0, 0.03, u) * smooth(0, 0.02, 1 - u)


def smoke_band(width, height, seed):
    v = np.linspace(-1, 1, height)[:, None]
    body = noise(width, height, 8, seed, wrap=True)
    return smooth(1.0, 0.25, np.abs(v) + 0.9 * (body - 0.45)) * (0.6 + 0.4 * noise(width, height, 16, seed + 1, wrap=True))


def line_band(width, height, power):
    v = np.linspace(-1, 1, height)[:, None]
    return np.repeat(np.clip(1 - np.abs(v), 0, 1) ** power, width, axis=1)


def shadow():
    cell = 256
    far = grid(cell)[2]
    blob = smooth(1.0, 0.0, far) ** 1.2
    shapes = [blob, wisp(cell, 3), wisp(cell, 21), pool(cell, 5),
              hand(cell), eye(cell), spike(cell), corona(cell, 8),
              wisp(cell, 47), np.exp(-(far * 2.4) ** 2) * smooth(1, 0.8, far), star(cell), np.ones((cell, cell))]
    bands = [claw(1024, 64), smoke_band(1024, 64, 4), line_band(1024, 64, 1.6), np.ones((64, 1024))]
    return sheet(1024, [white(one) for one in shapes], [white(one) for one in bands])


# ------------------------------------------------------------------ time

GOLD = ((92, 52, 18), (176, 112, 34), (240, 182, 66), (255, 226, 138), (255, 250, 222))


def golden(alpha, seed=1, light=None):
    """Turns a mask into gold: a dark edge, a light from the upper left, and a soft shine."""
    alpha = np.clip(alpha, 0, 1)
    size = alpha.shape[0]
    soft = np.asarray(Image.fromarray(np.uint8(alpha * 255)).filter(ImageFilter.GaussianBlur(size / 130))) / 255.0
    slope = np.roll(soft, (-2, -2), (0, 1)) - np.roll(soft, (2, 2), (0, 1))
    height, width = alpha.shape
    across = np.linspace(0, 1, width)[None, :] + np.linspace(0, 1, height)[:, None]
    tone = 0.56 + 0.13 * np.sin(across * 7.0 + seed) + 0.95 * slope
    tone = np.clip(tone, 0, 1) * smooth(0.25, 0.9, soft) + 0.16 * (1 - smooth(0.25, 0.9, soft))
    if light is not None:
        tone = np.clip(tone + light, 0, 1)
    place = np.clip(tone, 0, 0.9999) * (len(GOLD) - 1)
    first = place.astype(int)
    ramp = np.array(GOLD, float)
    color = ramp[first] + (ramp[first + 1] - ramp[first]) * (place - first)[..., None]
    return Image.fromarray(np.dstack([np.uint8(color), np.uint8(np.round(alpha * 255))]), "RGBA")


def turned(points, angle, s):
    c, n = math.cos(angle), math.sin(angle)
    return [((0.5 + x * c - y * n) * s, (0.5 + x * n + y * c) * s) for x, y in points]


def circle(pen, s, r, fill, width=None):
    box = ((0.5 - r) * s, (0.5 - r) * s, (0.5 + r) * s, (0.5 + r) * s)
    if width is None:
        pen.ellipse(box, fill=fill)
    else:
        pen.ellipse(box, outline=fill, width=max(1, round(width * s)))


ROMAN = ("XII", "I", "II", "III", "IIII", "V", "VI", "VII", "VIII", "IX", "X", "XI")


def roman(pen, s, text, angle, at, high):
    """A numeral made of bars, that stands with its feet toward the middle."""
    wide = {"I": 0.42, "V": 0.95, "X": 0.95}
    total = sum(wide[c] for c in text) * high * 0.62
    x = -total / 2
    bold = high * 0.2
    for c in text:
        w = wide[c] * high * 0.62
        l, r = x + 0.1 * w, x + 0.9 * w
        top, low = -at - high / 2, -at + high / 2
        bars = {"I": [((l + r) / 2, (l + r) / 2, bold)], "V": [(l, (l + r) / 2, bold), (r, (l + r) / 2, bold * 0.55)], "X": [(l, r, bold), (r, l, bold * 0.55)]}[c]
        for a, b, w2 in bars:
            pen.polygon(turned([(a - w2 / 2, top), (a + w2 / 2, top), (b + w2 / 2, low), (b - w2 / 2, low)], angle, s), fill=255)
        for y in (top, low):
            pen.polygon(turned([(l - bold * 0.2, y - bold * 0.17), (r + bold * 0.2, y - bold * 0.17), (r + bold * 0.2, y + bold * 0.17), (l - bold * 0.2, y + bold * 0.17)], angle, s), fill=255)
        x += w


def ticks(pen, s, outer, long, short):
    for i in range(60):
        big = i % 5 == 0
        reach = long if big else short
        w = 0.0065 if big else 0.003
        pen.polygon(turned([(-w, -outer), (w, -outer), (w, -outer + reach), (-w, -outer + reach)], i * math.pi / 30, s), fill=255)


def dial(size):
    def lines(pen, s):
        circle(pen, s, 0.492, 255, 0.02)
        circle(pen, s, 0.458, 255, 0.006)
        ticks(pen, s, 0.45, 0.034, 0.02)
        circle(pen, s, 0.408, 255, 0.004)
        for i, text in enumerate(ROMAN):
            roman(pen, s, text, i * math.pi / 6, 0.345, 0.085)
        circle(pen, s, 0.285, 255, 0.008)
        circle(pen, s, 0.262, 255, 0.003)
        # A rose of twelve petals in the middle.
        for i in range(12):
            a = i * math.pi / 6
            pen.line([p for p in turned([(0, -0.07), (0.04, -0.16), (0, -0.25), (-0.04, -0.16), (0, -0.07)], a, s)], fill=255, width=max(1, round(0.005 * s)))
        circle(pen, s, 0.06, 255, 0.008)
    drawn = golden(mask(size, lines, times=3), 1)
    far = grid(size)[2]
    # The face itself is only a veil of light.
    veil = smooth(0.985, 0.95, far) * (0.12 + 0.16 * far ** 3)
    back = np.zeros((size, size, 4), np.uint8)
    back[..., 0], back[..., 1], back[..., 2] = 255, 206, 110
    back[..., 3] = np.uint8(veil * 255)
    return Image.alpha_composite(Image.fromarray(back), drawn)


def halo(size):
    """Only the outer ring of a clock."""
    def lines(pen, s):
        circle(pen, s, 0.492, 255, 0.022)
        ticks(pen, s, 0.462, 0.06, 0.03)
        circle(pen, s, 0.388, 255, 0.007)
    return golden(mask(size, lines, times=3), 2)


def pointer(size, kind):
    """A hand of a clock that points up. Its axis is in the middle of the picture, or for the second hand, near its end."""
    def draw(pen, s):
        def shape(points):
            pen.polygon([((0.5 + x) * s, (0.5 - y) * s) for x, y in points], fill=255)

        def hole(x, y, r):
            pen.ellipse(((0.5 + x - r) * s, (0.5 - y - r) * s, (0.5 + x + r) * s, (0.5 - y + r) * s), fill=0)
        if kind == "hour":
            shape([(-0.022, -0.1), (0.022, -0.1), (0.014, 0.16), (-0.014, 0.16)])
            spade(pen, s, 0.16, 0.085, 0.15)
            hole(0, 0.225, 0.028)
            circle(pen, s, 0.042, 255)
            hole(0, 0, 0.018)
        elif kind == "minute":
            shape([(-0.017, -0.13), (0.017, -0.13), (0.009, 0.3), (-0.009, 0.3)])
            spade(pen, s, 0.29, 0.055, 0.19)
            hole(0, 0.335, 0.018)
            circle(pen, s, 0.036, 255)
            hole(0, 0, 0.015)
        else:
            # The weapon: a long blade with a moon at the other end.
            shape([(-0.03, -0.27), (0.03, -0.27), (0.02, 0.1), (-0.02, 0.1)])
            spade(pen, s, 0.06, 0.105, 0.43)
            hole(0, 0.155, 0.036)
            shape([(-0.085, -0.06), (0.085, -0.06), (0.055, -0.015), (-0.055, -0.015)])
            circle(pen, s, 0.05, 255)
            hole(0, 0, 0.022)
            pen.ellipse(((0.5 - 0.105) * s, (0.5 + 0.265) * s, (0.5 + 0.105) * s, (0.5 + 0.475) * s), fill=255)
            hole(0, -0.345, 0.07)
    return golden(mask(size, draw, times=4), 3)


def spade(pen, s, low, wide, high):
    """The leaf at the end of a hand: round below, and drawn out into a point."""
    right = []
    for i in range(41):
        t = i / 40
        half = wide * (math.sin(math.pi * min(1.0, t / 0.55) * 0.5) if t < 0.28 else 1.0) * (1.0 if t < 0.28 else (1 - (t - 0.28) / 0.72) ** 1.45)
        right.append((half, low + t * high))
    pen.polygon([((0.5 + x) * s, (0.5 - y) * s) for x, y in right + [(-x, y) for x, y in reversed(right)]], fill=255)


def gear(size, teeth, outer, inner, spokes):
    def draw(pen, s):
        points = []
        for i in range(teeth):
            for part, r in ((0.0, inner), (0.18, outer), (0.5, outer), (0.68, inner)):
                a = (i + part) / teeth * 2 * math.pi
                points.append(((0.5 + r * math.sin(a)) * s, (0.5 - r * math.cos(a)) * s))
        pen.polygon(points, fill=255)
        circle(pen, s, inner * 0.76, 0)
        for i in range(spokes):
            pen.polygon(turned([(-0.028, 0), (0.028, 0), (0.02, -inner * 0.82), (-0.02, -inner * 0.82)], i * 2 * math.pi / spokes, s), fill=255)
        circle(pen, s, inner * 0.27, 255)
        circle(pen, s, inner * 0.11, 0)
    return golden(mask(size, draw, times=4), 4)


def back_arrow(size):
    """A round arrow that turns back."""
    def draw(pen, s):
        pen.arc((0.12 * s, 0.12 * s, 0.88 * s, 0.88 * s), -60, 215, fill=255, width=round(0.07 * s))
        a = math.radians(-60)
        x, y = 0.5 + 0.345 * math.cos(a), 0.5 + 0.345 * math.sin(a)
        pen.polygon([((x + dx) * s, (y + dy) * s) for dx, dy in ((-0.19, -0.05), (0.05, -0.16), (0.045, 0.12))], fill=255)
    return golden(mask(size, draw), 5)


def plain(alpha, color=(255, 255, 255)):
    picture = np.zeros((*alpha.shape, 4), np.uint8)
    picture[..., :3] = color
    picture[..., 3] = np.uint8(np.clip(alpha, 0, 1) * 255)
    return Image.fromarray(picture)


def tick_band(width, height):
    """The rim of a clock rolled out, that repeats from left to right."""
    image = Image.new("L", (width, height * 4), 0)
    pen = ImageDraw.Draw(image)
    high = height * 4
    pen.rectangle((0, 0.06 * high, width, 0.15 * high), fill=255)
    pen.rectangle((0, 0.88 * high, width, 0.93 * high), fill=255)
    for i in range(40):
        x = (i + 0.5) * width / 40
        big = i % 5 == 0
        pen.rectangle((x - (4 if big else 1.6), 0.15 * high, x + (4 if big else 1.6), (0.76 if big else 0.46) * high), fill=255)
    return golden(np.asarray(image.resize((width, height), Image.LANCZOS)) / 255.0, 6)


def streak(width, height):
    """Light that is drawn out: strong at its end and gone at its start."""
    u = np.linspace(0, 1, width)[None, :]
    v = np.linspace(-1, 1, height)[:, None]
    hairs = np.repeat(noise(height * 2, 1, 12, 15)[0, ::2][:, None], width, axis=1)
    return u ** 1.6 * smooth(1.0, 0.2, np.abs(v)) * (0.45 + 0.75 * hairs) * smooth(0, 0.02, 1 - u)


def time():
    cell = 512
    far = grid(cell)[2]
    shapes = [dial(cell), halo(cell), pointer(cell, "hour"), pointer(cell, "minute"),
              pointer(cell, "second"), gear(cell, 16, 0.49, 0.41, 5), gear(cell, 10, 0.48, 0.37, 4), plain(np.exp(-(far * 2.4) ** 2) * smooth(1, 0.8, far)),
              plain(star(cell)), back_arrow(cell), plain(ring(cell, 0.9, 0.035) + 0.35 * ring(cell, 0.84, 0.12)), plain(np.ones((cell, cell)))]
    bands = [plain(streak(2048, 128)), tick_band(2048, 128), plain(line_band(2048, 128, 1.6)), plain(np.ones((128, 2048)))]
    return sheet(2048, shapes, bands)


def sheet(size, shapes, bands):
    picture = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    cell, high = size // 4, size // 16
    for i, one in enumerate(shapes):
        picture.paste(one, (i % 4 * cell, i // 4 * cell))
    for i, one in enumerate(bands):
        picture.paste(one, (0, 3 * cell + i * high))
    return picture


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--sheet")
    options = parser.parse_args()
    dark, bright = shadow(), time()
    OUT.mkdir(parents=True, exist_ok=True)
    dark.save(OUT / "shadow.png", optimize=True)
    bright.save(OUT / "time.png", optimize=True)
    if options.sheet:
        view = Image.new("RGBA", (2048, 1024), (214, 208, 224, 255))
        view.paste((38, 40, 66, 255), (1024, 0, 2048, 1024))
        black = Image.merge("RGBA", [Image.new("L", dark.size, v) for v in (18, 9, 32)] + [dark.getchannel("A")])
        view.alpha_composite(black, (0, 0))
        view.alpha_composite(bright.resize((1024, 1024), Image.LANCZOS), (1024, 0))
        view.convert("RGB").save(ROOT / options.sheet)
