"""The icons of lava, put together from shapes, for draw_bending_hud.py. The numbers are tones of the ramp, dark to bright."""
import math

from blood_icons import star
from icon_shapes import Icon


def volcano(icon, x=0.0, y=0.0, size=1.0, tone=2):
    """A cone with a stream of lava down its middle."""
    shape = [(5.2, 6), (10.8, 6), (12.4, 9.4), (15.6, 15), (0.4, 15), (3.6, 9.4)]
    icon.poly([(8 + (px - 8) * size + x, 15 + (py - 15) * size + y) for px, py in shape], tone)
    stream = [(7, 6.2), (8.4, 8.6), (7.2, 11), (8.8, 14.4)]
    icon.line([(8 + (px - 8) * size + x, 15 + (py - 15) * size + y) for px, py in stream], 5, 2.2 * size)
    return icon.line([(8 + (px - 8) * size + x, 15 + (py - 15) * size + y) for px, py in ((5.6, 6.2), (10.4, 6.2))], 6, 1.4)


def blob(icon, cx, cy, radius):
    """A ball of lava with dark plates on it."""
    icon.disc(cx, cy, radius, 4)
    icon.disc(cx + radius * 0.1, cy + radius * 0.1, radius * 0.62, 5, False)
    return icon.disc(cx + radius * 0.2, cy + radius * 0.2, radius * 0.3, 6, False)


def shard(icon, points, tone=2):
    """A splinter of black glass with one bright edge."""
    return icon.poly(points, tone).line([points[0], points[1]], 5, 0.9)


def wave(icon, y, tone=5, width=2.0):
    points = [(0.6 + i * 0.5, y + 1.1 * math.sin(i * 0.8)) for i in range(31)]
    return icon.line(points, tone, width)


MOVES = {name: icon.rows() for name, icon in {
    # It flies up to the right with a tail of drops.
    "magma_bomb": blob(Icon().line([(1.4, 14.6), (7, 9)], 3, 4.4).line([(3.2, 12.8), (8, 8)], 4, 2.6).line([(0.9, 9.4), (4.4, 7.4)], 4, 1.3).line([(6.6, 15.1), (8.6, 11.6)], 4, 1.3), 10.4, 5.8, 4.7),
    # A board on a wave.
    "lava_surf": wave(wave(Icon(), 14.2, 3, 2.6), 11.8, 5, 2.4).poly([(1.4, 6.4), (11.4, 6.4), (15.2, 3.6), (12.6, 9.4), (3, 9.4)], 2).line([(2, 6.6), (11.4, 6.6), (14.6, 4.2)], 6, 1.1).dots(4, (1, 9), (0, 7), (1, 3), (3, 1)),
    # A shell with glowing seams.
    "obsidian": Icon().poly([(8, 0.6), (13.4, 3.4), (15, 9), (12, 14.8), (4, 14.8), (1, 9), (2.6, 3.4)], 2).line([(8, 1), (6.6, 5.6), (9.4, 8.4), (7.4, 11.6), (8.6, 14.6)], 5, 1.4)
        .line([(6.6, 5.6), (2, 7.4)], 5, 1.2).line([(9.4, 8.4), (14.2, 7.2)], 5, 1.2).dots(6, (6, 5), (9, 8), (7, 11)),
    # Two hands reach out of a lake.
    "floor_is_lava": wave(Icon().poly([(0.4, 11), (15.6, 11), (14, 15.4), (2, 15.4)], 4), 11.2, 6, 1.6).line([(5, 11), (5, 4.4)], 2, 2.6).line([(3.4, 5), (3, 2)], 2, 1.2).line([(5, 4.6), (5.2, 1)], 2, 1.2).line([(6.4, 5), (7.4, 2.2)], 2, 1.2)
        .line([(11.4, 11), (11.4, 7.6)], 2, 2.4).line([(10, 8), (9.6, 5.8)], 2, 1.1).line([(11.6, 7.6), (11.8, 5)], 2, 1.1).line([(12.8, 8), (13.8, 6)], 2, 1.1).dots(3, (5, 13), (10, 14), (8, 13)),
    "volcano": volcano(Icon()).line([(8, 5.4), (8, 1.4)], 5, 2.2).line([(6.4, 4.6), (3.4, 2)], 4, 1.5).line([(9.6, 4.6), (12.6, 2)], 4, 1.5).dots(6, (7, 2), (8, 2), (2, 2), (13, 2), (1, 5), (14, 5)),
}.items()}

# The skill tree.
SKILLS = {name: icon.rows() for name, icon in {
    # A ball of rock, cut open to its core.
    "molten_core": Icon().disc(8, 8, 7, 2).disc(8, 8, 4.9, 4, False).disc(8, 8, 3.1, 5, False).disc(8, 8, 1.5, 6, False).poly([(8, 8), (16, 1), (16, 8)], 2),
    # A splash that reaches far to both sides.
    "heavy_magma": Icon().poly([(0.4, 14.8), (2, 11), (4.6, 12), (6, 8.4), (10, 8.4), (11.4, 12), (14, 11), (15.6, 14.8)], 4).disc(8, 5, 3.4, 5).disc(8.6, 5.6, 1.4, 6, False).disc(1.6, 7.4, 1.3, 5).disc(14.4, 7.4, 1.3, 5),
    "quick_melt": blob(Icon(), 5.8, 9.2, 5.2).line([(11, 9.4), (13, 7), (15, 9.4)], 5, 1.4).line([(11, 5.4), (13, 3), (15, 5.4)], 6, 1.4),
    # Lava that hangs down in strings.
    "sticky_lava": Icon().poly([(0.6, 1), (15.4, 1), (15.4, 5), (0.6, 5)], 4).line([(3, 4), (3, 10)], 4, 2.6).line([(8, 4), (8, 13)], 5, 2.8).line([(13, 4), (13, 8.4)], 4, 2.6).disc(3, 10.4, 1.8, 5).disc(8, 13, 2.2, 5).disc(13, 8.8, 1.7, 5).dots(6, (8, 12), (3, 10), (13, 8)),
    # One that turns into many.
    "cluster": blob(Icon(), 8, 8.4, 3.4).disc(2.6, 3, 1.8, 5).disc(13.4, 3, 1.8, 5).disc(1.8, 10.4, 1.7, 5).disc(14.2, 10.4, 1.7, 5).disc(5, 14.4, 1.5, 5).disc(11, 14.4, 1.5, 5).disc(8, 1.8, 1.6, 5),
    "chain_eruption": blob(Icon().line([(3.6, 12.4), (5.6, 5.4), (9.4, 9.4), (12, 3.6)], 3, 1.5), 3.4, 12.4, 2.9).disc(9, 9.4, 2.4, 5).disc(12.6, 3.4, 2.4, 6),
    "fast_flow": wave(wave(Icon(), 13.4, 3, 2.2), 9.6, 4, 2.2).poly([(7, 0.8), (15, 4), (7, 7.2), (9, 4)], 6, False).line([(1, 4), (8, 4)], 5, 1.8),
    # A stone that gives off heat.
    "warm_stone": Icon().poly([(3, 9), (6, 7.4), (11, 7.6), (14.4, 10.4), (13.4, 14.6), (3, 14.8), (1.4, 12)], 2).line([(4, 11), (7, 12.4), (9, 10.6), (12.4, 12.4)], 5, 1.2).line([(4.4, 5.6), (3.6, 3.8), (5, 2.4), (4.4, 0.6)], 4, 1.2)
        .line([(8.4, 5.6), (7.6, 3.8), (9, 2.4), (8.4, 0.6)], 6, 1.2).line([(12.4, 5.6), (11.6, 3.8), (13, 2.4), (12.4, 0.6)], 4, 1.2),
    # A trail with flames on it.
    "burning_wake": Icon().poly([(0.6, 15), (6.4, 6.4), (9.6, 6.4), (15.4, 15)], 4).poly([(5, 15), (7.4, 8), (8.6, 8), (11, 15)], 6, False).poly([(1.6, 10), (0.6, 6), (3, 7), (3.6, 2.4), (6, 6.4), (4.4, 9.4)], 5)
        .poly([(14.4, 10), (15.4, 6), (13, 7), (12.4, 2.4), (10, 6.4), (11.6, 9.4)], 5),
    # Ground that breaks open.
    "restless_earth": Icon().poly([(0.4, 6), (6, 6), (4.6, 9), (6.8, 11.4), (5, 15.4), (0.4, 15.4)], 2).poly([(15.6, 6), (9.4, 6), (8, 9), (10.2, 11.4), (8.6, 15.4), (15.6, 15.4)], 2).line([(7.6, 6), (6.4, 9), (8.6, 11.4), (6.8, 15)], 5, 1.7)
        .line([(7.8, 4.4), (7.8, 0.8)], 6, 1.4).line([(4, 4), (2.4, 1.6)], 5, 1.3).line([(11.6, 4), (13.2, 1.6)], 5, 1.3),
    # A wave that throws drops ahead.
    "breaking_wave": Icon().poly([(0.6, 15), (0.8, 8), (3.4, 3.6), (8, 2), (11.4, 3.8), (11.8, 6.8), (9.6, 5.6), (7, 6.6), (6.8, 10), (10, 13), (15.4, 15)], 4).line([(1.8, 12), (2.4, 7.6), (5, 4.4), (9, 3.4)], 6, 1.2).dots(5, (13, 3), (14, 5), (12, 9), (14, 9), (15, 2)),
    "thick_crust": Icon().ring(8, 8, 6.2, 2, 2.8).ring(8, 8, 4.2, 5, 1.2).ring(8, 8, 2.4, 3, 2.0).disc(8, 8, 1.4, 6, False),
    "sharp_glass": shard(shard(shard(Icon(), [(8, 0.4), (10.4, 9), (8, 15.6), (5.8, 9)]), [(1, 3.4), (5, 9), (5.8, 14), (2.4, 10)]), [(15, 3.4), (13.6, 10), (10.2, 14), (11, 9)]).line([(8, 1.4), (8, 13.6)], 6, 0.9),
    "wide_pool": wave(Icon().poly([(3, 6), (13, 6), (15.6, 8.4), (13, 11), (3, 11), (0.4, 8.4)], 4), 8.4, 6, 1.2).line([(5.4, 14), (0.8, 14)], 5, 1.4).line([(2.6, 12.2), (0.8, 14), (2.6, 15.8)], 5, 1.2).line([(10.6, 14), (15.2, 14)], 5, 1.4).line([(13.4, 12.2), (15.2, 14), (13.4, 15.8)], 5, 1.2)
        .disc(5, 3, 1.4, 5).disc(10.6, 2, 1.1, 5),
    # Somebody's foot stuck in stone, seen as an hourglass of lava.
    "slow_cooling": Icon().poly([(2.6, 0.8), (13.4, 0.8), (13.4, 3), (2.6, 3)], 3).poly([(2.6, 13), (13.4, 13), (13.4, 15.2), (2.6, 15.2)], 3).poly([(4, 3), (12, 3), (8.8, 8), (12, 13), (4, 13), (7.2, 8)], 2).poly([(5.4, 5), (10.6, 5), (8, 8.4)], 5, False)
        .poly([(8, 9.6), (11, 13), (5, 13)], 6, False),
    # A mountain that throws its largest bomb last.
    "last_gasp": blob(volcano(Icon(), 0, 0.6, 0.62), 8, 4.2, 3.7).poly(star(3, 0.8, 1.8, 0.2, 2.2, 6), 6, False).poly(star(3, 0.8, 1.8, 0.2, 13.8, 6), 6, False),
}.items()}
