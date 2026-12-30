"""The icons of time, put together from shapes, for draw_bending_hud.py. The numbers are tones of the ramp, dark to bright."""
import math

import numpy as np

from icon_shapes import Icon
from shadow_icons import person


def way(cx, cy, hour, length):
    """The end of a hand that points to an hour."""
    angle = math.tau * hour / 12
    return cx + length * math.sin(angle), cy - length * math.cos(angle)


def clock(icon, cx=8, cy=8, radius=7.0, hour=10, minute=2, face=1):
    icon.disc(cx, cy, radius, 4).disc(cx, cy, radius - 1.5, face, False)
    if radius > 5:
        for mark in (0, 3, 6, 9):
            x, y = way(cx, cy, mark, radius - 2.4)
            icon.disc(x, y, 0.75, 4, False)
    icon.line([(cx, cy), way(cx, cy, hour, radius * 0.42)], 5, 1.4)
    return icon.line([(cx, cy), way(cx, cy, minute, radius * 0.64)], 6, 1.2)


def gear(icon, cx, cy, radius, teeth, tone=3, hole=0.36):
    dx, dy = icon.x - cx, icon.y - cy
    r, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    icon.fill(r <= np.where(np.cos(teeth * angle) > 0, radius, radius * 0.76), tone)
    return icon.cut(cx, cy, radius * hole)


def arrow(icon, cx, cy, radius, start, end, tone=5, width=1.5):
    """A curved arrow from one hour to another. Backward when the second is smaller."""
    steps = [start + (end - start) * i / 14 for i in range(15)]
    icon.line([way(cx, cy, step, radius) for step in steps], tone, width)
    tip = way(cx, cy, end, radius)
    turn = 1 if end > start else -1
    along = math.tau * end / 12
    ahead = (math.cos(along) * turn, math.sin(along) * turn)
    out = (math.sin(along), -math.cos(along))
    return icon.poly([(tip[0] + ahead[0] * 3.0, tip[1] + ahead[1] * 3.0), (tip[0] + out[0] * 2.7, tip[1] + out[1] * 2.7), (tip[0] - out[0] * 2.7, tip[1] - out[1] * 2.7)], 6, False)


def glass(icon, cx=8, top=1, low=15, wide=5.0):
    """An hourglass."""
    middle = (top + low) / 2
    icon.poly([(cx - wide * 0.8, top + 1), (cx + wide * 0.8, top + 1), (cx + 0.7, middle), (cx + wide * 0.8, low - 1), (cx - wide * 0.8, low - 1), (cx - 0.7, middle)], 1, False)
    icon.poly([(cx - wide * 0.55, top + 3), (cx + wide * 0.55, top + 3), (cx, middle)], 5, False)
    icon.poly([(cx, middle + 1.6), (cx + wide * 0.75, low - 1), (cx - wide * 0.75, low - 1)], 5, False)
    icon.line([(cx - wide, top + 0.6), (cx + wide, top + 0.6)], 4, 1.8)
    return icon.line([(cx - wide, low - 0.6), (cx + wide, low - 0.6)], 3, 1.8)


def blade(icon, tail, tip, tone=5):
    """The hand of a clock that is a weapon."""
    dx, dy = tip[0] - tail[0], tip[1] - tail[1]
    length = math.hypot(dx, dy)
    ax, ay = dx / length, dy / length
    sx, sy = -ay, ax
    mid = (tail[0] + dx * 0.62, tail[1] + dy * 0.62)
    icon.line([tail, tip], 3, 1.7)
    icon.poly([tip, (mid[0] + sx * 2.3, mid[1] + sy * 2.3), (mid[0] - ax * 2.4, mid[1] - ay * 2.4), (mid[0] - sx * 2.3, mid[1] - sy * 2.3)], tone)
    return icon.disc(tail[0], tail[1], 1.7, 4).disc(tail[0], tail[1], 0.6, 1, False)


def plus(icon, x, y, tone=6):
    return icon.line([(x - 2, y), (x + 2, y)], tone, 1.2).line([(x, y - 2), (x, y + 2)], tone, 1.2)


MOVES = {name: icon.rows() for name, icon in {
    "second_hand": arrow(arrow(blade(Icon(), (3.6, 12.4), (13.8, 2.2)), 8, 8, 7.0, 3.6, 5.2, 3, 1.1), 8, 8, 7.0, 9.6, 11.0, 3, 1.1),
    "pause": Icon().ring(8, 8, 7.1, 4, 1.5).poly([(4.4, 4), (7, 4), (7, 12), (4.4, 12)], 5).poly([(9, 4), (11.6, 4), (11.6, 12), (9, 12)], 5),
    # A snail would do, but a bubble with a clock in it says more.
    "slow_zone": clock(Icon().poly([(0.8, 14.6), (1, 8), (3.6, 3.2), (8, 1.4), (12.4, 3.2), (15, 8), (15.2, 14.6)], 2), 8, 9, 4.6, 9, 12).line([(3, 7), (5, 4)], 6, 1.0),
    # Feet on a clock that flies.
    "clock_ride": Icon().poly([(2, 10.4), (5, 8.4), (11, 8.4), (14, 10.4), (11, 12.6), (5, 12.6)], 4).poly([(4.4, 10.4), (6, 9.4), (10, 9.4), (11.6, 10.4), (10, 11.6), (6, 11.6)], 1, False).line([(8, 10.4), (10.4, 10)], 6, 1.0).disc(8.6, 1.9, 1.7, 5).line([(8.4, 4), (7.6, 6.6)], 5, 2.2).line([(7.6, 6.6), (5.8, 9)], 5, 1.4).line([(7.8, 6.6), (10, 9)], 5, 1.4).line([(8.4, 4.4), (12, 3.6)], 5, 1.1).line([(0.4, 13.8), (4, 13.8)], 3, 1.0).line([(1.4, 15.4), (7, 15.4)], 3, 1.0),
    "rewind": arrow(Icon().line([(8, 8), (8, 4.4)], 6, 1.4).line([(8, 8), (10.6, 9.4)], 5, 1.4), 8, 8, 6.0, 13.4, 3.4, 4, 1.9),
    "fast_forward": Icon().poly([(0.8, 2.4), (7.6, 8), (0.8, 13.6)], 4).poly([(7.8, 2.4), (15, 8), (7.8, 13.6)], 5),
    "clock_face": Icon().poly([(0.6, 9.4), (4, 6), (12, 6), (15.4, 9.4), (12, 13.4), (4, 13.4)], 3).poly([(2.6, 9.4), (5, 7.2), (11, 7.2), (13.4, 9.4), (11, 12.2), (5, 12.2)], 1, False).poly([(8, 9.6), (13.4, 9.2), (11, 7.2)], 4, False).line([(8, 9.6), (13.2, 9)], 6, 1.2).line([(8, 9.6), (8, 1)], 5, 1.4).dots(6, (7, 0), (8, 0), (7, 1), (8, 1)).dots(5, (3, 9), (7, 12), (8, 12)),
    # Oneself twice.
    "past_self": person(person(Icon(), 5.4, 2.2, 1.02, 2), 10.6, 2.8, 1.02, 5),
    "time_stop": clock(Icon(), 8, 8, 7.4, 12, 12, 0).line([(3.4, 12.6), (12.6, 3.4)], 6, 1.3),
}.items()}

# The skill tree.
SKILLS = {name: icon.rows() for name, icon in {
    "first_tick": clock(Icon(), 8, 8, 7.4, 12, 1),
    "sharp_hand": plus(blade(Icon(), (3, 13), (13, 3)), 13, 13),
    "long_sweep": clock(Icon().ring(8, 8, 7.4, 3, 1.1), 8, 8, 4.6, 12, 3).line([(8, 8), (14.6, 4.4)], 6, 1.3).dots(5, (8, 0), (7, 15), (0, 8), (15, 7)),
    # The key of a toy.
    "winding": arrow(Icon().disc(5, 5, 3.4, 4).disc(11, 5, 3.4, 4).cut(5, 5, 1.5).cut(11, 5, 1.5).line([(8, 6), (8, 13)], 5, 2.2).line([(6, 14), (10, 14)], 4, 2.2), 8, 8, 7.0, 3.6, 5.4, 6, 1.1),
    "loud_echo": person(person(person(Icon(), 3.6, 3.4, 0.9, 1), 7.6, 3, 0.95, 3), 11.8, 2.4, 1.0, 5),
    "once_more": arrow(arrow(blade(Icon(), (5.4, 10.6), (11.4, 4.6)), 8, 8, 6.8, 1.6, 4.8, 5, 1.3), 8, 8, 6.8, 7.6, 10.8, 5, 1.3),
    "long_pause": plus(Icon().poly([(2, 2), (5, 2), (5, 13), (2, 13)], 5).poly([(7.4, 2), (10.4, 2), (10.4, 13), (7.4, 13)], 5), 13.4, 13),
    "wide_zone": Icon().poly([(1.6, 11), (2, 6.6), (4.4, 3), (8, 1.6), (11.6, 3), (14, 6.6), (14.4, 11)], 2).line([(4, 6), (6, 3.8)], 6, 1.1).disc(8, 7.4, 1.5, 5).line([(1, 14), (15, 14)], 5, 1.3).line([(2.8, 12.4), (1, 14), (2.8, 15.6)], 5, 1.1).line([(13.2, 12.4), (15, 14), (13.2, 15.6)], 5, 1.1),
    # Blows that pile up like coins.
    "interest": Icon().poly([(1, 11.4), (8.6, 11.4), (8.6, 14.8), (1, 14.8)], 3).poly([(1.6, 7.8), (9.2, 7.8), (9.2, 11), (1.6, 11)], 4).poly([(1, 4.2), (8.6, 4.2), (8.6, 7.4), (1, 7.4)], 5).line([(12.6, 14), (12.6, 4)], 6, 1.6).line([(10.2, 6.4), (12.6, 3), (15, 6.4)], 6, 1.5),
    "long_stop": plus(clock(Icon(), 6.6, 6.8, 6.2, 12, 12, 0).line([(2.8, 10.6), (10.4, 3)], 6, 1.2), 13.2, 13.2),
    "double_pause": Icon().poly([(0.6, 5), (2, 5), (2, 12), (0.6, 12)], 3).poly([(3, 5), (4.4, 5), (4.4, 12), (3, 12)], 3).poly([(11.6, 5), (13, 5), (13, 12), (11.6, 12)], 3).poly([(14, 5), (15.4, 5), (15.4, 12), (14, 12)], 3).poly([(5.4, 2), (7.4, 2), (7.4, 14), (5.4, 14)], 5).poly([(8.6, 2), (10.6, 2), (10.6, 14), (8.6, 14)], 5),
    "fast_clock": clock(Icon(), 10, 8, 5.6, 12, 3).line([(0.4, 5), (3.6, 5)], 5, 1.2).line([(0.4, 8), (2.6, 8)], 6, 1.2).line([(0.4, 11), (3.6, 11)], 5, 1.2),
    "quick_tick": gear(gear(Icon(), 5.6, 5.8, 5.4, 8, 4), 11.8, 11.8, 3.8, 6, 5, 0.3),
    "far_back": Icon().poly([(8, 2.6), (8, 13.4), (1, 8)], 5).poly([(15, 2.6), (15, 13.4), (8, 8)], 4),
    "long_forward": plus(Icon().poly([(0.6, 1.4), (6, 6.4), (0.6, 11.4)], 4).poly([(6, 1.4), (12.4, 6.4), (6, 11.4)], 5), 13, 13),
    # A heart in an hourglass that is almost empty.
    "last_second": glass(Icon(), 8, 0.6, 15.4, 5.6).poly([(5, 3.4), (11, 3.4), (8, 7.6)], 1, False).heart(8, 11.2, 3.0, 5).dots(6, (7, 6), (8, 7)),
}.items()}
