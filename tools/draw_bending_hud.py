"""Draws the bending mode HUD sprites: stream, bubbles, orb, key numbers and move icons.

One texture pixel is one GUI pixel, so the art stays crisp at every GUI scale. Moving sprites are
vertical frame strips with an .mcmeta file, and every loop is seamless.

Usage: python tools/draw_bending_hud.py [--preview out.png]
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import blood_icons
import earth_icons
import fire_icons
import ink_icons
import lava_icons
import lightning_icons
import shadow_icons
import sound_icons
import time_icons
from draw_sound import SHAPES as SOUND_SHAPES

SPRITES = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/gui/sprites"
TAU = 2 * np.pi

# Water ramp, deep to foam. Every sprite uses it, so the HUD reads as one material.
RAMP = np.array([
    (10, 34, 78), (16, 62, 126), (24, 100, 178), (38, 146, 220),
    (92, 196, 245), (176, 234, 255), (244, 254, 255),
], dtype=float)
OUTLINE = (5, 18, 40)
HOLLOW = ((9, 28, 62), (13, 42, 88))
ORB_HOLLOW = ((8, 22, 50), (11, 32, 70))
# Wind is dusk and first light: deep violet to warm white.
WIND_RAMP = np.array([
    (44, 40, 78), (78, 74, 122), (128, 128, 172), (186, 188, 214),
    (250, 214, 160), (255, 238, 208), (255, 254, 248),
], dtype=float)
WIND_OUTLINE = (26, 22, 48)
WIND_HOLLOW = ((42, 38, 72), (56, 52, 92))

# Fire is embers to white heat.
FIRE_RAMP = np.array([
    (58, 14, 20), (116, 26, 24), (182, 46, 22), (230, 88, 24),
    (252, 146, 36), (255, 208, 96), (255, 250, 222),
], dtype=float)
FIRE_OUTLINE = (32, 9, 15)
FIRE_HOLLOW = ((50, 16, 22), (74, 24, 24))

# Earth is brown ground with a warm light on it.
EARTH_RAMP = np.array([
    (34, 23, 18), (62, 43, 31), (98, 69, 46), (142, 103, 68),
    (190, 146, 98), (230, 196, 144), (255, 243, 214),
], dtype=float)
EARTH_OUTLINE = (20, 13, 10)
EARTH_HOLLOW = ((38, 28, 23), (56, 41, 32))
# The gems in its skill tree, dark to light. Every branch has its own, and the root is a diamond.
# Blood goes from nearly black to a bright red, with a warm light on it.
BLOOD_RAMP = np.array([
    (42, 4, 16), (78, 8, 24), (118, 14, 30), (162, 20, 36), (206, 34, 44), (240, 92, 82), (255, 196, 176)], dtype=float)
BLOOD_OUTLINE = (24, 4, 12)
BLOOD_HOLLOW = ((44, 9, 20), (68, 14, 28))

# Lightning goes from a storm cloud at night over violet to white.
LIGHTNING_RAMP = np.array([
    (18, 18, 44), (38, 38, 88), (64, 66, 156), (98, 114, 232), (146, 182, 255), (206, 230, 255), (255, 255, 255)], dtype=float)
LIGHTNING_OUTLINE = (9, 9, 26)
LIGHTNING_HOLLOW = ((18, 19, 44), (30, 32, 70))

# Sound goes from a violet night over rose to a warm white.
SOUND_RAMP = np.array([
    (32, 13, 64), (66, 26, 122), (124, 46, 194), (206, 62, 180), (255, 108, 172), (255, 180, 208), (255, 248, 240)], dtype=float)
SOUND_OUTLINE = (18, 7, 34)
SOUND_HOLLOW = ((34, 15, 62), (52, 24, 88))

# Lava goes from its black crust over red to where it is hottest.
LAVA_RAMP = np.array([
    (40, 16, 24), (92, 24, 24), (156, 40, 20), (222, 74, 16), (255, 126, 28), (255, 190, 72), (255, 244, 176)], dtype=float)
LAVA_OUTLINE = (18, 9, 17)
LAVA_HOLLOW = ((37, 20, 31), (56, 31, 41))

# Ink goes from wet black over washes to paper, with the red of a seal beside it.
INK_RAMP = np.array([
    (17, 16, 23), (42, 40, 51), (84, 80, 91), (140, 133, 134), (194, 183, 168), (232, 221, 198), (252, 246, 230)], dtype=float)
INK_REDS = np.array([(142, 30, 22), (206, 54, 34)], dtype=float)
INK_OUTLINE = (12, 11, 17)
INK_HOLLOW = ((24, 22, 31), (36, 33, 44))

# Shadow is a violet night with cold light in it.
SHADOW_RAMP = np.array([
    (20, 11, 38), (46, 25, 92), (84, 44, 158), (126, 66, 230), (172, 112, 255), (216, 182, 255), (252, 246, 255)], dtype=float)
SHADOW_OUTLINE = (8, 4, 18)
SHADOW_HOLLOW = ((22, 13, 42), (36, 21, 68))

# Time is old brass, polished to bright gold.
TIME_RAMP = np.array([
    (44, 28, 30), (92, 56, 36), (148, 92, 42), (208, 140, 50), (248, 190, 82), (255, 226, 146), (255, 251, 230)], dtype=float)
TIME_OUTLINE = (18, 11, 16)
TIME_HOLLOW = ((38, 28, 30), (58, 42, 38))

GEMS = {
    "root": np.array([(18, 74, 92), (40, 140, 160), (92, 212, 220), (178, 244, 242), (244, 255, 255)], dtype=float),
    "amber": np.array([(112, 50, 12), (184, 96, 20), (242, 160, 44), (255, 208, 112), (255, 246, 214)], dtype=float),
    "emerald": np.array([(10, 78, 50), (22, 136, 82), (54, 200, 124), (138, 242, 176), (232, 255, 236)], dtype=float),
    "amethyst": np.array([(64, 32, 132), (112, 62, 196), (168, 112, 240), (214, 176, 255), (250, 240, 255)], dtype=float),
}


def grid(width, height):
    y, x = np.mgrid[0:height, 0:width]
    return x + 0.5, y + 0.5


def blank(width, height):
    return np.zeros((height, width, 4), dtype=np.uint8)


def paint(image, mask, color, alpha=255):
    image[mask] = (*[int(c) for c in color], alpha)


def paint_tone(image, mask, tone, alpha=255):
    """Paints ramp colors picked by a 0..6 tone field."""
    index = np.clip(np.floor(tone), 0, len(RAMP) - 1).astype(int)
    image[mask, :3] = RAMP[index][mask]
    image[mask, 3] = alpha


def save(name, frames, frametime=1):
    path = SPRITES / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.concatenate(frames, axis=0), "RGBA").save(path)
    meta = path.with_name(path.name + ".mcmeta")
    if len(frames) > 1:
        height, width = frames[0].shape[:2]
        meta.write_text(json.dumps({"animation": {"frametime": frametime, "width": width, "height": height}}) + "\n",
                        encoding="utf-8")
    elif meta.exists():
        meta.unlink()


def stream_frame(t, width=200, height=22):
    x, y = grid(width, height)
    image = blank(width, height)
    center = 11 + 1.5 * np.sin(TAU * (x / 95 - t)) + 0.8 * np.sin(TAU * (x / 41 - 2 * t) + 1.0)
    half = 5.4 + 1.1 * np.sin(TAU * (x / 63 - t) + 2.0) + 0.6 * np.sin(TAU * (x / 23 - 2 * t))
    # The far end narrows into a curling tip.
    end = np.clip((width - x) / 26, 0, 1)
    half = half * np.sqrt(end)
    center = center - 3.0 * (1 - end) ** 2
    v = (y - center) / np.maximum(half, 0.01)
    inside = np.abs(v) <= 1

    # Long strands of current that bunch up and spread out.
    strands = np.sin(TAU * (x / 52 - 2 * t) + 4.2 * v + 1.4 * np.sin(TAU * (x / 95 - t)))
    fine = np.sin(TAU * (x / 27 - 3 * t) - 6.5 * v + 0.7)
    tone = 2.7 - 1.0 * v + 0.75 * strands + 0.45 * fine
    paint_tone(image, inside, np.clip(tone, 1, 4.9), 225)

    crest = inside & (v < -1 + 1.5 / np.maximum(half, 0.8))
    broken = np.sin(TAU * (x / 31 - 2 * t)) + 0.6 * np.sin(TAU * (x / 13 - 3 * t)) > -0.55
    paint(image, crest, RAMP[4], 240)
    paint(image, crest & broken, RAMP[6], 250)
    glint = inside & (np.abs(v + 0.25) < 0.16) & (strands > 0.72)
    paint(image, glint, RAMP[5], 240)
    floor = inside & (v > 1 - 1.3 / np.maximum(half, 0.8))
    paint(image, floor, RAMP[1], 240)

    grown = np.zeros_like(inside)
    grown[1:] |= inside[:-1]
    grown[:-1] |= inside[1:]
    paint(image, grown & ~inside, OUTLINE, 150)
    return image


def bubble(size=20, radius=9.0):
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    light = -(dx + dy) / (np.maximum(r, 0.01) * np.sqrt(2))  # 1 at the top left, -1 at the bottom right
    image = blank(size, size)
    paint(image, r <= radius, OUTLINE, 235)
    rim = (r <= radius - 0.9) & (r > radius - 2.1)
    paint_tone(image, rim, 3.4 + 2.2 * light, 255)
    inner = r <= radius - 2.1
    paint(image, inner, HOLLOW[0], 225)
    paint(image, inner & (dy > 2.5), HOLLOW[1], 225)
    return image


def small_bubble(size=20, radius=6.0):
    """An empty slot: a thin, hollow air bubble that lets the current show through."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    image = blank(size, size)
    paint(image, r <= radius, OUTLINE, 95)
    rim = (r <= radius) & (r > radius - 1.0)
    paint(image, rim, RAMP[4], 150)
    paint(image, rim & (dx + dy < -4), RAMP[6], 230)
    paint(image, rim & (dx + dy > 5), RAMP[5], 190)
    glint = (r <= radius - 1.6) & (r > radius - 2.7) & (dx < -1) & (dy < -1)
    paint(image, glint, RAMP[6], 210)
    return image


def ring_frame(t, size=28):
    """Swirling ring around the selected move: two chasing crests, so half a turn closes the loop."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    angle = np.arctan2(dy, dx)
    phase = np.mod(2 * angle - TAU * t, TAU) / TAU  # 1 at the head of a crest, fading behind it
    thick = 0.9 + 2.0 * phase ** 1.6
    base = 9.6
    image = blank(size, size)
    band = (r >= base) & (r <= base + thick)
    edge = (r >= base) & (r <= base + thick + 1.0) & ~band
    paint(image, edge, OUTLINE, 130)
    paint_tone(image, band, 3.2 + 3.4 * phase, 255)
    paint(image, band & (phase > 0.86), RAMP[6], 255)
    return image


def orb_back(size=36):
    x, y = grid(size, size)
    r = np.hypot(x - size / 2, y - size / 2)
    image = blank(size, size)
    paint(image, r <= 16.2, ORB_HOLLOW[0], 215)
    paint(image, (r <= 16.2) & (y > 24), ORB_HOLLOW[1], 215)
    return image


def orb_water_frame(t, size=30):
    x, y = grid(size, size)
    r = np.hypot(x - size / 2, y - size / 2)
    inside = r <= size / 2
    image = blank(size, size)
    warp = 1.8 * np.sin(TAU * (y / 30 - t)) + 1.2 * np.sin(TAU * (x / 30 + t))
    caustic = np.abs(np.sin(TAU * (x + warp) / 19 + 0.8 * np.sin(TAU * (y / 24 + t))))
    caustic2 = np.abs(np.sin(TAU * (y - warp) / 21 + 0.9 * np.sin(TAU * (x / 27 - t)) + 1.0))
    web = np.minimum(caustic, caustic2)
    tone = 4.1 - 3.1 * y / size + 0.35 * np.sin(TAU * (x / 30 + y / 45 - t))
    tone = np.where(web < 0.13, tone + 1.1, tone)
    paint_tone(image, inside, np.clip(tone, 0.5, 5.2), 245)
    # Bubbles rise one full height per loop.
    for bx, offset, big in ((8, 0.1, True), (19, 0.45, False), (23, 0.8, True), (13, 0.65, False)):
        by = size * np.mod(offset - t, 1.0)
        wobble = bx + 1.2 * np.sin(TAU * (2 * t + offset))
        d = np.hypot(x - wobble, y - by)
        if big:
            paint(image, inside & (d < 1.6), RAMP[4], 245)
            paint(image, inside & (np.abs(x - wobble + 0.5) < 0.5) & (np.abs(y - by + 0.5) < 0.5), RAMP[6], 255)
        else:
            paint(image, inside & (d < 0.75), RAMP[5], 245)
    return image


def wind_stream_frame(t, width=200, height=22):
    """Loose gusts that run past each other, with the background showing between them."""
    x, y = grid(width, height)
    image = blank(width, height)
    fade = np.clip((width - x) / 34, 0, 1)
    # Base line, sway, half width, length of a gust, gap, runs per loop, tone. Lengths divide the period.
    gusts = ((11.0, 1.6, 6.6, 0.80, 1, 1.0, 105), (6.2, 1.5, 1.7, 0.62, 2, 4.0, 235), (10.4, 2.0, 1.5, 0.55, 3, 5.0, 245),
             (14.8, 1.7, 1.8, 0.66, 2, 3.4, 235), (17.6, 1.0, 1.1, 0.42, 3, 5.0, 240), (3.4, 0.9, 1.0, 0.40, 3, 6.0, 240))
    for i, (base, sway, half, share, speed, tone, alpha) in enumerate(gusts):
        period = 100 / (1 + i % 2)
        run = np.mod(x / period - speed * t + 0.37 * i, 1.0)
        middle = base + sway * np.sin(TAU * (x / 100 - t) + 1.3 * i) - 3 * (1 - fade) ** 2
        # Thick at the head, thin at the tail.
        body = np.clip(run / share, 0, 1)
        thick = half * np.where(run < share, np.sqrt(body) * np.clip((share - run) * 14, 0, 1), 0) * np.sqrt(fade)
        if i == 0:
            thick = half * np.sqrt(fade) * (0.86 + 0.14 * np.sin(TAU * (x / 50 - t)))
        v = np.abs(y - middle)
        inside = v < thick
        paint_tone(image, inside, np.clip(tone + (y < middle) * 0.9, 0, 6), alpha)
    return image


def rising_noise(width, height, rows, t, cell, seed):
    """Smooth noise from 0 to 1 that moves up by all of its rows in one loop."""
    rng = np.random.default_rng(seed)
    total = np.zeros((height, width))
    for octave, share in ((1, 0.62), (2, 0.38)):
        across, down = max(2, round(width / cell * octave) + 2), max(2, round(rows / (cell * 1.7) * octave))
        points = rng.random((down, across))
        x, y = grid(width, height)
        u, v = x / cell * octave, np.mod((y + t * rows) / rows, 1.0) * down
        i, j = np.floor(u).astype(int) % across, np.floor(v).astype(int) % down
        fu, fv = u - np.floor(u), v - np.floor(v)
        fu, fv = fu * fu * (3 - 2 * fu), fv * fv * (3 - 2 * fv)
        i2, j2 = (i + 1) % across, (j + 1) % down
        total += share * ((points[j, i] * (1 - fu) + points[j, i2] * fu) * (1 - fv) + (points[j2, i] * (1 - fu) + points[j2, i2] * fu) * fv)
    return np.clip((total - 0.5) * 1.7 + 0.5, 0, 1)


def fire_stream_frame(t, width=200, height=22):
    """A low line of flames, hot at the bottom, with tongues that lick up between the moves."""
    x, y = grid(width, height)
    image = blank(width, height)
    end = np.clip((width - x) / 44, 0, 1) ** 0.7
    noise = rising_noise(width, height, 32, t, 6.5, 4)
    slow = rising_noise(width, height, 64, t / 2, 15, 9)
    # 1 at the ground, 0 at the top edge.
    low = y / height
    heat = 1.42 * low + 0.72 * noise + 0.35 * slow - 0.88 - 1.7 * (1 - end)
    tone = heat * 5.2
    inside = heat > 0.17
    paint_tone(image, inside, np.clip(tone, 0.6, 6), 235)
    image[inside & (heat < 0.3), 3] = 175
    return image


def fire_orb_frame(t, size=30):
    x, y = grid(size, size)
    image = blank(size, size)
    inside = np.hypot(x - size / 2, y - size / 2) <= size / 2
    noise = rising_noise(size, size, 48, t, 7, 21)
    tone = 1.0 + 3.6 * y / size + 3.4 * (noise - 0.42)
    paint_tone(image, inside, np.clip(tone, 0.6, 6), 245)
    return image


def orb_glass(size=36):
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    light = -(dx + dy) / (np.maximum(r, 0.01) * np.sqrt(2))
    image = blank(size, size)
    # Pale ice ring between two dark lines.
    paint(image, (r <= 17.8) & (r > 14.6), OUTLINE, 255)
    ring = (r <= 17.0) & (r > 15.2)
    ice = np.array([(58, 84, 122), (104, 138, 176), (158, 192, 218), (212, 234, 246), (250, 255, 255)], dtype=float)
    index = np.clip(np.floor(2.4 + 2.5 * light), 0, 4).astype(int)
    image[ring, :3] = ice[index][ring]
    image[ring, 3] = 255
    # Shade inside the bottom right, and a curved highlight at the top left.
    paint(image, (r <= 14.6) & (r > 13.2) & (light < -0.35), RAMP[0], 120)
    angle = np.degrees(np.arctan2(dy, dx))
    paint(image, (r <= 12.6) & (r > 10.8) & (angle > -165) & (angle < -112), (255, 255, 255), 175)
    paint(image, (r <= 12.6) & (r > 11.2) & (angle > -104) & (angle < -94), (255, 255, 255), 130)
    paint(image, (r <= 12.8) & (r > 11.8) & (angle > 25) & (angle < 62), RAMP[5], 110)
    return image


DIGITS = {
    1: "010 110 010 010 111", 2: "110 001 010 100 111", 3: "110 001 010 001 110",
    4: "101 101 111 001 001", 5: "111 100 110 001 110", 6: "011 100 110 101 010",
    7: "111 001 010 010 010", 8: "010 101 010 101 010", 9: "010 101 011 001 110",
}


def digit(number):
    rows = np.array([[c == "1" for c in row] for row in DIGITS[number].split()])
    on = np.zeros((7, 5), dtype=bool)
    on[1:6, 1:4] = rows
    around = np.zeros_like(on)
    for oy in (-1, 0, 1):
        for ox in (-1, 0, 1):
            around |= np.roll(np.roll(on, oy, axis=0), ox, axis=1)
    image = blank(5, 7)
    paint(image, around, OUTLINE, 230)
    paint(image, on, RAMP[6], 255)
    return image


# Digits are ramp tones. The bubble around the icon only leaves a 14 pixel circle free.
WATER_SHOT = """
................
................
................
.......4554.....
......466543....
......565543....
......555432....
....4.445432....
...4...3432.....
..3..5..........
....45..5.......
...34..4........
...3..3.........
................
................
................
"""


# A vine that rises and curls around its prey.
UNDERTOW = """
................
.....5555.......
...55666555.....
..556...4554....
..55.....454....
..55.55..454....
..455.5..444.3..
...45555.44434..
....444..4443...
.........443....
....3...444.....
...344.443......
....3444433.....
......443.......
.....333........
................
"""


# Someone caught inside a ball of water.
WATER_PRISON = """
................
.....45554......
...455...554....
..45.......54...
..5...66....5...
.45...66....54..
.5...5665....5..
.5...5665....5..
.5....66.....4..
.45...66....44..
..4...55....4...
..44.......43...
...344...443....
.....34443......
................
................
"""


# A rider on a crest of water with a curling tail.
WATER_SURF = """
................
.......66.......
.......66.......
......5665......
.....5.66.5.....
.......66.......
......6..6......
...5554..6544...
..56655555554...
..5...4444443...
......344443....
.....3.34433....
....3..3433.....
......333.......
.....33.........
................
"""


# Curling arms around a rising middle.
OCTOPUS = """
................
................
....55....55....
...5.5....5.5...
.....54..45.....
..5...4..4...5..
.5.5..4664..5.5.
...54.5665.45...
....44555544....
..444544445444..
.4...45..54...4.
.4..44....44..4.
..3.4......4.3..
....33....33....
................
................
"""


# Tentacles that come out of someone's back.
TENTACLES = """
................
................
..555......555..
.5...5....5...5.
.5.5.5.66.5.5.5.
..5..4.66.4..5..
....44.55.44....
.....455554.....
....4.5665.4....
...4..5665..4...
..4...5..5...4..
..4.4.5..5.4.4..
...4..5..5..4...
................
................
................
"""


# Somebody and their reflection.
MIRROR = """
................
................
.....66..33.....
....6666.333....
....6666.333....
.....66..33.....
....5555.333....
...5.55.5.3.3...
...5.55.5.3.3...
...5.55.5.3.3...
.....55..33.....
....5..5.3.3....
....5..5.3.3....
...55..55..33...
................
................
"""


# A crystal of ice.
FREEZE = """
................
.......66.......
.....6.66.6.....
......6666......
..6....66....6..
..66...55...66..
...665.55.566...
.....555555.....
.....555555.....
...665.55.566...
..66...55...66..
..6....66....6..
......6666......
.....6.66.6.....
.......66.......
................
"""


# A wave that curls over.
TIDAL_WALL = """
................
................
.......6666.....
.....66655666...
....6655..5566..
...6655....556..
...555..6...5...
..6555...6......
..555...........
..5555..........
..55555......5..
...45555...55...
....444555555...
.....444444.....
................
................
"""


# A whale that leaps, with its spout.
WHALE = """
................
................
....6..6........
.....66....6.6..
.....6.....666..
............5...
...55555....5...
..5555555..55...
.55055555555....
.55555555555....
.6664555554.....
..66664554......
....6644........
................
................
................
"""


def homewind_icon():
    """A wheel of three curved vanes with gaps between them."""
    x, y = grid(16, 16)
    dx, dy = x - 8, y - 8
    r = np.hypot(dx, dy)
    turn = np.mod((np.arctan2(dy, dx) + r * 0.34) / (TAU / 3), 1.0)
    image = blank(16, 16)
    vane = (r <= 6.9) & (turn < 0.62)
    paint_tone(image, vane, np.where(turn < 0.2, 6, np.where(turn < 0.42, 5, 3.4)), 255)
    paint_tone(image, r <= 1.5, np.full((16, 16), 6.0), 255)
    return image


def kite_icon():
    """A kite sewn from four pieces in two tones, with a tail and bows."""
    x, y = grid(16, 16)
    dx = x - 8
    half = np.where(y < 5, (y - 0.6) * 1.14, (11.4 - y) * 0.78)
    image = blank(16, 16)
    sail = (np.abs(dx) < half) & (y > 0.6) & (y < 11.4)
    paint_tone(image, sail, np.where((y < 5) ^ (dx > 0), 6.0, 4.0), 255)
    for px, py, tone in ((8, 11, 5), (7, 12, 5), (5, 12, 6), (9, 12, 6), (6, 13, 5), (7, 14, 5), (5, 14, 6), (9, 14, 6), (8, 13, 4)):
        image[py, px] = (*RAMP[tone].astype(int), 255)
    return image

def whirlball_icon():
    """A ball of whirling air, hovering above its own draft."""
    x, y = grid(16, 16)
    r = np.hypot(x - 8, y - 6.9)
    angle = np.arctan2(y - 6.9, x - 8)
    image = blank(16, 16)
    # Two arms that wind outward, bright on darker air.
    arm = np.sin(2 * angle - r * 1.25 + 0.6)
    paint_tone(image, r < 5.4, np.where(arm > 0.1, 6.0, 3.0), 255)
    for half, row, tone in ((4.6, 13, 5), (2.4, 14, 4)):
        paint_tone(image, (np.abs(x - 8) < half) & (np.floor(y) == row), np.full((16, 16), float(tone)), 255)
    return image

def storm_eye_icon():
    """An arrow and a drop that chase each other around a calm middle."""
    x, y = grid(16, 16)
    dx, dy = x - 8, y - 8
    r = np.hypot(dx, dy)
    turn = np.mod(np.arctan2(dy, dx) / (TAU / 2) + 0.12, 1.0)
    image = blank(16, 16)
    # Two tails that grow toward their heads.
    tail = (np.abs(r - 5.6) < 0.35 + 1.15 * turn) & (turn < 0.86)
    paint_tone(image, tail, np.where(turn > 0.55, 6.0, np.where(turn > 0.25, 5.0, 3.4)), 255)
    paint_tone(image, r <= 1.9, np.full((16, 16), 5.0), 255)
    paint_tone(image, r <= 0.9, np.full((16, 16), 6.0), 255)
    return image


def balloon_icon():
    """A round balloon with a face, a knot and a wavy string."""
    x, y = grid(16, 16)
    r = np.hypot(x - 8, (y - 6.2) * 0.96)
    image = blank(16, 16)
    light = np.hypot(x - 6.3, y - 4.4)
    paint_tone(image, r < 5.3, np.where(light < 1.9, 6.0, np.where(light < 5.2, 5.0, 4.0)), 255)
    for px, py, tone in ((6, 6, 0), (9, 6, 0), (7, 8, 0), (8, 8, 0), (7, 12, 5), (8, 12, 5), (8, 13, 4), (7, 14, 4)):
        image[py, px] = (*RAMP[tone].astype(int), 255)
    return image


DEAD_AIR = """
................
................
.......5........
......65........
.....665........
..555665.5...5..
..566665..5.5...
..566665...5....
..566665..5.5...
..455665.5...5..
.....565........
......54........
.......4........
................
................
................
"""


# A ball that has bounced off two walls.
PINBALL = """
................
................
.....33.........
....3..3........
...3....3...6...
..3......3..66..
.........3...6..
..........3.....
..........3.....
.....6666..3....
....656666.3....
....566666......
....566666......
....455665......
.....4455.......
................
"""


# Three small clouds, one above the other.
CLOUD_STEPS = """
................
................
.........66.....
........6666....
.......55555....
................
......66........
.....66666......
.....555555.....
................
...66...........
..66666.........
.6666666........
.55555555.......
..444444........
................
"""


# Into the mouth of a tunnel, down to its far end.
WIND_TUNNEL = """
................
.....666666.....
...6655555566...
..665......566..
..65..5555..56..
.66..544445..66.
.65..4....4..56.
.65.54....45.56.
.65.54....45.56.
.65..4....4..56.
.66..544445..66.
..65..5555..56..
..665......566..
...6655555566...
.....666666.....
................
"""


# Four lanes of air that rush into one point.
VACUUM = """
................
................
...6......55....
....6....5......
....66...5...6..
.....6..55..66..
..5...6....66...
..555...66......
.......66..555..
....66....6...5.
...66..55..6....
...6...5...66...
......5.....6...
.....55......6..
................
................
"""


TORNADO = """
................
...6666666666...
..666666666665..
...5555555555...
................
....66666665....
.....555555.....
................
.....666665.....
......5554......
................
......6665......
.......54.......
.......66.......
....4..55..4....
................
"""


# The head of the dragon from the side, with its antlers, mane and open mouth.
CLOUD_DRAGON = """
................
...4....4.......
....4....4......
....44...44.....
..5..44...4.....
..55..566666....
...5556666666...
.55.56606666666.
..555566666.666.
.5555.5666665...
..5555.55.......
.55.55..55555...
..55.5....555...
....55..........
................
................
"""


def pixel_icon(rows):
    """Turns a map of ramp tones into a sprite."""
    lines = rows.split()
    image = blank(len(lines[0]), len(lines))
    for y, line in enumerate(lines):
        for x, tone in enumerate(line):
            if tone != ".":
                image[y, x] = (*RAMP[int(tone)].astype(int), 255)
    return image



# Icons of the skill tree.
SKILLS = {
    "water_sense": """
................
.......6........
.......65.......
......5654......
......5554......
.....566543.....
.....565543.....
.....555443.....
......5443......
................
....55555555....
..55........55..
.5...444444...5.
...44......44...
................
................
""",
    "light_touch": """
................
...........55...
.........5665...
.......566654...
......5666544...
.....56665444...
....566654543...
....56654543....
...5665454433...
...565445433....
...55454433.....
...5445433......
...4.3333.......
..4.............
.4..............
................
""",
    "glide": """
................
................
.........5555...
.......5566665..
......5665..55..
.....5665....5..
.....565........
....5665........
....5554........
...55554........
..5555544.......
.555555444433...
4444444443333333
................
..44444..44444..
................
""",
    "long_embrace": """
................
.....555555.....
...555....555...
..55........55..
..5...4444...5..
.55..44..44..55.
.5...4.66.4...5.
.5...4.66.4...5.
.5...4....4...5.
.55..44......55.
..5...44444..5..
..55.........5..
...555....555...
.....555555.....
................
................
""",
    "one_with_water": """
.......55.......
......5..5......
.....5....5.....
....55....55....
....5..66..5....
...5...66...5...
...5..6666..5...
..55.6.66.6.55..
..5....66....5..
..5....66....5..
..5...6..6...5..
..55..6..6..55..
...5........5...
...554....455...
.....444444.....
................
""",
    "deep_breath": """
................
.....555555.....
...55......55...
..5....66....5..
..5....66....5..
.5...666666...5.
.5...666666...5.
.5.....66.....5.
.5.....66.....5.
.54444444444445.
..444444444444..
..433444444334..
...4333333334...
.....333333.....
................
................
""",
    "morning_dew": """
................
..........5555..
.......5554445..
.....554444.45..
....5444.4.445..
...5444.4.4445..
...544.4.4445...
...54.4.44445...
...5.4.44445....
...5444455..66..
..5.5555...6655.
..5........6555.
.5..........55..
.5..............
................
................
""",
    "wellspring": """
................
......6..6......
....6..55..6....
...5.5.55.5.5...
..5...5555...5..
..5.5..55..5.5..
.5..5..55..5..5.
.5..5..55..5..5.
....5..55..5....
.......55.......
..444444444444..
..433333333334..
...4333333334...
....44444444....
......3333......
.....444444.....
""",
    "bottomless": """
................
.....666666.....
...665....566...
..65........56..
.65...5555...56.
.5...55..55...5.
.5..55....55..5.
.5..5..44..5..5.
.5..5..4...5..5.
.55.5..44.55..5.
..5.55...55..55.
..55.55555..55..
...55.....555...
.....555555.....
................
................
""",
    "quick_hands": """
................
................
................
..4....5....6...
..44...55...66..
...44...55...66.
....44...55...66
....44...55...66
...44...55...66.
..44...55...66..
..4....5....6...
................
................
................
................
................
""",
    "swift_current": """
................
................
.........5555...
.......5566655..
.......5666555..
......566655554.
...55.565555544.
..5665555555444.
..56545555554443
...54.555544443.
.4.....4444433..
444....4444333..
.4.......3333...
................
................
................
""",
    "returning_tide": """
................
......5555......
....55666655....
...566....665...
..56........65..
..5..........5..
.55........55555
.5..........555.
.5...........5..
.5....55........
.55..5665..4....
..5.566554.44...
..555655544443..
...5555444433...
.....44443333...
................
""",
    "rip_current": """
................
................
.........5555...
.......55666655.
..666.5666..565.
.....5665....55.
....5665........
6665565.........
...55555........
.6655555544.....
..555555544433..
4444444443333333
................
.4444..4444.444.
................
................
""",
    "healing_spring": """
................
....666..666....
...66666666665..
...66666666555..
...66666665555..
....666665555...
.....6665555....
......65555.....
.......555......
........5.......
................
..55..5555..55..
.5..55....55..5.
................
...444444444....
................
""",
    "long_arms": """
................
.........666....
........6...6...
.............6..
............66..
..........665...
........665.....
......6655......
.....6555.......
....5555........
...5555.........
..5555..........
..555...........
.44444..........
4444444.........
................
""",
}


# Icons of the skill tree of wind.
WIND_SKILLS = {
    "first_breeze": """
................
................
........555.....
.......5...6....
...........6....
..66666666655...
................
............55..
...........5..6.
..............6.
.5555555555566..
................
...4444445......
.........45.....
.......445......
................
""",
    "tailwind": """
................
................
................
.........6......
.........66.....
..555....666....
......5555666...
.44455555556666.
.44455555556666.
......5555666...
..555....666....
.........66.....
.........6......
................
................
................
""",
    "feather_fall": """
................
...5..6..6..5...
....5..66..5....
..6..5.66.5..6..
...55..66..55...
.....5.66.5.....
......5665......
.......66.......
.......66.......
.......55.......
.......55.......
.......55.......
......4554......
......4444......
.......44.......
................
""",
    "high_hop": """
................
.......66.......
......6666......
.....66..66.....
....66....66....
...66......66...
.......55.......
......5555......
.....55..55.....
....55....55....
...55......55...
................
.....444444.....
...4444..4444...
................
................
""",
    "sky_step": """
................
.......666......
......66666.....
......66655.....
......66555.....
.......555......
................
.......4.4......
........4.......
......5...5.....
................
.....6666.......
...666666665....
..66666655555...
...555555555....
................
""",
    "wide_eye": """
................
................
................
.....555555.....
...55......55...
..5...6666...5..
.5...665566...5.
.5...650056...5.
.5...650056...5.
.5...665566...5.
..5...6666...5..
...55......55...
.....555555.....
................
................
................
""",
    "slingshot": """
................
.........66666..
...........666..
..........6666..
..55.....66.66..
.55.....66...6..
.5.....66.......
.5....55........
.5...55.........
.55.44.....5....
..5544....55....
...555...55.....
.....55555......
................
................
................
""",
    "long_silence": """
................
...6666666666...
....55....55....
....5......5....
....5.5555.5....
.....5.55.5.....
......5555......
.......55.......
.......55.......
......5..5......
.....5.44.5.....
....5..44..5....
....5.4444.5....
....54444445....
...6666666666...
................
""",
    "deep_silence": """
................
................
.....666666.....
...66......66...
..6...5555...6..
..6..5....5..6..
.6..5......5..6.
.6..5..44..5..6.
.6..5.4444.5..6.
.6..5.4444.5..6.
................
.66666666666666.
................
...4444444444...
................
................
""",
    "long_breath": """
................
................
...........555..
..........5...5.
..............5.
..66...5555555..
.6666...........
.66666666666666.
.6666...........
..66...4444444..
..............4.
..........4...4.
...........444..
................
................
................
""",
    "quick_breath": """
................
......6666......
.......66.......
.....555555..5..
...555....5555..
..55...6....55..
..5....6.....5..
.55....6.....55.
.5.....666....5.
.55..........55.
..5..........5..
..55........55..
...555....555...
.....555555.....
................
................
""",
    "hot_air": """
................
.....566665.....
....56566565....
...5656655655...
...5656655655...
...4556655554...
....45566554....
.....455554.....
......4554......
......5..5......
......5..5......
......6666......
......5555......
......4444......
................
................
""",
    "second_wind": """
................
.....555555.6...
...555....5566..
..55.......666..
..5.......6666..
.55....6........
.5.....6......5.
.5...66666....5.
.5.....6......5.
.55..........55.
..5..........5..
..55........55..
...555....555...
.....555555.....
................
................
""",
    "bowl_over": """
................
............66..
............66..
..........6.....
...........666..
............6.6.
...........6....
....5555..6.....
..55666655......
..56666555...6..
.5566655555.....
.5555555554..6.6
.5555555444.....
..55554444...6..
...544444.......
................
""",
    "storm_wall": """
.......66.......
......6666......
.......66.......
................
.....555555.....
....5......5....
.6..5..44..5..6.
66..5.4444.5..66
66..5.4444.5..66
.6..5..44..5..6.
....5......5....
.....555555.....
................
.......66.......
......6666......
.......66.......
""",
    "crash_landing": """
................
......5555......
.....566665.....
.....566665.....
......5555......
.......55.......
.....555555.....
.......55.......
......5..5......
.6............6.
..66........66..
....66....66....
................
.44444444444444.
...4444444444...
................
""",
}


def push_and_pull(size=16):
    """Two halves of water that chase each other, for the last skill of the rhythm branch."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    upper, lower = np.hypot(dx, dy + 3.4), np.hypot(dx, dy - 3.4)
    light = ((dx < 0) | (upper < 3.4)) & (lower >= 3.4)
    image = blank(size, size)
    paint(image, r <= 7.4, RAMP[5])
    paint(image, (r <= 6.4) & light, RAMP[6])
    paint(image, (r <= 6.4) & ~light, RAMP[2])
    paint(image, upper < 1.2, RAMP[2])
    paint(image, lower < 1.2, RAMP[6])
    return image


# The skill tree of water: a pond at night seen from above, with lily pads, lotuses and the moon in it.
PAD_OUTLINE = (6, 26, 34)
PETAL_EDGE = (150, 58, 104)
PETALS = np.array([(255, 250, 246), (255, 226, 234), (250, 184, 208), (234, 132, 174)], dtype=float)


def lily_pad(size, shades, notch, core=0.0):
    """A round leaf with a cut in it. The shades are outline, dark, middle and rim. The core is a dark middle for an icon."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    away = np.degrees(np.abs(np.angle(np.exp(1j * (np.arctan2(dy, dx) - np.radians(notch))))))
    radius = size / 2 - 0.6
    leaf = (r <= radius) & ~((away < 15) & (r > size * 0.1))
    inner = (r <= radius - 1.2) & ~((away < 15 + 70 / np.maximum(r, 1)) & (r > size * 0.1))
    image = blank(size, size)
    paint(image, leaf, shades[0], 250)
    paint(image, inner, shades[2])
    turn = np.mod(np.degrees(np.arctan2(dy, dx)) - notch + 15, 30) - 15
    paint(image, inner & (np.abs(np.sin(np.radians(turn)) * r) < 0.55) & (r > 2), shades[1])
    paint(image, inner & (r > radius - 2.3), shades[3])
    paint(image, inner & (r > radius - 2.3) & (dx + dy > size * 0.12), shades[2])
    if core:
        paint(image, r <= core + 1, shades[1])
        paint(image, r <= core, (7, 28, 46))
    return image


def lotus(size, core, t=0.0):
    """A lotus from above, two rings of pointed petals around a dark middle. Light wanders around it."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    angle = np.arctan2(dy, dx)
    shine = 0.5 + 0.5 * np.cos(angle - TAU * t)
    image = blank(size, size)
    count = 8
    for ring, (reach, wide, pale) in enumerate(((size / 2 - 0.4, 0.165, 0.0), (size / 2 * 0.8, 0.135, 0.9))):
        for i in range(count):
            axis = TAU * (i + 0.5 * ring) / count + TAU / 16
            along = dx * np.cos(axis) + dy * np.sin(axis)
            across = np.abs(-dx * np.sin(axis) + dy * np.cos(axis))
            share = np.clip(along / reach, 0, 1)
            # Widest a bit past the middle, with a pointed tip.
            half = size * wide * np.sin(np.pi * share ** 1.25) ** 0.75
            petal = (along > 0) & (along < reach) & (across <= half)
            paint(image, petal, PETAL_EDGE)
            tone = np.clip(3.4 * share ** 1.5 - pale - 0.9 * shine, 0, 3)
            inside = petal & (across <= half - 0.9) & (along < reach - 1.1)
            image[inside, :3] = PETALS[np.round(tone).astype(int)][inside]
    if core:
        paint(image, r <= core + 1, (255, 214, 130))
        paint(image, r <= core, (12, 34, 66))
    else:
        paint(image, r <= size * 0.13, (255, 206, 110))
    return image


def firefly_ring_frame(t, size):
    """Three lights that circle a skill that can be learned."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    base = size / 2 - 2.6
    phase = np.mod(3 * np.arctan2(dy, dx) - TAU * t, TAU) / TAU
    image = blank(size, size)
    band = np.abs(r - base) <= 0.35 + 1.5 * phase ** 3
    for limit, color in ((0.0, (196, 132, 92)), (0.45, (250, 196, 116)), (0.8, (255, 246, 206))):
        paint(image, band & (phase >= limit), color)
    return image


def ripple(size):
    """A thin ring on the water, brighter on the side of the moon."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    image = blank(size, size)
    band = np.abs(r - (size / 2 - 1)) <= 0.55
    paint(image, band, (255, 255, 255), 130)
    paint(image, band & (dx < 0), (255, 255, 255), 255)
    return image


def caustics(size=128, cells=46, seed=5):
    """The net of light on the floor of a pond. All sides fit together."""
    random = np.random.default_rng(seed)
    x, y = grid(size, size)
    x = x + 3.0 * np.sin(TAU * y / size * 2)
    y = y + 3.0 * np.sin(TAU * x / size * 2)
    distances = []
    for cx, cy in random.uniform(0, size, (cells, 2)):
        dx = np.mod(x - cx + size / 2, size) - size / 2
        dy = np.mod(y - cy + size / 2, size) - size / 2
        distances.append(np.hypot(dx, dy))
    near = np.sort(np.array(distances), axis=0)
    gap = near[1] - near[0]
    image = blank(size, size)
    paint(image, gap < 1.7, (255, 255, 255), 90)
    paint(image, gap < 0.8, (255, 255, 255), 230)
    return image


def moon(size=112):
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    image = blank(size, size)
    paint(image, r <= size / 2 - 0.5, (150, 206, 232), 34)
    paint(image, r <= size / 2 - 6, (170, 216, 238), 62)
    disc = r <= size / 2 - 13
    paint(image, disc, (226, 240, 248))
    paint(image, disc & (np.hypot(dx + 5, dy + 5) > size / 2 - 17), (196, 220, 236))
    for cx, cy, radius in ((-16, -18, 9), (14, -24, 5), (20, 6, 10), (-24, 10, 6), (-4, 26, 8), (6, -6, 4)):
        paint(image, disc & (np.hypot(dx - cx, dy - cy) <= radius), (204, 225, 239))
        paint(image, disc & (np.hypot(dx - cx, dy - cy) <= radius) & (np.hypot(dx - cx - 1.4, dy - cy - 1.4) > radius), (182, 208, 228))
    return image


def pond_sprites():
    far = ((8, 30, 42), (14, 48, 54), (20, 62, 62), (30, 82, 76))
    near = (PAD_OUTLINE, (26, 92, 78), (42, 126, 92), (122, 196, 124))
    sprites = {}
    for suffix, size, core in (("", 30, 9.4), ("_big", 38, 10.6)):
        sprites[f"skill/node{suffix}"] = [lily_pad(size, far, -62, core)]
        sprites[f"skill/node_open{suffix}"] = [lily_pad(size, near, -62, core)]
        sprites[f"skill/node_full{suffix}"] = [lotus(size, core - 0.8, i / 24) for i in range(24)]
        sprites[f"skill/ring{suffix}"] = [firefly_ring_frame(i / 24, size + 8) for i in range(24)]
    shade = ((5, 24, 34), (16, 62, 62), (24, 82, 72), (48, 118, 92))
    for i, (size, notch) in enumerate(((56, 20), (40, 140), (26, -100))):
        sprites[f"skill/pad_{i}"] = [lily_pad(size, shade, notch)]
    sprites["skill/lotus"] = [lotus(26, 0)]
    sprites["skill/caustics"] = [caustics()]
    sprites["skill/moon"] = [moon()]
    for i, size in enumerate((10, 18, 28, 40, 54)):
        sprites[f"skill/ripple_{i}"] = [ripple(size)]
    for size in (3, 5, 7, 9):
        sprites[f"skill/puff_{size}"] = [puff(size)]
    return sprites


def puff(size):
    """A flat puff, white so that the screen can give it any shade of water."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    image = blank(size, size)
    inside = np.hypot(dx, dy) <= size / 2 + 0.1
    paint(image, inside, (255, 255, 255))
    paint(image, inside & (dx + dy > size * 0.32), (212, 222, 236))
    return image


# The skill tree of wind: whirls of cloud at dusk instead of bubbles.
CLOUD_TONES = np.array([(188, 216, 224), (200, 233, 226), (218, 242, 236), (237, 248, 246), (255, 255, 255)], dtype=float)


def turning(size, t, arms=3):
    """Radius, angle and where a pixel is in one of the arms that turn around the middle, 0 to 1."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    return r, angle, np.mod(arms * angle - 0.16 * arms * r - TAU * t, TAU) / TAU


def paint_cloud(image, mask, tone, alpha=255):
    index = np.clip(np.floor(tone), 0, len(CLOUD_TONES) - 1).astype(int)
    image[mask, :3] = CLOUD_TONES[index][mask]
    image[mask, 3] = alpha


def wind_node(size, is_open):
    """Calm air: three thin arcs around a dark middle. They are brighter once the way there is open."""
    r, _, phase = turning(size, 0.0)
    radius = size / 2 - 0.6
    image = blank(size, size)
    paint(image, r <= radius - 1.2, OUTLINE, 175)
    paint(image, r <= radius - 3.2, WIND_HOLLOW[0], 215)
    arc = (r <= radius - 0.4) & (r > radius - 0.9 - 2.0 * phase) & (phase > 0.24)
    if is_open:
        paint_cloud(image, arc, 0.4 + 3.4 * phase, 255)
    else:
        paint(image, arc, WIND_RAMP[1], 235)
    return image


def wind_node_full_frame(t, size):
    """A wreath of small clouds that turns around a skill. The middle stays dark for the icon."""
    x, y = grid(size, size)
    r, _, phase = turning(size, t)
    image = blank(size, size)
    inside = np.zeros((size, size), dtype=bool)
    tone = np.zeros((size, size))
    # Three times the same four balls, so that a third of a turn closes the loop. They leave room for the icon.
    for i in range(12):
        radius = size * (0.128, 0.1, 0.115, 0.09)[i % 4]
        angle = TAU * (i / 12 + t / 3)
        cx, cy = [size / 2 + (size / 2 - radius - 1.1) * part for part in (np.cos(angle), np.sin(angle))]
        d = np.hypot(x - cx, y - cy)
        ball = d <= radius
        light = 2.9 - 1.5 * ((x - cx) + (y - cy)) / radius
        tone = np.where(ball & ~inside, light, np.where(ball, np.maximum(tone, light), tone))
        inside |= ball
    paint(image, r <= size * 0.42, WIND_HOLLOW[0], 255)
    paint(image, (r <= size * 0.42) & (phase > 0.6), WIND_HOLLOW[1], 255)
    grown = inside.copy()
    for axis in (0, 1):
        for step in (-1, 1):
            grown |= np.roll(inside, step, axis=axis)
    paint(image, grown & (r > size * 0.36), OUTLINE, 150)
    paint_cloud(image, inside, tone, 255)
    return image


def wind_skill_ring_frame(t, size):
    """Three wisps that chase each other around a skill that can be learned."""
    r, _, phase = turning(size, t)
    base = size / 2 - 3.8
    image = blank(size, size)
    band = (r >= base) & (r <= base + 0.5 + 2.8 * phase ** 1.4) & (phase > 0.3)
    paint_tone(image, band, 3.9 + 2.9 * phase, 255)
    return image


def lumpy(size, lumps):
    """A small cloud of a few overlapping balls, white so that the screen can give it any tone."""
    x, y = grid(size, size)
    image = blank(size, size)
    inside = np.zeros((size, size), dtype=bool)
    lit = np.zeros((size, size), dtype=bool)
    for cx, cy, radius in lumps:
        d = np.hypot(x - cx * size, y - cy * size)
        inside |= d <= radius * size
        lit |= np.hypot(x - cx * size + 0.12 * size, y - cy * size + 0.14 * size) <= radius * size * 0.86
    paint(image, inside, (214, 224, 236))
    paint(image, inside & lit, (255, 255, 255))
    return image


def cloud_bank(image, tops, shades, wrap):
    """Paints everything below the tops of some balls, given as x, y and radius. The tops catch the light."""
    height, width = image.shape[:2]
    x, y = grid(width, height)
    surface = np.full((height, width), float(height))
    lean = np.zeros((height, width))
    for cx, cy, radius in tops:
        dx = x - cx
        if wrap:
            dx = np.mod(dx + width / 2, width) - width / 2
        top = np.where(np.abs(dx) < radius, cy - np.sqrt(np.maximum(radius ** 2 - dx ** 2, 0)), height)
        lean = np.where(top < surface, dx / radius, lean)
        surface = np.minimum(surface, top)
    # The side away from the light darkens sooner.
    depth = y - surface + 2.6 * np.maximum(lean, 0) ** 2
    inside = y >= surface
    for limit, tone in zip((999, 13, 6.5, 2.2), shades):
        lit = inside & (depth < limit)
        if limit < 5:
            lit &= lean < 0.45
        paint(image, lit, tone, 255)


def cloud(width, height, seed):
    """A flat cloud with a level bottom."""
    random = np.random.default_rng(seed)
    image = blank(width, height)
    tops = []
    for i in range(6):
        share = (i + 0.5) / 6
        radius = height * (0.2 + 0.36 * np.sin(np.pi * share) * random.uniform(0.7, 1.1))
        tops.append((width * (0.12 + 0.76 * share), height * 0.8 - radius * 0.55, radius))
    cloud_bank(image, tops, (WIND_RAMP[2], WIND_RAMP[2], WIND_RAMP[3], WIND_RAMP[4]), False)
    # Round ends and a level bottom.
    x, y = grid(width, height)
    keep = np.zeros((height, width), dtype=bool)
    for cx, cy, radius in tops:
        keep |= np.hypot(x - cx, y - cy) <= radius
    image[~keep | (y > height * 0.86)] = 0
    return image


def cloud_sea(width=256, height=56, seed=11):
    """The top of a sea of clouds, three banks behind each other. Its left and right ends fit together."""
    random = np.random.default_rng(seed)
    image = blank(width, height)
    banks = (((108, 104, 150), (128, 124, 168), (150, 146, 186), (196, 176, 190)),
             ((92, 88, 136), (132, 130, 174), (172, 172, 204), (240, 204, 170)),
             ((78, 74, 122), (122, 120, 166), (186, 188, 214), (255, 226, 184)))
    for row, shades in enumerate(banks):
        tops, at = [], random.uniform(0, 12)
        end = at + width - 9
        while at < end:
            radius = random.uniform(8, 19)
            tops.append((at, 17 + 13 * row + radius * random.uniform(0.35, 0.75), radius))
            at += radius * random.uniform(0.75, 1.15)
        cloud_bank(image, tops, shades, True)
    return image


def wind_skill_sprites():
    """The skill tree in the style of wind. Runs with the colors of wind already set."""
    sprites = {f"skill/wind_{name}": [pixel_icon(rows)] for name, rows in WIND_SKILLS.items()}
    for name, frames in sprites.items():
        assert frames[0].shape == (16, 16, 4), name
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/wind_node{suffix}"] = [wind_node(size, False)]
        sprites[f"skill/wind_node_open{suffix}"] = [wind_node(size, True)]
        sprites[f"skill/wind_node_full{suffix}"] = [wind_node_full_frame(i / 24, size) for i in range(24)]
        sprites[f"skill/wind_ring{suffix}"] = [wind_skill_ring_frame(i / 16, size + 8) for i in range(16)]
    puffs = {
        3: ((0.5, 0.5, 0.5),),
        5: ((0.42, 0.56, 0.4), (0.66, 0.42, 0.34)),
        7: ((0.4, 0.55, 0.4), (0.64, 0.4, 0.34), (0.66, 0.62, 0.32)),
        9: ((0.36, 0.56, 0.35), (0.56, 0.36, 0.34), (0.7, 0.58, 0.29), (0.5, 0.68, 0.31)),
        13: ((0.26, 0.56, 0.24), (0.46, 0.32, 0.29), (0.74, 0.46, 0.25), (0.62, 0.7, 0.26), (0.36, 0.74, 0.22)),
    }
    for size, lumps in puffs.items():
        sprites[f"skill/wind_puff_{size}"] = [lumpy(size, lumps)]
    for i, (width, height) in enumerate(((84, 30), (60, 22), (110, 32))):
        sprites[f"skill/wind_cloud_{i}"] = [cloud(width, height, 20 + i)]
    sprites["skill/wind_sea"] = [cloud_sea()]
    return sprites


def skill_sprites():
    sprites = {f"skill/{name}": [pixel_icon(rows)] for name, rows in SKILLS.items()}
    sprites["skill/perfect_rhythm"] = [push_and_pull()]
    for name, frames in sprites.items():
        assert frames[0].shape == (16, 16, 4), name
    sprites.update(pond_sprites())
    return sprites


def wind_sprites():
    """The same HUD for wind: other colors, and gusts in place of the water. It has no meter."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = WIND_RAMP, WIND_OUTLINE, WIND_HOLLOW, WIND_HOLLOW
    sprites = {
        "hud/wind_stream": [wind_stream_frame(i / 32) for i in range(32)],
        "hud/wind_bubble": [bubble()],
        "hud/wind_bubble_empty": [small_bubble()],
        "hud/wind_ring": [ring_frame(i / 16) for i in range(16)],
        "ability/homewind": [homewind_icon()],
        "ability/kite": [kite_icon()],
        "ability/wind_tunnel": [pixel_icon(WIND_TUNNEL)],
        "ability/whirlball": [whirlball_icon()],
        "ability/storm_eye": [storm_eye_icon()],
        "ability/balloon": [balloon_icon()],
        "ability/dead_air": [pixel_icon(DEAD_AIR)],
        "ability/pinball": [pixel_icon(PINBALL)],
        "ability/cloud_steps": [pixel_icon(CLOUD_STEPS)],
        "ability/vacuum": [pixel_icon(VACUUM)],
        "ability/tornado": [pixel_icon(TORNADO)],
        "ability/cloud_dragon": [pixel_icon(CLOUD_DRAGON)],
    }
    sprites.update(wind_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    return sprites


def coal(size, is_open):
    """A lump of charcoal. Within reach it glows from its cracks."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    edge = (size / 2 - 1.6) * (0.93 + 0.05 * np.sin(5 * angle + 0.6) + 0.035 * np.sin(9 * angle + 2))
    light = -(dx + dy) / (np.maximum(r, 0.01) * np.sqrt(2))
    image = blank(size, size)
    paint(image, r <= edge, (14, 9, 14), 255)
    body = r <= edge - 1.1
    noise = rising_noise(size, size, 64, 0, 5.5, 31)
    shades = np.array([(26, 19, 25), (38, 28, 34), (54, 41, 46), (78, 61, 64)])
    index = np.clip(np.floor(1.2 + 2.2 * (noise - 0.5) + 1.3 * light * r / edge), 0, 3).astype(int)
    image[body, :3] = shades[index][body]
    if is_open:
        crack = np.abs(np.sin(3 * angle + 1.8 * np.sin(r * 0.5) + 1.0)) < 0.85 / np.maximum(r * 0.32, 1)
        glow = body & (r > edge * 0.62)
        paint(image, glow & crack, FIRE_RAMP[4])
        rim = body & (r > edge - 2.4)
        image[rim, :3] = FIRE_RAMP[np.clip(np.floor(2.4 + 1.6 * noise), 2, 4).astype(int)][rim]
        paint(image, rim & crack, FIRE_RAMP[5])
    return image


def burning_frame(t, size):
    """A skill that has been learned: a dark heart in a wreath of flames that all strive upward."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2 - size * 0.06
    r = np.hypot(dx, dy)
    # Above the middle the flames reach further.
    stretched = np.hypot(dx * np.where(dy < 0, 1 + 0.018 * -dy, 1), dy * np.where(dy < 0, 0.8, 1.06))
    noise = rising_noise(size, size, 48, t, 5.2, 41)
    inner = size * 0.3
    reach = (stretched - inner) / (size * 0.47 - inner)
    heat = 1.12 - reach + 0.95 * (noise - 0.5) * np.clip(reach * 1.6 + 0.2, 0, 1.3)
    image = blank(size, size)
    flames = heat > 0.12
    paint_tone(image, flames, np.clip(1.2 + heat * 5.0, 1, 6), 255)
    paint(image, r <= inner + 0.6, RAMP[2])
    paint(image, r <= inner - 0.5, RAMP[0])
    paint(image, (r <= inner - 0.5) & (dy > inner * 0.35), RAMP[1])
    return image


def spark_ring_frame(t, size):
    """Sparks that chase each other around a skill that can be learned."""
    r, _, phase = turning(size, t)
    base = size / 2 - 3.8
    image = blank(size, size)
    band = (r >= base) & (r <= base + 0.4 + 3.0 * phase ** 1.8) & (phase > 0.25)
    paint_tone(image, band, 1.8 + 4.9 * phase, 255)
    return image


def flame_puff(size):
    """A small flame with a tip, white so that the screen can give it any heat."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    image = blank(size, size)
    if size < 7:
        inside = np.hypot(dx, dy) <= size / 2 + 0.1
    else:
        low = size * 0.62
        ball = np.hypot(dx, y - low) <= size - low + 0.15
        tip = (y <= low) & (np.abs(dx - 0.6 * np.sin(y * 0.9)) <= (size - low) * (y / low) ** 0.75 + 0.2)
        inside = ball | tip
    paint(image, inside, (255, 255, 255))
    paint(image, inside & (dx + dy > size * 0.34), (232, 214, 210))
    return image


def ridge(width=256, height=48, seed=3, trees=True):
    """Hills with pines against the glow, white so that the screen can give them any tone. The ends fit together."""
    x, y = grid(width, height)
    rng = np.random.default_rng(seed)
    top = 24 + 6 * np.sin(TAU * x[0] / width + seed) + 4 * np.sin(TAU * 3 * x[0] / width + 1.7 * seed)
    solid = y >= top
    if trees:
        for _ in range(38):
            place, tall = rng.integers(0, width), rng.integers(9, 19)
            root = top[place] + 2
            away = np.abs(np.mod(x - place + width / 2, width) - width / 2)
            up = root - y
            layer = np.mod(up, 4) / 4
            solid |= (up >= 0) & (up <= tall) & (away <= (tall - up) * 0.3 + 1.1 * (1 - layer))
    image = blank(width, height)
    paint(image, solid, (255, 255, 255))
    return image


def logs(width=150, height=34):
    """The heap of logs and embers at the bottom of the bonfire."""
    x, y = grid(width, height)
    image = blank(width, height)
    noise = rising_noise(width, height, 64, 0, 7, 12)
    heap = y > 13 + 13 * np.abs((x - width / 2) / (width / 2)) ** 1.5 + 4 * (noise - 0.5)
    heap &= np.abs(x - width / 2) < width * 0.46
    image[heap, :3] = FIRE_RAMP[np.clip(np.floor(5.4 * noise ** 1.3), 0, 5).astype(int)][heap]
    image[heap, 3] = 255
    for middle, low, tilt, long in ((34, 25, -0.26, 27), (116, 25, 0.26, 27), (58, 18, 0.34, 25), (94, 18, -0.34, 25), (75, 28, 0.0, 33)):
        along = (x - middle) * np.cos(tilt) + (y - low) * np.sin(tilt)
        across = -(x - middle) * np.sin(tilt) + (y - low) * np.cos(tilt)
        log = (np.abs(along) < long) & (np.abs(across) < 4.3)
        paint(image, log, (18, 11, 15))
        paint(image, log & (np.abs(across) < 3.3) & (np.abs(along) < long - 1), (44, 27, 28))
        paint(image, log & (across > -3.3) & (across < -1.6) & (np.abs(along) < long - 1), (82, 48, 40))
        paint(image, log & (np.abs(across - 0.6) < 0.6) & (np.sin(along * 0.8 + middle) > 0.15), FIRE_RAMP[3])
        paint(image, log & (np.abs(across - 1.8) < 0.6) & (np.sin(along * 0.55 + low) > 0.6), FIRE_RAMP[5])
    return image


def fire_skill_sprites():
    """The skill tree in the style of fire: charcoal, embers and a bonfire. Runs with the colors of fire already set."""
    sprites = {f"skill/fire_{name}": [pixel_icon(rows)] for name, rows in fire_icons.SKILLS.items()}
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/fire_node{suffix}"] = [coal(size, False)]
        sprites[f"skill/fire_node_open{suffix}"] = [coal(size, True)]
        sprites[f"skill/fire_node_full{suffix}"] = [burning_frame(i / 32, size) for i in range(32)]
        sprites[f"skill/fire_ring{suffix}"] = [spark_ring_frame(i / 16, size + 8) for i in range(16)]
    for size in (3, 5, 7, 9, 13, 19):
        sprites[f"skill/fire_puff_{size}"] = [flame_puff(size)]
    sprites["skill/fire_ridge_0"] = [ridge(seed=3)]
    sprites["skill/fire_ridge_1"] = [ridge(seed=8)]
    sprites["skill/fire_logs"] = [logs()]
    return sprites


def fire_sprites():
    """The HUD for fire. The orb shows how hot the player is."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    sprites = {}
    for kind, colors in (("fire", (FIRE_RAMP, FIRE_OUTLINE, FIRE_HOLLOW)),):
        RAMP, OUTLINE, HOLLOW = colors
        ORB_HOLLOW = HOLLOW
        sprites.update({
            f"hud/{kind}_stream": [fire_stream_frame(i / 32) for i in range(32)],
            f"hud/{kind}_bubble": [bubble()],
            f"hud/{kind}_bubble_empty": [small_bubble()],
            f"hud/{kind}_ring": [ring_frame(i / 16) for i in range(16)],
            f"hud/{kind}_orb_back": [orb_back()],
            f"hud/{kind}_orb_fill": [fire_orb_frame(i / 48) for i in range(48)],
            f"hud/{kind}_orb_glass": [orb_glass()],
        })
        icons = {f"ability/{name}": [pixel_icon(rows)] for name, rows in fire_icons.MOVES.items()}
        for name, frames in icons.items():
            assert frames[0].shape == (16, 16, 4), name
        sprites.update(icons)
        if kind == "fire":
            sprites.update(fire_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    for name in fire_icons.SKILLS:
        assert sprites[f"skill/fire_{name}"][0].shape == (16, 16, 4), name
    return sprites


def ground_noise(width, height, cell, seed):
    """Smooth noise from 0 to 1 that repeats in both directions, so that a tile fits next to itself."""
    rng = np.random.default_rng(seed)
    total = np.zeros((height, width))
    for octave, share in ((1, 0.6), (2, 0.4)):
        across, down = max(2, round(width / cell * octave)), max(2, round(height / cell * octave))
        points = rng.random((down, across))
        x, y = grid(width, height)
        u, v = x / width * across, y / height * down
        i, j = np.floor(u).astype(int) % across, np.floor(v).astype(int) % down
        fu, fv = u - np.floor(u), v - np.floor(v)
        fu, fv = fu * fu * (3 - 2 * fu), fv * fv * (3 - 2 * fv)
        i2, j2 = (i + 1) % across, (j + 1) % down
        total += share * ((points[j, i] * (1 - fu) + points[j, i2] * fu) * (1 - fv) + (points[j2, i] * (1 - fu) + points[j2, i2] * fu) * fv)
    return np.clip((total - 0.5) * 1.8 + 0.5, 0, 1)


def earth_stream_frame(t, width=200, height=22):
    """A bank of ground: grass on top, stones in it, and crumbs that roll along its edge."""
    x, y = grid(width, height)
    image = blank(width, height)
    end = np.clip((width - x) / 34, 0, 1) ** 0.6
    top = 7.5 + 1.3 * np.sin(TAU * x / 57) + 0.9 * np.sin(TAU * x / 23 + 1) + 14 * (1 - end)
    top = np.round(top)
    inside = y > top
    noise = ground_noise(width, height, 5, 2)
    paint_tone(image, inside, np.clip(3.3 - 1.5 * (y - top) / height + 2.4 * (noise - 0.5), 1, 4), 240)
    # Stones.
    rng = np.random.default_rng(8)
    for _ in range(15):
        cx, cy, radius = rng.uniform(6, width - 30), rng.uniform(13, 20), rng.uniform(1.6, 3.2)
        stone = inside & (np.hypot((x - cx) * 0.8, y - cy) <= radius)
        paint(image, stone, (118, 112, 108), 245)
        paint(image, stone & (x + y < cx + cy - 0.4), (160, 154, 146), 245)
    # The grass, in the colors of the ground.
    grass = inside & (y <= top + 2)
    paint(image, grass, (94, 140, 62), 250)
    paint(image, grass & (y <= top + 1), (138, 184, 84), 250)
    tufts = (np.floor(x).astype(int) * 7 % 11 < 4) & (y > top + 2) & (y <= top + 3.2)
    paint(image, tufts, (80, 120, 54), 245)
    # Crumbs hop over it. Each runs a whole number of its own steps in one loop.
    for i in range(9):
        place = (i * 22 + 22 * t) % (width - 26) + 4
        column = int(place)
        hop = 2.6 * abs(np.sin(TAU * t + i * 1.3))
        crumb = (np.abs(x - place) <= 0.9) & (np.abs(y - (top[0, column] - 0.6 - hop)) <= 0.9)
        paint(image, crumb, EARTH_RAMP[4 + i % 2], 255)
    grown = np.zeros_like(inside)
    grown[:-1] |= inside[1:]
    paint(image, grown & ~inside & (image[..., 3] == 0), OUTLINE, 150)
    return image


def rough_stone(size, is_open):
    """A stone as it lies in the ground. Within reach it has a crack through which something shines."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    edge = (size / 2 - 1.4) * (0.9 + 0.1 * np.abs(np.cos(3.5 * angle + 0.4)) ** 0.5 - 0.03 * np.sin(5 * angle))
    light = -(dx + dy) / (np.maximum(r, 0.01) * np.sqrt(2))
    image = blank(size, size)
    paint(image, r <= edge, (16, 11, 9), 255)
    body = r <= edge - 1.1
    noise = ground_noise(size, size, 5, 33)
    shades = np.array([(58, 53, 52), (80, 75, 73), (106, 100, 97), (136, 130, 124), (168, 162, 152)] if is_open
                      else [(38, 34, 34), (52, 48, 47), (68, 63, 62), (88, 82, 80), (108, 102, 98)])
    # Flat sides like a broken rock.
    side = np.round(light * 2.2) / 2.2
    index = np.clip(np.floor(1.9 + 1.5 * (noise - 0.5) + 1.6 * side * np.clip(r / edge * 1.5 - 0.3, 0, 1)), 0, 4).astype(int)
    image[body, :3] = shades[index][body]
    if is_open:
        rim = body & (r > edge - 2.2)
        paint(image, rim & (light > 0.1), (214, 178, 120))
        paint(image, rim & (light <= 0.1), (138, 104, 66))
        crack = body & (r > edge * 0.6) & (np.abs(np.sin(2.5 * angle + 0.7 * np.sin(r * 0.9))) < 0.09)
        paint(image, crack, (255, 226, 160))
    return image


def gem_frame(t, size, tones, sides):
    """A cut gem in a rim of stone, with flat faces and a light that wanders over them."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx) + (np.pi / sides if sides % 2 == 0 else np.pi / 2)
    # How far out a place lies in a shape with straight sides.
    part = TAU / sides
    face = np.floor(angle / part)
    out = r * np.cos(np.mod(angle, part) - part / 2) / np.cos(part / 2)
    edge = size / 2 - 1.2
    image = blank(size, size)
    paint(image, out <= edge * 0.99, (18, 12, 12), 255)
    middle = (face + 0.5) * part - (np.pi / sides if sides % 2 == 0 else np.pi / 2)
    shine = np.cos(middle + 2.35)
    wander = 0.5 + 0.5 * np.cos(middle - TAU * t)
    cut = out <= edge - 1.2
    tone = 1.55 + 1.35 * shine + 1.1 * wander ** 3
    index = np.clip(np.floor(tone), 0, 4).astype(int)
    image[cut, :3] = tones[index][cut]
    # The table in the middle is dark enough for the icon.
    table = out <= edge * 0.66
    paint(image, table, tones[0] * 0.62)
    paint(image, table & (dx + dy < -size * 0.16), tones[0] * 0.95)
    paint(image, (out <= edge * 0.66) & (out > edge * 0.66 - 1.0), tones[3])
    # A glint runs across once in a loop.
    glint = np.abs(dx + dy * 0.6 - (t * 3.2 - 1.1) * size) < 1.1
    paint(image, cut & ~table & glint, tones[4])
    corner = cut & (np.abs(np.mod(angle, part) - 0) < 0.05) & ~table
    paint(image, corner, tones[4])
    return image


def glint_ring_frame(t, size):
    """Splinters of light that chase each other around a stone that can be opened."""
    r, angle, phase = turning(size, t)
    base = size / 2 - 3.6
    image = blank(size, size)
    band = (r >= base) & (r <= base + 0.6 + 2.6 * phase ** 1.6) & (phase > 0.3) & (np.mod(np.floor(angle / TAU * 28), 2) == 0)
    paint_tone(image, band, 2.6 + 4.2 * phase, 255)
    return image


def shard(size):
    """A splinter with one light and one dark side, so that the screen can give it any color."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    image = blank(size, size)
    if size < 5:
        paint(image, np.abs(dx) + np.abs(dy) <= size / 2 + 0.1, (255, 255, 255))
        return image
    inside = np.abs(dx) * 1.25 + np.abs(dy) * 0.98 <= size / 2 + 0.1
    paint(image, inside, (196, 190, 206))
    paint(image, inside & (dx < 0.3), (255, 255, 255))
    paint(image, inside & (dy > np.abs(dx) * 0.6 + size * 0.12), (158, 150, 170))
    return image


def crystals(tones, small):
    """A group of crystals that grows out of the rock."""
    x, y = grid(24, 24)
    image = blank(24, 24)
    points = ((12, 21, -0.5, 9, 2.0), (12, 21, 0.55, 8, 1.9), (12, 21, 0.05, 13, 2.4)) if small else (
        (12, 22, -0.95, 10, 1.9), (12, 22, 0.9, 11, 2.1), (12, 22, -0.42, 15, 2.6), (12, 22, 0.4, 14, 2.4), (12, 22, 0.0, 19, 3.0))
    for cx, cy, tilt, tall, wide in points:
        up = (x - cx) * np.sin(tilt) - (y - cy) * np.cos(tilt)
        side = (x - cx) * np.cos(tilt) + (y - cy) * np.sin(tilt)
        width = np.where(up > tall - 4, wide * (tall - up) / 4, wide)
        body = (up >= 0) & (up <= tall) & (np.abs(side) <= width)
        outline = (up >= -1) & (up <= tall + 1) & (np.abs(side) <= width + 1) & ~body
        paint(image, outline, tones[0] * 0.4, 255)
        paint(image, body, tones[1])
        paint(image, body & (side < 0.1), tones[2])
        paint(image, body & (side < -wide * 0.45), tones[3])
        paint(image, body & (up > tall - 3.4) & (side < 0.4), tones[4])
    foot = (np.hypot((x - 12) * 0.6, y - 22.5) <= 3.6) & (y < 24)
    paint(image, foot, (54, 48, 48))
    paint(image, foot & (y < 21.5), (84, 77, 75))
    return image


def ground_tile(shades, seed, cell, stones, size=64):
    """One kind of ground. Large flat pieces, a few cracks and stones, and no seam."""
    x, y = grid(size, size)
    image = blank(size, size)
    large, fine = ground_noise(size, size, cell, seed), ground_noise(size, size, 3.4, seed + 1)
    index = np.clip(np.floor(1.5 + 2.6 * (large - 0.5) + 1.2 * (fine - 0.5)), 0, len(shades) - 1).astype(int)
    image[..., :3] = np.array(shades)[index]
    image[..., 3] = 255
    rng = np.random.default_rng(seed + 2)
    for _ in range(stones):
        cx, cy, radius, flat = rng.uniform(0, size), rng.uniform(0, size), rng.uniform(2, 5), rng.uniform(1.1, 1.8)
        dx = np.mod(x - cx + size / 2, size) - size / 2
        dy = np.mod(y - cy + size / 2, size) - size / 2
        r = np.hypot(dx / flat, dy)
        paint(image, (r <= radius) & (r > radius - 1), np.array(shades[0]) * 0.72)
        paint(image, r <= radius - 1, shades[-1])
        paint(image, (r <= radius - 1) & (dx + dy > 0.4), shades[-2])
    return image


def ragged_edge(width, height, seed, fill, low, high):
    """The teeth of one kind of ground in the next one."""
    x, y = grid(width, height)
    image = blank(width, height)
    noise = ground_noise(width, height, 9, seed)[0]
    line = np.round(height * 0.3 + (height * 0.55) * noise)
    inside = y <= line
    image[inside, :3] = fill[:height, :width, :3][inside]
    image[inside, 3] = 255
    paint(image, inside & (y > line - 1), low)
    paint(image, inside & (y > line - 2) & (y <= line - 1), high)
    return image


def grass_edge(width=256, height=18):
    """The grass on top, with blades above and roots below. The ends fit together."""
    x, y = grid(width, height)
    image = blank(width, height)
    noise = ground_noise(width, height, 6, 51)[0]
    column = np.floor(x).astype(int)
    blades = 6 - np.array([0, 2, 1, 3, 1, 0, 2, 4, 1, 2, 0, 3, 1])[column * 5 % 13]
    low = np.round(10 + 5 * noise)
    inside = (y > blades) & (y <= low)
    paint(image, inside, (92, 138, 58))
    paint(image, inside & (y <= blades + 2), (142, 190, 86))
    paint(image, inside & (y > low - 2), (62, 98, 44))
    paint(image, (y > low) & (y <= low + 1), (38, 26, 20), 200)
    return image


def earth_skill_sprites():
    """The skill tree in the style of earth: stones and gems in a cut through the ground. Runs with the colors of earth already set."""
    sprites = {f"skill/earth_{name}": [pixel_icon(rows)] for name, rows in earth_icons.SKILLS.items()}
    shapes = {"root": 8, "amber": 6, "emerald": 8, "amethyst": 5}
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/earth_node{suffix}"] = [rough_stone(size, False)]
        sprites[f"skill/earth_node_open{suffix}"] = [rough_stone(size, True)]
        sprites[f"skill/earth_ring{suffix}"] = [glint_ring_frame(i / 16, size + 8) for i in range(16)]
        for name, tones in GEMS.items():
            if name != "root" or suffix:
                sprites[f"skill/earth_node_full_{name}{suffix}"] = [gem_frame(i / 40, size, tones, shapes[name]) for i in range(40)]
    for size in (3, 5, 7, 9, 13):
        sprites[f"skill/earth_puff_{size}"] = [shard(size)]
    sprites["skill/earth_puff_19"] = [lumpy(19, ((0.5, 0.5, 0.48),))]
    for name in ("amber", "emerald", "amethyst"):
        sprites[f"skill/earth_cluster_{name}"] = [crystals(GEMS[name], False)]
        sprites[f"skill/earth_cluster_{name}_small"] = [crystals(GEMS[name], True)]
    dirt = ground_tile([(58, 40, 29), (72, 51, 36), (86, 62, 44), (102, 75, 54)], 61, 9, 5)
    stone = ground_tile([(56, 53, 54), (66, 63, 64), (77, 74, 74), (90, 87, 85)], 71, 13, 4)
    deep = ground_tile([(25, 24, 31), (31, 30, 38), (38, 37, 46), (47, 46, 56)], 81, 15, 3)
    sprites.update({"skill/earth_dirt": [dirt], "skill/earth_stone": [stone], "skill/earth_deep": [deep], "skill/earth_grass": [grass_edge()]})
    sprites["skill/earth_stone_edge"] = [ragged_edge(256, 18, 62, np.tile(dirt, (1, 4, 1)), (34, 23, 17), (92, 67, 48))]
    sprites["skill/earth_deep_edge"] = [ragged_edge(256, 18, 72, np.tile(stone, (1, 4, 1)), (22, 21, 24), (84, 81, 80))]
    return sprites


def earth_sprites():
    """The HUD for earth. The orb shows the ground under the player, which the game draws itself."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = EARTH_RAMP, EARTH_OUTLINE, EARTH_HOLLOW, EARTH_HOLLOW
    sprites = {
        "hud/earth_stream": [earth_stream_frame(i / 32) for i in range(32)],
        "hud/earth_bubble": [bubble()],
        "hud/earth_bubble_empty": [small_bubble()],
        "hud/earth_ring": [ring_frame(i / 16) for i in range(16)],
        "hud/earth_orb_back": [orb_back()],
        "hud/earth_orb_glass": [orb_glass()],
    }
    sprites.update({f"ability/{name}": [pixel_icon(rows)] for name, rows in earth_icons.MOVES.items()})
    sprites.update(earth_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    for name, icon in [*((f"ability/{name}", name) for name in earth_icons.MOVES), *((f"skill/earth_{name}", name) for name in earth_icons.SKILLS)]:
        assert sprites[name][0].shape == (16, 16, 4), icon
    return sprites


def blood_stream_frame(t, width=200, height=22):
    """A thick, slow band with drips that grow out of its lower edge and run back up."""
    x, y = grid(width, height)
    image = blank(width, height)
    end = np.sqrt(np.clip((width - x) / 26, 0, 1))
    top = 4.6 + 0.9 * np.sin(TAU * (x / 100 - t)) + 0.4 * np.sin(TAU * (x / 40 + t)) + 3.0 * (1 - end)
    drips = np.zeros((height, width))
    for i in range(17):
        middle = 6 + i * 11.4 + 3 * np.sin(i * 2.3)
        long = 2.4 + 3.6 * (0.5 + 0.5 * np.sin(TAU * (t + 0.381 * i)))
        near = np.clip(1 - np.abs(x - middle) / (2.0 + 0.6 * (i % 3)), 0, 1)
        drips = np.maximum(drips, long * np.sqrt(near))
    bottom = 12.6 + 0.8 * np.sin(TAU * (x / 67 - t) + 1.0) + drips
    bottom = top + (bottom - top) * end
    inside = (y > top) & (y < bottom)
    depth = (y - top) / np.maximum(bottom - top, 0.01)
    slow = np.sin(TAU * (x / 50 - t) + 3.0 * depth + 1.2 * np.sin(TAU * (x / 100 + t)))
    paint_tone(image, inside, np.clip(3.6 - 2.2 * depth + 0.7 * slow, 1, 4.9), 238)
    paint(image, inside & (y < top + 1.2), RAMP[4], 250)
    paint(image, inside & (y > top + 1.4) & (y < top + 2.6) & (np.sin(TAU * (x / 40 - t)) > 0.45), RAMP[6], 245)
    paint(image, inside & (y > bottom - 1.1), RAMP[1], 245)
    grown = np.zeros_like(inside)
    grown[1:] |= inside[:-1]
    grown[:-1] |= inside[1:]
    paint(image, grown & ~inside, OUTLINE, 170)
    return image


def blood_sprites():
    """The HUD for blood, the sub bending of water. The orb still shows the water that is left."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = BLOOD_RAMP, BLOOD_OUTLINE, BLOOD_HOLLOW, BLOOD_HOLLOW
    sprites = {
        "hud/blood_stream": [blood_stream_frame(i / 32) for i in range(32)],
        "hud/blood_bubble": [bubble()],
        "hud/blood_bubble_empty": [small_bubble()],
        "hud/blood_ring": [ring_frame(i / 16) for i in range(16)],
        "hud/blood_orb_back": [orb_back()],
        "hud/blood_orb_fill": [orb_water_frame(i / 48) for i in range(48)],
        "hud/blood_orb_glass": [orb_glass()],
    }
    sprites.update({f"ability/{name}": [pixel_icon(rows)] for name, rows in blood_icons.MOVES.items()})
    sprites.update(blood_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    for name in blood_icons.MOVES:
        assert sprites[f"ability/{name}"][0].shape == (16, 16, 4), name
    return sprites


def drop_mask(size, grow=0.0):
    """A hanging drop: a ball with a tip above it."""
    x, y = grid(size, size)
    dx, low = x - size / 2, size * 0.56
    radius = size * 0.4 + grow
    ball = np.hypot(dx, y - low) <= radius
    up = np.clip((low - y) / (size * 0.56 + grow), 0, 1)
    tip = (y <= low) & (y >= -grow) & (np.abs(dx) <= radius * np.sqrt(np.clip(1 - up ** 1.5, 0, 1)) * (1 - 0.35 * up))
    return ball | tip


def blood_node(size, is_open):
    """A drop of dried blood. Within reach it is wet again along its rim."""
    x, y = grid(size, size)
    image = blank(size, size)
    paint(image, drop_mask(size, 1.0), (14, 2, 7), 255)
    body = drop_mask(size, -0.6)
    paint(image, body, (40, 10, 17) if not is_open else (62, 9, 20))
    rim = body & ~drop_mask(size, -2.4)
    paint(image, rim, (66, 22, 29) if not is_open else BLOOD_RAMP[3])
    paint(image, rim & (x + y < size * 0.92), (96, 40, 45) if not is_open else BLOOD_RAMP[5])
    return image


def blood_node_full_frame(t, size):
    """A full drop. The blood in it turns slowly, and a light lies on it."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size * 0.56
    image = blank(size, size)
    paint(image, drop_mask(size, 1.0), (26, 2, 9), 255)
    body = drop_mask(size, -0.4)
    r = np.hypot(dx, dy) / (size * 0.4)
    swirl = np.sin(2 * np.arctan2(dy, dx) + 4.0 * r - TAU * t) * np.clip(r, 0, 1)
    paint_tone(image, body, np.clip(3.4 - 1.1 * (dx + dy) / (size * 0.4) + 0.8 * swirl, 1, 5.4))
    paint(image, r <= 0.72, RAMP[1])
    paint(image, (r <= 0.72) & (dy > size * 0.1), RAMP[2])
    paint(image, (np.hypot(dx + size * 0.22, dy + size * 0.2) <= size * 0.05), RAMP[6])
    paint(image, (np.hypot(dx - size * 0.24, dy - size * 0.2) <= size * 0.035), RAMP[5])
    return image


def blood_ring_frame(t, size):
    """Drops that run around a skill that can be learned."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    image = blank(size, size)
    base = size / 2 - 2.4
    for i in range(6):
        angle = TAU * (i + t) / 6
        for back, radius, tone in ((0.0, 1.7, 5), (0.13, 1.3, 4), (0.24, 0.9, 3)):
            paint(image, np.hypot(dx - base * np.cos(angle - back), dy - base * np.sin(angle - back)) <= radius, RAMP[tone])
    return image


def red_moon(size=168):
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    edge = size * 0.36
    image = blank(size, size)
    for grow, alpha in ((1.36, 26), (1.22, 44), (1.1, 70)):
        paint(image, r <= edge * grow, (190, 30, 40), alpha)
    disc = r <= edge
    noise = ground_noise(size, size, 21, 4) * 0.65 + ground_noise(size, size, 12, 9) * 0.35
    light = -(dx * 0.6 + dy) / edge
    tone = np.clip(np.floor(2.9 + 1.0 * light + 3.2 * (noise - 0.5)), 0, 5).astype(int)
    shades = np.array([(96, 10, 22), (124, 15, 27), (154, 22, 33), (184, 33, 40), (212, 52, 50), (234, 84, 70)])
    image[disc, :3] = shades[tone][disc]
    image[disc, 3] = 255
    for cx, cy, radius in ((-20, -22, 10), (17, -30, 6), (25, 9, 12), (-31, 13, 7), (-5, 33, 9), (7, -8, 5), (36, -14, 4)):
        away = np.hypot(dx - cx, dy - cy)
        paint(image, disc & (away <= radius), shades[1])
        paint(image, disc & (away <= radius) & (np.hypot(dx - cx - 1.6, dy - cy - 1.6) > radius), shades[0])
        paint(image, disc & (away > radius) & (away <= radius + 1.4) & (dx - cx + dy - cy > 0), shades[4])
    return image


def blood_skill_sprites():
    """The skill tree of blood: drops on a tree of veins before a red moon. Runs with the colors of blood already set."""
    sprites = {f"skill/blood_{name}": [pixel_icon(rows)] for name, rows in blood_icons.SKILLS.items()}
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/blood_node{suffix}"] = [blood_node(size, False)]
        sprites[f"skill/blood_node_open{suffix}"] = [blood_node(size, True)]
        sprites[f"skill/blood_node_full{suffix}"] = [blood_node_full_frame(i / 32, size) for i in range(32)]
        sprites[f"skill/blood_ring{suffix}"] = [blood_ring_frame(i / 16, size + 8) for i in range(16)]
    for size in (3, 5, 7, 9):
        sprites[f"skill/blood_puff_{size}"] = [puff(size)]
    sprites["skill/blood_moon"] = [red_moon()]
    sprites["skill/blood_hill"] = [ridge(seed=5, trees=False)]
    return sprites


def zigzag(width, seed, step=9, low=5.0, high=17.0):
    """The height of a jagged line in every column. It begins and ends in the middle."""
    rng = np.random.default_rng(seed)
    corners = np.arange(0, width + step, step)
    heights = rng.uniform(low, high, len(corners))
    heights[0] = heights[-1] = (low + high) / 2
    return np.interp(np.arange(width) + 0.5, corners, heights)


def lightning_stream_frame(i, count=32, width=200, height=22):
    """A long storm cloud. A bolt runs through it and takes another way every few frames."""
    x, y = grid(width, height)
    t = i / count
    image = blank(width, height)
    end = np.sqrt(np.clip((width - x) / 26, 0, 1))
    lumps = np.zeros((height, width), dtype=bool)
    for k in range(27):
        middle = k * 8 + 2.0 * np.sin(k * 2.1)
        radius = (5.6 + 1.7 * np.sin(k * 1.7) + 0.5 * np.sin(TAU * (t + k * 0.37))) * end[0, min(width - 1, max(0, int(middle)))]
        lumps |= np.hypot(x - middle, y - 11.4 - 1.4 * np.sin(k * 1.3)) <= radius
    noise = rising_noise(width, height, 64, 0, 7, 77)
    tone = 1.9 - 0.13 * (y - 11) + 1.5 * (noise - 0.5)
    paint_tone(image, lumps, np.clip(tone, 0, 2.6), 236)
    moment = i // 4
    line = zigzag(width, moment * 7 + 1)
    # Only pieces of it are lit, and they race to the right.
    lit = np.sin(TAU * (x[0] / 100 - 2 * t)) > -0.35
    gap = np.abs(y - line[None, :])
    slope = np.abs(np.gradient(line))[None, :] * 0.5
    paint(image, lumps & lit[None, :] & (gap <= 1.7 + slope), RAMP[3], 250)
    paint(image, lumps & lit[None, :] & (gap <= 0.6 + slope), RAMP[6], 255)
    grown = np.zeros_like(lumps)
    grown[1:] |= lumps[:-1]
    grown[:-1] |= lumps[1:]
    paint(image, grown & ~lumps, OUTLINE, 180)
    return image


def plasma(size, i, count, radius, arms, seed):
    """Arcs from the middle of a globe to its wall. They creep around and tremble."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    glow, core = np.zeros((size, size), dtype=bool), np.zeros((size, size), dtype=bool)
    rng = np.random.default_rng(seed + i // 2)
    for arm in range(arms):
        angle = TAU * (arm / arms + i / count / arms)
        steps = np.linspace(0, 1, 26)
        wobble = np.interp(steps, np.linspace(0, 1, 6), np.concatenate(([0], rng.uniform(-0.4, 0.4, 5))))
        for share, turn in zip(steps, wobble):
            px, py = share * radius * np.cos(angle + turn), share * radius * np.sin(angle + turn)
            near = np.hypot(dx - px, dy - py)
            glow |= near <= 1.35
            core |= near <= 0.62
    return glow, core


def lightning_node(size, is_open):
    """A globe of dark glass. Within reach its rim is charged."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    edge = size / 2 - 1.2
    image = blank(size, size)
    paint(image, r <= edge + 0.6, LIGHTNING_OUTLINE, 255)
    paint(image, r <= edge - 0.6, (24, 26, 54) if not is_open else (30, 32, 78))
    paint(image, (r <= edge - 0.6) & (dx + dy > size * 0.28), (17, 18, 40) if not is_open else (22, 23, 58))
    rim = (r <= edge - 0.6) & (r > edge - 2.2)
    paint(image, rim, (50, 54, 94) if not is_open else RAMP[3])
    paint(image, rim & (dx + dy < -size * 0.2), (84, 90, 138) if not is_open else RAMP[5])
    return image


def lightning_node_full_frame(i, count, size):
    """A globe full of plasma."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    edge = size / 2 - 1.2
    image = blank(size, size)
    paint(image, r <= edge + 0.8, LIGHTNING_OUTLINE, 255)
    paint(image, r <= edge - 0.4, (44, 42, 128))
    glow, core = plasma(size, i, count, edge - 1.5, 7, 400 + size)
    inside = r <= edge - 0.6
    paint(image, inside & glow, RAMP[3])
    paint(image, inside & core, RAMP[6])
    rim = (r <= edge - 0.4) & (r > edge - 1.8)
    paint(image, rim, RAMP[4])
    paint(image, rim & (dx + dy < -size * 0.12), RAMP[6])
    # Room for the icon.
    paint(image, r <= size * 0.285, (20, 20, 58))
    return image


def lightning_ring_frame(i, size):
    """A jagged ring around a skill that can be learned."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.mod(np.arctan2(dy, dx), TAU)
    rng = np.random.default_rng(900 + size + i // 2)
    corners = rng.uniform(-1.5, 1.5, 19)
    corners[-1] = corners[0]
    base = size / 2 - 2.6 + np.interp(angle, np.linspace(0, TAU, 19), corners)
    image = blank(size, size)
    paint(image, np.abs(r - base) <= 1.25, RAMP[3])
    paint(image, np.abs(r - base) <= 0.62, RAMP[6])
    return image


def lightning_skill_sprites():
    """The skill tree of lightning: globes of plasma in a thunderstorm. Runs with the colors of lightning already set."""
    sprites = {f"skill/lightning_{name}": [pixel_icon(rows)] for name, rows in lightning_icons.SKILLS.items()}
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/lightning_node{suffix}"] = [lightning_node(size, False)]
        sprites[f"skill/lightning_node_open{suffix}"] = [lightning_node(size, True)]
        sprites[f"skill/lightning_node_full{suffix}"] = [lightning_node_full_frame(i, 32, size) for i in range(32)]
        sprites[f"skill/lightning_ring{suffix}"] = [lightning_ring_frame(i, size + 8) for i in range(16)]
    for size in (3, 19, 27, 35):
        sprites[f"skill/lightning_puff_{size}"] = [puff(size)]
    sprites["skill/lightning_ridge_0"] = [ridge(seed=12, trees=False)]
    sprites["skill/lightning_ridge_1"] = [ridge(seed=21)]
    return sprites


def lightning_sprites():
    """The HUD for lightning, the sub bending of fire. The orb still shows the heat."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = LIGHTNING_RAMP, LIGHTNING_OUTLINE, LIGHTNING_HOLLOW, LIGHTNING_HOLLOW
    sprites = {
        "hud/lightning_stream": [lightning_stream_frame(i) for i in range(32)],
        "hud/lightning_bubble": [bubble()],
        "hud/lightning_bubble_empty": [small_bubble()],
        "hud/lightning_ring": [ring_frame(i / 16) for i in range(16)],
        "hud/lightning_orb_back": [orb_back()],
        "hud/lightning_orb_fill": [fire_orb_frame(i / 48) for i in range(48)],
        "hud/lightning_orb_glass": [orb_glass()],
    }
    sprites.update({f"ability/{name}": [pixel_icon(rows)] for name, rows in lightning_icons.MOVES.items()})
    sprites.update(lightning_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    return sprites


def sound_stream_frame(t, width=200, height=22):
    """The bars of an equalizer. The wave of a sound runs through them to the right."""
    x, y = grid(width, height)
    image = blank(width, height)
    end = np.sqrt(np.clip((width - x) / 34, 0, 1))
    # All pixels of a bar ask for its middle, so that its top is flat.
    bar = np.floor(x / 4) * 4 + 2
    loud = 0.5 + 0.5 * np.sin(TAU * (bar / 100 - 2 * t))
    jump = np.abs(np.sin(TAU * (bar / 25 - 3 * t)) * 0.6 + np.sin(TAU * (bar / 14.3 + 2 * t) + 1.1) * 0.4)
    half = np.round((2.2 + 7.6 * (0.3 + 0.7 * loud) * jump) * end)
    gap = np.abs(y - 11)
    solid = (gap <= half) & (x % 4 < 3)
    paint_tone(image, solid, np.clip(1.6 + 3.4 * gap / 9.5 + 0.5 * loud, 0, 4.9), 240)
    paint(image, solid & (gap > half - 1), RAMP[6], 250)
    grown = np.zeros_like(solid)
    grown[1:] |= solid[:-1]
    grown[:-1] |= solid[1:]
    grown[:, 1:] |= solid[:, :-1]
    grown[:, :-1] |= solid[:, 1:]
    paint(image, grown & ~solid, OUTLINE, 190)
    # The line on which they stand.
    paint(image, (gap <= 0.6) & (end > 0.2), RAMP[5], 235)
    return image


def sound_node(size, is_open):
    """A small gong. Within reach its rim shines."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    edge = size / 2 - 1.2
    image = blank(size, size)
    paint(image, r <= edge + 0.6, SOUND_OUTLINE)
    paint(image, r <= edge - 0.6, (44, 30, 72) if not is_open else (66, 32, 104))
    paint(image, (r <= edge - 0.6) & (dx + dy > size * 0.28), (33, 21, 56) if not is_open else (50, 23, 82))
    paint(image, np.abs(r - edge * 0.72) <= 0.55, (62, 46, 96) if not is_open else RAMP[2])
    rim = (r <= edge - 0.6) & (r > edge - 2.2)
    paint(image, rim, (86, 66, 122) if not is_open else RAMP[3])
    paint(image, rim & (dx + dy < -size * 0.2), (128, 106, 168) if not is_open else RAMP[5])
    return image


def sound_node_full_frame(t, size):
    """A gong that rings: waves run from its middle to a golden rim."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    edge = size / 2 - 1.2
    image = blank(size, size)
    paint(image, r <= edge + 0.8, SOUND_OUTLINE)
    wave = np.sin(TAU * (r / 5.2 - 2 * t) + 0.5 * np.sin(6 * angle + TAU * t))
    paint_tone(image, r <= edge - 0.4, np.clip(2.6 + 1.5 * wave - 0.05 * (dx + dy), 1, 4.9))
    rim = (r <= edge - 0.4) & (r > edge - 2.4)
    paint(image, rim, (226, 150, 48))
    paint(image, rim & (dx + dy < -size * 0.12), (255, 226, 138))
    paint(image, rim & (dx + dy > size * 0.42), (158, 84, 34))
    # Room for the icon.
    paint(image, r <= size * 0.285, (42, 15, 74))
    return image


def sound_ring_frame(t, size):
    """A trembling line around a skill that can be learned."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    base = size / 2 - 2.8 + 1.1 * np.sin(10 * angle + TAU * t) * np.sin(3 * angle - TAU * t)
    image = blank(size, size)
    paint(image, np.abs(r - base) <= 1.25, RAMP[3])
    paint(image, np.abs(r - base) <= 0.62, RAMP[6])
    return image


def sound_skill_sprites():
    """The skill tree of sound: gongs on the strings of a lyre. Runs with the colors of sound already set."""
    sprites = {f"skill/sound_{name}": [pixel_icon(rows)] for name, rows in sound_icons.SKILLS.items()}
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/sound_node{suffix}"] = [sound_node(size, False)]
        sprites[f"skill/sound_node_open{suffix}"] = [sound_node(size, True)]
        sprites[f"skill/sound_node_full{suffix}"] = [sound_node_full_frame(i / 32, size) for i in range(32)]
        sprites[f"skill/sound_ring{suffix}"] = [sound_ring_frame(i / 16, size + 8) for i in range(16)]
    for size in (3, 5, 11, 15):
        sprites[f"skill/sound_puff_{size}"] = [puff(size)]
    for i, shape in enumerate(SOUND_SHAPES[1:4]):
        image = blank(8, 8)
        paint(image, np.array([[kind == "#" for kind in row] for row in shape.split()]), (255, 255, 255))
        sprites[f"skill/sound_note_{i}"] = [image]
    return sprites


def sound_sprites():
    """The HUD for sound, the sub bending of wind. Like wind it has no orb."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = SOUND_RAMP, SOUND_OUTLINE, SOUND_HOLLOW, SOUND_HOLLOW
    sprites = {
        "hud/sound_stream": [sound_stream_frame(i / 32) for i in range(32)],
        "hud/sound_bubble": [bubble()],
        "hud/sound_bubble_empty": [small_bubble()],
        "hud/sound_ring": [ring_frame(i / 16) for i in range(16)],
    }
    sprites.update({f"ability/{name}": [pixel_icon(rows)] for name, rows in sound_icons.MOVES.items()})
    sprites.update(sound_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    return sprites


def lava_noise(x, y, seed=0):
    """Smooth patches from 0 to 1."""
    fx, fy = np.floor(x), np.floor(y)
    sx, sy = x - fx, y - fy
    sx, sy = sx * sx * (3 - 2 * sx), sy * sy * (3 - 2 * sy)

    def at(ox, oy):
        return np.sin((fx + ox) * 127.1 + (fy + oy) * 311.7 + seed * 74.7) * 43758.5453 % 1.0

    return (at(0, 0) * (1 - sx) + at(1, 0) * sx) * (1 - sy) + (at(0, 1) * (1 - sx) + at(1, 1) * sx) * sy


def lava_stream_frame(t, width=200, height=22):
    """A river of lava. Black plates swim along with it, and its middle is the hottest."""
    x, y = grid(width, height)
    image = blank(width, height)
    bank = 6.4 + 1.1 * np.sin(np.floor(x / 2) * 0.31) + 0.7 * np.sin(np.floor(x / 2) * 0.83 + 1)
    half = np.minimum(bank, (width - 1 - x) * 0.4)
    gap = np.abs(y - 11 - 0.8 * np.sin(x * 0.05))
    solid = gap <= half
    # The pattern repeats every 50 pixels, so that it can move along without a seam.
    run = (x - 50 * t) % 50 / 50 * TAU
    swirl = lava_noise(4 + 1.2 * np.cos(run), y * 0.3 + 1.2 * np.sin(run) + 9, 3)
    paint_tone(image, solid, np.clip(6.0 - 3.6 * gap / np.maximum(half, 1) - 1.6 * swirl + 0.4, 1, 6), 255)
    plate = solid & (gap > 1) & (lava_noise(20 + 2.4 * np.cos(run), y * 0.4 + 2.4 * np.sin(run) + 30, 7) > 0.66)
    grown = np.zeros_like(plate)
    for oy, ox in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        grown |= np.roll(plate, (oy, ox), (0, 1))
    paint(image, grown & solid, RAMP[2])
    paint(image, plate, (46, 24, 30))
    edge = np.zeros_like(solid)
    for oy, ox in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        edge |= np.roll(solid, (oy, ox), (0, 1))
    edge[:, 0] &= solid[:, 0]
    edge[:, -1] = False
    paint(image, edge & ~solid, OUTLINE, 220)
    return image


def lava_rock(size, seed):
    """How far a pixel is from the middle of a rough stone, 1 at its edge, and how much light it gets."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    angle = np.arctan2(dy, dx)
    corner = np.floor((angle + np.pi) / TAU * 9)
    reach = (size / 2 - 1.2) * (0.92 + 0.08 * np.sin(corner * 2.4 + seed) + 0.03 * np.sin(angle * 5 + seed))
    return np.hypot(dx, dy) / reach, (-dx - dy) / size


def lava_cracks(size, seed):
    """Lines where the borders of irregular plates are. 0 is right on one."""
    x, y = grid(size, size)
    rng = np.random.default_rng(seed)
    points = [(size / 2 + size * 0.36 * np.cos(a + rng.uniform(-0.3, 0.3)), size / 2 + size * 0.36 * np.sin(a + rng.uniform(-0.3, 0.3))) for a in np.arange(6) * TAU / 6]
    points.append((size / 2 + rng.uniform(-1, 1), size / 2 + rng.uniform(-1, 1)))
    far = np.sort(np.stack([np.hypot(x - px, y - py) for px, py in points]), axis=0)
    return far[1] - far[0]


def lava_node(size, is_open):
    """A cold black stone. Within reach it cracks open and glows."""
    image = blank(size, size)
    far, light = lava_rock(size, 1)
    x, y = grid(size, size)
    grain = np.sin(np.floor(x) * 12.99 + np.floor(y) * 78.23) * 43758.5 % 1.0
    solid = far <= 1
    paint(image, far <= 1.13, OUTLINE)
    shades = np.array([(26, 21, 30), (38, 31, 42), (54, 44, 56), (76, 63, 74)], dtype=float)
    index = np.clip(np.floor(1.5 + 3.2 * light + 0.9 * (grain - 0.5) + 1.2 * (far > 0.84) * np.sign(light)), 0, 3).astype(int)
    image[solid, :3] = shades[index][solid]
    image[solid, 3] = 255
    crack = lava_cracks(size, 5)
    if is_open:
        paint(image, solid & (crack < 2.3), (112, 26, 14))
        paint(image, solid & (crack < 1.3), (255, 112, 24))
        paint(image, solid & (crack < 0.6), (255, 206, 96))
    else:
        paint(image, solid & (crack < 1.1), (14, 10, 16))
    return image


def lava_node_full_frame(t, size):
    """Lava boils around a plate of black glass."""
    image = blank(size, size)
    far, light = lava_rock(size, 1)
    x, y = grid(size, size)
    angle = np.arctan2(y - size / 2, x - size / 2)
    solid = far <= 1
    paint(image, far <= 1.13, OUTLINE)
    boil = lava_noise(8 + x * 0.3 + 1.6 * np.cos(TAU * t), y * 0.3 + 1.6 * np.sin(TAU * t) + 8, 2)
    ring = np.exp(-(((far - 0.86) / 0.12) ** 2))
    paint_tone(image, solid, np.clip(1.6 + 3.4 * ring + 2.4 * (boil - 0.4) + 0.5 * np.sin(3 * angle + TAU * t), 1, 6))
    field = far <= 0.72
    paint(image, far <= 0.77, (104, 22, 14))
    paint(image, field, (30, 18, 30))
    paint(image, field & (far > 0.64) & (light > 0.1), (78, 52, 74))
    return image


def lava_ring_frame(t, size):
    """The hot rim of a skill that can be learned."""
    image = blank(size, size)
    far, _ = lava_rock(size, 1)
    x, y = grid(size, size)
    angle = np.arctan2(y - size / 2, x - size / 2)
    hot = 0.5 + 0.5 * np.sin(3 * angle - TAU * t)
    edge = np.abs(far - 0.92) * size / 2
    paint(image, edge <= 1.8, RAMP[2], 150)
    paint_tone(image, edge <= 1.0, np.clip(3 + 3.4 * hot, 0, 6))
    return image


def lava_river(branch, t):
    """Where the rivers of the skill tree run, in shares of the screen. LavaSkillTree.inRiver has to do the same."""
    if branch == 1:
        return 0.5 - 0.05 * np.minimum(1, 1.3 * t) * np.sin(np.pi * (5 * t - 1.5)), 0.17 + 0.68 * t
    return 0.5 + (branch - 1) * 0.40 * t ** 0.95, 0.17 + 0.68 * t ** 0.86


def lava_mountain(width=480, height=270):
    """The world of the skill tree: a volcano in the sea at night. It is stretched over the whole screen."""
    px, py = grid(width, height)
    x, y = px / width, py / height
    bayer = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 - 0.47
    dither = np.tile(bayer, (height // 4 + 1, width // 4 + 1))[:height, :width]

    def shade(ramp, value):
        ramp = np.array(ramp, dtype=float)
        return ramp[np.clip(np.floor(value * len(ramp) + 0.8 * dither), 0, len(ramp) - 1).astype(int)]

    # The sky, darker above, with a warm haze behind the mountain.
    sky = [(9, 11, 28), (12, 15, 36), (16, 21, 46), (23, 29, 57), (34, 38, 68), (50, 48, 78), (72, 58, 84), (98, 68, 84)]
    color = shade(sky, y * 0.92 + 0.10 * lava_noise(x * 7, y * 16, 1) - 0.03)
    rng = np.random.default_rng(11)
    for _ in range(150):
        sx, sy = rng.integers(0, width), int(rng.uniform(0, 0.55) * height)
        color[sy, sx] = (120, 130, 170) if rng.uniform() < 0.7 else (232, 236, 255)
    # Islands far away.
    for level, tall, tone, seed in ((0.80, 0.16, (32, 33, 58), 2), (0.86, 0.11, (23, 24, 44), 3)):
        ridge = level - tall * (lava_noise(x * 6 + seed * 3, np.zeros_like(x), seed) * 0.7 + 0.3 * lava_noise(x * 21, np.zeros_like(x), seed + 5)) * np.clip(np.abs(x - 0.5) * 3.2, 0, 1)
        color[(y > ridge) & (y < 0.9)] = tone
    # The sea.
    sea = y > 0.895
    ripple = lava_noise(x * 26, y * 120, 6)
    color[sea] = shade([(8, 13, 30), (11, 19, 40), (16, 28, 52), (24, 40, 66)], 0.1 + 0.75 * ripple)[sea]
    glow = sea & (ripple > 0.62) & (np.abs(x - 0.5) < 0.40)
    color[glow] = (108, 44, 34)
    color[glow & (ripple > 0.78)] = (206, 92, 38)
    # The volcano. Its ridges run down from the crater.
    down = np.clip((y - 0.17) / 0.68, 0, 1.2) ** (1 / 0.86)
    half = 0.40 * down ** 0.95 + 0.052
    across = (x - 0.5) / half
    rough = 0.05 * (lava_noise(across * 3 + 5, y * 30, 8) - 0.5) + 0.03 * (lava_noise(np.sign(across) * 9, y * 90, 9) - 0.5)
    shore = 0.905 + 0.02 * lava_noise(x * 14, np.zeros_like(x), 12)
    rock = (np.abs(across) < 1 + rough) & (y > 0.148 + 0.012 * lava_noise(x * 60, np.zeros_like(x), 13)) & (y < shore)
    ridges = lava_noise(across * 9 + 0.6 * np.sin(y * 17), y * 7, 14) * 0.45 + lava_noise(across * 26 + y * 9, y * 26, 15) * 0.35 + lava_noise(across * 70, y * 60, 16) * 0.2
    # Every fold is lit on its left side and dark on its right.
    folds = lava_noise(across * 9 + 0.5 + 0.6 * np.sin(y * 17), y * 7, 14) - lava_noise(across * 9 + 0.6 * np.sin(y * 17), y * 7, 14)
    value = 0.10 + 0.74 * ridges + 0.5 * folds - 0.20 * across - 0.12 * y
    stone = [(17, 13, 23), (24, 18, 29), (32, 24, 36), (42, 32, 43), (54, 42, 52), (68, 54, 62)]
    color[rock] = shade(stone, value)[rock]
    # The rivers will light up the rock beside them.
    near = np.full(x.shape, 99.0)
    for branch in range(3):
        for t in np.linspace(0, 1, 60):
            rx, ry = lava_river(branch, t)
            near = np.minimum(near, np.hypot((x - rx) * width, (y - ry) * height) / (13 + 9 * t))
    warm = np.clip(np.floor(3 * np.exp(-near ** 2) + 0.7 * dither + 0.3), 0, 3)[..., None] / 3
    color = np.where(rock[..., None], color + warm * np.array([42, 12, 4]), color)
    rim = np.hypot((x - 0.5) * width / 34, (y - 0.17) * height / 13)
    color[rock & (rim < 1.35)] = (112, 34, 24)
    color[rock & (rim < 1.1)] = (24, 10, 16)
    foam = (np.abs(y - shore) < 0.006) & (np.abs(across) < 1)
    color[foam] = (120, 116, 140)
    image = blank(width, height)
    image[..., :3] = np.clip(color, 0, 255)
    image[..., 3] = 255
    return image


def lava_skill_sprites():
    """The skill tree of lava: stones in the rivers of a volcano. Runs with the colors of lava already set."""
    sprites = {f"skill/lava_{name}": [pixel_icon(rows)] for name, rows in lava_icons.SKILLS.items()}
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/lava_node{suffix}"] = [lava_node(size, False)]
        sprites[f"skill/lava_node_open{suffix}"] = [lava_node(size, True)]
        sprites[f"skill/lava_node_full{suffix}"] = [lava_node_full_frame(i / 32, size) for i in range(32)]
        sprites[f"skill/lava_ring{suffix}"] = [lava_ring_frame(i / 16, size + 8) for i in range(16)]
    for size in (3, 5, 11, 35, 61):
        sprites[f"skill/lava_puff_{size}"] = [puff(size)]
    sprites["skill/lava_mountain"] = [lava_mountain()]
    return sprites


def lava_sprites():
    """The HUD for lava, the sub bending of earth. It has no orb."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = LAVA_RAMP, LAVA_OUTLINE, LAVA_HOLLOW, LAVA_HOLLOW
    sprites = {
        "hud/lava_stream": [lava_stream_frame(i / 48) for i in range(48)],
        "hud/lava_bubble": [bubble()],
        "hud/lava_bubble_empty": [small_bubble()],
        "hud/lava_ring": [ring_frame(i / 16) for i in range(16)],
    }
    sprites.update({f"ability/{name}": [pixel_icon(rows)] for name, rows in lava_icons.MOVES.items()})
    sprites.update(lava_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    return sprites


def ink_picture(rows):
    """An icon of ink. It may also use the two reds of the seal."""
    global RAMP
    before = RAMP
    RAMP = np.vstack([INK_RAMP, INK_REDS])
    image = pixel_icon(rows)
    RAMP = before
    return image


def ink_stream_frame(t, width=200, height=22):
    """One stroke of a wide brush. The hairs of the brush leave streaks that run along, and it is dry at its end."""
    x, y = grid(width, height)
    image = blank(width, height)
    px = np.floor(x)
    top = 6.6 + 0.8 * np.sin(px * 0.045 + 0.4) + 0.6 * lava_noise(px * 0.3, np.zeros_like(x), 3)
    low = 6.4 + 0.9 * np.sin(px * 0.052 + 2) + 0.7 * lava_noise(px * 0.26, np.zeros_like(x), 5)
    gap = y - 11
    # Every hair stops at a place of its own.
    hair = lava_noise(np.zeros_like(x), np.floor(y) * 1.7, 8)
    ends = width - 3 - 30 * hair
    solid = (gap > -top) & (gap < low) & (x < ends)
    paint(image, (gap > -top - 1.2) & (gap < low + 1.2) & (x < ends + 1.4), INK_RAMP[5], 190)
    paint(image, solid, INK_RAMP[0])
    # The streaks repeat every 50 pixels, so that they can move along without a seam.
    run = (x - 50 * t) % 50 / 50 * TAU
    row = np.floor(y)
    streak = lava_noise(12 + 1.7 * np.cos(run), row * 1.9 + 40, 4) * 0.6 + lava_noise(30 + 1.7 * np.sin(run), row * 2.3 + 9, 6) * 0.4
    paint(image, solid & (streak > 0.56), INK_RAMP[1])
    paint(image, solid & (streak > 0.68), INK_RAMP[2])
    paint(image, solid & (streak > 0.68) & (px > 40) & (streak * (px / width) > 0.55), INK_RAMP[3])
    return image


def ink_blot(size, seed):
    """How far a pixel is from the middle of a round stain with an uneven edge, 1 at its edge."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    angle = np.arctan2(dy, dx)
    reach = (size / 2 - 1.4) * (0.94 + 0.03 * np.sin(angle * 5 + seed) + 0.03 * np.sin(angle * 9 + 2 * seed) + 0.02 * np.sin(angle * 14 + 3 * seed))
    return np.hypot(dx, dy) / reach, (-dx - dy) / size


def ink_node(size, is_open):
    """A stain of thin ink that has dried. Within reach it is wet and black."""
    image = blank(size, size)
    far, light = ink_blot(size, 1)
    x, y = grid(size, size)
    grain = lava_noise(x * 0.34, y * 0.34, 5)
    solid = far <= 1
    if is_open:
        paint(image, far <= 1.1, INK_RAMP[6], 235)
        paint(image, solid, INK_RAMP[0])
        paint(image, solid & (grain > 0.62) & (far < 0.9), INK_RAMP[1])
        paint(image, solid & (np.abs(far - 0.84) < 0.05) & (light > 0.2), INK_RAMP[4])
    else:
        # A stain is darkest where it stopped.
        paint(image, far <= 1.1, INK_RAMP[5], 150)
        paint(image, solid, (112, 107, 112))
        paint(image, solid & (grain > 0.5), (124, 119, 121))
        paint(image, solid & (far > 0.86), (82, 78, 88))
    return image


def ink_node_full_frame(t, size):
    """The print of a red seal, with a light that runs over the wet color."""
    image = blank(size, size)
    far, _ = ink_blot(size, 1)
    x, y = grid(size, size)
    solid = far <= 1
    paint(image, far <= 1.1, INK_RAMP[6], 235)
    paint(image, solid, INK_REDS[1])
    gleam = (x + y) / (2 * size) - (t * 1.9 - 0.45)
    paint(image, solid & (np.abs(gleam) < 0.07), (232, 92, 62))
    worn = lava_noise(x * 0.6 + 7, y * 0.6, 9)
    paint(image, solid & (worn < 0.24) & (far > 0.5), INK_REDS[0])
    paint(image, (np.abs(far - 0.82) < 0.055) & (worn > 0.16), INK_RAMP[6])
    paint(image, far <= 0.70, INK_REDS[0])
    paint(image, far <= 0.66, (112, 22, 18))
    return image


def ink_ring_frame(t, size):
    """A stroke that goes round and round a skill that can be learned."""
    image = blank(size, size)
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    radius = np.hypot(dx, dy)
    turned = np.mod(np.arctan2(dy, dx) / TAU - t, 1)
    # Thick where the brush was put down, and gone before it is back there.
    wide = 2.6 * (1 - turned) ** 0.7 * (turned < 0.93)
    paint(image, np.abs(radius - size / 2 + 2.4) <= wide / 2 + 0.7, INK_RAMP[6], 170)
    paint(image, np.abs(radius - size / 2 + 2.4) <= wide / 2, INK_REDS[1])
    return image


def ink_ridge(x, seed, rough=1.0):
    """The outline of far mountains, 0 to 1."""
    zero = np.zeros_like(x)
    return 0.62 * lava_noise(x * 4.2 + seed * 7, zero, seed) + rough * (0.26 * lava_noise(x * 13, zero, seed + 1) + 0.12 * lava_noise(x * 37, zero, seed + 2))


def ink_landscape(width=480, height=270):
    """A picture on paper: a red sun, mountains that get paler with the distance, mist between them, water and a rock."""
    px, py = grid(width, height)
    x, y = px / width, py / height
    paper = np.array((240, 230, 208), dtype=float)
    color = np.ones((height, width, 3)) * paper
    fibre = lava_noise(px * 0.12, py * 0.9, 21) * 0.5 + lava_noise(px * 0.8, py * 0.14, 22) * 0.5
    color += (fibre[..., None] - 0.5) * 14
    color -= 16 * (lava_noise(x * 5, y * 4, 23) ** 2)[..., None]

    def lay(mask, tone, share):
        part = np.clip(np.broadcast_to(share, mask.shape), 0, 1)[..., None] * mask[..., None]
        color[:] = color * (1 - part) + np.array(tone, dtype=float) * part

    sun = np.hypot((x - 0.735) * width, (y - 0.335) * height)
    lay(sun < 27, (206, 66, 42), 0.62 + 0.25 * lava_noise(px * 0.16, py * 0.3, 24))
    ink = (38, 36, 48)
    step = np.floor(px)
    for seed, base, tall, strength in ((3, 0.60, 0.30, 0.17), (9, 0.70, 0.34, 0.30), (14, 0.80, 0.30, 0.46)):
        ridge = base - tall * ink_ridge(step / width, seed)
        below = y - ridge
        wash = strength * np.exp(-np.maximum(below, 0) / 0.085) * (0.72 + 0.5 * lava_noise(px * 0.09, py * 0.22, seed + 30))
        lay(below > 0, ink, wash)
        lay((below > 0) & (below < 0.0085 + 0.006 * lava_noise(px * 0.2, np.zeros_like(px), seed + 4)), ink, strength * 1.15)
        fold = lava_noise(px * 0.16 + below * 60, below * 9, seed + 40)
        lay((below > 0.01) & (below < 0.13) & (fold > 0.72), ink, strength * 0.7 * np.exp(-np.maximum(below, 0) / 0.07))
    # Water in long strokes.
    wave = lava_noise(px * 0.022, np.floor(py / 2) * 1.7, 50)
    lay((y > 0.86) & (wave > 0.62), ink, 0.20 + 0.9 * (y - 0.86))
    # A rock in the middle, out of which everything grows.
    rock = 0.955 - 0.115 * np.sqrt(np.maximum(0, 1 - ((x - 0.5) / 0.145) ** 2)) * (0.7 + 0.55 * lava_noise(px * 0.09, np.zeros_like(px), 61))
    inside = (y > rock) & (np.abs(x - 0.5) < 0.145)
    depth = y - rock
    lay(inside, ink, 0.55 + 0.4 * lava_noise(px * 0.2 + py * 0.3, py * 0.5, 62) - 2.2 * np.maximum(depth, 0))
    lay(inside & (depth < 0.012), (20, 19, 26), 0.95)
    # Silk with small golden flowers on both sides.
    side = 11
    near = np.minimum(px, width - px)
    silk = near < side
    cell = np.mod(np.floor(near) + 6 * (np.floor(py / 12) % 2), 12) - 5
    row = np.mod(np.floor(py), 12) - 5
    flower = (np.abs(cell) + np.abs(row) <= 2) & (np.abs(cell) + np.abs(row) > 0)
    color[silk] = (46, 38, 50)
    color[silk & flower] = (112, 88, 62)
    color[(near >= side) & (near < side + 1.5)] = (164, 128, 74)
    low = height - py
    color[low < 6] = (34, 26, 30)
    color[(low >= 6) & (low < 7.5)] = (164, 128, 74)
    lay((near > side + 1.5) & (near < side + 5), (90, 78, 66), 0.20)
    image = blank(width, height)
    image[..., :3] = np.clip(color, 0, 255)
    image[..., 3] = 255
    return image


def ink_silk(width=72, height=46):
    """The silk above the picture, which carries the level. It repeats to the sides."""
    px, py = grid(width, height)
    image = blank(width, height)
    paint(image, px > 0, (46, 38, 50))
    cx = np.mod(np.floor(px) + 12 * (np.floor(py / 12) % 2), 24) - 11
    cy = np.mod(np.floor(py), 12) - 5
    paint(image, (np.abs(cx) + np.abs(cy) <= 2) & (np.abs(cx) + np.abs(cy) > 0), (66, 54, 62))
    paint(image, np.abs(np.abs(cx) * 0.5 + np.abs(cy) - 5) < 0.4, (56, 46, 57))
    paint(image, py > height - 4, (164, 128, 74))
    paint(image, py > height - 2, (92, 68, 44))
    return image


def ink_leaf():
    """A leaf of bamboo that points to the right, white so that it can get any tone."""
    x, y = grid(18, 7)
    share = x / 18
    image = blank(18, 7)
    paint(image, np.abs(y - 3.5) <= 3.0 * np.sin(np.pi * share ** 0.6) ** 0.8, (255, 255, 255))
    return image


def ink_needles():
    """Needles of a pine that spread upward like a fan."""
    x, y = grid(33, 19)
    dx, dy = x - 16.5, 18 - y
    radius, angle = np.hypot(dx, dy), np.degrees(np.arctan2(dy, dx))
    image = blank(33, 19)
    spoke = np.abs(np.mod(angle, 15) - 7.5) / 180 * np.pi * radius
    reach = 16 - 2.4 * (np.floor(angle / 15) % 2)
    paint(image, (dy > 0) & (radius < reach) & (spoke < 0.62), (255, 255, 255))
    paint(image, (radius < 5) & (dy > -1), (255, 255, 255))
    return image


def ink_blossom(size=13):
    """Five red petals."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    image = blank(size, size)
    for i in range(5):
        a = TAU * i / 5 - np.pi / 2
        petal = np.hypot(dx - 3.4 * np.cos(a), dy - 3.4 * np.sin(a))
        paint(image, petal < 2.7, (214, 62, 44))
        paint(image, petal < 1.5, (236, 104, 78))
    paint(image, np.hypot(dx, dy) < 1.4, (255, 226, 150))
    return image


def ink_skill_sprites():
    """The skill tree of ink: a pine, a bamboo and a plum tree on a hanging scroll."""
    sprites = {f"skill/ink_{name}": [ink_picture(rows)] for name, rows in ink_icons.SKILLS.items()}
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/ink_node{suffix}"] = [ink_node(size, False)]
        sprites[f"skill/ink_node_open{suffix}"] = [ink_node(size, True)]
        sprites[f"skill/ink_node_full{suffix}"] = [ink_node_full_frame(i / 48, size) for i in range(48)]
        sprites[f"skill/ink_ring{suffix}"] = [ink_ring_frame(i / 24, size + 8) for i in range(24)]
    for size in (3, 5, 11, 35, 61):
        sprites[f"skill/ink_puff_{size}"] = [puff(size)]
    sprites["skill/ink_landscape"] = [ink_landscape()]
    sprites["skill/ink_silk"] = [ink_silk()]
    sprites["skill/ink_leaf"] = [ink_leaf()]
    sprites["skill/ink_needles"] = [ink_needles()]
    sprites["skill/ink_blossom"] = [ink_blossom()]
    return sprites


def ink_screen_blot(size=64):
    """Ink that hit the eyes: a splash with drops around it that runs down."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size * 0.42
    angle = np.arctan2(dy, dx)
    image = blank(size, size)
    reach = size * (0.24 + 0.06 * np.sin(angle * 5 + 1) + 0.05 * np.sin(angle * 11) + 0.03 * np.sin(angle * 17 + 2))
    solid = np.hypot(dx, dy) <= reach
    rng = np.random.default_rng(4)
    for _ in range(13):
        a, far, big = rng.uniform(0, TAU), rng.uniform(0.32, 0.41) * size, rng.uniform(1, 3.4)
        solid |= np.hypot(dx - far * np.cos(a), dy - far * np.sin(a)) <= big
    for cx, end, wide in ((22, 57, 2.0), (31, 63, 2.6), (39, 52, 1.6), (45, 46, 1.3)):
        solid |= (np.abs(x - cx) <= wide * (0.7 + 0.3 * np.sin(y * 0.4))) & (y > size * 0.42) & (y < end - 2)
        solid |= np.hypot(x - cx, y - end + 3) <= wide + 0.9
    paint(image, solid, INK_RAMP[0], 246)
    paint(image, solid & (lava_noise(x * 0.2, y * 0.2, 11) > 0.72), INK_RAMP[1], 246)
    return image


def ink_sprites():
    """The HUD for ink, the fifth element. It has no orb."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = INK_RAMP, INK_OUTLINE, INK_HOLLOW, INK_HOLLOW
    sprites = {
        "hud/ink_stream": [ink_stream_frame(i / 48) for i in range(48)],
        "hud/ink_bubble": [bubble()],
        "hud/ink_bubble_empty": [small_bubble()],
        "hud/ink_ring": [ink_ring_frame(i / 16, 28) for i in range(16)],
        "hud/ink_blot": [ink_screen_blot()],
    }
    sprites.update({f"ability/{name}": [ink_picture(rows)] for name, rows in ink_icons.MOVES.items()})
    sprites.update(ink_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    return sprites


def grow(mask):
    wide = mask.copy()
    wide[1:] |= mask[:-1]
    wide[:-1] |= mask[1:]
    wide[:, 1:] |= mask[:, :-1]
    wide[:, :-1] |= mask[:, 1:]
    return wide


def shadow_stream_frame(t, width=200, height=22):
    """A bank of black smoke with a glowing rim. Eyes open in it."""
    x, y = grid(width, height)
    image = blank(width, height)
    run = (x - 50 * t) % 50 / 50 * TAU
    lumps = lava_noise(6 + 1.5 * np.cos(run), 1.5 * np.sin(run) + 6, 2)
    other = lava_noise(16 + 1.5 * np.cos(run), 1.5 * np.sin(run) + 26, 5)
    end = np.sqrt(np.clip((width - 1 - x) / 40, 0, 1))
    up, down = (4.2 + 5.2 * lumps) * end, (4.0 + 4.6 * other) * end
    gap = y - 11.5
    solid = (gap > -up) & (gap < down)
    rim = grow(solid) & ~solid
    outer = grow(rim | solid) & ~(rim | solid)
    paint(image, outer, RAMP[2], 110)
    paint(image, rim, RAMP[3], 230)
    paint(image, solid, (12, 7, 24))
    swirl = lava_noise(30 + 1.8 * np.cos(run), y * 0.42 + 1.8 * np.sin(run) + 12, 9)
    paint(image, solid & (swirl > 0.60), RAMP[0])
    paint(image, solid & (swirl > 0.74), RAMP[1])
    for cx, start in ((38, 0.1), (92, 0.6), (147, 0.35)):
        # Between the slots, for a short while each.
        open_ = np.clip(1.6 * np.sin(np.pi * np.clip(((t - start) % 1.0) / 0.4, 0, 1)), 0, 1) * 1.9
        for side in (-1, 1):
            dx = np.abs(x - cx - side * 3.0) / 2.4
            lid = np.abs(y - 11.5 - side * (x - cx - side * 3.0) * -0.25) <= open_ * (1 - dx)
            paint(image, lid & (dx < 1) & (open_ > 0.3), RAMP[6])
    return image


def shadow_node(size, is_open):
    """An eye that is shut. Within reach there is light behind its lids."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    edge = size / 2 - 1.2
    image = blank(size, size)
    paint(image, r <= edge + 0.6, SHADOW_OUTLINE)
    paint(image, r <= edge - 0.5, (30, 21, 50) if not is_open else (38, 22, 74))
    paint(image, (r <= edge - 0.5) & (dy < -0.12 * size), (40, 29, 64) if not is_open else (54, 32, 102))
    paint(image, (r <= edge - 0.5) & (r > edge - 1.9), (58, 44, 88) if not is_open else RAMP[2])
    lid = 0.20 * size * (1 - (dx / (0.44 * size)) ** 2)
    line = (np.abs(dy - lid) <= (0.8 if not is_open else 1.5)) & (np.abs(dx) < 0.42 * size)
    paint(image, line, (92, 72, 130) if not is_open else RAMP[4])
    if is_open:
        paint(image, (np.abs(dy - lid) <= 0.6) & (np.abs(dx) < 0.36 * size), RAMP[6])
    # The lashes.
    for k in (-2, -1, 0, 1, 2):
        base = k * 0.17 * size
        low = 0.20 * size * (1 - (base / (0.44 * size)) ** 2)
        lash = (np.abs(dx - base - 0.35 * np.sign(k) * (dy - low)) <= 0.6) & (dy > low) & (dy < low + 0.11 * size)
        paint(image, lash, (92, 72, 130) if not is_open else RAMP[4])
    return image


def shadow_node_full_frame(t, size):
    """An open eye. The icon is in its pupil, and the iris around that burns."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    edge = size / 2 - 1.2
    image = blank(size, size)
    paint(image, r <= edge + 0.8, SHADOW_OUTLINE)
    inside = r <= edge - 0.3
    rays = np.sin(16 * angle + 1.4 * np.sin(5 * angle + TAU * t)) * 0.5 + 0.5 * np.sin(9 * angle - TAU * t)
    depth = (r - 0.285 * size) / (edge - 0.285 * size)
    paint_tone(image, inside, np.clip(5.6 - 4.4 * depth + 0.9 * rays, 1, 6))
    paint(image, inside & (r > edge - 1.4), RAMP[1])
    paint(image, r <= size * 0.30, RAMP[5])
    paint(image, r <= size * 0.275, (12, 6, 24))
    # Where the light falls on it.
    paint(image, np.hypot(dx + 0.24 * size, dy + 0.27 * size) <= 0.055 * size, RAMP[6])
    return image


def shadow_ring_frame(t, size):
    """Flames of shadow around a skill that can be learned."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    lick = 0.5 + 0.5 * np.sin(8 * angle + 2 * np.sin(3 * angle - TAU * t))
    base = size / 2 - 4.4
    image = blank(size, size)
    paint(image, (r > base - 0.6) & (r <= base + 1.0 + 3.2 * lick), RAMP[2], 170)
    paint(image, (r > base - 0.6) & (r <= base + 0.7 + 1.8 * lick), RAMP[4])
    paint(image, (r > base - 0.6) & (r <= base + 0.5), RAMP[6])
    return image


def soft_glow(size=96):
    x, y = grid(size, size)
    r = np.hypot(x - size / 2, y - size / 2) / (size / 2)
    image = blank(size, size)
    image[..., :3] = 255
    image[..., 3] = np.round(255 * np.clip(1 - r, 0, 1) ** 2)
    return image


def shadow_night(width=480, height=270):
    """The world of the skill tree: a violet night, with a crowd of hands that reach up from its lower edge."""
    px, py = grid(width, height)
    x, y = px / width, py / height
    bayer = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 - 0.47
    dither = np.tile(bayer, (height // 4 + 1, width // 4 + 1))[:height, :width]
    ramp = np.array([(7, 4, 14), (11, 6, 22), (16, 9, 32), (23, 13, 45), (32, 18, 62), (44, 25, 84), (58, 33, 108)], dtype=float)
    from_sun = np.hypot((x - 0.5) * width / height, y - 0.19)
    mist = 0.55 * lava_noise(x * 7, y * 13, 1) + 0.3 * lava_noise(x * 17, y * 31, 2) + 0.15 * lava_noise(x * 40, y * 60, 3)
    value = 0.62 - 0.62 * from_sun + 0.42 * (mist - 0.5)
    # Curtains of smoke that hang down.
    value -= 0.16 * (lava_noise(x * 24 + 2 * mist, y * 2.2, 5) > 0.6) * np.clip(1.4 * from_sun, 0, 1)
    color = ramp[np.clip(np.floor(value * len(ramp) + 0.8 * dither), 0, len(ramp) - 1).astype(int)]
    rng = np.random.default_rng(4)
    for level, tone, count, tall in ((0.90, (22, 12, 42), 34, 0.13), (0.97, (12, 6, 24), 26, 0.15), (1.04, (4, 2, 9), 20, 0.17)):
        crowd = y > level + 0.02 * lava_noise(x * 22, np.zeros_like(x), int(level * 100))
        for i in range(count):
            cx = (i + rng.uniform(0.1, 0.9)) / count
            keep = 0.55 + 0.45 * min(1.0, abs(cx - 0.5) * 3.2)
            top = level - tall * keep * rng.uniform(0.5, 1.0)
            size = rng.uniform(5.0, 8.0)
            lean = rng.uniform(-0.25, 0.25)
            hx, hy = px - cx * width - lean * (py - top * height), py - top * height
            crowd |= (np.abs(hx) <= size * 0.24 * (1 + 0.012 * hy)) & (hy > 0)
            crowd |= np.hypot(hx, hy * 0.85) <= size * 0.42
            for finger, long_ in ((-0.95, 0.85), (-0.36, 1.25), (0.14, 1.32), (0.62, 1.12), (1.15, 0.62)):
                reach = np.clip(-hy / size, 0, long_)
                crowd |= (np.abs(hx / size - finger * (0.35 + 0.5 * reach / long_)) <= 0.13) & (-hy / size <= long_) & (hy <= 0.1 * size)
        rim = crowd & ~np.roll(crowd, 1, axis=0)
        color[crowd] = tone
        color[rim & (y < level + 0.03)] = np.array(tone) * 1.9 + 8
    image = blank(width, height)
    image[..., :3] = np.clip(color, 0, 255)
    image[..., 3] = 255
    return image


def shadow_sun(size=128):
    """A black disc with a thin bright edge that is wider at one side, like a ring of diamonds."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    edge = size / 2 - 3
    image = blank(size, size)
    paint(image, r <= edge + 1.8, SHADOW_RAMP[3])
    paint(image, r <= edge + 0.9 + 0.8 * np.sin(angle - 0.7), SHADOW_RAMP[6])
    paint(image, r <= edge - 0.4, (5, 3, 11))
    paint(image, (r <= edge - 0.4) & (r > edge - 4) & (lava_noise(angle * 5 + 20, r * 0.6, 3) > 0.45), (20, 11, 38))
    return image


def shadow_corona(size=192):
    """White rays of uneven length around the sun, tinted in the game."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy) / (size / 2), np.arctan2(dy, dx)
    waves = 0.5 + 0.22 * np.sin(5 * angle + 1) + 0.18 * np.sin(11 * angle + 2) + 0.14 * np.sin(23 * angle) + 0.10 * np.sin(41 * angle + 1)
    far = 0.50 + 0.48 * np.clip(waves, 0, 1) ** 1.6
    strength = np.clip((far - r) / (far - 0.44), 0, 1) ** 1.3 * (r > 0.40)
    image = blank(size, size)
    image[..., :3] = 255
    image[..., 3] = np.round(np.floor(strength * 9) / 9 * 235)
    return image


def shadow_watcher(size=16):
    """One eye with a slit, for those that look out of the dark. White, and tinted in the game."""
    x, y = grid(size, size)
    dx, dy = (x - size / 2) / (size / 2), (y - size / 2) / (size / 2)
    image = blank(size, size)
    paint(image, np.abs(dy + 0.28 * dx) <= 0.62 * (1 - np.abs(dx)) ** 0.75, (255, 255, 255))
    paint(image, (np.abs(dx) <= 0.13) & (np.abs(dy) <= 0.52), (10, 5, 20))
    return image


def shadow_skill_sprites():
    """The skill tree of shadow: eyes on the arms of a black sun. Runs with the colors of shadow already set."""
    sprites = {f"skill/shadow_{name}": [pixel_icon(rows)] for name, rows in shadow_icons.SKILLS.items()}
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/shadow_node{suffix}"] = [shadow_node(size, False)]
        sprites[f"skill/shadow_node_open{suffix}"] = [shadow_node(size, True)]
        sprites[f"skill/shadow_node_full{suffix}"] = [shadow_node_full_frame(i / 32, size) for i in range(32)]
        sprites[f"skill/shadow_ring{suffix}"] = [shadow_ring_frame(i / 16, size + 8) for i in range(16)]
    for size in (3, 5, 15):
        sprites[f"skill/shadow_puff_{size}"] = [puff(size)]
    sprites["skill/shadow_glow"] = [soft_glow()]
    sprites["skill/shadow_night"] = [shadow_night()]
    sprites["skill/shadow_sun"] = [shadow_sun()]
    sprites["skill/shadow_corona"] = [shadow_corona()]
    sprites["skill/shadow_watcher"] = [shadow_watcher()]
    return sprites


def shadow_sprites():
    """The HUD for shadow, the sixth element. It has no orb."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = SHADOW_RAMP, SHADOW_OUTLINE, SHADOW_HOLLOW, SHADOW_HOLLOW
    sprites = {
        "hud/shadow_stream": [shadow_stream_frame(i / 48) for i in range(48)],
        "hud/shadow_bubble": [bubble()],
        "hud/shadow_bubble_empty": [small_bubble()],
        "hud/shadow_ring": [ring_frame(i / 16) for i in range(16)],
    }
    sprites.update({f"ability/{name}": [pixel_icon(rows)] for name, rows in shadow_icons.MOVES.items()})
    sprites.update(shadow_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    return sprites


def gear_shape(x, y, cx, cy, radius, teeth, turn=0.0, tall=0.13):
    """How far inside a gear a pixel is, in pixels. Its teeth get narrower toward their ends."""
    dx, dy = x - cx, y - cy
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx) - turn
    tooth = np.clip(1.9 * np.cos(teeth * angle) + 0.35, 0, 1)
    return radius * (1 - tall) + radius * tall * tooth - r


def time_stream_frame(t, width=200, height=22):
    """A train of gears between two rails. Neighbors turn against each other."""
    x, y = grid(width, height)
    image = blank(width, height)
    end = x < width - 6
    for rail in (3.5, 18.5):
        paint(image, (np.abs(y - rail) <= 1.6) & end, OUTLINE)
        paint(image, (np.abs(y - rail) <= 0.6) & end, RAMP[2])
        paint(image, (np.abs(y - rail) <= 0.6) & end & ((x - 8 * t * 2) % 8 < 2), RAMP[4])
    for i, cx in enumerate(range(8, width, 17)):
        turn = (1 if i % 2 else -1) * TAU * t / 9 * 2 + (0 if i % 2 else np.pi / 9)
        size = 9.4 if cx < width - 20 else 7
        depth = gear_shape(x, y, cx, 11, size, 9, turn, 0.2)
        r = np.hypot(x - cx, y - 11)
        light = (cx - x + 11 - y) / size
        paint(image, depth > -1.0, OUTLINE)
        paint_tone(image, depth > 0, np.clip(3.0 + 1.3 * light, 1, 5))
        paint(image, np.abs(r - size * 0.56) <= 0.6, RAMP[1])
        paint(image, r <= size * 0.28, OUTLINE)
        paint(image, r <= size * 0.14, RAMP[5])
    return image


def time_node(size, tones, turn=0.0, inner=None):
    """A gear with room for an icon in its hub."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    image = blank(size, size)
    depth = gear_shape(x, y, size / 2, size / 2, size / 2 - 0.9, 12, turn, 0.17)
    light = (-dx - dy) / size
    tones = np.array(tones, dtype=float)
    index = np.clip(np.floor(1.5 + 2.4 * light), 0, 3).astype(int)
    paint(image, depth > -0.9, TIME_OUTLINE)
    solid = depth > 0
    image[solid, :3] = tones[index][solid]
    image[solid, 3] = 255
    paint(image, solid & (np.abs(r - size * 0.345) <= 0.6), tones[0])
    # Small holes that turn along, so that its turning shows.
    for i in range(6):
        a = TAU * i / 6 + turn
        paint(image, np.hypot(dx - 0.385 * size * np.cos(a), dy - 0.385 * size * np.sin(a)) <= 0.035 * size, TIME_OUTLINE)
    paint(image, r <= size * 0.30, tones[3])
    paint(image, r <= size * 0.275, inner or (30, 22, 26))
    return image


IRON = [(44, 39, 44), (62, 56, 60), (82, 75, 76), (112, 104, 102)]
BRASS = [(84, 52, 34), (124, 80, 42), (170, 112, 50), (232, 176, 88)]


def time_ring_frame(t, size):
    """Twelve marks around a skill that can be learned. A light jumps from one to the next."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy), np.mod(np.arctan2(dx, -dy), TAU)
    hour = np.floor(angle / TAU * 12 + 0.5) % 12
    near = np.abs(angle - np.round(angle / TAU * 12) * TAU / 12) * r
    behind = np.mod(np.floor(t * 12 + 1e-6) - hour, 12)
    mark = (near <= 1.1) & (r > size / 2 - 4.2) & (r <= size / 2 - 0.6)
    image = blank(size, size)
    paint(image, grow(mark) & (r > size / 2 - 4.6), OUTLINE, 200)
    paint_tone(image, mark, np.clip(6 - 0.55 * behind, 2, 6))
    return image


def time_dial(size=256):
    """The dial behind the tree: dark enamel with golden marks and Roman numbers cut from pixels."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy) / (size / 2), np.mod(np.arctan2(dx, -dy), TAU)
    image = blank(size, size)
    light = (-dx - dy) / size
    paint(image, r <= 0.995, TIME_OUTLINE)
    rim = (r <= 0.985) & (r > 0.925)
    shade = np.array(BRASS, dtype=float)[np.clip(np.floor(1.6 + 2.6 * light), 0, 3).astype(int)]
    image[rim, :3] = shade[rim]
    noise = lava_noise(x / 20, y / 20, 4)
    enamel = np.array([(20, 24, 32), (24, 30, 39), (29, 36, 46)], dtype=float)[np.clip(np.floor(1.2 + 1.4 * light + 1.2 * (noise - 0.4)), 0, 2).astype(int)]
    face = r <= 0.915
    image[face, :3] = enamel[face]
    minute = np.abs(angle - np.round(angle / TAU * 60) * TAU / 60) * r * size / 2
    hour = np.abs(angle - np.round(angle / TAU * 12) * TAU / 12) * r * size / 2
    paint(image, face & (r > 0.875) & (minute <= 0.7), (138, 96, 50))
    paint(image, face & (r > 0.845) & (hour <= 1.7), (232, 176, 88))
    paint(image, np.abs(r - 0.835) <= 0.004, (96, 66, 42))
    numbers = ("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI")
    for i, number in enumerate(numbers):
        a = TAU * i / 12
        # Upright at each place, as seen from the middle.
        u = dx * np.cos(a) + dy * np.sin(a)
        v = -dx * np.sin(a) + dy * np.cos(a) + 0.615 * size / 2
        cell = {"I": 4.4, "V": 9.0, "X": 9.0}
        left = -sum(cell[c] for c in number) / 2
        for c in number:
            w, m = cell[c], u - left - cell[c] / 2
            tall = np.abs(v) <= 7.5
            if c == "I":
                stroke = np.abs(m) <= 1.1
            elif c == "V":
                stroke = np.abs(np.abs(m) - (7.5 - v) * 0.22) <= 1.0
            else:
                stroke = np.abs(np.abs(m) - np.abs(v) * 0.42) <= 1.0
            paint(image, tall & stroke & (np.abs(m) <= w / 2 + 0.4), (178, 128, 66))
            left += w
    # The branches of the tree run between the numbers and the hub.
    paint(image, np.abs(r - 0.40) <= 0.004, (66, 52, 44))
    image[..., 3] = np.where(r <= 0.995, 255, 0)
    return image


def time_gear(size, teeth, spokes, hole):
    """A large gear of the works, gray so that it can be tinted."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r, angle = np.hypot(dx, dy) / (size / 2), np.arctan2(dy, dx)
    depth = gear_shape(x, y, size / 2, size / 2, size / 2 - 1, teeth, 0, 0.11)
    image = blank(size, size)
    solid = depth > 0
    value = 0.62 + 0.12 * (lava_noise(x / 9, y / 9, 7) > 0.5)
    value = np.where(depth < 2.2, 1.0, value)
    value = np.where(np.abs(r - 0.74) < 0.012, 0.35, value)
    rows = np.abs(np.sin(spokes * angle / 2)) * r * size / 2 / (spokes / 2)
    opening = (r > 0.30) & (r < 0.68) & (rows > 0.07 * size)
    value = np.where(np.abs(r - 0.70) < 0.02, 0.85, value)
    image[solid, :3] = np.repeat(np.round(255 * value)[..., None], 3, axis=2)[solid]
    image[solid & ~opening & (r > hole), 3] = 255
    paint(image, (r <= 0.22) & (r > hole), (225, 225, 225), 255)
    return image


def time_skill_sprites():
    """The skill tree of time: gears on a dial. Runs with the colors of time already set."""
    sprites = {f"skill/time_{name}": [pixel_icon(rows)] for name, rows in time_icons.SKILLS.items()}
    gold = [RAMP[2], RAMP[3], RAMP[4], RAMP[6]]
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/time_node{suffix}"] = [time_node(size, IRON)]
        sprites[f"skill/time_node_open{suffix}"] = [time_node(size, BRASS)]
        # The holes come around after two teeth.
        for name, turn in (("full", 1), ("back", -1)):
            sprites[f"skill/time_node_{name}{suffix}"] = [time_node(size, gold, turn * TAU / 6 * i / 40, (52, 32, 26)) for i in range(40)]
        sprites[f"skill/time_ring{suffix}"] = [time_ring_frame(i // 3 / 12, size + 8) for i in range(36)]
    for size in (3, 5):
        sprites[f"skill/time_puff_{size}"] = [puff(size)]
    sprites["skill/time_glow"] = [soft_glow()]
    sprites["skill/time_dial"] = [time_dial()]
    sprites["skill/time_gear"] = [time_gear(224, 28, 6, 0.09)]
    sprites["skill/time_cog"] = [time_gear(128, 16, 5, 0.10)]
    return sprites


def time_sprites():
    """The HUD for time, the seventh element. It has no orb."""
    global RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    water = RAMP, OUTLINE, HOLLOW, ORB_HOLLOW
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = TIME_RAMP, TIME_OUTLINE, TIME_HOLLOW, TIME_HOLLOW
    sprites = {
        "hud/time_stream": [time_stream_frame(i / 48) for i in range(48)],
        "hud/time_bubble": [bubble()],
        "hud/time_bubble_empty": [small_bubble()],
        "hud/time_ring": [ring_frame(i / 16) for i in range(16)],
    }
    sprites.update({f"ability/{name}": [pixel_icon(rows)] for name, rows in time_icons.MOVES.items()})
    sprites.update(time_skill_sprites())
    RAMP, OUTLINE, HOLLOW, ORB_HOLLOW = water
    return sprites


def draw_all():
    loop = [i / 32 for i in range(32)]
    sprites = {
        "hud/stream": [stream_frame(t) for t in loop],
        "hud/bubble": [bubble()],
        "hud/bubble_empty": [small_bubble()],
        "hud/ring": [ring_frame(i / 16) for i in range(16)],
        "hud/orb_back": [orb_back()],
        "hud/orb_fill": [orb_water_frame(i / 48) for i in range(48)],
        "hud/orb_glass": [orb_glass()],
        "ability/water_shot": [pixel_icon(WATER_SHOT)],
        "ability/undertow": [pixel_icon(UNDERTOW)],
        "ability/water_prison": [pixel_icon(WATER_PRISON)],
        "ability/water_surf": [pixel_icon(WATER_SURF)],
        "ability/octopus": [pixel_icon(OCTOPUS)],
        "ability/tentacles": [pixel_icon(TENTACLES)],
        "ability/mirror": [pixel_icon(MIRROR)],
        "ability/freeze": [pixel_icon(FREEZE)],
        "ability/tidal_wall": [pixel_icon(TIDAL_WALL)],
        "ability/whale": [pixel_icon(WHALE)],
    }
    sprites.update(skill_sprites())
    sprites.update(wind_sprites())
    sprites.update(fire_sprites())
    sprites.update(earth_sprites())
    sprites.update(blood_sprites())
    sprites.update(lightning_sprites())
    sprites.update(sound_sprites())
    sprites.update(lava_sprites())
    sprites.update(ink_sprites())
    sprites.update(shadow_sprites())
    sprites.update(time_sprites())
    for number in DIGITS:
        sprites[f"hud/key_{number}"] = [digit(number)]
    for name, frames in sprites.items():
        save(name, frames)
    return sprites


def preview(sprites, out, scale=5, element=""):
    """The assembled HUD on bright and dark backgrounds, at three moments of the loop."""
    rows = []
    for color, moment in (((126, 178, 255), 0), ((92, 132, 58), 11), ((24, 26, 32), 22)):
        canvas = Image.new("RGBA", (244, 44), (*color, 255))

        def put(name, x, y, frame=None):
            frames = sprites[name]
            canvas.alpha_composite(Image.fromarray(frames[(moment if frame is None else frame) % len(frames)], "RGBA"), (x, y))

        put(f"hud/{element}stream", 24, 20)
        if element not in ("wind_", "sound_", "lava_", "ink_", "shadow_", "time_"):
            put(f"hud/{element}orb_back", 6, 5)
            if element != "earth_":
                fill = sprites[f"hud/{element}orb_fill"]
                water = fill[moment % len(fill)].copy()
                water[:9] = 0
                canvas.alpha_composite(Image.fromarray(water, "RGBA"), (9, 8))
            put(f"hud/{element}orb_glass", 6, 5)
        icons = list(fire_icons.MOVES) if element == "fire_" else list(blood_icons.MOVES) if element == "blood_" else list(lightning_icons.MOVES) if element == "lightning_" else list(sound_icons.MOVES) if element == "sound_" else list(lava_icons.MOVES) if element == "lava_" else list(ink_icons.MOVES) if element == "ink_" else list(shadow_icons.MOVES) if element == "shadow_" else list(time_icons.MOVES) if element == "time_" else list(earth_icons.MOVES) if element == "earth_" else ["whirlball", "storm_eye", "balloon", "dead_air", "pinball", "cloud_steps", "wind_tunnel", "tornado", "cloud_dragon"] if element else ["water_shot", "undertow", "water_prison", "water_surf", "octopus", "tentacles", "mirror", "tidal_wall", "whale"]
        for slot in range(9):
            x = 45 + 20 * slot
            put(f"hud/{element}bubble" if slot < len(icons) else f"hud/{element}bubble_empty", x, 21)
            if slot < len(icons):
                put(f"ability/{icons[slot]}", x + 2, 23)
        put(f"hud/{element}ring", 41, 17)
        put("hud/key_1", 44, 20)
        rows.append(canvas)
    sheet = Image.new("RGBA", (244, 44 * len(rows)))
    for i, row in enumerate(rows):
        sheet.paste(row, (0, 44 * i))
    sheet.resize((sheet.width * scale, sheet.height * scale), Image.NEAREST).save(out)


if __name__ == "__main__":
    drawn = draw_all()
    print(f"{len(drawn)} sprites written to {SPRITES}")
    if "--preview" in sys.argv:
        out = sys.argv[sys.argv.index("--preview") + 1]
        preview(drawn, out)
        for kind in ("wind", "fire", "earth", "blood", "lightning", "sound", "lava", "ink", "shadow", "time"):
            preview(drawn, out.replace(".png", f"_{kind}.png"), element=f"{kind}_")
