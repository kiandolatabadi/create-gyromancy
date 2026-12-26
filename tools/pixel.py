"""A tiny pixel-art toolkit without dependencies."""
import json, math, os, random, struct, zlib

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
MAIN = os.path.join(ROOT, "src/main/resources")
ASSETS, DATA = MAIN + "/assets/gyromancy", MAIN + "/data/gyromancy"


def path(p):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    return p


def save_json(p, obj):
    with open(path(p), "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


def rgb(c, a=255):
    if isinstance(c, tuple):
        return c if len(c) == 4 else c + (a,)
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


class Img:
    def __init__(self, w, h=None, fill=(0, 0, 0, 0)):
        self.w, self.h = w, h or w
        self.p = [[fill] * self.w for _ in range(self.h)]

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[y][x] = rgb(c)

    def get(self, x, y):
        return self.p[y % self.h][x % self.w]

    def over(self, x, y, c, a=1.0):
        """Alpha blending."""
        if not (0 <= x < self.w and 0 <= y < self.h):
            return
        c = rgb(c)
        a *= c[3] / 255
        o = self.p[y][x]
        oa = o[3] / 255
        na = a + oa * (1 - a)
        if na <= 0:
            return
        self.p[y][x] = tuple(round((c[i] * a + o[i] * oa * (1 - a)) / na) for i in range(3)) + (round(na * 255),)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)

    def frame(self, x0, y0, x1, y1, c):
        for x in range(x0, x1 + 1):
            self.set(x, y0, c); self.set(x, y1, c)
        for y in range(y0, y1 + 1):
            self.set(x0, y, c); self.set(x1, y, c)

    def line(self, x0, y0, x1, y1, c, a=1.0):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(int(math.ceil(n)) + 1):
            t = min(1, i / n)
            self.over(int(round(x0 + (x1 - x0) * t)), int(round(y0 + (y1 - y0) * t)), c, a)

    def paint(self, f):
        """f(x, y) gives a colour or None."""
        for y in range(self.h):
            for x in range(self.w):
                c = f(x, y)
                if c is not None:
                    self.p[y][x] = rgb(c)
        return self

    def stamp(self, rows, palette, x0=0, y0=0):
        for y, row in enumerate(rows):
            for x, k in enumerate(row):
                if k in palette:
                    self.set(x0 + x, y0 + y, palette[k])
        return self

    def outline(self, c):
        """A dark edge around everything that is drawn."""
        o = [(x, y) for y in range(self.h) for x in range(self.w) if self.p[y][x][3] == 0 and any(
            0 <= x + dx < self.w and 0 <= y + dy < self.h and self.p[y + dy][x + dx][3] > 0 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        for x, y in o:
            self.set(x, y, c)
        return self

    def save(self, name):
        raw = b"".join(b"\0" + bytes(v for px in row for v in px) for row in self.p)
        chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
        with open(path(ASSETS + "/textures/" + name + ".png"), "wb") as f:
            f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", self.w, self.h, 8, 6, 0, 0, 0))
                    + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
        return self
