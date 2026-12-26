"""Items, the helm reader, the Wellspring core and creature skins, drawn the way Minecraft draws them:
few pixels, big calm shapes, an outline in a darker tone of the same colour, and light from the top left."""
import math, random
from make_models import PART, box, claws, fix, rod, round_rod
from pixel import ASSETS, Img, rgb, save_json

# outline, dark, middle, light, bright, shine
AME = {
    "wind": ["3f6b3a", "5d9450", "86bd68", "b4dc8a", "daf2b4", "fbffe6"],
    "tide": ["173f8a", "2160bd", "2f86e0", "57b2f5", "97dcff", "eafaff"],
    "deep": ["3b2679", "5937a6", "7d55cf", "a37bec", "d0a9fa", "fce3ff"],
    "sky": ["47789c", "6ba5c9", "98cde8", "c3e9f8", "e6f8ff", "ffffff"],
    "ember": ["7c1f12", "b8381a", "e6632a", "fb9340", "ffc66b", "fff3bd"],
    "void": ["5a1262", "8a1f8f", "bd3bb8", "e566d3", "fb9fe4", "ffe4f7"],
}
RESONANT = ["322a86", "4a42b4", "6b66de", "938ff5", "c2c0ff", "f4f2ff"]
RADIANT = ["7a1c80", "a836a8", "d45ccb", "f08be0", "ffbdee", "fff0fb"]
SOVEREIGN = ["145a7d", "1f83a8", "36afcf", "68d5e8", "a9f1f7", "f0ffff"]
SPIRIT = ["3d5a94", "5d80bd", "87abe0", "b2d0f5", "d9eaff", "ffffff"]
HEART = ["8c1440", "bf2559", "e84677", "ff7899", "ffb0bf", "fff1ee"]
ANDESITE = ["39433f", "56625c", "76837b", "98a399", "bcc3b5", "dfe2d2"]
COPPER = ["6e2f1f", "9c4a30", "c4663f", "e0855a", "f5ab80", "ffd3b0"]
BRASS = ["6b3a1c", "9c6328", "c98d3c", "e6b45a", "f8d987", "fff3c4"]
STEEL = ["1d1f2b", "2f3342", "454b5e", "5f677d", "828ba1", "b3bbcc"]
WOOD = ["2c1d11", "4a3119", "6b4826", "8a6236", "a97d4a", "c79a63"]
AMETHYST = AME["deep"]


def art(rows, pal, extra=None, edge=None):
    p = {str(i): c for i, c in enumerate(pal)}
    p.update(extra or {})
    return Img(16).stamp([r.ljust(16) for r in rows], p).outline(edge or pal[0])


SHAPES = {
    "deep": ["", "", "         445", "        34455", "       2344533", "      22344332", "     223443322", "    223443322", "   223443322", "  1224433221", "  112433221", "   11332211", "    112211", "     111"],
    "tide": ["", "       4", "       45", "      345", "      3445", "     33455", "     334455", "    2334445", "    23344453", "   2233444433", "   2235544332", "   2235543322", "    22333322", "     222222"],
    "ember": ["", "        4", "       45", "       455", "    3  455  3", "    33 4553 34", "    3344554344", "   23344554433", "   23344555433", "   22344554332", "   22334544332", "    2233443322", "     22333322", "      222222"],
    "wind": ["", "        3445", "      334455", "     33445", "    23344", "    2344", "   22345", "   22345       ", "   22344     4", "   122344   44", "    12233444443", "     122333332", "      1122222", "        111"],
    "sky": ["", "       4", "       45", "       45", "      3445", "      3455", "    33345554", " 33333445555444", "    22334443", "      2334", "      2334", "       23", "       23", "       2"],
    "void": ["", "       45", "      3445", "     33 445", "    33   445", "   333    44", "   23      34", "   22  55  34", "   22  55  33", "    2      33", "    22    33", "     22  332", "      22332", "       22"],
}
CRYSTALS = {
    "resonant": ["", "       5", "      455", "     34455", "     34455", "     33445", "  4  33445", " 445 23445  4", " 3452233445 45", " 33422334453445", " 23322334433344", " 22322233433334", "  2222223333332", "   12222223322", "     1111111"],
    "radiant": ["       5", "      455", "     34455", "     34455", "  4  33455  4", " 445 33445 445", " 34523344534455", " 33452334434455", " 23342334434445", " 23342233433444", "  2334223343344", "  223342233344", "   2233223333", "    12222222", "      11111"],
    "sovereign": ["       5", "      455", "  5  34455  5", " 45  34455  45", " 345 33455 345", " 334533445 3445", " 233434445 3344", " 23343344433344", "  2334334443344", "  223334444334", "  aabbbbbbbbaa", "  abbccbccbcba", "  aabbbbbbbbaa", "   aaaaaaaaaa"],
    "spirit": ["", "       5", "      4555", "     344555", "    33445555", "    33445555", "    33444555", "    3kk44kk5", "    3kk44kk5", "    33444444", "    23344444", "    22334443", "     223343", "     2 33 3", "       2"],
}
SHEET = ["", "", "", "         34", "       334445", "     3344444554", "   33444444445544", "  5444444444455443", "  45554444444544332", "   3445554455443322", "    2334455544332", "      22334433 2", "        223322", "          22"]


def materials():
    for n, rows in SHAPES.items():
        art(rows, AME[n]).save(f"item/{n}_amethyst")
    art(["", "", "", "", "          4", "    4", "        45", "       3445", "      334454", "     23344443", "    2233444333", "   223333433322", "  22222333332221", "   1112222211"], AMETHYST).save("item/amethyst_dust")
    art(CRYSTALS["resonant"], RESONANT).save("item/resonant_crystal")
    art(CRYSTALS["radiant"], RADIANT).save("item/radiant_crystal")
    art(CRYSTALS["sovereign"], SOVEREIGN, {"a": BRASS[1], "b": BRASS[3], "c": BRASS[5]}).save("item/sovereign_crystal")
    art(CRYSTALS["spirit"], SPIRIT, {"k": "24365f"}).save("item/spirit_crystal")
    # Resonant metals: the shape everyone knows from Create, with one vein of light through it.
    vein = ((3, 0), (4, 0), (5, -1), (6, -1), (7, 0), (8, 1), (9, 1), (10, 0), (11, -1), (12, -1))

    def sheet(name, pal, light, bend=0.0, thick=1, rivets=False):
        im = Img(16)
        lift = lambda x: bend * ((x - 7.5) / 6.5) ** 2
        inside = lambda x, y: abs(x - 7.5) / 6.6 + abs(y - lift(x) - 7) / 4.6 <= 1
        for x in range(16):
            for y in range(16):
                if inside(x, y):
                    v = 3 + (x + 1.6 * y < 14) - (x + 1.6 * y > 23)
                    if not inside(x, y - 1) or not inside(x - 1, y) and y < 8:
                        v = 5 if x < 10 else 4
                    im.set(x, y, pal[v])
                elif any(inside(x, y - k) for k in range(1, thick + 1)):
                    im.set(x, y, pal[1 if x > 7 else 2])
        for x, dy in vein[1:-1]:
            y = round(7 + lift(x)) + dy
            im.set(x, y, light[1])
            im.set(x, y + 1, light[0])
        if rivets:
            for x, y in ((3, 7), (12, 7), (7, 4), (8, 10)):
                im.set(x, y, pal[1])
        im.outline(pal[0]).save(f"item/{name}")
    violet = ("9a6fe6", "f0d6ff")
    sheet("resonant_copper", COPPER, violet, bend=3.2)
    sheet("resonant_brass", BRASS, violet)
    sheet("resonant_sturdy_sheet", STEEL, ("36afcf", "c9fbff"), thick=2, rivets=True)
    im = Img(16)                                              # a rough block of alloy with crystal grown into it
    for y in range(16):
        for x in range(16):
            top = abs(x - 7.5) / 6 + abs(y - 5.5) / 3.2 <= 1
            side = 2 <= x <= 13 and y > 5.5 and y - 5.5 <= 3.2 * (1 - abs(x - 7.5) / 6) + 5
            if top:
                im.set(x, y, ANDESITE[5 if x + y < 10 else 4])
            elif side:
                im.set(x, y, ANDESITE[(3 if y < 10 else 2) if x < 8 else (2 if y < 10 else 1)])
    for x, y, c in ((4, 8, 1), (4, 9, 0), (5, 9, 1), (5, 10, 0), (6, 10, 1), (6, 11, 0), (9, 11, 1), (9, 12, 0), (10, 9, 1), (10, 10, 1), (10, 11, 0), (11, 8, 1), (11, 9, 0), (7, 5, 1), (8, 5, 0), (9, 4, 1)):
        im.set(x, y, violet[c])
    im.outline(ANDESITE[0]).save("item/resonant_andesite")
    # The mechanism: brass wheel, dark ring, one crystal that lights it up.
    for name, core in (("resonant_mechanism", {"x": RADIANT[2], "y": RADIANT[4], "z": RADIANT[5]}), ("incomplete_resonant_mechanism", {"x": "3a2a22", "y": "4c382c", "z": "5f483a"})):
        art(["", "      44 44", "    4455554", "   4455555443", "   45kkkkkk443", "  445k yyx k43", "  45kkyzyxxk333", "  45k yzyxx k33", "  45k yyyxx k33", "  44kkyyxxxk332", "   44k xxx k32", "   344kkkkk332", "    34433322", "     33 322"],
            BRASS, {"k": BRASS[1], **core}).save(f"item/{name}")
    # Heartglass: a cut heart with a light that crosses it now and then.
    rows = ["", "", "   333   333", "  35554 45553", " 3555443445543", " 3554344434443", " 3543445443432", " 2434455544322", "  24344544322", "   223444321", "    2234321", "     22321", "      221", "       1"]
    base = art(rows, HEART)
    frames = 24
    sheet = Img(16, 16 * frames)
    for f in range(frames):
        for y in range(16):
            for x in range(16):
                c = base.p[y][x]
                if c[3] and c[:3] != tuple(int(HEART[0][i:i + 2], 16) for i in (0, 2, 4)):
                    d = x + y - (f * 3 - 4)
                    if d in (0, 1):
                        c = tuple(int(c[i] + (255 - c[i]) * (.75 if d == 0 else .45)) for i in range(3)) + (255,)
                sheet.p[f * 16 + y][x] = c
    sheet.save("item/heartglass")
    with open(ASSETS + "/textures/item/heartglass.png.mcmeta", "w") as f:
        f.write('{"animation": {"frametime": 2, "frames": [' + ", ".join(['{"index": 0, "time": 50}'] + [str(i) for i in range(1, 14)]) + "]}}")


def workshop():
    # A stamp: wooden knob, brass neck, and a block of amethyst that carries the glyph.
    art(["", "     ccd", "    bccdd", "    bbccd", "     bbc", "      34", "      34", "     3345", "   33344455", "   23334445", "   22333344", "   gghhhhii", "   ghpppphi", "   gghphphh", "    gggghh"], BRASS,
        {"b": WOOD[2], "c": WOOD[3], "d": WOOD[5], "g": AMETHYST[1], "h": AMETHYST[2], "i": AMETHYST[4], "p": AMETHYST[5]}, "3a2413").save("item/rune_stamp")
    # Plates: one curved piece of armour. What sits in the middle tells which one it is.
    plate = ["", "   44444444", "  4555555543", "  4544444432", "  4544444432", "  4544444432", "  4544444432", "  4544444432", "  4544444432", "  3444444332", "   344444332", "    3444332", "     34332", "      322"]
    marks = {
        "etched": (COPPER, ["", "", "", "  k  k", "  kkkk", "   kk", "   kk", "  k  k"], {"k": COPPER[1]}),
        "inlaid": (BRASS, ["", "", "", "   ab", "  aabc", "  ddbc", "   dd"], {"a": RADIANT[4], "b": RADIANT[3], "c": RADIANT[2], "d": RADIANT[2]}),
        "geared": (BRASS, ["", "", "", "  k kk", " kkkkk ", "  k  kk", " kk  k", "  kkkkk", "  kk k"], {"k": BRASS[1]}),
        "sturdy_cast": (STEEL, ["", " o     o", "", "   ab", "  aabc", "  ddbc", "   dd", " o     o"], {"a": SOVEREIGN[4], "b": SOVEREIGN[3], "c": SOVEREIGN[2], "d": SOVEREIGN[2], "o": STEEL[5]}),
        "heartglass": (HEART, ["", "", "", "  a  a", " aaaaaa", " aaaaaa", "  aaaa", "   aa"], {"a": HEART[5]}),
    }
    for n, (pal, mark, colours) in marks.items():
        im = Img(16).stamp([r.ljust(16) for r in plate], {str(i): c for i, c in enumerate(pal)})
        im.stamp(mark, colours, 3, 1)
        im.outline(pal[0]).save(f"item/{n}_plate")
    # Collars: a band seen from above and in front, with one stone.
    band = ["", "", "", "     333333", "   33222222333", "  322      2233", "  32        223", " 43          33", " 443        334", " 4444      4433", " 34555444444433", "  334555544432", "   2333gg3322", "     222gg22"]
    for n, pal, gem in (("brass", BRASS, AMETHYST), ("precision", COPPER, RADIANT), ("sturdy", STEEL, SOVEREIGN)):
        rows = [list(r.ljust(16)) for r in band]
        im = Img(16).stamp(["".join(r).replace("g", "3") for r in rows], {str(i): c for i, c in enumerate(pal)}).outline(pal[0])
        for x, y, c in ((7, 9, gem[5]), (8, 9, gem[4]), (6, 10, gem[3]), (7, 10, gem[4]), (8, 10, gem[3]), (9, 10, gem[2]), (7, 11, gem[2]), (8, 11, gem[1]), (7, 8, gem[0]), (8, 8, gem[0]), (6, 9, gem[0]), (9, 9, gem[0]), (5, 10, gem[0]), (10, 10, gem[0]), (6, 11, gem[0]), (9, 11, gem[0]), (7, 12, gem[0]), (8, 12, gem[0])):
            im.set(x, y, c)
        im.save(f"item/{n}_collar")
    # The halo: a thin sun. Eight rays, one stone.
    im, c = Img(16), 7.5
    gold = ["8a5a1e", "c08a32", "e6b84f", "fbdc7d", "fff2b8", "ffffff"]
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - c, y - c)
            if 3.9 < d < 5.9:
                im.set(x, y, gold[4 if x + y < 12 else 3 if x + y < 17 else 2])
    for a, b in ((7, 0), (8, 0), (7, 1), (8, 1), (0, 7), (0, 8), (1, 7), (1, 8), (15, 7), (15, 8), (14, 7), (14, 8), (7, 14), (8, 14), (7, 15), (8, 15)):
        im.set(a, b, gold[4 if a + b < 13 else 3 if a + b < 18 else 2])
    im.outline(gold[0])
    for x, y, k in ((7, 2, 4), (8, 2, 3), (7, 3, 3), (8, 3, 2)):
        im.set(x, y, AMETHYST[k])
    im.save("item/keeper_halo")


# ------------------------------------------------------------------ the helm reader and the Wellspring core, built from the same parts as the wands

FACES = {"north": {}, "south": {"y": 180}, "east": {"y": 90}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}


def machines():
    B = "gyromancy:block/"
    # A ship's wheel on a dark casing. The front looks north.
    t = {"w": PART + "dark", "s": PART + "steel", "b": PART + "brass", "g": PART + "gem_sovereign", "c": "create:block/brass_casing", "particle": "create:block/brass_casing"}
    z = lambda x0, y0, z0, x1, y1, z1, tex, turn=0: box((x0, y0, z0), (x1, y1, z1), tex, turn, "z", [8, 8, 8])
    e = [box((0, 0, 5), (16, 16, 16), "c"), box((1.5, 1.5, 4), (14.5, 14.5, 5), "s"), z(6, 6, 1, 10, 10, 4, "b"), z(6.6, 6.6, .4, 9.4, 9.4, 1.4, "g", 45)]
    for turn in (0, 45):                                      # spokes with handles, then the rim
        e += [z(7.3, 0, 2, 8.7, 16, 3.2, "w", turn), z(0, 7.3, 2, 16, 8.7, 3.2, "w", turn)]
    for turn in (-22.5, 22.5):
        e += [z(7.2, 13, 1.7, 8.8, 14.2, 3.5, "b", turn), z(7.2, 1.8, 1.7, 8.8, 3, 3.5, "b", turn), z(1.8, 7.2, 1.7, 3, 8.8, 3.5, "b", turn), z(13, 7.2, 1.7, 14.2, 8.8, 3.5, "b", turn)]
    for turn in (0, 45):
        e += [z(5.6, 13, 1.6, 10.4, 14.3, 3.6, "b", turn), z(5.6, 1.7, 1.6, 10.4, 3, 3.6, "b", turn), z(1.7, 5.6, 1.6, 3, 10.4, 3.6, "b", turn), z(13, 5.6, 1.6, 14.3, 10.4, 3.6, "b", turn)]
    save_json(ASSETS + "/models/block/helm_reader.json", {"parent": "minecraft:block/block", "textures": t, "elements": fix(e)})
    # The Wellspring: a cage of brass around one floating crystal.
    for n, pal in AME.items():
        r = random.Random(n)
        Img(16).paint(lambda x, y: pal[max(1, min(5, int(5 - y * .26 + (.9 if x % 5 == 0 else -.5 if x % 5 == 4 else 0) + r.random() * .4)))]).save(f"item/part/gem_{n}")
        t = {"b": PART + "brass", "s": PART + "steel", "g": PART + f"gem_{n}", "particle": PART + "brass"}
        e = [box((0, 0, 0), (16, 2, 16), "b"), box((0, 14, 0), (16, 16, 16), "b"), *[box((x, 2, zz), (x + 2, 14, zz + 2), "b") for x in (0, 14) for zz in (0, 14)],
             box((3, 2, 3), (13, 3, 13), "s"), box((3, 13, 3), (13, 14, 13), "s"), *claws(3.4, 3, 4.6, "b", .8, 1), rod(1.9, 4.4, 11.6, "g", 45), rod(2.6, 5.8, 10.2, "g", 0), rod(1.1, 3.4, 12.6, "g", 22.5)]
        save_json(ASSETS + f"/models/block/wellspring_{n}.json", {"parent": "minecraft:block/block", "textures": t, "elements": fix(e)})


# ------------------------------------------------------------------ creatures

class Skin:
    """Paints boxes the way Minecraft unfolds them."""

    def __init__(self, w, h, seed, shine=1.0):
        self.shine = shine
        self.im, self.glow, self.r = Img(w, h), Img(w, h), random.Random(seed)

    def cube(self, u, v, w, h, d, paint):
        for face, x0, y0, fw, fh in (("up", u + d, v, w, d), ("down", u + d + w, v, w, d), ("east", u, v + d, d, h), ("north", u + d, v + d, w, h), ("west", u + d + w, v + d, d, h), ("south", u + 2 * d + w, v + d, w, h)):
            for y in range(fh):
                for x in range(fw):
                    c = paint(face, x, y, fw, fh)
                    if c is None:
                        continue
                    shine = isinstance(c, tuple) and c[0] == "glow"
                    self.im.set(x0 + x, y0 + y, c[1] if shine else c)
                    if shine:
                            # Glowing pixels are added to the lit ones, so they are kept darker.
                        self.glow.set(x0 + x, y0 + y, tuple(int(k * self.shine) for k in rgb(c[1])[:3]) + (255,))

    def save(self, name):
        self.im.save(f"entity/{name}")
        self.glow.save(f"entity/{name}_glow")


def patches(seed, w=40, h=40, size=3):
    """Calm spots instead of noise."""
    r = random.Random(seed)
    grid = [[r.random() for _ in range(w // size + 3)] for _ in range(h // size + 3)]
    return lambda x, y: grid[y // size % len(grid)][(x + (y // size % 2)) // size % len(grid[0])]


def grazer():
    s = Skin(128, 64, 5, .42)
    fur, belly = ["4d4260", "5f5276", "73648c", "8a7aa3", "a294b8"], ["b9aec4", "cfc6d6", "e2dce6"]
    calcite = ["b8b4b6", "d3d0d0", "e9e7e4", "f8f7f3"]
    spots = patches(3)

    def hide(top=1.2, low=None):
        def f(face, x, y, w, h):
            if face == "down":
                return belly[1]
            v = 2 + (spots(x, y) > .72) - (spots(x + 9, y + 5) > .78)
            if face == "up":
                v += 1
            else:
                k = y / h
                if low and k > low:
                    return belly[min(2, int((k - low) / (1 - low) * 3))]
                v += (k < .2) - (k > .75)
            return fur[max(0, min(4, v))]
        return f
    s.cube(0, 0, 12, 11, 12, hide(low=.78))                       # chest
    s.cube(48, 0, 10, 10, 10, hide(low=.78))                      # back

    def face(f, x, y, w, h):
        if f == "north" and y in (1, 2) and x in (0, 1, w - 2, w - 1):
            return "ffffff" if (y, x) in ((1, 1), (1, w - 2)) else "221832"
        if f == "north" and y >= 4:
            return belly[1 + (y > 5)]
        return hide()(f, x, y, w, h)
    s.cube(0, 24, 8, 7, 7, face)                                  # head
    s.cube(30, 24, 6, 4, 4, lambda f, x, y, w, h: "e79bb0" if f == "north" and y == 0 and x in (1, 2, 3, 4) else "a85d78" if f == "north" and y == 1 and x in (1, 4) else belly[2 - (y > 2)] if f != "up" else belly[2])
    s.cube(50, 24, 3, 2, 1, lambda f, x, y, w, h: "e0a3b8" if f == "north" and 0 < x < w - 1 else fur[2])
    s.cube(60, 24, 2, 5, 2, lambda f, x, y, w, h: calcite[3 if y < 2 or f == "up" else 2 if y < 4 else 1])
    s.cube(70, 24, 4, 6, 4, lambda f, x, y, w, h: calcite[2 if y == h - 2 else 1] if f not in ("up", "down") and y >= h - 2 else hide()(f, x, y, w, h))
    s.cube(88, 24, 3, 3, 5, hide())
    for u, w, h in ((0, 4, 10), (18, 3, 8), (32, 3, 5), (46, 2, 4)):   # crystals, four sizes
        def gem(f, x, y, fw, fh, h=h):
            if f in ("up", "down"):
                return ("glow", AMETHYST[4])
            k = y / max(1, fh - 1)
            v = 4.3 - k * 3.2 + (x == 0) * .7 - (x == fw - 1) * .8 - (f in ("east", "south")) * .6
            c = AMETHYST[max(1, min(5, round(v)))]
            return ("glow", c) if k < .55 else c
        s.cube(u, 42, w, h, w, gem)
    s.save("crystal_grazer")


def sentinel():
    s = Skin(128, 64, 7)
    stone, dark = ["3a3d47", "4d515d", "646976", "7d8390", "99a0ab"], ["23252e", "2f323d", "3e424f"]
    spots = patches(9, size=4)

    def block(trim=False, crack=False):
        def f(face, x, y, w, h):
            e = min(x, y, w - 1 - x, h - 1 - y)
            if trim and face not in ("up", "down") and y in (h - 2, h - 1):
                return BRASS[4 if y == h - 2 else 2]
            if x == 0 or y == 0:
                return stone[4 if face == "up" or y == 0 else 3]
            if e == 0:
                return stone[0]
            return stone[2 + (spots(x, y) > .7) - (spots(x + 5, y + 7) > .7)]
        return f

    def chest(face, x, y, w, h):
        if face == "north":
            d = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2)
            if d < 3.6:
                return dark[1]
            if d < 5:
                return BRASS[4 if x + y < (w + h) / 2 - 1 else 2]
        return block(True)(face, x, y, w, h)
    s.cube(0, 0, 14, 11, 8, chest)
    s.cube(46, 0, 8, 5, 6, lambda f, x, y, w, h: ("glow", "ffb84a") if f == "north" and x in (3, 4) and y in (1, 2, 3) else dark[1 + (y == 0)])

    def head(face, x, y, w, h):
        if face == "north":
            if y in (3, 4) and 1 <= x <= w - 2:
                return ("glow", "fff0b0" if x in (2, 5) and y == 3 else "ffb84a") if x in (1, 2, 5, 6) else dark[0]
            if y == 2:
                return BRASS[4]
        if face != "up" and face != "down" and y == h - 1:
            return BRASS[2]
        return block()(face, x, y, w, h)
    s.cube(76, 0, 8, 7, 7, head)
    s.cube(0, 22, 7, 6, 7, block(True))                            # shoulders
    s.cube(30, 22, 4, 6, 4, lambda f, x, y, w, h: ("glow", "ffb84a") if y % 3 == 1 and f != "up" else dark[1])   # the light that holds the arms

    def fist(face, x, y, w, h):
        if face not in ("up", "down") and y == 1:
            return BRASS[3]
        return block()(face, x, y, w, h)
    s.cube(48, 22, 6, 10, 6, fist)
    s.cube(74, 22, 5, 9, 6, block(True))                           # legs
    s.cube(98, 22, 2, 4, 2, lambda f, x, y, w, h: BRASS[4 if y == 0 else 3 if y < 3 else 2])
    s.save("glyph_sentinel")


def main():
    materials()
    workshop()
    machines()
    grazer()
    sentinel()


if __name__ == "__main__":
    main()
