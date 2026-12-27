"""Every texture of the mod."""
import math, random
from pixel import Img, mix, rgb, ASSETS

TAU = math.tau
W = lambda a: (255, 255, 255, max(0, min(255, round(a * 255))))


# ------------------------------------------------------------------ magic circles and light

def circle(size, outer=True, teeth=16, notch=True):
    """A crisp ring. White, because the game colours it."""
    im, c = Img(size), (size - 1) / 2
    R = c - 0.5

    def ring(r, width, alpha):
        for y in range(size):
            for x in range(size):
                if abs(math.hypot(x - c, y - c) - r) <= width / 2:
                    im.over(x, y, W(alpha))
    if outer:
        tooth = max(2, size // 22)
        for y in range(size):
            for x in range(size):
                d, a = math.hypot(x - c, y - c), (math.atan2(y - c, x - c) / TAU * teeth) % 1
                if R - tooth <= d <= R and abs(a - .5) < .25:
                    edge = d > R - 1.2 or abs(abs(a - .5) - .25) < .06
                    im.over(x, y, W(.95 if edge else .30))
        ring(R - tooth - 1, 1.6, 1)
        ring(R - tooth - max(3, size // 26), 1, .55)
        inner = R - tooth - max(12, size // 6)
        ring(inner, 1, .9)
        n = teeth * 3
        for i in range(n):
            a = TAU * i / n
            r0 = inner - 1
            r1 = r0 - (3 if i % 3 == 0 else 1.5) * size / 96
            im.line(c + math.cos(a) * r0, c + math.sin(a) * r0, c + math.cos(a) * r1, c + math.sin(a) * r1, W(.8 if i % 3 == 0 else .45))
        if notch:                                              # reading starts after this mark
            for k in range(-2, 3):
                for j in range(tooth + 2):
                    if abs(k) <= j / 2:
                        im.set(round(c + k), round(c - R + tooth + 2 + j), W(1))
    else:
        r = R * .98
        ring(r, 1.3, .9)
        for turn in (0, .5):                                   # hexagram
            pts = [(c + math.cos(TAU * (i + turn) / 3 - TAU / 4) * r, c + math.sin(TAU * (i + turn) / 3 - TAU / 4) * r) for i in range(3)]
            for i in range(3):
                im.line(*pts[i], *pts[(i + 1) % 3], W(.85))
        ring(r * .5, 1.2, .9)
        ring(r * .2, 1, .6)
        for i in range(6):
            a = TAU * i / 6
            x, y = c + math.cos(a) * r * .5, c + math.sin(a) * r * .5
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    if abs(dx) + abs(dy) < 2:
                        im.set(round(x + dx), round(y + dy), W(1))
    return im


def lights():
    im = Img(64)
    im.paint(lambda x, y: W(max(0, 1 - math.hypot(x - 31.5, y - 31.5) / 31.5) ** 2.2)).save("fx/glow")
    # Star-shaped flash.
    im = Img(64)
    im.paint(lambda x, y: W(min(1, .9 / (1 + abs(x - 31.5) * abs(y - 31.5) * .35) * max(0, 1 - math.hypot(x - 31.5, y - 31.5) / 31.5) ** 1.3))).save("fx/flash")
    # Cross-section of a ray of light: bright core, soft sides.
    im = Img(16, 4)
    im.paint(lambda x, y: W(max(0, 1 - abs(x - 7.5) / 8) ** 1.6)).save("fx/line")
    # Shock wave: soft inside, sharp outside.
    im = Img(128)

    def shock(x, y):
        d = math.hypot(x - 63.5, y - 63.5) / 63.5
        return W(0 if d > 1 else (d ** 9) * (1 if d < .97 else (1 - d) / .03))
    im.paint(shock).save("fx/shock")
    # Rising light, for pillars and walls. Tiles vertically.
    r = random.Random(4)
    streaks = [(r.randrange(32), r.randrange(64), r.randrange(8, 30), r.random() * .7 + .3) for _ in range(46)]
    im = Img(32, 64)
    for x, y, n, a in streaks:
        for j in range(n):
            im.over(x, (y + j) % 64, W(a * math.sin(math.pi * j / n)))
    for y in range(64):
        for x in range(32):
            im.over(x, y, W(.10))
    im.save("fx/streaks")
    # Hexagons for shields. Tiles both ways.
    w, h = 48, 28 * 2
    im = Img(w, 56)

    def hexes(x, y):
        best = []
        for cx, cy in [(i * 24, j * 28 + (14 if i % 2 else 0)) for i in range(-1, 4) for j in range(-1, 4)]:
            dx, dy = abs(x + .5 - cx), abs(y + .5 - cy)
            best.append((max(dy / 14, (dx * 1.75 + dy) / 28), (cx, cy)))
        d, cell = min(best)
        k = (cell[0] % 48 * 7 + cell[1] % 56 * 3) % 5 / 5
        return W(1 if d > .9 else .55 if d > .8 else .10 + .13 * k)
    im.paint(hexes).save("fx/hex")
    for s in (48, 128):
        circle(s, True, 12 if s < 64 else 24).save(f"fx/circle_{s}")
    circle(32, False).save("fx/star_32")
    circle(80, False).save("fx/star_80")


# ------------------------------------------------------------------ particles (white, coloured in game)

def particles():
    im = Img(16)
    im.paint(lambda x, y: W(min(1, max(0, 1 - math.hypot(x - 7.5, y - 7.5) / 7.8) ** 1.7 * 1.25))).save("particle/mote")
    P = {"#": W(1), "+": W(.75), "-": W(.45), ".": W(.2)}
    sets = {
        "spark": [["...-...", "...+...", "..-#-..", "-+###+-", "..-#-..", "...+...", "...-..."],
                  ["", "...-...", "...+...", ".-+#+-.", "...+...", "...-...", ""],
                  ["", "", "...-...", "..-#-..", "...-...", "", ""]],
        "ember": [["..-+-..", ".-+#+-.", ".+###+.", "-+###+-", "-+###+.", ".-+#+-.", "..-+-.."],
                  ["", "..-+-..", ".-+#+-", ".+##+-.", "..++-..", "...-...", ""],
                  ["", "", "...-...", "..-+-..", "...-...", "", ""]],
        "flake": [["#..#..#", ".+.#.+.", "..+#+..", "#######", "..+#+..", ".+.#.+.", "#..#..#"],
                  ["", ".+.+.+.", "..+#+..", ".+###+.", "..+#+..", ".+.+.+.", ""],
                  ["", "", "..-+-..", "..+#+..", "..-+-..", "", ""]],
        "leaf": [["....-+#", "..-+##+", ".-+#+#-", "-+#+##-", "+#+##-.", "++##-..", "-.-...."],
                 ["", "...-+#.", "..+#+#.", ".+#+#-.", ".-+#-..", "..-....", ""],
                 ["", "", "...-+..", "..+#-..", "...-...", "", ""]],
        "drop": [["...+...", "...#...", "..+#+..", "..###..", ".+###+.", ".-###-.", "..-+-.."],
                 ["", "...+...", "..-#-..", "..+#+..", "..+#+..", "...-...", ""],
                 ["", "", "...-...", "..-#-..", "...-...", "", ""]],
        "shard": [["...#+..", "..##+-.", ".###+-.", ".##++-.", ".##+--.", "..#+-..", "...-..."],
                  ["", "...#+..", "..##+..", "..#+-..", "...+-..", "", ""],
                  ["", "", "...#...", "..#+-..", "...-...", "", ""]],
        "smoke": [["..-+-..", ".-+++-.", "-+++++-", "-++#++-", ".++++-.", ".-++--.", "..--..."],
                  ["...--..", "..-+--.", ".-++++-", ".-+++--", "..-++-.", "...--..", ""],
                  ["", "...-...", "..---..", "..-+-..", "...--..", "", ""]],
    }
    for name, frames in sets.items():
        for i, rows in enumerate(frames):
            Img(8).stamp(rows, P).save(f"particle/{name}_{i}")


# ------------------------------------------------------------------ materials for the wand parts

METALS = {                                                     # dark to light, tuned to sit next to Create's own metals
    "andesite": ["4b4a47", "62615c", "7c7b74", "96958c", "b0afa3", "c9c8bb"],
    "copper": ["6d3322", "8f4630", "b05f41", "cc7b56", "e59a70", "f7bf95"],
    "brass": ["5a3817", "7c5120", "a3722b", "c79238", "e0b254", "f3d98c"],
    "steel": ["22262e", "323843", "464e5c", "5e6878", "7c889a", "a5b1c2"],
    "heartglass": ["7d2f6e", "a8488c", "cf6aa8", "ec93c4", "fbbfdd", "ffe6f4"],
}
WOODS = {"spruce": ["2b1c12", "3a2719", "4c3421", "5f432b", "755538"], "dark": ["1d1512", "2a1e19", "382922", "48362c", "5b4639"]}
GEMS = {
    "amethyst": ["4a2f86", "6a49ae", "8a67cf", "a988ea", "cbaefb", "f3dcff"],
    "resonant": ["3b2f9a", "5847c8", "7a68ea", "9d92fb", "c3bfff", "efeaff"],
    "radiant": ["8a2f9c", "b448c4", "d86ae0", "f093ef", "fbbcf8", "ffe8ff"],
    "sovereign": ["1f5a8c", "2d83b8", "45abd8", "6fd0ee", "a5ebfb", "e6fdff"],
    "heartglass": ["a02a5c", "cf3f78", "f0629a", "fc92ba", "ffc0d8", "fff0f6"],
}


def materials():
    for name, pal in METALS.items():
        r = random.Random(name)

        def metal(x, y):
            v = 3 - (y % 8 == 7) * 2 - (x % 8 == 7) + (y % 8 == 0) + (x % 8 == 0) - (y > 10) + (r.random() < .12) - (r.random() < .10)
            if (x % 8, y % 8) in ((2, 2), (5, 5)):
                v = 5 if x % 8 == 2 else 1
            return pal[max(0, min(5, v))]
        Img(16).paint(metal).save(f"item/part/{name}")
    for name, pal in WOODS.items():
        r = random.Random(name)
        grain = [r.randrange(3) for _ in range(16)]
        Img(16).paint(lambda x, y: pal[max(0, min(4, 1 + grain[x] + (r.random() < .18) - (y % 6 == 5) - ((x + y // 5) % 5 == 4)))]).save(f"item/part/{name}")
    for name, pal in GEMS.items():
        r = random.Random(name)

        def gem(x, y):                                         # light at the top, with cut facets
            v = 4.6 - y * .28 + (1.4 if x % 4 == 0 else -.6 if x % 4 == 3 else 0) + (.8 if (x + y) % 7 == 0 else 0)
            return pal[max(0, min(5, int(v + r.random() * .5)))]
        Img(16).paint(gem).save(f"item/part/gem_{name}")
    # Precision parts: brass with golden cogs and a violet line of current.
    pal = METALS["brass"]
    im = Img(16)

    def precision(x, y):
        d = math.hypot(x % 8 - 3.5, y % 8 - 3.5)
        if d < 1.2:
            return "e9a6ff"
        if d < 3.2:
            return pal[5 if (x + y) % 3 else 4]
        return pal[1 + (x % 8 == 0) + (y % 8 == 0)]
    im.paint(precision).save("item/part/precision")


# ------------------------------------------------------------------ grimoire item, blocks, effect icons

def items_and_blocks():
    pal = {"k": "1b1226", "a": "2f1d45", "b": "432a62", "c": "5b3b82", "d": "7a54a8", "g": "8f5f24", "h": "d9a743", "i": "fce9a6",
           "p": "e9dcc0", "q": "c9b68f", "m": "8a67cf", "n": "cbaefb", "o": "f3dcff"}
    Img(16).stamp([
        "  kkkkkkkkkkk   ",
        " khbccccccccchk ",
        " kbhcbbbbbbchbk ",
        " kbcbbhhhhbbccpk",
        " kabbhg..ghbbcqk",
        " kabhg.nm.ghbcpk",
        " kabh.nom..hbcqk",
        " kabh.nmm..hbcpk",
        " kabhg.mm.ghbcqk",
        " kabbhg..ghbbcpk",
        " kaabbhhhhbbbcqk",
        " kahbbbbbbbbhbpk",
        " khaaaaaaaaaahqk",
        " kkqpqpqpqpqpqpk",
        "  kkqqqqqqqqqqkk",
        "   kkkkkkkkkkk  "], {**pal, ".": "2f1d45"}).save("item/grimoire")

    A, B, G = METALS["andesite"], METALS["brass"], GEMS["amethyst"]
    r = random.Random(8)

    def plank(x, y):                                           # andesite casing: framed, with inner boards
        e = min(x, y, 15 - x, 15 - y)
        if e == 0:
            return A[1]
        if e == 1:
            return A[4] if x == 1 or y == 1 else A[2]
        if e == 2:
            return A[0]
        return WOODS["spruce"][max(0, min(4, 2 + (r.random() < .3) - (y % 4 == 2) * 2 + (y % 4 == 3)))]
    Img(16).paint(plank).save("block/singing_stand_side")
    im = Img(16)

    def top(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        if d < 1.6:
            return A[0]
        if d < 3.6:
            return G[3 + (x < 8) - (y > 8)]
        if d < 4.8:
            return B[3 + (x + y < 14) - (x + y > 18)]
        if d < 6.4:
            return A[3 + (r.random() < .25) - (r.random() < .2)]
        return A[1 + (min(x, y, 15 - x, 15 - y) > 0)]
    im.paint(top).save("block/singing_stand_top")
    Img(16).paint(lambda x, y: G[max(0, min(5, 4 - abs(x - 5) // 2 + (y % 5 == 0) - (y > 11)))] if 0 < x % 5 < 4 else B[3 if y % 3 else 4]).save("block/singing_stand_core")
    Img(16).paint(lambda x, y: A[max(0, min(5, 3 + (y == 0) - (y == 15) * 2 + (r.random() < .15) - (r.random() < .15)))]).save("block/singing_stand_base")

    # Ward glass: a hexagon frozen in light.
    def ward(x, y):
        dx, dy = abs(x - 7.5), abs(y - 7.5)
        d = max(dy / 7.4, (dx * 1.7 + dy) / 14.8)
        if d > .99:
            return (150, 205, 255, 70)
        if d > .84:
            return (205, 235, 255, 190)
        return (95, 170, 255, 60 if (x - y) % 6 else 105)
    Img(16).paint(ward).save("block/ward_glass")

    icons = {
        "soaked": ("3f8cff", "a9d2ff", ["...##...", "...##...", "..####..", "..####..", ".##+###.", ".#+####.", ".######.", "..####.."]),
        "silenced": ("7f8bc8", "dfe4ff", ["#..##...", "##.###..", ".####+#.", "..####+#", ".#.####.", "##..####", "#....###", "......##"]),
        "exposed": ("ff9a6b", "ffe0c8", ["#..##..#", ".#.##.#.", "..#..#..", "##.++.##", "##.++.##", "..#..#..", ".#.##.#.", "#..##..#"]),
        "apotheosis": ("ffe28a", "ffffff", ["#..##..#", ".#.##.#.", "..####..", "###++###", "###++###", "..####..", ".#.##.#.", "#..##..#"]),
        "colossus": ("c09468", "ffe6c4", ["...##...", "...##...", ".######.", "#.####.#", "#.####.#", "..#..#..", "..#..#..", ".##..##."]),
        "shrunk": ("e0954a", "ffdca8", ["##....##", "###..###", ".##..##.", "...++...", "...++...", ".##..##.", "###..###", "##....##"]),
    }
    for name, (main, light, rows) in icons.items():
        im = Img(18)
        for y, row in enumerate(rows):
            for x, k in enumerate(row):
                if k in "#+":
                    c = light if k == "+" or y < 2 else main
                    im.rect(1 + x * 2, 1 + y * 2, 2 + x * 2, 2 + y * 2, c)
        im.outline("1b1226").save("mob_effect/" + name)


# ------------------------------------------------------------------ the grimoire's pages

BW, BH = 384, 224


def book():
    im = Img(512, 256)
    r = random.Random(21)
    leather = ["1c1128", "2a1a3d", "392452", "4a3069", "5e4182"]
    paper = ["b89f74", "cdb78c", "dcc9a1", "e8d9b7", "f1e6cb", "f7efdb"]
    brass = METALS["brass"]
    # Cover.
    for y in range(BH):
        for x in range(BW):
            e = min(x, y, BW - 1 - x, BH - 1 - y)
            corner = min(x, BW - 1 - x) + min(y, BH - 1 - y)
            if corner < 4:
                continue
            v = 0 if e == 0 or corner == 4 else 3 if (y == 1 or x == 1) else 1 if e < 3 else 2
            if e > 3 and r.random() < .16:
                v += r.choice((-1, 1))
            im.set(x, y, leather[max(0, min(4, v))])
    # Edges of the pages below, then the two pages.
    for side in (0, 1):
        x0, x1 = (8, 190) if side == 0 else (193, 375)
        for k in range(3):
            im.rect(x0 + (k if side else -k + 2), 9 + k, x1 + (k if side else -k + 2) - 2, BH - 10 + k - 2, paper[k % 2])
        for y in range(8, BH - 9):
            for x in range(x0 + 1, x1):
                spine = (190 - x) if side == 0 else (x - 193)
                edge = min(x - x0 - 1, x1 - 1 - x, y - 8, BH - 10 - y)
                v = 4.1 + math.sin(x * .05 + y * .021 + side) * .35 + math.sin(y * .09 - x * .03) * .25
                if spine < 26:
                    v -= (26 - spine) / 26 * 2.6
                if edge < 5:
                    v -= (5 - edge) * .22
                bayer = ((x % 2) * 2 + (y % 2) * 3) % 4 / 4 - .375                # dithering keeps it pixel art
                im.set(x, y, paper[max(0, min(5, int(round(v + bayer * .8))))])
        for _ in range(60):                                    # old stains
            x, y = r.randrange(x0 + 6, x1 - 6), r.randrange(14, BH - 16)
            im.over(x, y, paper[1], .5)
    # A thin inked frame on each page.
    ink = (108, 78, 52, 150)
    for x0, x1 in ((14, 184), (199, 369)):
        y0, y1 = 14, BH - 15
        for x in range(x0 + 5, x1 - 4):
            im.over(x, y0, ink); im.over(x, y1, ink)
        for y in range(y0 + 5, y1 - 4):
            im.over(x0, y, ink); im.over(x1, y, ink)
        for cx, cy, sx, sy in ((x0, y0, 1, 1), (x1, y0, -1, 1), (x0, y1, 1, -1), (x1, y1, -1, -1)):
            for i in range(5):
                im.over(cx + sx * i, cy + sy * (4 - i), ink)
            im.over(cx + sx * 1, cy + sy * 1, ink)
    # Brass corners with a rivet.
    for cx, cy, sx, sy in ((0, 0, 1, 1), (BW - 1, 0, -1, 1), (0, BH - 1, 1, -1), (BW - 1, BH - 1, -1, -1)):
        for i in range(20):
            for j in range(20):
                if i + j < 4 or i + j > 20 or (i > 6 and j > 6):
                    continue
                v = 3 + (i + j < 7) - (i + j > 18) - (i == 6 and j > 6) - (j == 6 and i > 6)
                if i + j in (4, 20):
                    v = 0
                if (i, j) in ((6, 6),):
                    v = 5
                im.set(cx + sx * i, cy + sy * j, brass[max(0, min(5, v))])
        for i, j, v in ((5, 5, 5), (6, 5, 4), (5, 6, 4), (6, 6, 1), (12, 3, 5), (3, 12, 5), (13, 3, 1), (3, 13, 1)):
            im.set(cx + sx * i, cy + sy * j, brass[v])
    # Ribbon.
    for y in range(4, BH + 0):
        w = 191 + round(math.sin(y * .03))
        for x in range(-2, 3):
            if y > BH - 8 and abs(x) < (y - BH + 9) / 3:
                continue
            im.set(w + x, y, ["6b2a5c", "8f3c79", "b0529a", "8f3c79", "5a2350"][x + 2])
    # Small pieces, to the right of the book: slots, tabs, buttons.
    def slot(x0, y0, face, rim, lit):
        for y in range(20):
            for x in range(20):
                d = math.hypot(x - 9.5, y - 9.5)
                if d < 9.9:
                    im.set(x0 + x, y0 + y, rim[0] if d > 9 else rim[2 if x + y < 19 else 1] if d > 7.4 else rim[0] if d > 6.8 else face[0 if x + y < 16 else 1])
        if lit:
            im.set(x0 + 5, y0 + 4, "ffffff")
    slot(392, 0, ["2a1a3d", "392452"], ["3a2410", brass[3], brass[5]], True)
    slot(414, 0, ["392452", "4a3069"], ["3a2410", brass[4], "fff6d0"], True)
    slot(436, 0, ["b89f74", "cdb78c"], ["7d6844", "a89066", "dcc9a1"], False)
    # Tab: 20 x 20, quiet and active.
    for k, (face, rim) in enumerate(((paper[2], paper[0]), (paper[5], "8f5f24"))):
        x0 = 392 + k * 22
        for y in range(18):
            for x in range(20):
                if (x in (0, 19) and y in (0, 17)):
                    continue
                im.set(x0 + x, 24 + y, rim if x in (0, 19) or y in (0, 17) else face)
    # Tabs of the journal, which hang below the book: 28 x 20, quiet and active.
    for k, (face, rim) in enumerate(((paper[2], paper[0]), (paper[5], "8f5f24"))):
        x0 = 392 + k * 30
        for y in range(20):
            for x in range(28):
                if y in (18, 19) and x in (0, 27) or y == 19 and x in (1, 26):
                    continue
                edge = x in (0, 27) or y == 19 or y == 18 and x in (1, 26)
                im.set(x0 + x, 90 + y, rim if edge else mix(face, rim, .45 - y * .12) if y < 4 else face)
    # Direction buttons: 40 x 16, quiet and active, for each direction.
    for row, (dark, main, light) in enumerate((("8f5a1c", "e09a3c", "ffd48a"), ("2f5a8f", "5b9be0", "b4dcff"))):
        for k in range(2):
            x0, y0 = 392 + k * 44, 46 + row * 20
            for y in range(16):
                for x in range(40):
                    if x in (0, 39) and y in (0, 15):
                        continue
                    edge = x in (0, 39) or y in (0, 15)
                    im.set(x0 + x, y0 + y, (dark if edge else mix(main, light, .5) if y == 1 else main) if k else (paper[0] if edge else paper[3]))
    im.save("gui/grimoire")

    # The big gear behind the ring of slots.
    S = 160
    gear, c = Img(256), (S - 1) / 2
    for y in range(S):
        for x in range(S):
            d, a = math.hypot(x - c, y - c), math.atan2(y - c, x - c)
            t = (a / TAU * 24) % 1
            tooth = abs(t - .5) < .27
            R = 79 if tooth else 73
            if d > R or d < 47:
                spoke = d >= 20 and abs(((a / TAU * 6) % 1) - .5) < 3.2 / max(d, 1) * .95 / TAU * 6
                hub = 14 <= d < 20
                if d < 47 and (spoke or hub):
                    im2 = (92, 66, 44, 60)
                    gear.set(x, y, im2)
                continue
            light = math.cos(a + 2.35)
            v = 3 + light * 1.2 + (d > R - 1.5) * -2.4 + (d < 48.2) * -2.4 + (abs(d - 70) < .8) * -1.3 + (abs(d - 69) < .6) * 1 + (abs(d - 50.5) < .6) * .9
            v += ((x % 2) * 2 + (y % 2) * 3) % 4 / 4 * .7 - .3
            gear.set(x, y, METALS["brass"][max(0, min(5, int(round(v))))])
    gear.save("gui/gear")


def main():
    for f in (lights, particles, materials, items_and_blocks, book):
        f()
        print("ok", f.__name__)


if __name__ == "__main__":
    main()
