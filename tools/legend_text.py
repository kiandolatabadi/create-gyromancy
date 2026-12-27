"""Infused spells and Legends: names, hints, what they do. English, then French."""
# id: name EN, name FR, hint EN, hint FR, what EN, what FR
SPELLS = {
"fire_bolt": ("Fire Bolt", "Trait de feu", "Give the arrow what the bucket carried.", "Donne à la flèche ce que portait le seau.",
  "4 damage and 2 seconds of fire. It bursts where it lands: whoever stands beside takes 2 and burns too. Lights and melts blocks.", "4 dégâts et 2 secondes de feu. Il éclate où il se plante : qui se tient à côté perd 2 et brûle aussi. Allume et fait fondre les blocs."),
"ice_shard": ("Ice Shard", "Éclat de glace", "Cold things break when they arrive.", "Les choses froides se brisent en arrivant.",
  "4 damage and a slow step for 3 seconds. The shard breaks, and its splinters strike 3 more creatures within 5 blocks for 2. Freezes water.", "4 dégâts et un pas lent pendant 3 secondes. L'éclat se brise, et ses échardes frappent 3 créatures de plus à 5 blocs, pour 2. Gèle l'eau."),
"blink_bolt": ("Blink Bolt", "Trait passeur", "Throw the purple door ahead of you.", "Lance la porte violette devant toi.", "You arrive where the bolt lands.", "Tu arrives là où le trait se plante."),
"hookshot": ("Hookshot", "Grappin", "What if the fishing line went the other way?", "Et si la ligne de pêche tirait dans l'autre sens ?",
  "Hit a block, and the chain reels you in, however high. Sneak to let go. Hit a creature, and it comes to you.", "Touche un bloc, et la chaîne te hisse jusqu'à lui, si haut soit-il. Accroupis-toi pour lâcher. Touche une créature, et elle vient à toi."),
"drill_bolt": ("Drill Bolt", "Trait foreur", "An arrow that doesn't stop at the grey skin.", "Une flèche que la peau grise n'arrête pas.",
  "Bores a tunnel 3 wide and 8 deep where it lands. Stronger goes deeper, and through harder stone. 4 extra damage to creatures.", "Fore un tunnel large de 3 et profond de 8 là où il se plante. Force creuse plus loin, et dans une pierre plus dure. 4 dégâts de plus aux créatures."),
"cannonball": ("Cannonball", "Boulet", "The heavy hand can be thrown.", "La main lourde peut se lancer.",
  "Heavy: it falls as it flies. 6 damage to everyone within 3.6 blocks, thrown into the air. Crushes the stone under it one step finer.", "Lourd : il tombe en volant. 6 dégâts à tous à 3,6 blocs, projetés en l'air. Broie d'un cran la pierre sous lui."),
"fire_beam": ("Fire Beam", "Rayon ardent", "A ray warm enough to cook.", "Un rayon assez chaud pour cuisiner.", "2 damage and a second of fire. Smelts the items lying where it ends.", "2 dégâts et une seconde de feu. Cuit les objets posés là où il finit."),
"arc_beam": ("Arc Beam", "Arc électrique", "Lightning, but polite: in a straight line.", "La foudre, mais polie : en ligne droite.", "2 damage, and the spark jumps to one more enemy for 2.", "2 dégâts, et l'étincelle saute sur un ennemi de plus, pour 2."),
"portal": ("Portal", "Portail", "Where the ray begins and where it ends could be the same place.", "Là où le rayon commence et là où il finit pourraient être le même endroit.",
  "Two openings, in front of you and at the end of the beam, for 10 seconds. Everything can walk through, both ways.", "Deux ouvertures, devant toi et au bout du rayon, pendant 10 secondes. Tout peut les traverser, dans les deux sens."),
"updraft": ("Updraft", "Courant d'air", "Let the breeze follow the ray.", "Laisse la brise suivre le rayon.", "A stream of air along the beam for 10 seconds. Whoever enters is carried to its end and lands softly.", "Un courant d'air le long du rayon pendant 10 secondes. Qui y entre est porté jusqu'au bout et se pose en douceur."),
"siphon": ("Siphon", "Siphon", "Care can flow the wrong way.", "Le soin peut couler à l'envers.", "2 damage, then 4 more that come back to you: you heal more than half of it.", "2 dégâts, puis 4 de plus qui te reviennent : tu en guéris plus de la moitié."),
"ice_bridge": ("Ice Bridge", "Pont de glace", "Walk along your own ray.", "Marche le long de ton propre rayon.", "A bridge 3 wide grows from your feet to where the beam ends, up to 64 blocks, also uphill. It holds about 18 seconds.", "Un pont large de 3 pousse de tes pieds jusqu'au bout du rayon, 64 blocs au plus, même en montée. Il tient environ 18 secondes."),
"ward_orbit": ("Guarding Lights", "Lumières gardiennes", "Three lights can turn arrows away.", "Trois lumières peuvent détourner des flèches.", "The lights send arrows back.", "Les lumières renvoient les flèches."),
"magnet": ("Magnet", "Aimant", "Let the small mouth turn around you.", "Laisse la petite bouche tourner autour de toi.", "Items and experience around come to you.", "Les objets et l'expérience alentour viennent à toi."),
"guardians": ("Guardian Lights", "Lumières chasseuses", "Give your lights the eye that flies.", "Donne à tes lumières l'œil qui vole.", "When an enemy comes near, a light leaves the circle and dives at it for 7.", "Quand un ennemi approche, une lumière quitte le cercle et fonce sur lui, pour 7."),
"saw_ring": ("Saw Ring", "Anneau de scies", "Teeth, going round and round.", "Des dents qui tournent, qui tournent.", "Three saws eat every block around you as you walk, from the feet up. Good through hills.", "Trois scies mangent tous les blocs autour de toi quand tu marches, à partir des pieds. Parfait dans les collines."),
"frost_step": ("Frost Step", "Pas de givre", "Cold around you, and the sea will carry you.", "Du froid autour de toi, et la mer te portera.", "Water freezes under your feet, and lava holds for 5 seconds. Fire doesn't hurt you.", "L'eau gèle sous tes pieds, et la lave te porte 5 secondes. Le feu ne te blesse pas."),
"living_ring": ("Living Ring", "Anneau vivant", "Walk through a field with spring at your heels.", "Traverse un champ, le printemps sur les talons.", "Crops and saplings within 4 blocks grow as you pass.", "Cultures et pousses à 4 blocs grandissent sur ton passage."),
}
# id: name EN, FR, feat EN, FR (before it is earned), riddle EN, FR (the two missing glyphs), what EN, FR
LEGENDS = {
"skyfall": ("Skyfall", "Chute du ciel", "Fall a hundred blocks, and get up.", "Tombe de cent blocs, et relève-toi.",
  "You came down hard. Something bigger can: it would land with a blast, and burn all the way.", "Tu es tombé fort. Plus gros que toi le peut aussi : ça finirait en souffle, et brûlerait tout du long.",
  "A meteor. 80 damage in the middle, a crater 8 blocks wide each way, and 10 to 15 blocks of ore that rain on your enemies: gold mostly, a diamond with luck.", "Un météore. 80 dégâts au centre, un cratère de 8 blocs de rayon, et 10 à 15 blocs de minerai qui pleuvent sur tes ennemis : surtout de l'or, un diamant avec de la chance."),
"black_hole": ("Black Hole", "Trou noir", "Outlive the one who only listens.", "Survis à celui qui ne fait qu'écouter.",
  "Drag it all to one point. Take its voice. Then pack it nine into one, and nine again.", "Traîne tout vers un seul point. Prends-lui la voix. Puis tasse neuf en un, et neuf encore.",
  "For 10 seconds, no sound. Everything within 28 blocks falls in and dies, bosses take 30 twice a second, and 12 blocks of land around go too. Revert brings the land back, chests and all.", "Pendant 10 secondes, plus un son. Tout tombe dedans à 28 blocs et meurt, les boss perdent 30 deux fois par seconde, et 12 blocs de terrain y passent. Retour en arrière rend le terrain, coffres compris."),
"dragon_call": ("Dragon Call", "Appel du dragon", "End what sleeps at the End.", "Mets fin à ce qui dort à la fin.",
  "Call a friend. Give it breath, and a wind under it.", "Appelle un ami. Donne-lui du souffle, et un vent sous les ailes.",
  "You ride a spectral dragon for 90 seconds. It flies where you look: forward to go, attack to breathe fire, sneak to jump off. You land softly.", "Tu chevauches un dragon spectral pendant 90 secondes. Il vole où tu regardes : avance pour voler, attaque pour cracher le feu, accroupis-toi pour sauter. Tu te poses en douceur."),
"sonic_flight": ("Sonic Flight", "Vol supersonique", "Find wings where the world stops.", "Trouve des ailes là où le monde s'arrête.",
  "Leave the ground. Then a shove from behind, and no patience at all.", "Quitte le sol. Puis une poussée dans le dos, et plus aucune patience.",
  "For 8 seconds you fly where you look, twice as fast as an elytra. Whoever is close to your path takes 16 and is thrown, leaves and windows shatter, and the landing hits for 26 around.", "Pendant 8 secondes tu voles où tu regardes, deux fois plus vite qu'un élytre. Qui est près de ta route perd 16 et s'envole, feuilles et vitres éclatent, et l'atterrissage frappe pour 26 autour."),
"last_word": ("Last Word", "Dernier mot", "Undo the three heads.", "Défais les trois têtes.",
  "Hurt it. Let it fade like the black rose. Then take off everything that still holds.", "Blesse-le. Laisse-le faner comme la rose noire. Puis enlève tout ce qui tient encore.",
  "A bell tolls three times over whoever you look at, up to 64 blocks away. Then it dies. A boss loses half of its health.", "Une cloche sonne trois fois pour celui que tu regardes, jusqu'à 64 blocs. Puis il meurt. Un boss perd la moitié de sa vie."),
"rewind": ("Rewind", "Rembobinage", "Die, and hold on.", "Meurs, et tiens bon.",
  "Undo it, gently: slow the hands of the clock, and close the wound.", "Défais-le, doucement : ralentis les aiguilles, et referme la plaie.",
  "10 seconds go back, within 32 blocks: where you were, how you felt, every creature, even the dead, and every block that was broken, placed or blown up. Other players, chests and machines stay as they are.", "10 secondes en arrière, à 32 blocs : où tu étais, ta vie, chaque créature, même morte, et chaque bloc cassé, posé ou soufflé. Les autres joueurs, les coffres et les machines ne bougent pas."),
"held_breath": ("Held Breath", "Souffle retenu", "Stand before the wheel until it stops.", "Tiens devant la roue jusqu'à ce qu'elle s'arrête.",
  "Slower. Quieter. Colder. There: it stopped.", "Plus lent. Plus silencieux. Plus froid. Voilà : c'est arrêté.",
  "Time stops for 10 seconds within 48 blocks. Creatures, arrows and falling things hang in the air. You and other players still move, and every blow you strike lands when time starts again.", "Le temps s'arrête 10 secondes à 48 blocs. Créatures, flèches et objets qui tombent restent suspendus. Toi et les autres joueurs bougez encore, et chaque coup porté tombe quand le temps repart."),
"apotheosis": ("Apotheosis", "Apothéose", "Feel everything at once.", "Ressens tout à la fois.",
  "Nothing touches you, nothing outruns you, and it hurts to look at you.", "Rien ne te touche, rien ne te rattrape, et te regarder fait mal.",
  "For one minute nothing can hurt you. Spells are 3 times as strong, your fists hit for 30 more, you run almost twice as fast, and light burns whoever comes close.", "Pendant une minute, rien ne peut te blesser. Tes sorts sont 3 fois plus forts, tes poings frappent de 30 en plus, tu cours presque deux fois plus vite, et la lumière brûle qui s'approche."),
"colossus": ("Colossus", "Colosse", "Wear the old debris from head to foot.", "Porte les vieux débris de la tête aux pieds.",
  "Sprout. Weigh. Endure.", "Pousse. Pèse. Endure.",
  "For one minute you are 10 blocks tall. Your steps shake the ground for 10, your fists throw crowds, trees fall like grass, and falls don't hurt.", "Pendant une minute, tu mesures 10 blocs. Tes pas font trembler le sol pour 10, tes poings envoient valser les foules, les arbres tombent comme l'herbe, et les chutes ne blessent pas."),
"thousand_blades": ("Thousand Blades", "Mille lames", "Hunt one of every monster.", "Chasse un monstre de chaque espèce.",
  "Plain pain, but shining, and everywhere at once.", "La douleur toute simple, mais brillante, et partout à la fois.",
  "Golden swords fill the sky over you, and rain for 6 seconds on every enemy within 48 blocks. Each one hits for 22.", "Des épées d'or emplissent le ciel au-dessus de toi et pleuvent 6 secondes sur chaque ennemi à 48 blocs. Chacune frappe pour 22."),
"tempest": ("Tempest", "Tempête", "Call the sky down on an innocent.", "Appelle le ciel sur un innocent.",
  "Lightning, and what lightning loves, going up.", "La foudre, et ce que la foudre aime, en train de monter.",
  "A tornado walks where you sent it for 22 seconds, and leans towards enemies. It lifts them, strikes them with lightning for 12, and carries soil and leaves away.", "Une tornade marche où tu l'as envoyée pendant 22 secondes, et penche vers les ennemis. Elle les soulève, les foudroie pour 12, et emporte terre et feuilles."),
"genesis": ("Genesis", "Genèse", "Walk in every land there is.", "Marche dans tous les pays du monde.",
  "A seed. Something for it to drink. And ground, where there was none.", "Une graine. De quoi boire. Et de la terre, là où il n'y en avait pas.",
  "Barren land comes to life 40 blocks around: grass, flowers, ponds, trees and animals. Works on sand, stone, snow, and even in the Nether and the End.", "La terre stérile s'éveille à 40 blocs : herbe, fleurs, mares, arbres et animaux. Marche sur le sable, la pierre, la neige, et même dans le Nether et l'End."),
"great_wheel": ("The Great Wheel", "La Grande Roue", "Bring six winds to one table.", "Réunis six vents à la même table.",
  "It opened above the clouds: a light too bright, a storm too tidy, and the plainest pain of all.", "Elle s'est ouverte au-dessus des nuages : une lumière trop vive, un orage trop bien rangé, et la plus simple des douleurs.",
  "The wheel of the Measurers opens in the sky, and a column of light falls from it for 8 seconds. It follows your gaze, hits for 35 four times a second, and digs 10 blocks deep.", "La roue des Arpenteurs s'ouvre dans le ciel, et une colonne de lumière en tombe pendant 8 secondes. Elle suit ton regard, frappe pour 35 quatre fois par seconde, et creuse à 10 blocs."),
}
HINTS = {
"wind": ("It runs low over dry land. Hold a lens, and look where the grass is.", "Il court bas sur la terre ferme. Prends une lentille, et regarde où il y a de l'herbe."),
"tide": ("It keeps the water company.", "Elle tient compagnie à l'eau."),
"deep": ("It sleeps in crystal, under your feet.", "Elles dorment dans le cristal, sous tes pieds."),
"sky": ("Higher than the clouds. Much higher.", "Plus haut que les nuages. Bien plus haut."),
"ember": ("It lives where water can't.", "Elle vit là où l'eau ne peut pas."),
"void": ("It crosses the place after the last place.", "Il traverse l'endroit d'après le dernier endroit."),
}
UI = """gyromancy.book.tab.legends|Legends|Légendes
gyromancy.book.blank|This page is still blank|Cette page est encore vierge
gyromancy.book.hint.blend|Bring these two together: braid them on a pylon, or stand where they cross.|Réunis ces deux-là : tresse-les sur un pylône, ou tiens-toi là où ils se croisent.
gyromancy.book.hint.unison|All of them. At once.|Tous. En même temps.
gyromancy.book.legends.cost|Costs %s charge. Any order, one hand, no projectile.|Coûte %s de charge. N'importe quel ordre, une main, pas de projectile.
gyromancy.book.legends.how|Three effects in a row after a target, in any order. If it fizzles, you are told which ones were right.|Trois effets à la suite après une cible, dans n'importe quel ordre. Si ça rate, on te dit lesquels étaient justes.
gyromancy.clue.no_legend|%s, %s, %s: the winds don't know these words. Trio fires three effects at once|%s, %s, %s : les vents ne connaissent pas ces mots. Trio lance trois effets d'un coup
gyromancy.clue.legend_alone|A Legend only takes a plain target: write nothing else after %s|Une Légende ne prend qu'une cible simple : n'écris rien d'autre après %s
gyromancy.clue.legend_plain|%s changes nothing about a Legend|%s ne change rien à une Légende
gyromancy.clue.unworthy|The winds know these words, but they don't know you yet. A feat is missing|Les vents connaissent ces mots, mais ils ne te connaissent pas encore. Il manque un exploit
gyromancy.clue.nearly|%s stirs. These are right: %s|%s frémit. Ceux-ci sont justes : %s
gyromancy.toast.feat|A Legend listens to you|Une Légende t'écoute
gyromancy.legend.dragon_fades|The dragon is fading: come down|Le dragon s'efface : redescends
effect.gyromancy.apotheosis|Apotheosis|Apothéose
effect.gyromancy.colossus|Colossus|Colosse
entity.gyromancy.legend|Legend|Légende
entity.gyromancy.spectral_dragon|Spectral Dragon|Dragon spectral
gyromancy.command.arena_big|Too big: %s blocks at most|Trop grand : %s blocs au maximum
gyromancy.command.arena_saved|Remembered %s blocks. /gyromancy arena reset puts them back.|%s blocs retenus. /gyromancy arena reset les remet en place.
gyromancy.command.arena_reset|The arena is as new|L'arène est comme neuve
gyromancy.command.arena_none|No arena to put back, or it is already coming back|Aucune arène à remettre, ou elle revient déjà
gyromancy.configuration.section.gyromancy.common.toml|The rules of the world|Les règles du monde
gyromancy.configuration.section.gyromancy.common.toml.title|The rules of the world|Les règles du monde
gyromancy.configuration.share|Share discoveries|Partager les découvertes
gyromancy.configuration.share.tooltip|ALONE: everyone for themselves. TEAM: the FTB Teams party or scoreboard team. EVERYONE: the whole server. Also counts what was found before, and players who were away.|ALONE : chacun pour soi. TEAM : le groupe FTB Teams ou l'équipe du tableau des scores. EVERYONE : tout le serveur. Compte aussi ce qui a été trouvé avant, et les joueurs absents.
gyromancy.configuration.share_advancements|Share all advancements|Partager tous les progrès
gyromancy.configuration.share_advancements.tooltip|When discoveries are shared, share the advancements of the whole game too.|Quand les découvertes sont partagées, partager aussi les progrès de tout le jeu.
gyromancy.configuration.legends_break|Legends change the land|Les Légendes changent le terrain
gyromancy.configuration.legends_break.tooltip|Craters, black holes, forests. Ward stones always protect what is around them.|Cratères, trous noirs, forêts. Les pierres de garde protègent toujours ce qui les entoure."""


def rows(en, fr):
    def put(k, a, b):
        en[k], fr[k] = a, b
    for i, (n, nf, h, hf, w, wf) in SPELLS.items():
        k = "reaction.gyromancy." + i
        put(k, n, nf), put(k + ".hint", h, hf), put(k + ".more", w, wf)
    for i, (n, nf, f, ff, r, rf, w, wf) in LEGENDS.items():
        k = "legend.gyromancy." + i
        put(k, n, nf), put(k + ".feat", f, ff), put(k + ".riddle", r, rf), put(k + ".more", w, wf)
    for i, (a, b) in HINTS.items():
        put(f"current.gyromancy.{i}.hint", a, b)
    for row in UI.split("\n"):
        put(*row.split("|"))
