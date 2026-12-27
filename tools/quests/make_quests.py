"""Writes the FTB Quests chapter that leads from the first lens to six winds in a Heartglass nexus."""
import os, sys, hashlib, json
OUT = sys.argv[1]
G = "gyromancy:"
used = {}
def hid(name):
    h = "%016X" % (int.from_bytes(hashlib.sha256(("gyromancy/" + name).encode()).digest()[:8], "big") >> 1 | 1 << 60)
    assert used.setdefault(h, name) == name
    return h
q = lambda s: json.dumps(s, ensure_ascii=False)
def item(i): return ("item", i)
def deed(d, icon): return ("deed", d, icon)

# name, x, y, needs, tasks, rewards (item, count) or xp levels, look, EN title, EN text, FR title, FR text
Q = [
 ("start", 0, 0, [], [item(G+"grimoire")], [(G+"amethyst_dust", 4)], "gear 1.5",
  "A Borrowed Notebook", ["The notebook belonged to Odile, last of the Measurers. The spells are on top, her journal hangs below the pages.", "Open it whenever you are lost."],
  "Un carnet emprunté", ["Ce carnet appartenait à Odile, dernière des Arpenteurs. Les sorts sont en haut, son journal pend sous les pages.", "Ouvre-le quand tu es perdu."]),
 ("lens", 2, 0, ["start"], [item(G+"current_lens")], [("minecraft:amethyst_shard", 4)], "",
  "Something Turns", ["Make a current lens and hold it. Look through it to bring the lines closer, even through stone."],
  "Quelque chose tourne", ["Fabrique une lentille de courant et garde-la en main. Regarde au travers pour rapprocher les lignes, même derrière la pierre."]),
 ("wind", 4, -1.5, ["lens"], [deed("feel_wind", G+"wind_amethyst")], [(G+"wind_amethyst", 1)], "circle",
  "First Wind", ["Follow a green line over the land, and stand in it. You will run faster."],
  "Premier vent", ["Suis une ligne verte au-dessus des terres, et tiens-toi dedans. Tu courras plus vite."]),
 ("tide", 4, 1.5, ["lens"], [deed("feel_tide", G+"tide_amethyst")], [(G+"tide_amethyst", 1)], "circle",
  "With the Water", ["Tide runs along rivers and coasts. Stand in it when you are hurt."],
  "Au fil de l'eau", ["La Marée suit les rivières et les côtes. Tiens-toi dedans quand tu es blessé."]),
 ("stand", 2, 3.5, ["start"], [item(G+"singing_stand")], [(G+"blank_rune", 2)], "",
  "It Hums", ["A singing stand needs rotation. It joins wands, holds the ring where spells are written, and makes crystals sing."],
  "Il chantonne", ["Un socle chantant a besoin de rotation. Il assemble les baguettes, tient l'anneau où les sorts s'écrivent, et fait chanter les cristaux."]),
 ("wand", 4, 3.5, ["stand"], [item(G+"wand")], [3], "gear 1.5",
  "A Stick with Opinions", ["Put a gear, a handle and a jewel on the stand and turn it clockwise. They screw into one wand."],
  "Un bâton qui a son avis", ["Pose un engrenage, un manche et un joyau sur le socle et fais-le tourner dans le sens horaire. Ils se vissent en une baguette."]),
 ("write", 6, 3.5, ["wand"], [item(G+"rune_chisel")], [(G+"blank_rune", 4)], "",
  "Where, Then What", ["Put the wand on the stand and trace two glyphs in the lights with a chisel: a target, then an effect. Touch, then Break, for a start.", "Then hold the wand and draw a circle with your gaze."],
  "Où, puis quoi", ["Pose la baguette sur le socle et trace deux glyphes dans les lumières avec un ciseau : une cible, puis un effet. Contact puis Brisure, pour commencer.", "Ensuite, prends la baguette et dessine un cercle du regard."]),
 ("rune", 8, 3.5, ["write"], [item(G+"rune")], [(G+"blank_rune", 4)], "",
  "A Good Listener", ["Trace a glyph on a blank rune. Runes go into wands, and onto wheels."],
  "La pierre écoute", ["Trace un glyphe sur une rune vierge. Les runes vont dans les baguettes, et sur les roues."]),
 ("wheel", 10, 3.5, ["rune", "resonance"], [item(G+"reader"), item(G+"andesite_hub")], [(G+"blank_rune", 6), 3], "gear 1.5",
  "The Music Box", ["Put runes on a hub, turn it with a shaft, and place a rune reader in front. Every full turn casts the whole spell.", "Magic, while you do something else."],
  "La boîte à musique", ["Pose des runes sur un moyeu, fais-le tourner avec un arbre, et place un lecteur de runes devant. Chaque tour complet lance tout le sort.", "De la magie, pendant que tu fais autre chose."]),
 ("stone", 8, 5.5, ["rune"], [deed("stone", G+"rune_stamp")], [(G+"blank_rune", 4)], "optional",
  "Paper Was in the Other Coat", ["Find one of the standing stones the Measurers left, and read the middle one."],
  "Le papier était dans l'autre manteau", ["Trouve des pierres dressées laissées par les Arpenteurs, et lis celle du milieu."]),
 ("helm", 12, 5, ["wheel"], [item(G+"helm_reader")], [(G+"blank_rune", 6)], "optional",
  "The Gulls Were Furious", ["Press runes into a spell helm and move it on a contraption or a ship. Everyone aboard shares its spell."],
  "Les mouettes étaient furieuses", ["Presse des runes dans une barre enchantée et déplace-la sur une machine ou un navire. Tout l'équipage partage son sort."]),
 ("bloom", 6, 0, ["wind", "tide"], [item(G+"andesite_coupling")], [("create:andesite_alloy", 8)], "",
  "A Flower That Works", ["A bloom next to a line turns it into rotation. The closer it is, the wider it opens."],
  "Une fleur qui travaille", ["Une corolle près d'une ligne la transforme en rotation. Plus elle est proche, plus elle s'ouvre."]),
 ("resonance", 8, 0, ["bloom"], [item(G+"resonant_andesite")], [(G+"amethyst_dust", 8)], "",
  "Tap It with a Spoon", ["Let a fan blow on andesite alloy through an amethyst block. It starts to ring."],
  "Tape avec une cuillère", ["Laisse un ventilateur souffler sur de l'alliage d'andésite à travers un bloc d'améthyste. Il se met à vibrer."]),
 ("crystal", 8, -2, ["bloom"], [item(G+"resonant_crystal")], [("minecraft:amethyst_shard", 6)], "",
  "First Note", ["Spin an amethyst shard on a singing stand near a line, at 16 RPM."],
  "Première note", ["Fais tourner un éclat d'améthyste sur un socle chantant près d'une ligne, à 16 tr/min."]),
 ("sower", 10, -2, ["resonance", "crystal"], [item(G+"seeder")], [("minecraft:calcite", 8)], "",
  "The Ground Clears Its Throat", ["Point a line at calcite with a geode sower. Three budding amethysts together wake up as a geode, and Deep currents start there."],
  "La terre se racle la gorge", ["Dirige une ligne sur de la calcite avec un semeur de géodes. Trois améthystes bourgeonnantes réunies s'éveillent en géode, et des courants des Profondeurs y naissent."]),
 ("deep", 12, -3, ["sower"], [deed("feel_deep", G+"deep_amethyst")], [(G+"deep_amethyst", 1)], "circle",
  "Under the Stone", ["Stand in a Deep line. It starts at geodes, yours or the world's."],
  "Sous la pierre", ["Tiens-toi dans une ligne des Profondeurs. Elle naît aux géodes, les tiennes ou celles du monde."]),
 ("pylon", 10, 0, ["resonance"], [item(G+"andesite_pylon")], [("create:andesite_alloy", 12)], "",
  "Ask It to Lean", ["Wrench a pylon near a line, then another one. The line bends from the first to the second."],
  "Demande-lui de se pencher", ["Utilise une clé sur un pylône près d'une ligne, puis sur un autre. La ligne se courbe du premier au second."]),
 ("nexus1", 12, 1.5, ["pylon"], [item(G+"andesite_nexus")], [("minecraft:experience_bottle", 6)], "",
  "Warm the House", ["Bring one line within 16 blocks of an andesite nexus. Everyone within 32 blocks feels it."],
  "Réchauffer la maison", ["Amène une ligne à moins de 16 blocs d'un nexus en andésite. Tout le monde le sent à 32 blocs à la ronde."]),
 ("sky", 12, -1, ["pylon"], [deed("feel_sky", G+"sky_amethyst")], [(G+"sky_amethyst", 1)], "circle",
  "Above Everything", ["The Sky lines pass high over the land. Climb, build or fly up to one."],
  "Au-dessus de tout", ["Les lignes du Ciel passent très haut. Grimpe, construis ou vole jusqu'à l'une d'elles."]),
 ("liquid", 14, 0, ["pylon", "sower"], [item(G+"liquid_amethyst_bucket")], [(G+"amethyst_dust", 12)], "",
  "Thunder and Pennies", ["Mix 4 amethyst dust with a bucket of water. A spout pours it on metal sheets, and it feeds readers and charge packs."],
  "Orage et petite monnaie", ["Mélange 4 poussières d'améthyste avec un seau d'eau. Un bec verseur la coule sur les plaques de métal, et elle nourrit lecteurs et sacs de charge."]),
 ("brass", 16, 0, ["liquid"], [item(G+"resonant_brass")], [("create:brass_ingot", 6)], "",
  "The Color of Afternoons", ["Pour liquid amethyst on a brass sheet. Brass opens the second age: longer pylons, better wheels, collars and plates."],
  "La couleur des après-midi", ["Coule de l'améthyste liquide sur une plaque de laiton. Le laiton ouvre le deuxième âge : pylônes plus longs, meilleures roues, colliers et plaques."]),
 ("plate", 16, 2, ["brass"], [item(G+"etched_plate")], [(G+"blank_rune", 6)], "optional",
  "Boots That Know a Spell", ["Write a short spell on an etched plate and fit it to a piece of armor, a tool or a weapon."],
  "Des bottes qui connaissent un sort", ["Écris un sort court sur une plaque gravée et fixe-la sur une armure, un outil ou une arme."]),
 ("collar", 16, -2, ["brass"], [item(G+"brass_collar")], [("create:brass_ingot", 6)], "optional",
  "It Purrs", ["Slip a collar onto one of your Create machines."],
  "Elle ronronne", ["Glisse un collier sur une de tes machines Create."]),
 ("braid", 18, 0, ["brass"], [item(G+"brass_pylon")], [("create:brass_ingot", 6), 3], "gear 1.5",
  "Two Is a Conversation", ["A brass pylon holds two currents. Together they weave a blend with a gift of its own. There are fifteen."],
  "À deux, on discute", ["Un pylône en laiton tient deux courants. Ensemble, ils tissent un mélange qui a son propre don. Il y en a quinze."]),
 ("nexus3", 20, 1.5, ["braid"], [item(G+"brass_nexus")], [("minecraft:experience_bottle", 10)], "",
  "The Garden Does What It Wants", ["Three currents, 64 blocks around."],
  "Le jardin fait ce qu'il veut", ["Trois courants, 64 blocs à la ronde."]),
 ("spring", 20, -1.5, ["braid"], [item(G+"wellspring_core")], [("create:shaft", 16)], "",
  "Count Your Fingers", ["Set a Wellspring core and its vanes on a mechanical bearing and spin it. It makes a line where there was none."],
  "Compte tes doigts", ["Pose un cœur de Source et ses pales sur un roulement mécanique et fais tourner. Il crée une ligne là où il n'y en avait pas."]),
 ("ember", 22, -3, ["spring"], [deed("feel_ember", G+"ember_amethyst")], [(G+"ember_amethyst", 1)], "circle",
  "Eleven Went Down", ["Go to the Nether and stand in an Ember line. Something else likes them too."],
  "Onze sont descendus", ["Va dans le Nether et tiens-toi dans une ligne de Braise. Quelque chose d'autre les aime aussi."]),
 ("mechanism", 22, 1.5, ["nexus3"], [item(G+"resonant_mechanism")], [("create:precision_mechanism", 1)], "",
  "Forty Parts, One Is Patience", ["Build it on an assembly line, from a precision mechanism."],
  "Quarante pièces, dont la patience", ["Fabrique-le sur une chaîne d'assemblage, à partir d'un mécanisme de précision."]),
 ("portal", 24, -1.5, ["ember", "mechanism"], [item(G+"portal_pylon")], [(G+"amethyst_dust", 16), 5], "gear 1.5",
  "Homesick Lines", ["Two portal pylons carry a line from one world to the other. Bring Ember home."],
  "Des lignes qui ont le mal du pays", ["Deux pylônes de portail font passer une ligne d'un monde à l'autre. Ramène la Braise chez toi."]),
 ("void", 26, -3, ["portal"], [deed("feel_void", G+"void_amethyst")], [(G+"void_amethyst", 1)], "circle",
  "A Very Tidy Room", ["The last wind crosses the End. Stand in it."],
  "Une pièce trop bien rangée", ["Le dernier vent traverse l'End. Tiens-toi dedans."]),
 ("spirit", 26, 1, ["portal"], [item(G+"spirit_crystal")], [(G+"radiant_crystal", 1)], "",
  "Leave the Door Open", ["Seal a spell in a spirit crystal, then set it free. It will look for work by itself."],
  "Laisse la porte ouverte", ["Scelle un sort dans un cristal d'esprit, puis libère-le. Il cherchera du travail tout seul."]),
 ("sturdy", 28, -1.5, ["void"], [item(G+"sturdy_pylon")], [("create:sturdy_sheet", 2)], "",
  "Drawn for the Great Wheel", ["A sturdy pylon holds all six currents in one braid, and reaches 512 blocks."],
  "Dessiné pour la grande roue", ["Un pylône robuste tient les six courants dans une seule tresse, et porte à 512 blocs."]),
 ("beacon", 28, 1, ["spirit"], [deed("beacon", G+"sky_beacon")], [("minecraft:golden_carrot", 8)], "",
  "Bring a Coat", ["Find a sky pylon on its little island, far above the land, and touch it. Its lights show where to go next."],
  "Prends un manteau", ["Trouve un pylône céleste sur sa petite île, très haut au-dessus des terres, et touche-le. Ses lumières montrent où aller."]),
 ("keeper", 30, 0, ["beacon", "sturdy"], [deed("keeper", G+"keeper_halo")], [(G+"radiant_crystal", 2), 5], "hexagon 2",
  "The Wheel That Reads Itself", ["Climb to the Confluence and face the Keeper. It drinks your charge, so stay close to a line.", "When it stands still, you choose."],
  "La roue qui se lit elle-même", ["Monte à la Confluence et affronte le Gardien. Il boit ta charge : reste près d'une ligne.", "Quand il s'immobilise, c'est toi qui choisis."]),
 ("heartglass", 32, 0, ["keeper"], [item(G+"heartglass")], [5], "",
  "Warm on One Side", ["What is left in the middle of a wheel that learned to stop."],
  "Tiède d'un côté", ["Ce qui reste au milieu d'une roue qui a appris à s'arrêter."]),
 ("nexus6", 34, 0, ["heartglass"], [item(G+"nexus_core")], [(G+"radiant_crystal", 1)], "",
  "It Fits on a Table", ["Make a Heartglass nexus, and give it a good place."],
  "Il tient sur une table", ["Fabrique un nexus de Verrecœur, et trouve-lui une belle place."]),
 ("six", 36.5, 0, ["nexus6"], [deed("unison", G+"nexus_core")], [("minecraft:firework_rocket", 16), 10], "hexagon 2.5",
  "Six Winds", ["Bring Wind, Tide, Deep, Sky, Ember and Void to your nexus.", "Then open the journal at its last page."],
  "Six vents", ["Amène le Vent, la Marée, les Profondeurs, le Ciel, la Braise et le Vide à ton nexus.", "Puis ouvre le journal à sa dernière page."]),
]
names = {r[0] for r in Q}
CH, GR = hid("chapter"), hid("group")
en = {f"chapter_group.{GR}.title": "Create: Gyromancy", f"chapter.{CH}.title": "The Six Winds"}
fr = {f"chapter_group.{GR}.title": "Create: Gyromancy", f"chapter.{CH}.title": "Les six vents"}
quests = []
for n, x, y, needs, tasks, rewards, look, te, de, tf, df in Q:
    assert set(needs) <= names, n
    i = hid(n)
    en[f"quest.{i}.title"], fr[f"quest.{i}.title"] = te, tf
    en[f"quest.{i}.quest_desc"], fr[f"quest.{i}.quest_desc"] = de, df
    o = ["\t\t{"]
    if needs: o.append("\t\t\tdependencies: [" + ", ".join(q(hid(d)) for d in needs) + "]")
    o.append(f"\t\t\tid: {q(i)}")
    icon = next((t[2] for t in tasks if t[0] == "deed"), None)
    if icon: o.append(f"\t\t\ticon: {{ id: {q(icon)} }}")
    if look == "optional": o.append("\t\t\toptional: true")
    o.append("\t\t\trewards: [")
    for k, r in enumerate(rewards):
        o.append("\t\t\t\t{")
        if isinstance(r, tuple):
            o += [f"\t\t\t\t\tcount: {r[1]}", f"\t\t\t\t\tid: {q(hid(f'{n}/r{k}'))}", f"\t\t\t\t\titem: {{ count: 1, id: {q(r[0])} }}", '\t\t\t\t\ttype: "item"']
        else:
            o += [f"\t\t\t\t\tid: {q(hid(f'{n}/r{k}'))}", '\t\t\t\t\ttype: "xp_levels"', f"\t\t\t\t\txp_levels: {r}"]
        o.append("\t\t\t\t}")
    o.append("\t\t\t]")
    shape, _, size = look.partition(" ")
    if shape == "optional": shape, size = "diamond", ""
    if shape: o.append(f"\t\t\tshape: {q(shape)}")
    if size: o.append(f"\t\t\tsize: {float(size)}d")
    o.append("\t\t\ttasks: [")
    for k, t in enumerate(tasks):
        tid = hid(f"{n}/t{k}")
        o.append("\t\t\t\t{")
        if t[0] == "item":
            o += [f"\t\t\t\t\tid: {q(tid)}", f"\t\t\t\t\titem: {{ count: 1, id: {q(t[1])} }}", '\t\t\t\t\ttype: "item"']
        else:
            o += [f"\t\t\t\t\tadvancement: {q('gyromancy:deeds/' + t[1])}", '\t\t\t\t\tcriterion: ""', f"\t\t\t\t\ticon: {{ id: {q(t[2])} }}", f"\t\t\t\t\tid: {q(tid)}", '\t\t\t\t\ttype: "advancement"']
            en[f"task.{tid}.title"], fr[f"task.{tid}.title"] = te, tf
        o.append("\t\t\t\t}")
    o += ["\t\t\t]", f"\t\t\tx: {float(x)}d", f"\t\t\ty: {float(y)}d", "\t\t}"]
    quests.append("\n".join(o))
def w(p, s):
    p = os.path.join(OUT, p); os.makedirs(os.path.dirname(p), exist_ok=True); open(p, "w").write(s)
w("chapters/the_six_winds.snbt", "{\n" + f'\tautofocus_id: {q(hid("start"))}\n\tdefault_hide_dependency_lines: false\n\tdefault_quest_shape: ""\n\tfilename: "the_six_winds"\n\tgroup: {q(GR)}\n\ticon: {{ id: "gyromancy:nexus_core" }}\n\tid: {q(CH)}\n\timages: [ ]\n\torder_index: 0\n\tquest_links: [ ]\n\tquests: [\n' + "\n".join(quests) + "\n\t]\n}\n")
w("chapter_groups.snbt", "{\n\tchapter_groups: [\n\t\t{ id: " + q(GR) + " }\n\t]\n}\n")
w("data.snbt", """{
	default_autoclaim_rewards: "disabled"
	default_consume_items: false
	default_quest_disable_jei: false
	default_quest_shape: "circle"
	default_reward_team: false
	detection_delay: 20
	disable_gui: false
	drop_book_on_death: false
	drop_loot_crates: false
	emergency_items_cooldown: 300
	fallback_locale: "en_us"
	grid_scale: 0.5d
	hide_excluded_quests: false
	lock_message: ""
	loot_crate_no_drop: {
		boss: 0
		monster: 600
		passive: 4000
	}
	pause_game: false
	progression_mode: "linear"
	show_lock_icons: false
	verify_on_load: false
	version: 13
}
""")
for name, d in (("en_us", en), ("fr_fr", fr)):
    w(f"lang/{name}.snbt", "{\n" + "\n".join(f"\t{k}: " + (q(v) if isinstance(v, str) else "[" + (q(v[0]) if len(v) == 1 else "\n" + "\n".join("\t\t" + q(l) for l in "\n\n".join(v).split("\n") if 1) + "\n\t") + "]") for k, v in sorted(d.items())) + "\n}\n")
# Everything named must exist.
lang = json.load(open("/home/claude/work/g/src/main/resources/assets/gyromancy/lang/en_us.json"))
for r in Q:
    for i in [t[1] if t[0] == "item" else t[2] for t in r[4]] + [x[0] for x in r[5] if isinstance(x, tuple)]:
        ns, p = i.split(":")
        assert ns != "gyromancy" or f"item.{ns}.{p}" in lang or f"block.{ns}.{p}" in lang, i
    for t in r[4]:
        assert t[0] == "item" or os.path.exists(f"/home/claude/work/g/src/main/resources/data/gyromancy/advancement/deeds/{t[1]}.json"), t
print(len(Q), "quests")
