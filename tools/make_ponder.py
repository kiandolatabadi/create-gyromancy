"""The little stages of the Ponder scenes, written as structure files, and everything that is said on them."""
import gzip, struct
from pixel import ASSETS, path

G = "gyromancy:"


# ------------------------------------------------------------------ a tiny NBT writer

def text(s):
    b = s.encode()
    return struct.pack(">H", len(b)) + b


def tag(v):
    if isinstance(v, bool):
        return 1, struct.pack(">b", v)
    if isinstance(v, int):
        return 3, struct.pack(">i", v)
    if isinstance(v, float):
        return 5, struct.pack(">f", v)
    if isinstance(v, str):
        return 8, text(v)
    if isinstance(v, dict):
        out = b""
        for k, x in v.items():
            t, b = tag(x)
            out += struct.pack(">b", t) + text(k) + b
        return 10, out + b"\0"
    items = [tag(x) for x in v]
    return 9, struct.pack(">bi", items[0][0] if items else 10, len(items)) + b"".join(b for _, b in items)


def stage(name, size, blocks, height=6):
    """blocks: {(x, y, z): "id" or "id[a=b,c=d]"}. The checkered floor comes by itself."""
    all_ = {(x, 0, z): "minecraft:polished_deepslate" if (x + z) % 2 else "minecraft:deepslate_tiles" for x in range(size) for z in range(size)}
    all_.update(blocks)
    palette, list_ = [], []
    for pos, b in sorted(all_.items(), key=lambda e: (e[0][1], e[0])):
        if b not in palette:
            palette.append(b)
        list_.append({"pos": list(pos), "state": palette.index(b)})

    def state(b):
        n, _, p = b.partition("[")
        s = {"Name": n}
        if p:
            s["Properties"] = dict(x.split("=") for x in p[:-1].split(","))
        return s
    _, body = tag({"DataVersion": 3955, "size": [size, height, size], "palette": [state(b) for b in palette], "blocks": list_, "entities": []})
    with gzip.GzipFile(path(ASSETS + f"/ponder/{name}.nbt"), "wb", mtime=0) as f:
        f.write(b"\x0a\0\0" + body)


COG, BIG = "create:cogwheel[axis=%s,waterlogged=false]", "create:large_cogwheel[axis=%s,waterlogged=false]"
SHAFT = "create:shaft[axis=%s,waterlogged=false]"
ANDESITE = "create:andesite_casing"


def stages():
    stage("stand", 5, {(2, 1, 2): COG % "y", (3, 1, 3): BIG % "y", (2, 2, 2): G + "singing_stand", (1, 1, 2): ANDESITE, (2, 1, 1): ANDESITE, (0, 1, 3): G + "andesite_pylon[blaze=none]"})
    stage("wheel", 5, {(2, 3, 2): G + "andesite_hub[axis=z]", (2, 3, 3): SHAFT % "z", (2, 3, 4): COG % "z", (2, 1, 3): ANDESITE, (2, 2, 3): ANDESITE, (2, 5, 2): G + "reader[facing=up]", (4, 1, 1): "minecraft:chest[facing=north,type=single,waterlogged=false]"}, 7)
    stage("coupling", 7, {(1, 1, 5): G + "andesite_pylon[blaze=none]", (6, 1, 0): G + "andesite_pylon[blaze=none]", (3, 1, 2): G + "andesite_coupling[facing=east,sending=false]", (4, 1, 2): SHAFT % "x", (5, 1, 2): COG % "x"})
    stage("copper", 9, {(0, 1, 7): G + "andesite_pylon[blaze=none]", (8, 1, 1): G + "andesite_pylon[blaze=none]", (2, 1, 5): G + "copper_coupling[facing=south,sending=true]", (2, 1, 6): SHAFT % "z", (2, 1, 7): "create:hand_crank[facing=south]",
                        (6, 1, 3): G + "copper_coupling[facing=south,sending=false]", (6, 1, 4): SHAFT % "z", (6, 1, 5): COG % "z"})
    stage("pylon", 9, {(1, 1, 7): G + "andesite_pylon[blaze=none]", (4, 1, 2): G + "andesite_pylon[blaze=none]", (7, 1, 6): G + "andesite_pylon[blaze=none]"})
    stage("blend", 7, {(1, 1, 5): G + "andesite_pylon[blaze=none]", (5, 1, 5): G + "andesite_pylon[blaze=none]", (3, 1, 2): G + "brass_pylon[blaze=none]", (3, 2, 2): "create:basin[facing=down]"})
    stage("portal", 7, {(1, 1, 5): G + "andesite_pylon[blaze=none]", (3, 1, 3): G + "portal_pylon[blaze=none]", (5, 1, 1): G + "ward_stone"})
    vanes = {(x, 2, z): G + "copper_vane" for x, z in ((1, 3), (2, 3), (4, 3), (5, 3), (3, 1), (3, 2), (3, 4), (3, 5))}
    stage("wellspring", 7, {(3, 1, 3): "create:mechanical_bearing[facing=up]", (3, 2, 3): G + "wellspring_core[kind=tide]", **vanes, (6, 1, 3): G + "andesite_pylon[blaze=none]", (3, 5, 3): G + "brass_pylon[blaze=none]"})
    stage("seeder", 5, {(0, 1, 2): G + "andesite_pylon[blaze=none]", (1, 1, 2): G + "seeder[facing=east]", (2, 1, 2): "minecraft:calcite", (3, 1, 2): "minecraft:calcite", (4, 1, 2): "minecraft:calcite"})
    stage("resonate", 5, {(0, 1, 2): "create:encased_fan[facing=east]", (0, 1, 3): SHAFT % "z", (1, 1, 2): "minecraft:amethyst_block", (3, 1, 2): "create:depot[waterlogged=false]"})
    farm = {}
    for x in range(7):
        for z in range(7):
            if (x < 2 or x > 4) and 0 < z < 6:
                farm[x, 1, z], farm[x, 2, z] = "minecraft:farmland[moisture=7]", f"minecraft:wheat[age={(x * 3 + z * 5) % 5}]"
    stage("lantern", 7, {(3, 1, 3): G + "spirit_lantern", (3, 1, 6): G + "andesite_pylon[blaze=none]", **farm})
    ship = {(x, 2, z): "minecraft:spruce_planks" for x in range(1, 6) for z in range(2, 5)}
    stage("helm", 7, {**ship, (2, 3, 3): G + "helm_reader[facing=west,sunwise=true]", (4, 3, 2): "create:brass_casing", (4, 3, 4): "minecraft:barrel[facing=up,open=false]"})
    around = [(4, 1, 0), (8, 1, 2), (8, 1, 6), (4, 1, 8), (0, 1, 6), (0, 1, 2)]
    stage("nexus", 9, {(4, 1, 4): G + "nexus_core", **{p: G + "sturdy_pylon[blaze=none]" for p in around}})
    stage("cast", 5, {(3, 1, 1): "minecraft:hay_block[axis=y]", (3, 2, 1): "minecraft:target[power=0]"})
    stage("plate", 5, {(2, 1, 2): "minecraft:smithing_table"})
    stage("collar", 5, {(2, 1, 2): COG % "y", (2, 2, 2): "create:millstone", (3, 1, 3): BIG % "y"})


# scene | header EN | header FR, then one line per sentence, in the order of the scene.
WORDS = """
# stand_assemble|Building a wand|Assembler une baguette
A wand is a central gear with a handle on one side and a jewel on the other|Une baguette, c'est un engrenage central avec un manche d'un côté et un joyau de l'autre
Set the three parts on the singing stand, the gear first|Pose les trois pièces sur le socle chantant, l'engrenage d'abord
Turned clockwise, seen from above, they screw together|Dans le sens horaire, vu d'en haut, elles se vissent
Take the finished wand with an empty hand. A hand crank below the stand is enough|Prends la baguette finie à main nue. Une manivelle sous le socle suffit
To swap a part, sneak and touch the stand, then turn it the other way. The spells stay in the gear|Pour changer une pièce, touche le socle accroupi, puis tourne dans l'autre sens. Les sorts restent dans l'engrenage
# stand_write|Writing spells|Écrire les sorts
A whole wand on a singing stand unfolds its ring|Une baguette entière sur un socle chantant déploie son anneau
With a rune chisel, hold the button and trace a glyph through the lights with your gaze|Avec un ciseau à runes, garde le bouton enfoncé et trace un glyphe dans les lumières avec ton regard
A spell reads like a sentence. First where, then what: Touch, Bolt, Flame|Un sort se lit comme une phrase. D'abord où, puis quoi : Contact, Trait, Flamme
In the wrong order, the glyph that makes no sense turns red. Look at the ring to know why|Dans le désordre, le glyphe qui ne veut rien dire devient rouge. Regarde l'anneau pour savoir pourquoi
Pressing a rune on a slot writes its glyph too, and the rune is not used up. A setting such as Longer changes the glyph before it|Presser une rune sur une case écrit aussi son glyphe, et la rune n'est pas consommée. Un réglage comme Durée change le glyphe qui le précède
Turn the stand the other way to see the second ring, for circles drawn the other way|Tourne le socle dans l'autre sens pour voir le second anneau, celui des cercles dessinés dans l'autre sens
Blank runes, stamps, plates and spirit crystals are written the same way|Les runes vierges, tampons, plaques et cristaux d'esprit s'écrivent de la même façon
# stand_sing|Making crystals sing|Faire chanter les cristaux
Crystals sing when they spin at their own note, close to a line|Les cristaux chantent quand ils tournent à leur propre note, près d'une ligne
An amethyst shard sings at 16 RPM and becomes a resonant crystal|Un éclat d'améthyste chante à 16 tr/min et devient un cristal résonant
A resonant crystal sings at 48 RPM and becomes radiant|Un cristal résonant chante à 48 tr/min et devient radieux
Above a Sky line, 16, then 48, then 96 RPM make it sovereign|Au-dessus d'une ligne du ciel, 16, puis 48, puis 96 tr/min le rendent souverain
At any other speed a crystal only fills with charge|À toute autre vitesse, un cristal ne fait que se recharger
# wheel_build|Building a spell wheel|Construire une roue à sorts
A hub turns on a shaft. Runes are set around it, starting after the gap|Un moyeu tourne sur un arbre. Les runes se posent autour, en partant de l'encoche
They follow the same rules as a wand: a target first, then an effect|Elles suivent les mêmes règles qu'une baguette : une cible d'abord, puis un effet
A reader within 3 blocks casts one spell for each full turn|Un lecteur à moins de 3 blocs lance un sort à chaque tour complet
Faster wheels cast more often. The reader needs charge: a line, shards or liquid amethyst|Une roue plus rapide lance plus souvent. Le lecteur a besoin de charge : une ligne, des éclats ou de l'améthyste liquide
# wheel_turn|Aiming a wheel|Viser avec une roue
A wheel casts the same spell whichever way it turns|Une roue lance le même sort, quel que soit son sens
Touch is what stands in front of the reader|Contact, c'est ce qui est devant le lecteur
Self is the reader itself: Self and Area reach everything around it|Soi, c'est le lecteur lui-même : Soi et Zone touchent tout ce qui l'entoure
A chest beside the reader receives what its spells collect|Un coffre à côté du lecteur reçoit ce que ses sorts récoltent
# coupling|Rotation from a line|De la rotation tirée d'une ligne
Currents run through the land, and nobody sees them without a current lens. Pylons make them visible to all|Les courants traversent la terre, et personne ne les voit sans lentille de courant. Les pylônes les rendent visibles à tous
A bloom wakes within 5 blocks of a line, drinks from it and turns it into rotation|Une corolle s'éveille à moins de 5 blocs d'une ligne, la boit et en tire de la rotation
Each current has its own speed. The closer the bloom, the wider it opens, and the more stress it carries|Chaque courant a sa vitesse. Plus la corolle est proche, plus elle s'ouvre, et plus elle porte de stress
With a colored amethyst in its heart, it drinks only that current, even from a braid|Avec une améthyste colorée au cœur, elle ne boit que ce courant, même dans une tresse
# copper_coupling|Rotation without shafts|De la rotation sans arbres
Copper blooms can also pour rotation into a line|Les corolles en cuivre peuvent aussi verser de la rotation dans une ligne
Use a wrench on the flower to switch between taking and pouring|Une clé sur la fleur passe de prendre à verser
Every copper bloom on the same line receives it, however far away. A little is lost on the way|Chaque corolle en cuivre de la même ligne la reçoit, même très loin. Un peu se perd en route
# pylon|Bending a line|Dévier une ligne
A pylon catches the line that runs within 6 blocks|Un pylône attrape la ligne qui passe à moins de 6 blocs
Wrench it, then wrench the next pylon: the current follows|Clé dessus, puis clé sur le pylône suivant : le courant suit
Andesite reaches 32 blocks, brass 128 and sturdy 512|L'andésite porte à 32 blocs, le laiton à 128 et le robuste à 512
Near a pylon, wands refill and everything that needs a line works|Près d'un pylône, les baguettes se rechargent et tout ce qui a besoin d'une ligne fonctionne
# blend|Braiding currents|Tresser les courants
A brass pylon holds two currents at once, a sturdy one up to six. They leave together, and their strength adds up|Un pylône en laiton tient deux courants à la fois, un robuste jusqu'à six. Ils repartent ensemble, et leur force s'additionne
Ember heats basins, boilers and furnaces within 5 blocks of its pylon. With Tide, it makes Steam, which superheats them|La Braise chauffe bassins, chaudières et fours à 5 blocs de son pylône. Avec la Marée, elle fait la Vapeur, qui les surchauffe
Two currents always weave a blend with a gift of its own. There are fifteen of them, all in the grimoire|Deux courants tissent toujours un croisement avec son propre don. Il y en a quinze, tous dans le grimoire
# portal|Currents from other worlds|Les courants des autres mondes
Link two portal pylons with a wrench, one in each world|Relie deux pylônes de portail avec une clé, un dans chaque monde
A ward stone keeps the land as it is, 24 blocks around: no current changes anything there|Une pierre de garde garde la terre telle quelle, à 24 blocs : aucun courant n'y change rien
Ember from the Nether and Void from the End are the strongest currents. They are safe to bring home|La Braise du Nether et le Vide de l'End sont les courants les plus forts. Tu peux les ramener sans danger
# wellspring|Making your own line|Créer sa propre ligne
Set a Wellspring core on a mechanical bearing and surround it with vanes|Pose un cœur de Source sur un palier mécanique et entoure-le de pales
While it spins, it pours out a line along its axis|Tant qu'il tourne, il verse une ligne le long de son axe
Wider vanes make the line faster, better metals make it stronger|Des pales plus larges rendent la ligne plus rapide, de meilleurs métaux la rendent plus forte
Colored amethyst sets which current it is. Pylons can carry it anywhere|L'améthyste colorée choisit le courant. Les pylônes peuvent l'emmener partout
# seeder|Growing amethyst|Faire pousser l'améthyste
Near a line, a geode sower turns up to 3 blocks of calcite in front of it into budding amethyst|Près d'une ligne, un semeur de géodes change jusqu'à 3 blocs de calcite devant lui en améthyste bourgeonnante
Then it keeps pointing at them, and the crystals grow much faster|Ensuite il continue de les viser, et les cristaux poussent bien plus vite
Three together wake up as a geode: Deep currents start there, wherever you are|Trois réunies s'éveillent en géode : des courants des Profondeurs en partent, où que tu sois
Clusters grown near a line also give a shard of its color|Les amas qui poussent près d'une ligne donnent aussi un éclat de sa couleur
# resonate|Resonating|Faire résonner
Air blown through amethyst makes items resonate|L'air soufflé à travers l'améthyste fait résonner les objets
Andesite alloy becomes resonant andesite, a book becomes a grimoire, a smooth stone slab becomes a blank rune|L'alliage d'andésite devient de l'andésite résonante, un livre un grimoire, une dalle de pierre lisse une rune vierge
Copper and brass need more: fill the sheets with liquid amethyst at a spout|Le cuivre et le laiton demandent plus : remplis les plaques d'améthyste liquide sous un bec verseur
# lantern|Living spells|Les sorts vivants
Spirit crystals carry a spell, written on a singing stand|Les cristaux d'esprit portent un sort, écrit sur un socle chantant
In a spirit lantern they wake up, look for work and cast it there|Dans une lanterne aux esprits, ils s'éveillent, cherchent du travail et lancent leur sort là-bas
A line or amethyst shards feed them. A wrench sets how far they go|Une ligne ou des éclats d'améthyste les nourrissent. Une clé règle jusqu'où ils vont
# helm|Magic aboard|La magie à bord
A spell helm carries its own runes, up to 12|Une barre enchantée porte ses propres runes, jusqu'à 12
While its contraption moves, it casts them again and again|Tant que sa structure bouge, il les lance encore et encore
Self is everyone aboard. It drinks from lines on the way, or takes shards from the chests on board|Soi, c'est tout l'équipage. Il boit aux lignes croisées, ou prend des éclats dans les coffres à bord
# nexus|The nexus|Le nexus
Bring lines within 16 blocks of a nexus. It spreads what they do to you, your spells and the land|Amène des lignes à moins de 16 blocs d'un nexus. Il répand ce qu'elles font à toi, à tes sorts et à la terre
Andesite takes one current and reaches 32 blocks, brass three and 64, Heartglass six and 96|L'andésite accueille un courant et porte à 32 blocs, le laiton trois et 64, le Verrecœur six et 96
With all six you fly, a touch clears the sky or calls a storm, and a sovereign crystal grows into Heartglass|Avec les six, tu voles, un toucher dégage le ciel ou appelle l'orage, et un cristal souverain y devient du Verrecœur
# cast|Casting with a wand|Lancer avec une baguette
Hold use and draw a circle with the mouse. That is all|Garde le bouton d'utilisation enfoncé et dessine un cercle à la souris. C'est tout
A wand has two rings: one for circles to the right, one for circles to the left. The rounder the circle, the stronger the spell|Une baguette a deux anneaux : un pour les cercles vers la droite, un pour les cercles vers la gauche. Plus le cercle est rond, plus le sort est fort
A ring can hold several spells. Each circle casts the next one|Un anneau peut contenir plusieurs sorts. Chaque cercle lance le suivant
A failed spell costs nothing, and it tells you what went wrong|Un sort raté ne coûte rien, et il t'explique ce qui n'allait pas
# plate|Gear that casts by itself|L'équipement qui lance tout seul
Write a ring on a plate at a singing stand. Self is whoever wears it, Touch is whoever attacks|Écris un anneau sur une plaque au socle chantant. Soi, c'est celui qui la porte, Contact, c'est l'agresseur
Use the plate in your hand to choose when it casts: when hit, when falling, on a kill...|Utilise la plaque en main pour choisir quand elle lance : quand on te frappe, quand tu tombes, quand tu tues...
Then fix it on any armor or tool at a smithing table, with amethyst dust|Fixe-la ensuite sur n'importe quelle armure ou outil à une table de forgeron, avec de la poussière d'améthyste
# collar|Machine collars|Les colliers de machine
A collar slips onto any Create machine and makes it work faster|Un collier s'enfile sur n'importe quelle machine de Create et la fait travailler plus vite
Brass doubles its speed, precision triples it, and sturdy makes it four times as fast for a quarter of the stress|Le laiton double sa vitesse, la précision la triple, et le robuste la quadruple pour un quart du stress
"""


def words(en, fr):
    scene, n = None, 0
    for line in WORDS.strip().splitlines():
        if line.startswith("# "):
            scene, a, b = line[2:].split("|")
            en[f"gyromancy.ponder.{scene}.header"], fr[f"gyromancy.ponder.{scene}.header"] = a, b
            n = 0
        else:
            n += 1
            a, b = line.split("|")
            en[f"gyromancy.ponder.{scene}.text_{n}"], fr[f"gyromancy.ponder.{scene}.text_{n}"] = a, b
    for k, a, b in (("gyromancy", "Gyromancy", "Gyromancy"), ("currents", "Currents", "Les courants")):
        en[f"gyromancy.ponder.tag.{k}"], fr[f"gyromancy.ponder.tag.{k}"] = a, b
    en["gyromancy.ponder.tag.gyromancy.description"], fr["gyromancy.ponder.tag.gyromancy.description"] = "Wands, runes, spell wheels and everything that casts", "Baguettes, runes, roues à sorts et tout ce qui lance"
    en["gyromancy.ponder.tag.currents.description"], fr["gyromancy.ponder.tag.currents.description"] = "Finding, bending, crossing and making lines", "Trouver, dévier, croiser et créer des lignes"


def main():
    stages()
    print("ok ponder")


if __name__ == "__main__":
    main()
