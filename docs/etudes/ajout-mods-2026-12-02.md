# Ajout de mods au pack (2026-12-02)

Suite de l'étude Ragnamod VII contre Ysora : Genèse. Source de la liste : le tableau annoté par Nicolas, plus le top 15 de l'étude. Les disponibilités 1.21.1 NeoForge viennent de l'API publique CurseForge (miroir `api.curse.tools`, sans clé), pas de Modrinth : l'étude initiale (Modrinth seul) en donnait plusieurs à tort comme absents (Spice of Life Carrot Edition, Psi, Botany Pots Tiers, Croptopia, Slice and Dice, Compact Machines, etc.).

Le pack sort sur CurseForge : une licence « All Rights Reserved » ne gêne pas tant que le fichier se télécharge depuis la plateforme. Seule exception : CC: Tweaked (voir plus bas).

## Remplacés ou refusés

| Demandé | Décision | Raison |
|---|---|---|
| Oh The Biomes You'll Go | refusé, et son successeur Oh The Biomes We've Gone aussi (TerraBlender retiré avec lui) | BYG n'a aucun fichier 1.21.1 (dernier : 1.19.4). BWG existe, mais TerraBlender réécrit la source de biomes de l'overworld : au boot, `locate biome minecraft:plains` et `biomeswevegone:allium_shrubland` trouvaient des biomes à 288 et 175 blocs, alors que l'overworld d'Ysora est un `multi_noise` à 5 biomes `gscore:`. Ars Nouveau, Ars Elemental et Integrated Dynamics enregistraient aussi leurs régions dès que TerraBlender était là. Pas de réglage de config pour couper les régions (seulement un poids vanilla). |
| Botania | ajouté sous forme de « Botania Revived » 2.0.4 | Port NeoForge 1.21.1 non officiel (id 1725641, release du 19 nov. 2026, 37 000 téléchargements). Pas de mise à jour automatique du Botania d'origine : à surveiller. |
| Infernal Expansion | version « Redux » | L'ancien projet n'a pas de 1.21.1 NeoForge ; Redux en a 16 releases. |
| CC: Tweaked | source Modrinth 1.122.0 (beta), `redistribute = true` | CurseForge ne porte que des alphas 1.21.1 de 2024 (1.113.1). Licence CCPL : redistribution dans un pack permise, à reconfirmer avant publication. Advanced Peripherals 0.8.2a (alpha CurseForge) l'accepte. |
| Tinkers Construct | refusé | Voulu par personne : pas de version officielle 1.21.1 (Nicolas : pas de Tinkers). |
| Apotheosis | déjà dans le pack (8.9.0, Placebo, Apothic Attributes) ; ajout d'Apothic Enchanting | Apothic Spawners non ajouté (spawners pris en une pièce : raccourci pour les fermes de monstres). |
| Climb Ladders Fast | remplacé par Faster Ladder Climbing 0.2.14 | La version 1.21.1 du mod demandé n'existe pas (seulement 26.2). |
| ReAuth | remplacé par AuthAgain | ReAuth : dernier fichier en 2023, aucun 1.21.1. AuthAgain fait la même chose (reconnexion de session). |
| Shutup Experimental Settings | refusé | Aucun fichier au-delà de 1.19.2. |
| JEI Integration | refusé | Aucun fichier au-delà de 1.20.1 ; JEI et les mods en question l'intègrent déjà. |
| Compact Crafting | refusé | Aucun fichier 1.21.1 NeoForge. La demande portait sur Compact Machines (voir plus bas). |
| Konkrete | ajouté comme bibliothèque seulement | Ce n'est pas un mod de béton décoratif : bibliothèque de Keksuccino, exigée par Just Zoom. |
| JourneyMap Integration | refusé (doublon, inutile à part) | |

## Décisions sur les « à évaluer »

| Mod | Décision | Raison courte |
|---|---|---|
| Compact Machines | oui | Existe (7.0.81, 2026-02, release). Base de poche et grosses machines. Verrou naturel : l'œil d'Ender exige de la poudre de blaze (Manteau d'Ysora, ère 3). La dimension de poche n'est pas une planète d'Ad Astra : l'air y est probablement respirable. À vérifier en jeu. |
| Applied Cooking | oui | AE2 est dans le pack, mod maintenu (2026-07). Exige Cooking for Blockheads : ajouté avec lui. |
| Baubley Heart Canisters | oui | Maintenu (2026-11). Cœurs gagnés par boss : étoile du Nether, coquille de shulker, os de Wither, pomme enchantée. |
| Spice of Life: Carrot Edition | oui | C'est « carot » : cœurs gagnés en variant la nourriture. Existe en 1.21.1 (1.16.6), contrairement à l'étude. Base 10 cœurs, 5 paliers à +1 cœur. |
| Beautify | non | Dernier fichier nov. 2024, 11 tables de butin invalides en 1.21 (treillis, pot suspendu, jarre lumineuse ne lâchent rien). |
| Cosmetic Armor Reworked | oui | Cases d'apparence, aucun doublon, maintenu. |
| Dustrial Decor, Fantasy's Furniture, Glassential, Materialis, Myrtrees | non | Aucun fichier 1.21.1 NeoForge. |
| Immersive Posts | oui | Poteaux Immersive Engineering, maintenu (2026-01). |
| Simply Light | oui | Lampes décoratives, aucun doublon. |
| Snow Under Trees | non | Sans effet : Ysora n'a ni neige ni arbres au départ. |
| Architect's Palette | oui | Grande palette de blocs, ni doublon de Chipped ni de Supplementaries. |
| Create Encased | oui | Carters et tuyaux : le Moulin de l'atmosphère de l'étude. |
| Cooking for Blockheads, Cultural Delights, Croptopia | oui | Variété de nourriture pour Spice of Life ; Cooking for Blockheads exigé par Applied Cooking. |
| Farming for Blockheads, Forbidden and Arcanus, Psi | oui | Dans le top 15 de l'étude. |
| Integrated Dynamics, Integrated Tunnels | oui | Automatisation logique de fin de partie. Integrated Crafting non (AE2 fait le craft en réseau). |
| ME Requester, AE Additions | oui | Extensions d'AE2 (équivalent d'Extra Cells pour AE Additions). |
| CC:C Bridge | oui | Pont CC: Tweaked et Create. |
| Create Slice and Dice | oui | Existe en 1.21.1 (4.3.4). |
| Energy Meter | oui | Mesure de débit, utile aux quêtes d'usine. |
| AI Improvements, Fast Leaf Decay, FastFurnace, Long NBT Killer | oui | Légers, dans l'esprit de la passe de performance. |
| Quests Additions, PackMenu | non | Pas de 1.21.1 / menu principal déjà fait. |
| Not Enough Crashes | non | Doublon avec Crash Utilities, demandé par Nicolas. |
| Avaritia, Creeper Overhaul, Darker Depths, Hexerei, Evilcraft, Reliquary, In Control, Summoning Rituals | non | Absent en 1.21.1 (Avaritia), apparitions par biomes vanilla absents d'Ysora (Creeper Overhaul), doublon de The Undergarden (Darker Depths), magie déjà saturée (Hexerei, Evilcraft, Reliquary), sans règle prévue (In Control, Summoning Rituals). |
| Tempad, Entangled, Explorer's Compass, Nature's Compass | non | Court-circuitent les Portes, Waystones et l'exploration des ruines. |
| Iron Furnaces, Item Collectors, Trash Cans, Enderchests, Endertanks, Modular Routers, Packaged Auto, Packaged Draconic, AE2 Things, Uppers, More Immersive Wires, Create QoL, Create Stuff Additions, Integrated Crafting | non | Doublons de Sophisticated Storage, Functional Storage, Laserio, Pipez, AE2 ou de FTB Chunks ; ou non maintenus. |
| Immersive Petroleum | non | Troisième filière de pétrole (IE, PneumaticCraft). |
| Lazy DFU | non | Pas de 1.21.1 ; ModernFix et lightspeed font le travail. |
| Mining Master, Pluto, JEI Integration | non | Aucun fichier 1.21.1 ou inconnu. |

## Verrouillages par ère

Les recettes sont refaites par KubeJS (`recipes/mods/<mod>.js`, méthode des lots précédents) et le contrôle `[GS-CHECK]` vérifie qu'elles tiennent.

| Objet | Composant | Pourquoi |
|---|---|---|
| Botania : Orchidée de minerai et Ignem | processeur ionique (ère 4) | Fabrique tous les minerais depuis la pierre, diamant et émeraude compris. |
| Botania : Bubbell | circuit à lampes (ère 2) | Crée de l'eau sans seau, ignore la règle de l'eau. |
| Botania : Champ de flux de mana | processeur ionique (ère 4) | Mana vers FE, énergie sans machine. |
| The Undergarden : catalyseur | circuit à lampes (ère 2) | Une perle d'Ender, du cuivre et de la pierre ouvraient la dimension dès l'ère 0. |
| Scannable : scanneur | processeur ionique (ère 4) | Voit minerais, coffres et créatures à travers les murs, même palier que la foreuse d'échantillons d'IE. |
| RFTools Builder : constructeur | processeur ionique (ère 4) | Carrière (fortune, toucher de soie), même palier que la foreuse laser d'Industrial Foregoing. |
| Create Ore Excavation : foreuse | circuit à lampes (ère 2) | Veines couvrant tout l'overworld ; veines de diamant, de diamant durci, d'émeraude, de netherite et d'eau retirées ; veines finies au lieu d'infinies (config). |
| Click Machine | fleur de chorus (End, ère 5) | Pas de recette modifiée : le verrou naturel est la fleur de chorus, contrôlée par `[GS-CHECK]`. |

Non verrouillés, à surveiller : Compact Machines (œil d'Ender), Botany Pots (pots en terre cuite et pot de fleur, serres possibles trop tôt ?), Morph-o-Tool (inoffensif), Apotheosis (tables déjà verrouillées).

## Modules Quark coupés (`config/quark-common.toml`)

Catégories entières : `world` (végétation, arbres, roches, bassins, boîtes à monstres : l'overworld d'Ysora a son générateur), `mobs` (crabes, shibas, toretortues, stonelings, spectres, oubliés, chiens du Nether), `oddities` (sac à dos, tuyaux, enchantement matriciel, caisse, aimants).

Fonctions : Japanese Palette, Midori, Thatch, Hedges, Leaf Carpet, More Potted Plants (hors thème) ; Inventory Sorting (doublon d'Inventory Sorter) ; Ancient Tomes, Pathfinder Maps ; Gold Tools Have Fortune, Grab Chickens, More Villagers, Villagers Follow Emeralds, Zombie Villagers On Normal, Pig Litters.

## Erreurs de log neutralisées par des données

Bookshelf (Botany Pots, Botany Trees) ne filtre pas ses conditions `bookshelf:load_conditions` dans ce pack : les recettes de compatibilité des mods absents (Pam's HarvestCraft, Herbs and Harvest, Eternal Starlight, Regions Unexplored, AllTheModium...) échouent à la lecture, soit environ 1070 recettes (dont 162 pour Oh The Biomes We've Gone, absent du pack). Chacune est remplacée par un fichier `{"neoforge:conditions": [{"type": "neoforge:false"}]}` dans `pack/overrides/kubejs/data/<mod>/recipe/`. Quand un de ces mods rejoindra le pack, supprimer le fichier correspondant. Même traitement pour 27 recettes Botany Pots de Croptopia (ancien format) et 8 recettes de réparation d'âmes de Malum pour Botania et Undergarden (types d'esprit inconnus).

L'abandoned grave de Corail Tombstone (structure posée par `#minecraft:is_overworld`) est coupée par un tag vide : aucune structure ne doit apparaître sur Ysora.
