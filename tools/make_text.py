"""All text, in English and French. One line per glyph: name, what it does, and the riddle shown while it is locked."""
from pixel import ASSETS, save_json

GLYPHS = """
flame|Flame|Flamme|Burns creatures and lights things. Smelts items on the ground.|Brûle les créatures et allume. Fait fondre les objets au sol.|Carry the earth's own fire in a bucket.|Porte le feu de la terre dans un seau.
mend|Mend|Soin|Heals, repairs worn gear a little, and makes tools on the ground like new. Hurts the undead.|Soigne, répare un peu l'équipement porté et remet à neuf les outils posés au sol. Blesse les morts-vivants.|Two of a kind, and soon a third.|Deux d'une même espèce, et bientôt un troisième.
grow|Grow|Pousse|Grows crops, trees, young animals and amethyst.|Fait grandir cultures, arbres, jeunes animaux et améthyste.|Give something small to the soil.|Confie une petite chose à la terre.
push|Push|Poussée|Throws creatures away and shoves blocks.|Repousse les créatures et fait glisser les blocs.|Let a machine make the wind.|Laisse une machine faire le vent.
lift|Lift|Envol|Throws upwards, with a soft landing.|Projette vers le haut, puis fait retomber en douceur.|Build something the breeze can turn.|Construis ce que la brise fait tourner.
explode|Explode|Explosion|Blows up. You are never hurt by your own blast.|Explose. Ta propre explosion ne te blesse jamais.|Silence thirty that hiss.|Fais taire trente de ceux qui sifflent.
generate|Generate|Création|Makes a common block: cobblestone, or the one in your other hand.|Crée un bloc courant : pierre taillée ou celui de ton autre main.|Let many small hands craft as one.|Que plusieurs petites mains fabriquent ensemble.
transform|Transform|Mutation|Turns blocks and creatures into their next of kin.|Change blocs et créatures en leur plus proche parent.|Send something through a changed wind.|Fais passer un objet dans un vent transformé.
yield|Yield|Abondance|Harvests ripe crops without uprooting them, digs ores with luck.|Récolte sans arracher et creuse les minerais avec chance.|Two great wheels that never touch.|Deux grandes roues qui ne se touchent jamais.
scatter|Scatter|Dispersion|Throws creatures and items every way. Empties chests a little.|Projette créatures et objets partout. Vide un peu les coffres.|Let your goods fall straight down.|Laisse tes biens tomber tout droit.
apply|Apply|Application|Uses what your other hand holds: potion, seeds, dye.|Utilise l'objet de ton autre main : potion, graines, teinture.|Something is brewing.|Quelque chose mijote.
hasten|Hasten|Hâte|Speeds up creatures, machines and growth.|Accélère créatures, machines et croissance.|Change speed without changing source.|Change de vitesse sans changer de source.
shield|Shield|Bouclier|Protects, turns arrows away, and builds glass wards.|Protège, renvoie les flèches et dresse des vitres magiques.|Send an arrow back empty.|Fais échouer une flèche.
light|Light|Lumière|Hangs a light in the air. Burns the undead.|Suspend une lumière. Brûle les morts-vivants.|Close your eyes until morning.|Ferme les yeux jusqu'au matin.
seek|Seek|Quête|Shows ores, chests and geodes through walls.|Montre minerais, coffres et géodes à travers les murs.|Follow the eye that flies.|Suis l'œil qui vole.
water|Water|Eau|Places water, soaks creatures and washes items.|Place de l'eau, trempe les créatures et lave les objets.|Move water without a bucket.|Déplace l'eau sans seau.
storm|Storm|Foudre|Strikes with lightning, twice as hard on the soaked.|Frappe d'un éclair, deux fois plus fort sur ce qui est trempé.|Shelter a friend from the sky's anger.|Protège un ami de la colère du ciel.
blink|Blink|Clignement|Teleports you where it lands, or swaps you with a creature.|Te téléporte où il touche, ou t'échange avec une créature.|Walk through a purple door.|Franchis une porte violette.
frost|Frost|Givre|Freezes creatures, water and lava.|Gèle créatures, eau et lave.|Where fire and water meet, stone turns black.|Là où feu et eau se croisent, la pierre noircit.
harm|Harm|Blessure|Plain, strong damage.|Des dégâts simples et forts.|Win your first fight.|Gagne ton premier combat.
wither|Wither|Flétrissure|Withers creatures and kills plants. Haunts items.|Flétrit les créatures et tue les plantes. Hante les objets.|Feel the black rose, and live.|Subis la rose noire et survis.
pull|Pull|Traction|Draws creatures, items and blocks to you.|Attire créatures, objets et blocs vers toi.|Take something from the water.|Tire quelque chose de l'eau.
slam|Slam|Écrasement|Smashes to the ground, crushes stone and presses items.|Plaque au sol, broie la pierre et presse les objets.|A heavy hand falls on metal.|Une main lourde tombe sur le métal.
implode|Implode|Implosion|Drags everything to one point and digs it out.|Aspire tout en un point et le creuse.|Drink a lake through a rope.|Bois un lac par une corde.
break|Break|Brisure|Digs like an iron pickaxe. Stronger digs deeper. Mills items.|Creuse comme une pioche en fer, mieux avec Force. Moud les objets.|Open the grey skin of the world.|Ouvre la peau grise du monde.
revert|Revert|Retour en arrière|Undoes: effects, rust, grass, bricks. Cures zombie villagers.|Défait effets, rouille, herbe et briques. Guérit les zombies-villageois.|Give someone back their life.|Rends sa vie à quelqu'un.
condense|Condense|Condensation|Packs items into blocks and shrinks creatures.|Compacte les objets en blocs et rétrécit les créatures.|Make nine into one with force.|Fais de neuf un seul, par la force.
gather|Gather|Récolte|Items and experience fly to you.|Objets et expérience volent vers toi.|Open a small mouth on a machine.|Ouvre une petite bouche sur une machine.
strip|Strip|Dépouillement|Strips bark, rust and wax, shears, and removes good effects.|Retire écorce, rouille et cire, tond et ôte les bons effets.|Feed a tree to a turning tooth.|Donne un arbre à une dent qui tourne.
slow|Slow|Lenteur|Slows creatures a lot.|Ralentit fortement les créatures.|Slide down something sweet.|Glisse le long de quelque chose de sucré.
expose|Expose|Mise à nu|Halves armor and lights up the target.|Réduit l'armure de moitié et éclaire la cible.|Turn the raider's weapon on him.|Retourne l'arme du pillard contre lui.
shade|Shade|Ombre|Blinds, makes monsters forget you, and puts out lights.|Aveugle, fait oublier ta présence et éteint les lumières.|Ring what should stay silent.|Sonne ce qui devrait rester muet.
veil|Veil|Voile|Hides you. Makes blocks passable for a few seconds.|Te cache. Rend les blocs traversables quelques secondes.|Hide in the humblest box.|Cache-toi dans la plus humble des boîtes.
parch|Parch|Assèchement|Removes water and lava, and dries out sea creatures.|Retire eau et lave et dessèche les créatures marines.|Empty what you filled.|Vide ce que tu as rempli.
silence|Silence|Silence|Stops shots, teleports and creeper blasts.|Empêche tirs, téléportations et explosions de creepers.|Pass by the one who only listens.|Passe devant celui qui ne fait qu'écouter.
summon|Summon|Invocation|Calls a spectral wolf, or a golem if the spell is strong.|Appelle un loup spectral, ou un golem si le sort est puissant.|Build your own guardian.|Construis ton propre gardien.
touch|Touch|Contact|A target: the one thing you look at, within reach.|Une cible : la chose que tu regardes, à portée de bras.|The first table is the first step.|La première table est le premier pas.
bolt|Bolt|Trait|Flies until it meets something, and strikes it.|Vole jusqu'à toucher quelque chose, et le frappe.|Let something fly from a string.|Laisse filer quelque chose d'une corde.
beam|Beam|Rayon|A ray that strikes at once.|Un rayon qui frappe aussitôt.|Hit the very heart, from afar.|Touche le cœur exact, de loin.
burst|Burst|Onde|||Give water some strength.|Donne de la force à l'eau.
area|Area|Zone|Opens a target into a zone. Makes a projectile larger.|Ouvre une cible en zone. Grossit un projectile.|Dress wood in alloy.|Habille le bois d'alliage.
aura|Aura|Aura|||Light a pillar toward the sky.|Allume un pilier vers le ciel.
wall|Wall|Mur|||Cover your chest in iron.|Couvre ta poitrine de fer.
trail|Trail|Sillage|||Work while you travel.|Travaille en voyageant.
rain|Rain|Pluie|||Throw away the sea king's fork.|Jette la fourche du roi des mers.
orbit|Orbit|Orbite|Three lights that turn around someone and strike.|Trois lumières qui tournent autour de quelqu'un et frappent.|Turn like the hands of a clock.|Tourne comme les aiguilles d'une horloge.
dome|Dome|Dôme|||Dress for the bottom of the sea.|Habille-toi pour le fond des mers.
zenith|Zenith|Zénith|||Rise without meaning to.|Élève-toi sans le vouloir.
self|Self|Soi|A target: you. After a trigger, whatever was hit.|Une cible : toi. Après un déclencheur, ce qui a été touché.|Better tools make a better you.|De meilleurs outils font un meilleur toi.
sight|Gaze|Regard|||The first table is the first step.|La première table est le premier pas.
attacker|Whoever hit me|Mon agresseur|The last creature that hurt you.|La dernière créature qui t'a blessé.|Send an arrow back empty.|Fais échouer une flèche.
closest|Closest|Plus proche|A target: the nearest thing the spell is about.|Une cible : la chose la plus proche qui concerne le sort.|Win your first fight.|Gagne ton premier combat.
weakest|Weakest first|Le plus faible|Aims at the enemy with the least health.|Vise l'ennemi qui a le moins de vie.|Win when only half a heart still beats.|Gagne avec un demi-cœur qui bat encore.
enemies|Foes|Ennemis|Only enemies.|Seulement les ennemis.|Make a whole village fear its hunters.|Abats le chef de ceux qui chassent les villages.
allies|Friends|Amis|Only you, players, villagers, golems and pets.|Seulement toi, joueurs, villageois, golems et compagnons.|Agree on a price.|Mets-toi d'accord sur un prix.
pets|My pets|Mes compagnons|Only the animals you tamed.|Seulement les animaux que tu as apprivoisés.|Make a friend with four legs.|Fais-toi un ami à quatre pattes.
beasts|All my beasts|Toutes mes bêtes|Every animal around.|Tous les animaux autour.|Ten friends, one after another.|Dix amis, l'un après l'autre.
crops|Crops|Cultures|Only crops, and only ripe ones when you harvest.|Seulement les cultures, et seulement mûres pour récolter.|Give something small to the soil.|Confie une petite chose à la terre.
ores|Ores|Minerais|Only ores.|Seulement les minerais.|Draw metal out of stone.|Tire le métal de la pierre.
vein|Whole vein|Filon entier|Every connected block of the same kind.|Tous les blocs identiques qui se touchent.|Wear the hardest light.|Porte la lumière la plus dure.
items|Items|Objets|Only items lying on the ground.|Seulement les objets posés au sol.|Open a small mouth on a machine.|Ouvre une petite bouche sur une machine.
machines|Machines|Machines|Only machines and other working blocks.|Seulement les machines et blocs qui travaillent.|See what engineers see.|Vois ce que voient les ingénieurs.
containers|Containers|Conteneurs|Only chests and other storage.|Seulement coffres et rangements.|Send a parcel.|Envoie un colis.
marked|Marked spot|Lieu marqué|The block you marked: sneak and use your wand on it.|Le bloc marqué : accroupi, utilise ta baguette dessus.|Teach a needle to love a stone.|Apprends à une aiguille à aimer une pierre.
wider|Wider|Ampleur|Half as wide again.|Une fois et demie plus large.|Dress wood in alloy.|Habille le bois d'alliage.
stronger|Stronger|Force|Half as strong again. A zone becomes a Zenith.|Une fois et demie plus fort. Une zone devient un Zénith.|Grind something down.|Réduis quelque chose en poudre.
longer|Longer|Durée|Makes it last.|Fait durer.|Let the road do the walking.|Laisse la route marcher à ta place.
faster|Faster|Vitesse|Makes it quicker. Self becomes a Trail, a zone a Wall.|Rend plus rapide. Soi devient un Sillage, une zone un Mur.|Put a river to work.|Mets une rivière au travail.
gentle|Gentle|Douceur|Half as strong, spares friends, and digs with a silk touch.|Deux fois moins fort, épargne les amis, creuse en douceur.|Take honey without a sting.|Prends le miel sans être piqué.
chain|Chain|Chaîne|Jumps on to three more creatures.|Saute sur trois autres créatures.|One arrow, two shadows.|Une flèche, deux ombres.
split|Split|Division|Fires two, side by side.|En lance deux, côte à côte.|Teach one arm many places.|Apprends plusieurs places à un seul bras.
delayed|Delayed|Retard|Leaves after a second and a half.|Part après une seconde et demie.|Hang time on a wall.|Accroche le temps au mur.
bounce|Bounce|Rebond|Bounces three times.|Rebondit trois fois.|Fly as far as a spring allows.|Vole aussi loin qu'un ressort le permet.
pierce|Pierce|Perforation|Goes through creatures and blocks.|Traverse créatures et blocs.|Win a duel at fifty paces.|Gagne un duel à cinquante pas.
linger|Linger|Persistance|Leaves a pool of magic behind.|Laisse une flaque de magie derrière lui.|Bottle an ending.|Mets une fin en bouteille.
return|Return|Retour|Comes back and strikes again.|Revient et frappe à nouveau.|Reach further than your arm.|Tends plus loin que ton bras.
reflect|Reflect|Réflexion|Sends projectiles back to their owner.|Renvoie les projectiles à leur auteur.|Give the crying ghost its own fire.|Rends son propre feu au fantôme qui pleure.
homing|Homing|Guidage|Bends toward an enemy.|Se courbe vers un ennemi.|Bring a warm friend to a cold world.|Amène un ami brûlant dans un monde froid.
echo|Echo|Écho|Fires again a second later, at half strength.|Se relance une seconde plus tard, à moitié force.|Give steam a voice.|Donne une voix à la vapeur.
impact|Impact|Impact|Where the spell hits, the next one begins.|Là où le sort touche, le suivant commence.|A bow that waits for you.|Un arc qui t'attend.
timer|Timer|Minuterie|After one second, the next spell begins.|Après une seconde, le sort suivant commence.|Command from a distance.|Commande à distance.
fade|Fade|Extinction|When the spell ends, the next one begins.|Quand le sort s'éteint, le suivant commence.|Take the darkest head.|Prends la tête la plus noire.
pair|Pair|Paire|Fires the next two spells together.|Lance les deux sorts suivants ensemble.|Greet a brass hand.|Salue une main de laiton.
trio|Trio|Trio|Fires the next three spells together.|Lance les trois sorts suivants ensemble.|Make dinner collide.|Fais entrer ton dîner en collision.
turn|Turn|Retournement|Effects after it are read the other way, until the next Turn or the shape.|Les effets suivants se lisent dans l'autre sens, jusqu'au prochain Retournement ou à la forme.|Dress wood in copper.|Habille le bois de cuivre.
if|If|Si|Fires only when its target is there. Without a target: when you are badly hurt.|Ne part que si sa cible est là. Sans cible : si tu es gravement blessé.|Dress wood in brass.|Habille le bois de laiton.
else|Else|Sinon|Fires instead of the If spell just before it.|Part à la place du sort Si juste avant lui.|Dress wood in brass.|Habille le bois de laiton.
repeat|Repeat|Répétition|Fires three times in a row.|Se lance trois fois de suite.|Build a hand that never tires.|Construis une main qui ne se fatigue jamais.
wait|Wait|Attente|Waits up to ten seconds for its target.|Attend sa cible jusqu'à dix secondes.|Fill a red flower with light.|Remplis de lumière une fleur rouge.
sense|Sense|Perception|Stronger for each target nearby.|Plus fort pour chaque cible proche.|Make a wall tell what it knows.|Fais dire à un mur ce qu'il sait.
count|Count|Décompte|Every third cast is three times stronger.|Un lancer sur trois est trois fois plus fort.|Measure the strain.|Mesure l'effort.
remember|Remember|Mémoire|Strikes where your last spell landed.|Frappe là où ton dernier sort a touché.|Assemble what takes patience.|Assemble ce qui demande de la patience.
"""

REACTIONS = """
firewave|Firewave|Vague de feu|freezing_gale|Freezing Gale|Bise glaciale|ice_bridge|Ice Bridge|Pont de glace|hot_harvest|Hot Harvest|Récolte brûlante
motherlode|Motherlode|Filon-mère|clean_mining|Clean Mining|Minage propre|chain_shock|Chain Shock|Choc en chaîne|singularity|Singularity|Singularité
meteor|Meteor|Météore|quiet_blast|Quiet Blast|Souffle muet|sunlance|Sunlance|Lance solaire|lifesteal|Lifesteal|Vol de vie
second_wind|Second Wind|Second souffle|phase_step|Phase Step|Pas de phase|decoy|Decoy|Leurre|guided_flight|Guided Flight|Vol guidé
fortress|Fortress|Forteresse|rot_bloom|Rot Bloom|Floraison noire|steam_burst|Steam Burst|Jet de vapeur|stasis|Stasis|Stase
disarm|Disarm|Désarmement|hunters_sight|Hunter's Sight|Œil du chasseur|doubled_alchemy|Doubled Alchemy|Alchimie double|living_rain|Living Rain|Pluie vivante
grapple|Grapple|Grappin|supply_drop|Supply Drop|Ravitaillement|potion_mist|Potion Mist|Brume de potion|brittle|Brittle|Fragilité|undo|Undo|Annulation
fire_bolt|Fire Bolt|Trait de feu|ice_shard|Ice Shard|Éclat de glace|blink_bolt|Blink Bolt|Trait passeur|shooting_star|Shooting Star|Étoile filante
fire_beam|Fire Beam|Rayon ardent|arc_beam|Arc Beam|Arc électrique|portal|Portal|Portail|updraft|Updraft|Courant d'air
ward_orbit|Guarding Lights|Lumières gardiennes|magnet|Magnet|Aimant|fireflies|Fireflies|Lucioles|guardians|Guardian Lights|Lumières chasseuses
"""

OTHER = """
itemGroup.gyromancy|Create: Gyromancy|Create: Gyromancy
item.gyromancy.wand|Wand|Baguette
item.gyromancy.grimoire|Grimoire|Grimoire
item.gyromancy.grimoire.how|Every glyph, combination and current, explained|Chaque glyphe, combinaison et courant, expliqués
item.gyromancy.wand.charge|Charge: %s / %s|Charge : %s / %s
item.gyromancy.wand.slots|%s glyphs per ring|%s glyphes par anneau
item.gyromancy.wand.empty|No spell yet: put it on a singing stand|Pas encore de sort : pose-la sur un socle chantant
item.gyromancy.handle.info|Holds %s charge|Contient %s de charge
item.gyromancy.part.how|Screw it onto a wand on a singing stand|À visser sur une baguette, sur un socle chantant
item.gyromancy.andesite_handle|Andesite Handle|Manche en andésite
item.gyromancy.copper_handle|Copper Handle|Manche en cuivre
item.gyromancy.brass_handle|Brass Handle|Manche en laiton
item.gyromancy.precision_handle|Precision Handle|Manche de précision
item.gyromancy.sturdy_handle|Sturdy Handle|Manche robuste
item.gyromancy.heartglass_handle|Heartglass Handle|Manche en Verrecœur
item.gyromancy.amethyst_jewel|Amethyst Jewel|Joyau d'améthyste
item.gyromancy.resonant_jewel|Resonant Jewel|Joyau résonant
item.gyromancy.radiant_jewel|Radiant Jewel|Joyau radieux
item.gyromancy.geared_jewel|Geared Jewel|Joyau à engrenage
item.gyromancy.sovereign_jewel|Sovereign Jewel|Joyau souverain
item.gyromancy.heartglass_jewel|Heartglass Jewel|Joyau de Verrecœur
item.gyromancy.plain_gear|Plain Wand Gear|Engrenage simple de baguette
item.gyromancy.steady_gear|Steady Wand Gear|Engrenage constant de baguette
item.gyromancy.twin_gear|Twin Wand Gear|Engrenage jumeau de baguette
gear.gyromancy.plain|One spell per circle|Un sort par cercle
gear.gyromancy.steady|No pause when the ring starts over|Aucune pause quand l'anneau recommence
gear.gyromancy.twin|Two spells per circle|Deux sorts par cercle
item.gyromancy.rune|Rune|Rune
item.gyromancy.rune.of|Rune: %s|Rune : %s
item.gyromancy.rune.how|Set it on the hub of a spell wheel|À poser sur le moyeu d'une roue à sorts
item.gyromancy.blank_rune|Blank Rune|Rune vierge
item.gyromancy.rune_chisel|Rune Chisel|Ciseau à runes
block.gyromancy.andesite_hub|Andesite Hub|Moyeu en andésite
block.gyromancy.brass_hub|Brass Hub|Moyeu en laiton
block.gyromancy.sturdy_hub|Sturdy Hub|Moyeu robuste
block.gyromancy.reader|Rune Reader|Lecteur de runes
gyromancy.wheel.runes|Runes: %s / %s|Runes : %s / %s
gyromancy.wheel.spells|Spells on this wheel: %s|Sorts sur cette roue : %s
gyromancy.wheel.no_hub|No wheel behind it|Aucune roue derrière lui
gyromancy.wheel.rhythm|%s casts per minute|%s lancers par minute
block.gyromancy.singing_stand|Singing Stand|Socle chantant
block.gyromancy.ward_glass|Ward Glass|Verre de garde
block.gyromancy.mote_light|Floating Light|Lumière flottante
block.gyromancy.veiled_block|Veiled Block|Bloc voilé
entity.gyromancy.spell_bolt|Spell|Sort
entity.gyromancy.spell_zone|Spell|Sort
effect.gyromancy.soaked|Soaked|Trempé
effect.gyromancy.silenced|Silenced|Réduit au silence
effect.gyromancy.exposed|Exposed|À nu
effect.gyromancy.shrunk|Shrunk|Rétréci
item.gyromancy.turning_gear|Balance Wand Gear|Engrenage balancier de baguette
gear.gyromancy.turning|Spells cost 15%% less|Les sorts coûtent 15 %% de moins
gyromancy.no_chest|No chest nearby|Aucun coffre à proximité
gyromancy.clue.empty|This ring is empty|Cet anneau est vide
gyromancy.clue.asleep|%s sleeps for now: nobody can wake it|%s dort pour l'instant : personne ne peut l'éveiller
gyromancy.clue.no_target|A spell starts with a target, not with %s: Touch, Self or Closest|Un sort commence par une cible, pas par %s : Contact, Soi ou Plus proche
gyromancy.clue.nothing|%s waits for a projectile or an effect|%s attend un projectile ou un effet
gyromancy.clue.area_first|%s says nothing about %s alone: write Area before it|%s ne dit rien sur %s seul : écris Zone avant lui
gyromancy.clue.no_form|A zone of %s can't take %s|Une zone de %s ne peut pas recevoir %s
gyromancy.clue.after_shot|%s belongs right after a projectile|%s se place juste après un projectile
gyromancy.clue.after_effect|%s belongs after the effect|%s se place après l'effet
gyromancy.clue.not_on_shot|%s changes nothing about %s|%s ne change rien à %s
gyromancy.clue.shot_target|%s can't leave from you towards you: give it Touch or Closest|%s ne peut pas partir de toi vers toi : donne-lui Contact ou Plus proche
gyromancy.clue.settle_shot|%s stands too early: write it after %s|%s arrive trop tôt : écris-le après %s
gyromancy.clue.widen_target|%s belongs right after %s, before the effect|%s se place juste après %s, avant l'effet
gyromancy.clue.useless|%s changes nothing about %s|%s ne change rien à %s
gyromancy.clue.too_many|Three times %s is the most|Trois fois %s, c'est le maximum
gyromancy.clue.two_filters|%s and %s can't both choose|%s et %s ne peuvent pas choisir tous les deux
gyromancy.clue.filter_late|%s stands too late: write it right after %s|%s arrive trop tard : écris-le juste après %s
gyromancy.clue.filter_effect|%s has nothing to do on %s|%s n'a rien à faire sur %s
gyromancy.clue.not_in_you|There is nothing for %s in you|Il n'y a rien pour %s en toi
gyromancy.clue.no_self|%s does nothing to you: aim it with Touch|%s ne te fait rien : vise avec Contact
gyromancy.clue.no_pair|%s and %s don't know each other: one effect per spell|%s et %s ne se connaissent pas : un seul effet par sort
gyromancy.clue.no_charm|%s can't carry %s inside: write Impact, a target, then the effect|%s ne peut pas porter %s en lui : écris Impact, une cible, puis l'effet
gyromancy.clue.three_effects|%s is one effect too many|%s est un effet de trop
gyromancy.clue.two_shots|%s is one projectile too many|%s est un projectile de trop
gyromancy.clue.shot_late|%s comes before the effect|%s se place avant l'effet
gyromancy.clue.loose_trigger|%s waits for a new spell, starting with its own target|%s attend un nouveau sort, qui commence par sa propre cible
gyromancy.clue.two_triggers|%s and %s can't both release the next spell|%s et %s ne peuvent pas libérer tous les deux la suite
gyromancy.clue.chain_too_long|%s comes too late: three spells in a chain at most|%s arrive trop tard : trois sorts à la chaîne au maximum
gyromancy.clue.loose_group|%s waits for more spells|%s attend d'autres sorts
gyromancy.clue.nested_group|%s can't stand inside %s|%s ne peut pas se placer dans %s
gyromancy.clue.strain|Too much strain: this spell would fire more than 32 times|Trop d'effort : ce sort partirait plus de 32 fois
gyromancy.clue.nobody|Nothing to aim at|Rien à viser
gyromancy.book.kind.0|Targets and filters|Cibles et filtres
gyromancy.book.kind.1|Projectiles and settings|Projectiles et réglages
gyromancy.book.kind.2|Effects that hurt|Effets qui blessent
gyromancy.book.kind.3|Other effects|Autres effets
gyromancy.book.kind.4|Triggers and groups|Déclencheurs et groupes
gyromancy.book.tab.charms|Enchanted projectiles|Projectiles enchantés
gyromancy.book.you|For you|Pour toi
gyromancy.book.magic|For your spells|Pour tes sorts
gyromancy.book.land|For the land|Pour la terre
gyromancy.book.blend|Woven from|Tissé de
gyromancy.book.gift|Its own gift|Son don à lui
gyromancy.book.both|You also keep everything its two currents do.|Tu gardes aussi tout ce que font ses deux courants.
gyromancy.book.unison|You also keep everything the six currents do.|Tu gardes aussi tout ce que font les six courants.
gyromancy.book.price|Price: %s|Prix : %s
gyromancy.book.combines|Combines with|Se combine avec
gyromancy.book.pairs.how|Write these two side by side, in any order.|Écris ces deux-là côte à côte, dans l'ordre que tu veux.
gyromancy.book.charms.how|Write the effect right after the projectile or its settings.|Écris l'effet juste après le projectile ou ses réglages.
gyromancy.book.sunwise|Right circle|Cercle droit
gyromancy.book.widdershins|Left circle|Cercle gauche
gyromancy.book.start|Where, then what: a target first, then an effect. A setting changes the glyph before it.|Où, puis quoi : d'abord une cible, puis un effet. Un réglage change le glyphe qui le précède.
gyromancy.book.draft|A draft. A stand nearby shows it in pale ink.|Un brouillon. Un socle proche le montre en encre pâle.
gyromancy.book.copy|Copy|Copier
gyromancy.book.paste|Paste|Coller
gyromancy.book.copied|Copied. Paste it anywhere to share it.|Copié. Colle-le où tu veux pour le partager.
gyromancy.book.pasted|Here it is|Le voici
gyromancy.book.pasted_unknown|Here it is. You don't know all of its glyphs yet.|Le voici. Tu n'en connais pas encore tous les glyphes.
gyromancy.book.not_a_spell|This text is no spell|Ce texte n'est pas un sort
gyromancy.configuration.title|Create: Gyromancy|Create: Gyromancy
gyromancy.configuration.section.gyromancy.client.toml|Your settings|Tes réglages
gyromancy.configuration.section.gyromancy.client.toml.title|Your settings|Tes réglages
gyromancy.configuration.melody|Volume of spell melodies (%%)|Volume des mélodies de sorts (%%)
gyromancy.configuration.melody.tooltip|Every glyph has a note, so every spell has a tune. 0 turns it off.|Chaque glyphe a sa note, donc chaque sort a son air. 0 l'éteint.
gyromancy.clue.charge|Not enough charge: %s needed|Pas assez de charge : il en faut %s
gyromancy.book.tab.pairs|Combinations|Combinaisons
gyromancy.book.tab.currents|Currents|Courants
gyromancy.book.page.explain|Explain|Lire
gyromancy.book.page.ring|Try a ring|Essayer
gyromancy.book.unlock|To unlock it|Pour l'obtenir
gyromancy.book.unlocked|You know it|Tu le connais
gyromancy.book.where|Where|Où
gyromancy.book.draw|Draw it to learn it|Trace-le pour l'apprendre
gyromancy.book.free|Draw any glyph here|Trace un glyphe ici
gyromancy.book.locked|Locked|Verrouillé
gyromancy.book.cost|%s charge|%s de charge
gyromancy.stand.start|Trace a glyph in the lights with a chisel, or press a rune on a slot|Trace un glyphe dans les lumières au ciseau, ou presse une rune sur une case
gyromancy.stand.trace|Hold the button and follow the lights with your gaze|Garde le bouton enfoncé et suis les lumières du regard
gyromancy.stand.tools|Hold a rune chisel or a rune to write|Prends un ciseau à runes ou une rune pour écrire
gyromancy.stand.erase|(left click: erase)|(clic gauche : effacer)
gyromancy.stand.locked|This glyph hasn't revealed itself to you yet|Ce glyphe ne s'est pas encore révélé à toi
gyromancy.stand.unknown|This stroke means nothing|Ce tracé ne veut rien dire
gyromancy.stand.unscrew|Turn the stand counterclockwise to take the wand apart|Fais tourner le socle dans le sens antihoraire pour démonter la baguette
gyromancy.stand.unscrewing|The wand comes apart|La baguette se démonte
gyromancy.book.remove|Right click to remove|Clic droit pour retirer
gyromancy.toast.one|New magic discovered|Nouvelle magie découverte
advancements.gyromancy.root.title|Create: Gyromancy|Create: Gyromancy
advancements.gyromancy.root.desc|Write your first grimoire|Écris ton premier grimoire
advancements.gyromancy.withered.title|What the Rose Said|Ce que disait la rose
advancements.gyromancy.withered.desc|Survive the Wither effect until it ends|Survis à l'effet Wither jusqu'à sa fin
advancements.gyromancy.creepers.title|Quiet at Last|Enfin le calme
advancements.gyromancy.creepers.desc|Kill 30 creepers|Tue 30 creepers
advancements.gyromancy.half_heart.title|Half a Beat|Un demi-battement
advancements.gyromancy.half_heart.desc|Win a fight with half a heart left|Gagne un combat avec un demi-cœur
advancements.gyromancy.tamer.title|Ten Good Friends|Dix bons amis
advancements.gyromancy.tamer.desc|Tame 10 animals|Apprivoise 10 animaux
subtitles.gyromancy.cast|Wand chimes|Une baguette tinte
subtitles.gyromancy.fizzle|Wand grinds|Une baguette grince
subtitles.gyromancy.blink|Something blinks away|Quelque chose se téléporte
subtitles.gyromancy.ink|Glyph resonates|Un glyphe résonne
subtitles.gyromancy.learn|Crystals sing|Des cristaux chantent
subtitles.gyromancy.page|Page turns|Une page se tourne
subtitles.gyromancy.zenith|The sky falls|Le ciel tombe
"""


def main():
    en, fr = {}, {}
    glyphs = [r.split("|") for r in GLYPHS.strip().splitlines()]
    assert len(glyphs) == 92 and all(len(g) == 7 for g in glyphs), [g for g in glyphs if len(g) != 7]
    for g, ne, nf, de, df, re, rf in glyphs:
        k = "glyph.gyromancy." + g
        en.update({k: ne, k + ".desc": de, k + ".riddle": re})
        fr.update({k: nf, k + ".desc": df, k + ".riddle": rf})
    names = [w for row in REACTIONS.strip().splitlines() for w in row.split("|")]
    assert len(names) == 41 * 3, len(names)
    for i in range(0, len(names), 3):
        en["reaction.gyromancy." + names[i]], fr["reaction.gyromancy." + names[i]] = names[i + 1:i + 3]
    for row in OTHER.strip().splitlines():
        k, a, b = row.split("|")
        en[k], fr[k] = a, b
    import stuff_text
    stuff_text.rows(en, fr)
    import make_ponder
    make_ponder.words(en, fr)
    import codex
    codex.rows(en, fr)
    save_json(ASSETS + "/lang/en_us.json", en)
    save_json(ASSETS + "/lang/fr_fr.json", fr)
    print("ok text", len(en))


if __name__ == "__main__":
    main()
