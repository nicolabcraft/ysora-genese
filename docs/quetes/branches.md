# Chapitres de branches : plan

Les chapitres d'Histoire (ères 0 à 6) donnent le fil. Les chapitres de branches approfondissent chaque domaine, avec des objectifs d'usine, des tutoriels et plusieurs chemins. Ils dépendent des quêtes d'Histoire au bon moment (ex. une branche Mekanism s'ouvre sur `biosphere:pluie`), et l'Histoire renvoie vers eux dans ses textes.

Cible : environ 375 quêtes de branches, pour environ 500 au total. Chiffres indicatifs : on préfère moins de quêtes, toutes utiles.

## Règles communes

- Chaque chapitre commence par une quête d'introduction (coche) qui dit à quoi sert le domaine dans l'histoire d'Ysora et ce qu'il débloque.
- Tutoriels : une quête par mécanique nouvelle (multibloc, réseau, rituel), avec le geste exact.
- Quêtes d'usine : elles demandent un débit ou une quantité qui force l'automatisation (ex. 1 000 lingots d'osmium, 10 000 mB de biocarburant, un réseau AE2 avec 64 types), jamais 64 objets fabriqués à la main sans raison.
- Plusieurs chemins : quand deux mods font la même chose (énergie, stockage), une quête « l'un ou l'autre » (dépendance `one`).
- Récompenses : utiles au palier suivant, modestes ; les grosses récompenses vont aux quêtes d'usine.
- Ids vérifiés dans les jars avant d'écrire.

## Groupe Technologie (`technologie`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `mecanique` | Create : rotation, vent, broyage, lavage, tapis, déployeurs, tamis mécanique d'Ex Deorum, assemblage séquentiel, trains et wagons pour les ressources | `atmosphere:andesite` | ~30 |
| `industrie` | Immersive Engineering (multiblocs, fils, excavatrice), PneumaticCraft (pression, raffinerie, circuits imprimés, drones) | `hydrosphere:annonce` | ~30 |
| `minerais` | traitement des minerais : tamis, broyeurs Create, Mekanism x2, x3, x4, x5 ; quêtes d'usine par métal | `hydrosphere:maille_fer` | ~25 |
| `energie` | Create Additions, générateurs IE, Mekanism (générateurs, fission, fusion), Powah, NuclearCraft, réacteur Draconic ; choix de chemin à chaque palier | `hydrosphere:courant` | ~30 |
| `stockage` | coffres et tiroirs, Pipez, LaserIO, AE2 (de la première cellule à l'autocraft quantique), Flux Networks | `atmosphere:exigences` | ~30 |
| `haute_technologie` | Oritech, Alchemistry, NuclearCraft avancé, Hostile Neural Networks, Draconic Evolution (fusion, armures, réacteur) | `magnetosphere:tempetes` | ~25 |

## Groupe Résonance (`resonance`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `source` | Ars Nouveau : carnet, source, glyphes, rituels, familiers, Ars Elemental, Ars Creo (lien avec Create) | `biosphere:livre` | ~25 |
| `esprits` | Occultism : craie, pentacles, esprits travailleurs, dimensions miniatures, invocations | `biosphere:echo` | ~20 |
| `ames_sorts` | Malum (âmes, autel, artefacts) et Iron's Spells (encres, livres, enclume arcanique, boss mages) | `magnetosphere:nether` | ~25 |

Fil narratif : les Échos des Architectes parlent dans ces chapitres. Chaque chapitre révèle un morceau de la chute des Architectes (le Silence).

## Groupe Vie (`vie`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `agriculture` | serres, Farmer's Delight, élevage (palier 3), Mystical Agriculture par palier, automatisation des récoltes (Industrial Foregoing, Create) | `naufrage:spiruline` | ~30 |

## Groupe Exploration (`exploration`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `ysora` | les biomes morts, la glace de régolithe, les météorites AE2, les zones terraformées, l'épave ; découvertes archéologiques | `naufrage:reveil` | ~15 |
| `espace` | Ad Astra : oxygène, combinaisons, lune, Mars, Vénus, Mercure, Glacio, matières de chaque astre (desh, ostrum, calorite) | `eveil:nasa` | ~25 |
| `portes` | Portes des Architectes, Sylve (progression des boss de la Twilight Forest), le Manteau, le Vide | `eveil:calme` | ~20 |

## Groupe Combat (`combat`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `equipement` | armes et armures par ère, Apotheosis (raretés, gemmes), Artifacts, Relics | `naufrage:fer` | ~20 |
| `gardiens` | boss de Cataclysm (préparation, butin, Fragments d'Architecte), Gateways (assauts des Dériveurs), épreuves de difficulté croissante | `magnetosphere:tempetes` | ~20 |

## Groupe Hélion (`helion`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `contrats` | le Consortium Hélion reprend contact (balise radio). Contrats répétables : livrer une production (lingots, plastique, circuits, nourriture) contre des Crédits Hélion. Paliers de réputation par nombre de contrats remplis. Boutique : quêtes à récompense « choix » qui échangent des crédits contre des objets de confort (jamais de composant d'ère). | `hydrosphere:courant` | ~25 |

Personnages qui donnent des objectifs : VESTA (Histoire), les Échos (Résonance), Hélion (contrats). Chacun a sa voix.

## Chapitres facultatifs des mods ajoutés (2026-12-03)

Chapitres de branches pour les mods ajoutés les 2 et 3 décembre. Tous sont facultatifs : chacun s'ouvre sur une quête facultative `ext_*` placée dans le chapitre d'ère où le mod se débloque (elle porte un lien vers l'introduction du chapitre). Pas de recette décrite : les textes disent le rôle de l'objet.

| Chapitre | Groupe | Contenu | Ouvert par | Quêtes |
|---|---|---|---|---|
| `create_extra` | technologie | Create Ore Excavation, Create Encased, Copycats+, Slice & Dice, Enchantment Industry | `atmosphere:deployeur` | 8 |
| `logistique` | technologie | XNet, Modular Routers, Entangled | `hydrosphere:circuit` | 7 |
| `enderio` | technologie | Ender IO : alliages, conduits, condensateurs, âmes | `biosphere:circuit_meka` | 9 |
| `fermes` | technologie | Mob Grinding Utils, Item Collectors | `biosphere:bio` | 6 |
| `stockage_plus` | technologie | Applied Flux, Expanded AE, AE Additions, ME Requester, Ender Storage | `magnetosphere:reseau` | 6 |
| `integrated` | technologie | Integrated Dynamics, Tunnels, Crafting, Scripting | `magnetosphere:circuits_av` | 7 |
| `ordinateurs` | technologie | CC: Tweaked, Advanced Peripherals, CC:C Bridge | `eveil:decode` | 7 |
| `reacteurs` | technologie | Extreme Reactors, Energy Meter | `eveil:orbe` | 6 |
| `botania` | resonance | Botania Revived : mana, manasteel, terrasteel | `biosphere:bio` | 8 |
| `arcanus` | resonance | Forbidden and Arcanus, Apothic Enchanting | `magnetosphere:arcane` | 6 |
| `psi` | resonance | Psi | `magnetosphere:alliage` | 5 |
| `sang` | resonance | EvilCraft, Reliquary Reincarnations | `magnetosphere:nether` | 6 |
| `ars_ext` | resonance | Ars Elemancy, Ars Additions, Ars Controle, glyphes en plus | `source:maitrise` | 5 |
| `cuisine` | vie | Cooking et Farming for Blockheads, Croptopia, Cultural Delights, Spice of Life | `agriculture:cuisine` | 7 |
| `botany` | vie | Botany Pots, paliers, Mystical Agradditions | `agriculture:serre` | 5 |
| `confort` | vie | Comforts, Trash Cans, Time in a Bottle, Iron Jetpacks, Compact Machines, Baubley Heart Canisters | `naufrage:four` | 7 |
| `undergarden` | exploration | The Undergarden | `hydrosphere:circuit` | 5 |
| `manteau` | exploration | Infernal Expansion | `magnetosphere:nether` | 4 |
| `explorateur` | exploration | Explorer's Compass, Nature's Compass, Scannable, Corail Tombstone, Tempad | `magnetosphere:tempetes` | 6 |

Quêtes de liaison (facultatives, une par chapitre ci-dessus) : `atmosphere:ext_create`, `hydrosphere:ext_logistique` et `ext_undergarden`, `biosphere:ext_enderio`, `ext_botania` et `ext_fermes`, `magnetosphere:ext_stockage`, `ext_integrated`, `ext_arcanus`, `ext_psi`, `ext_sang`, `ext_manteau` et `ext_explorateur`, `eveil:ext_ordinateurs` et `ext_reacteurs`, `agriculture:ext_cuisine` et `ext_botany`, `source:ext_extensions`.

Pas de chapitre propre : les mods de décoration (Macaw's, Rechiseled, Architect's Palette, Factory Blocks, XyCraft...), de performance et de client.

## Passe « Ragnamod VII » (2026-12-04)

Les quêtes étaient jugées trop vides. Pour chaque mod présent à la fois dans Ragnamod VII (lecture seule) et dans notre pack, on a repris la **couverture** (machines, paliers, dépendances, types de tâches) et réécrit tous les textes en français et en anglais (aucune phrase recopiée). Les tâches restent à l'échelle de nos ères : aucun objet n'est demandé avant l'ère où son composant existe (contrôle `checkera` à la main, voir la liste ci-dessous), les récompenses sont des caisses d'ère, de l'XP ou des matériaux modestes.

Mods de Ragnamod absents du pack (donc sans reprise) : Thermal, Blood Magic, Blue Skies, Hexerei, Spirit, FTB Industrial Contraptions, Extended Crafting/Avaritia, Creative Stuff, Beyond Earth (Ad Astra couvert par `espace`).

Nouveaux chapitres facultatifs, chacun ouvert par une quête de liaison facultative d'un chapitre d'ère :

| Chapitre | Groupe | Contenu | Ouvert par | Quêtes |
|---|---|---|---|---|
| `industrial_foregoing` | technologie | cadres, améliorations, trous noirs, champs, élevages, latex, bioréaction, usine d'enchantement, foreuse laser | `biosphere:plastique` (liaison `biosphere:ext_industrial`) | 26 |
| `powah` | technologie | orbe, bâtons, cristaux, panneaux, générateurs, cellules, câbles, réacteur | `magnetosphere:processeur` (liaison `magnetosphere:ext_powah`) | 17 |
| `alchimie` | technologie | dissolveur, combineur, compacteur, atomiseur, fission, fusion | `magnetosphere:processeur` (liaison `magnetosphere:ext_alchimie`) | 8 |
| `aura` | résonance | Nature's Aura : autel, bouteilles, arbre ancien, caches, détecteurs | `biosphere:circuit_org` (liaison `biosphere:ext_aura`) | 18 |

Chapitres existants étoffés : `botania` (+30 : fleurs de chaleur, de ferme, de logistique, runes, bagues, armures, portail d'Alfheim, Gardien de Gaïa, tiare), `psi` (+11 : cadres, cœurs, prises, batteries, balles, exosquelette), `arcanus` (+10), `sang` (+9), `source` (+12 : charmes, prises de source, essences, anneaux), `esprits` (+11 : craies, pentacles, stabilisateurs, trou de ver, afrit, mineurs), `mecanique` (+12 : fluides, châssis, ascenseur, affichage), `industrie` (+14 : câbles, moules, cloche, armure pneumatique, mélangeur), `stockage` (+10 : terminaux, interfaces, P2P, sécurité), `haute_technologie` (+4 : matrice, modèles, centre de données HNN), `ordinateurs`, `reacteurs`, `undergarden`, `cuisine`.

Tableau avant/après :

| Chapitre | Avant | Après | Ajoutées |
|---|---|---|---|
| `alchimie` | nouveau | 8 | +8 |
| `arcanus` | 6 | 16 | +10 |
| `aura` | nouveau | 18 | +18 |
| `biosphere` | 22 | 24 | +2 |
| `botania` | 8 | 38 | +30 |
| `cuisine` | 7 | 8 | +1 |
| `esprits` | 24 | 35 | +11 |
| `haute_technologie` | 28 | 32 | +4 |
| `industrial_foregoing` | nouveau | 26 | +26 |
| `industrie` | 27 | 41 | +14 |
| `magnetosphere` | 25 | 27 | +2 |
| `mecanique` | 28 | 40 | +12 |
| `ordinateurs` | 7 | 11 | +4 |
| `powah` | nouveau | 17 | +17 |
| `psi` | 5 | 16 | +11 |
| `reacteurs` | 6 | 8 | +2 |
| `sang` | 6 | 15 | +9 |
| `source` | 27 | 39 | +12 |
| `stockage` | 31 | 41 | +10 |
| `undergarden` | 5 | 6 | +1 |
| **Total** | 868 | 1072 | +204 |
