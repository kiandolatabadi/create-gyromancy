"""Models: wand parts, blocks, and the small files Minecraft needs around them."""
from pixel import ASSETS, DATA, save_json

PART = "gyromancy:item/part/"


def box(a, b, tex, turn=0, axis="y", origin=None, u=0, v=0):
    dx, dy, dz = (b[i] - a[i] for i in range(3))
    faces = {}
    for f, (w, h) in dict(north=(dx, dy), south=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz)).items():
        w, h = min(16 - u, max(1, w)), min(16 - v, max(1, h))
        faces[f] = {"uv": [u, v, u + w, v + h], "texture": "#" + tex}
    e = {"from": list(a), "to": list(b), "faces": faces}
    if turn:
        e["rotation"] = {"origin": origin or [8, (a[1] + b[1]) / 2, 8], "axis": axis, "angle": turn}
    return e


def rod(r, y0, y1, tex, turn=0, **k):
    return box((8 - r, y0, 8 - r), (8 + r, y1, 8 + r), tex, turn, **k)


def round_rod(r, y0, y1, tex, **k):
    """Two crossed boxes read as something round."""
    return [rod(r, y0, y1, tex, **k), rod(r * .98, y0 + .02, y1 - .02, tex, 45, **k)]


def cog(r, y0, y1, tex, teeth=8, width=1.8, hub=None):
    out = [rod(hub or r * .62, y0 - .3, y1 + .3, tex, u=2, v=2)]
    for k in range(teeth // 2):
        angle = 180 / (teeth / 2) * k
        base, extra = (0, angle) if angle <= 45 else (90, angle - 90)
        if angle in (112.5, 135, 157.5):
            base, extra = 90, angle - 90
        w = width / 2
        a, b = ((8 - r, y0, 8 - w), (8 + r, y1, 8 + w)) if base == 0 else ((8 - w, y0, 8 - r), (8 + w, y1, 8 + r))
        out.append(box(a, b, tex, extra))
    return out


def claws(d, y0, y1, tex, lean=0, w=1):
    out = []
    for sx in (-1, 1):
        for sz in (-1, 1):
            x, z = 8 + sx * d - w / 2, 8 + sz * d - w / 2
            out.append(box((x, y0, z), (x + w, y1, z + w), tex))
            if lean:
                x, z = 8 + sx * (d - lean) - w / 2, 8 + sz * (d - lean) - w / 2
                out.append(box((x, y1 - .3, z), (x + w, y1 + 1, z + w), tex))
    return out


HANDLES = {
    "andesite": [rod(1, -7, 6, "a"), rod(1.5, -7.6, -5.6, "b"), rod(1.45, 4, 6, "b"), rod(1.25, -1, 0, "b")],
    "copper": [*round_rod(1, -7, 6, "a"), *round_rod(1.5, -8, -6, "b"), rod(.8, -8.8, -8, "b"),
               *[rod(1.3, y, y + .9, "b", 22.5 * (i % 2)) for i, y in enumerate((-4, -1.4, 1.2))], *round_rod(1.6, 4, 6, "b")],
    "brass": [*round_rod(.95, -7, 6, "a"), *round_rod(1.25, -5, 0, "c"), rod(1.5, -5.4, -4.8, "a"), rod(1.5, 0, .7, "a"),
              *round_rod(1.7, -8.4, -6.4, "a"), rod(1, -9.2, -8.4, "a"), *round_rod(1.7, 4.6, 6, "a"), rod(1.3, 2.4, 3.2, "a", 45)],
    "precision": [*round_rod(1, -7, 6, "a"), *round_rod(1.35, -5.4, .4, "d"), *cog(2.4, 1.4, 2.3, "a", 8, 1), *cog(2, -7, -6.1, "a", 8, .9),
                  *round_rod(1.5, -9, -7.4, "a"), *round_rod(1.8, 4.4, 6, "a")],
    "sturdy": [*round_rod(1.15, -7, 6, "b"), *[box((8 - .35, -5, 6.6), (8 + .35, 3.4, 9.4), "g", a) for a in (0,)],
               box((6.6, -5, 8 - .35), (9.4, 3.4, 8 + .35), "g"), *round_rod(1.7, -9, -6.4, "b"), rod(1, -9.8, -9, "g", 45),
               *round_rod(1.65, -5.6, -4.8, "a"), *round_rod(1.9, 3.8, 6, "b"), rod(1.5, 3, 3.8, "a")],
    "heartglass": [rod(.8, -8, 6, "b"), rod(.8, -8, 6, "b", 45), *[rod(1.25, y, y + 1.1, "b", 22.5 * (i % 3)) for i, y in enumerate((-6, -4, -2, 0, 2))],
                   *round_rod(1.7, -10, -7.6, "a"), rod(1, -11, -10, "g", 45), *round_rod(1.9, 4, 6, "a")],
}
HANDLE_TEX = {"andesite": ("spruce", "andesite"), "copper": ("dark", "copper"), "brass": ("brass", "brass", "dark"), "precision": ("brass", "brass", "dark", "precision"),
              "sturdy": ("brass", "steel"), "heartglass": ("brass", "heartglass")}

JEWELS = {
    "amethyst": [*claws(2.1, 8, 10, "a", .7), rod(1.6, 8, 13.4, "g", 45), rod(1, 13.4, 15.6, "g", 45), rod(1.35, 8, 11.6, "g", 0, u=5)],
    "resonant": [*claws(2.3, 8, 10.6, "a", .8), rod(1.7, 8, 14.4, "g", 45), rod(1, 14.4, 17, "g", 45),
                 box((9.2, 8, 7.2), (10.8, 12.4, 8.8), "g", -22.5, "z", [10, 8, 8]), box((5.2, 8, 7.2), (6.8, 11.6, 8.8), "g", 22.5, "z", [6, 8, 8])],
    "radiant": [*claws(2.5, 8, 11.2, "a", .9), rod(1.4, 8, 9.4, "g", 45), rod(2.1, 9.4, 14, "g", 45), rod(1.9, 10.2, 13.2, "g", 0, u=4), rod(1.4, 14, 15.8, "g", 45),
                rod(.7, 15.8, 17.4, "g", 45), *round_rod(2.6, 8, 8.7, "a")],
    "geared": [*claws(2.6, 8, 10, "a"), rod(1.5, 8, 17, "g", 45), rod(1.9, 9.6, 15, "g", 0, u=4), rod(.9, 17, 18.6, "g", 45),
               *cog(4, 11.7, 12.7, "a", 8, 1.1, 2.3)],
    "sovereign": [*claws(2.6, 8, 12, "b", 1), rod(1.8, 8, 17, "g", 45), rod(1.8, 9.4, 15.6, "g", 0, u=4), rod(1, 17, 20, "g", 45), *round_rod(2.9, 8, 8.9, "b"),
                  *[box((8 + x - .6, y, 8 + z - .6), (8 + x + .6, y + 3, 8 + z + .6), "g", 45, origin=[8 + x, y, 8 + z])
                    for x, z, y in ((3.8, 0, 12), (-3.8, 0, 12), (0, 3.8, 13.4), (0, -3.8, 13.4))]],
    "heartglass": [*round_rod(3, 8, 9, "a"), *claws(2.7, 8, 11, "a", .8), rod(1.7, 8.6, 11, "g", 45), rod(2.6, 11, 14.6, "g", 45), rod(2.4, 11.6, 14.8, "g", 0, u=3),
                   box((5.4, 14.4, 6.6), (7.8, 16.4, 9.4), "g"), box((8.2, 14.4, 6.6), (10.6, 16.4, 9.4), "g"),
                   *[box((8 + x - .5, 17.4, 8 + z - .5), (8 + x + .5, 19.4, 8 + z + .5), "a", 45, origin=[8 + x, 18, 8 + z]) for x, z in ((2.6, 0), (-2.6, 0), (0, 2.6), (0, -2.6))]],
}
JEWEL_TEX = {"amethyst": ("andesite", "gem_amethyst"), "resonant": ("copper", "gem_resonant"), "radiant": ("brass", "gem_radiant"),
             "geared": ("brass", "gem_radiant"), "sovereign": ("brass", "gem_sovereign", "steel"), "heartglass": ("brass", "gem_heartglass")}

GEARS = {
    "plain": [*cog(4.7, 6.3, 7.7, "a", 8, 1.9), *round_rod(1.9, 5.9, 8.1, "b")],
    "steady": [*cog(5, 6.2, 7.8, "a", 8, 2.1), *round_rod(2.1, 5.8, 8.2, "b"), rod(3.4, 6.4, 8, "a", 22.5)],
    "twin": [*cog(5.2, 5.9, 6.9, "a", 8, 1.7), *cog(3.7, 7.2, 8.2, "b", 8, 1.4), *round_rod(1.7, 5.5, 8.4, "b")],
    "turning": [*cog(5.4, 6.2, 7.8, "a", 12, 1.4), *round_rod(2.2, 5.8, 8.2, "b"), *[rod(3.8, 6.6, 7.95, "g", t) for t in (15 * 0, 45)]],
}
GEAR_TEX = {"plain": ("spruce", "andesite"), "steady": ("brass", "steel"), "twin": ("brass", "copper"), "turning": ("steel", "brass", "gem_amethyst")}
ANGLES = (-45, -22.5, 0, 22.5, 45)


def fix(elements):
    """Minecraft only accepts turns of 22.5 degrees."""
    for e in elements:
        if "rotation" in e:
            e["rotation"]["angle"] = min(ANGLES, key=lambda a: abs(a - e["rotation"]["angle"]))
    return elements


def tr(r, t, s):
    return {"rotation": r, "translation": t, "scale": [s] * 3}


def parts():
    def write(kind, table, tex, middle, scale):
        for name, elements in table.items():
            names = dict(zip("abcd" if kind == "handle" else "agb", tex[name]))
            if kind == "gear":
                names = dict(zip("abg", tex[name]))
            if kind == "handle":
                names["g"] = {"sturdy": "gem_amethyst", "heartglass": "gem_heartglass"}.get(name, "gem_amethyst")
            t = {k: PART + v for k, v in names.items()}
            t["particle"] = PART + names["a"]
            d = (8 - middle) * scale
            save_json(ASSETS + f"/models/item/{name}_{kind}.json", {
                "textures": t, "gui_light": "front", "elements": fix(elements),
                "display": {
                    "gui": tr([30, 0, -45] if kind != "gear" else [55, 0, -20], [d * .707 * .86, d * .707 * .86, 0] if kind != "gear" else [0, 0, 0], scale),
                    "ground": tr([0, 0, 0], [0, 2 + (8 - middle) * .45, 0], .45),
                    "fixed": tr([0, 0, -45] if kind != "gear" else [90, 0, 0], [d * .707, d * .707, 0] if kind != "gear" else [0, 0, 0], scale),
                    "firstperson_righthand": tr([0, 0, 14], [0, 3 + (8 - middle) * .4, 0], .45),
                    "firstperson_lefthand": tr([0, 0, 14], [0, 3 + (8 - middle) * .4, 0], .45),
                    "thirdperson_righthand": tr([0, 0, 0], [0, 3 + (8 - middle) * .4, 1], .45),
                    "thirdperson_lefthand": tr([0, 0, 0], [0, 3 + (8 - middle) * .4, 1], .45),
                }})
    write("handle", HANDLES, HANDLE_TEX, -1, 1.1)
    write("jewel", JEWELS, JEWEL_TEX, 12.6, 1.35)
    write("gear", GEARS, GEAR_TEX, 7, 1.25)
    save_json(ASSETS + "/models/item/wand.json", {
        "parent": "builtin/entity", "gui_light": "front", "textures": {"particle": PART + "gem_amethyst"},
        "display": {
            "thirdperson_righthand": tr([0, 0, 0], [0, 7, 1], .7), "thirdperson_lefthand": tr([0, 0, 0], [0, 7, 1], .7),
            "firstperson_righthand": tr([-8, 0, 14], [0, 5.2, 0], .5), "firstperson_lefthand": tr([-8, 0, 14], [0, 5.2, 0], .5),
            "ground": tr([0, 0, 0], [0, 4, 0], .5), "gui": tr([24, 0, -45], [1.9, 1.9, 0], .8), "fixed": tr([0, 0, -45], [2, 2, 0], .82)}})
    save_json(ASSETS + "/models/item/grimoire.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "gyromancy:item/grimoire"}})


def blocks():
    B = "gyromancy:block/"
    t = {"side": B + "singing_stand_side", "top": B + "singing_stand_top", "core": B + "singing_stand_core", "base": B + "singing_stand_base", "particle": B + "singing_stand_side"}

    def cube(a, b, side, up, down, cull=False):
        f = {}
        for n in ("north", "south"):
            f[n] = {"uv": [a[0], 16 - b[1], b[0], 16 - a[1]], "texture": "#" + side}
        for n in ("east", "west"):
            f[n] = {"uv": [a[2], 16 - b[1], b[2], 16 - a[1]], "texture": "#" + side}
        f["up"] = {"uv": [a[0], a[2], b[0], b[2]], "texture": "#" + up}
        f["down"] = {"uv": [a[0], a[2], b[0], b[2]], "texture": "#" + down}
        return {"from": list(a), "to": list(b), "faces": f}
    posts = [cube((x, 4, z), (x + 2, 11, z + 2), "base", "base", "base") for x in (2, 12) for z in (2, 12)]
    save_json(ASSETS + "/models/block/singing_stand.json", {
        "parent": "minecraft:block/block", "textures": t, "elements": [
            cube((1, 0, 1), (15, 4, 15), "side", "base", "base"), cube((4, 4, 4), (12, 11, 12), "core", "core", "core"), *posts,
            cube((2, 11, 2), (14, 14, 14), "side", "top", "base")]})
    save_json(ASSETS + "/models/item/singing_stand.json", {"parent": "gyromancy:block/singing_stand"})
    save_json(ASSETS + "/models/block/ward_glass.json", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent", "textures": {"all": B + "ward_glass"}})
    for n in ("mote_light", "veiled_block"):
        save_json(ASSETS + f"/models/block/{n}.json", {"textures": {"particle": PART + "gem_amethyst"}})
    for n in ("singing_stand", "ward_glass", "mote_light", "veiled_block"):
        save_json(ASSETS + f"/blockstates/{n}.json", {"variants": {"": {"model": B + n}}})
    for n, k in (("mote", 1), ("spark", 3), ("ember", 3), ("flake", 3), ("leaf", 3), ("drop", 3), ("shard", 3), ("smoke", 3)):
        save_json(ASSETS + f"/particles/{n}.json", {"textures": ["gyromancy:mote"] if k == 1 else [f"gyromancy:{n}_{i}" for i in range(k)]})


def data():
    def shaped(name, pattern, count=1, **key):
        save_json(DATA + f"/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
                                                  "key": {k: {"item": v} for k, v in key.items()}, "result": {"id": "gyromancy:" + name, "count": count}})
    A, C, B, M, S = "create:andesite_alloy", "create:copper_sheet", "create:brass_sheet", "create:precision_mechanism", "create:sturdy_sheet"
    am = "minecraft:amethyst_shard"
    save_json(DATA + "/recipe/grimoire.json", {"type": "minecraft:crafting_shapeless", "category": "equipment",
              "ingredients": [{"item": "minecraft:book"}, {"item": am}], "result": {"id": "gyromancy:grimoire", "count": 1}})
    shaped("singing_stand", ["A", "C", "S"], A="minecraft:amethyst_block", C="create:andesite_casing", S="create:shaft")
    shaped("plain_gear", [" A ", "ACA", " A "], A=A, C="create:cogwheel")
    shaped("andesite_handle", ["A", "S", "S"], A=A, S="minecraft:stick")
    shaped("amethyst_jewel", ["J", "A"], J=am, A=A)
    # The next ages use Create's own metals until the resonant ones exist.
    shaped("copper_handle", ["C", "S", "C"], C=C, S="minecraft:stick")
    shaped("resonant_jewel", [" J ", "JCJ"], J=am, C=C)
    shaped("brass_handle", ["B", "S", "B"], B=B, S="minecraft:stick")
    shaped("radiant_jewel", [" J ", "JGJ", " B "], J=am, G="create:rose_quartz", B=B)
    shaped("steady_gear", [" B ", "BGB", " B "], B=B, G="gyromancy:plain_gear")
    shaped("precision_handle", ["M", "H"], M=M, H="gyromancy:brass_handle")
    shaped("geared_jewel", ["J", "M"], J="gyromancy:radiant_jewel", M=M)
    shaped("twin_gear", ["G", "M", "G"], G="gyromancy:plain_gear", M=M)
    shaped("sturdy_handle", ["S", "H", "S"], S=S, H="gyromancy:precision_handle")
    shaped("sovereign_jewel", [" J ", "JGJ", " S "], J="minecraft:amethyst_block", G="gyromancy:geared_jewel", S=S)
    shaped("turning_gear", [" S ", "SGS", " S "], S=S, G="gyromancy:plain_gear")
    shaped("heartglass_handle", ["N", "H"], N="minecraft:nether_star", H="gyromancy:sturdy_handle")
    shaped("heartglass_jewel", ["N", "J"], N="minecraft:nether_star", J="gyromancy:sovereign_jewel")
    save_json(DATA + "/tags/block/common.json", {"values": ["#minecraft:base_stone_overworld", "#minecraft:dirt", "#minecraft:planks", "#minecraft:logs", "#minecraft:sand",
              "#minecraft:stone_bricks", "#minecraft:wool", "#minecraft:terracotta", "minecraft:cobblestone", "minecraft:cobbled_deepslate", "minecraft:gravel", "minecraft:netherrack",
              "minecraft:bricks", "minecraft:sandstone", "minecraft:clay", "minecraft:smooth_stone", "#c:glass_blocks/cheap"]})
    save_json(DATA + "/loot_table/blocks/singing_stand.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "gyromancy:singing_stand"}],
              "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    save_json(ASSETS.replace("assets/gyromancy", "data/minecraft") + "/tags/block/mineable/pickaxe.json", {"values": ["gyromancy:singing_stand", "gyromancy:ward_glass"]})
    save_json(DATA + "/advancement/deeds/root.json", {"display": {"icon": {"id": "gyromancy:grimoire"}, "title": {"translate": "advancements.gyromancy.root.title"},
              "description": {"translate": "advancements.gyromancy.root.desc"}, "background": "minecraft:textures/block/amethyst_block.png", "show_toast": False, "announce_to_chat": False},
              "criteria": {"has": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "gyromancy:grimoire"}]}}}})
    for deed, icon in (("withered", "minecraft:wither_rose"), ("creepers", "minecraft:creeper_head"), ("half_heart", "minecraft:golden_apple"), ("tamer", "minecraft:lead")):
        save_json(DATA + f"/advancement/deeds/{deed}.json", {"parent": "gyromancy:deeds/root", "display": {"icon": {"id": icon}, "title": {"translate": f"advancements.gyromancy.{deed}.title"},
                  "description": {"translate": f"advancements.gyromancy.{deed}.desc"}, "hidden": True, "frame": "goal"}, "criteria": {"deed": {"trigger": "minecraft:impossible"}}})
    # Steps of the journey that no item shows. The journal and the quests read them; they stay out of the advancement screen.
    for deed in ["feel_" + c for c in ("wind", "tide", "deep", "sky", "ember", "void")] + ["stone", "beacon", "keeper", "unison", "fall", "warden", "wither"]:
        save_json(DATA + f"/advancement/deeds/{deed}.json", {"parent": "gyromancy:deeds/root", "criteria": {"deed": {"trigger": "minecraft:impossible"}}})


def main():
    for f in (parts, blocks, data):
        f()
        print("ok", f.__name__)


if __name__ == "__main__":
    main()
