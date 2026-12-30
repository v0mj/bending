"""The icons of ink, put together from shapes, for draw_bending_hud.py. The numbers are tones from ink (0) to paper (6), and
7 and 8 are the two reds of the seal."""
import math

from icon_shapes import Icon


def red(icon, points, tone=8):
    return icon.poly(points, tone, False)


def arc(cx, cy, radius, start, end, squash=1.0, count=18):
    """Places along a part of a circle. The angles are in degrees, clockwise from the right."""
    return [(cx + radius * math.cos(math.radians(start + (end - start) * i / (count - 1))),
             cy + squash * radius * math.sin(math.radians(start + (end - start) * i / (count - 1)))) for i in range(count)]


def stroke(icon, points, tone, thick, thin):
    """A stroke that gets thinner toward its end."""
    for i, (first, second) in enumerate(zip(points, points[1:])):
        share = i / max(1, len(points) - 2)
        icon.line([first, second], tone, thick + (thin - thick) * share)
    return icon


def brush(icon, x=0.0, y=0.0, size=1.0):
    """A brush that points to the lower left."""
    def at(*places):
        return [(8 + (px - 8) * size + x, 8 + (py - 8) * size + y) for px, py in places]
    icon.line(at((14.6, 1.4), (8.6, 7.4)), 4, 2.4 * size).line(at((14.2, 1.2), (8.6, 6.8)), 6, 1.0 * size)
    icon.line(at((9.4, 6.6), (7.6, 8.4)), 8, 3.0 * size)
    return icon.poly(at((6.2, 6.8), (9.2, 9.8), (6.6, 12.2), (2.2, 13.8), (3.8, 9.4)), 3)


def tiger(icon, cx, cy, size, eyes=8):
    """The head of a tiger from ahead."""
    def at(x, y):
        return cx + x * size, cy + y * size
    icon.disc(*at(-0.7, -0.72), 0.26 * size, 4).disc(*at(0.7, -0.72), 0.26 * size, 4)
    icon.disc(cx, cy, 0.98 * size, 5)
    icon.disc(*at(0, 0.42), 0.46 * size, 6, False)
    width = max(0.9, 0.2 * size)
    for side in (-1, 1):
        icon.line([at(0.98 * side, -0.1), at(0.6 * side, 0.0)], 1, width).line([at(0.86 * side, 0.4), at(0.56 * side, 0.36)], 1, width)
        icon.line([at(0.3 * side, -0.94), at(0.2 * side, -0.56)], 1, width)
        icon.line([at(0.16 * side, 0.52), at(0.34 * side, 0.6)], 1, max(1.0, 0.14 * size))
        x, y = at(0.36 * side, -0.14)
        icon.dots(eyes, (int(x), int(y)))
    icon.line([at(0, -1.0), at(0, -0.66)], 1, width)
    return icon.line([at(-0.1, 0.26), at(0.1, 0.26)], 8, max(1.0, 0.18 * size)).line([at(0, 0.3), at(0, 0.5)], 1, 1.0)


def crane(icon, x, y, size, tone=6):
    """A crane that flies to the right."""
    def at(*places):
        return [(x + px * size, y + py * size) for px, py in places]
    icon.line(at((-1.0, 0.28), (-0.3, 0.12), (0.3, 0.02), (0.95, -0.22)), tone, max(1.0, 0.2 * size))
    icon.poly(at((-0.28, 0.16), (0.32, 0.0), (0.1, -0.5), (-0.44, -1.0), (-0.36, -0.4)), tone)
    icon.poly(at((-0.2, 0.12), (0.28, 0.1), (-0.12, 0.66), (-0.62, 0.86), (-0.4, 0.46)), max(tone - 2, 0))
    px, py = at((0.95, -0.22))[0]
    return icon.dots(8, (min(15, int(px)), int(py)))


def mountain(icon, cx, foot, wide, high, tone=3):
    icon.poly([(cx, foot - high), (cx + wide * 0.45, foot - high * 0.45), (cx + wide, foot), (cx - wide, foot), (cx - wide * 0.5, foot - high * 0.5)], tone)
    return icon.poly([(cx, foot - high), (cx + wide * 0.3, foot - high * 0.6), (cx, foot - high * 0.52), (cx - wide * 0.3, foot - high * 0.62)], 6, False)


def pool(icon, cx, cy, wide, high, tone=1):
    icon.line(arc(cx, cy, wide, 0, 360, high / wide, 40), 5, 1.2)
    return icon


def rounds(count, wave, y, width=0.6, start=0.6):
    return [(start + i * width, y + wave * math.sin(i * 0.62)) for i in range(count)]


MOVES = {name: icon.rows() for name, icon in {
    # A brush at the end of its stroke.
    "brush_stroke": brush(stroke(Icon(), [(1.6, 14.2), (6, 14.4), (10, 13.6), (15, 14)], 5, 2.6, 1.0), 0.4, -0.6),
    # A fist that comes out of torn paper, with ink flying around it.
    "paper_punch": Icon().poly([(1, 0.6), (15, 1.2), (14.6, 15), (1.4, 14.6)], 5).poly([(8, 1.4), (9.6, 4.2), (13.4, 2.6), (12.4, 6.4), (15.4, 8.4), (12.4, 10), (13.6, 13.8), (9.8, 12.4), (8, 15), (6.2, 12.4), (2.4, 13.8), (3.6, 10), (0.6, 8.4), (3.6, 6.4), (2.6, 2.6), (6.4, 4.2)], 1, False)
        .poly([(4.8, 5.6), (11.2, 5.6), (11.6, 9.6), (10.2, 11.2), (5.6, 11.2), (4.6, 9.4)], 6).line([(6.6, 5.8), (6.6, 8.2)], 3, 0.9).line([(8.4, 5.8), (8.4, 8.2)], 3, 0.9).line([(10.1, 5.8), (10.1, 8.2)], 3, 0.9).line([(5, 8.9), (9.4, 8.9)], 8, 1.1),
    "ink_tiger": tiger(Icon(), 8, 8.4, 7.2),
    # Four folds with a red sun.
    "paper_screen": Icon().poly([(0.6, 2.6), (4.4, 1), (4.4, 13.4), (0.6, 15)], 5).poly([(4.4, 1), (8, 2.6), (8, 15), (4.4, 13.4)], 4).poly([(8, 2.6), (11.8, 1), (11.8, 13.4), (8, 15)], 5).poly([(11.8, 1), (15.4, 2.6), (15.4, 15), (11.8, 13.4)], 4)
        .disc(9.9, 5.4, 1.9, 8, False).line([(0.8, 11.4), (3, 8.6), (5.4, 11), (7.4, 9), (9.6, 11.6), (12.4, 8.8), (15.2, 11.4)], 1, 1.4),
    # A stroke that swings through the air.
    "ink_slide": stroke(Icon(), [(0.8, 13.6), (4, 14.2), (7.6, 12.6), (8.8, 9.4), (8.4, 6.4), (10, 3.6), (14.2, 2.4)], 5, 4.4, 1.4).line([(1.6, 12.8), (4.6, 13.2), (7, 12)], 6, 1.0).dots(5, (13, 5), (15, 4), (12, 7), (2, 10), (4, 9)),
    # A splash over an eye.
    "blackout": Icon().poly([(0.4, 9), (4, 5), (8, 3.6), (12, 5), (15.6, 9), (12, 12.6), (8, 13.6), (4, 12.6)], 6).disc(8, 8.6, 3.2, 8, False).disc(8, 8.6, 1.5, 0, False)
        .poly([(2, 0.4), (14.4, 0.8), (13.4, 6), (11, 5.6), (10.6, 9.6), (9, 9.6), (8.6, 6.4), (6, 6.2), (5.6, 12), (4, 12), (3.6, 6)], 2),
    "cranes": crane(crane(Icon(), 6.2, 9.6, 6.0), 12.4, 3.6, 3.0, 5),
    # A drop over dark rings.
    "inkwell": pool(pool(pool(Icon().fill(Icon().y > 99, 0), 8, 11.4, 7.2, 3.6), 8, 11.4, 4.4, 2.1), 8, 11.4, 1.6, 0.8).drop(8, 4.6, 1.7, 5),
    # The mark itself.
    "seal": red(Icon(), [(1, 1.6), (14.6, 1), (15, 14.4), (1.4, 15)]).line([(3.2, 3.4), (3.4, 13)], 6, 1.2).line([(3.2, 3.4), (12.8, 3)], 6, 1.2).line([(12.8, 3), (12.8, 12.8)], 6, 1.2).line([(3.4, 13), (12.8, 12.8)], 6, 1.2)
        .line([(8, 4.8), (8, 8.6)], 6, 1.3).line([(5.6, 6), (5.6, 8.6), (10.4, 8.6), (10.4, 6)], 6, 1.1).line([(5.2, 10.9), (7, 10.2), (8.6, 11.2), (10.8, 10.4)], 6, 1.1),
    # A picture on a scroll.
    "living_painting": mountain(mountain(Icon().poly([(1.6, 2), (14.4, 2), (14.4, 14), (1.6, 14)], 5), 5.4, 13, 3.6, 7, 2), 10.6, 13, 3.4, 5, 3).disc(11, 5, 1.7, 8, False).line([(0.4, 1.6), (15.6, 1.6)], 3, 1.8).line([(0.4, 14.4), (15.6, 14.4)], 3, 1.8).dots(8, (0, 1), (15, 1), (0, 14), (15, 14)),
}.items()}

# The skill tree.
SKILLS = {name: icon.rows() for name, icon in {
    # A circle in one stroke.
    "first_stroke": stroke(Icon(), arc(8, 8.2, 5.8, 120, 435, 1.0, 30), 6, 3.4, 1.2).dots(8, (7, 8), (8, 8), (7, 7), (8, 7)),
    "broad_brush": Icon().line([(8, 0.6), (8, 5)], 4, 2.6).line([(2.2, 6), (13.8, 6)], 8, 2.4).poly([(1.4, 7.2), (14.6, 7.2), (13.8, 14.8), (11, 12.6), (8, 15.4), (5, 12.6), (2.2, 14.8)], 5),
    "fast_hand": brush(Icon(), 0.8, -0.8, 0.9).line([(1, 3), (6, 3)], 5, 1.1).line([(0.6, 6), (4, 6)], 5, 1.1).line([(8, 14), (15, 14)], 5, 1.1).line([(10.6, 11), (15, 11)], 5, 1.1),
    "deep_black": Icon().drop(8, 9.8, 5.2, 5).drop(8, 10.4, 3.6, 1),
    "wet_brush": brush(Icon(), 1.4, -1.6, 0.92).drop(3, 13.4, 1.5, 6).drop(8.2, 13, 1.3, 6).drop(12.6, 11.4, 1.1, 5),
    "double_stroke": stroke(stroke(Icon(), [(1.4, 1.8), (6, 5.4), (10.4, 10.4), (14.8, 15)], 6, 3.6, 1.2), [(14.6, 1.6), (10, 5.4), (5.6, 10.4), (1.2, 14.8)], 8, 3.4, 1.0),
    "sharp_claws": stroke(stroke(stroke(Icon(), [(5, 0.8), (3.6, 7), (0.8, 13)], 6, 2.6, 0.9), [(10, 0.8), (8.6, 8), (5.4, 15.2)], 8, 2.8, 0.9), [(15, 1.4), (13.8, 7.6), (11, 13.4)], 6, 2.6, 0.9),
    "full_flock": crane(crane(crane(Icon(), 5, 5, 3.8), 11.4, 8.8, 3.6, 6), 4.6, 12.6, 3.0, 5),
    "swift_paws": Icon().disc(10.4, 11, 3.2, 5).disc(6.2, 7.6, 1.5, 5).disc(9, 5, 1.6, 5).disc(12.6, 5.2, 1.5, 5).disc(14.6, 8, 1.3, 5).line([(0.6, 5), (3.8, 5)], 8, 1.1).line([(1.4, 9), (5, 9)], 8, 1.1).line([(0.6, 13), (5.4, 13)], 8, 1.1),
    "steep_peaks": mountain(mountain(mountain(Icon(), 3.6, 15, 3.2, 8, 3), 12.6, 15, 3.0, 9.4, 3), 8, 15, 4.2, 14, 3),
    "tiger_twins": tiger(tiger(Icon(), 5, 5.4, 4.4), 11, 11, 4.4),
    # Sheets on top of each other.
    "strong_paper": Icon().poly([(4.6, 0.8), (15, 0.8), (15, 11), (4.6, 11)], 3).poly([(2.8, 2.8), (13.2, 2.8), (13.2, 13), (2.8, 13)], 4).poly([(1, 4.8), (11.4, 4.8), (11.4, 15.2), (1, 15.2)], 6).poly([(6.2, 6.8), (9.4, 8), (9, 11.4), (6.2, 13.4), (3.4, 11.4), (3, 8)], 8, False),
    "smooth_ink": Icon().line(rounds(25, 1.4, 12.4), 5, 2.8).line(rounds(25, 1.4, 8), 6, 1.6).line([(5, 1), (8, 3), (5, 5)], 8, 1.3).line([(9.6, 1), (12.6, 3), (9.6, 5)], 8, 1.3),
    "deep_well": pool(pool(Icon(), 8, 4.4, 6.8, 3), 8, 4.4, 3.4, 1.4).line([(8, 6), (8, 13)], 6, 1.8).line([(4.6, 10.6), (8, 14.4), (11.4, 10.6)], 6, 1.7),
    # A closed eye.
    "pitch_black": Icon().line(arc(8, 4.6, 7, 25, 155, 0.8), 6, 2.0).line([(2.6, 9.4), (1, 12.2)], 5, 1.3).line([(6, 11), (5.2, 14.4)], 5, 1.3).line([(10, 11), (10.8, 14.4)], 5, 1.3).line([(13.4, 9.4), (15, 12.2)], 5, 1.3).dots(8, (7, 4), (8, 4), (7, 3), (8, 3)),
    # An empty sheet with a corner turned over.
    "blank_page": Icon().poly([(2.4, 0.8), (9.6, 0.8), (13.6, 4.8), (13.6, 15.2), (2.4, 15.2)], 6).poly([(9.6, 0.8), (13.6, 4.8), (9.6, 4.8)], 3).heart(8, 10.2, 3.0, 8),
}.items()}
