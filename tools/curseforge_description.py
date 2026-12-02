#!/usr/bin/env python3
"""Génère docs/curseforge-description.html : description CurseForge, anglais puis français.

Chaque section commence par sa bannière (docs/identite/categories/*.png), suivie d'infos et de la liste des
mods de la catégorie. Une bannière peut regrouper plusieurs groupes de mods (histoire, survie et quêtes par
exemple) : chacun garde son texte et sa liste sous un sous-titre. La liste vient de pack/mods.lock.json : un mod qui n'a pas de phrase ici est refusé,
et un mod du lock absent de la page aussi.

    python tools/curseforge_description.py            # écrit la page
    python tools/curseforge_description.py --verif    # contrôle la page déjà écrite (mods, balises, tirets, emoji)

Les images ne sont pas hébergées : la page contient URL_A_REMPLACER/<nom>.png à remplacer par l'adresse
CurseForge de chaque image téléversée (voir docs/identite/categories/LISEZMOI.md).
"""
import argparse
import html
import json
import re
import sys
from html.parser import HTMLParser
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools" / "identite"))
from categories_data import SECTIONS, BANNIERES, NOMS_GROUPES, groupe_of, ASSIGN, counts  # noqa: E402

LOCK = ROOT / "pack" / "mods.lock.json"
PAGE = ROOT / "docs" / "curseforge-description.html"
PH = "URL_A_REMPLACER"
# Images déjà téléversées dans la galerie CurseForge (adresse media.forgecdn.net). Une image absente d'ici
# garde l'adresse PH, à remplacer à la main.
CDN = "https://media.forgecdn.net/attachments/2318/"
URLS = {k: f"{CDN}{n}/{k}-png.png" for k, n in {
    "confort": 846, "construction": 847, "exploration": 848, "histoire": 849, "infos": 850,
    "magie": 851, "performance": 852, "stockage": 853, "technologie": 854, "agriculture": 855,
    "banniere-curseforge-840": 958,
}.items()}


def img_src(key):
    return URLS.get(key, f"{PH}/{key}.png")

# ---------------------------------------------------------------- phrases par mod : id | anglais | français
TEXTES = """
kubejs|Scripts that drive recipes, items and stages|Les scripts qui pilotent recettes, objets et paliers
lootjs|Loot tables for bosses, structures and wrecks|Butins des boss, des structures et des épaves
morejs|Extra events: trades, enchantments, structures|Événements en plus : échanges, enchantements, structures
kubejs-mekanism|Mekanism recipes tuned for the pack|Recettes Mekanism réglées pour le pack
kubejs-powah|Powah recipes tuned for the pack|Recettes Powah réglées pour le pack
almostunified|One ingot or ore per material across all mods|Un seul lingot ou minerai par matériau, tous mods confondus
lychee|In-world recipes (drop, hit, click) for the early game|Recettes dans le monde (lâcher, frapper, cliquer) pour le début de partie
custom-machinery|Machines made for the pack|Machines propres au pack
custom-machinery-mekanism|Mekanism gas and heat inside the pack's machines|Gaz et chaleur Mekanism dans les machines du pack
custom-machinery-create|Create rotation inside the pack's machines|Rotation Create dans les machines du pack
ftb-quests|VESTA's quest book, the heart of the progression|Le livre de quêtes de VESTA, cœur de la progression
ftb-xmod-compat|Links quests to KubeJS and other mods|Relie les quêtes à KubeJS et aux autres mods
ftb-filter-system|Item filters for quest tasks|Filtres d'objets pour les tâches de quête
patchouli|VESTA's logbook and in-game guides|Le journal de bord de VESTA et les guides en jeu
ex-deorum|Sieves, crucibles and hammers: first resources from the dust|Tamis, creusets et marteaux : les premières ressources tirées de la poussière
mffs|Force fields to protect the base from solar storms|Champs de force pour protéger la base des tempêtes solaires
torchmaster|Torches that stop monsters from spawning|Torches qui empêchent les monstres d'apparaître
corail-tombstone|A grave appears where you die and keeps your items|Une tombe apparaît à votre mort et garde vos objets
curios|Accessory slots for suits and artifacts|Emplacements d'accessoires pour combinaisons et artefacts
create|Mechanical age: first factories before electricity|L'ère mécanique : premières usines avant l'électricité
createaddition|Bridge between Create rotation and FE energy|Pont entre la rotation Create et l'énergie FE
immersive-engineering|Industrial age: multiblocks, blast furnace, refining|L'ère industrielle : multiblocs, haut-fourneau, raffinage
mekanism|Ore processing, chemistry and advanced multiblocks|Traitement des minerais, chimie et multiblocs avancés
pneumaticcraft|Compressed air, oil, drones and printed circuits|Air comprimé, pétrole, drones et circuits imprimés
industrial-foregoing|Automated farming and resources, laser drill|Agriculture et ressources automatisées, foreuse laser
alchemistry|Elemental chemistry|Chimie élémentaire
powah|Mid-game energy with tiers|Énergie de milieu de partie, à paliers
cc-tweaked|Programmable computers, used to decode the Architects' archives|Ordinateurs programmables, pour décoder les archives des Architectes
advanced-peripherals|More peripherals for CC: Tweaked|Périphériques en plus pour CC: Tweaked
cccbridge|Bridge between CC: Tweaked and Create|Pont entre CC: Tweaked et Create
create-enchantment-industry|Automated enchanting with Create|Enchantement automatisé avec Create
create-encased|Casings and pipes for Create|Carters et tuyaux pour Create
slice-and-dice|Create slicer and sprinklers|Trancheuse et arroseurs pour Create
mekanism-additions|Mekanism decor, mobs and buildings|Décor, créatures et bâtiments pour Mekanism
integrated-dynamics|Logic networks and advanced automation for the endgame|Réseaux logiques et automatisation avancée pour la fin de partie
integrated-tunnels|Transport tunnels for Integrated Dynamics|Tunnels de transport pour Integrated Dynamics
click-machine|Automatic clicker machine|Machine à clic automatique
energymeter|Measures energy flow (used by flow quests)|Mesure le débit d'énergie (quêtes de débit)
mekanism-generators|Fission and fusion reactors|Réacteurs à fission et à fusion
nuclearcraft|Advanced nuclear physics|Physique nucléaire avancée
draconic-evolution|Endgame reactor and energy cores|Réacteur et noyaux d'énergie de fin de partie
oritech|Machines extended by modules, sci-fi look|Machines extensibles par modules, esthétique science-fiction
create-ore-excavation|Big Create drill that mines whole ore areas|Grosse foreuse Create qui exploite une zone entière de minerai
compact-machines|Pocket bases for your big machines|Bases de poche pour les grosses machines
sophisticated-backpacks|Tiered backpacks|Sacs à dos à paliers
sophisticated-storage|Tiered chests and barrels|Coffres et tonneaux à paliers
functional-storage|Drawers for factories|Tiroirs pour les usines
ae2|Digital storage and autocrafting|Stockage numérique et autocraft
ae2wtlib|Wireless terminals|Terminaux sans fil
advancedae|Quantum processors for endgame autocrafting|Processeurs quantiques pour l'autocraft de fin de partie
mega-cells|High capacity storage cells|Cellules de stockage de grande capacité
applied-mekanistics|Mekanism gases inside AE2|Gaz Mekanism dans AE2
extendedae|Extended pattern providers|Fournisseurs de motifs étendus
ae-additions|Extra storage cells for AE2|Cellules de stockage supplémentaires pour AE2
merequester|Automatic resource requests on the ME network|Demandes de ressources automatiques sur le réseau ME
flux-networks|Wireless energy for the endgame|Énergie sans fil pour la fin de partie
laserio|Item and fluid logistics|Logistique d'objets et de fluides
pipez|Simple early-game pipes|Tuyaux simples pour le début de partie
ars-nouveau|Spells, rituals and source|Sorts, rituels et source
ars-elemental|Elemental schools for Ars Nouveau|Écoles élémentaires pour Ars Nouveau
ars-creo|Bridge between magic and Create rotation|Pont entre la magie et la rotation Create
occultism|Summons, working spirits and rituals|Invocations, esprits ouvriers et rituels
irons-spells|Combat magic, spell books and mage bosses|Magie de combat, livres de sorts et boss mages
malum|Soul magic and artifacts|Magie des âmes et artefacts
botania|Magical flowers, mana and generators (unofficial NeoForge port)|Fleurs magiques, mana et générateurs (portage NeoForge non officiel)
natures-aura|Rituals and devices powered by the life of the world|Rituels et appareils alimentés par la vie du monde
forbidden-arcanus|Hephaestus forge, magic-themed blocks and armor|Forge d'Héphaïstos, blocs et armures de magie
psi|Programmable psionic spells, tied to Resonance|Sorts psioniques programmables, liés à la Résonance
apothic-enchanting|Apotheosis enchanting: table, shelves and library|Enchantement d'Apotheosis : table, étagères et bibliothèque
ad-astra|Oxygen, space suits, rockets and the planets of the Ysora system|Oxygène, combinaisons, fusées et planètes du système d'Ysora
waystones|Travel markers|Balises de voyage
twilight-forest|Sylve, a planet-dimension opened by a Gate of the Architects|Sylve, une planète-dimension ouverte par une Porte des Architectes
lootr|Per-player loot in structures|Butin individuel dans les structures
the-undergarden|Underground dimension: ruins and deep ores|Dimension souterraine : ruines et minerais profonds
infernal-expansion-redux|The Nether becomes the Mantle of Ysora, with more biomes and creatures|Le Nether devient le Manteau d'Ysora, avec plus de biomes et de créatures
structory|Ruins and wrecks scattered over the world|Ruines et épaves dispersées dans le monde
enhanced-celestials|Blood, blue and harvest moons|Lunes de sang, bleues et des récoltes
journeymap|Real-time map|Carte en temps réel
artifacts|Artifacts found while exploring|Artefacts trouvés en explorant
relics|Leveling relics, boss rewards|Reliques à niveaux, récompenses de boss
cataclysm|Bosses with several mechanics|Boss à mécaniques multiples
apotheosis|Gear with rarities, gems and advanced enchanting|Équipement à raretés, gemmes et enchantement avancé
gateways-to-eternity|Waves of enemies: the Drifters' assaults|Vagues d'ennemis : les assauts des Dériveurs
baubley-heart-canisters|Heart containers (extra health)|Conteneurs de cœurs (points de vie en plus)
farmers-delight|Cooking and greenhouse crops|Cuisine et cultures sous serre
mystical-agriculture|Renewable resources, tiers locked by progression|Ressources renouvelables, paliers verrouillés par la progression
hostile-neural-networks|Mob loot through simulation, late mid-game|Butin de créatures par simulation, fin de milieu de partie
modern-chickens|Resource chickens: breeding tree, automated laying|Poulets à ressources : arbre d'élevage et ponte automatisée
botany-pots|Automatable crop pots for greenhouses|Pots de culture automatisables pour les serres
botany-pots-tiers|Tiers of Botany pots|Paliers de pots Botany
botany-trees|Trees in small pots|Arbres en petits pots
farming-for-blockheads|Market, shipping bin, sprinklers: farm automation|Marché, caisse d'expédition, arroseurs : automatisation agricole
cooking-for-blockheads|Networked cooking (needed by Applied Cooking)|Cuisine en réseau (requis par Applied Cooking)
applied-cooking|Cooking through the ME network|Cuisine par le réseau ME
cultural-delights|World crops and dishes, extends Farmer's Delight|Cultures et plats du monde, complète Farmer's Delight
croptopia|Dozens of crops and dishes for food variety|Des dizaines de cultures et de plats pour varier l'alimentation
spice-of-life-carrot-edition|Food variety is rewarded with hearts|Varier la nourriture est récompensé en cœurs
building-gadgets|Build big structures fast|Construire vite de grandes structures
construction-sticks|Construction wands|Baguettes de construction
framedblocks|Decorative block shapes|Formes de blocs décoratives
chipped|Decorative variants|Variantes décoratives
supplementaries|Decoration and small mechanisms|Décoration et petits mécanismes
rftools-builder|Builder machine with shape cards for big builds|Constructeur à cartes de forme pour les grosses constructions
architects-palette|Architectural block palette|Palette de blocs d'architecture
immersiveposts|Decorative Immersive Engineering posts|Poteaux décoratifs d'Immersive Engineering
simply-light|Decorative lamps and lights|Lampes et luminaires décoratifs
cosmetic-armor-reworked|Cosmetic armor slots|Emplacements d'armure cosmétique
ftb-ultimine|Vein mining, handy on regolith|Minage en veine, pratique sur le régolithe
jei|Recipes and uses|Recettes et usages
jade|Tooltip for the block you look at|Infobulle du bloc visé
appleskin|Food and saturation values|Valeurs de nourriture et de saturation
mouse-tweaks|Faster inventory handling|Manipulation d'inventaire plus rapide
controlling|Search in the key bindings|Recherche dans les touches
crafting-tweaks|Rotate and balance the crafting grid|Rotation et équilibrage de la grille d'artisanat
inventory-sorter|Inventory sorting|Tri de l'inventaire
trashslot|Trash slot|Case poubelle
advancement-plaques|Readable advancement notifications|Notifications de progrès lisibles
better-advancements|Readable advancements screen|Écran des progrès lisible
just-enough-resources|Resources and loot tables in JEI (hidden ores)|Ressources et tables de butin dans JEI (minerais cachés)
enchantment-descriptions|Enchantment descriptions in tooltips|Description des enchantements dans les infobulles
fastworkbench|Faster crafting table|Établi plus rapide
fastfurnace|Faster furnaces|Fours plus rapides
legendary-tooltips|Decorated tooltips|Infobulles décorées
quark|Many small improvements, modules set by config|Un lot de petites améliorations, modules réglés par configuration
akashic-tome|One tome for all starter books|Un seul tome pour tous les livres de départ
faster-ladder-climbing|Faster ladders|Échelles plus rapides
configured|In-game mod configuration screens|Écrans de configuration des mods en jeu
connectivity|Fixes network packet limits in big packs|Corrige les limites de paquets réseau des gros packs
crash-utilities|Avoids render and tick loop crashes|Évite les plantages de boucle de rendu et de tic
ding|Sound when the game has finished loading|Un son quand le jeu a fini de charger
extreme-sound-muffler|Volume control for each sound|Réglage du volume de chaque son
just-enough-professions|Villager professions in JEI|Métiers des villageois dans JEI
just-zoom|Zoom|Zoom
more-overlays-updated|Overlays: mob spawns, chunks, light|Superpositions : apparitions, chunks, lumière
morph-o-tool|Block rotation and variants tool|Outil de rotation et de variantes de blocs
authagain|Reconnects your account when the session expires|Reconnecte votre compte quand la session expire
scannable|Resource scanner|Scanneur de ressources
simple-discord-rich-presence|Discord rich presence|Présence enrichie sur Discord
snad|Sand that grows cactus and sugar cane|Sable qui fait pousser cactus et canne à sucre
just-enough-immersive-multiblocks|JEI help for Immersive Engineering multiblocks|Aide JEI pour les multiblocs d'Immersive Engineering
just-enough-mekanism-multiblocks|JEI help for Mekanism multiblocks|Aide JEI pour les multiblocs de Mekanism
ftb-chunks|Map, claims and chunk loading|Carte, protection et chargement de zones
ftb-essentials|Basic server commands (home, tpa, warp)|Commandes serveur de base (home, tpa, warp)
ftb-backups|Automatic server backups|Sauvegardes automatiques du serveur
ftb-teams|Teams: shared progression in multiplayer|Équipes : progression partagée en multijoueur
modernfix|Faster startup and lower memory use|Démarrage plus rapide et moins de mémoire
ferritecore|Lower memory use|Moins de mémoire
alltheleaks|Fixes known memory leaks|Corrige des fuites de mémoire connues
spark|Server and client profiler|Profileur serveur et client
sodium|Rendering engine|Moteur de rendu
immediatelyfast|Faster interface and entity rendering|Rendu de l'interface et des entités plus rapide
entityculling|Skips hidden entities|Ne dessine pas les entités cachées
chunky|Pregenerates the world around spawn|Prégénère le monde autour du point d'apparition
lithium|Faster ticks, mob AI, collisions and generation|Ticks, IA des créatures, collisions et génération plus rapides
moreculling|Skips hidden block and item faces|Ne dessine pas les faces cachées des blocs et objets
badoptimizations|Small rendering and loading optimizations|Petites optimisations de rendu et de chargement
structure-layout-optimizer|Faster structure generation|Génération des structures plus rapide
clumps|Merges experience orbs (the quest book gives many)|Fusionne les orbes d'expérience (le livre de quêtes en donne beaucoup)
ksyxis|Faster world creation and opening|Création et ouverture du monde plus rapides
servercore|Lighter entities, chunks and ticks on dedicated servers|Entités, chunks et ticks plus légers sur serveur dédié
dynamic-fps|Lowers FPS when the window is in the background|Réduit les FPS quand la fenêtre est en arrière-plan
lightspeed|Resource cache for a faster title screen|Cache de ressources pour un écran titre plus rapide
ai-improvements|Lighter creature AI|IA des créatures allégée
fast-leaf-decay|Leaves vanish quickly|Les feuilles disparaissent vite
long-nbt-killer|Protects servers from giant NBT data|Protège les serveurs des données NBT géantes
attributefix|Removes attribute limits (hearts, armor)|Supprime les limites des attributs (cœurs, armure)
max-health-fix|Fixes the max health bug|Corrige le bug de points de vie maximum
"""
PHRASES = {}
for _l in TEXTES.strip().splitlines():
    _i, _en, _fr = _l.split("|")
    PHRASES[_i] = (_en, _fr)

# noms d'affichage : le titre du lock en garde les balises de chargeur et parfois un emoji
NOMS = {
    "entityculling": "Entity Culling", "extreme-sound-muffler": "Extreme Sound Muffler",
    "enhanced-celestials": "Enhanced Celestials", "ae-additions": "AE Additions",
    "octolib": "ShatterLib / OctoLib", "cataclysm": "L_Ender's Cataclysm", "jade": "Jade", "kiwi": "Kiwi",
    "simple-discord-rich-presence": "Simple Discord Rich Presence", "ftb-chunks": "FTB Chunks",
    "ftb-ultimine": "FTB Ultimine", "ftb-library": "FTB Library", "ftb-teams": "FTB Teams",
    "ftb-quests": "FTB Quests", "ftb-essentials": "FTB Essentials",
}
_LOADER = re.compile(r"\s*[\(\[](?:[^()\[\]]|\([^()]*\))*(?:Forge|Fabric|Quilt|Neo)(?:[^()\[\]]|\([^()]*\))*[\)\]]")


def nom(m):
    if m["id"] in NOMS:
        return NOMS[m["id"]]
    t = _LOADER.sub("", m["title"])
    t = re.sub(r"[^\x00-⿿]", "", t)  # emoji
    return re.sub(r"\s+", " ", t).strip()


def url(m):
    if m.get("cf"):
        return f"https://www.curseforge.com/minecraft/mc-mods/{m['cf']}"
    return f"https://modrinth.com/mod/{m['mr']}"


# ---------------------------------------------------------------- textes de section : (intro, [puces]) en EN puis FR
INFOS = {
    "histoire": (
        ("The colony ship <strong>Méridienne</strong> crashed on <strong>Ysora</strong>. <strong>VESTA</strong>, the ship's AI cut down to a backup module, guides you from the wreck to the <strong>Genesis Core</strong>, a machine far older than the colony.",
         ["An animated crash scene and VESTA's voice lines with subtitles, in English and French.",
          "The Genesis Core changes the rules of the world stage by stage: rain, water, animals and forests, solar storms, the Gates of the Architects.",
          "Scripts rewrite recipes so that every important machine asks for components made from several branches of the pack.",
          "A custom mod, <em>Galactic Science</em>, adds the planet, the Core, the pylons, the wreck and the Gates."],
         "Mods that run the story and the recipes:"),
        ("Le vaisseau-colonie <strong>Méridienne</strong> s'est écrasé sur <strong>Ysora</strong>. <strong>VESTA</strong>, l'IA du vaisseau réduite à un module de secours, vous guide de l'épave jusqu'au <strong>Cœur de Genèse</strong>, une machine bien plus ancienne que la colonie.",
         ["Une scène de crash animée et les voix de VESTA avec sous-titres, en français et en anglais.",
          "Le Cœur de Genèse change les règles du monde palier par palier : pluie, eau, animaux et forêts, tempêtes solaires, Portes des Architectes.",
          "Des scripts réécrivent les recettes : chaque machine importante demande des composants fabriqués avec plusieurs branches du pack.",
          "Un mod maison, <em>Galactic Science</em>, ajoute la planète, le Cœur, les pylônes, l'épave et les Portes."],
         "Les mods qui font tourner l'histoire et les recettes :")),
    "survie": (
        ("Ysora has no water, no life and no breathable air. The first hours are about staying alive with what the wreck and the dust can give you.",
         ["Oxygen, space suit, air alarms and an emergency dome as a last refuge. Oxygen and suits come from Ad Astra, listed under Exploration.",
          "Ice is your only water at the start: sieve the dust for scrap, ice and spores, melt ice to drink, grow spirulina to eat.",
          "Solar storms hit the planet until the Core puts an end to them."],
         "Survival mods:"),
        ("Ysora n'a ni eau, ni vie, ni air respirable. Les premières heures consistent à survivre avec ce que l'épave et la poussière peuvent donner.",
         ["Oxygène, combinaison, alarmes d'air et dôme de secours comme dernier refuge. L'oxygène et les combinaisons viennent d'Ad Astra, listé dans Exploration.",
          "La glace est votre seule eau au début : tamisez la poussière pour trouver ferraille, glace et spores, fondez la glace pour boire, cultivez de la spiruline pour manger.",
          "Les tempêtes solaires frappent la planète jusqu'à ce que le Cœur y mette fin."],
         "Les mods de survie :")),
    "technologie": (
        ("Technology moves through eras: Create's mechanical age first, then industrial machines, advanced processing and digital logistics.",
         ["Create, Immersive Engineering and Mekanism carry the early and middle game. Mekanism takes ore processing up to x5.",
          "Programmable computers decode the archives of the Architects.",
          "Integrated Dynamics brings advanced logic automation late in the game."],
         "Technology mods:"),
        ("La technologie avance par ères : l'ère mécanique de Create d'abord, puis les machines industrielles, le traitement avancé et la logistique numérique.",
         ["Create, Immersive Engineering et Mekanism portent le début et le milieu de partie. Mekanism pousse le traitement des minerais jusqu'à x5.",
          "Des ordinateurs programmables décodent les archives des Architectes.",
          "Integrated Dynamics apporte l'automatisation logique avancée en fin de partie."],
         "Les mods de technologie :")),
    "machines": (
        ("Some machines are projects, not blocks: multiblock reactors, excavators, energy cores and pocket bases.",
         ["Fission, fusion and nuclear physics, for a lot of power and a lot of care.",
          "Draconic Evolution for the endgame reactor and energy cores.",
          "The Stellar Engine waits at the very end of the story."],
         "Big machine mods:"),
        ("Certaines machines sont des chantiers, pas des blocs : réacteurs multiblocs, excavatrices, noyaux d'énergie et bases de poche.",
         ["Fission, fusion et physique nucléaire, pour beaucoup d'énergie et beaucoup de précautions.",
          "Draconic Evolution pour le réacteur et les noyaux d'énergie de fin de partie.",
          "Le Moteur Stellaire attend tout à la fin de l'histoire."],
         "Les mods de grandes machines :")),
    "stockage": (
        ("From the first backpacks to a full digital network that stores and crafts for you.",
         ["Applied Energistics 2 and its addons: digital storage, wireless terminals and quantum autocrafting for the endgame.",
          "Tiered chests, barrels, backpacks and drawers for the early and middle game.",
          "Wireless energy and item logistics to connect the factories."],
         "Storage and logistics mods:"),
        ("Des premiers sacs à dos à un réseau numérique complet qui stocke et fabrique à votre place.",
         ["Applied Energistics 2 et ses extensions : stockage numérique, terminaux sans fil et autocraft quantique pour la fin de partie.",
          "Coffres, tonneaux, sacs à dos et tiroirs à paliers pour le début et le milieu de partie.",
          "Énergie et logistique d'objets sans fil pour relier les usines."],
         "Les mods de stockage et de logistique :")),
    "magie": (
        ("Magic is called <strong>Resonance</strong> in the story and is tied to the progression like every other branch.",
         ["Ars Nouveau for spells, rituals and source.",
          "Occultism for summons and working spirits.",
          "Iron's Spells 'n Spellbooks for combat magic and mage bosses, Botania and Malum for the rest."],
         "Magic mods:"),
        ("La magie s'appelle la <strong>Résonance</strong> dans l'histoire et suit la progression comme les autres branches.",
         ["Ars Nouveau pour les sorts, les rituels et la source.",
          "Occultism pour les invocations et les esprits ouvriers.",
          "Iron's Spells 'n Spellbooks pour la magie de combat et les boss mages, Botania et Malum pour le reste."],
         "Les mods de magie :")),
    "exploration": (
        ("Rockets, planets and new dimensions.",
         ["Ad Astra: oxygen, space suits, rockets and the planets of the Ysora system.",
          "New dimensions open through the Gates of the Architects, and the Nether becomes the Mantle of Ysora.",
          "Structures to explore, with loot of your own in every chest."],
         "Exploration and space mods:"),
        ("Fusées, planètes et nouvelles dimensions.",
         ["Ad Astra : oxygène, combinaisons, fusées et planètes du système d'Ysora.",
          "De nouvelles dimensions s'ouvrent par les Portes des Architectes, et le Nether devient le Manteau d'Ysora.",
          "Des structures à explorer, avec un butin à vous dans chaque coffre."],
         "Les mods d'exploration et d'espace :")),
    "combat": (
        ("Bosses, relics and waves of enemies guard the best loot.",
         ["The Crater Guardian, and the Cataclysm bosses for the advanced stages.",
          "Gateways to Eternity assaults bring the Architect Fragments.",
          "Gear with rarities and gems, artifacts and relics as rewards."],
         "Combat mods:"),
        ("Boss, reliques et vagues d'ennemis gardent le meilleur butin.",
         ["Le Gardien du Cratère, et les boss de Cataclysm pour les paliers avancés.",
          "Les assauts de Gateways to Eternity rapportent les Fragments d'Architecte.",
          "Équipement à raretés et gemmes, artefacts et reliques en récompense."],
         "Les mods de combat :")),
    "agriculture": (
        ("Farming feeds you first, then feeds the factories.",
         ["<strong>Resource chickens</strong> for every material of the pack.",
          "Mystical Agriculture crops are locked behind the progression.",
          "Automated greenhouses with Botany Pots, and food variety rewarded with extra hearts."],
         "Farming mods:"),
        ("L'agriculture vous nourrit d'abord, puis nourrit les usines.",
         ["Des <strong>poulets à ressources</strong> pour chaque matériau du pack.",
          "Les cultures de Mystical Agriculture sont verrouillées par la progression.",
          "Serres automatisées avec Botany Pots, et variété de nourriture récompensée en cœurs."],
         "Les mods d'agriculture :")),
    "construction": (
        ("Build big, build pretty.",
         ["Building Gadgets and RFTools Builder place large structures for you.",
          "Many decorative block families, lamps and posts.",
          "Cosmetic armor slots to look the part."],
         "Building mods:"),
        ("Construire grand, construire beau.",
         ["Building Gadgets et RFTools Builder posent de grandes structures à votre place.",
          "De nombreuses familles de blocs décoratifs, lampes et poteaux.",
          "Emplacements d'armure cosmétique pour soigner l'allure."],
         "Les mods de construction :")),
    "quetes": (
        ("A fully guided quest book: more than 700 quests in 37 chapters, in English and French.",
         ["A \"Start here\" page with all the commands.",
          "Illustrated guides (ore doubling, nuclear power, big machines).",
          "Generous random loot crates."],
         "Quest book mods:"),
        ("Un livre de quêtes très guidé : plus de 700 quêtes en 37 chapitres, en français et en anglais.",
         ["Une page « Commencer ici » avec toutes les commandes.",
          "Des guides illustrés (doublement des minerais, énergie nucléaire, grandes machines).",
          "Des caisses de butin aléatoire généreuses."],
         "Les mods du livre de quêtes :")),
    "confort": (
        ("Small tools that make long sessions comfortable: recipes, tooltips, sorting, zoom and more.",
         ["JEI and Jade tell you what a block does and how to craft it.",
          "Inventory sorting, trash slot, faster crafting and furnaces.",
          "Mods that fix known crashes and network limits of big packs."],
         "Comfort and interface mods:"),
        ("De petits outils pour de longues parties confortables : recettes, infobulles, tri, zoom et plus.",
         ["JEI et Jade disent ce que fait un bloc et comment le fabriquer.",
          "Tri d'inventaire, case poubelle, établi et fours plus rapides.",
          "Des mods qui corrigent des plantages connus et les limites réseau des gros packs."],
         "Les mods de confort et d'interface :")),
    "multijoueur": (
        ("Play together: claims, homes, teams and a server pack.",
         ["Teams share their progression in the quest book.",
          "Chunk claims, homes and warps, and automatic server backups.",
          "A ready-made server pack comes with every release."],
         "Multiplayer mods:"),
        ("Jouez ensemble : zones protégées, homes, équipes et pack serveur.",
         ["Les équipes partagent leur progression dans le livre de quêtes.",
          "Protection de zones, homes et warps, et sauvegardes automatiques du serveur.",
          "Un pack serveur prêt à l'emploi accompagne chaque version."],
         "Les mods multijoueur :")),
    "performance": (
        ("Sodium is included, along with a set of optimization and stability mods so that a big pack stays smooth.",
         ["Lower memory use and faster startup.",
          "Lighter rendering, hidden entities and faces are skipped.",
          "Server-side fixes for ticks, creature AI and giant data."],
         "Performance and stability mods:"),
        ("Sodium est inclus, avec un lot de mods d'optimisation et de stabilité pour qu'un gros pack reste fluide.",
         ["Moins de mémoire et un démarrage plus rapide.",
          "Rendu plus léger : les entités et les faces cachées ne sont pas dessinées.",
          "Correctifs côté serveur pour les ticks, l'IA des créatures et les données géantes."],
         "Les mods de performance et de stabilité :")),
    "bibliotheques": (
        ("These libraries are required by the mods above. They add nothing to play by themselves, but they deserve the credit.",
         [],
         "Libraries:"),
        ("Ces bibliothèques sont requises par les mods ci-dessus. Elles n'ajoutent rien à jouer par elles-mêmes, mais elles méritent d'être citées.",
         [],
         "Les bibliothèques :")),
}


# ---------------------------------------------------------------- construction de la page
def lock_mods():
    return json.loads(LOCK.read_text(encoding="utf-8"))["mods"]


def banniere(key, alt, w=840):
    note = ("" if key in URLS else
            f"<!-- IMAGE {key}.png : téléverser docs/identite/categories/{key}.png dans la galerie CurseForge, "
            f"puis remplacer {PH}/{key}.png par son adresse -->\n")
    return note + f'<h2><img src="{img_src(key)}" alt="{html.escape(alt)}" width="{w}"></h2>'


def mod_li(m, lang):
    en, fr = PHRASES[m["id"]]
    sep = ":" if lang == 0 else " :"
    return f'<li><a href="{url(m)}">{html.escape(nom(m))}</a>{sep} {html.escape((en, fr)[lang], quote=False)}</li>'


def liste_section(key, mods, lang):
    """Liste des mods d'un groupe (clé de categories_data._GROUPS, ou « bibliotheques »)."""
    by_id = {m["id"]: m for m in mods}
    if key == "bibliotheques":
        ms = [m for m in mods if groupe_of(m["id"]) == key]
        links = ", ".join(f'<a href="{url(m)}">{html.escape(nom(m))}</a>' for m in ms)
        return len(ms), f"<p>{links}</p>"
    ms = [by_id[i] for i, k in ASSIGN.items() if k == key and i in by_id]
    return len(ms), "<ul>\n" + "\n".join(mod_li(m, lang) for m in ms) + "\n</ul>"


def moitie(lang, mods, total):
    en = lang == 0
    out = []
    if en:
        out.append("<p style=\"text-align:center\"><strong>Minecraft 1.21.1 · NeoForge · English and French</strong></p>")
        out.append("<p style=\"text-align:center\"><em>This is my very first modpack. I put a lot of love into it, and every piece of feedback helps!</em></p>")
        out.append("")
        out.append("<h2>Wake up. Breathe. Rebuild a world.</h2>")
        out.append("<p>The colony ship <strong>Méridienne</strong> has crashed on <strong>Ysora</strong>, a dead planet with no water, no life and no breathable air. You wake up in the wreck, still in your space suit, with one companion left: <strong>VESTA</strong>, the ship's AI, who talks you through the disaster.</p>")
        out.append("<p>Your mission: bring Ysora back to life with the <strong>Genesis Core</strong>. Every stage of the Core really changes the rules of the world: rain returns, water stops boiling away, animals and forests come back, solar storms end, and the ancient Gates of the Architects wake up.</p>")
        out.append("")
        out.append("<h2>Features</h2>")
        out.append("<ul>")
        for t in [
            "<strong>A real story from the first second:</strong> an animated crash scene, VESTA's voice lines with subtitles (English and French), and a narrative that follows each era.",
            "<strong>Survival on a hostile planet:</strong> oxygen, space suit, air alarms, emergency dome, ice as your only water at the start.",
            "<strong>Seven eras of terraforming:</strong> each stage of the Genesis Core asks for tech, magic, exploration and farming together. You cannot finish by playing only one path.",
            "<strong>Tech:</strong> Create, Mekanism (fission, fusion, ore processing up to x5), Immersive Engineering, Applied Energistics 2, Draconic Evolution and many more.",
            "<strong>Magic:</strong> Ars Nouveau, Occultism, Mystical Agriculture and others, tied into the progression.",
            "<strong>Big machines:</strong> multiblock excavators, nuclear reactors and huge late game projects.",
            "<strong>Exploration and bosses:</strong> rockets, planets, new dimensions and boss fights.",
            "<strong>Resource chickens</strong> for every material of the pack.",
            "<strong>A fully guided quest book:</strong> more than 700 quests in 37 chapters, a \"Start here\" page with all the commands, illustrated guides (ore doubling, nuclear power, big machines), and generous random loot crates.",
            "<strong>Multiplayer ready:</strong> claims, homes, teams and a server pack.",
        ]:
            out.append(f"<li>{t}</li>")
        out.append("</ul>")
        out.append(SPOILER_FIN[0])
        out.append("")
        out.append("<h2>The mods</h2>")
        out.append(f"<p>{total} mods, grouped by category below. Click a block to open its list. Each name links to its own page: go and thank the authors. The libraries are listed with the performance mods.</p>")
    else:
        out.append("<p><em>C'est mon tout premier modpack. J'y ai mis beaucoup de cœur, et chaque retour m'aide à l'améliorer !</em></p>")
        out.append("<p>Le vaisseau-colonie <strong>Méridienne</strong> s'est écrasé sur <strong>Ysora</strong>, une planète morte, sans eau, sans vie et sans air respirable. Vous vous réveillez dans l'épave, encore en combinaison, avec une seule alliée : <strong>VESTA</strong>, l'IA du vaisseau, qui vous guide dans le désastre.</p>")
        out.append("<p>Votre mission : redonner vie à Ysora avec le <strong>Cœur de Genèse</strong>. Chaque palier change vraiment les règles du monde : la pluie revient, l'eau ne s'évapore plus, les animaux et les forêts reviennent, les tempêtes solaires cessent, et les Portes des Architectes se réveillent.</p>")
        out.append("")
        out.append("<h2>Points forts</h2>")
        out.append("<ul>")
        for t in [
            "Une vraie histoire dès la première seconde : scène de crash animée, voix de VESTA avec sous-titres en français et en anglais.",
            "Survie sur une planète hostile : oxygène, combinaison, alarmes d'air, dôme de secours.",
            "Sept ères de terraformation qui demandent technologie, magie, exploration et agriculture ensemble.",
            "Grosses machines : excavatrices, réacteurs nucléaires et énormes projets de fin de partie.",
            "Fusées, planètes, nouvelles dimensions, boss.",
            "Poulets à ressources pour chaque matériau.",
            "Un livre de quêtes très guidé : plus de 700 quêtes en 37 chapitres, une page « Commencer ici », des guides illustrés et des caisses de butin généreuses.",
            "Prêt pour le multijoueur.",
        ]:
            out.append(f"<li>{t}</li>")
        out.append("</ul>")
        out.append(SPOILER_FIN[1])
        out.append("")
        out.append("<h2>Les mods</h2>")
        out.append(f"<p>{total} mods, classés par catégorie ci-dessous. Cliquez sur un bloc pour ouvrir sa liste. Chaque nom mène à la page du mod : allez remercier ses auteurs. Les bibliothèques sont listées avec la performance.</p>")
    out.append("")
    for key, titre_en, titre_fr, *_ in SECTIONS:
        if key == "infos":
            continue
        groupes = BANNIERES[key]
        out.append(banniere(key, (titre_en, titre_fr)[lang].capitalize()))
        # Visible : la bannière et la première phrase de chaque groupe. Le reste (détails et liste des mods)
        # va dans un bloc « spoiler » de CurseForge, fermé par défaut (classe autorisée par CurseForge,
        # alors que <details> ne l'est pas).
        out.append("<p>" + " ".join(INFOS[g][lang][0] for g in groupes) + "</p>")
        nb = sum(liste_section(g, mods, lang)[0] for g in groupes)
        out.append(f"<p><em>{('Details and mod list', 'Détails et liste des mods')[lang]} ({nb}){':' if en else ' :'}</em></p>")
        out.append('<div class="spoiler">')
        for g in groupes:
            _, puces, tete = INFOS[g][lang]
            if len(groupes) > 1:
                out.append(f"<h3>{NOMS_GROUPES[g][lang]}</h3>")
            if puces:
                out.append("<ul>\n" + "\n".join(f"<li>{p}</li>" for p in puces) + "\n</ul>")
            n, lst = liste_section(g, mods, lang)
            out.append(f"<p><strong>{tete.rstrip(' :')} ({n}){':' if en else ' :'}</strong></p>")
            out.append(lst)
        out.append("</div>")
        out.append("")
    # infos : recommandations puis communauté, sous une seule bannière
    out.append(banniere("infos", (SECTIONS[-1][1], SECTIONS[-1][2])[lang].capitalize()))
    out.append(f"<h3>{('Recommendations', 'Recommandations')[lang]}</h3>")
    if en:
        out.append("<p><strong>How long?</strong> Around 150 to 300 hours to complete the quest book solo.</p>")
        out.append("<ul>\n<li>Minimum allocated RAM: 6 GB</li>\n<li>Recommended allocated RAM: 8 GB</li>\n<li>Not compatible with OptiFine (Sodium is included).</li>\n</ul>")
        out.append('<p><strong>Voices:</strong> the English voices sound best, so we recommend them. The French voices are decent too. '
                   'To hear the English voices while playing in French, set <code>language = "en"</code> in the <code>[vesta]</code> '
                   'section of <code>config/gscore-client.toml</code> (the subtitles follow the voice).</p>')
    else:
        out.append("<p><strong>Durée :</strong> environ 150 à 300 heures en solo pour finir le livre de quêtes.</p>")
        out.append("<ul>\n<li>RAM allouée minimum : 6 Go</li>\n<li>RAM allouée conseillée : 8 Go</li>\n<li>Pas compatible avec OptiFine (Sodium est inclus).</li>\n</ul>")
        out.append('<p><strong>Voix :</strong> nous conseillons les voix anglaises, plus réussies. Les voix françaises restent correctes. '
                   'Pour entendre les voix anglaises en jouant en français, mettez <code>language = "en"</code> dans la section '
                   '<code>[vesta]</code> de <code>config/gscore-client.toml</code> (les sous-titres suivent alors la voix).</p>')
    out.append("")
    out.append(f"<h3>{('Community', 'Communauté')[lang]}</h3>")
    if en:
        out.append('<p>Join the Discord to share your builds, ask for help and follow the updates: <a href="https://discord.gg/NMJB3y69DZ">discord.gg/NMJB3y69DZ</a><br>')
        out.append('Found a bug? Report it on <a href="https://github.com/nicolabcraft/ysora-genese/issues">GitHub</a>.</p>')
    else:
        out.append('<p>Rejoignez le Discord pour partager vos constructions, demander de l\'aide et suivre les mises à jour : <a href="https://discord.gg/NMJB3y69DZ">discord.gg/NMJB3y69DZ</a><br>')
        out.append('Un bug ? Signalez-le sur <a href="https://github.com/nicolabcraft/ysora-genese/issues">GitHub</a>.</p>')
    return "\n".join(out)


# Fin de partie : cachée dans un bloc spoiler sous les points forts.
SPOILER_FIN = (
    "<p><em>Spoilers, what awaits you later (click to open):</em></p>\n<div class=\"spoiler\">\n<ul>\n"
    "<li>Seven great works to build across the eras, from the Glacial Vat to the Heart Reactor.</li>\n"
    "<li>Quantum computing and the Stellar Engine at the very end.</li>\n"
    "<li>The Crater Guardian and the bosses behind the Gates of the Architects.</li>\n"
    "</ul>\n</div>",
    "<p><em>Spoilers, ce qui vous attend plus tard (cliquez pour ouvrir) :</em></p>\n<div class=\"spoiler\">\n<ul>\n"
    "<li>Sept grandes œuvres à bâtir au fil des ères, de la Cuve glacée au Réacteur-Cœur.</li>\n"
    "<li>Le calcul quantique et le Moteur Stellaire pour finir.</li>\n"
    "<li>Le Gardien du Cratère et les boss derrière les Portes des Architectes.</li>\n"
    "</ul>\n</div>",
)

EN_MARK = "<!-- ANGLAIS -->"
FR_MARK = "<!-- FRANÇAIS -->"


def build_page():
    mods = lock_mods()
    manque = [m["id"] for m in mods if groupe_of(m["id"]) != "bibliotheques" and m["id"] not in PHRASES]
    if manque:
        sys.exit(f"phrases manquantes pour : {manque}")
    ids = {m["id"] for m in mods}
    inconnus = [i for i in ASSIGN if i not in ids]
    if inconnus:
        sys.exit(f"ids de categories_data.py absents du lock : {inconnus}")
    head = (f"<!-- Description CurseForge, générée par tools/curseforge_description.py (ne pas éditer à la main).\n"
            f"     Images : adresses de la galerie CurseForge dans URLS (en haut du script). Une image sans adresse\n"
            f"     apparaît en {PH}/<nom>.png, à téléverser puis à ajouter dans URLS (voir\n"
            f"     docs/identite/categories/LISEZMOI.md). -->\n")
    top = f'<p style="text-align:center"><img src="{img_src("banniere-curseforge-840")}" alt="Ysora : Genèse" width="840"></p>\n'
    return (head + top + EN_MARK + "\n" + moitie(0, mods, len(mods)) + "\n\n<hr>\n\n" + FR_MARK + "\n<h2>Français</h2>\n"
            + moitie(1, mods, len(mods)) + "\n")


# ---------------------------------------------------------------- vérification
VOID = {"img", "br", "hr", "meta", "link", "input"}


class Pile(HTMLParser):
    def __init__(self):
        super().__init__()
        self.stack, self.errors, self.hrefs = [], [], []

    def handle_starttag(self, tag, attrs):
        if tag not in VOID:
            self.stack.append(tag)
        if tag == "a":
            self.hrefs.append(dict(attrs).get("href"))

    def handle_startendtag(self, tag, attrs):
        pass

    def handle_endtag(self, tag):
        if tag in VOID:
            return
        if not self.stack or self.stack[-1] != tag:
            self.errors.append(f"</{tag}> inattendu (pile : {self.stack[-3:]})")
        else:
            self.stack.pop()


def verifier():
    txt = PAGE.read_text(encoding="utf-8")
    mods = lock_mods()
    ok = True
    p = Pile()
    p.feed(txt)
    if p.errors or p.stack:
        ok = False
        print("BALISES : erreurs", p.errors[:5], "non fermées", p.stack)
    else:
        print("balises : toutes fermées")
    bad = [c for c in txt if ord(c) in (0x2014, 0x2013)]
    print("tirets cadratins ou demi-cadratins :", len(bad))
    ok &= not bad
    emo = [c for c in txt if 0x1F000 <= ord(c) <= 0x1FFFF or 0x2600 <= ord(c) <= 0x27BF or ord(c) == 0xFE0F]
    print("emoji :", len(emo))
    ok &= not emo
    en, fr = txt.split(FR_MARK)
    for nom_, part in (("EN", en), ("FR", fr)):
        pp = Pile()
        pp.feed(part)
        by = {}
        for h in pp.hrefs:
            by[h] = by.get(h, 0) + 1
        manquants = [m["id"] for m in mods if by.get(url(m), 0) != 1]
        print(f"{nom_} : {len(mods)} mods du lock, liens trouvés une fois chacun : {len(mods) - len(manquants)}")
        if manquants:
            ok = False
            print("  manquants ou en double :", manquants)
    imgs = re.findall(r'<img src="([^"]+)"', txt)
    attendu = len(SECTIONS) + 1  # bannières de section + bannière principale
    print("images :", len(set(imgs)), "distinctes,", len(imgs), "au total, attendu", attendu, "distinctes")
    ok &= len(set(imgs)) == attendu and len(imgs) == 2 * len(SECTIONS) + 1
    a_remplacer = sorted({i for i in imgs if i.startswith(PH)})
    print("images encore à téléverser :", a_remplacer or "aucune")
    cnt = counts(mods)
    print("somme des comptes par bannière :", sum(cnt.values()), "pour", len(mods), "mods du lock")
    ok &= sum(cnt.values()) == len(mods)
    print("taille de la page :", len(txt), "caractères")
    return ok


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--verif", action="store_true")
    a = ap.parse_args()
    if a.verif:
        sys.exit(0 if verifier() else 1)
    PAGE.write_text(build_page(), encoding="utf-8", newline="\n")
    print("écrit", PAGE)
    sys.exit(0 if verifier() else 1)


if __name__ == "__main__":
    main()
