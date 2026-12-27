"""Everything beyond wands and wheels: materials, current blocks, the workshop, ruins and creatures."""
import os, math, random
from make_models import PART, box, claws, cog, fix, rod, round_rod, tr
from make_textures import GEMS, METALS, WOODS
from pixel import ASSETS, DATA, Img, mix, save_json

CURRENTS = {"wind": ["4f6b3c", "6f9150", "95b86d", "b9d995", "ddf5c4", "f8ffee"], "tide": ["17467a", "2068a8", "2f8fd8", "4fb4ff", "95d5ff", "e2f5ff"],
            "deep": ["4a2f86", "6a49ae", "8f6bdc", "b98cff", "d6baff", "f5ebff"], "sky": ["4a7f98", "66a5bf", "8fcbe0", "bfe9ff", "e0f6ff", "ffffff"],
            "ember": ["6e1f10", "a5341a", "d95626", "ff7a3c", "ffb27a", "ffe9c8"], "void": ["5a1450", "8c2380", "c53cb2", "ff6be1", "ffa9ee", "ffe6fb"]}
DUST = ["3a2566", "5a3f94", "8a67cf", "a988ea", "cbaefb", "f3dcff"]
DARK = "1b1226"


def art(rows, pal, extra=None, outline=DARK):
    """Rows of digits, dark to light, painted with a palette of six colours."""
    p = {str(i): c for i, c in enumerate(pal)}
    p.update(extra or {})
    im = Img(16).stamp(rows, p)
    return im.outline(outline) if outline else im


SHARD = ["                ", "                ", "          45    ", "         4553   ", "        45543   ", "       455432   ", "      455432    ", "     455432     ", "    4554321     ",
         "   4454321      ", "   344321       ", "   23321        ", "    221         ", "                ", "                ", "                "]
CRYSTAL = ["                ", "       5        ", "      455       ", "      4552      ", "     44553      ", "     34552  4   ", "     345532 45  ", "  4  344532 452 ", " 445 334532 342 ", " 345 334432 342 ", " 334 233432332  ",
           " 2333233322322  ", "  223322222221  ", "   12221211111  ", "    111111 1    ", "                "]
SOVEREIGN = ["       5        ", "      455       ", "      4552      ", "     44553      ", "    444553      ", "   3444553 5    ", " 5 3444553 45   ", " 453444553 452  ", " 453344553 342  ", " 343344553 342  ", " 334334443 332  ",
             " 233233443332   ", "  22233333322   ", "  aaabbbbaaac   ", "   abbcbbcbc    ", "    aaccccc     "]
SHEET = ["                ", "                ", "          55    ", "        5544    ", "      554433    ", "    55443344    ", "  5544334433    ", " 544433443322   ", " 43344g43322331 ", " 3443g344332221 ", "  334g43332221  ", "   4334g32211   ", "    33322211    ",
         "     22211      ", "      111       ", "                "]
ALLOY = ["                ", "                ", "      5555      ", "    55444433    ", "   544443g333   ", "  5444g4g33332  ", "  444g44333322  ", "  44g4443333222 ", "  3444433g33222 ", "  33443g3g32221 ", "  2333g33332221 ", "   22333322211  ", "    222222111   ",
         "      11111     ", "                ", "                "]
PILE = ["                ", "                ", "                ", "      5     4   ", "   4       5    ", "        4       ", "     5 443      ", "       4544     ", "      454443    ", "    4544543332  ", "   445434443332 ", "  4454434433322 ", " 344433443332221", " 233333332222211",
        "  1222222211111 ", "                "]
CARD = ["                ", "   3344444433   ", "  344555554432  ", "  34a....a4432  ", "  3a......a432  ", "  4..g..g..332  ", "  4...gg...332  ", "  4...gg...322  ", "  4..g..g..322  ", "  3a......a322  ", "  33a....a2221  ", "  333333222221  ", "   3322222111   ",
        "    22111111    ", "                ", "                "]
COLLAR = ["                ", "     445544     ", "   4455555443   ", "  445      433  ", "  44        33  ", " 445        332 ", " 44          32 ", " 44          32 ", " 34          22 ", " 334        222 ", "  33        22  ", "  332      221  ", "   3322gg2211   ", "     22gg11     ",
          "      1gg1      ", "                "]


def items():
    for n, pal in CURRENTS.items():
        art(SHARD, pal).save(f"item/{n}_amethyst")
    art(PILE, DUST).save("item/amethyst_dust")
    art(CRYSTAL, GEMS["resonant"]).save("item/resonant_crystal")
    r = GEMS["radiant"]
    art([s.replace("5", "6") if i < 9 else s for i, s in enumerate(CRYSTAL)], r, {"6": "fff6ff"}).save("item/radiant_crystal")
    B = METALS["brass"]
    art(SOVEREIGN, GEMS["sovereign"], {"a": B[2], "b": B[4], "c": B[1]}).save("item/sovereign_crystal")
    art(ALLOY, METALS["andesite"], {"g": "c79bff"}).save("item/resonant_andesite")
    art(SHEET, METALS["copper"], {"g": "d9b8ff"}).save("item/resonant_copper")
    art(SHEET, B, {"g": "e2c6ff"}).save("item/resonant_brass")
    art(SHEET, METALS["steel"], {"g": "a5ebfb"}).save("item/resonant_sturdy_sheet")
    # The mechanism: a cog around a radiant crystal.
    for name, done in (("resonant_mechanism", True), ("incomplete_resonant_mechanism", False)):
        im, c = Img(16), 7.5

        def paint(x, y):
            d, a = math.hypot(x - c, y - c), math.degrees(math.atan2(y - c, x - c))
            tooth = (a + 360 + 11) % 45 < 22
            if d < 2.3:
                return r[max(0, min(5, 5 - (x + y - 12) // 2))] if done else METALS["steel"][1]
            if d < 3.2:
                return B[1]
            if d < 5.4 or tooth and d < 7:
                v = 3 + (x + y < 13) - (x + y > 17) + (d > 5)
                return B[max(0, min(5, v))] if done or (x * 7 + y * 3) % 5 else METALS["copper"][2]
        im.paint(paint).outline(DARK).save(f"item/{name}")
    h = GEMS["heartglass"]
    art(["                ", "   444    445   ", "  45554  45553  ", " 4555554455543  ", " 45665545555432 ", " 45655555554432 ", " 45555555554332 ", " 34555555543322 ", "  345555543322  ", "   3455543322   ", "    34543322    ", "     344322     ", "      3322      ",
         "       32       ", "                ", "                "], h, {"6": "ffffff"}).save("item/heartglass")
    art(["                ", "      4554      ", "    45....54    ", "   4.lmmmm..3   ", "  4.lmmmmmm..3  ", "  5.mmmmmmm..3  ", "  5.mmmmmmn..3  ", "  4.mmmmmnn..2  ", "  4..mmmnn...2  ", "   3...nn...2   ", "    33....22    ", "      3332      ", "       b2       ", "       bk       ",
         "       bb       ", "                "], B, {".": "6a49ae", "l": "f3dcff", "m": "a988ea", "n": "7a5bd0", "b": WOODS["spruce"][3], "k": WOODS["spruce"][1]}).save("item/current_lens")
    art(["                ", "      kk        ", "     3443       ", "     3443       ", "      34        ", "      34        ", "    455544      ", "   45555443     ", "   44444433     ", "   33333322     ", "   abbbbbba     ", "   bg.gg.gb     ", "   b.gggg.b     ", "   abbbbbba     ",
         "                ", "                "], B, {"k": WOODS["spruce"][3], "a": DUST[1], "b": DUST[2], "g": "f3dcff", ".": DUST[0]}).save("item/rune_stamp")
    for name, metal, gem in (("etched", "copper", "resonant"), ("inlaid", "brass", "radiant"), ("geared", "brass", "amethyst"), ("sturdy_cast", "steel", "sovereign"), ("heartglass", "heartglass", "heartglass")):
        g = GEMS[gem]
        art(CARD, METALS[metal], {"a": METALS[metal][1], ".": g[0], "g": g[5]}).save(f"item/{name}_plate")
    for name, metal, gem in (("brass", "brass", "amethyst"), ("precision", "copper", "radiant"), ("sturdy", "steel", "sovereign")):
        art(COLLAR, METALS[metal], {"g": GEMS[gem][4]}).save(f"item/{name}_collar")
    art([s.replace("3", "3") for s in CRYSTAL], ["3c4a8a", "566ab8", "7f97e0", "a9c0ff", "d5e2ff", "ffffff"]).save("item/spirit_crystal")
    im = Img(16)
    im.paint(lambda x, y: (lambda d, a: B[max(0, min(5, 4 + (x + y < 13) - (x + y > 18)))] if 5.2 < d < 6.6 or (a + 360 + 12) % 45 < 24 and 6 < d < 7.9 else None)(math.hypot(x - 7.5, y - 7.5), math.degrees(math.atan2(y - 7.5, x - 7.5))))
    for k, c in enumerate(("ff7a3c", "6fd0ee", "ddf5c4", "c79bff")):
        a = k * math.pi / 2
        im.rect(round(7.5 + math.cos(a) * 5.9 - .5), round(7.5 + math.sin(a) * 5.9 - .5), round(7.5 + math.cos(a) * 5.9 + .5), round(7.5 + math.sin(a) * 5.9 + .5), c)
    im.outline(DARK).save("item/keeper_halo")
    art(["                ", "     iiiiii     ", "    i555444i    ", "   i55444433i   ", "   i54443332i   ", "   iiiiiiiiii   ", "   iaaabbbccj   ", "   iaabbbcccj   ", "    iabbbccj    ", "    iabbbccj    ", "    ijabbcjj    ", "     iiijjj     ", "      jjjj      ", "                ",
         "                ", "                "], DUST, {"i": "d8dbe0", "j": "8c9199", "a": "c9cdd4", "b": "a6abb4", "c": "7d838e"}).save("item/liquid_amethyst_bucket")
    flat = [f"{n}_amethyst" for n in CURRENTS] + ["amethyst_dust", "resonant_crystal", "radiant_crystal", "sovereign_crystal", "resonant_andesite", "resonant_copper", "resonant_brass", "resonant_sturdy_sheet",
            "resonant_mechanism", "incomplete_resonant_mechanism", "heartglass", "rune_stamp", "etched_plate", "inlaid_plate", "geared_plate", "sturdy_cast_plate", "heartglass_plate", "brass_collar", "precision_collar", "sturdy_collar",
            "spirit_crystal", "liquid_amethyst_bucket"]
    for n in flat:
        save_json(ASSETS + f"/models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"gyromancy:item/{n}"}})
    save_json(ASSETS + "/models/item/keeper_halo.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "gyromancy:item/keeper_halo"}, "display": {"head": tr([0, 0, 0], [0, 0, 0], 0)}})
    # The lens on the head is a monocle in front of one eye.
    save_json(ASSETS + "/models/item/current_lens.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "gyromancy:item/current_lens"}, "display": {"head": tr([0, 180, 0], [3.6, -4.6, -11.4], .55),
              "thirdperson_righthand": tr([0, 0, 0], [0, 3, 1], .55), "firstperson_righthand": tr([0, -90, 25], [1.13, 3.2, 1.13], .68), "ground": tr([0, 0, 0], [0, 2, 0], .5)}})
    for n in ("crystal_grazer", "hollow", "glyph_sentinel"):
        save_json(ASSETS + f"/models/item/{n}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    for n in ("precision", "sturdy"):
        save_json(ASSETS + f"/models/item/{n}_carousel.json", {"parent": "gyromancy:item/wand"})


# ------------------------------------------------------------------ blocks

def block_textures():
    r = random.Random(23)
    A, B, C, S = (METALS[m] for m in ("andesite", "brass", "copper", "steel"))
    edge = lambda x, y: min(x, y, 15 - x, 15 - y)
    # Blooms: the cup, the petals with a vein of amethyst, and the heart, which is painted in the colour of its current.
    for name, M in (("andesite", A), ("copper", C)):
        def cup(x, y):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 5:
                return GEMS["amethyst"][max(0, min(5, int(d / 2.2) + (r.random() < .2)))]
            return M[max(0, min(5, (4 if x + y < 14 else 2) + (r.random() < .2) - (edge(x, y) == 0)))]
        Img(16).paint(cup).save(f"block/{name}_bloom_cup")
        def petal(x, y):
            # The lower half is for the base of a petal, the upper one, a little lighter, for its tip.
            side, tip = abs(x - 7.5), y >= 8
            if side < 1:
                return GEMS["amethyst"][(2 if x == 7 else 3) + tip]
            if side < 2:
                return M[2 + tip]
            return M[max(0, min(5, 3 + tip - (x > 8) + (r.random() < .15) - (y % 8 == 0 and not tip)))]
        Img(16).paint(petal).save(f"block/{name}_bloom_petal")
    grey = ["8a8a92", "a4a4ae", "c0c0ca", "d8d8e0", "ececf2", "ffffff"]
    Img(16).paint(lambda x, y: grey[max(0, min(5, 4 - (x % 4 == 3) * 2 - (y % 5 == 4) + (x + y) % 7 // 5 + (r.random() < .2)))]).save("block/bloom_heart")
    for name, M in (("andesite", A), ("copper", C)):
        Img(16).paint(lambda x, y: M[max(0, min(5, (4 if y == 0 or x == 0 else 1 if y == 15 or x == 15 else 3) + (r.random() < .15) - (r.random() < .15) - (y in (5, 10)) * 1))]
                      if edge(x, y) < 3 or 5 < y < 10 else WOODS["spruce"][max(0, min(4, 2 + (r.random() < .3) - (y % 4 == 3)))]).save(f"block/{name}_coupling_side")
    for n, pal in CURRENTS.items():                            # wellspring cores, each in its own colour
        def core(x, y):
            e, d = edge(x, y), math.hypot(x - 7.5, y - 7.5)
            if e == 0:
                return B[1]
            if e < 3:
                return B[4 if x + y < 15 else 2] if (x + y) % 5 else B[5]
            v = 5 - d * .62 + ((x - 7.5) * (y - 7.5) > 0) * .7
            return pal[max(0, min(5, int(v)))]
        Img(16).paint(core).save(f"block/wellspring_{n}")
    for n, M in (("andesite", A), ("copper", C), ("brass", B), ("sturdy", S)):   # vanes: a woven frame with light between the bands
        def vane(x, y):
            e = edge(x, y)
            if e < 2:
                return M[(4 if e == 0 and x + y < 16 else 2) + (r.random() < .15)]
            u, v = (x + y) % 6, (x - y) % 6
            if u < 2 or v < 2:
                return M[max(0, min(5, 3 + (u == 0) - (v == 1)))]
            return None
        Img(16).paint(vane).save(f"block/{n}_vane")
    stone = ["2a2a33", "363641", "44444f", "53535f", "666673", "7d7d8a"]

    def carved(x, y):
        e = edge(x, y)
        return stone[max(0, min(5, (1 if e == 0 else 4 if e == 2 else 0 if e == 3 else 2) + (r.random() < .2) - (r.random() < .2)))]
    Img(16).paint(carved).save("block/standing_stone")
    Img(16).paint(lambda x, y: stone[max(0, min(5, 2 + (y % 5 == 0) - (y % 5 == 4) + (r.random() < .2) - (r.random() < .2)))]).save("block/standing_stone_top")

    def ward(x, y):
        if 6 <= x <= 9 and 3 <= y <= 12 and (x in (6, 9)) != (y in (3, 7, 12)):
            return ["2f55c8", "5a86f0", "a9c4ff"][(x + y) % 3]
        return A[max(0, min(5, (4 if x == 0 or y == 0 else 1 if x == 15 or y == 15 else 2 + (y % 4 == 0)) + (r.random() < .15) - (r.random() < .15)))]
    Img(16).paint(ward).save("block/ward_stone")
    burnt = ["1f1410", "33201a", "4a2c20", "6b3a24"]
    im = Img(16).paint(lambda x, y: burnt[min(3, int(r.random() * 3.3))])
    for x0, y0, x1, y1 in ((0, 4, 5, 6), (5, 6, 7, 11), (7, 11, 12, 12), (12, 12, 15, 9), (7, 9, 11, 5), (11, 5, 15, 3), (3, 15, 5, 11)):
        im.line(x0, y0, x1, y1, "ff8a3c")
    for x, y in ((5, 6), (7, 10), (11, 5), (12, 12)):
        im.set(x, y, "ffe08a")
    im.save("block/scorched_ground")
    pale = ["b9b2c4", "cbc5d4", "dcd8e4", "ebe8f1"]
    Img(16).paint(lambda x, y: "f3a9ee" if (x * 5 + y * 11) % 37 == 0 else pale[min(3, int(r.random() * 2.6 + ((x + y * 2) % 7 == 0)))]).save("block/pale_ground")

    def helm(x, y):
        d, e = math.hypot(x - 7.5, y - 7.5), edge(x, y)
        if d < 2.4:
            return GEMS["sovereign"][max(0, min(5, 4 - int(d) + (x + y < 14)))]
        if 4.4 < d < 5.8:
            return B[4 if x + y < 15 else 2]
        if abs(x - 7.5) < 1 and d < 7 or abs(y - 7.5) < 1 and d < 7:
            return B[3]
        return S[max(0, min(5, (1 if e == 0 else 3 if e == 1 else 2) + (r.random() < .15)))]
    Img(16).paint(helm).save("block/helm_front")
    Img(16).paint(lambda x, y: S[max(0, min(5, (1 if edge(x, y) == 0 else 4 if edge(x, y) == 1 and (x == 1 or y == 1) else 2) + (r.random() < .15)))] if edge(x, y) < 3 or (x + y) % 8 else B[3]).save("block/helm_side")
    Img(16).paint(lambda x, y: (S[1 + (edge(x, y) > 0)] if edge(x, y) < 2 else GEMS["heartglass"][max(0, min(5, 5 - int(math.hypot(x - 7.5, y - 7.5) / 1.3)))] if math.hypot(x - 7.5, y - 7.5) < 5 else B[3 + (x + y < 15)])).save("block/keeper_seat")
    # Liquid amethyst: slow waves of violet, sixteen frames.
    for name, w, frames in (("still", 16, 16), ("flow", 32, 16)):
        im = Img(w, w * frames)
        for f in range(frames):
            t = f / frames * math.tau
            for y in range(w):
                for x in range(w):
                    u, v = x / w * math.tau, y / w * math.tau
                    k = math.sin(u + math.sin(v * (1 if name == "still" else 2) + t) * 1.2) + math.sin(v * 2 - u + (t if name == "still" else 2 * t)) * .8
                    c = 2.4 + k * .9 + (1.4 if k > 1.55 else 0)
                    im.set(x, f * w + y, mix(DUST[max(0, min(5, int(c)))], DUST[max(0, min(5, int(c) + 1))], c % 1)[:3] + (225,))
        im.save(f"block/liquid_amethyst_{name}")
        with open(ASSETS + f"/textures/block/liquid_amethyst_{name}.png.mcmeta", "w") as f:
            f.write('{"animation": {"frametime": 3, "interpolate": true}}')


FACES = {"north": {}, "south": {"y": 180}, "east": {"y": 90}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}


def block_models():
    B = "gyromancy:block/"

    def model(name, tex, elements=None, parent="minecraft:block/block", **more):
        m = {"parent": parent, "textures": {"particle": next(iter(tex.values())), **tex}, **more}
        if elements:
            m["elements"] = fix(elements)
        save_json(ASSETS + f"/models/block/{name}.json", m)
        save_json(ASSETS + f"/models/item/{name}.json", {"parent": B + name})

    def state(name, variants=None):
        save_json(ASSETS + f"/blockstates/{name}.json", {"variants": variants or {"": {"model": B + name}}})
    casing = {"andesite": "create:block/andesite_casing", "copper": "create:block/copper_casing", "brass": "create:block/brass_casing"}
    for m in ("andesite", "copper"):
        # The casing and the cup never move. The flower itself is drawn in the world, and only the item carries one, half open.
        t = {"c": casing[m], "s": B + f"{m}_coupling_side", "l": B + f"{m}_bloom_cup", "p": B + f"{m}_bloom_petal", "g": B + "bloom_heart", "a": PART + "gem_amethyst"}
        cup = box((2, 2, 7), (14, 14, 8.6), "l")
        cup["faces"]["south"]["uv"] = [0, 0, 16, 16]
        body = [box((0, 0, 0), (16, 16, 6), "c"), box((1, 1, 6), (15, 15, 7), "s"), cup]
        model(f"{m}_coupling", t, body)

        def leaf(w, z0, z1, y0=7.5, y1=8.5, tex="p", v=0, **k):
            e = box((8 - w / 2, y0, 8 + z0), (8 + w / 2, y1, 8 + z1), tex, **k)
            for f in ("up", "down"):
                e["faces"][f]["uv"] = [8 - w / 2, v + z0, 8 + w / 2, v + max(z1, z0 + 1)]
            return e
        # Petals lie along +Z and turn around the middle of the block.
        save_json(ASSETS + f"/models/block/bloom_petal_{m}.json", {"textures": {"particle": t["p"], "p": t["p"]}, "elements": [leaf(4, 0, 1), leaf(6, 1, 5)]})
        save_json(ASSETS + f"/models/block/bloom_tip_{m}.json", {"textures": {"particle": t["p"], "p": t["p"]}, "elements": [leaf(6, 0, 1.6, 7.52, 8.48, v=8), leaf(4, 1.6, 3.2, 7.52, 8.48, v=8), leaf(2, 3.2, 4.4, 7.52, 8.48, v=8)]})
        icon = []
        for turn, axis, dx, dy in ((-45, "x", 0, 4), (45, "x", 0, -4), (45, "y", 4, 0), (-45, "y", -4, 0)):
            for w, z0, z1 in ((5, 0, 5), (6, 1, 4), (3, 5, 7)):
                h = (w / 2, .5) if axis == "x" else (.5, w / 2)
                icon.append(box((8 + dx - h[0], 8 + dy - h[1], 8 + z0), (8 + dx + h[0], 8 + dy + h[1], 8 + z1), "p", turn, axis, [8 + dx, 8 + dy, 8]))
        icon += [box((6.6, 6.6, 8), (9.4, 9.4, 13), "a"), box((6.8, 6.8, 8.2), (9.2, 9.2, 13.6), "a", 45, "z", [8, 8, 8])]
        save_json(ASSETS + f"/models/item/{m}_coupling.json", {"parent": "minecraft:block/block", "textures": {"particle": t["c"], **t}, "elements": fix(body + icon),
                                                              "display": {"gui": tr([24, 38, 0], [-1, 0, 0], .58)}})
        state(f"{m}_coupling", {f"facing={f},sending={s}": {"model": B + f"{m}_coupling", **r} for f, r in FACES.items() for s in ("true", "false")})
    h = {"particle": B + "bloom_heart", "g": B + "bloom_heart"}
    save_json(ASSETS + "/models/block/bloom_heart.json", {"textures": h, "elements": fix([box((6.4, 6.4, 6), (9.6, 9.6, 10), "g"), box((6.4, 6.4, 6.02), (9.6, 9.6, 9.98), "g", 45, "z", [8, 8, 8]), box((7.2, 7.2, 4.6), (8.8, 8.8, 11.4), "g")])})
    save_json(ASSETS + "/models/block/bloom_shard.json", {"textures": h, "elements": fix([box((7.1, 7.3, 8), (8.9, 8.7, 12), "g"), box((7.5, 7.6, 12), (8.5, 8.4, 13.6), "g")])})
    # Pylons: a foot, a column and four claws that hold nothing but light.
    for m, metal, gem in (("andesite", "andesite", "amethyst"), ("brass", "brass", "radiant"), ("sturdy", "steel", "sovereign"), ("portal", "brass", "heartglass")):
        t = {"a": PART + metal, "w": PART + ("spruce" if m == "andesite" else "dark"), "g": PART + f"gem_{gem}"}
        e = [box((2, 0, 2), (14, 2, 14), "a"), box((3, 2, 3), (13, 4, 13), "w"), rod(2.4, 4, 13, "a"), rod(2.4, 4.02, 12.98, "a", 45), rod(1.6, 5, 14.5, "g", 22.5), rod(3.4, 11, 13, "a"), *claws(3.2, 13, 16, "a", .8, 1.2)]
        if m == "portal":
            e += [box((1, 0, 1), (3, 7, 3), "o"), box((13, 0, 1), (15, 7, 3), "o"), box((1, 0, 13), (3, 7, 15), "o"), box((13, 0, 13), (15, 7, 15), "o")]
            t["o"] = "minecraft:block/crying_obsidian"
        if m == "sturdy":
            e += [rod(3.6, 5, 6.4, "a", 45), rod(3.6, 8, 9.4, "a", 45)]
        model(f"{m}_pylon", t, e)
        state(f"{m}_pylon", {"": {"model": B + f"{m}_pylon"}})
    for n in CURRENTS:
        save_json(ASSETS + f"/models/block/wellspring_{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + f"wellspring_{n}"}})
    state("wellspring_core", {f"kind={n}": {"model": B + f"wellspring_{n}"} for n in CURRENTS})
    save_json(ASSETS + "/models/item/wellspring_core.json", {"parent": B + "wellspring_deep"})
    for n in ("andesite", "copper", "brass", "sturdy"):
        model(f"{n}_vane", {"all": B + f"{n}_vane"}, parent="minecraft:block/cube_all", render_type="minecraft:cutout")
        state(f"{n}_vane")
    t = {"a": PART + "andesite", "c": casing["andesite"], "g": PART + "gem_amethyst", "k": "minecraft:block/calcite"}
    model("seeder", t, [box((1, 1, 6), (15, 15, 16), "c"), box((3, 3, 4), (13, 13, 6), "a"), box((5, 5, 1), (11, 11, 4), "k"), box((6.5, 6.5, -1), (9.5, 9.5, 2), "g", 45, "z", [8, 8, 0]), box((2, 2, 14), (14, 14, 16.4), "a")])
    state("seeder", {f"facing={f}": {"model": B + "seeder", **r} for f, r in FACES.items()})
    model("ward_stone", {"s": B + "ward_stone", "a": PART + "andesite", "g": "minecraft:block/lapis_block"}, [box((3, 0, 3), (13, 2, 13), "a"), box((4, 2, 4), (12, 12, 12), "s", u=4, v=3), box((5, 12, 5), (11, 14, 11), "a"), box((6, 13, 6), (10, 16, 10), "g", 45)])
    state("ward_stone")
    save_json(ASSETS + "/models/block/helm_reader.json", {"parent": "minecraft:block/cube", "textures": {"particle": B + "helm_side", "north": B + "helm_front", **{f: B + "helm_side" for f in ("south", "east", "west", "up", "down")}}})
    save_json(ASSETS + "/models/item/helm_reader.json", {"parent": B + "helm_reader"})
    state("helm_reader", {f"facing={f},sunwise={s}": {"model": B + "helm_reader", **r} for f, r in FACES.items() for s in ("true", "false")})
    t = {"a": PART + "brass", "g": "minecraft:block/tinted_glass", "p": PART + "gem_radiant", "d": PART + "dark"}
    model("spirit_lantern", t, [box((3, 0, 3), (13, 1.6, 13), "a"), box((4, 1.6, 4), (12, 10, 12), "g"), *[box((x, 1.6, z), (x + 1.4, 10, z + 1.4), "a") for x in (3.4, 11.2) for z in (3.4, 11.2)], box((3, 10, 3), (13, 11.6, 13), "a"),
                                box((5, 11.6, 5), (11, 13, 11), "d"), box((6.6, 13, 6.6), (9.4, 14.4, 9.4), "a"), rod(1.5, 3, 8, "p", 45)], render_type="minecraft:translucent")
    state("spirit_lantern")
    t = {"a": PART + "steel", "b": PART + "brass", "g": PART + "gem_sovereign", "m": "minecraft:block/amethyst_block"}
    t = {"a": PART + "brass", "h": PART + "heartglass", "g": PART + "gem_heartglass", "s": PART + "steel"}
    # Three nexuses, each a little grander than the one before.
    n1 = {"a": PART + "andesite", "g": PART + "gem_resonant", "s": casing["andesite"]}
    model("andesite_nexus", n1, [box((2, 0, 2), (14, 3, 14), "s"), box((4, 3, 4), (12, 4.6, 12), "a"), rod(2, 4.6, 12, "g", 22.5), rod(3.4, 9, 10.6, "a"), *claws(3.6, 10.6, 14, "a", .8, 1.2)])
    state("andesite_nexus")
    n2 = {"a": PART + "brass", "g": PART + "gem_radiant", "s": casing["brass"], "d": PART + "dark"}
    model("brass_nexus", n2, [box((1, 0, 1), (15, 3, 15), "s"), box((3, 3, 3), (13, 4.6, 13), "a"), rod(2.6, 4.6, 12.6, "g", 22.5), box((3.4, 10, 3.4), (12.6, 12, 12.6), "a"), *claws(4.2, 12, 15.6, "a", 1, 1.4), *[box((x, 3, z), (x + 1.6, 11, z + 1.6), "d") for x in (2.6, 11.8) for z in (2.6, 11.8)]])
    state("brass_nexus")
    model("nexus_core", t, [box((1, 0, 1), (15, 3, 15), "s"), box((2, 3, 2), (14, 5, 14), "a"), *round_rod(3.4, 5, 11, "h"), rod(2, 5, 13, "g", 22.5), box((3, 11, 3), (13, 13, 13), "a"), *claws(4.4, 13, 17, "a", 1, 1.6), *[box((x, 3, z), (x + 2, 12, z + 2), "h") for x in (2, 12) for z in (2, 12)]])
    state("nexus_core")
    for n in ("scorched_ground", "pale_ground"):
        model(n, {"all": B + n}, parent="minecraft:block/cube_all")
        state(n)
    model("standing_stone", {"side": B + "standing_stone", "end": B + "standing_stone_top"}, parent="minecraft:block/cube_column")
    state("standing_stone")
    t = {"a": PART + "steel", "b": "minecraft:block/chiseled_deepslate", "g": PART + "gem_sovereign"}
    model("sky_beacon", t, [box((3, 0, 3), (13, 3, 13), "b"), rod(2.6, 3, 11, "a"), rod(2.6, 3.02, 10.98, "a", 45), rod(3.6, 9, 11, "a"), *claws(3, 11, 15, "a", .8, 1.2)[:6], rod(1.4, 3, 12, "g", 22.5)])
    state("sky_beacon")
    model("keeper_seat", {"top": B + "keeper_seat", "side": B + "helm_side", "bottom": B + "helm_side"}, parent="minecraft:block/cube_bottom_top")
    state("keeper_seat")
    save_json(ASSETS + "/models/block/liquid_amethyst.json", {"textures": {"particle": B + "liquid_amethyst_still"}})
    state("liquid_amethyst")
    # The ancient hub looks like a brass one that has been under water for a very long time.
    m = {"a": PART + "copper", "w": PART + "dark", "particle": PART + "copper", "r": PART + "gem_sovereign"}
    e = fix([box((4, 4, 4.6), (12, 12, 11.4), "w", 0, "z"), box((5, 5, 3.6), (11, 11, 12.4), "a", 45, "z", [8, 8, 8]), box((7, -1, 7), (9, 17, 9), "a"), box((-1, 7, 7), (17, 9, 9), "a"), box((6, 6, 3), (10, 10, 13), "r", 45, "z", [8, 8, 8])])
    save_json(ASSETS + "/models/block/ancient_hub.json", {"parent": "minecraft:block/block", "textures": m, "elements": e})
    save_json(ASSETS + "/models/item/ancient_hub.json", {"parent": B + "ancient_hub"})
    save_json(ASSETS + "/blockstates/ancient_hub.json", {"variants": {"": {"model": B + "ancient_hub"}}})
    # The charge pack is a small tank with two straps.
    t = {"a": PART + "copper", "g": B + "liquid_amethyst_still", "d": PART + "dark", "r": PART + "gem_resonant", "particle": PART + "copper"}
    save_json(ASSETS + "/models/item/charge_pack.json", {"parent": "minecraft:block/block", "textures": t, "elements": fix([box((3, 1, 5), (13, 3, 12), "a"), box((3.6, 3, 5.6), (12.4, 13, 11.4), "g"), box((3, 13, 5), (13, 15, 12), "a"),
              *[box((x, 3, z), (x + 1, 13, z + 1), "a") for x in (3, 12) for z in (5, 11)], box((6.5, 6, 11), (9.5, 10, 12.6), "r"), box((4, 2, 3), (5.4, 14, 5), "d"), box((10.6, 2, 3), (12, 14, 5), "d"), box((7, 15, 7.5), (9, 16.6, 9.5), "a")]),
              "display": {"gui": tr([20, 155, 0], [0, 0, 0], .85), "fixed": tr([0, 0, 0], [0, 0, 0], 1), "ground": tr([0, 0, 0], [0, 2, 0], .5), "thirdperson_righthand": tr([75, 45, 0], [0, 2.5, 0], .4), "firstperson_righthand": tr([0, 45, 0], [0, 0, 0], .45)}})


# ------------------------------------------------------------------ creatures

def creatures():
    def skin(name, w, h, base, glow, seed, parts):
        r = random.Random(seed)
        body, light = Img(w, h), Img(w, h)
        body.paint(lambda x, y: base[max(0, min(len(base) - 1, int(len(base) / 2 + (r.random() - .5) * 2.2 - ((x + y) % 7 == 0))))])
        for (x0, y0, x1, y1), pal, shines in parts:
            for y in range(y0, y1):
                for x in range(x0, x1):
                    c = pal[max(0, min(len(pal) - 1, int(len(pal) - 1 - (y - y0) / max(1, y1 - y0) * (len(pal) - 2) + (r.random() - .5) + (x % 3 == 0))))]
                    body.set(x, y, c)
                    if shines:
                        light.set(x, y, c)
        for x, y, c in glow:
            body.set(x, y, c)
            light.set(x, y, c)
        body.save(f"entity/{name}")
        light.save(f"entity/{name}_glow")
    hide = ["4a3f55", "57495f", "66566d", "77667d", "8a7890"]
    G = GEMS["amethyst"]
    skin("crystal_grazer", 96, 64, hide, [(58, 41, "f3dcff"), (59, 41, "cbaefb"), (68, 41, "f3dcff"), (67, 41, "cbaefb")], 5, [((48, 0, 82, 16), G, True), ((70, 46, 80, 54), ["d8d0c0", "e8e2d4", "f6f2ea"], False), ((0, 30, 46, 47), ["5d5068", "6e5f7a", "8a67cf", "a988ea"], False)])
    shell = ["15101d", "1e1628", "291e36", "35274a"]
    eyes = [(x, y, c) for x, y, c in ((9, 12, "ffb27a"), (10, 12, "ff7a3c"), (13, 12, "ff7a3c"), (14, 12, "ffb27a"), (9, 13, "ff7a3c"), (14, 13, "ff7a3c"))]
    skin("hollow", 64, 64, shell, eyes, 6, [((48, 16, 60, 22), CURRENTS["ember"], True), ((32, 0, 40, 6), CURRENTS["void"], True), ((40, 34, 52, 46), ["0d0913", "1a1226", "2e2040", "4a3466"], False)])
    stone = ["3f4148", "4d5058", "5c6069", "6d717b", "80858f"]
    skin("glyph_sentinel", 80, 64, stone, [(x, 10, "ffd27a") for x in (52, 53, 56, 57)], 7, [((44, 14, 62, 17), METALS["brass"], False), ((28, 20, 54, 32), METALS["brass"], False), ((0, 20, 28, 32), ["2f3138", "3f4148", "4d5058"], False)])


# ------------------------------------------------------------------ recipes and other data

def data():
    G = "gyromancy:"
    I = lambda v: {"tag": v[1:]} if v.startswith("#") else {"item": v}

    def shaped(name, pattern, count=1, **key):
        save_json(DATA + f"/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": {k: I(v) for k, v in key.items()}, "result": {"id": G + name, "count": count}})

    def shapeless(name, items, count=1, kind="minecraft:crafting_shapeless", file=None):
        save_json(DATA + f"/recipe/{file or name}.json", {"type": kind, "category": "misc", "ingredients": [I(i) for i in items], "result": {"id": G + name, "count": count}})

    def create(name, kind, ingredients, results, **more):
        save_json(DATA + f"/recipe/{kind}/{name}.json", {"type": "create:" + kind, "ingredients": ingredients, "results": results, **more})
    fluid = lambda f, n: {"type": "neoforge:single", "amount": n, "fluid": f}
    shard, block, dust = "minecraft:amethyst_shard", "minecraft:amethyst_block", G + "amethyst_dust"
    alloy, acase, bcase, shaft, tube = "create:andesite_alloy", "create:andesite_casing", "create:brass_casing", "create:shaft", "create:electron_tube"
    ra, rc, rb, rm, rs = (G + n for n in ("resonant_andesite", "resonant_copper", "resonant_brass", "resonant_mechanism", "resonant_sturdy_sheet"))
    c1, c2, c3, heart = (G + n for n in ("resonant_crystal", "radiant_crystal", "sovereign_crystal", "heartglass"))
    liquid = G + "liquid_amethyst"
    # Materials
    create("amethyst_dust", "milling", [I(shard)], [{"id": dust}], processing_time=100)
    create("amethyst_dust", "crushing", [I(shard)], [{"id": dust, "count": 2}], processing_time=100)
    create("liquid_amethyst", "mixing", [I(dust), I(dust), I(dust), I(dust), fluid("minecraft:water", 1000)], [{"id": liquid, "amount": 1000}])
    create("resonant_copper", "filling", [I("#c:plates/copper"), fluid(liquid, 250)], [{"id": rc}])
    create("resonant_brass", "filling", [I("#c:plates/brass"), fluid(liquid, 250)], [{"id": rb}])
    create("resonant_andesite", "filling", [I(alloy), fluid(liquid, 100)], [{"id": ra}])
    inc = G + "incomplete_resonant_mechanism"
    save_json(DATA + "/recipe/sequenced_assembly/resonant_mechanism.json", {"type": "create:sequenced_assembly", "ingredient": I("create:precision_mechanism"), "loops": 1, "transitional_item": {"id": inc}, "results": [{"id": rm}], "sequence": [
        {"type": "create:deploying", "ingredients": [I(inc), I(rb)], "results": [{"id": inc}]}, {"type": "create:deploying", "ingredients": [I(inc), I(c2)], "results": [{"id": inc}]},
        {"type": "create:filling", "ingredients": [I(inc), fluid(liquid, 500)], "results": [{"id": inc}]}, {"type": "create:pressing", "ingredients": [I(inc)], "results": [{"id": inc}]}]})
    save_json(DATA + "/recipe/filling/resonant_sturdy_sheet.json", {"type": "create:filling", "ingredients": [I("create:sturdy_sheet"), fluid(liquid, 1000)], "results": [{"id": rs}]})
    shapeless("resonant_sturdy_sheet", ["create:sturdy_sheet", rm, c2], 3, file="resonant_sturdy_sheet_from_mechanism")
    # Tools
    shapeless("current_lens", ["minecraft:glass_pane", shard, "minecraft:stick"])
    shapeless("grimoire", ["minecraft:book", shard])
    shapeless("blank_rune", ["minecraft:smooth_stone", dust], 4)
    shaped("charge_pack", ["C C", "CTC", " R "], C=rc, T="create:fluid_tank", R=c1)
    shaped("rune_stamp", ["S", "B", "D"], S="minecraft:stick", B="#c:plates/brass", D=dust)
    # Wand parts, now with the real metals
    shaped("copper_handle", ["C", "S", "S"], C=rc, S="minecraft:stick")
    shaped("brass_handle", ["B", "S", "S"], B=rb, S="minecraft:stick")
    shaped("precision_handle", ["M", "H"], M=rm, H=G + "brass_handle")
    shaped("sturdy_handle", ["S", "H"], S=rs, H=G + "precision_handle")
    shaped("heartglass_handle", ["N", "H"], N=heart, H=G + "sturdy_handle")
    shaped("resonant_jewel", ["J", "C"], J=c1, C=rc)
    shaped("radiant_jewel", ["J", "B"], J=c2, B=rb)
    shaped("geared_jewel", ["J", "M"], J=G + "radiant_jewel", M=rm)
    shaped("sovereign_jewel", ["J", "S"], J=c3, S=rs)
    shaped("heartglass_jewel", ["N", "J"], N=heart, J=c3)
    shaped("steady_gear", [" B ", "BGB", " B "], B=rb, G=G + "plain_gear")
    shaped("twin_gear", ["G", "M", "G"], G=G + "plain_gear", M=rm)
    shaped("turning_gear", [" S ", "SGS", " S "], S=rs, G=G + "plain_gear")
    shapeless("precision_carousel", [rb, rm, G + "wand"], kind=G + "carousel")
    shapeless("sturdy_carousel", [G + "precision_carousel", rs, rs], kind=G + "carousel")
    # Currents
    shaped("andesite_coupling", ["A", "C", "S"], A=shard, C=acase, S=shaft)
    shaped("copper_coupling", ["J", "C", "R"], J=c1, C=G + "andesite_coupling", R=rc)
    shaped("andesite_pylon", ["R", "A", "R"], R=ra, A=block)
    shaped("brass_pylon", ["J", "P", "B"], J=c2, P=G + "andesite_pylon", B=rb)
    shaped("sturdy_pylon", ["J", "P", "S"], J=c3, P=G + "brass_pylon", S=rs)
    shaped("portal_pylon", ["EME", "OPO", "O O"], 2, E="minecraft:ender_pearl", M=rm, O="minecraft:crying_obsidian", P=G + "brass_pylon")
    save_json(DATA + "/recipe/wellspring_core.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["BAB", "ACA", "BTB"], "key": {"B": I(rb), "A": {"tag": "gyromancy:colored_amethyst"}, "C": I(bcase), "T": I(tube)}, "result": {"id": G + "wellspring_core"}})
    for n, m in (("andesite", ra), ("copper", rc), ("brass", rb), ("sturdy", rs)):
        shaped(f"{n}_vane", ["MM", "MM"], 4, M=m)
    shaped("ward_stone", ["L", "R", "R"], L="minecraft:lapis_lazuli", R=ra)
    shaped("seeder", ["K", "A", "C"], K="minecraft:calcite", A=block, C=acase)
    # Wheels
    shaped("andesite_hub", [" R ", "GCG", " R "], R=ra, G="create:cogwheel", C=acase)
    shaped("brass_hub", [" B ", "BHB", " C "], B=rb, H=G + "andesite_hub", C=bcase)
    shaped("sturdy_hub", [" S ", "SHS", " S "], S=rs, H=G + "brass_hub")
    shaped("reader", ["J", "C", "I"], J=c1, C=acase, I="#c:plates/iron")
    shaped("helm_reader", ["M", "R", "S"], M=rm, R=G + "reader", S=rs)
    # Gear and machines
    shaped("etched_plate", ["C", "J", "C"], C=rc, J=c1)
    shaped("inlaid_plate", ["B", "J", "B"], B=rb, J=c2)
    shaped("geared_plate", ["M", "J", "B"], M=rm, J=c2, B=rb)
    shaped("sturdy_cast_plate", ["S", "J", "S"], S=rs, J=c3)
    shaped("heartglass_plate", ["J", "H", "J"], 2, H=heart, J=c3)
    shaped("brass_collar", ["BTB", "B B", " B "], B=rb, T=tube)
    shaped("precision_collar", ["M", "C"], M=rm, C=G + "brass_collar")
    shaped("sturdy_collar", ["S", "C", "S"], S=rs, C=G + "precision_collar")
    save_json(DATA + "/recipe/plating.json", {"type": G + "plating"})
    # Spirits, the nexus
    shaped("spirit_crystal", ["J", "M"], J=c2, M=rm)
    shaped("spirit_lantern", ["B", "L", "J"], B=rb, L="minecraft:lantern", J=c2)
    shaped("andesite_nexus", ["CRC", "RAR", "SSS"], C=c1, R=ra, A=acase, S="create:andesite_alloy")
    shaped("brass_nexus", ["CMC", "BNB", "BBB"], C=c2, M=rm, B=rb, N=G + "andesite_nexus")
    shaped("nexus_core", ["JHJ", "SNS", "SSS"], J=c3, H=heart, S=rs, N=G + "brass_nexus")
    # A stamp in a Deployer turns blank runes into its glyph, one recipe per glyph.
    from make_text import GLYPHS
    for row in GLYPHS.strip().splitlines():
        g = row.split("|")[0]
        create(f"rune_{g}", "deploying", [I(G + "blank_rune"), {"type": "neoforge:components", "items": G + "rune_stamp", "components": {G + "glyph": g}}], [{"id": G + "rune", "components": {G + "glyph": g}}], keep_held_item=True)
    # Tags
    MC = ASSETS.replace("assets/gyromancy", "data/minecraft")
    mine = ["andesite_coupling", "copper_coupling", "andesite_pylon", "brass_pylon", "sturdy_pylon", "portal_pylon", "wellspring_core", "andesite_vane", "copper_vane", "brass_vane", "sturdy_vane", "seeder", "ward_stone", "helm_reader",
            "spirit_lantern", "andesite_nexus", "brass_nexus", "nexus_core", "standing_stone", "sky_beacon", "ancient_hub"]
    save_json(MC + "/tags/block/mineable/pickaxe.json", {"values": [G + n for n in ["singing_stand", "ward_glass", "andesite_hub", "brass_hub", "sturdy_hub", "reader", *mine]]})
    save_json(MC + "/tags/block/mineable/shovel.json", {"values": [G + "scorched_ground", G + "pale_ground"]})
    save_json(MC + "/tags/block/dirt.json", {"values": [G + "scorched_ground", G + "pale_ground"]})
    save_json(ASSETS.replace("assets/gyromancy", "data/create") + "/tags/block/fan_transparent.json", {"values": ["minecraft:amethyst_block", "minecraft:budding_amethyst", "minecraft:amethyst_cluster", "minecraft:large_amethyst_bud"]})
    # Carry On picks things up with an empty hand while sneaking, which already means something on these blocks.
    save_json(ASSETS.replace("assets/gyromancy", "data/carryon") + "/tags/block/block_blacklist.json", {"values": [G + f[:-5] for f in sorted(os.listdir(ASSETS + "/blockstates")) if f.endswith(".json")]})
    save_json(DATA + "/tags/item/colored_amethyst.json", {"values": [G + f"{n}_amethyst" for n in CURRENTS]})
    # What falls
    table = lambda name: {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": name}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
    for n in mine:
        save_json(DATA + f"/loot_table/blocks/{n}.json", table(G + n))
    for n in ("scorched_ground", "pale_ground"):
        save_json(DATA + f"/loot_table/blocks/{n}.json", table("minecraft:dirt"))
    kill = lambda items: {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": i, "functions": [{"function": "minecraft:set_count", "count": n}]}]} for i, n in items]}
    save_json(DATA + "/loot_table/entities/hollow.json", kill([(c1, 1)]))
    save_json(DATA + "/loot_table/entities/glyph_sentinel.json", kill([(G + "blank_rune", 4), (c2, 1)]))
    save_json(DATA + "/loot_table/entities/crystal_grazer.json", kill([(dust, 3), (shard, 2)]))
    save_json(DATA + "/loot_table/entities/keeper.json", {"type": "minecraft:entity"})
    save_json(DATA + "/loot_modifiers/colored_amethyst.json", {"type": G + "colored_amethyst", "conditions": []})
    save_json(ASSETS.replace("assets/gyromancy", "data/neoforge") + "/loot_modifiers/global_loot_modifiers.json", {"replace": False, "entries": [G + "colored_amethyst"]})
    # A path of small goals that shows what to try next.
    goals = [("lens", "current_lens", "root"), ("coupling", "andesite_coupling", "lens"), ("crystal", "resonant_crystal", "coupling"), ("stand", "singing_stand", "root"), ("wand", "wand", "stand"), ("rune", "rune", "wand"), ("wheel", "reader", "rune"),
             ("resonance", "resonant_andesite", "coupling"), ("pylon", "andesite_pylon", "resonance"), ("seeder", "seeder", "resonance"), ("liquid", "liquid_amethyst_bucket", "seeder"), ("plate", "etched_plate", "liquid"), ("wellspring", "wellspring_core", "pylon"),
             ("collar", "brass_collar", "liquid"), ("portal", "portal_pylon", "wellspring"), ("spirit", "spirit_crystal", "portal"), ("carousel", "precision_carousel", "wand"), ("helm", "helm_reader", "wheel"), ("heartglass", "heartglass", "spirit"), ("nexus", "nexus_core", "heartglass")]
    for n, icon, parent in goals:
        save_json(DATA + f"/advancement/deeds/{n}.json", {"parent": "gyromancy:deeds/" + parent, "display": {"icon": {"id": G + icon}, "title": {"translate": f"advancements.gyromancy.{n}.title"}, "description": {"translate": f"advancements.gyromancy.{n}.desc"},
                  "announce_to_chat": False}, "criteria": {"has": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": G + icon}]}}}})


def main():
    for f in (items, block_textures, block_models, creatures, data):
        f()
        print("ok stuff", f.__name__)


if __name__ == "__main__":
    main()
