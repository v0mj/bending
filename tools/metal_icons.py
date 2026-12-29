"""The icons of metal, put together from shapes, for draw_bending_hud.py. The numbers are tones of the ramp, dark to bright."""
import math

from blood_icons import star
from icon_shapes import Icon


def anvil(icon, x=0.0, y=0.0, wide=1.0, tone=4):
    """Seen from the side, with the horn on the right."""
    shape = [(1.4, 3.6), (11, 3.6), (15.4, 4.6), (11, 8), (9.6, 8), (9.6, 10), (12, 12.4), (12, 14), (3, 14), (3, 12.4), (5.4, 10), (5.4, 7.4), (1.4, 6.6)]
    return icon.poly([(8 + (px - 8) * wide + x, py + y) for px, py in shape], tone)


def horseshoe(icon, cx, cy, size, tone=4):
    """A magnet with its poles down. They are bright."""
    icon.ring(cx, cy, 4.2 * size, tone, 3.2 * size)
    icon.tones[icon.y > cy] = -1
    for side in (-1, 1):
        icon.poly([(cx + side * 2.6 * size, cy), (cx + side * 5.8 * size, cy), (cx + side * 5.8 * size, cy + 3.4 * size), (cx + side * 2.6 * size, cy + 3.4 * size)], tone)
        icon.poly([(cx + side * 2.6 * size, cy + 3.4 * size), (cx + side * 5.8 * size, cy + 3.4 * size), (cx + side * 5.8 * size, cy + 6 * size), (cx + side * 2.6 * size, cy + 6 * size)], 6, False)
    return icon


def gear(icon, cx, cy, radius, teeth, tone):
    points = []
    for i in range(teeth * 4):
        far = radius if i % 4 < 2 else radius * 0.74
        angle = 2 * math.pi * (i + 0.5) / (teeth * 4)
        points.append((cx + far * math.cos(angle), cy + far * math.sin(angle)))
    return icon.poly(points, tone).cut(cx, cy, radius * 0.34)


def swirl(icon, tone=5, width=2.4):
    return icon.line([(1.4, 12.6), (4.4, 13.8), (7.6, 12.2), (9, 9.4), (7.6, 6.6), (6.8, 4.2), (8.8, 2.2), (11.8, 2.2), (14.8, 4.4)], 2, width + 1.4) \
        .line([(1.4, 12.6), (4.4, 13.8), (7.6, 12.2), (9, 9.4), (7.6, 6.6), (6.8, 4.2), (8.8, 2.2), (11.8, 2.2), (14.8, 4.4)], tone, width)


MOVES = {name: icon.rows() for name, icon in {
    "steel_ribbon": swirl(Icon()).line([(3.4, 13), (6.4, 12.4)], 6, 1.1).line([(7.6, 4), (9.6, 2.4)], 6, 1.1).poly([(12, 1), (15.6, 4.8), (11.4, 4.4)], 6, False),
    # A hook that flies off on its cable.
    "cables": Icon().line([(0.8, 15.2), (3.4, 11.4), (5.4, 11.2), (9, 7)], 3, 1.8).dots(5, (2, 12), (4, 11), (6, 9)).poly([(8, 8.8), (7.2, 6.6), (13, 1), (15, 3), (9.4, 8.8)], 5)
        .line([(9.4, 1.6), (13.6, 2.4)], 6, 1.5).line([(14.6, 6.6), (13.8, 2.4)], 6, 1.5).line([(9.4, 1.6), (8.4, 3.4)], 5, 1.4).line([(14.6, 6.6), (12.6, 7.6)], 5, 1.4),
    "magnet": horseshoe(Icon(), 8, 6.6, 1.0).line([(3.8, 14.2), (3.8, 15.2)], 5).line([(12.2, 14.2), (12.2, 15.2)], 5),
    # Two plates that press something together.
    "crusher": Icon().poly([(0.8, 2), (4.8, 3.4), (4.8, 12.6), (0.8, 14)], 4).poly([(15.2, 2), (11.2, 3.4), (11.2, 12.6), (15.2, 14)], 4).dots(6, (2, 5), (2, 10), (13, 5), (13, 10))
        .poly(star(8, 1.2, 3.0, 0.0, 8, 8), 6, False).line([(8, 1.6), (8, 3.6)], 5).line([(8, 12.4), (8, 14.4)], 5),
    "anvil": anvil(Icon(), 0, 0.6, 1.0, 4).line([(5, 1), (5, 2.4)], 6).line([(8, 0.4), (8, 2.4)], 6).line([(11, 1), (11, 2.4)], 6),
}.items()}

# The skill tree.
SKILLS = {name: icon.rows() for name, icon in {
    # A breastplate with a crack.
    "cold_iron": Icon().poly([(2, 2.4), (5.4, 1.6), (6.4, 3.6), (9.6, 3.6), (10.6, 1.6), (14, 2.4), (13.2, 7), (12.4, 14), (3.6, 14), (2.8, 7)], 4)
        .line([(8.8, 3.6), (7, 6.6), (9.4, 8.6), (7.4, 11), (8.6, 14)], 6, 1.2),
    "long_ribbon": Icon().line([(0.8, 9.6), (3, 6.4), (5.2, 9.6), (7.4, 12.8), (9.6, 9.6), (11.8, 6.4), (14, 9.6)], 5, 2.2).line([(2, 2.6), (14, 2.6)], 4, 1.2).line([(11.6, 0.8), (14, 2.6), (11.6, 4.6)], 4, 1.2),
    "quick_temper": Icon().poly([(5, 15), (1.6, 11.4), (2.4, 7.4), (4.6, 4.4), (5.2, 0.8), (8.4, 4.4), (9.6, 8.4), (9, 12.6)], 4).poly([(5.2, 14), (4, 11.4), (5.6, 7.8), (7.4, 11)], 6, False)
        .line([(10.8, 9.6), (12.9, 7.2), (15, 9.6)], 5, 1.4).line([(10.8, 5.6), (12.9, 3.2), (15, 5.6)], 6, 1.4),
    "sharp_edge": Icon().poly([(14.8, 1.2), (14.2, 5), (6.6, 12.6), (3.4, 9.4), (11, 1.8)], 5).line([(13.4, 2.6), (5.4, 10.6)], 6, 1.0).line([(1.8, 9.4), (6.6, 14.2)], 3, 1.6).line([(3.4, 12.6), (1.2, 14.8)], 4, 1.8),
    "razor_plates": Icon().poly(star(4, 2.6, 7.6, 0.4), 4).poly(star(4, 1.4, 4.6, 0.4), 6, False).disc(8, 8, 1.2, 1, False),
    # It comes back the way it went.
    "snapback": Icon().line([(1.6, 4), (9.6, 4), (13, 5.6), (13.8, 8), (13, 10.4), (9.6, 12), (5, 12)], 5, 2.2).poly([(5.8, 8), (0.8, 12), (5.8, 16)], 6, False),
    "long_cable": Icon().ring(8, 8, 6.4, 3, 1.8).ring(8, 8, 4.0, 5, 1.8).ring(8, 8, 1.7, 4, 1.4).line([(12.6, 12.6), (15.2, 15.2)], 5, 1.8),
    # An oil can.
    "well_oiled": Icon().poly([(1.4, 8), (9, 8), (10, 14.4), (0.6, 14.4)], 4).poly([(4, 8), (6.4, 8), (13.6, 2.4), (12.8, 1.4)], 5, False).line([(2.4, 6.6), (8, 6.6)], 3, 1.4).drop(13.6, 9, 1.7, 5),
    "strong_magnet": horseshoe(Icon(), 6.4, 6.0, 0.86).line([(13, 8.6), (13, 14.6)], 6, 1.5).line([(10.4, 11.6), (15.6, 11.6)], 6, 1.5),
    "clockwork": gear(gear(Icon(), 6.2, 6.4, 5.6, 8, 4), 12, 12, 3.6, 6, 5),
    # Everything flies away from the middle.
    "polarity": Icon().disc(8, 8, 2.4, 5).poly([(0.4, 8), (4, 5.2), (4, 10.8)], 5, False).poly([(15.6, 8), (12, 5.2), (12, 10.8)], 5, False)
        .poly([(8, 0.4), (5.2, 4), (10.8, 4)], 5, False).poly([(8, 15.6), (5.2, 12), (10.8, 12)], 5, False).line([(6.8, 8), (9.2, 8)], 1, 1.0),
    "heavy_plates": Icon().poly([(3, 11), (15.4, 11), (13, 15), (0.6, 15)], 3).poly([(3, 6), (15.4, 6), (13, 10), (0.6, 10)], 4).poly([(3, 1), (15.4, 1), (13, 5), (0.6, 5)], 5)
        .dots(1, (4, 3), (11, 3), (4, 8), (11, 8), (4, 13), (11, 13)),
    # A clamp with its screw.
    "vice": Icon().line([(11.6, 2.4), (3, 2.4), (3, 13.6), (7.4, 13.6)], 4, 2.6).line([(11.4, 1.4), (11.4, 5.6)], 5, 2.6).line([(11.4, 9.4), (11.4, 14.6)], 5, 1.6).line([(8.6, 15), (14.2, 15)], 4, 1.4)
        .line([(9.4, 9), (13.4, 9)], 6, 1.6),
    "broad_anvil": anvil(Icon(), 0, -0.4, 0.86, 4).line([(1, 15), (15, 15)], 5, 1.2).line([(3, 13), (0.8, 15)], 5, 1.1).line([(13, 13), (15.2, 15)], 5, 1.1),
    # A bar that gives off heat.
    "white_hot": Icon().poly([(3.4, 9), (12.6, 9), (15, 14.4), (1, 14.4)], 5).poly([(4.6, 10), (11.4, 10), (12.4, 12.4), (3.6, 12.4)], 6, False)
        .line([(4.4, 7), (3.4, 5), (5, 3.2), (4.2, 1.2)], 4, 1.3).line([(8.4, 7), (7.4, 5), (9, 3.2), (8.2, 1.2)], 5, 1.3).line([(12.4, 7), (11.4, 5), (13, 3.2), (12.2, 1.2)], 4, 1.3),
    # A hammer that comes down again.
    "second_clang": Icon().line([(14.8, 14.8), (7.4, 7.4)], 3, 2.2).poly([(9.8, 2.8), (12.8, 5.8), (5.8, 12.8), (2.8, 9.8)], 5).line([(1, 5.6), (2.8, 6.4)], 6, 1.2).line([(3.6, 2.2), (4.8, 4)], 6, 1.2).line([(7.4, 0.6), (7.4, 2.4)], 6, 1.2)
        .line([(0.6, 13.6), (2.4, 13.2)], 6, 1.2),
}.items()}
