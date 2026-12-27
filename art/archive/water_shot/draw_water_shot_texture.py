"""Draws the water shot test texture (64x32, box-UV areas for the core, shell and two tail pieces).

Usage: python tools/draw_water_shot_texture.py art/water_shot/water_shot.png
"""
import math
import sys
from pathlib import Path

from PIL import Image

WIDTH, HEIGHT = 64, 32

# x, y, width, height, alpha, palette from dark to light
AREAS = {
    "core": (0, 0, 24, 12, 235, [(24, 84, 170), (36, 116, 204), (62, 152, 230), (150, 214, 250)]),
    "shell": (24, 0, 32, 16, 105, [(60, 140, 220), (88, 172, 238), (130, 204, 250), (226, 248, 255)]),
    "tail1": (0, 16, 18, 9, 190, [(34, 104, 192), (54, 140, 222), (96, 184, 244), (190, 234, 255)]),
    "tail2": (18, 16, 14, 7, 150, [(54, 136, 218), (88, 174, 240), (138, 210, 252), (220, 246, 255)]),
}


def tone_at(x, y, width):
    # Whole waves across the width, so the wrap-around edge has no seam.
    turn = 2 * math.pi * x / width
    value = math.sin(2 * turn + y * 0.9) + 0.6 * math.sin(3 * turn - y * 1.3)
    if value > 1.25:
        return 3
    if value > 0.35:
        return 2
    return 1 if value > -0.7 else 0


def main():
    out = Path(sys.argv[1])
    out.parent.mkdir(parents=True, exist_ok=True)
    image = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))
    for left, top, width, height, alpha, palette in AREAS.values():
        for y in range(height):
            for x in range(width):
                tone = tone_at(x, y, width)
                opacity = min(255, alpha + (40 if tone == 3 else 0))
                image.putpixel((left + x, top + y), (*palette[tone], opacity))
    image.save(out)
    print(f"saved {out} {image.size}")


if __name__ == "__main__":
    main()
