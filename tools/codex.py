"""The explanations of the grimoire, in English and French. The page of the mod uses the same words."""
# What each glyph really does. Effects: creatures, blocks, items. Damage: 2 points are one heart.
D = {
 "FLAME": {"Creatures": "3 damage and 4 seconds of fire.", "Blocks": "Sets fires, lights campfires and candles, melts snow and ice, sets off TNT, dries sponges.", "Items": "Blasted or smelted."},
 "MEND": {"Creatures": "Heals 4 and repairs worn gear by 8. The undead take 4 damage instead.", "Blocks": "Repairs cracked bricks and tiles, and damaged anvils.", "Items": "A worn tool or piece of armor on the ground becomes like new."},
 "GROW": {"Creatures": "Young animals grow up faster.", "Blocks": "Like bone meal on crops and grass. Also saplings, sugar cane, cactus, nether wart, vines, chorus and budding amethyst."},
 "PUSH": {"Creatures": "Thrown away from you.", "Blocks": "Moved one block forward.", "Items": "Blown away."},
 "LIFT": {"Creatures": "Thrown up, then a slow fall. On yourself, it also carries you forward.", "Blocks": "Thrown into the air as falling blocks.", "Items": "Tossed up."},
 "EXPLODE": {"Creatures": "3 damage on top of the blast.", "Blocks": "A real explosion, wider with Stronger. With Gentle it breaks nothing."},
 "GENERATE": {"Blocks": "Places cobblestone, or a copy of the common block in your other hand: stone, dirt, planks, logs, sand, wool, glass and more. It uses nothing up."},
 "TRANSFORM": {"Creatures": "Zombie, husk and drowned take turns. So do skeleton, stray and bogged. Spider becomes cave spider, cow mooshroom, pig hoglin, slime magma cube, squid glow squid.", "Blocks": "One step along: dirt, grass, podzol, mycelium. Cobblestone, stone, smooth stone. Sand to sandstone, clay to terracotta, mud to mud bricks.", "Items": "Polished, like Create's sandpaper."},
 "YIELD": {"Creatures": "Each animal gives a gift once a minute: wool, eggs, leather, honeycomb, scutes.", "Blocks": "Harvests ripe crops with a bonus and leaves them planted. Digs ores with Fortune III."},
 "SCATTER": {"Creatures": "Thrown in every direction.", "Blocks": "Up to 16 items fall out of a chest.", "Items": "Scattered."},
 "APPLY": {"Creatures": "Gives the potion in your other hand for half its time, or uses the item on them.", "Blocks": "Uses the item in your other hand there: seeds, dye, bone meal, blocks."},
 "HASTEN": {"Creatures": "Speed and Haste for 10 seconds.", "Blocks": "A machine does 3 seconds of work at once. Plants get a burst of growth."},
 "SHIELD": {"Creatures": "Absorption for 15 seconds and Resistance for 8. Arrows it touches turn back. An Aura, a Wall or a Dome of it sends back every arrow nearby.", "Blocks": "A pane of ward glass for 10 seconds."},
 "LIGHT": {"Creatures": "Glow for 10 seconds. The undead take 4 damage.", "Blocks": "Hangs a lasting light in the air."},
 "SEEK": {"Creatures": "Glow for 20 seconds.", "Blocks": "Outlines ores, chests, spawners and geodes through walls for 10 seconds, 22 to 28 blocks around."},
 "WATER": {"Creatures": "Puts out fire and soaks for 8 seconds. Hurts what fears water by 5.", "Blocks": "Places water, waters farmland, fills cauldrons, hardens concrete, makes mud. Lava becomes obsidian.", "Items": "Washed, like a fan over water."},
 "STORM": {"Creatures": "5 damage. If the target is wet: 9, and the lightning jumps to 3 more wet creatures for 4.", "Blocks": "Triggers lightning rods and cleans copper completely."},
 "BLINK": {"Creatures": "Hit a creature and you swap places.", "Blocks": "Hit a block and you land there. With Self: 8 blocks ahead."},
 "FROST": {"Creatures": "2 damage, freezing, and slowness for 5 seconds.", "Blocks": "Water to ice, or packed ice with Stronger. Lava to obsidian or basalt. Snow on the ground, fires out."},
 "HARM": {"Creatures": "7 damage, nothing else."},
 "WITHER": {"Creatures": "Wither II for 6 seconds.", "Blocks": "Kills leaves, crops, flowers and grass.", "Items": "Haunted, like a fan over soul fire."},
 "PULL": {"Creatures": "Drawn to you, harder from far away.", "Blocks": "Moved one block towards you.", "Items": "Fly to you, experience too."},
 "SLAM": {"Creatures": "Smashed down: 3 damage, plus up to 12 for the height of the fall.", "Blocks": "Stone, cobblestone, gravel, sand: one step finer. Cracks stone bricks.", "Items": "Pressed into sheets."},
 "IMPLODE": {"Creatures": "Dragged to one point from 5 blocks around, 3 damage.", "Blocks": "Digs out a small ball. With Gentle it digs nothing."},
 "BREAK": {"Creatures": "2 damage, wears armor down by 20, knocks a shield away.", "Blocks": "Mines like iron. One Stronger digs like diamond, two like netherite.", "Items": "Milled."},
 "REVERT": {"Creatures": "Removes every potion effect, good or bad. Cures zombie villagers.", "Blocks": "One step back: stone to cobblestone, sandstone to sand, glass to sand, bricks to stone. Copper loses one stage of rust."},
 "CONDENSE": {"Creatures": "Shrunk for 10 seconds, half the attack damage.", "Items": "Packed 9 to 1 or 4 to 1, like a crafting grid."},
 "GATHER": {"Creatures": "Pulled in gently.", "Items": "Items and experience fly to you."},
 "STRIP": {"Creatures": "Loses its good effects. Sheep are sheared.", "Blocks": "Strips logs, scrapes copper, takes wax off."},
 "SLOW": {"Creatures": "Slowness III for 8 seconds."},
 "EXPOSE": {"Creatures": "Half its armor for 10 seconds, and it glows. With Stronger, no armor at all."},
 "SHADE": {"Creatures": "Blind for 6 seconds, and monsters forget who they were chasing.", "Blocks": "Puts out torches, fires, lamps and lights."},
 "VEIL": {"Creatures": "Invisible for 15 seconds. On you, everything hunting you within 24 blocks gives up.", "Blocks": "Can be walked through for 5 seconds."},
 "PARCH": {"Creatures": "2 damage, or 8 to slimes and what breathes water. Weakness for 6 seconds.", "Blocks": "Removes water and lava, empties cauldrons, dries farmland, mud becomes clay."},
 "SILENCE": {"Creatures": "For 8 seconds: no arrows, no teleporting, no creeper blast."},
 "SUMMON": {"Creatures": "A tame wolf with 30 health for 30 seconds. With two Stronger, an iron golem.", "Items": "Dropped items fly to you."},

"TOUCH": {"Where": "The one thing you look at, within 5.5 blocks.", "With Longer": "An active gaze: for one second, everything your eyes meet is touched once, however far. Twice: 3 seconds.", "With Area": "A flat disc of 3 blocks, wherever your eyes rest. Then Longer makes a Rain, Faster a Wall, Stronger a Zenith that falls from the sky.", "After a trigger": "Where the creature that was hit is looking, or straight out of the wall."},
 "SELF": {"Where": "You.", "With Longer": "An Aura of 3.5 blocks that follows you for 10 seconds.", "With Area": "A Burst, 3.5 blocks around you. Then Longer makes a Dome that stays where it is.", "With Faster": "A Trail: your footsteps carry the spell for 10 seconds.", "After a trigger": "The creature or the block that was hit."},
 "CLOSEST": {"Where": "The nearest thing the spell is about, within 8 blocks: an enemy if it hurts, a friend if it helps, or what the filter says.", "With Area": "A disc of 3 blocks there. Then Longer makes a Rain, Stronger a Zenith.", "After a trigger": "The nearest one to what was hit."},

 "ENEMIES": {"Lets through": "Monsters, and anything that is hunting you."},
 "ALLIES": {"Lets through": "You, other players, villagers, golems and your pets."},
 "CROPS": {"Lets through": "Crops, melons, pumpkins, berries, cocoa and nether wart. With Break or Yield, only the ripe ones."},
 "ORES": {"Lets through": "Ores of any mod."},
 "ITEMS": {"Lets through": "Only dropped items."},

 "BOLT": {"Alone": "4 damage to the first creature it meets. Flies 96 blocks and falls a little.", "Aims with": "Touch: where you look. Closest: straight at it.", "Its settings": "Area: larger. Stronger: goes through 3 creatures. Longer: further. Faster: 1.6 times as fast.", "Good to know": "It can only carry a few effects inside. For the others, write Impact, then a new spell."},
 "BEAM": {"Alone": "2 damage, at once, as far as you see. Stops at the first creature.", "Aims with": "Touch or Closest.", "Its settings": "Area: wider. Stronger: goes through every creature. Longer: stays lit 2 seconds and follows your eyes. Faster: strikes more often."},
 "ORBIT": {"Alone": "Three lights turn 2.3 blocks around for 20 seconds. 2 damage to whoever they touch.", "Aims with": "Self, or Touch and Closest to put it around someone else.", "Its settings": "Longer: one minute. Split: three more lights. Faster: they turn faster. Area: a wider circle."},

 "AREA": {"After a target": "Opens it into a zone. Written again: 1.5 times as wide.", "After a projectile": "1.5 times as large."},
 "STRONGER": {"After a zone": "Touch and Closest become a Zenith: it falls after one second, twice as strong.", "After a projectile": "It goes through creatures.", "After an effect": "Power × 1.5. Potion effects gain a level. Break digs like diamond, then netherite."},
 "LONGER": {"After a target": "It lasts: gaze, Aura, Rain or Dome. Written again: twice as long.", "After a projectile": "Flies further. A Beam stays lit, an Orbit turns three times as long.", "After an effect": "Lasts twice as long."},
 "FASTER": {"After a target": "Self · Faster is a Trail. Touch · Area · Faster is a Wall.", "After a projectile": "1.6 times as fast."},
 "GENTLE": {"After an effect": "Half as strong, and only enemies are hurt. Break keeps ores whole, like Silk Touch. Blasts leave the ground alone."},
 "CHAIN": {"After an effect": "Jumps to 3 more creatures, 8 blocks at most between two. Twice: 6 jumps."},
 "SPLIT": {"After a projectile": "Two side by side. Twice: four."},
 "BOUNCE": {"After a projectile": "Bolt and Beam bounce off 3 walls. Twice: 6."},
 "RETURN": {"After a projectile": "Bolt flies back to you and strikes again on the way. Beam strikes twice."},
 "HOMING": {"After a projectile": "Bolt bends towards an enemy within 16 blocks."},

 "IMPACT": {"Releases": "The spell written after it, where this one hits.", "Good to know": "The new spell starts with its own target. Self is then what was hit."},
 "TIMER": {"Releases": "The spell written after it one second later, wherever this one is by then."},
 "FADE": {"Releases": "The spell written after it when this one ends: at the end of a flight, or when an Aura or a Dome goes out."},
 "PAIR": {"Does": "The next two spells leave together. Each one has its own target.", "Good to know": "Also works right after a trigger."},
 "TRIO": {"Does": "The next three spells leave together. Each one has its own target."},
}
# Combinations: what each pair becomes.
PAIRS = {
  "clean_mining": "Mines, and every drop flies into your inventory.",
  "motherlode": "Mines, and packs the drops into blocks on the spot.",
  "quiet_blast": "Digs out a ball 5 blocks wide, wider with Stronger, without a sound and without hurting anyone.",
  "undo": "Puts back the last 32 blocks you broke with magic. Takes the blocks from your inventory.",
  "hot_harvest": "Smelts dropped items and brings them to you.",
  "doubled_alchemy": "Polishes dropped items and doubles the result.",
  "supply_drop": "Refills your hotbar from the nearest chest, and brings some food.",
  "living_rain": "Waters farmland and grows crops four times over. Best as a Rain.",
  "rot_bloom": "5 damage and Wither II. Crops around the victim grow.",
  "second_wind": "Heals 8, then Regeneration II, Speed II and Haste II.",
  "fortress": "Ward glass that stays 7 minutes, and a stronger shield.",
  "potion_mist": "Turns the potion in your other hand into a cloud for 15 seconds.",
  "grapple": "Pulls you to the point you hit.",
  "guided_flight": "Launches you where you look, with a soft landing.",
  "ice_bridge": "A bridge 3 wide and 22 long grows ahead of you, for 18 seconds.",
  "phase_step": "Blink 10 blocks and take no damage for 3 seconds.",
  "decoy": "Leaves a copy of you for 7 seconds, hides you for 6, and blinks you away.",
  "hunters_sight": "Night vision, invisibility, and every creature within 48 blocks glows.",
  "firewave": "A much harder shove, 6 damage and 7 seconds of fire.",
  "freezing_gale": "4 damage, frozen solid, almost unable to move for 10 seconds.",
  "steam_burst": "6 damage and a push, in a cloud of steam.",
  "chain_shock": "Soaks enemies within 7 blocks. 8 damage, and the same to 6 more.",
  "singularity": "A point that drags everything in from 9 blocks for 2 seconds, and shocks it.",
  "meteor": "A blast from the sky. With Self, you dive, and the blast is where you land.",
  "sunlance": "22 damage to the undead, 8 to anything else.",
  "lifesteal": "7 damage, and you heal 60% of it.",
  "stasis": "Stops creatures for 8 seconds, and arrows in the air vanish.",
  "disarm": "4 damage. The target drops its weapon and loses half its armor.",
  "brittle": "No armor at all for 8 seconds, and 3 damage.",
  "fire_bolt": "Sets what it hits on fire for 2 seconds. Lights and melts blocks.",
  "ice_shard": "Slows what it hits for 3 seconds. Freezes water.",
  "blink_bolt": "You arrive where the bolt lands.",
  "shooting_star": "The bolt sows lights along its way.",
  "fire_beam": "A second of fire, and it smelts the items lying where it ends.",
  "arc_beam": "The spark jumps to one more enemy for 2 damage.",
  "portal": "Two openings, in front of you and at the end of the beam, for 10 seconds. Everything can walk through, both ways.",
  "updraft": "A stream of air along the beam for 10 seconds. Whoever enters is carried to its end and lands softly.",
  "ward_orbit": "The lights stop arrows and absorb blows.",
  "magnet": "Items and experience around come to you.",
  "fireflies": "The lights go with you and light your way.",
  "guardians": "When an enemy comes near, a light leaves the circle and dives at it.",
}

LABELS = {"Creatures": "Créatures", "Blocks": "Blocs", "Items": "Objets", "Good to know": "Bon à savoir", "Where": "Où", "With Longer": "Avec Durée", "With Area": "Avec Zone", "With Faster": "Avec Vitesse",
          "After a trigger": "Après un déclencheur", "Lets through": "Laisse passer", "Alone": "Seul", "Aims with": "Vise avec", "Its settings": "Ses réglages", "After a target": "Après une cible",
          "After a zone": "Après une zone", "After a projectile": "Après un projectile", "After an effect": "Après un effet", "Releases": "Libère", "Does": "Effet"}

FR = """
FLAME|3 dégâts et 4 secondes de feu.|Met le feu, allume feux de camp et bougies, fait fondre neige et glace, déclenche la TNT, sèche les éponges.|Cuits, comme au haut fourneau.
MEND|Rend 4 points de vie et répare l'équipement porté de 8. Les morts-vivants perdent 4 points.|Répare briques et carreaux fissurés, et les enclumes abîmées.|Un outil ou une armure usés posés au sol redeviennent comme neufs.
GROW|Les jeunes animaux grandissent plus vite.|Comme la poudre d'os sur les cultures et l'herbe. Aussi pousses, canne à sucre, cactus, verrues, lianes, chorus et améthyste bourgeonnante.
PUSH|Projetées loin de toi.|Déplacés d'un bloc vers l'avant.|Emportés par le souffle.
LIFT|Projetées en l'air, puis chute lente. Sur toi, porte aussi vers l'avant.|Lancés en l'air.|Lancés en l'air.
EXPLODE|3 dégâts en plus du souffle.|Une vraie explosion, plus large avec Force. Avec Douceur, elle ne casse rien.
GENERATE|Pose de la pierre taillée, ou une copie du bloc courant de ton autre main : pierre, terre, planches, bûches, sable, laine, verre… Rien n'est consommé.
TRANSFORM|Zombie, momifié et noyé se remplacent tour à tour. Squelette, vagabond et marécageux aussi. Araignée en araignée bleue, vache en champimeuh, cochon en hoglin, slime en cube de magma, poulpe en poulpe luisant.|Un cran plus loin : terre, herbe, podzol, mycélium. Pierre taillée, pierre, pierre lisse. Sable en grès, argile en terre cuite, boue en briques de boue.|Polis, comme au papier de verre de Create.
YIELD|Chaque animal offre un cadeau par minute : laine, œufs, cuir, rayon de miel, écailles.|Récolte les cultures mûres avec un bonus et les laisse plantées. Creuse les minerais avec Fortune III.
SCATTER|Projetées dans tous les sens.|Fait tomber jusqu'à 16 objets d'un coffre.|Éparpillés.
APPLY|Donne la potion de ton autre main pour la moitié de sa durée, ou utilise l'objet sur elles.|Utilise l'objet de ton autre main à cet endroit : graines, teinture, poudre d'os, blocs.
HASTEN|Vitesse et Célérité pendant 10 secondes.|Une machine fait 3 secondes de travail d'un coup. Les plantes poussent d'un bond.
SHIELD|Absorption 15 secondes et Résistance 8 secondes. Les flèches touchées repartent. En Aura, Mur ou Dôme, il renvoie toutes les flèches proches.|Une vitre magique pendant 10 secondes.
LIGHT|Brillent pendant 10 secondes. Les morts-vivants perdent 4 points.|Suspend une lumière durable dans l'air.
SEEK|Brillent pendant 20 secondes.|Montre minerais, coffres, générateurs et géodes à travers les murs pendant 10 secondes, à 22 à 28 blocs.
WATER|Éteint le feu et trempe pendant 8 secondes. Blesse de 5 ce qui craint l'eau.|Pose de l'eau, arrose la terre labourée, remplit les chaudrons, durcit le béton, fait de la boue. La lave devient obsidienne.|Lavés, comme par un ventilateur derrière de l'eau.
STORM|5 dégâts. Sur une cible trempée : 9, et l'éclair saute vers 3 autres créatures trempées pour 4.|Déclenche les paratonnerres et nettoie entièrement le cuivre.
BLINK|Touche une créature et vous échangez vos places.|Touche un bloc et tu y arrives. Avec Soi : 8 blocs plus loin.
FROST|2 dégâts, gel, et lenteur pendant 5 secondes.|Eau en glace, ou en glace compacte avec Force. Lave en obsidienne ou basalte. Neige au sol, feux éteints.
HARM|7 dégâts, rien d'autre.
WITHER|Wither II pendant 6 secondes.|Tue feuilles, cultures, fleurs et herbes.|Hantés, comme par un ventilateur derrière du feu des âmes.
PULL|Attirées vers toi, plus fort de loin.|Déplacés d'un bloc vers toi.|Volent vers toi, l'expérience aussi.
SLAM|Plaquées au sol : 3 dégâts, et jusqu'à 12 de plus selon la hauteur de chute.|Pierre, pierre taillée, gravier, sable : un cran plus fin. Fissure les briques de pierre.|Pressés en plaques.
IMPLODE|Aspirées vers un point à 5 blocs à la ronde, 3 dégâts.|Creuse une petite boule. Avec Douceur, ne creuse rien.
BREAK|2 dégâts, use l'armure de 20, fait tomber le bouclier.|Mine comme le fer. Une Force : comme le diamant. Deux : comme la netherite.|Moulus.
REVERT|Retire tous les effets, bons ou mauvais. Guérit les zombies-villageois.|Un cran en arrière : pierre en pierre taillée, grès en sable, verre en sable, briques en pierre. Le cuivre perd un stade de rouille.
CONDENSE|Rétrécies pendant 10 secondes, attaque divisée par deux.|Compactés par 9 ou par 4, comme sur un établi.
GATHER|Attirées doucement.|Objets et expérience volent vers toi.
STRIP|Perdent leurs bons effets. Les moutons sont tondus.|Écorce les bûches, gratte le cuivre, retire la cire.
SLOW|Lenteur III pendant 8 secondes.
EXPOSE|La moitié de l'armure en moins pendant 10 secondes, et la cible brille. Avec Force, plus d'armure du tout.
SHADE|Aveugles pendant 6 secondes, et les monstres oublient qui ils chassaient.|Éteint torches, feux, lampes et lumières.
VEIL|Invisibles pendant 15 secondes. Sur toi, tout ce qui te chasse à 24 blocs abandonne.|Se traversent pendant 5 secondes.
PARCH|2 dégâts, ou 8 aux slimes et à ce qui respire sous l'eau. Faiblesse pendant 6 secondes.|Retire eau et lave, vide les chaudrons, assèche la terre labourée, la boue devient argile.
SILENCE|Pendant 8 secondes : plus de flèches, plus de téléportation, plus d'explosion de creeper.
SUMMON|Un loup apprivoisé de 30 points de vie pendant 30 secondes. Avec deux Force, un golem de fer.|Les objets au sol volent vers toi.
TOUCH|La seule chose que tu regardes, à 5,5 blocs.|Un regard actif : pendant une seconde, tout ce que croisent tes yeux est touché une fois, même au loin. Deux fois : 3 secondes.|Un disque plat de 3 blocs, là où se posent tes yeux. Ensuite, Durée en fait une Pluie, Vitesse un Mur, Force un Zénith qui tombe du ciel.|Là où regarde la créature touchée, ou tout droit hors du mur.
SELF|Toi.|Une Aura de 3,5 blocs qui te suit pendant 10 secondes.|Une Onde, 3,5 blocs autour de toi. Ensuite, Durée en fait un Dôme qui reste sur place.|Un Sillage : tes pas portent le sort pendant 10 secondes.|La créature ou le bloc touché.
CLOSEST|La chose la plus proche qui concerne le sort, à 8 blocs : un ennemi s'il blesse, un ami s'il aide, ou ce que dit le filtre.|Un disque de 3 blocs à cet endroit. Ensuite, Durée en fait une Pluie, Force un Zénith.|Le plus proche de ce qui a été touché.
ENEMIES|Les monstres, et tout ce qui te chasse.
ALLIES|Toi, les autres joueurs, villageois, golems et tes compagnons.
CROPS|Cultures, pastèques, citrouilles, baies, cacao et verrues. Avec Brisure ou Abondance, seulement celles qui sont mûres.
ORES|Les minerais de tous les mods.
ITEMS|Seulement les objets au sol.
BOLT|4 dégâts à la première créature touchée. Vole 96 blocs et tombe un peu.|Contact : où tu regardes. Plus proche : droit dessus.|Zone : plus gros. Force : traverse 3 créatures. Durée : plus loin. Vitesse : 1,6 fois plus vite.|Il ne porte que quelques effets en lui. Pour les autres, écris Impact, puis un nouveau sort.
BEAM|2 dégâts, aussitôt, aussi loin que tu vois. S'arrête à la première créature.|Contact ou Plus proche.|Zone : plus large. Force : traverse toutes les créatures. Durée : reste allumé 2 secondes et suit tes yeux. Vitesse : frappe plus souvent.
ORBIT|Trois lumières tournent à 2,3 blocs pendant 20 secondes. 2 dégâts à qui les touche.|Soi, ou Contact et Plus proche pour la poser autour d'un autre.|Durée : une minute. Division : trois lumières de plus. Vitesse : elles tournent plus vite. Zone : un cercle plus large.
AREA|L'ouvre en zone. Écrite encore : 1,5 fois plus large.|1,5 fois plus gros.
STRONGER|Contact et Plus proche deviennent un Zénith : il tombe après une seconde, deux fois plus fort.|Il traverse les créatures.|Puissance × 1,5. Les effets de potion gagnent un niveau. Brisure creuse comme le diamant, puis la netherite.
LONGER|Elle dure : regard, Aura, Pluie ou Dôme. Écrite encore : deux fois plus longtemps.|Vole plus loin. Un Rayon reste allumé, une Orbite tourne trois fois plus longtemps.|Dure deux fois plus longtemps.
FASTER|Soi · Vitesse est un Sillage. Contact · Zone · Vitesse est un Mur.|1,6 fois plus vite.
GENTLE|Deux fois moins fort, et seuls les ennemis sont blessés. Brisure garde les minerais entiers, comme Toucher de soie. Les explosions épargnent le sol.
CHAIN|Saute vers 3 autres créatures, 8 blocs au plus entre deux. Deux fois : 6 sauts.
SPLIT|Deux côte à côte. Deux fois : quatre.
BOUNCE|Trait et Rayon rebondissent sur 3 murs. Deux fois : 6.
RETURN|Trait revient vers toi et frappe encore au passage. Rayon frappe deux fois.
HOMING|Trait tourne vers un ennemi à 16 blocs.
IMPACT|Le sort écrit après lui, là où celui-ci touche.|Le nouveau sort commence par sa propre cible. Soi est alors ce qui a été touché.
TIMER|Le sort écrit après lui, une seconde plus tard, là où celui-ci se trouve alors.
FADE|Le sort écrit après lui quand celui-ci finit : au bout d'un vol, ou quand une Aura ou un Dôme s'éteint.
PAIR|Les deux sorts suivants partent ensemble. Chacun a sa propre cible.|Marche aussi juste après un déclencheur.
TRIO|Les trois sorts suivants partent ensemble. Chacun a sa propre cible.
"""
PAIRS_FR = """
clean_mining|Mine, et chaque butin vole dans ton inventaire.
motherlode|Mine, et compacte le butin en blocs sur place.
quiet_blast|Creuse une boule de 5 blocs de large, plus avec Force, sans bruit et sans blesser personne.
undo|Remet les 32 derniers blocs cassés par magie. Prend les blocs dans ton inventaire.
hot_harvest|Cuit les objets au sol et te les apporte.
doubled_alchemy|Polit les objets au sol et double le résultat.
supply_drop|Remplit ta barre d'objets depuis le coffre le plus proche, et apporte à manger.
living_rain|Arrose la terre et fait pousser quatre fois plus. Idéal en Pluie.
rot_bloom|5 dégâts et Wither II. Les cultures autour de la victime poussent.
second_wind|Rend 8 points de vie, puis Régénération II, Vitesse II et Célérité II.
fortress|Des vitres magiques qui restent 7 minutes, et un bouclier plus fort.
potion_mist|Change la potion de ton autre main en nuage pendant 15 secondes.
grapple|Te tire vers le point touché.
guided_flight|Te lance où tu regardes, avec un atterrissage doux.
ice_bridge|Un pont de 3 sur 22 pousse devant toi, pendant 18 secondes.
phase_step|Clignement de 10 blocs, et aucun dégât pendant 3 secondes.
decoy|Laisse une copie de toi 7 secondes, te cache 6 secondes et te téléporte.
hunters_sight|Vision nocturne, invisibilité, et chaque créature à 48 blocs brille.
firewave|Une poussée bien plus forte, 6 dégâts et 7 secondes de feu.
freezing_gale|4 dégâts, gel complet, presque immobile pendant 10 secondes.
steam_burst|6 dégâts et une poussée, dans un nuage de vapeur.
chain_shock|Trempe les ennemis à 7 blocs. 8 dégâts, et autant à 6 autres.
singularity|Un point qui aspire tout à 9 blocs pendant 2 secondes, et l'électrise.
meteor|Une explosion venue du ciel. Avec Soi, tu plonges, et elle éclate où tu atterris.
sunlance|22 dégâts aux morts-vivants, 8 aux autres.
lifesteal|7 dégâts, et tu en récupères 60 %.
stasis|Fige les créatures 8 secondes, et les flèches en vol disparaissent.
disarm|4 dégâts. La cible lâche son arme et perd la moitié de son armure.
brittle|Plus d'armure du tout pendant 8 secondes, et 3 dégâts.
fire_bolt|Met le feu 2 secondes à ce qu'il touche. Allume et fait fondre les blocs.
ice_shard|Ralentit 3 secondes ce qu'il touche. Gèle l'eau.
blink_bolt|Tu arrives là où le trait se plante.
shooting_star|Le trait sème des lumières sur son chemin.
fire_beam|Une seconde de feu, et il cuit les objets posés là où il finit.
arc_beam|L'étincelle saute sur un ennemi de plus, pour 2 dégâts.
portal|Deux ouvertures, devant toi et au bout du rayon, pendant 10 secondes. Tout peut les traverser, dans les deux sens.
updraft|Un courant d'air le long du rayon pendant 10 secondes. Qui y entre est porté jusqu'au bout et se pose en douceur.
ward_orbit|Les lumières arrêtent les flèches et absorbent des coups.
magnet|Les objets et l'expérience alentour viennent à toi.
fireflies|Les lumières t'accompagnent et éclairent ton chemin.
guardians|Quand un ennemi approche, une lumière quitte le cercle et fonce sur lui.
"""

# The six currents: where they run, and what they give you, your spells and the land. Then the blends: made of, own gift.
CURRENTS = {
 "wind": ("Over all dry land, close to the ground.", "Speed.", "Projectiles fly 1.5 times as fast and as far.", "Grass and flowers sprout. Items and boats are carried along.",
          "Sur toute la terre ferme, près du sol.", "Vitesse.", "Les projectiles volent 1,5 fois plus vite et plus loin.", "Herbe et fleurs poussent. Objets et bateaux sont emportés."),
 "tide": ("Along rivers, swamps, beaches and seas.", "You heal slowly and breathe under water.", "What heals and protects is twice as strong.", "Fields stay wet and grow twice as fast. Fish gather.",
          "Le long des rivières, marais, plages et mers.", "Tu guéris lentement et respires sous l'eau.", "Ce qui soigne et protège est deux fois plus fort.", "Les champs restent humides et poussent deux fois plus vite. Les poissons se rassemblent."),
 "deep": ("Underground, out of every amethyst geode.", "You dig faster.", "Wands fill four times as fast.", "Amethyst crystals sprout on bare stone and deepslate.",
          "Sous terre, depuis chaque géode d'améthyste.", "Tu creuses plus vite.", "Les baguettes se rechargent quatre fois plus vite.", "Des cristaux d'améthyste poussent sur la pierre et l'ardoise nues."),
 "sky": ("Far above the clouds, near height 200.", "You jump high and falls don't hurt.", "Spells last twice as long.", "No monster appears under it.",
         "Bien au-dessus des nuages, vers la hauteur 200.", "Tu sautes haut et les chutes ne blessent pas.", "Les sorts durent deux fois plus longtemps.", "Aucun monstre n'apparaît dessous."),
 "ember": ("Through the Nether.", "Fire and lava don't hurt you.", "Attacks hit 25% harder.", "Cooks what is thrown in. Furnaces, campfires, basins and boilers within 5 blocks need no fuel.",
           "Dans le Nether.", "Le feu et la lave ne te blessent pas.", "Les attaques frappent 25 % plus fort.", "Cuit ce qu'on y jette. Fours, feux de camp, bassins et chaudières à 5 blocs n'ont plus besoin de carburant."),
 "void": ("Through the End.", "You see in the dark, and monsters notice you from half as far.", "Spells cost 30% less.", "Items float in it and never disappear.",
          "Dans l'End.", "Tu vois dans le noir, et les monstres te remarquent de deux fois moins loin.", "Les sorts coûtent 30 % de moins.", "Les objets y flottent et ne disparaissent jamais."),
}
BLENDS = {
 "storm": ("Wind and Tide.", "Lightning answers whoever strikes you.", "Vent et Marée.", "La foudre répond à qui te frappe."),
 "echo": ("Wind and Deep.", "Break an ore, and the whole vein breaks. Sneak to dig just one.", "Vent et Profondeurs.", "Casse un minerai, et tout le filon se casse. Accroupi, tu n'en casses qu'un."),
 "zephyr": ("Wind and Sky.", "Hold jump while you fall to glide.", "Vent et Ciel.", "Garde saut appuyé en tombant pour planer."),
 "sirocco": ("Wind and Ember.", "Running leaves a wake of fire that only burns enemies.", "Vent et Braise.", "Courir laisse un sillage de feu qui ne brûle que les ennemis."),
 "mirage": ("Wind and Void.", "Sneak and you are invisible.", "Vent et Vide.", "Accroupi, tu es invisible."),
 "verdant": ("Tide and Deep.", "Harvests give twice as much, and geode sowers grow amethyst 3 times as fast.", "Marée et Profondeurs.", "Les récoltes donnent le double, et les semeurs de géodes font pousser l'améthyste 3 fois plus vite."),
 "aurora": ("Tide and Sky.", "Your healing also reaches the friends around you.", "Marée et Ciel.", "Tes soins touchent aussi les amis autour de toi."),
 "steam": ("Tide and Ember.", "Its pylons superheat boilers and basins within 5 blocks, without fuel.", "Marée et Braise.", "Ses pylônes surchauffent chaudières et bassins à 5 blocs, sans carburant."),
 "abyss": ("Tide and Void.", "Once a minute, a deadly blow leaves you one heart instead.", "Marée et Vide.", "Une fois par minute, un coup mortel te laisse un cœur."),
 "prism": ("Deep and Sky.", "Ores nearby glow through the stone.", "Profondeurs et Ciel.", "Les minerais proches brillent à travers la pierre."),
 "forge": ("Deep and Ember.", "What you wear and hold repairs itself.", "Profondeurs et Braise.", "Ce que tu portes et tiens se répare tout seul."),
 "gravity": ("Deep and Void.", "Items within 16 blocks fly to you.", "Profondeurs et Vide.", "Les objets à 16 blocs volent vers toi."),
 "sun": ("Sky and Ember.", "The undead around you burn, even at night.", "Ciel et Braise.", "Les morts-vivants autour de toi brûlent, même la nuit."),
 "star": ("Sky and Void.", "One spell in five costs nothing.", "Ciel et Vide.", "Un sort sur cinq ne coûte rien."),
 "ruin": ("Ember and Void.", "Every enemy you defeat fills your wands.", "Braise et Vide.", "Chaque ennemi vaincu recharge tes baguettes."),
 "unison": ("All six at once.", "Spells cost nothing and are twice as strong. A Heartglass nexus that holds it lets you fly and command the weather.", "Les six à la fois.", "Les sorts ne coûtent rien et sont deux fois plus forts. Un nexus de Verrecœur qui le tient te fait voler et commander la météo."),
}


def rows(en, fr):
    french = {l.split("|")[0]: l.split("|")[1:] for l in FR.strip().splitlines()}
    assert set(french) == set(D), set(french) ^ set(D)
    for g, more in D.items():
        assert len(more) == len(french[g]), (g, len(more), len(french[g]))
        k = f"glyph.gyromancy.{g.lower()}.more"
        en[k] = "\n".join(f"{a}::{b}" for a, b in more.items())
        fr[k] = "\n".join(f"{LABELS[a]}::{b}" for a, b in zip(more, french[g]))
    pairs = dict(l.split("|") for l in PAIRS_FR.strip().splitlines())
    assert set(pairs) == set(PAIRS)
    for p in PAIRS:
        en[f"reaction.gyromancy.{p}.more"], fr[f"reaction.gyromancy.{p}.more"] = PAIRS[p], pairs[p]
    for c, t in CURRENTS.items():
        for i, part in enumerate(("where", "you", "magic", "land")):
            en[f"current.gyromancy.{c}.{part}"], fr[f"current.gyromancy.{c}.{part}"] = t[i], t[i + 4]
    for c, t in BLENDS.items():
        for i, part in enumerate(("where", "gift")):
            en[f"current.gyromancy.{c}.{part}"], fr[f"current.gyromancy.{c}.{part}"] = t[i], t[i + 2]
