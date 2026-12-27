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

SPRITES = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalmod/textures/gui/sprites"
TAU = 2 * np.pi

# Water ramp, deep to foam. Every sprite uses it, so the HUD reads as one material.
RAMP = np.array([
    (10, 34, 78), (16, 62, 126), (24, 100, 178), (38, 146, 220),
    (92, 196, 245), (176, 234, 255), (244, 254, 255),
], dtype=float)
OUTLINE = (5, 18, 40)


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
    paint(image, inner, (9, 28, 62), 225)
    paint(image, inner & (dy > 2.5), (13, 42, 88), 225)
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
    paint(image, r <= 16.2, (8, 22, 50), 215)
    paint(image, (r <= 16.2) & (y > 24), (11, 32, 70), 215)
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


def node(size, rim_tone):
    """A bubble of the skill tree without water in it."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    light = -(dx + dy) / (np.maximum(r, 0.01) * np.sqrt(2))
    radius = size / 2 - 0.6
    image = blank(size, size)
    paint(image, r <= radius, OUTLINE, 240)
    paint_tone(image, (r <= radius - 1) & (r > radius - 2.6), rim_tone + 1.6 * light, 255)
    inner = r <= radius - 2.6
    paint(image, inner, (9, 26, 58), 240)
    paint(image, inner & (dy > size * 0.14), (12, 36, 76), 240)
    return image


def node_full_frame(t, size):
    """The same bubble filled with slowly turning water. It stays dark enough for the icon."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    angle = np.arctan2(dy, dx)
    light = -(dx + dy) / (np.maximum(r, 0.01) * np.sqrt(2))
    radius = size / 2 - 0.6
    image = blank(size, size)
    paint(image, r <= radius, OUTLINE, 255)
    swirl = np.sin(2 * angle + r * 0.55 - TAU * t) + 0.5 * np.sin(3 * angle - r * 0.4 + TAU * t)
    tone = 1.7 + 0.75 * swirl + 1.5 * np.clip((r - size * 0.27) / (size * 0.2), 0, 1)
    paint_tone(image, r <= radius - 1, np.clip(tone, 1, 3.9), 255)
    paint_tone(image, (r <= radius - 1) & (r > radius - 2.6), 4.6 + 1.9 * light, 255)
    degrees = np.degrees(angle)
    paint(image, (r <= radius - 3.6) & (r > radius - 5) & (degrees > -160) & (degrees < -115), RAMP[6], 235)
    return image


def skill_ring_frame(t, size):
    """Two crests that chase each other around a bubble that can be learned."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    r = np.hypot(dx, dy)
    phase = np.mod(2 * np.arctan2(dy, dx) - TAU * t, TAU) / TAU
    base = size / 2 - 3.6
    image = blank(size, size)
    band = (r >= base) & (r <= base + 0.8 + 2.2 * phase ** 1.6)
    paint_tone(image, band, 3.4 + 3.2 * phase, 255)
    return image


def puff(size):
    """A flat puff, white so that the screen can give it any shade of water."""
    x, y = grid(size, size)
    dx, dy = x - size / 2, y - size / 2
    image = blank(size, size)
    inside = np.hypot(dx, dy) <= size / 2 + 0.1
    paint(image, inside, (255, 255, 255))
    paint(image, inside & (dx + dy > size * 0.32), (212, 222, 236))
    return image


def skill_sprites():
    sprites = {f"skill/{name}": [pixel_icon(rows)] for name, rows in SKILLS.items()}
    sprites["skill/perfect_rhythm"] = [push_and_pull()]
    for name, frames in sprites.items():
        assert frames[0].shape == (16, 16, 4), name
    for suffix, size in (("", 30), ("_big", 38)):
        sprites[f"skill/node{suffix}"] = [node(size, 1.6)]
        sprites[f"skill/node_open{suffix}"] = [node(size, 3.6)]
        sprites[f"skill/node_full{suffix}"] = [node_full_frame(i / 40, size) for i in range(40)]
        sprites[f"skill/ring{suffix}"] = [skill_ring_frame(i / 20, size + 8) for i in range(20)]
    for size in (3, 5, 7, 9):
        sprites[f"skill/puff_{size}"] = [puff(size)]
    return sprites


def draw_all():
    loop = [i / 32 for i in range(32)]
    sprites = {
        "hud/stream": [stream_frame(t) for t in loop],
        "hud/bubble": [bubble()],
        "hud/bubble_empty": [small_bubble()],
        "hud/ring": [ring_frame(i / 16) for i in range(16)],
        "hud/orb_back": [orb_back()],
        "hud/orb_water": [orb_water_frame(i / 48) for i in range(48)],
        "hud/orb_glass": [orb_glass()],
        "ability/water_shot": [pixel_icon(WATER_SHOT)],
        "ability/undertow": [pixel_icon(UNDERTOW)],
        "ability/water_prison": [pixel_icon(WATER_PRISON)],
        "ability/water_surf": [pixel_icon(WATER_SURF)],
        "ability/octopus": [pixel_icon(OCTOPUS)],
        "ability/tentacles": [pixel_icon(TENTACLES)],
    }
    sprites.update(skill_sprites())
    for number in DIGITS:
        sprites[f"hud/key_{number}"] = [digit(number)]
    for name, frames in sprites.items():
        save(name, frames)
    return sprites


def preview(sprites, out, scale=5):
    """The assembled HUD on bright and dark backgrounds, at three moments of the loop."""
    rows = []
    for color, moment in (((126, 178, 255), 0), ((92, 132, 58), 11), ((24, 26, 32), 22)):
        canvas = Image.new("RGBA", (244, 44), (*color, 255))

        def put(name, x, y, frame=None):
            frames = sprites[name]
            canvas.alpha_composite(Image.fromarray(frames[(moment if frame is None else frame) % len(frames)], "RGBA"), (x, y))

        put("hud/stream", 24, 20)
        put("hud/orb_back", 6, 5)
        water = sprites["hud/orb_water"][moment % 48].copy()
        water[:9] = 0
        canvas.alpha_composite(Image.fromarray(water, "RGBA"), (9, 8))
        put("hud/orb_glass", 6, 5)
        for slot in range(9):
            x = 45 + 20 * slot
            put("hud/bubble" if slot == 0 else "hud/bubble_empty", x, 21)
        put("hud/ring", 41, 17)
        put("ability/water_shot", 47, 23)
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
        preview(drawn, sys.argv[sys.argv.index("--preview") + 1])
