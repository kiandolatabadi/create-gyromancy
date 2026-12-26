"""Models, textures, recipes and drops for spell wheels, readers and runes."""
import random
from make_models import PART, box, fix, tr
from make_textures import GEMS, METALS, WOODS
from pixel import ASSETS, DATA, Img, save_json

SIZES = {"andesite": "andesite", "brass": "brass", "sturdy": "steel"}
HELD = {"ground": tr([0, 0, 0], [0, 2, 0], .5), "head": tr([0, 180, 0], [0, 13, 7], 1), "thirdperson_righthand": tr([0, 0, 0], [0, 3, 1], .55),
        "thirdperson_lefthand": tr([0, 0, 0], [0, 3, 1], .55), "firstperson_righthand": tr([0, -90, 25], [1.13, 3.2, 1.13], .68),
        "firstperson_lefthand": tr([0, -90, 25], [1.13, 3.2, 1.13], .68), "fixed": tr([0, 180, 0], [0, 0, 0], 1), "gui": tr([0, 0, 0], [0, 0, 0], .95)}


def textures():
    r = random.Random(17)
    A, B, G = METALS["andesite"], METALS["brass"], GEMS["amethyst"]

    def stone(x, y):
        e = min(x, y, 15 - x, 15 - y)
        return A[max(0, min(5, (1 if e == 0 else 4 if e == 1 and (x == 1 or y == 1) else 2 if e == 1 else 3) + (r.random() < .15) - (r.random() < .18)))]
    Img(16).paint(stone).save("item/part/rune")

    def lens(x, y):
        d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5
        if d < 3.4:
            return G[max(0, min(5, 4 - int(d) + (x + y < 13)))]
        if d < 5:
            return B[3 + (x + y < 13) - (x + y > 18)]
        return A[max(0, min(5, 1 + (min(x, y, 15 - x, 15 - y) > 0) + (d < 6.2) + (r.random() < .2)))]
    Img(16).paint(lens).save("block/reader_front")

    def back(x, y):
        e = min(x, y, 15 - x, 15 - y)
        return A[1 if e == 0 else 3 if e < 3 else 0] if e < 4 else B[1 + (x + y) % 4 // 2]
    Img(16).paint(back).save("block/reader_back")

    def side(x, y):
        e = min(x, y, 15 - x, 15 - y)
        if e < 2:
            return A[1 if e == 0 else 4 if y == 1 or x == 1 else 2]
        return B[2 + (y % 4 == 0)] if 6 <= x <= 9 else WOODS["spruce"][max(0, min(4, 2 + (r.random() < .3) - (y % 4 == 3)))]
    Img(16).paint(side).save("block/reader_side")
    pal = {"k": "1c1713", "w": "4c3421", "x": "755538", "a": A[2], "b": A[4], "i": "8f97a3", "j": "d5dbe4", "v": "a988ea"}
    Img(16).stamp(["             kk ", "            kjik", "           kjiik", "          kjiik ", "         kjiik  ", "        kjiik   ", "       kbaik    ", "      kbabk     ",
                   "      kvak      ", "     kxwk       ", "    kxwk        ", "   kxwk         ", "  kxwk          ", " kxwk           ", " kwk            ", "  k             "], pal).save("item/rune_chisel")


def models():
    B = "gyromancy:block/"
    for metal in SIZES.values():
        m = {"a": PART + metal, "w": PART + ("spruce" if metal == "andesite" else "dark"), "particle": PART + metal, "r": PART + "rune"}
        save_json(ASSETS + f"/models/block/wheel_core_{metal}.json", {"textures": m, "elements": fix([
            box((4, 4, 4.6), (12, 12, 11.4), "w", 0, "z"), box((4, 4, 4.7), (12, 12, 11.3), "w", 45, "z", [8, 8, 8]),
            box((5, 5, 3.6), (11, 11, 12.4), "a", 0, "z"), box((5, 5, 3.7), (11, 11, 12.3), "a", 45, "z", [8, 8, 8])])})
        # One block long from the centre upwards; the game stretches it.
        save_json(ASSETS + f"/models/block/wheel_beam_{metal}.json", {"textures": m, "elements": [box((7.1, 8, 7), (8.9, 24, 9), "w"), box((7.5, 8, 6.7), (8.5, 24, 9.3), "a")]})
        save_json(ASSETS + f"/models/block/wheel_plate_{metal}.json", {"textures": m, "elements": [
            box((3, 3, 6.6), (13, 13, 9.4), "a"), box((3.9, 3.9, 6.4), (12.1, 12.1, 9.6), "r", u=2, v=2)]})
    plate = [box((2, 2, 7), (14, 14, 9), "r"), box((3, 3, 6.7), (13, 13, 9.3), "r", u=2, v=2)]
    t = {"r": PART + "rune", "particle": PART + "rune"}
    save_json(ASSETS + "/models/item/rune_plate.json", {"textures": t, "elements": plate})
    save_json(ASSETS + "/models/item/blank_rune.json", {"textures": t, "elements": plate, "display": HELD, "gui_light": "front"})
    save_json(ASSETS + "/models/item/rune.json", {"parent": "builtin/entity", "textures": {"particle": PART + "rune"}, "display": HELD, "gui_light": "front"})
    save_json(ASSETS + "/models/item/rune_chisel.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": "gyromancy:item/rune_chisel"}})
    for name, metal in SIZES.items():
        # In the inventory a hub is shown as its core with short arms.
        m = {"a": PART + metal, "w": PART + ("spruce" if metal == "andesite" else "dark"), "particle": PART + metal, "r": PART + "gem_amethyst"}
        e = fix([box((4, 4, 4.6), (12, 12, 11.4), "w", 0, "z"), box((4, 4, 4.7), (12, 12, 11.3), "w", 45, "z", [8, 8, 8]), box((5, 5, 3.6), (11, 11, 12.4), "a", 0, "z"),
                 box((7, -1, 7), (9, 17, 9), "a"), box((-1, 7, 7), (17, 9, 9), "a"), box((6, 6, 3), (10, 10, 13), "r", 45, "z", [8, 8, 8]),
                 box((5.5, 14, 6.5), (10.5, 18, 9.5), "a"), box((5.5, -2, 6.5), (10.5, 2, 9.5), "a"), box((-2, 5.5, 6.5), (2, 10.5, 9.5), "a"), box((14, 5.5, 6.5), (18, 10.5, 9.5), "a")])
        save_json(ASSETS + f"/models/block/{name}_hub.json", {"parent": "minecraft:block/block", "textures": m, "elements": e})
        save_json(ASSETS + f"/models/item/{name}_hub.json", {"parent": B + f"{name}_hub"})
        save_json(ASSETS + f"/blockstates/{name}_hub.json", {"variants": {"": {"model": B + f"{name}_hub"}}})
    save_json(ASSETS + "/models/block/reader.json", {"parent": "minecraft:block/cube", "textures": {
        "particle": B + "reader_side", "north": B + "reader_front", "south": B + "reader_back", "east": B + "reader_side", "west": B + "reader_side", "up": B + "reader_side", "down": B + "reader_side"}})
    save_json(ASSETS + "/models/item/reader.json", {"parent": B + "reader"})
    turns = {"north": {}, "south": {"y": 180}, "east": {"y": 90}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
    save_json(ASSETS + "/blockstates/reader.json", {"variants": {f"facing={f}": {"model": B + "reader", **t} for f, t in turns.items()}})


def data():
    def craft(name, count=1, pattern=None, key=None, mix=None):
        r = {"category": "redstone", "result": {"id": "gyromancy:" + name, "count": count}}
        if pattern:
            r.update({"type": "minecraft:crafting_shaped", "pattern": pattern, "key": {k: {"item": v} for k, v in key.items()}})
        else:
            r.update({"type": "minecraft:crafting_shapeless", "ingredients": [{"item": i} for i in mix]})
        save_json(DATA + f"/recipe/{name}.json", r)
    shard = "minecraft:amethyst_shard"
    craft("blank_rune", 4, mix=["minecraft:smooth_stone", shard])
    craft("rune_chisel", 1, ["I", "A", "S"], {"I": "minecraft:iron_ingot", "A": "create:andesite_alloy", "S": "minecraft:stick"})
    craft("andesite_hub", 1, [" J ", "GCG", " J "], {"J": shard, "G": "create:cogwheel", "C": "create:andesite_casing"})
    craft("brass_hub", 1, [" B ", "BHB", " C "], {"B": "create:brass_sheet", "H": "gyromancy:andesite_hub", "C": "create:brass_casing"})
    craft("sturdy_hub", 1, [" S ", "SHS", " M "], {"S": "create:sturdy_sheet", "H": "gyromancy:brass_hub", "M": "create:precision_mechanism"})
    craft("reader", 1, ["J", "C", "I"], {"J": shard, "C": "create:andesite_casing", "I": "create:iron_sheet"})
    names = [f"{n}_hub" for n in SIZES] + ["reader"]
    for n in names:
        save_json(DATA + f"/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "gyromancy:" + n}],
                  "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    save_json(ASSETS.replace("assets/gyromancy", "data/minecraft") + "/tags/block/mineable/pickaxe.json",
              {"values": ["gyromancy:singing_stand", "gyromancy:ward_glass", *["gyromancy:" + n for n in names]]})


def main():
    for f in (textures, models, data):
        f()
        print("ok wheels", f.__name__)


if __name__ == "__main__":
    main()
