"""The icons of sound, put together from shapes, for draw_bending_hud.py. The numbers are tones of the ramp, dark to bright."""
from blood_icons import star
from icon_shapes import Icon

BELL = [(6.6, 2.4), (9.4, 2.4), (11.4, 4.4), (12, 9), (14.4, 12.2), (1.6, 12.2), (4, 9), (4.6, 4.4)]


def small_bell(icon, cx, cy, size, tone=5):
    return icon.poly([(cx + (x - 8) * size, cy + (y - 7.6) * size) for x, y in BELL], tone).disc(cx, cy + 6 * size, 1.9 * size, 6, False)


def note(icon, x, y, tall=8.4, tone=5, head=2.1):
    """One note. The place is the middle of its head."""
    return icon.line([(x + head - 0.5, y), (x + head - 0.5, y - tall)], tone, 1.2).line([(x + head - 0.5, y - tall), (x + head + 2.4, y - tall + 2.6)], tone, 1.5) \
        .disc(x, y, head, tone)


MOVES = {name: icon.rows() for name, icon in {
    # Thumb and finger, and the crack between them.
    "snap": Icon().line([(2.6, 15.4), (5.4, 10.4), (6.8, 8.6)], 3, 3).line([(11.6, 15.4), (10.8, 11), (8.6, 8.4)], 4, 3)
        .poly(star(4, 1.1, 3.6, 0.0, 7.8, 5.2), 6, False).line([(2.4, 6.4), (0.8, 5.8)], 5).line([(13.2, 6.4), (15, 5.8)], 5).line([(3.6, 2.6), (2.4, 1.2)], 5).line([(12, 2.6), (13.2, 1.2)], 5),
    # An arrow through a ring of air.
    "sound_barrier": Icon().ring(9, 8, 6.4, 3, 1.7).ring(9, 8, 3.8, 4, 1.1).line([(0.6, 8), (11, 8)], 6, 1.8).poly([(10.4, 4.4), (15.6, 8), (10.4, 11.6)], 6, False)
        .line([(0.6, 5), (3.4, 5)], 4).line([(0.6, 11), (3.4, 11)], 4),
    "hum": Icon().ring(8, 8, 7.0, 2, 1.2).ring(8, 8, 4.8, 4, 1.2).disc(8, 8, 2.7, 5).dots(6, (7, 0), (8, 15), (0, 8), (15, 7), (12, 4), (3, 11)),
    "earworm": Icon().line([(5.6, 12), (5.6, 3.6)], 4, 1.3).line([(13, 10.6), (13, 2.2)], 4, 1.3).poly([(5, 3), (13.6, 1), (13.6, 4.2), (5, 6.2)], 5)
        .disc(3.9, 12.2, 2.5, 5).disc(11.3, 10.8, 2.5, 5),
    "great_bell": small_bell(Icon().ring(8, 1.9, 1.3, 4, 1.0), 8, 7.8, 1.0).line([(4.6, 9.9), (11.4, 9.9)], 3).line([(0.6, 6), (1.4, 9)], 4).line([(15.4, 6), (14.6, 9)], 4),
}.items()}

# The skill tree.
SKILLS = {name: icon.rows() for name, icon in {
    # A tuning fork.
    "first_note": Icon().line([(5, 1), (5, 6.4), (6.4, 8.6), (8, 9)], 5, 1.9).line([(11, 1), (11, 6.4), (9.6, 8.6), (8, 9)], 5, 1.9).line([(8, 9), (8, 15.4)], 4, 1.9)
        .line([(1.4, 2.6), (1.4, 6)], 4).line([(14.6, 2.6), (14.6, 6)], 4),
    "loud_snap": Icon().poly(star(8, 3.2, 7.8, 0.2), 4).poly(star(4, 1.6, 4.8, 0.0), 6, False),
    "warm_up": Icon().poly([(1, 6), (4, 6), (8, 2.4), (8, 13.6), (4, 10), (1, 10)], 4).line([(10.4, 9.6), (12.7, 7.2), (15, 9.6)], 5, 1.4).line([(10.4, 5.6), (12.7, 3.2), (15, 5.6)], 6, 1.4)
        .line([(10.4, 13.6), (12.7, 11.2), (15, 13.6)], 3, 1.4),
    # A funnel that gets louder.
    "full_voice": Icon().poly([(1, 6.4), (4, 6.4), (10, 1.8), (10, 14.2), (4, 9.6), (1, 9.6)], 5).line([(12, 5), (13, 8), (12, 11)], 5, 1.3).line([(14, 2.8), (15.4, 8), (14, 13.2)], 4, 1.3),
    # A glass that bursts.
    "breaking_point": Icon().poly([(3.4, 1.4), (12.6, 1.4), (11.4, 7.6), (9, 9.6), (7, 9.6), (4.6, 7.6)], 3).line([(8, 9), (8, 14)], 4, 1.3).line([(4.8, 14.6), (11.2, 14.6)], 4, 1.3)
        .line([(8.4, 1), (7, 3.8), (9.2, 5.2), (7.6, 8)], 6, 1.1).dots(5, (1, 4), (14, 5), (13, 8), (2, 9)),
    "canon": note(note(note(Icon(), 3, 7.4, 5.4, 6, 1.7), 7.4, 10.6, 5.4, 5, 1.7), 11.6, 13.8, 5.4, 4, 1.7),
    "quick_step": Icon().poly([(5, 2.4), (9.4, 2.4), (9.8, 7.6), (14.6, 9.6), (15, 13), (5, 13)], 5).line([(5, 13.7), (15, 13.7)], 3, 1.3).line([(0.6, 5), (3.4, 5)], 4, 1.2)
        .line([(1.4, 8.4), (3.4, 8.4)], 4, 1.2).line([(0.6, 11.8), (3.4, 11.8)], 4, 1.2),
    # A metronome.
    "upbeat": Icon().poly([(5.8, 1.6), (10.2, 1.6), (13.2, 14.6), (2.8, 14.6)], 3).line([(8, 12), (12.4, 3)], 6, 1.2).disc(11, 6, 1.4, 5, False).line([(4, 12.2), (12, 12.2)], 4),
    "wide_boom": Icon().ring(8, 8, 7.2, 3, 1.3).ring(8, 8, 4.8, 4, 1.3).poly(star(8, 1.5, 3.4, 0.0), 6, False),
    "allegro": note(Icon(), 9.4, 11.8, 9, 6, 2.4).line([(0.8, 6), (5, 6)], 4, 1.3).line([(2, 9.4), (5.6, 9.4)], 4, 1.3).line([(0.8, 12.8), (5, 12.8)], 4, 1.3),
    # The sign that lets the music begin again.
    "encore": Icon().line([(13.4, 1.6), (13.4, 14.4)], 5, 2.2).line([(10.4, 1.6), (10.4, 14.4)], 5, 1.0).disc(6.8, 5.6, 1.4, 6, False).disc(6.8, 10.4, 1.4, 6, False).line([(3, 5), (1.2, 8), (3, 11)], 4, 1.3),
    "long_hum": Icon().line([(0.8, 8), (2.6, 4.4), (4.4, 8), (6.2, 11.6), (8, 8), (9.8, 4.4), (11.6, 8), (13.4, 11.6), (15.2, 8)], 6, 1.6).line([(1, 14.2), (15, 14.2)], 3, 1.2),
    "stuck_tune": note(Icon().ring(8, 8, 7.0, 3, 1.3).cut(13.4, 3.4, 2.2).poly([(11.4, 0.8), (15.4, 4.2), (10.8, 5)], 4, False), 6.6, 10.8, 6, 6, 2.0),
    "fading_note": Icon().line([(2, 13.6), (2, 1.6)], 6, 1.8).line([(5.2, 11.8), (5.2, 3.6)], 5, 1.8).line([(8.4, 10.4), (8.4, 5.2)], 4, 1.8).line([(11.4, 9.4), (11.4, 6.4)], 3, 1.6).line([(14, 8.6), (14, 7.2)], 2, 1.6),
    "fourth_bell": small_bell(Icon(), 8, 8.4, 0.82).disc(1.6, 5, 1.1, 4, False).disc(4, 1.8, 1.1, 4, False).disc(12, 1.8, 1.1, 4, False).disc(14.4, 5, 1.2, 6, False),
    # The tune jumps from one head into the next.
    "catchy": note(Icon().disc(3.2, 11.6, 2.6, 3).disc(12.8, 11.6, 2.6, 4).line([(3.2, 7.6), (5, 3), (11, 3), (12.8, 7)], 5, 1.2).poly([(10.6, 5.6), (15, 5.6), (12.8, 8.6)], 5, False), 7.4, 11.2, 5, 6, 1.6),
}.items()}
