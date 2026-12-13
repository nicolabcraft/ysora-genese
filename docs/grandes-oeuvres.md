# Les sept grandes œuvres

Une grande œuvre par ère (0 à 6) : un projet long qui combine plusieurs mods, dont le résultat est un objet `gscore:` propre au pack. Chaque œuvre est un **ingrédient du palier suivant du Cœur de Genèse** (le cinquième anneau du Moteur Stellaire pour la dernière). Elle s'ajoute aux exigences de base, elle ne les remplace pas. Les coûts n'utilisent que des objets de l'ère de l'œuvre ou d'une ère antérieure (vérifié par GS-CHECK, voir plus bas).

Le livre de quêtes a un groupe « Grandes œuvres » : un chapitre guidé par œuvre, avec son schéma, ses étapes, ses récompenses et une entrée facultative du journal de VESTA (texte d'ambiance, forme losange).

## Tableau

| Ère | Œuvre (objet) | Mods | Coût | Chapitre | Exigée par |
|---|---|---|---|---|---|
| 0 | La Cuve glacée (`glacial_vat`) | Ex Deorum, gscore | 8 creusets givrés (chacun : 8 glaces de régolithe + 1 creuset de chêne) autour d'un tonneau de pierre, à l'établi | `oeuvre_cuve` | palier 1 (Atmosphère) |
| 1 | Le Moulin de l'atmosphère (`atmosphere_mill`) | Create, Create Encased | 12 rotors (assemblage séquencé Create : palier de moulin, voile blanche, plaque de laiton, presse) + 12 carters de laiton + 12 carters d'andésite, réseau 6 x 6 d'assembleurs mécaniques | `oeuvre_moulin` | palier 2 (Hydrosphère) |
| 2 | La grande mine d'ysorite (`ysorite_drillhead`) | Immersive Engineering | 12 lingots d'ysorite (four à arc : 2 lingots d'acier + poudre de nickel + poudre de coke), 2 circuits à lampes, 2 pompes, 4 composants d'acier, 2 ingénierie lourde, 2 ingénierie légère, au plan de l'ingénieur | `oeuvre_mine` | palier 3 (Biosphère) |
| 3 | L'Arche verte (`green_ark`) | Ars Nouveau, Nature's Aura, Botany Pots, gscore | 8 clés de voûte d'aura (chacune : 1 pylône de terraformation + 2 fers infusés + 2 feuilles d'or + 2 gemmes de source + 2 pots de terre cuite, 2000 de source) autour d'une graine de biosphère, 8000 de source | `oeuvre_arche` | palier 4 (Magnétosphère) |
| 4 | La centrale de la Magnétosphère (`magnetosphere_plant`) | Mekanism, Mekanism Generators, Powah | 4 stabilisateurs de champ (bobine magnétique + 40 d'infusion de diamant) + 1 assemblage de combustible + 1 rotor de turbine, à l'orbe d'énergie (20 millions de FE) | `oeuvre_centrale` | palier 5 (Éveil) |
| 5 | L'archive ouverte (`open_archive`) | AE2, Advanced AE, CC: Tweaked, Advanced Peripherals | 4 plaques d'archive (inscripteur, mode presse : processeur logique imprimé + fragment décodé + silicium imprimé) + 2 ordinateurs avancés + 2 boîtiers de périphériques + 1 alliage quantique, à l'établi | `oeuvre_archive` | palier 6 (Synthèse) |
| 6 | Le Réacteur-Cœur (`heart_reactor`) | Draconic Evolution, Mekanism, Alchemistry | fusion draconique (niveau draconique, 1 milliard de FE) : noyau de réacteur, 2 noyaux de Synthèse, 2 cellules et 1 fournisseur d'induction ultimes, contrôleur de chambre de fusion, alliage de Résonance ; catalyseur : noyau éveillé | `oeuvre_reacteur` | anneau 5 du Moteur Stellaire |

Objets intermédiaires (« segments ») : `frozen_crucible`, `incomplete_wind_rotor` (étape Create), `wind_rotor`, `ysorite_ingot`, `aura_keystone`, `field_stabilizer`, `archive_plate`.

## Fichiers

| Quoi | Où |
|---|---|
| Objets (14) | `startup_scripts/registry/items.js`, textures `assets/gscore/textures/item/` (générées par `tools/textures/oeuvres_style.py`, appelé par `gen_galactic.py`) |
| Recettes | `server_scripts/recipes/grandes_oeuvres.js` (ids `gscore:oeuvres/<nom>`) |
| Contrôle de progression | 13 entrées ajoutées à `GS_MACHINES` dans `server_scripts/checks/progression_check.js` (dont le Réacteur-Cœur, qui exige un noyau de Synthèse) |
| Paliers du Cœur | `data/gscore/gscore/genesis_stage/1.json` à `6.json` (un exemplaire de l'œuvre de l'ère précédente), `stellar_ring/5.json` (Réacteur-Cœur) |
| Textes | `lang/fr_fr.json` et `en_us.json` (noms, infobulles `tooltip.gscore.<nom>`), `jei.gscore.info.incomplete_wind_rotor`, `client_scripts/tooltips.js`, `startup_scripts/obtention.js` |
| Livre | `quests-src/chapters/oeuvre_*.yaml` (7 chapitres, 78 quêtes), groupe `oeuvres` dans `book.yaml`, images `textures/quests/oeuvre_<clé>_<fr|en>.png` (`tools/quests_images.py`) |
| Tests | `tools/test_oeuvres.py` (statique), `tools/test_quests.py` |

Les chapitres des ères pointent vers l'œuvre qu'ils exigent : leur quête de palier (`livraison` pour l'Hydrosphère, `anneau5` pour le Moteur Stellaire) dépend de la quête `oeuvre` du chapitre de l'œuvre, et le texte du Cœur la cite.

## Récompenses

Chaque quête `oeuvre` donne une caisse du butin de l'ère (`caisse_ere<n>`), des Crédits Hélion, des niveaux d'expérience et un petit lot d'objets de l'ère (matériau de l'étape suivante). Les autres quêtes donnent des crédits, de l'expérience ou quelques objets courants, jamais d'objet d'une ère future.

## Trophées et veines (lot K2)

Les trophées sont des trophées du mod **Trofers** (NeoForge 1.21.1, ajouté pour le lot K2), définis en données dans `data/gscore/trofers/trophies/<nom>.json` ; aucun bloc KubeJS. Un trophée est un pilier ou une plaque Trofers qui porte le composant `trofers:trophy` (par exemple `trofers:medium_pillar[trofers:trophy="gscore:cuve"]`). Chaque grande œuvre a le sien (`gscore:cuve`, `moulin`, `mine`, `arche`, `centrale`, `archive`, `reacteur` ; pilier moyen, l'objet de l'œuvre posé dessus) : récompense de la quête `oeuvre` de son chapitre, il ne sert à aucune recette, donc il n'ouvre rien. Les sept paliers du Cœur ont le leur (`gscore:naufrage` à `gscore:synthese`, petite plaque), de même, ainsi que le Gardien du Cratère (butin garanti, `data/gscore/trofers/entity_drops/crater_guardian.json`) et six boss de Cataclysm (grand pilier fabriqué avec l'âme du boss, `recipes/k2_trophees_familles.js`). Pour une quête, l'objet à donner s'écrit `trofers:medium_pillar[trofers:trophy="gscore:<nom>"]` (grand pilier pour les boss, petite plaque pour les paliers). Les butins et effets au clic droit des trophées d'origine de Trofers sont coupés (`config/trofers/general.json5`) : un trophée ne donne aucune matière.

La grande mine d'ysorite (ère 2) dispose de la veine `ysoritic_seam` d'Immersive Engineering (nickel, fer, cuivre ; `data/immersiveengineering/recipe/mineral/gscore/`) : de quoi alimenter le four à arc sans sortir de l'ère. Les veines d'origine qui donnaient diamant, émeraude et débris antiques (`alluvial_sift`, `beryl`, `super_mineral_vein`, `ancient_debris`) sont réécrites sans ces matières, pour qu'aucune ère ne soit contournée.

## Limites connues

- GS-CHECK lit les recettes par leur sérialisation JSON : une recette qui ne se sérialise pas (assemblage séquencé, assembleur mécanique, fusion draconique) peut sortir en `FAIL aucune recette` sans être fausse. Le résultat du démarrage est dans le rapport de lot.
- Rien n'a été vu en jeu : rendu des textures, grille du réseau 6 x 6, disposition de la salle de fusion, quantité d'aura de Nature's Aura nécessaire pour l'autel.
- L'ysorite est ici un **alliage** forgé au four à arc, pas le minerai évoqué dans `docs/03-architecture.md` : à trancher avec Nicolas.
