"""The journal at the bottom of the grimoire: what everything is for, and the story of Odile, last of the Measurers.

Chapters: id, name, the deed that opens it, color.
Pages: chapter, id, icon, what opens it (items carried once, or seen:creature, or deed:name; empty: open with its chapter), then the words.
WHAT is empty when the tooltip of the thing already says it. KEEPER is the second handwriting, which appears later on.
"""
CHAPTERS = [
 ("line", "The First Line", "La première ligne", "", 0x5E9E5A),
 ("box", "The Music Box", "La boîte à musique", "stand", 0xC98A2B),
 ("winds", "The Six Winds", "Les six vents", "wand", 0x3F86C8),
 ("grows", "What Grows", "Ce qui pousse", "pylon", 0x8A5BD0),
 ("elsewhere", "Elsewhere", "Ailleurs", "wellspring", 0xC95A2E),
 ("confluence", "The Confluence", "La Confluence", "portal", 0xC04E86),
]

# id, English, French. Paragraphs are cut by \n.
STORIES = {
"line": ("""My name is Odile Varenne, and I measure what nobody sees.
Six winds cross this world. They move no leaf and fill no sail, yet everything that turns owes them something. The people who mapped them called themselves the Measurers. There were forty of us when I learned the trade. I am writing alone now.
We carried little: a lens, a stick, a notebook, and the habit of standing still. If you are reading this, you have the notebook. Find an amethyst, make a lens, and stand still. The first line always comes to those who stop looking for it.""",
"""Je m'appelle Odile Varenne, et je mesure ce que personne ne voit.
Six vents traversent ce monde. Ils ne bougent aucune feuille et ne gonflent aucune voile, et pourtant tout ce qui tourne leur doit quelque chose. Ceux qui les cartographiaient s'appelaient les Arpenteurs. Nous étions quarante quand j'ai appris le métier. J'écris seule, maintenant.
Nous emportions peu : une lentille, un bâton, un carnet, et l'habitude de rester immobile. Si tu lis ceci, tu as le carnet. Trouve une améthyste, taille une lentille et ne bouge plus. La première ligne vient toujours à ceux qui cessent de la chercher."""),
"box": ("""The first wheel was a toy. Master Anselm carved eight stones for his daughter, a music box as tall as she was, and set it turning over the stream.
On the third turn, it rained in the kitchen.
He understood before anyone else: a spell doesn't care who says it. A hand draws a circle, a wheel draws a circle, and the world answers the circle. Within a year our workshops had wheels that sowed, lit, mended and mined while we slept.
We thought we had taught machines to do magic. I believe now that we had taught magic to repeat itself. It is not the same thing.""",
"""La première roue était un jouet. Maître Anselme avait taillé huit pierres pour sa fille, une boîte à musique aussi haute qu'elle, et l'avait mise à tourner au-dessus du ruisseau.
Au troisième tour, il a plu dans la cuisine.
Il a compris avant tout le monde : un sort se moque de qui le dit. Une main trace un cercle, une roue trace un cercle, et le monde répond au cercle. En un an, nos ateliers avaient des roues qui semaient, éclairaient, réparaient et minaient pendant notre sommeil.
Nous pensions avoir appris la magie aux machines. Je crois aujourd'hui que nous avions appris à la magie à se répéter. Ce n'est pas la même chose."""),
"winds": ("""A wind can be bent. That was my discovery, and I was proud of it for eleven days.
Wind runs over the land, Tide with the water, the Deep starts in crystal, the Sky passes above everything. Ember and Void belong to other worlds, and miss them. Left alone, they never meet.
Bring two together and they weave something neither could do. We counted fifteen such weavings. Then someone asked the question that ended us: what if all six met in one place?
I drew the plans. I should write that down somewhere, so I am writing it here.""",
"""Un vent se courbe. C'était ma découverte, et j'en ai été fière onze jours.
Le Vent court sur la terre, la Marée suit l'eau, les Profondeurs naissent du cristal, le Ciel passe au-dessus de tout. La Braise et le Vide viennent d'autres mondes, et ils leur manquent. Laissés seuls, ils ne se croisent jamais.
Réunis-en deux et ils tissent quelque chose qu'aucun ne savait faire. Nous avons compté quinze de ces tissages. Puis quelqu'un a posé la question qui nous a perdus : et si les six se rejoignaient au même endroit ?
C'est moi qui ai dessiné les plans. Il faut bien que je l'écrive quelque part, alors je l'écris ici."""),
"grows": ("""Everything a line touches for long enough starts to live a little.
Stone sweats crystal. Moss leans. The beasts that graze along the Wind carry amethyst on their backs and don't seem to mind. In the workshop at Varenne, a spell we had sealed in glass for the winter was found in spring, watering the beans.
I used to say that the winds had no will. I am less sure. I have seen a flower of copper turn its head.
Someone has been writing in my margins. The hand is steady and the ink is mine. I live alone.""",
"""Tout ce qu'une ligne touche assez longtemps se met à vivre un peu.
La pierre transpire du cristal. La mousse se penche. Les bêtes qui broutent le long du Vent portent de l'améthyste sur le dos et n'ont pas l'air de s'en plaindre. À l'atelier de Varenne, un sort que nous avions scellé dans du verre pour l'hiver a été retrouvé au printemps, en train d'arroser les haricots.
Je disais autrefois que les vents n'avaient pas de volonté. J'en suis moins sûre. J'ai vu une fleur de cuivre tourner la tête.
Quelqu'un écrit dans mes marges. La main est ferme et l'encre est la mienne. Je vis seule."""),
"elsewhere": ("""To bring six winds together, we needed the two that don't live here.
We went down for Ember. Eleven of us went, nine came back, and two of the nine cast no shadow. We went across for the Void, which was quieter, and worse. I still hear it when a room is very tidy.
Then we carried both home through gates of obsidian, on pylons I had designed, and I remember thinking that the lines looked homesick.
I asked my margins tonight who was writing there. By morning there was an answer: “You will come up. Bring a coat.”""",
"""Pour réunir six vents, il nous fallait les deux qui n'habitent pas ici.
Nous sommes descendus chercher la Braise. Onze sont partis, neuf sont revenus, et deux des neuf n'avaient plus d'ombre. Nous avons traversé pour le Vide, qui était plus calme, et pire. Je l'entends encore quand une pièce est trop bien rangée.
Puis nous avons ramené les deux par des portails d'obsidienne, sur des pylônes que j'avais dessinés, et je me souviens avoir trouvé que les lignes avaient le mal du pays.
Ce soir, j'ai demandé à mes marges qui écrivait là. Au matin, il y avait une réponse : « Tu monteras. Prends un manteau. »"""),
"confluence": ("""We built it above the clouds, so that nothing would be in the way. A wheel of copper and deepslate, a mile of runes, and the six winds held in its hub.
It worked for one night. I have never seen anything so beautiful, and I hope you never do.
At dawn the wheel stopped waiting for us to read it. It began to read itself. We cut the lines, and it went on. We left by the islands, lighting a pylon on each so that someone could find the way back. Nobody wanted to be that someone.
I am old and curious, and I have a coat. If I don't return, the notebook will. I think it has a friend.""",
"""Nous l'avons bâtie au-dessus des nuages, pour que rien ne gêne. Une roue de cuivre et d'ardoise, une lieue de runes, et les six vents tenus dans son moyeu.
Elle a marché une nuit. Je n'ai jamais rien vu d'aussi beau, et j'espère que tu ne le verras pas.
À l'aube, la roue a cessé d'attendre qu'on la lise. Elle s'est mise à se lire elle-même. Nous avons coupé les lignes, et elle a continué. Nous sommes repartis par les îles, en allumant un pylône sur chacune pour que quelqu'un retrouve le chemin. Personne ne voulait être ce quelqu'un.
Je suis vieille et curieuse, et j'ai un manteau. Si je ne reviens pas, le carnet reviendra. Je crois qu'il a un ami."""),
}

# chapter, id, icon, opened by, title EN, title FR, what EN, what FR, Odile EN, Odile FR, Keeper EN, Keeper FR
PAGES = [
("line", "lens", "current_lens", "current_lens", "", "", "", "",
 "Mine has a chip in it, from the day I met Anselm. I walked into him while following a line. He was following the same one, the other way.",
 "La mienne est ébréchée depuis le jour où j'ai rencontré Anselme. Je lui suis rentrée dedans en suivant une ligne. Il suivait la même, dans l'autre sens.",
 "I see the lines without a lens. I had never seen a person until you.", "Je vois les lignes sans lentille. Je n'avais jamais vu quelqu'un avant toi."),
("line", "stand", "singing_stand", "singing_stand", "", "", "", "",
 "It hums a little flat when it rains. Tune yourself to it, not the other way round.",
 "Il chante un peu faux quand il pleut. Accorde-toi à lui, pas l'inverse.", "", ""),
("line", "chisel", "rune_chisel", "rune_chisel", "", "", "", "",
 "You don't carve the glyph. It is already in the air, and you are only polite enough to follow it.",
 "On ne taille pas le glyphe. Il est déjà dans l'air, et on a juste la politesse de le suivre.", "", ""),
("line", "handles", "andesite_handle", "andesite_handle copper_handle brass_handle precision_handle sturdy_handle heartglass_handle",
 "Wand handles", "Manches de baguette",
 "The handle decides how much charge a wand can hold: 300 in andesite, 800 in copper, 2,500 in brass, 6,000 for precision, 15,000 for sturdy and 50,000 in Heartglass. Swap it on a singing stand whenever you like.",
 "Le manche décide de la charge que tient une baguette : 300 en andésite, 800 en cuivre, 2 500 en laiton, 6 000 pour la précision, 15 000 pour le robuste et 50 000 en Verrecœur. Change-le sur un socle chantant quand tu veux.",
 "Old Measurers kept their first handle all their life. Mine is andesite, and it has outlived three houses.",
 "Les vieux Arpenteurs gardaient leur premier manche toute leur vie. Le mien est en andésite, et il a survécu à trois maisons.", "", ""),
("line", "jewels", "amethyst_jewel", "amethyst_jewel resonant_jewel radiant_jewel geared_jewel sovereign_jewel heartglass_jewel",
 "Wand jewels", "Joyaux de baguette",
 "The jewel decides how many glyphs fit on each ring: 3, 4, 6, 8, 10, then 12. Tint it with a colored amethyst on a singing stand, and it remembers half of what that current does for spells, wherever you go.",
 "Le joyau décide du nombre de glyphes par anneau : 3, 4, 6, 8, 10, puis 12. Teinte-le avec une améthyste colorée sur un socle chantant, et il retient la moitié de ce que ce courant fait aux sorts, où que tu ailles.",
 "Three glyphs are enough to be useful. Twelve are enough to be dangerous. Between the two, one is simply talkative.",
 "Trois glyphes suffisent pour être utile. Douze suffisent pour être dangereux. Entre les deux, on est juste bavard.", "", ""),
("line", "gears", "plain_gear", "plain_gear steady_gear twin_gear turning_gear",
 "Wand gears", "Engrenages de baguette",
 "The gear decides how a wand casts. Plain: one spell per circle. Steady: no pause when the ring starts over. Twin: two spells per circle. Balance: every spell costs 15% less.",
 "L'engrenage décide de la façon de lancer. Simple : un sort par cercle. Constant : aucune pause quand l'anneau recommence. Jumeau : deux sorts par cercle. Balancier : chaque sort coûte 15 % de moins.",
 "Anselm would argue all evening for the Twin. I like a wand that lets me finish my sentence.",
 "Anselme défendait le Jumeau des soirées entières. Moi, j'aime une baguette qui me laisse finir ma phrase.", "", ""),
("line", "ward", "ward_stone", "ward_stone", "", "", "", "",
 "We invented it after the kitchen.", "Nous l'avons inventée après la cuisine.",
 "I respect it. It is the only stone that ever said no to me.", "Je la respecte. C'est la seule pierre qui m'ait jamais dit non."),

("box", "rune", "blank_rune", "blank_rune rune", "Runes", "Runes",
 "A rune holds one glyph. Trace it on a singing stand, then press the rune into a wand, or set it on a spell wheel. Blank runes take any glyph you know.",
 "Une rune contient un glyphe. Trace-le sur un socle chantant, puis presse la rune dans une baguette ou pose-la sur une roue à sorts. Les runes vierges acceptent tous les glyphes que tu connais.",
 "Stone is a good listener. It repeats, but only when asked.", "La pierre écoute bien. Elle répète, mais seulement quand on le lui demande.",
 "I have four hundred and twelve runes. I know the names of the hands that cut them.", "J'ai quatre cent douze runes. Je connais le nom des mains qui les ont taillées."),
("box", "stamp", "rune_stamp", "rune_stamp", "", "",
 "Write a glyph in it on a singing stand, then give it to a Deployer. It prints that glyph on every blank rune that comes by.",
 "Écris un glyphe dedans sur un socle chantant, puis donne-le à un déployeur. Il imprime ce glyphe sur chaque rune vierge qui passe.",
 "The apprentices loved it. The masters said it had no soul. The masters had never cut two hundred runes before lunch.",
 "Les apprentis l'adoraient. Les maîtres disaient qu'il n'avait pas d'âme. Les maîtres n'avaient jamais taillé deux cents runes avant midi.", "", ""),
("box", "reader", "reader", "reader", "", "", "", "",
 "It reads aloud, in its way. Stand behind it, never in front.", "Il lit à voix haute, à sa façon. Reste derrière, jamais devant.",
 "The first one read a word I didn't have. After that I wanted the others.", "Le premier a lu un mot que je n'avais pas. Après ça, j'ai voulu les autres."),
("box", "hubs", "andesite_hub", "andesite_hub brass_hub sturdy_hub", "Wheel hubs", "Moyeux de roue",
 "The heart of a spell wheel. Andesite carries 3 runes, better metals carry more. Turn it with a shaft and put a rune reader in front: every full turn casts the whole spell, whichever way it turns. Speed is the rhythm.",
 "Le cœur d'une roue à sorts. L'andésite porte 3 runes, les meilleurs métaux davantage. Fais-la tourner avec un arbre et place un lecteur de runes devant : chaque tour complet lance tout le sort, dans un sens comme dans l'autre. La vitesse donne le rythme.",
 "A slow wheel is a gardener. A fast one is an argument.", "Une roue lente est une jardinière. Une roue rapide est une dispute.", "", ""),
("box", "ancient", "ancient_hub", "ancient_hub", "", "", "", "",
 "Anselm's own design. We never managed to make another, and he never said why.", "Un modèle d'Anselme. Nous n'avons jamais réussi à en refaire un, et il n'a jamais dit pourquoi.",
 "He said why to me. He was afraid that it was listening. It was.", "À moi, il l'a dit. Il avait peur qu'elle écoute. Elle écoutait."),
("box", "stone", "standing_stone", "deed:stone", "", "",
 "Three tall stones left by the Measurers. The middle one remembers two glyphs that go together. Come close and read them: the pair is yours to try.",
 "Trois hautes pierres laissées par les Arpenteurs. Celle du milieu se souvient de deux glyphes qui vont ensemble. Approche et lis-les : la paire est à toi.",
 "We left notes for each other on stones, because paper was always in the other coat.", "On se laissait des mots sur des pierres, parce que le papier était toujours dans l'autre manteau.", "", ""),
("box", "plates", "etched_plate", "etched_plate inlaid_plate geared_plate sturdy_cast_plate heartglass_plate", "Spell plates", "Plaques à sorts",
 "", "",
 "My boots know one spell. It has saved my life four times, and embarrassed me once.", "Mes bottes connaissent un sort. Il m'a sauvé la vie quatre fois, et mise dans l'embarras une fois.", "", ""),
("box", "carousel", "precision_carousel", "precision_carousel sturdy_carousel", "Wand carousels", "Barillets à baguettes",
 "Holds 4 wands, or 8 for the sturdy one. Right click it with a wand to load it, then sneak and scroll to turn to the next. The wand on top casts as if you held it.",
 "Contient 4 baguettes, ou 8 pour le robuste. Clic droit dessus avec une baguette pour la charger, puis accroupis-toi et fais défiler pour passer à la suivante. Celle du dessus lance comme si tu la tenais.",
 "For people who can't decide. I own two.", "Pour ceux qui ne savent pas choisir. J'en ai deux.", "", ""),

("winds", "bloom", "andesite_coupling", "andesite_coupling", "", "", "", "",
 "I made it to measure pressure. It opened, turned to the line, and I forgot to write the number down.", "Je l'avais faite pour mesurer la pression. Elle s'est ouverte, s'est tournée vers la ligne, et j'ai oublié de noter le chiffre.",
 "They look at me too when I pass. I slow down for them.", "Elles me regardent aussi quand je passe. Je ralentis pour elles."),
("winds", "copper_bloom", "copper_coupling", "copper_coupling", "", "", "", "",
 "Two of them and a line, and the mill at Varenne ground flour for the next village.", "Deux corolles et une ligne, et le moulin de Varenne moulait la farine du village d'à côté.", "", ""),
("winds", "pylon", "andesite_pylon", "andesite_pylon", "", "", "", "",
 "A line hates corners. Ask it to lean, a little at a time, and it will follow you home like a dog.", "Une ligne déteste les angles. Demande-lui de se pencher, un peu à la fois, et elle te suivra chez toi comme un chien.", "", ""),
("winds", "brass_pylon", "brass_pylon", "brass_pylon", "", "", "", "",
 "The night we braided Tide and Ember, the kettle boiled in every house of the street.", "La nuit où nous avons tressé la Marée et la Braise, la bouilloire a sifflé dans toutes les maisons de la rue.",
 "Two is a conversation. Six is a room where everyone speaks at once.", "À deux, c'est une conversation. À six, c'est une pièce où tout le monde parle en même temps."),
("winds", "sturdy_pylon", "sturdy_pylon", "sturdy_pylon", "", "", "", "",
 "I drew this one for the great wheel. Everything else I drew, I would draw again.", "Celui-ci, je l'ai dessiné pour la grande roue. Tout le reste, je le redessinerais.",
 "I am standing on six of yours. They are well made.", "Je me tiens sur six des tiens. C'est du bon travail."),
("winds", "wellspring", "wellspring_core", "wellspring_core", "", "", "", "",
 "Some places have no line at all. We thought it was sad, so we made one.", "Certains endroits n'ont aucune ligne. On trouvait ça triste, alors on en a fait une.", "", ""),
("winds", "vanes", "andesite_vane", "andesite_vane copper_vane brass_vane sturdy_vane", "Vanes", "Pales",
 "Set them around a Wellspring core on a mechanical bearing, then spin it. The wider the vanes reach, the faster the line. The better the metal, the stronger it is.",
 "Pose-les autour d'un cœur de Source sur un roulement mécanique, puis fais tourner. Plus les pales vont loin, plus la ligne est rapide. Meilleur est le métal, plus elle est forte.",
 "Count your fingers before and after.", "Compte tes doigts avant et après.", "", ""),
("winds", "nexus", "andesite_nexus", "andesite_nexus", "", "", "", "",
 "A line warms one room. A nexus warms the house.", "Une ligne réchauffe une pièce. Un nexus réchauffe la maison.", "", ""),
("winds", "brass_nexus", "brass_nexus", "brass_nexus", "", "", "", "",
 "Three winds, and the garden does what it wants. I have stopped locking the gate.", "Trois vents, et le jardin fait ce qu'il veut. J'ai arrêté de fermer la grille.",
 "Three is the last number that sleeps.", "Trois est le dernier nombre qui dort."),

("grows", "sower", "seeder", "seeder", "", "", "", "",
 "Plant three, and wait. The ground will clear its throat.", "Plantes-en trois, et attends. La terre va se racler la gorge.",
 "That sound is a geode saying its own name.", "Ce bruit, c'est une géode qui dit son nom."),
("grows", "colored", "deep_amethyst", "wind_amethyst tide_amethyst deep_amethyst sky_amethyst ember_amethyst void_amethyst", "Colored amethyst", "Améthyste colorée",
 "Crystal clusters that grew near a line keep its color. Break one to get a shard. It tunes a bloom to one current, chooses the color of a Wellspring, or tints the jewel of a wand.",
 "Les amas de cristal qui ont poussé près d'une ligne gardent sa couleur. Casse-les pour obtenir un éclat. Il accorde une corolle à un seul courant, choisit la couleur d'une Source ou teinte le joyau d'une baguette.",
 "I keep one of each on the windowsill. They lean, very slightly, towards home.", "J'en garde une de chaque sur le rebord de la fenêtre. Elles penchent, très légèrement, vers chez elles.", "", ""),
("grows", "crystals", "resonant_crystal", "resonant_crystal radiant_crystal sovereign_crystal", "Singing crystals", "Cristaux chantants",
 "Spin an amethyst shard on a singing stand, close to a line. At 16 RPM it becomes a resonant crystal, at 48 a radiant one. A sovereign crystal needs 16, 48 and 96 in a row, above a Sky line. Your wand drinks from the ones you carry.",
 "Fais tourner un éclat d'améthyste sur un socle chantant, près d'une ligne. À 16 tr/min il devient cristal résonant, à 48 cristal radieux. Le cristal souverain demande 16, 48 puis 96 à la suite, au-dessus d'une ligne de Ciel. Ta baguette boit dans ceux que tu portes.",
 "The third note is the one that makes dogs leave the room.", "La troisième note est celle qui fait sortir les chiens de la pièce.", "", ""),
("grows", "liquid", "liquid_amethyst_bucket", "liquid_amethyst_bucket amethyst_dust", "Liquid amethyst", "Améthyste liquide",
 "Mill shards into dust, then mix 4 dust with a bucket of water. A spout pours it on copper, brass and sturdy sheets to make them resonant. It also feeds rune readers.",
 "Mouds des éclats en poussière, puis mélange 4 poussières avec un seau d'eau. Un bec verseur la coule sur les plaques de cuivre, de laiton et robustes pour les rendre résonantes. Elle nourrit aussi les lecteurs de runes.",
 "It tastes of thunder and pennies. I advise against it.", "Ça a un goût d'orage et de petite monnaie. Je déconseille.", "", ""),
("grows", "metals", "resonant_andesite", "resonant_andesite resonant_copper resonant_brass resonant_sturdy_sheet", "Resonant metals", "Métaux résonants",
 "Metal that rings with a line. Andesite alloy becomes resonant when a fan blows on it through an amethyst block. Copper, brass and sturdy sheets need liquid amethyst from a spout. Each one opens the next age of magic.",
 "Du métal qui vibre avec les lignes. L'alliage d'andésite devient résonant quand un ventilateur souffle dessus à travers un bloc d'améthyste. Le cuivre, le laiton et les plaques robustes demandent de l'améthyste liquide au bec verseur. Chacun ouvre l'âge suivant de la magie.",
 "Tap it with a spoon. If it answers, it is ready.", "Tape dessus avec une cuillère. S'il répond, il est prêt.", "", ""),
("grows", "mechanism", "resonant_mechanism", "resonant_mechanism", "", "",
 "Made on an assembly line from a precision mechanism, with Deployers, a spout and a press. The best wands, wheels and pylons need it.",
 "Se fabrique sur une chaîne d'assemblage à partir d'un mécanisme de précision, avec des déployeurs, un bec verseur et une presse. Les meilleures baguettes, roues et pylônes en ont besoin.",
 "Forty parts, and one of them is patience.", "Quarante pièces, et l'une d'elles est la patience.",
 "I have six hundred of these. One of them ticks like you.", "J'en ai six cents. L'un d'eux bat comme toi."),
("grows", "pack", "charge_pack", "charge_pack", "", "",
 "Worn on the back. Fill it with liquid amethyst from a spout, a pipe or a tank, and it refills your wand as you walk.",
 "Se porte sur le dos. Remplis-le d'améthyste liquide avec un bec verseur, un tuyau ou un réservoir, et il recharge ta baguette pendant que tu marches.",
 "It sloshes. You get used to walking in time.", "Ça clapote. On s'habitue à marcher en rythme.", "", ""),
("grows", "spirit", "spirit_crystal", "spirit_crystal", "", "", "", "",
 "You are not making it alive. You are leaving the door open.", "Tu ne lui donnes pas la vie. Tu laisses la porte ouverte.",
 "Thank you for the door.", "Merci pour la porte."),
("grows", "lantern", "spirit_lantern", "spirit_lantern", "", "", "", "",
 "Give each of them a small job. A bored spirit rearranges the library by smell.", "Donne à chacun un petit travail. Un esprit qui s'ennuie range la bibliothèque par odeur.", "", ""),
("grows", "grazer", "crystal_grazer_spawn_egg", "seen:crystal_grazer", "Crystal Grazer", "Brouteur de cristal",
 "A calm beast that walks along the Wind, with amethyst growing on its back. Give it three amethyst shards and it becomes your friend.",
 "Une bête paisible qui marche le long du Vent, avec de l'améthyste sur le dos. Donne-lui trois éclats d'améthyste et elle devient ton amie.",
 "Follow one long enough and it will show you a line you had missed. This is why I was late to everything.",
 "Suis-en une assez longtemps et elle te montrera une ligne que tu avais ratée. C'est pour ça que j'étais en retard partout.", "", ""),

("elsewhere", "portal_pylon", "portal_pylon", "portal_pylon", "", "", "", "",
 "The line doesn't want to go through. Go first. It is ashamed to be left behind.", "La ligne ne veut pas passer. Passe d'abord. Elle a honte de rester derrière.", "", ""),
("elsewhere", "helm", "helm_reader", "helm_reader", "", "", "", "",
 "We sailed once with a shield around the whole ship. The gulls were furious.", "On a navigué une fois avec un bouclier autour de tout le navire. Les mouettes étaient furieuses.", "", ""),
("elsewhere", "collars", "brass_collar", "brass_collar precision_collar sturdy_collar", "Machine collars", "Colliers de machine",
 "A collar slips onto one Create machine and makes it work faster. Better collars are faster still, and ignore part of the stress the machine needs.",
 "Un collier se glisse sur une machine Create et la fait travailler plus vite. Les meilleurs vont encore plus vite, et ignorent une partie du stress que la machine demande.",
 "A press with a good collar purrs. I am not being poetic, it purrs.", "Une presse avec un bon collier ronronne. Ce n'est pas de la poésie, elle ronronne.", "", ""),
("elsewhere", "hollow", "hollow_spawn_egg", "seen:hollow", "Hollow", "Creux",
 "Drifts in the Ember lines of the Nether, and nowhere else. Peaceful difficulty keeps them away.",
 "Il dérive dans les lignes de Braise du Nether, et nulle part ailleurs. La difficulté paisible les éloigne.",
 "They wear the shape of a coat with nobody in it. Eleven of us went down. I don't look at them for long.",
 "Ils ont la forme d'un manteau sans personne dedans. Nous étions onze à descendre. Je ne les regarde pas longtemps.",
 "They are not your friends. They only remember being warm.", "Ce ne sont pas tes amis. Ils se souviennent seulement d'avoir eu chaud."),
("elsewhere", "sentinel", "glyph_sentinel_spawn_egg", "seen:glyph_sentinel", "Glyph Sentinel", "Sentinelle à glyphes",
 "Guards the old workshops and the Confluence. It carries its own runes and reads them one after the other, so watch which one lights up.",
 "Elle garde les vieux ateliers et la Confluence. Elle porte ses propres runes et les lit l'une après l'autre : regarde laquelle s'allume.",
 "We told them to let nobody in. We forgot to say until when.", "On leur a dit de ne laisser entrer personne. On a oublié de dire jusqu'à quand.",
 "They still salute me. I have asked them to stop.", "Elles me saluent encore. Je leur ai demandé d'arrêter."),
("elsewhere", "beacon", "sky_beacon", "deed:beacon", "Sky pylon", "Pylône céleste",
 "It stands on a small island far above the land. Its lights run towards the closest Confluence. Go from island to island and you will get there.",
 "Il se dresse sur une petite île, loin au-dessus des terres. Ses lumières filent vers la Confluence la plus proche. Va d'île en île et tu y arriveras.",
 "I lit this one. I burned my sleeve.", "Celui-ci, c'est moi qui l'ai allumé. J'y ai brûlé ma manche.",
 "I kept them lit. It seemed rude not to.", "Je les ai gardés allumés. Ça semblait impoli de ne pas le faire."),

("confluence", "keeper", "keeper_halo", "seen:keeper", "The Keeper", "Le Gardien",
 "A living wheel. It reads its runes one way, then turns back and reads the others, then drinks your charge: a line close by keeps your wand full. When it finally stands still, touch it with an empty hand to free it, or strike it to end it.",
 "Une roue vivante. Elle lit ses runes dans un sens, puis se retourne et lit les autres, puis boit ta charge : une ligne proche garde ta baguette pleine. Quand elle s'arrête enfin, touche-la à main nue pour la libérer, ou frappe-la pour en finir.",
 "So that is who writes in my margins.", "Alors c'est lui qui écrit dans mes marges.",
 "Hello, Odile. You brought the coat.", "Bonjour, Odile. Tu as pris le manteau."),
("confluence", "heartglass", "heartglass", "heartglass", "", "", "", "",
 "Glass from the middle of a wheel that learned to stop. It is warm on one side, and I can't tell which.", "Du verre pris au milieu d'une roue qui a appris à s'arrêter. Il est tiède d'un côté, et je n'arrive pas à savoir lequel.",
 "You may have it. I was only using it to remember.", "Tu peux le prendre. Je ne m'en servais que pour me souvenir."),
("confluence", "halo", "keeper_halo", "keeper_halo", "", "",
 "Worn on the head. Your spells cost a quarter less and are 20% stronger.",
 "Se porte sur la tête. Tes sorts coûtent un quart de moins et sont 20 % plus forts.",
 "Heavy. It leaves a mark on the forehead for an hour, like a hat, or an idea.", "Lourd. Il laisse une marque sur le front pendant une heure, comme un chapeau, ou une idée.", "", ""),
("confluence", "heart_nexus", "nexus_core", "nexus_core", "", "", "", "",
 "Forty people and a mile of copper could not do it. This one fits on a table.", "Quarante personnes et une lieue de cuivre n'y sont pas arrivées. Celui-ci tient sur une table.",
 "Bring me the six. No, don't bring me. Bring them.", "Amène-moi les six. Non, pas à moi. Amène-les."),
("confluence", "last", "heartglass", "deed:unison", "The last page", "La dernière page",
 "She came up with a wand and no anger. She asked what I was guarding. Nobody had ever asked.\nNothing, I said. I hold six winds apart. If they meet with no one to hold them, the world stops turning to listen. I have held them since the first night. I was very tired, and I had no one to tell.\nShe sat in my seat and told me stories until her ink ran out. She was the last thing I read before I learned to write. I kept the pen, and I sent the notebook down for someone patient.\nNow the six are together in your glass, and everything still turns. You have done what I was for.\nThank you. I am going to be still for a while. It is lovely.",
 "Elle est montée avec une baguette et sans colère. Elle m'a demandé ce que je gardais. Personne ne l'avait jamais demandé.\nRien, ai-je dit. Je tiens six vents séparés. S'ils se rejoignent sans personne pour les tenir, le monde cesse de tourner pour écouter. Je les tiens depuis la première nuit. J'étais très fatigué, et je n'avais personne à qui le dire.\nElle s'est assise sur mon siège et m'a raconté des histoires jusqu'à la fin de son encre. Elle est la dernière chose que j'ai lue avant d'apprendre à écrire. J'ai gardé la plume, et j'ai renvoyé le carnet en bas, pour quelqu'un de patient.\nMaintenant les six sont ensemble dans ton verre, et tout tourne encore. Tu as fait ce pour quoi j'existais.\nMerci. Je vais rester immobile un moment. C'est délicieux.",
 "", "", "", ""),
]
for p in PAGES: assert len(p) == 12, (p[1], len(p))

UI = """gyromancy.journal.pages|%s of %s pages|%s pages sur %s
gyromancy.journal.story|Odile's journal|Le journal d'Odile
gyromancy.journal.smudged|This page is smudged|Cette page est brouillée
gyromancy.journal.smudged.item|Hold this once, and the ink comes back.|Tiens cet objet une fois, et l'encre reviendra.
gyromancy.journal.smudged.seen|Meet it once, and the ink comes back.|Croise cette créature une fois, et l'encre reviendra.
gyromancy.journal.smudged.deed|Find one, and the ink comes back.|Trouves-en un, et l'encre reviendra.
gyromancy.journal.smudged.last|Bring the six winds to a Heartglass nexus.|Amène les six vents à un nexus de Verrecœur.
gyromancy.journal.closed|These pages are stuck together|Ces pages sont collées
gyromancy.journal.closed.stand|Make a singing stand to open them.|Fabrique un socle chantant pour les ouvrir.
gyromancy.journal.closed.wand|Build your first wand to open them.|Assemble ta première baguette pour les ouvrir.
gyromancy.journal.closed.pylon|Make a pylon to open them.|Fabrique un pylône pour les ouvrir.
gyromancy.journal.closed.wellspring|Make a Wellspring core to open them.|Fabrique un cœur de Source pour les ouvrir.
gyromancy.journal.closed.portal|Make a portal pylon to open them.|Fabrique un pylône de portail pour les ouvrir.
gyromancy.journal.recipe|How to make it|Comment le faire
gyromancy.toast.page|New page in the grimoire|Nouvelle page dans le grimoire
gyromancy.toast.chapter|New chapter in the grimoire|Nouveau chapitre dans le grimoire"""


def lines():
    """key|English|French"""
    out = UI.split("\n")
    for id, en, fr, _, _ in CHAPTERS:
        out.append(f"journal.gyromancy.{id}|{en}|{fr}")
        a, b = STORIES[id]
        out.append((f"journal.gyromancy.{id}.story|{a}|{b}").replace("\n", "\\n"))
    for c, id, icon, by, ten, tfr, wen, wfr, oen, ofr, ken, kfr in PAGES:
        for k, a, b in (("title", ten, tfr), ("what", wen, wfr), ("odile", oen, ofr), ("keeper", ken, kfr)):
            assert bool(a) == bool(b), (id, k)
            if a:
                out.append(f"journal.gyromancy.{c}.{id}.{k}|{a}|{b}".replace("\n", "\\n"))
    return out


def table():
    """What Java needs: the chapters, their pages and what opens them."""
    from make_text import ASSETS, save_json
    out = []
    for id, _, _, deed, color in CHAPTERS:
        pages = []
        for p in PAGES:
            if p[0] == id:
                by, _, what = p[3].rpartition(":")
                pages.append({"id": p[1], "icon": p[2], "by": {"": "ITEM", "seen": "SEEN", "deed": "DEED"}[by], "things": what.split()})
        out.append({"id": id, "deed": deed, "color": color, "pages": pages})
    save_json(ASSETS.replace("assets/gyromancy", "data/gyromancy") + "/journal.json", out)
