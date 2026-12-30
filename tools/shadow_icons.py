"""The icons of shadow, put together from shapes, for draw_bending_hud.py. The numbers are tones of the ramp, dark to bright."""
from icon_shapes import Icon


def eye(icon, cx, cy, wide, high, tone=6, pupil=1):
    """Pointed at both ends, with a slit."""
    icon.poly([(cx - wide, cy), (cx - wide * 0.45, cy - high * 0.85), (cx, cy - high), (cx + wide * 0.45, cy - high * 0.85), (cx + wide, cy),
               (cx + wide * 0.45, cy + high * 0.85), (cx, cy + high), (cx - wide * 0.45, cy + high * 0.85)], tone, False)
    return icon.line([(cx, cy - high * 0.6), (cx, cy + high * 0.6)], pupil, max(1.1, wide * 0.32))


def glare(icon, cx, cy, size, tone=6):
    """Two angry eyes."""
    icon.poly([(cx - 2.2 * size, cy - size), (cx - 0.5 * size, cy + 0.3 * size), (cx - 1.7 * size, cy + 0.8 * size)], tone, False)
    return icon.poly([(cx + 2.2 * size, cy - size), (cx + 0.5 * size, cy + 0.3 * size), (cx + 1.7 * size, cy + 0.8 * size)], tone, False)


def person(icon, cx, top, size, tone):
    """Head and body of somebody who stands there."""
    icon.poly([(cx - 2.5 * size, top + 12 * size), (cx - 2.7 * size, top + 5.6 * size), (cx - 1.2 * size, top + 4.4 * size), (cx + 1.2 * size, top + 4.4 * size), (cx + 2.7 * size, top + 5.6 * size), (cx + 2.5 * size, top + 12 * size)], tone)
    return icon.disc(cx, top + 2.4 * size, 2.3 * size, tone)


def hand(icon, x, low, high, tone=2, size=1.0):
    """An arm with spread fingers that reaches up."""
    icon.line([(x, low), (x, high + 3.4 * size)], tone, 2.4 * size)
    icon.disc(x, high + 3.6 * size, 1.9 * size, tone, False)
    for dx, tall in ((-2.6, 1.6), (-1.0, 0.2), (0.8, 0.0), (2.4, 1.0)):
        icon.line([(x + dx * 0.55 * size, high + 3.4 * size), (x + dx * size, high + tall * size)], tone, 1.05 * size)
    return icon


def moon(icon, cx, cy, radius, tone=5):
    return icon.disc(cx, cy, radius, tone).cut(cx + radius * 0.5, cy - radius * 0.35, radius * 0.86)


def claw(icon, points, tone=5, width=2.0):
    """A slash that is thick in its middle."""
    icon.line(points, 2, width + 0.9)
    icon.line(points, tone, width)
    return icon.line(points[1:-1], 6, width * 0.5)


def sun(icon, cx, cy, radius):
    """A black sun with a bright rim."""
    return icon.disc(cx, cy, radius + 1.2, 5, False).disc(cx, cy, radius, 0, False)


SLASHES = (((13.6, 0.8), (10.8, 5), (6.6, 8.6), (1.2, 11)), ((15.4, 4), (12.2, 8.4), (8, 12), (3.4, 14)), ((9.8, 0.6), (7, 3.8), (3.8, 6), (0.6, 7)))


def slashes(icon=None):
    icon = icon or Icon()
    for points in SLASHES:
        claw(icon, list(points), 5, 1.6)
    return icon


def spikes(icon=None):
    return (icon or Icon()).poly([(0.4, 15), (2.6, 6), (5, 15)], 2).poly([(11, 15), (13.6, 5), (15.6, 15)], 2).poly([(4, 15), (8.6, 0.6), (11.4, 15)], 3).line([(8.6, 2), (7, 9), (5.6, 14)], 6, 1.0).line([(2.6, 7), (1.4, 14)], 5, 0.9).line([(13.6, 6), (12.2, 14)], 5, 0.9)


MOVES = {name: icon.rows() for name, icon in {
    "shadow_claws": slashes(),
    "shadow_spikes": spikes(),
    # Somebody who comes apart into smoke.
    "fade": person(Icon(), 6, 1, 1.12, 3).dots(-1, (8, 9), (7, 11), (8, 12), (6, 13), (7, 7), (4, 13)).dots(4, (10, 5), (11, 8), (10, 10), (13, 6), (12, 11), (14, 9), (13, 3), (11, 13)).dots(6, (5, 3), (7, 3)),
    # Two eyes in a pool that races along.
    "shadow_dive": Icon().poly([(0.4, 11.6), (3, 8.4), (8, 7.2), (13, 8.4), (15.6, 11.6), (13, 14.2), (8, 15.2), (3, 14.2)], 2).line([(1, 5), (6, 5)], 4, 1.1).line([(9, 3), (15, 3)], 4, 1.1).line([(3, 1.4), (7, 1.4)], 3, 1.0).disc(5.6, 11, 1.5, 6, False).disc(10.4, 11, 1.5, 6, False),
    # Gone here and there again.
    "shadow_step": person(Icon(), 3.8, 5.4, 0.8, 1).line([(4.6, 4), (8, 1.6), (11, 2.4)], 5, 1.4).poly([(9.8, 0.2), (13.4, 3.4), (9.2, 4.8)], 6, False).poly([(9, 15.4), (9.2, 9.6), (13.8, 9.6), (14.4, 15.4)], 4).disc(11.5, 7.6, 2.0, 4),
    "shadow_hands": hand(hand(hand(Icon(), 3, 16, 5.4, 2, 0.95), 13, 16, 5.4, 2, 0.95), 8, 16, 0.8, 4, 1.1),
    # A shadow that stands up on its own.
    "shadow_rip": glare(person(Icon().poly([(0.6, 15.6), (6, 15.6), (10, 12), (6, 12)], 1, False), 10, 0.6, 1.2, 2), 10, 3.4, 0.8).disc(2.6, 9.4, 1.5, 5).line([(2.6, 11), (2.6, 15)], 5, 2.2),
    "nightfall": moon(Icon().poly([(0.6, 14.8), (0.8, 9), (3.4, 4), (8, 2), (12.6, 4), (15.2, 9), (15.4, 14.8)], 1), 8, 7.4, 3.4, 6).dots(5, (3, 10), (12, 11), (5, 12), (10, 13), (12, 6)),
    "shadow_giant": glare(person(Icon(), 8, 0.2, 1.24, 2), 8, 3.2, 0.95).disc(1.9, 10.6, 1.9, 4).disc(14.1, 10.6, 1.9, 4).line([(4.4, 7), (2, 9.6)], 2, 2.4).line([(11.6, 7), (14, 9.6)], 2, 2.4),
}.items()}

# The skill tree.
SKILLS = {name: icon.rows() for name, icon in {
    # An eye that opens for the first time.
    "first_shade": eye(Icon().ring(8, 8, 7, 3, 1.4), 8, 8, 5.6, 3.6),
    "sharp_dark": claw(claw(Icon(), [(13.4, 1), (9, 6), (6.6, 10), (2, 15)], 5, 2.6), [(2.4, 2), (5, 4.4)], 4, 1.2).line([(11, 13), (15, 13)], 6, 1.4).line([(13, 11), (13, 15)], 6, 1.4),
    "long_spikes": Icon().poly([(0.4, 15), (1.8, 10), (3.4, 15)], 2).poly([(3, 15), (5.4, 7), (7.4, 15)], 3).poly([(6.6, 15), (11.6, 0.6), (14.8, 15)], 4).line([(11.6, 2), (8.4, 14)], 6, 1.0).line([(1, 5), (5, 5)], 5, 1.2).line([(3.4, 3), (5.4, 5), (3.4, 7)], 5, 1.2),
    "growing_dark": Icon().disc(4, 11.8, 2.4, 3).disc(9.8, 6.6, 5.4, 2).disc(9.8, 6.6, 3.0, 4, False).disc(9.8, 6.6, 1.2, 6, False).line([(1, 5), (1, 1), (5, 1)], 5, 1.2),
    # One huge fist.
    "big_fists": Icon().poly([(3, 4), (13, 3), (15, 6), (14.6, 11), (11, 13), (4.4, 13), (1.4, 10), (1.4, 6)], 3).line([(5, 3.8), (5, 8)], 1, 0.9).line([(8, 3.4), (8, 8)], 1, 0.9).line([(11, 3.2), (11, 8)], 1, 0.9).line([(2.6, 9), (8.6, 9.4)], 5, 1.8).line([(3, 4.8), (13, 3.8)], 6, 0.9),
    "cross_cut": claw(claw(Icon(), [(14.6, 1.4), (10, 5), (6, 10), (1.4, 14.6)], 4, 2.0), [(1.4, 1.4), (6, 5), (10, 10), (14.6, 14.6)], 5, 2.0).disc(8, 7.6, 1.6, 6, False),
    "long_fade": person(Icon(), 4.4, 2, 0.95, 4).dots(-1, (5, 9), (4, 11), (6, 12)).dots(3, (8, 6), (9, 9), (8, 11), (10, 7)).line([(9, 14), (15, 14)], 5, 1.4).line([(13, 12), (15, 14), (13, 15.8)], 5, 1.1).line([(12, 2), (12, 8)], 6, 1.2).line([(10, 5), (14, 5)], 6, 1.2),
    "quick_shade": Icon().disc(5, 8.4, 4.4, 2).disc(5, 8.4, 2.0, 5, False).line([(10, 4.6), (12.6, 8.4), (10, 12.2)], 5, 1.5).line([(12.8, 4.6), (15.4, 8.4), (12.8, 12.2)], 6, 1.5),
    "far_step": Icon().disc(2.6, 12.4, 2.0, 1).line([(3, 9.4), (6, 4), (11, 4.4), (12.4, 8)], 4, 1.3).disc(12.8, 11.8, 2.8, 4).disc(12.8, 11.8, 1.2, 6, False).dots(6, (5, 4), (8, 3), (11, 4)),
    "deep_dive": Icon().poly([(0.6, 3), (15.4, 3), (13, 6), (3, 6)], 2).line([(8, 5), (8, 13)], 5, 2.0).line([(4.6, 10), (8, 14), (11.4, 10)], 6, 1.6).disc(5.4, 4.2, 0.9, 6, False).disc(10.6, 4.2, 0.9, 6, False),
    # Eyes behind a corner.
    "ambush": glare(Icon().poly([(0.4, 0.6), (9.4, 0.6), (15.6, 8), (9.4, 15.4), (0.4, 15.4)], 1), 7.4, 7.6, 1.8),
    "pitch_dark": sun(Icon(), 8, 8, 4.2).line([(8, 0.4), (8, 2)], 5, 1.3).line([(8, 14), (8, 15.6)], 5, 1.3).line([(0.4, 8), (2, 8)], 5, 1.3).line([(14, 8), (15.6, 8)], 5, 1.3).line([(2.6, 2.6), (3.8, 3.8)], 4, 1.3).line([(12.2, 12.2), (13.4, 13.4)], 4, 1.3).line([(13.4, 2.6), (12.2, 3.8)], 4, 1.3).line([(3.8, 12.2), (2.6, 13.4)], 4, 1.3),
    "more_hands": hand(hand(hand(hand(Icon(), 2.8, 16, 3, 2, 0.8), 13.2, 16, 3, 2, 0.8), 6.2, 16, 7.6, 4, 0.75), 10, 16, 7.6, 4, 0.75).dots(6, (7, 2), (8, 2), (7, 3), (8, 3)),
    # A shadow far longer than its owner.
    "long_shadow": Icon().disc(3, 8.4, 1.7, 6).line([(3, 10.4), (3, 14)], 6, 2.4).poly([(4.2, 14.8), (3, 13.4), (11, 5.4), (13.4, 7.8)], 2).disc(13, 4.6, 2.4, 2).dots(5, (12, 4), (14, 4)),
    "wide_night": moon(Icon().poly([(0.4, 13), (1.4, 7.4), (4.4, 3.6), (8, 2.4), (11.6, 3.6), (14.6, 7.4), (15.6, 13)], 1), 8, 7.4, 2.6, 6).line([(1, 14.6), (15, 14.6)], 5, 1.2).line([(2.6, 13), (1, 14.6), (2.6, 16)], 5, 1.0).line([(13.4, 13), (15, 14.6), (13.4, 16)], 5, 1.0),
    # A heart in the mouth of something dark.
    "shadow_feast": Icon().disc(8, 8, 7.4, 1).poly([(2, 4.4), (4, 4.4), (3.4, 8)], 6, False).poly([(5.6, 3), (8, 3), (6.8, 6.4)], 6, False).poly([(9, 3), (11.4, 3), (10.2, 6.4)], 6, False).poly([(12.4, 4.4), (14, 4.4), (13, 8)], 6, False).heart(8, 10.8, 3.6, 4),
}.items()}
