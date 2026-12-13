# A1 : analyse du livre de quêtes Ragnamod VII In The Sky

Généré le 2026-12-13 par `G:\dev-tmp\galactic\mission-quetes\A1\build_all.py` (lecture seule sur l'instance Ragnamod). Mission m-iymms, lot A1, fil Architecture. Tous les chiffres viennent des scripts ; le détail lisible par machine est dans `A1-correspondance.json`.

## 1. Résumé

- RVII : **35 chapitres, 2159 quêtes**, aucun groupe de chapitres (`chapter_groups.snbt` vide, ordre par `order_index`), aucun fichier de langue (textes en anglais dans les SNBT).
- Ysora aujourd'hui : **60 chapitres, 1069 quêtes** dans le livre généré. Les sources YAML au commit 6fcadeb donnent 1069 quêtes ; le chiffre de 1 066 du brief vient de la passe précédente.
- Faisabilité (mods présents dans Ysora) : **1498 quêtes RVII sur 2159** (69 %) sont réalisables ou sans objet ; 425 visent un mod absent et 236 un objet propre au pack RVII (`ragnamod_seven`, `kubejs`, machines Custom Machinery). 482 quêtes faisables sont déjà couvertes par un objet visé dans Ysora.
- Placement : RVII est environ **10 fois plus dense** qu'Ysora (médiane 0,45 quête par case contre 0,044 ; voisin le plus proche à 1,1 case contre 2,9). Le générateur Ysora pose les quêtes tous les 3 à 3,5 cases en x ; RVII les pose à la main tous les 0,5 à 1,5 case. C'est le constat principal pour Q0.
- Cible : **1500 quêtes sur 63 chapitres** (60 existants et 3 nouveaux : `feuille_de_route`, `mekanism`, `draconic_evolution`). Plus gros chapitres visés : `poulets` 67, `industrie` 66, `stockage` 65, `botania` 56.
- 9 chapitres RVII (459 quêtes) n'ont pas d'équivalent faute de mod, ou parce qu'ils sont propres à RVII.

## 2. Source, méthode, limites

- RVII : `config/ftbquests/quests` de l'instance Prism (chapters, reward_tables, data.snbt), lu par un parseur SNBT maison (`snbt.py`). Aucune écriture.
- Ysora : livre généré du worktree (`pack/overrides/config/ftbquests/quests`, mêmes métriques) et sources `quests-src/chapters/*.yaml` pour les comptes par chapitre.
- Mods d'Ysora : espaces de noms lus dans les jars du cache de build (`G:\dev-tmp\galactic\build\cache\mods` : `modId` des `neoforge.mods.toml` et modèles d'objets `assets/<ns>/models/item`), plus les ressources du mod compagnon et les objets KubeJS d'Ysora. Un espace n'est « présent » que s'il a un `modId` ou des modèles d'objets : les simples dossiers `data/<ns>` ne comptent pas (ils faussent Thermal et Tinkers).
- Substitutions d'espaces de noms RVII vers Ysora : `beyond_earth` vers `ad_astra`, `beyond_earth_giselle_addon` vers `ad_astra_giselle_addon`, `exnihilosequentia` vers `exdeorum`, `createsifter` vers `exdeorum`.
- Statut d'une quête : `ok_item` (tous les objets existent comme modèle dans Ysora), `ok_mod` (le mod existe mais l'objet n'est pas retrouvé : renommage 1.20 vers 1.21, objet sans modèle, NBT ; à trancher par la table de remap A2), `neutre` (aucun objet : lecture, tag), `absent` (un mod manque), `pack` (objet propre à RVII).
- Limite : un modèle de jar n'est pas une preuve d'enregistrement (la passe de décembre l'a déjà montré). Les chiffres « faisables » sont exacts au niveau du mod, une borne haute au niveau de l'objet. A2 donnera le remap réel.
- « Candidates » = quêtes faisables dont aucun objet n'est déjà visé par une tâche Ysora (tout chapitre). Elles servent de base à la cible.

## 3. Le livre RVII dans son ensemble

Paramètres de `data.snbt` utiles : forme par défaut `circle`, `grid_scale` 0,5, `progression_mode` **linear** (Ysora : `flexible`), 2 objets de secours. Aucun groupe : les 35 chapitres forment une liste plate. Ordre du menu :

0 `welcome`, 1 `progression`, 2 `get_back_to_earth`, 3 `miscellaneous`, 4 `ars_nouveau`, 5 `create`, 6 `chickens`, 7 `mystical_agriculture`, 8 `add_astra`, 9 `nature_aura`, 10 `botania`, 11 `biomancy`, 12 `evilcraft`, 13 `hexerei`, 14 `blue_skies`, 15 `occultism`, 16 `blood_magic`, 17 `spirits`, 18 `forbidden_and_arcanus`, 19 `immersive_engineering`, 20 `ae2`, 21 `psi`, 22 `thermal`, 23 `powah`, 24 `ftb_industrial_contraption`, 25 `pneumaticcraft`, 26 `rftools_and_co`, 27 `industrial_foregoing`, 28 `mekanism`, 29 `hostil_neural_networks`, 30 `alchemistry`, 31 `draconic_evolution`, 32 `extended_crafting`, 33 `end_game`, 34 `creative_stuff`

**Le chapitre `progression` est un hub de portes.** 62 quêtes « case à cocher » en grille de 11 par 6 : 31 portes (une par mod, icône = objet emblématique du mod, forme engrenage) et 31 trophées (losange, récompense = un trophée décoratif). Chaque porte a pour parent une quête absente du livre, donc elle est démarrable d'emblée. **1903 quêtes sur 2159 (88 %) ont une porte parmi leurs dépendances** : une seule case cochée déverrouille tout un chapitre, d'où des dépendances très redondantes que RVII masque (`hide_dependency_lines`). Le chapitre `creative_stuff` dépend des 31 trophées (930 dépendances pour 30 quêtes).

**Dépendances orphelines** : 186 dépendances (124 hors `progression`) visent des ids absents du livre (quêtes supprimées) : botania 88, progression 62, immersive_engineering 18, mekanism 12, get_back_to_earth 2, create 1, industrial_foregoing 1, miscellaneous 1, rftools_and_co 1. Q0 doit les ignorer.

Images de chapitre : alchemistry 1, botania 2, draconic_evolution 1, extended_crafting 24, immersive_engineering 17, mekanism 9, miscellaneous 6, occultism 1, welcome 1 (décors : tableau périodique, schémas de machines, logo). `quest_links` : aucun. `hide_quest_details_until_startable` : seulement `creative_stuff`. `dependency_requirement: one_completed` : 23 quêtes. Quêtes `hide` : 30 (toutes dans `creative_stuff`). Quêtes facultatives : 0.

## 4. Chapitre par chapitre (RVII)

Étendue en cases de grille (x min..max, y min..max). Surface = (largeur+1) x (hauteur+1) ; densité = quêtes par case de surface ; voisin = distance moyenne au plus proche voisin ; racines = quêtes sans dépendance interne ; prof. = plus longue chaîne ; fan-out = plus grand nombre d'enfants d'une quête ; comp. = composantes connexes ; obl., vert., hor. = part des arêtes obliques, verticales, horizontales.

| # | Chapitre | Quêtes | Dép. int. | Dép. autres ch. | x | y | Surface | Densité | Voisin | Racines | Prof. | Fan-out | Comp. | Obl. | Vert. | Hor. |
|---|---|---:|---:|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 0 | `welcome` | 10 | 9 | 0 | -2,0..1,0 | -2,0..4,5 | 30 | 0,33 | 1,42 | 1 | 1 | 9 | 1 | 67 % | 33 % | 0 % |
| 1 | `progression` | 62 | 31 | 0 | 0,0..10,0 | 0,0..5,0 | 66 | 0,94 | 1,00 | 31 | 1 | 1 | 31 | 0 % | 100 % | 0 % |
| 2 | `get_back_to_earth` | 82 | 108 | 0 | 1,5..32,5 | -4,5..3,0 | 272 | 0,30 | 1,19 | 2 | 38 | 8 | 2 | 52 % | 17 % | 32 % |
| 3 | `miscellaneous` | 160 | 92 | 146 | -12,5..10,0 | -4,5..8,5 | 329 | 0,49 | 1,03 | 76 | 14 | 7 | 76 | 30 % | 30 % | 39 % |
| 4 | `ars_nouveau` | 47 | 47 | 45 | -1,5..11,2 | -3,8..3,2 | 110 | 0,43 | 1,19 | 1 | 9 | 9 | 1 | 49 % | 30 % | 21 % |
| 5 | `create` | 96 | 107 | 89 | -2,5..16,0 | -6,0..3,5 | 205 | 0,47 | 1,06 | 4 | 12 | 13 | 2 | 63 % | 26 % | 11 % |
| 6 | `chickens` | 190 | 6 | 337 | -10,0..10,0 | -11,0..10,0 | 462 | 0,41 | 1,12 | 184 | 6 | 1 | 184 | 83 % | 0 % | 17 % |
| 7 | `mystical_agriculture` | 59 | 63 | 3 | -1,0..16,0 | -3,5..5,5 | 180 | 0,33 | 1,18 | 3 | 13 | 10 | 2 | 65 % | 25 % | 10 % |
| 8 | `add_astra` | 18 | 6 | 18 | -2,5..2,5 | -3,5..2,5 | 42 | 0,43 | 1,11 | 12 | 1 | 1 | 12 | 67 % | 0 % | 33 % |
| 9 | `nature_aura` | 22 | 23 | 23 | -2,0..2,0 | -1,5..4,0 | 32 | 0,68 | 1,02 | 2 | 8 | 3 | 2 | 44 % | 30 % | 26 % |
| 10 | `botania` | 114 | 119 | 115 | 0,0..20,0 | -4,5..5,5 | 231 | 0,49 | 1,11 | 1 | 22 | 50 | 1 | 82 % | 11 % | 7 % |
| 11 | `biomancy` | 13 | 14 | 2 | 0,0..6,5 | -2,0..2,0 | 38 | 0,35 | 1,25 | 2 | 5 | 3 | 1 | 93 % | 7 % | 0 % |
| 12 | `evilcraft` | 35 | 34 | 35 | -2,0..7,0 | -2,0..2,5 | 55 | 0,64 | 1,03 | 2 | 8 | 7 | 2 | 38 % | 38 % | 24 % |
| 13 | `hexerei` | 20 | 17 | 20 | -1,5..3,5 | -2,5..3,5 | 42 | 0,48 | 1,03 | 3 | 3 | 10 | 3 | 65 % | 12 % | 24 % |
| 14 | `blue_skies` | 31 | 38 | 31 | -3,0..3,0 | -1,5..5,0 | 52 | 0,59 | 1,06 | 1 | 5 | 9 | 1 | 71 % | 21 % | 8 % |
| 15 | `occultism` | 65 | 132 | 65 | -9,5..9,5 | -9,0..10,0 | 400 | 0,16 | 1,51 | 1 | 10 | 14 | 1 | 89 % | 6 % | 4 % |
| 16 | `blood_magic` | 69 | 78 | 67 | -2,5..7,0 | -4,5..6,0 | 121 | 0,57 | 1,05 | 1 | 8 | 12 | 1 | 68 % | 12 % | 20 % |
| 17 | `spirits` | 10 | 10 | 12 | -0,5..1,5 | -2,0..2,0 | 15 | 0,67 | 1,01 | 3 | 3 | 3 | 1 | 60 % | 10 % | 30 % |
| 18 | `forbidden_and_arcanus` | 29 | 28 | 28 | 0,0..11,0 | -1,0..2,0 | 48 | 0,60 | 1,12 | 5 | 5 | 4 | 2 | 50 % | 14 % | 36 % |
| 19 | `immersive_engineering` | 74 | 47 | 74 | -2,5..20,5 | -3,5..5,0 | 228 | 0,33 | 1,48 | 31 | 8 | 10 | 29 | 64 % | 15 % | 21 % |
| 20 | `ae2` | 57 | 55 | 60 | -7,5..0,5 | -6,5..4,0 | 104 | 0,55 | 1,05 | 6 | 11 | 11 | 4 | 78 % | 18 % | 4 % |
| 21 | `psi` | 34 | 33 | 34 | -1,5..9,5 | -3,0..5,0 | 108 | 0,32 | 1,16 | 1 | 5 | 7 | 1 | 48 % | 30 % | 21 % |
| 22 | `thermal` | 67 | 58 | 65 | 0,0..16,0 | 0,0..5,5 | 110 | 0,61 | 1,06 | 15 | 7 | 27 | 14 | 40 % | 33 % | 28 % |
| 23 | `powah` | 27 | 26 | 27 | 0,0..10,0 | -1,5..1,5 | 44 | 0,61 | 1,06 | 2 | 2 | 17 | 2 | 54 % | 4 % | 42 % |
| 24 | `ftb_industrial_contraption` | 81 | 86 | 79 | 0,0..19,5 | -8,5..3,5 | 266 | 0,30 | 1,23 | 1 | 9 | 8 | 1 | 19 % | 49 % | 33 % |
| 25 | `pneumaticcraft` | 39 | 43 | 39 | 0,0..14,5 | -3,0..1,0 | 78 | 0,50 | 1,13 | 3 | 14 | 11 | 3 | 33 % | 21 % | 46 % |
| 26 | `rftools_and_co` | 25 | 23 | 25 | -3,0..5,5 | -2,5..2,5 | 57 | 0,44 | 1,07 | 3 | 5 | 11 | 2 | 44 % | 9 % | 48 % |
| 27 | `industrial_foregoing` | 50 | 66 | 50 | -2,5..15,5 | -2,5..2,5 | 114 | 0,44 | 1,11 | 1 | 12 | 16 | 1 | 62 % | 15 % | 23 % |
| 28 | `mekanism` | 121 | 92 | 117 | -4,0..21,8 | -4,0..8,0 | 348 | 0,35 | 1,15 | 31 | 7 | 22 | 30 | 33 % | 30 % | 37 % |
| 29 | `hostil_neural_networks` | 20 | 23 | 20 | 0,0..10,0 | -2,0..1,0 | 44 | 0,46 | 1,10 | 4 | 3 | 8 | 2 | 26 % | 39 % | 35 % |
| 30 | `alchemistry` | 129 | 146 | 128 | -10,5..6,5 | -10,5..2,5 | 252 | 0,51 | 1,02 | 1 | 3 | 65 | 1 | 94 % | 6 % | 0 % |
| 31 | `draconic_evolution` | 64 | 74 | 77 | -1,5..15,0 | -5,0..4,0 | 175 | 0,37 | 1,08 | 7 | 9 | 18 | 3 | 43 % | 20 % | 36 % |
| 32 | `extended_crafting` | 138 | 137 | 164 | -1,5..13,5 | -4,0..4,0 | 144 | 0,96 | 0,59 | 1 | 3 | 120 | 1 | 86 % | 6 % | 8 % |
| 33 | `end_game` | 71 | 72 | 198 | -5,0..17,5 | -6,0..2,5 | 223 | 0,32 | 1,12 | 20 | 7 | 25 | 2 | 61 % | 11 % | 28 % |
| 34 | `creative_stuff` | 30 | 29 | 933 | -4,0..4,0 | -6,0..1,0 | 72 | 0,42 | 1,07 | 14 | 6 | 4 | 5 | 66 % | 7 % | 28 % |
| | **Total** | **2159** | 1972 | 3126 | | | 5097 | 0,42 | | | | | | | | |

Formes, tailles et lignes :

| Chapitre | Formes (nombre) | Tailles (nombre) | Grosses >= 1,5 | Petites < 1 | Lignes masquées | Images |
|---|---|---|---:|---:|---:|---:|
| `welcome` | gear 3, déf. circle 3, square 1, diamond 1, octagon 1, heart 1 | 1,0 : 8, 2,0 : 2 | 2 | 0 | 0 | 1 |
| `progression` | diamond 31, déf. gear 30, gear 1 | 1,0 : 62 | 0 | 0 | 0 | 0 |
| `get_back_to_earth` | déf. square 74, octagon 4, hexagon 3, gear 1 | 1,0 : 76, 1,5 : 2, 2,0 : 4 | 6 | 0 | 3 | 0 |
| `miscellaneous` | square 158, hexagon 2 | 1,0 : 158, 2,0 : 2 | 2 | 0 | 0 | 6 |
| `ars_nouveau` | square 29, circle 8, pentagon 6, octagon 2, hexagon 1, rsquare 1 | 1,0 : 42, 1,5 : 5 | 5 | 0 | 1 | 0 |
| `create` | square 90, octagon 5, déf. circle 1 | 1,0 : 88, 1,5 : 3, 2,0 : 5 | 8 | 0 | 17 | 0 |
| `chickens` | square 178, rsquare 7, hexagon 4, octagon 1 | 1,0 : 185, 1,5 : 1, 2,0 : 3, 3,0 : 1 | 5 | 0 | 1 | 0 |
| `mystical_agriculture` | déf. circle 52, diamond 6, octagon 1 | 1,0 : 51, 1,5 : 1, 2,0 : 7 | 8 | 0 | 0 | 0 |
| `add_astra` | square 17, hexagon 1 | 1,0 : 17, 2,0 : 1 | 1 | 0 | 1 | 0 |
| `nature_aura` | square 22 | 1,0 : 21, 1,5 : 1 | 1 | 0 | 0 | 0 |
| `botania` | circle 65, square 49 | 0,07 : 2, 1,0 : 100, 2,0 : 12 | 12 | 2 | 47 | 2 |
| `biomancy` | déf. circle 12, octagon 1 | 1,0 : 12, 1,5 : 1 | 1 | 0 | 0 | 0 |
| `evilcraft` | square 34, gear 1 | 1,0 : 34, 1,5 : 1 | 1 | 0 | 1 | 0 |
| `hexerei` | square 20 | 1,0 : 19, 2,0 : 1 | 1 | 0 | 1 | 0 |
| `blue_skies` | square 31 | 1,0 : 30, 2,0 : 1 | 1 | 0 | 8 | 0 |
| `occultism` | square 49, circle 15, octagon 1 | 1,0 : 64, 1,5 : 1 | 1 | 0 | 1 | 1 |
| `blood_magic` | square 65, gear 3, hexagon 1 | 1,0 : 65, 1,5 : 3, 2,0 : 1 | 4 | 0 | 8 | 0 |
| `spirits` | square 10 | 1,0 : 10 | 0 | 0 | 0 | 0 |
| `forbidden_and_arcanus` | square 28, gear 1 | 1,0 : 26, 1,5 : 1, 2,0 : 2 | 3 | 0 | 1 | 0 |
| `immersive_engineering` | square 57, déf. circle 17 | 0,5 : 17, 1,0 : 56, 2,0 : 1 | 1 | 17 | 0 | 17 |
| `ae2` | square 57 | 1,0 : 56, 2,0 : 1 | 1 | 0 | 20 | 0 |
| `psi` | square 27, octagon 3, hexagon 2, rsquare 1, gear 1 | 1,0 : 29, 1,5 : 3, 2,0 : 2 | 5 | 0 | 0 | 0 |
| `thermal` | square 65, hexagon 2 | 1,0 : 65, 2,0 : 2 | 2 | 0 | 12 | 0 |
| `powah` | square 25, octagon 1, hexagon 1 | 1,0 : 25, 2,0 : 2 | 2 | 0 | 13 | 0 |
| `ftb_industrial_contraption` | square 76, hexagon 2, octagon 2, gear 1 | 1,0 : 76, 2,0 : 5 | 5 | 0 | 0 | 0 |
| `pneumaticcraft` | square 36, hexagon 2, octagon 1 | 1,0 : 36, 2,0 : 3 | 3 | 0 | 0 | 0 |
| `rftools_and_co` | square 23, hexagon 1, octagon 1 | 1,0 : 23, 1,5 : 1, 2,0 : 1 | 2 | 0 | 0 | 0 |
| `industrial_foregoing` | square 47, octagon 2, hexagon 1 | 1,0 : 47, 1,5 : 2, 2,0 : 1 | 3 | 0 | 16 | 0 |
| `mekanism` | square 111, déf. circle 9, octagon 1 | 0,5 : 8, 1,0 : 109, 1,5 : 3, 2,0 : 1 | 4 | 8 | 22 | 9 |
| `hostil_neural_networks` | square 16, hexagon 1, gear 1, déf. circle 1, octagon 1 | 1,0 : 18, 2,0 : 2 | 2 | 0 | 0 | 0 |
| `alchemistry` | déf. square 83, circle 35, square 6, hexagon 2, gear 2, octagon 1 | 1,0 : 124, 1,5 : 2, 2,0 : 3 | 5 | 0 | 119 | 1 |
| `draconic_evolution` | square 55, diamond 4, octagon 3, hexagon 2 | 1,0 : 60, 2,0 : 4 | 4 | 0 | 19 | 1 |
| `extended_crafting` | circle 128, square 6, octagon 2, hexagon 1, déf. circle 1 | 0,5 : 120, 1,0 : 15, 2,0 : 3 | 3 | 120 | 120 | 24 |
| `end_game` | square 31, circle 25, diamond 8, gear 7 | 1,0 : 63, 2,0 : 6, 3,0 : 1, 5,0 : 1 | 8 | 0 | 3 | 0 |
| `creative_stuff` | déf. circle 30 | 1,0 : 28, 2,0 : 2 | 2 | 0 | 2 | 0 |

Tâches et récompenses :

| Chapitre | Tâches (types) | Tâches par quête | Multi-tâches | Filtre tag | count > 1 | count >= 64 | Avec récompense | Récompense = objet de la tâche | random_bonus | Checkmark |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `welcome` | checkmark 10 | 1 | 0 | 0 | 0 | 0 | 30 % | 0 | 0 | 10 |
| `progression` | checkmark 62 | 1 | 0 | 0 | 0 | 0 | 50 % | 0 | 0 | 62 |
| `get_back_to_earth` | item 101, checkmark 3, dimension 3, observation 1 | 1,32 | 10 | 0 | 6 | 0 | 100 % | 19 | 16 | 3 |
| `miscellaneous` | item 256, kill 5, checkmark 2 | 1,64 | 54 | 7 | 15 | 2 | 100 % | 50 | 121 | 2 |
| `ars_nouveau` | item 53, checkmark 4 | 1,21 | 5 | 1 | 7 | 0 | 96 % | 17 | 21 | 4 |
| `create` | item 99 | 1,03 | 3 | 0 | 16 | 0 | 100 % | 69 | 59 | 0 |
| `chickens` | item 207 | 1,09 | 17 | 0 | 0 | 0 | 100 % | 1 | 153 | 0 |
| `mystical_agriculture` | item 205, checkmark 1 | 3,49 | 32 | 0 | 0 | 0 | 100 % | 8 | 6 | 1 |
| `add_astra` | item 24, dimension 4 | 1,56 | 6 | 0 | 1 | 0 | 100 % | 2 | 9 | 0 |
| `nature_aura` | item 45 | 2,05 | 11 | 1 | 16 | 0 | 100 % | 13 | 20 | 0 |
| `botania` | item 174, kill 2, dimension 1 | 1,55 | 24 | 1 | 13 | 0 | 98 % | 24 | 45 | 0 |
| `biomancy` | item 11, checkmark 2 | 1 | 0 | 0 | 0 | 0 | 100 % | 8 | 2 | 2 |
| `evilcraft` | item 35 | 1 | 0 | 0 | 0 | 0 | 100 % | 18 | 19 | 0 |
| `hexerei` | item 23 | 1,15 | 2 | 1 | 1 | 0 | 100 % | 8 | 8 | 0 |
| `blue_skies` | item 65, kill 4, dimension 2 | 2,29 | 16 | 0 | 0 | 0 | 100 % | 8 | 20 | 0 |
| `occultism` | item 60, checkmark 15, observation 1 | 1,17 | 10 | 0 | 1 | 0 | 100 % | 24 | 18 | 15 |
| `blood_magic` | item 90 | 1,30 | 6 | 0 | 9 | 0 | 100 % | 31 | 29 | 0 |
| `spirits` | item 11 | 1,10 | 1 | 0 | 1 | 0 | 100 % | 5 | 9 | 0 |
| `forbidden_and_arcanus` | item 48 | 1,66 | 4 | 1 | 11 | 0 | 100 % | 13 | 10 | 0 |
| `immersive_engineering` | item 175, checkmark 18 | 2,61 | 27 | 0 | 112 | 5 | 77 % | 21 | 31 | 18 |
| `ae2` | item 78 | 1,37 | 13 | 0 | 5 | 0 | 100 % | 45 | 22 | 0 |
| `psi` | item 41 | 1,21 | 3 | 0 | 5 | 0 | 100 % | 27 | 7 | 0 |
| `thermal` | item 83 | 1,24 | 4 | 0 | 0 | 0 | 100 % | 26 | 5 | 0 |
| `powah` | item 27 | 1 | 0 | 13 | 10 | 0 | 100 % | 10 | 21 | 0 |
| `ftb_industrial_contraption` | item 96 | 1,19 | 9 | 0 | 8 | 1 | 100 % | 61 | 30 | 0 |
| `pneumaticcraft` | item 66 | 1,69 | 5 | 0 | 9 | 0 | 100 % | 22 | 15 | 0 |
| `rftools_and_co` | item 30 | 1,20 | 3 | 0 | 5 | 0 | 100 % | 14 | 4 | 0 |
| `industrial_foregoing` | item 58 | 1,16 | 7 | 0 | 2 | 0 | 100 % | 21 | 2 | 0 |
| `mekanism` | item 177, checkmark 8 | 1,53 | 24 | 0 | 37 | 3 | 93 % | 38 | 37 | 8 |
| `hostil_neural_networks` | item 23, checkmark 1 | 1,20 | 1 | 0 | 3 | 0 | 95 % | 18 | 9 | 1 |
| `alchemistry` | item 147 | 1,14 | 4 | 0 | 2 | 0 | 100 % | 11 | 5 | 0 |
| `draconic_evolution` | item 115 | 1,80 | 22 | 0 | 9 | 0 | 100 % | 22 | 4 | 0 |
| `extended_crafting` | item 141 | 1,02 | 1 | 0 | 0 | 0 | 100 % | 127 | 8 | 0 |
| `end_game` | item 103 | 1,45 | 8 | 1 | 15 | 2 | 99 % | 52 | 4 | 0 |
| `creative_stuff` | item 33 | 1,10 | 1 | 0 | 0 | 0 | 100 % | 0 | 0 | 0 |

## 5. Constats de style transposables

### Grille et densité
- Les quêtes sont posées à la main sur une grille de 0,5 : 28 chapitres sur 35 ont 100 % de leurs quêtes sur la demi-case.
- Pas (|dx| ; |dy|) les plus fréquents sur 1972 arêtes internes : (0 ; 1) : 167, (1 ; 0) : 132, (1 ; 0,5) : 115, (0,5 ; 1) : 101, (1 ; 1) : 101, (1,5 ; 0) : 95, (0 ; 1,5) : 91, (0,5 ; 1,5) : 70. Une quête est donc le plus souvent à 1 case de sa dépendance, en vertical ou en horizontal, puis à 1,5 case, puis en diagonale 0,5 x 1.
- Densité médiane **0,45 quête par case** (mini 0,16, maxi 0,96), voisin le plus proche médian **1,10 case**. Chapitres les plus lâches : `occultism` (0,16), `get_back_to_earth` (0,30), `ftb_industrial_contraption` (0,30) ; les plus serrés : `extended_crafting` (0,96), `nature_aura` (0,68), `spirits` (0,67).
- Forme du chapitre : rapport largeur / hauteur médian **1,70** (plus large que haut). Sens de lecture dominant (moyenne des vecteurs de dépendance) sur 34 chapitres de 10 quêtes ou plus : vers la droite 21, vers le bas 9, vers le haut 2, vers la gauche 2.
- Arêtes : 60 % obliques, 20 % verticales, 20 % horizontales. Ysora : 0 % verticales (le générateur n'en fait jamais).

### Branches, grappes, quête centrale
- Chaîne linéaire (une dépendance interne, au plus un enfant) : 62 % des quêtes ; le reste est en éventail ou en fusion. Fusions (2 dépendances internes ou plus) : 168 quêtes (8 %).
- **Quête centrale** : la quête du chapitre qui a le plus d'enfants en a en moyenne **16,3** (maximum 120) ; elle est de taille 1,5 ou plus dans 47 % des chapitres et c'est une racine dans 35 %. Elle se trouve en moyenne à 24 % de la profondeur du chapitre : le centre est près du début, les branches partent de là.
- Rôle par taille : taille 1 : 1836 quêtes, 0,69 enfant en moyenne, 62 % de feuilles ; taille 1,5 à 2 : 111 quêtes, **6,1 enfants en moyenne**, 32 % de racines ; taille 0,5 : 147 quêtes, **toujours des feuilles** (100 %), à 82 % de la profondeur : ce sont des quêtes bonus en bout de branche.
- Forme comme signal : l'hexagone (29 quêtes) est le hub (**11,0 enfants en moyenne**), l'octogone (34) un sous-hub (3,6 enfants), l'engrenage (21) une quête d'information, le losange (19) un départ ou un trophée. `square` est la forme courante (1576 quêtes), `circle` celle des chapitres qui gardent le défaut (402).
- Il existe des chapitres « catalogue » : `chickens` a 184 composantes connexes (une quête isolée par race) et `miscellaneous` 76 : des rangées de quêtes autonomes. Ce modèle vaut pour les listes d'objets sans ordre (races, éléments), pas pour une progression.

### Début de chapitre et paliers
- 445 racines internes sur 34 chapitres (médiane 3 par chapitre) ; seulement 34 sont des quêtes « case à cocher » (immersive_engineering 18, mekanism 8, get_back_to_earth 2, ars_nouveau 1, biomancy 1, hostil_neural_networks 1, miscellaneous 1, mystical_agriculture 1, welcome 1) : un chapitre RVII **commence par un vrai objet à fabriquer**, pas par une page de lecture. La porte du hub `progression` fait office d'accueil. 11 chapitres de 10 quêtes ou plus n'ont qu'une seule racine (`alchemistry`, `ars_nouveau`, `blood_magic`, `blue_skies`, `botania`, `extended_crafting`, `ftb_industrial_contraption`, `industrial_foregoing`, `occultism`, `psi`, `welcome`), les autres partent de plusieurs racines.
- Pas de quête d'introduction par chapitre. Les rares quêtes de lecture sont réparties ainsi : `immersive_engineering` 18, `occultism` 15, `mekanism` 8, `ars_nouveau` 4, `get_back_to_earth` 3, `biomancy` 2, `miscellaneous` 2, `hostil_neural_networks` 1, `mystical_agriculture` 1 ; la description de la première quête sert d'amorce (une ou deux lignes).
- Paliers : l'enchaînement par tiers de machine se fait en ligne droite, chaque palier dans la case voisine ; la fusion de deux branches se fait par une quête à plusieurs dépendances, jamais par une quête de lecture.
- Quêtes « lecture » (case à cocher) : 126 au total, dont 62 dans `progression` et 10 dans `welcome` ; hors ces deux chapitres, 54 sur 2087, soit 2,6 %. Ysora : 167 sur 1069 (15,6 %).
- Quêtes de liaison entre chapitres : aucune quête dédiée ; le lien est la dépendance vers une porte de `progression` (section 3) et quelques dépendances directes entre chapitres voisins (`end_game` et `extended_crafting`, `blood_magic` vers `botania`, `draconic_evolution` vers `alchemistry`).

### Tâches
- Types : item 2900, dimension 10, checkmark 64, kill 11, observation 2. Aucune tâche `advancement`, `structure`, `biome`, `stat` ni `fluid`. Ysora en a 42 `advancement`, 5 `structure`, 7 `biome`.
- Une tâche par quête dans 84 % des cas ; plusieurs tâches pour les ensembles (armures, kits : jusqu'à 16). Ysora : 64 % à une tâche.
- Quantités : 1 objet dans 2581 tâches, 2 à 9 dans 212, 10 à 63 dans 94, **64 ou plus dans 13 seulement** : pas de quête « fabrique 64 X ». Ysora : 54 tâches de 64 ou plus.
- Filtres par tag (`itemfilters:tag`) : 26 tâches. Titre de quête personnalisé : 19 % (sinon le nom de l'objet) ; icône personnalisée : 10 % ; description : 92 % des quêtes, 2,0 ligne en moyenne.

## 6. Récompenses

- Types : item 2107, random 2, choice 2, xp 1. **Une seule récompense par quête** dans 97 % des cas ; 38 quêtes sans récompense (dont les portes), 35 avec 2 à 6.
- 60 % des récompenses `item` sont un **autre objet que celui de la tâche** (lingots, matériaux utiles à l'étape suivante, souvent par 8, 16, 32 ou 64) ; 40 % rendent l'objet fabriqué.
- `random_bonus` sur 769 récompenses (36 %) : valeurs 3, 7, 15, 32, 63 surtout (bonus aléatoire de 0 à 3, 7, 15 objets de plus).
- Tables de récompenses : **4 seulement** (`beginning` 5 entrées, `blood_magic` 5, `infinity_blade` 2, `tiny_agglomerate` 24), toutes en tirage unique (`loot_size` 1), appelées par 4 quêtes (2 `random`, 2 `choice`). Un seul `xp` dans tout le livre.
- Équilibrage : ni devise, ni XP, ni coffre de palier. Le rythme est d'environ 0,99 récompense par quête, un flux de matériaux continu qui finance la progression. Ysora : 1,78 récompenses par quête (types : item 666, xp_levels 237, loot 349, xp 601, choice 38, command 14), et seulement 8 % des récompenses `item` rendent l'objet de la tâche.

## 7. Ysora aujourd'hui, comparé à RVII

| Mesure | RVII | Ysora |
|---|---:|---:|
| Chapitres | 35 | 60 |
| Quêtes | 2159 | 1069 |
| Quêtes par chapitre (moyenne) | 61,7 | 17,8 |
| Plus gros chapitres | chickens 190, miscellaneous 160, extended_crafting 138, alchemistry 129 | poulets 48, industrie 41, mecanique 40, stockage 40 |
| Surface totale des chapitres (cases) | 5097 | 29406 |
| Densité médiane (quêtes par case) | 0,45 | 0,044 |
| Voisin le plus proche médian (cases) | 1,10 | 2,88 |
| Pas horizontal le plus fréquent entre dépendances | 1,0 case | 3,0 cases |
| Arêtes verticales | 20 % | 0 % |
| Grosses quêtes (taille >= 1,5) | 114 (5 %) | 209 (20 %) |
| Quêtes de lecture (case à cocher seule) | 5,8 % | 15,6 % |
| Tâches par quête | 1,41 | 1,54 |
| Récompenses par quête | 0,99 | 1,78 |
| Mode de progression | linear | flexible |

Cause : le placement automatique d'Ysora (`tools/quests_layout.py`) étale l'arbre sur une ligne par feuille avec 3 à 3,5 cases par colonne. Il supprime tout croisement et toute traversée, au prix d'une carte presque vide : une quête toutes les 23 cases carrées en médiane contre une toutes les 2,2 chez RVII.

## 8. Faisabilité et correspondance RVII vers Ysora

`Fais.` = quêtes faisables (mods présents), `Couv.` = déjà couvertes par un objet visé dans Ysora, `Cand.` = faisables non couvertes. Les chapitres répartis (`get_back_to_earth`, `miscellaneous`) ont une ligne par cible. `Actuel` n'est donné que sur la ligne principale d'un chapitre Ysora ; `Visé` est la part de la ligne.

| RVII (quêtes) | Cible Ysora | Nouveau | Groupe | Quêtes de la ligne | Fais. | Couv. | Cand. | Actuel | Visé | Mods absents |
|---|---|---|---|---:|---:|---:|---:|---:|---:|---|
| `welcome` (10) | `accueil` |  | depart | 10 | 10 | 0 | 10 | 9 | 12 |  |
| `progression` (62) | `feuille_de_route` | oui | depart | 62 | 62 | 0 | 62 | 0 | 30 |  |
| `get_back_to_earth` (82) | `naufrage` |  | histoire | 52 | 32 | 13 | 19 | 26 | 33 | ftbic, hexerei, immersivepetroleum, ragnamod_seven, tconstruct... |
| `get_back_to_earth` (82) | `ames_sorts` |  | resonance | 14 | 14 | 4 | 10 | 26 | 30 |  |
| `get_back_to_earth` (82) | `espace` |  | exploration | 9 | 9 | 0 | 9 |  | 3 |  |
| `get_back_to_earth` (82) | `undergarden` |  | exploration | 7 | 7 | 3 | 4 | 6 | 7 |  |
| `miscellaneous` (160) | `confort` |  | vie | 79 | 33 | 8 | 25 | 9 | 17 | cable_facades, camera, chickenchunks, compactcrafting, constructionwand... |
| `miscellaneous` (160) | `stockage` |  | technologie | 55 | 47 | 8 | 39 |  | 12 | dankstorage |
| `miscellaneous` (160) | `gardiens` |  | combat | 10 | 5 | 0 | 5 | 19 | 21 | ragnamod_seven |
| `miscellaneous` (160) | `fermes` |  | technologie | 16 | 16 | 0 | 16 | 6 | 11 |  |
| `ars_nouveau` (47) | `source` |  | resonance | 47 | 46 | 35 | 11 | 38 | 42 | ragnamod_seven |
| `create` (96) | `mecanique` |  | technologie | 96 | 93 | 76 | 17 | 40 | 47 | createqol, ftbic |
| `chickens` (190) | `poulets` |  | vie | 190 | 190 | 2 | 188 | 48 | 67 |  |
| `mystical_agriculture` (59) | `agriculture` |  | vie | 59 | 44 | 6 | 38 | 32 | 47 | matc, ragnamod_seven |
| `add_astra` (18) | `espace` |  | exploration | 18 | 17 | 0 | 17 | 24 | 31 | ragnamod_seven |
| `nature_aura` (22) | `aura` |  | resonance | 22 | 22 | 16 | 6 | 17 | 19 |  |
| `botania` (114) | `botania` |  | resonance | 114 | 93 | 45 | 48 | 38 | 56 | mythicbotany |
| `biomancy` (13) | aucun |  |  | 13 | 2 | 0 | 2 |  | 0 | biomancy |
| `evilcraft` (35) | `sang` |  | resonance | 35 | 34 | 18 | 16 | 15 | 21 | ragnamod_seven |
| `hexerei` (20) | aucun |  |  | 20 | 1 | 0 | 1 |  | 0 | hexerei |
| `blue_skies` (31) | aucun |  |  | 31 | 0 | 0 | 0 |  | 0 | blue_skies |
| `occultism` (65) | `esprits` |  | resonance | 65 | 65 | 34 | 31 | 35 | 47 |  |
| `blood_magic` (69) | aucun |  |  | 69 | 0 | 0 | 0 |  | 0 | bloodmagic, ragnamod_seven |
| `spirits` (10) | aucun |  |  | 10 | 0 | 0 | 0 |  | 0 | spirit |
| `forbidden_and_arcanus` (29) | `arcanus` |  | resonance | 29 | 28 | 11 | 17 | 16 | 23 | ragnamod_seven |
| `immersive_engineering` (74) | `industrie` |  | technologie | 74 | 69 | 19 | 50 | 41 | 60 | immersivepetroleum, thermal |
| `ae2` (57) | `stockage` |  | technologie | 57 | 54 | 21 | 33 | 40 | 53 | appbot, packagedauto |
| `psi` (34) | `psi` |  | resonance | 34 | 33 | 30 | 3 | 16 | 17 | ragnamod_seven |
| `thermal` (67) | aucun |  |  | 67 | 0 | 0 | 0 |  | 0 | ragnamod_seven, thermal, thermal_extra |
| `powah` (27) | `powah` |  | technologie | 27 | 27 | 10 | 17 | 17 | 24 |  |
| `ftb_industrial_contraption` (81) | aucun |  |  | 81 | 0 | 0 | 0 |  | 0 | fe_transformer, ftbic, myrtrees, ragnamod_seven |
| `pneumaticcraft` (39) | `industrie` |  | technologie | 39 | 39 | 23 | 16 |  | 6 |  |
| `rftools_and_co` (25) | `logistique` |  | technologie | 25 | 9 | 1 | 8 | 7 | 10 | rftoolspower, rftoolsstorage, rftoolsutility |
| `industrial_foregoing` (50) | `industrial_foregoing` |  | technologie | 50 | 50 | 32 | 18 | 23 | 30 |  |
| `mekanism` (121) | `mekanism` | oui | technologie | 121 | 117 | 34 | 83 | 0 | 32 | gravitationalmodulatingunittweaks, ragnamod_seven |
| `hostil_neural_networks` (20) | `haute_technologie` |  | technologie | 20 | 18 | 13 | 5 | 32 | 34 | decorative_blocks, ragnamod_seven, spirit |
| `alchemistry` (129) | `alchimie` |  | technologie | 129 | 127 | 9 | 118 | 8 | 23 | ragnamod_seven |
| `draconic_evolution` (64) | `draconic_evolution` | oui | technologie | 64 | 58 | 11 | 47 | 0 | 18 | kubejs, ragnamod_seven |
| `extended_crafting` (138) | aucun |  |  | 138 | 0 | 0 | 0 |  | 0 | avaritia, packagedavaritia, ragnamod_seven |
| `end_game` (71) | `moteur_stellaire` |  | histoire | 71 | 1 | 0 | 1 | 13 | 17 | avaritia, byg, gemsnjewels, miniutilities, ragnamod_seven |
| `creative_stuff` (30) | aucun |  |  | 30 | 26 | 0 | 26 |  | 0 | bloodmagic, rftoolspower, thermal, wormhole |

Mods absents qui coûtent le plus de tâches RVII : `ragnamod_seven` 259, `ftbic` 92, `bloodmagic` 88, `thermal` 73, `blue_skies` 71, `mythicbotany` 36, `avaritia` 25, `hexerei` 23, `tconstruct` 19, `solarflux` 15, `spirit` 12, `supercircuitmaker` 12, `thermal_extra` 12, `biomancy` 11. Au total 48 espaces de noms RVII n'ont pas de mod dans Ysora.

Chapitres RVII sans équivalent Ysora : `biomancy` (13) : Biomancy absent du pack. `hexerei` (20) : Hexerei absent du pack. `blue_skies` (31) : Blue Skies absent du pack (dimension remplacée par Twilight Forest et l'Undergarden). `blood_magic` (69) : Blood Magic absent du pack ; le sang est couvert par EvilCraft (chapitre sang). `spirits` (10) : Spirit absent du pack ; les âmes sont couvertes par Malum (chapitre ames_sorts). `thermal` (67) : Thermal absent du pack (Mekanism, Create et Immersive Engineering couvrent le rôle). `ftb_industrial_contraption` (81) : FTB Industrial Contraptions absent du pack (89 tâches sur ftbic). `extended_crafting` (138) : Avaritia et Extended Crafting absents ; 120 des 141 tâches sont des objets propres à RVII (ragnamod_seven). `creative_stuff` (30) : 30 quêtes d'objets créatifs qui dépendent des 31 trophées : remplacé par les trophées de la feuille de route.

Remarques par ligne :
- `welcome` vers `accueil` (12) : 10 quêtes de lecture (équipe, joueur factice, remerciements) : l'accueil Ysora garde sa mise en page, passe à 12 quêtes de lecture et de consignes
- `progression` vers `feuille_de_route` (30) : 31 portes (une par mod, case cochée à la main) et 31 trophées, grille de 11 par 6 : modèle de la feuille de route Ysora (une porte par chapitre de mod, un trophée par chapitre terminé)
- `get_back_to_earth` vers `naufrage` (33) : reprise de 36 % des 19 candidates (faisables et non couvertes dans Ysora). chapitre RVII réparti par espace de noms (voir route_ns). absents : ftbic, hexerei, immersivepetroleum, ragnamod_seven, tconstruct, telepastries
- `get_back_to_earth` vers `ames_sorts` (30) : reprise de 36 % des 10 candidates (faisables et non couvertes dans Ysora). chapitre RVII réparti par espace de noms (voir route_ns)
- `get_back_to_earth` vers `espace` (3) : reprise de 36 % des 9 candidates (faisables et non couvertes dans Ysora). chapitre RVII réparti par espace de noms (voir route_ns)
- `get_back_to_earth` vers `undergarden` (7) : reprise de 36 % des 4 candidates (faisables et non couvertes dans Ysora). chapitre RVII réparti par espace de noms (voir route_ns)
- `miscellaneous` vers `confort` (17) : reprise de 31 % des 25 candidates (faisables et non couvertes dans Ysora). chapitre RVII réparti par espace de noms (voir route_ns). absents : cable_facades, camera, chickenchunks, compactcrafting, constructionwand, enderchests
- `miscellaneous` vers `stockage` (12) : reprise de 31 % des 39 candidates (faisables et non couvertes dans Ysora). chapitre RVII réparti par espace de noms (voir route_ns). absents : dankstorage
- `miscellaneous` vers `gardiens` (21) : reprise de 31 % des 5 candidates (faisables et non couvertes dans Ysora). chapitre RVII réparti par espace de noms (voir route_ns). absents : ragnamod_seven
- `miscellaneous` vers `fermes` (11) : reprise de 31 % des 16 candidates (faisables et non couvertes dans Ysora). chapitre RVII réparti par espace de noms (voir route_ns)
- `ars_nouveau` vers `source` (42) : reprise de 38 % des 11 candidates (faisables et non couvertes dans Ysora). absents : ragnamod_seven
- `create` vers `mecanique` (47) : reprise de 38 % des 17 candidates (faisables et non couvertes dans Ysora). absents : createqol, ftbic
- `chickens` vers `poulets` (67) : 190 quêtes dont 188 sont une race de poulet : on garde un jalon par famille, pas une quête par race. reprise de 10 % des 188 candidates (faisables et non couvertes dans Ysora)
- `mystical_agriculture` vers `agriculture` (47) : reprise de 38 % des 38 candidates (faisables et non couvertes dans Ysora). absents : matc, ragnamod_seven
- `add_astra` vers `espace` (31) : reprise de 38 % des 17 candidates (faisables et non couvertes dans Ysora). absents : ragnamod_seven
- `nature_aura` vers `aura` (19) : reprise de 38 % des 6 candidates (faisables et non couvertes dans Ysora)
- `botania` vers `botania` (56) : reprise de 38 % des 48 candidates (faisables et non couvertes dans Ysora). absents : mythicbotany
- `evilcraft` vers `sang` (21) : reprise de 38 % des 16 candidates (faisables et non couvertes dans Ysora). absents : ragnamod_seven
- `occultism` vers `esprits` (47) : reprise de 38 % des 31 candidates (faisables et non couvertes dans Ysora)
- `forbidden_and_arcanus` vers `arcanus` (23) : reprise de 38 % des 17 candidates (faisables et non couvertes dans Ysora). absents : ragnamod_seven
- `immersive_engineering` vers `industrie` (60) : reprise de 38 % des 50 candidates (faisables et non couvertes dans Ysora). absents : immersivepetroleum, thermal
- `ae2` vers `stockage` (53) : reprise de 38 % des 33 candidates (faisables et non couvertes dans Ysora). absents : appbot, packagedauto
- `psi` vers `psi` (17) : reprise de 38 % des 3 candidates (faisables et non couvertes dans Ysora). absents : ragnamod_seven
- `powah` vers `powah` (24) : reprise de 38 % des 17 candidates (faisables et non couvertes dans Ysora)
- `pneumaticcraft` vers `industrie` (6) : PneumaticCraft partage le chapitre industrie avec Immersive Engineering : deux branches côte à côte. reprise de 38 % des 16 candidates (faisables et non couvertes dans Ysora)
- `rftools_and_co` vers `logistique` (10) : seuls rftoolsbase, rftoolsbuilder et xnet existent ; storage, utility et power sont absents. reprise de 38 % des 8 candidates (faisables et non couvertes dans Ysora). absents : rftoolspower, rftoolsstorage, rftoolsutility
- `industrial_foregoing` vers `industrial_foregoing` (30) : reprise de 38 % des 18 candidates (faisables et non couvertes dans Ysora)
- `mekanism` vers `mekanism` (32) : nouveau chapitre pour les machines et usines Mekanism non couvertes par minerais, energie et les guides. reprise de 38 % des 83 candidates (faisables et non couvertes dans Ysora). absents : gravitationalmodulatingunittweaks, ragnamod_seven
- `hostil_neural_networks` vers `haute_technologie` (34) : reprise de 38 % des 5 candidates (faisables et non couvertes dans Ysora). absents : decorative_blocks, ragnamod_seven, spirit
- `alchemistry` vers `alchimie` (23) : 129 quêtes dont 119 sont un élément chimique (ChemLib) : on garde les familles et les machines, pas un élément par quête. reprise de 13 % des 118 candidates (faisables et non couvertes dans Ysora). absents : ragnamod_seven
- `draconic_evolution` vers `draconic_evolution` (18) : nouveau chapitre ; l'essentiel de l'existant est dans synthese et haute_technologie. reprise de 38 % des 47 candidates (faisables et non couvertes dans Ysora). absents : kubejs, ragnamod_seven
- `end_game` vers `moteur_stellaire` (17) : structure de fin de jeu (grande sphère, 20 racines) : sert de modèle au Moteur Stellaire ; presque tous les objets sont propres à RVII. chapitre existant x1,30 ; seulement 1 quête(s) RVII faisable(s). absents : avaritia, byg, gemsnjewels, miniutilities, ragnamod_seven

## 9. Chapitres Ysora sans équivalent RVII

RVII n'a ni histoire, ni grandes oeuvres, ni contrats, ni oxygène. Ces chapitres gardent leur fil narratif et prennent le **placement, la densité et la présentation de RVII** : grille de 0,5, voisin à 1 case, quête centrale en hexagone de taille 2, petites quêtes de 0,5 en bout de branche, une récompense par quête. Chaque porte de la `feuille_de_route` renvoie à son chapitre.

| Chapitre | Groupe | Actuel | Visé | Coefficient | Rôle et refonte |
|---|---|---:|---:|---:|---|
| `equipement` | combat | 20 | 26 | x1,30 | chapitre de combat : une quête centrale et des branches par famille (équipement, boss) ; coefficient x1,30 |
| `ysora` | exploration | 17 | 22 | x1,30 | chapitre d'exploration : placement et densité RVII, une quête centrale et des branches courtes ; coefficient x1,30 |
| `portes` | exploration | 23 | 28 | x1,20 | chapitre d'exploration : placement et densité RVII, une quête centrale et des branches courtes ; coefficient x1,20 |
| `manteau` | exploration | 4 | 7 | x1,75 | chapitre d'exploration : placement et densité RVII, une quête centrale et des branches courtes ; coefficient x1,75 |
| `explorateur` | exploration | 6 | 9 | x1,50 | chapitre d'exploration : placement et densité RVII, une quête centrale et des branches courtes ; coefficient x1,50 |
| `guide_minerais` | guides | 23 | 25 | x1,10 | guide pas à pas : déjà dense, on resserre le placement et on ajoute très peu de quêtes ; coefficient x1,10 |
| `guide_machines` | guides | 9 | 11 | x1,20 | guide pas à pas : déjà dense, on resserre le placement et on ajoute très peu de quêtes ; coefficient x1,20 |
| `guide_nucleaire` | guides | 14 | 15 | x1,10 | guide pas à pas : déjà dense, on resserre le placement et on ajoute très peu de quêtes ; coefficient x1,10 |
| `contrats` | helion | 28 | 36 | x1,30 | économie d'Ysora : quêtes de rang et de contrat ; coefficient x1,30 |
| `oxygene` | histoire | 8 | 10 | x1,30 | chapitre d'ère : une quête centrale en hexagone de taille 2 (le jalon), des branches par thème, quêtes de liaison vers les chapitres de mod de l'ère ; coefficient x1,30 |
| `atmosphere` | histoire | 15 | 20 | x1,30 | chapitre d'ère : une quête centrale en hexagone de taille 2 (le jalon), des branches par thème, quêtes de liaison vers les chapitres de mod de l'ère ; coefficient x1,30 |
| `hydrosphere` | histoire | 21 | 27 | x1,30 | chapitre d'ère : une quête centrale en hexagone de taille 2 (le jalon), des branches par thème, quêtes de liaison vers les chapitres de mod de l'ère ; coefficient x1,30 |
| `biosphere` | histoire | 24 | 31 | x1,30 | chapitre d'ère : une quête centrale en hexagone de taille 2 (le jalon), des branches par thème, quêtes de liaison vers les chapitres de mod de l'ère ; coefficient x1,30 |
| `magnetosphere` | histoire | 27 | 35 | x1,30 | chapitre d'ère : une quête centrale en hexagone de taille 2 (le jalon), des branches par thème, quêtes de liaison vers les chapitres de mod de l'ère ; coefficient x1,30 |
| `eveil` | histoire | 18 | 23 | x1,30 | chapitre d'ère : une quête centrale en hexagone de taille 2 (le jalon), des branches par thème, quêtes de liaison vers les chapitres de mod de l'ère ; coefficient x1,30 |
| `synthese` | histoire | 14 | 18 | x1,30 | chapitre d'ère : une quête centrale en hexagone de taille 2 (le jalon), des branches par thème, quêtes de liaison vers les chapitres de mod de l'ère ; coefficient x1,30 |
| `oeuvre_cuve` | oeuvres | 9 | 11 | x1,25 | grande oeuvre : une quête clé de taille 1,5 à 2 par étape de construction, sous-quêtes de taille 0,5 pour les ingrédients ; coefficient x1,25 |
| `oeuvre_moulin` | oeuvres | 12 | 15 | x1,25 | grande oeuvre : une quête clé de taille 1,5 à 2 par étape de construction, sous-quêtes de taille 0,5 pour les ingrédients ; coefficient x1,25 |
| `oeuvre_mine` | oeuvres | 11 | 14 | x1,25 | grande oeuvre : une quête clé de taille 1,5 à 2 par étape de construction, sous-quêtes de taille 0,5 pour les ingrédients ; coefficient x1,25 |
| `oeuvre_arche` | oeuvres | 13 | 16 | x1,25 | grande oeuvre : une quête clé de taille 1,5 à 2 par étape de construction, sous-quêtes de taille 0,5 pour les ingrédients ; coefficient x1,25 |
| `oeuvre_centrale` | oeuvres | 11 | 14 | x1,25 | grande oeuvre : une quête clé de taille 1,5 à 2 par étape de construction, sous-quêtes de taille 0,5 pour les ingrédients ; coefficient x1,25 |
| `oeuvre_archive` | oeuvres | 11 | 14 | x1,25 | grande oeuvre : une quête clé de taille 1,5 à 2 par étape de construction, sous-quêtes de taille 0,5 pour les ingrédients ; coefficient x1,25 |
| `oeuvre_reacteur` | oeuvres | 11 | 14 | x1,25 | grande oeuvre : une quête clé de taille 1,5 à 2 par étape de construction, sous-quêtes de taille 0,5 pour les ingrédients ; coefficient x1,25 |
| `ars_ext` | resonance | 5 | 8 | x1,60 | extension de mod magique : branche courte reliée au chapitre principal du mod ; coefficient x1,60 |
| `minerais` | technologie | 22 | 25 | x1,15 | chapitre technique propre à Ysora ou extension de mod : une branche par famille de machines ; coefficient x1,15 |
| `energie` | technologie | 30 | 34 | x1,15 | chapitre technique propre à Ysora ou extension de mod : une branche par famille de machines ; coefficient x1,15 |
| `create_extra` | technologie | 8 | 12 | x1,50 | chapitre technique propre à Ysora ou extension de mod : une branche par famille de machines ; coefficient x1,50 |
| `enderio` | technologie | 9 | 14 | x1,50 | chapitre technique propre à Ysora ou extension de mod : une branche par famille de machines ; coefficient x1,50 |
| `integrated` | technologie | 7 | 10 | x1,50 | chapitre technique propre à Ysora ou extension de mod : une branche par famille de machines ; coefficient x1,50 |
| `reacteurs` | technologie | 8 | 12 | x1,50 | chapitre technique propre à Ysora ou extension de mod : une branche par famille de machines ; coefficient x1,50 |
| `ordinateurs` | technologie | 11 | 15 | x1,40 | chapitre technique propre à Ysora ou extension de mod : une branche par famille de machines ; coefficient x1,40 |
| `stockage_plus` | technologie | 6 | 9 | x1,50 | chapitre technique propre à Ysora ou extension de mod : une branche par famille de machines ; coefficient x1,50 |
| `cuisine` | vie | 8 | 12 | x1,50 | chapitre de vie : une quête centrale et des branches par famille ; coefficient x1,50 |
| `botany` | vie | 5 | 8 | x1,60 | chapitre de vie : une quête centrale et des branches par famille ; coefficient x1,60 |

Chapitres d'histoire alimentés par RVII (section 8) : `naufrage` (depuis `get_back_to_earth`, départ de skyblock), `moteur_stellaire` (modèle `end_game`), `accueil` (depuis `welcome`).

Refaire un chapitre d'histoire dans le style RVII, en pratique :

1. Une quête centrale `ysora_console_hex` de taille 2 au début du chapitre (racine, ou à moins de 25 % de la profondeur) : c'est le jalon.
2. Des branches d'une quête de large : dx et dy en multiples de 0,5, voisin à 1 à 1,5 case (et non 3).
3. Pas plus de 8 % de quêtes de lecture, jamais en début de branche sauf le jalon ; les autres branches commencent par un objet.
4. Quêtes bonus de taille 0,5 en bout de branche, jamais parentes.
5. Les extensions facultatives (`ext_*`) restent des quêtes de liaison dans l'ère, vers les chapitres de mod.

## 10. Répartition chiffrée par chapitre Ysora

Formule : pour un chapitre de mod, visé = actuel + taux x candidates, avec taux = taux de base x échelle. Taux de base : 0,75 ; 0,6 pour `miscellaneous` ; 0,25 pour `alchemistry` (éléments) ; 0,2 pour `chickens` (une quête par race). L'échelle commune est **0,511**, calée pour que le total soit 1500 (le taux de 0,75 devient 0,38). Chapitres d'histoire et propres à Ysora : actuel x coefficient (section 9). `accueil` est fixé à 12 et `feuille_de_route` à 30 (31 portes RVII ramenées à 30). Les cibles sont arrondies au plus fort reste pour que la somme soit exacte.

Ordre de grandeur : RVII fait 2159 quêtes en partie parce qu'il couvre 48 espaces de noms sans mod dans Ysora (661 quêtes visent un mod absent ou un objet propre au pack) et qu'il compte une quête par objet. Sur les mods d'Ysora il reste 1498 quêtes faisables, dont 482 déjà couvertes. La cible reprend 38 % des candidates, en fusionnant les paliers d'une même machine en une quête à plusieurs tâches.

| Chapitre | Groupe | Actuel | Visé | Écart | Nouveau | Sources RVII |
|---|---|---:|---:|---:|---|---|
| `poulets` | vie | 48 | 67 | +19 |  | chickens |
| `industrie` | technologie | 41 | 66 | +25 |  | immersive_engineering, pneumaticcraft |
| `stockage` | technologie | 40 | 65 | +25 |  | miscellaneous, ae2 |
| `botania` | resonance | 38 | 56 | +18 |  | botania |
| `agriculture` | vie | 32 | 47 | +15 |  | mystical_agriculture |
| `esprits` | resonance | 35 | 47 | +12 |  | occultism |
| `mecanique` | technologie | 40 | 47 | +7 |  | create |
| `source` | resonance | 38 | 42 | +4 |  | ars_nouveau |
| `contrats` | helion | 28 | 36 | +8 |  |  |
| `magnetosphere` | histoire | 27 | 35 | +8 |  |  |
| `energie` | technologie | 30 | 34 | +4 |  |  |
| `espace` | exploration | 24 | 34 | +10 |  | get_back_to_earth, add_astra |
| `haute_technologie` | technologie | 32 | 34 | +2 |  | hostil_neural_networks |
| `naufrage` | histoire | 26 | 33 | +7 |  | get_back_to_earth |
| `mekanism` | technologie | 0 | 32 | +32 | oui | mekanism |
| `biosphere` | histoire | 24 | 31 | +7 |  |  |
| `ames_sorts` | resonance | 26 | 30 | +4 |  | get_back_to_earth |
| `feuille_de_route` | depart | 0 | 30 | +30 | oui | progression |
| `industrial_foregoing` | technologie | 23 | 30 | +7 |  | industrial_foregoing |
| `portes` | exploration | 23 | 28 | +5 |  |  |
| `hydrosphere` | histoire | 21 | 27 | +6 |  |  |
| `equipement` | combat | 20 | 26 | +6 |  |  |
| `guide_minerais` | guides | 23 | 25 | +2 |  |  |
| `minerais` | technologie | 22 | 25 | +3 |  |  |
| `powah` | technologie | 17 | 24 | +7 |  | powah |
| `alchimie` | technologie | 8 | 23 | +15 |  | alchemistry |
| `arcanus` | resonance | 16 | 23 | +7 |  | forbidden_and_arcanus |
| `eveil` | histoire | 18 | 23 | +5 |  |  |
| `ysora` | exploration | 17 | 22 | +5 |  |  |
| `gardiens` | combat | 19 | 21 | +2 |  | miscellaneous |
| `sang` | resonance | 15 | 21 | +6 |  | evilcraft |
| `atmosphere` | histoire | 15 | 20 | +5 |  |  |
| `aura` | resonance | 17 | 19 | +2 |  | nature_aura |
| `draconic_evolution` | technologie | 0 | 18 | +18 | oui | draconic_evolution |
| `synthese` | histoire | 14 | 18 | +4 |  |  |
| `confort` | vie | 9 | 17 | +8 |  | miscellaneous |
| `moteur_stellaire` | histoire | 13 | 17 | +4 |  | end_game |
| `psi` | resonance | 16 | 17 | +1 |  | psi |
| `oeuvre_arche` | oeuvres | 13 | 16 | +3 |  |  |
| `guide_nucleaire` | guides | 14 | 15 | +1 |  |  |
| `oeuvre_moulin` | oeuvres | 12 | 15 | +3 |  |  |
| `ordinateurs` | technologie | 11 | 15 | +4 |  |  |
| `enderio` | technologie | 9 | 14 | +5 |  |  |
| `oeuvre_archive` | oeuvres | 11 | 14 | +3 |  |  |
| `oeuvre_centrale` | oeuvres | 11 | 14 | +3 |  |  |
| `oeuvre_mine` | oeuvres | 11 | 14 | +3 |  |  |
| `oeuvre_reacteur` | oeuvres | 11 | 14 | +3 |  |  |
| `accueil` | depart | 9 | 12 | +3 |  | welcome |
| `create_extra` | technologie | 8 | 12 | +4 |  |  |
| `cuisine` | vie | 8 | 12 | +4 |  |  |
| `reacteurs` | technologie | 8 | 12 | +4 |  |  |
| `fermes` | technologie | 6 | 11 | +5 |  | miscellaneous |
| `guide_machines` | guides | 9 | 11 | +2 |  |  |
| `oeuvre_cuve` | oeuvres | 9 | 11 | +2 |  |  |
| `integrated` | technologie | 7 | 10 | +3 |  |  |
| `logistique` | technologie | 7 | 10 | +3 |  | rftools_and_co |
| `oxygene` | histoire | 8 | 10 | +2 |  |  |
| `explorateur` | exploration | 6 | 9 | +3 |  |  |
| `stockage_plus` | technologie | 6 | 9 | +3 |  |  |
| `ars_ext` | resonance | 5 | 8 | +3 |  |  |
| `botany` | vie | 5 | 8 | +3 |  |  |
| `manteau` | exploration | 4 | 7 | +3 |  |  |
| `undergarden` | exploration | 6 | 7 | +1 |  | get_back_to_earth |
| **Total** (63 chapitres) | | **1069** | **1500** | **+431** | | |

Lisibilité : les quatre plus gros chapitres visés sont `poulets` (67), `industrie` (66), `stockage` (65), `botania` (56), tous sous 72 quêtes, là où RVII monte à 190 (`chickens`), 160 (`miscellaneous`) et 138 (`extended_crafting`). Chacun doit se lire en grappes de 10 à 20 quêtes séparées par un vide d'une case, avec sa quête centrale et ses quêtes de taille 1,5 comme repères. `industrie` mélange Immersive Engineering et PneumaticCraft (deux branches côte à côte depuis une quête centrale commune) ; `stockage` mélange AE2 et les petits stockages (même principe). Éclater ces chapitres ferait perdre les ids des quêtes déplacées (id = hash du chapitre et de la quête) : à éviter sauf décision contraire.

## 11. Consignes pour Q0 (outil) et Q1 à Q5 (chapitres)

**Placement (à reproduire dans le générateur) :**

- Grille de 0,5 ; dx et dy entre une quête et sa dépendance : 0, 0,5, 1 ou 1,5 le plus souvent ; voisin le plus proche à 1 à 1,2 case ; densité visée **0,45** (fourchette 0,3 à 0,6). Le générateur pose aujourd'hui 3 à 3,5 cases par colonne : à diviser par environ 3.
- Orientation : lecture vers la droite par défaut (21 chapitres de RVII sur 34), vers le bas pour les chapitres hauts ; forme plus large que haute (rapport médian 1,7).
- Tailles : 1 pour la masse ; 1,5 à 2 pour la quête centrale et les jalons (6 enfants en moyenne) ; 0,5 pour les quêtes bonus, toujours en bout de branche.
- Arêtes verticales autorisées (0 % aujourd'hui). Les contrôles actuels (0 croisement, 0 traversée, 0 chevauchement) restent obligatoires : RVII masque 436 lignes de quêtes (20 %) avec `hide_dependency_lines`, Ysora a `hidden_lines` pour cela.
- Dépendances : une porte ou une dépendance de départ par chapitre, pas une dépendance vers la porte sur chaque quête (RVII le fait sur 88 % des quêtes, c'est du bruit). Les dépendances orphelines de RVII sont à ignorer.

**Contenu :**

- Une quête = un objet ou un ensemble d'objets liés, une tâche dans 84 % des cas ; pas de quantité de 64 ou plus sans raison de jeu ; fusionner les paliers d'une machine (boîtier, tier 1, 2, 3) en une quête à plusieurs tâches.
- Récompense : une par quête, de préférence le matériau utile à l'étape suivante (lingots, composants par 8 ou 16) plutôt que l'objet rendu ; le coffre d'ère et les crédits Hélion restent pour les jalons. Ysora est à 1,8 récompenses par quête, RVII à 1,0 : viser environ 1,2.
- Quêtes de lecture : 2,6 % chez RVII hors portes et accueil, 15,6 % chez Ysora : viser 8 % (entre les deux) ; garder une quête de lecture par chapitre d'ère.
- Types de tâches propres à Ysora (advancement, structure, biome, stat) : à conserver, RVII n'en a pas mais ils servent l'exploration.
- Textes : les repères RVII ne sont jamais recopiés ; Q1 à Q5 réécrivent FR et EN.

**Ordre de reprise conseillé :** `feuille_de_route` et `accueil` d'abord (liens vers tous les chapitres), puis les chapitres d'ère, puis les chapitres de mod dans l'ordre de la table de la section 10, les trois chapitres nouveaux en dernier.

## 12. Pièges relevés pour Q0

- Ids RVII hexadécimaux, certains anciens (`0000000000000388`) : les 186 dépendances qui n'existent pas dans le livre sont à écarter.
- Textes RVII inline, en anglais, avec des lignes vides `""` ; pas de fichier de langue.
- Tâches `item` dont l'objet est un compound (`id`, `Count`, `tag`) : NBT 1.20 à convertir en composants 1.21 ou à ignorer ; `itemfilters:tag` (26 tâches) à traduire en tâche `filter` d'Ysora.
- Objets propres au pack RVII : espace `ragnamod_seven` (259 tâches, machines Custom Machinery et objets `kubejs` comprises), jamais faisables tels quels.
- `chickens:chicken_item` : 190 quêtes dont presque toutes sont une race ; le mod existe dans Ysora mais les races dépendent des données : à vérifier avec A2 avant d'engager le taux de base de 0,2.
- Récompenses `random` et `choice` : `table_id` en décimal signé, les tables ont un id hexadécimal. Seulement 4 usages.
- `data.snbt` RVII : `progression_mode` linear : ne pas le reprendre (Ysora est flexible).

## 13. Reproduire

```
cd G:\dev-tmp\galactic\mission-quetes\A1
python build_all.py          # écrit correspondance.json, A1-correspondance.json et ce fichier
python verifier.py           # contrôles du lot (totaux, 35 chapitres, ids Ysora)
```

Scripts : `snbt.py` (parseur), `analyse_core.py` (métriques par chapitre), `agregats.py` (style), `ysns.py` (espaces de noms Ysora), `faisabilite.py`, `plan.py` (choix humains : table de correspondance, taux, coefficients), `alloc.py`, `build_data.py` (cibles), `build_all.py`. Données : `metrics.json`, `agregats.json`.
