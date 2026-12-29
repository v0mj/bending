"""Small icons put together from shapes, for draw_bending_hud.py. They turn into the same maps of ramp tones as the hand
drawn ones. Every solid shape gets a light upper left and a dark lower right edge, so that they look cut from pixels."""
import numpy as np

SIZE = 16


class Icon:
    def __init__(self):
        self.tones = np.full((SIZE, SIZE), -1)
        y, x = np.mgrid[0:SIZE, 0:SIZE]
        self.x, self.y = x + 0.5, y + 0.5

    def fill(self, mask, tone, shaded=True):
        self.tones[mask] = tone
        if shaded:
            wide = np.pad(mask, 1)
            open_above = ~wide[:-2, 1:-1] | ~wide[1:-1, :-2]
            open_below = ~wide[2:, 1:-1] | ~wide[1:-1, 2:]
            self.tones[mask & open_below] = max(tone - 1, 0)
            self.tones[mask & open_above] = min(tone + 1, 6)
        return self

    def disc(self, cx, cy, radius, tone, shaded=True):
        return self.fill(np.hypot(self.x - cx, self.y - cy) <= radius, tone, shaded)

    def ring(self, cx, cy, radius, tone, width=1.0):
        return self.fill(np.abs(np.hypot(self.x - cx, self.y - cy) - radius) <= width / 2, tone, False)

    def cut(self, cx, cy, radius):
        self.tones[np.hypot(self.x - cx, self.y - cy) <= radius] = -1
        return self

    def poly(self, points, tone, shaded=True):
        inside = np.zeros((SIZE, SIZE), dtype=bool)
        for (x0, y0), (x1, y1) in zip(points, points[1:] + points[:1]):
            if y0 != y1:
                cross = (self.y < y0) != (self.y < y1)
                inside ^= cross & (self.x < x0 + (self.y - y0) * (x1 - x0) / (y1 - y0))
        return self.fill(inside, tone, shaded)

    def line(self, points, tone, width=1.1):
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            length = max(np.hypot(x1 - x0, y1 - y0), 0.01)
            along = np.clip(((self.x - x0) * (x1 - x0) + (self.y - y0) * (y1 - y0)) / length ** 2, 0, 1)
            near = np.hypot(self.x - x0 - along * (x1 - x0), self.y - y0 - along * (y1 - y0)) <= width / 2
            self.tones[near] = tone
        return self

    def dots(self, tone, *places):
        for x, y in places:
            self.tones[y, x] = tone
        return self

    def drop(self, cx, cy, radius, tone):
        """A drop whose tip is twice the radius above its middle."""
        ball = np.hypot(self.x - cx, self.y - cy) <= radius
        up = (cy - self.y) / (2.1 * radius)
        tip = (up >= 0) & (up <= 1) & (np.abs(self.x - cx) <= radius * (1 - up) ** 0.9 + 0.1)
        self.fill(ball | tip, tone)
        return self.disc(cx - radius * 0.35, cy + radius * 0.1, max(radius * 0.25, 0.6), min(tone + 2, 6), False)

    def heart(self, cx, cy, size, tone):
        dx, dy = np.abs(self.x - cx) / size, (self.y - cy) / size
        lobes = np.hypot(dx - 0.48, dy + 0.32) <= 0.55
        point = (dy > -0.35) & (dx <= 1.0 - (dy + 0.25) * 0.86) & (dy < 0.95)
        return self.fill(lobes | point, tone)

    def cloud(self, cx, cy, size, tone):
        mask = np.zeros((SIZE, SIZE), dtype=bool)
        for x, y, radius in ((-0.55, 0.1, 0.42), (0.0, -0.2, 0.55), (0.55, 0.08, 0.45)):
            mask |= np.hypot(self.x - cx - x * size, self.y - cy - y * size) <= radius * size
        mask &= self.y <= cy + 0.42 * size
        return self.fill(mask, tone)

    def bolt(self, x, y, size, tone=6, edge=4):
        """The sign for lightning, standing upright. The place is its middle."""
        shape = [(0.15, -1.0), (-0.55, 0.12), (-0.08, 0.12), (-0.25, 1.0), (0.55, -0.22), (0.06, -0.22), (0.42, -1.0)]
        points = [(x + px * size, y + py * size) for px, py in shape]
        self.poly(points, tone, False)
        return self.fill(self._edge(points), edge, False) if edge else self

    def _edge(self, points):
        inside = np.zeros((SIZE, SIZE), dtype=bool)
        for (x0, y0), (x1, y1) in zip(points, points[1:] + points[:1]):
            if y0 != y1:
                inside ^= ((self.y < y0) != (self.y < y1)) & (self.x < x0 + (self.y - y0) * (x1 - x0) / (y1 - y0))
        wide = np.pad(inside, 1)
        return inside & (~wide[2:, 1:-1] | ~wide[1:-1, 2:])

    def rows(self):
        return "\n".join("".join("." if tone < 0 else str(tone) for tone in row) for row in self.tones)
