# Ysora : génération du monde (ère 0)

Un monde neuf du pack est généré par ce datapack, chargé par KubeJS (`pack/overrides/kubejs/data/`). Overworld seulement : le Nether et l'End restent vanilla. Un monde déjà créé garde son ancien terrain (le générateur est enregistré dans `level.dat`).

Cadre : ère 0 « Naufrage » (`docs/03-architecture.md`). Planète morte, pas d'eau, pas de vie. La terraformation viendra des pylônes du mod compagnon, qui réécriront les biomes autour de la base (biomes `gscore:terraformed_*`). Rien dans ce datapack ne gère la terraformation : les biomes d'Ysora sont des cibles à remplacer, ils n'ont pas de logique propre.

## Fichiers

Tout est sous `pack/overrides/kubejs/data/`.

| Fichier | Rôle |
|---|---|
| `minecraft/worldgen/world_preset/normal.json` | le préréglage « Par défaut » : overworld Ysora, nether et end inchangés |
| `minecraft/dimension/overworld.json` | même définition de l'overworld (générateur, source de biomes) |
| `gscore/worldgen/noise_settings/ysora.json` | réglages de bruit et règle de surface |
| `gscore/worldgen/noise/ysora_crater.json` | bruit des cratères |
| `gscore/worldgen/density_function/ysora/*.json` | relief : cratères, canyons, plateaux, profondeur du terrain |
| `gscore/worldgen/biome/*.json` | les 5 biomes |
| `gscore/worldgen/configured_feature/ore_diamond_*.json`, `placed_feature/ore_*.json` | minerais |
| `minecraft/tags/worldgen/biome/is_overworld.json` | ajoute les biomes à `#minecraft:is_overworld` |
| `minecraft/tags/worldgen/biome/has_structure/stronghold.json` | vidé (voir Structures) |
| `minecraft/tags/block/stone_ore_replaceables.json`, `base_stone_overworld.json`, `overworld_carver_replaceables.json` | blocs d'Ysora traités comme la pierre vanilla |

Les noms affichés des biomes sont dans `assets/gscore/lang/fr_fr.json` et `en_us.json` (`biome.gscore.<id>`).

## Biomes

Le choix du biome vient de quatre valeurs du bruit : le bruit de cratères (placé sur l'axe « température » du routeur de bruit, qui ne sert pas autrement), l'humidité vanilla (« végétation »), la continentalité et la bizarrerie (« weirdness ») vanilla. Priorité : cratères, puis canyons, puis plateaux, puis glace, puis plaines.

| Biome | Nom FR | Condition | Surface | Part mesurée | Altitude moyenne |
|---|---|---|---|---|---|
| `gscore:regolith_plains` | Plaines de régolithe | reste du monde | 2 à 4 blocs de `gscore:regolith` | 46,5 % | 58 |
| `gscore:crater_fields` | Champs de cratères | bruit de cratère ≥ 0,36 | bord en `gscore:cobbled_regolith_stone` (éjectas), fond en régolithe | 10,3 % | 54 |
| `gscore:basalt_highlands` | Hauts plateaux de basalte | continentalité ≥ 0,25 | 2 à 4 blocs de basalte, basalte lisse et pierre noire en plaques | 19,4 % | 105 (jusqu'à 168) |
| `gscore:regolith_ice_plains` | Plaines de glace de régolithe | humidité ≥ 0,20 | fine couche de glace tassée (39 %) ou de glace bleue (5 %) par plaques, régolithe ailleurs | 11,5 % | 55 |
| `gscore:dead_canyons` | Canyons morts | `|weirdness|` < 0,055 | régolithe mince, parois nues | 12,2 % | 24 |

Parts mesurées sur 144 points espacés de 600 blocs (3637 chunks complets, graine `ysora-1`, régions de -3600 à +3600). Elles varient avec la graine.

Règles communes à tous les biomes :
- `has_precipitation` false, `downfall` 0, aucune végétation (aucune entrée aux étapes végétales), pas de lacs, pas de sources, pas de gel de surface.
- Aucune créature passive, ambiante ou aquatique (`creature`, `ambient`, `water_*`, `axolotls`, `misc` vides, `creature_spawn_probability` 0). Monstres gardés : araignée, zombie, squelette, creeper, enderman.
- Ciel pâle légèrement ocre (variante par biome), brouillard poussiéreux, quelques particules de cendre (probabilité 0,0008). La couleur de l'eau est sans importance.
- La glace de régolithe est la seule glace naturelle : aucun biome gelé vanilla, pas d'igloo, pas de gel de surface.

## Relief

Base : le relief vanilla (continentalité, érosion, bizarrerie) auquel s'ajoutent trois décalages d'altitude, en unité de profondeur vanilla (1 unité = 128 blocs).

| Terme | Fichier | Effet | Valeur actuelle |
|---|---|---|---|
| Cratères | `density_function/ysora/crater_offset.json` | bord relevé de 8 blocs, cuvette de 23 blocs de profondeur, selon le bruit `gscore:ysora_crater` | rebord 0,40 (+0,06), fond 0,54 (-0,18) |
| Canyons | `density_function/ysora/canyon_offset.json` | ravins étroits autour de bizarrerie = 0 | fond ±0,03, parois jusqu'à ±0,10, profondeur -0,26 (33 blocs) |
| Plateaux | `density_function/ysora/plateau_offset.json` | escarpement quand la continentalité dépasse 0,22 à 0,27 | +0,20 (25 blocs) |

`ysora/offset.json` additionne le tout au `offset` vanilla, `ysora/depth.json` et `ysora/sloped_cheese.json` remplacent les fonctions vanilla du même nom. `final_density` est la copie vanilla dont les références ont été redirigées vers ces fonctions.

Mesuré : altitudes de surface de -42 à 168, sans eau (0 bloc d'eau sur l'échantillon) et sans lave au-dessus de y=-40. Grottes conservées : grottes à bruit vanilla (fromage, spaghetti, nouilles) et carveurs `cave`, `cave_extra_underground`, `canyon`.

## Noise settings (`gscore:ysora`)

| Clé | Valeur | Pourquoi |
|---|---|---|
| `default_block` | `gscore:regolith_stone` | la « pierre » du monde |
| `default_fluid` | `minecraft:air` | pas d'océan : les bassins de basse continentalité restent des cuvettes sèches |
| `aquifers_enabled` | false | pas d'eau ni de lave de nappe |
| `ore_veins_enabled` | false | les gros filons de cuivre et de fer vanilla contourneraient la rareté de surface |
| `sea_level` | -64 | voir ci-dessous |

`sea_level` à -64 : à 63, le crater d'une météorite d'AE2 se remplissait d'eau jusqu'à y=62 (5831 blocs d'eau mesurés dans un premier essai). À -64 aucun mod ne remplit d'eau. Conséquence : la lave de nappe sous y=-54 disparaît des cavernes à bruit. Il reste la lave des carveurs sous y=-56, acceptée.

Surface (règle de surface) : bedrock en bas, puis par biome (tableau ci-dessus), puis `minecraft:deepslate` qui remplace la pierre sous y=0 avec une transition jusqu'à y=8, comme en vanilla. Épaisseur de régolithe mesurée : 3 blocs dans 70 % des colonnes de plaines, 2 dans 13 %, 4 dans 11 % (2 % des colonnes n'en ont qu'un).

## Minerais

Principe de l'ère 0 : le tamis est la source principale. Les minerais vanilla ne sont posés qu'en profondeur, sauf quelques filons rares de fer et de cuivre en surface.

| Minerai | Fichier (`placed_feature/`) | Hauteur | Quantité | Mesuré (blocs par chunk) |
|---|---|---|---|---|
| Charbon | `ore_coal_deep` | -64 à -6 | 14 filons | 254, aucun au-dessus de y=0 (hors quelques blocs de mods) |
| Fer | `ore_iron_deep` | -64 à -2 (trapèze) | 10 filons | 59 en profondeur |
| Fer, surface | `ore_iron_surface` | 4 à 72 | 1 filon sur 4 chunks, petit (taille 4) | 0,3 |
| Cuivre | `ore_copper_deep` | -64 à -2 (trapèze) | 8 filons | 59 en profondeur |
| Cuivre, surface | `ore_copper_surface` | 4 à 72 | 1 filon sur 5 chunks | 1 |
| Or | `ore_gold_deep` | -64 à -8 | 4 filons | 25 |
| Redstone | `ore_redstone_deep` | -64 à -8 | 6 filons | 28 |
| Lapis | `ore_lapis_deep` | -60 à -4 (trapèze) | 2 filons | 9 |
| Diamant | `ore_diamond_deep`, `ore_diamond_large_deep` | -64 à -10 | 5 filons plus 1 grand filon sur 9 chunks | 14, uniquement en deepslate |
| Tuf | `ore_tuff_deep` | -64 à 0 | 2 blobs | non mesuré |

Le diamant utilise des configurations propres (`configured_feature/ore_diamond_deepslate.json`) qui ne ciblent que `#minecraft:deepslate_ore_replaceables` : aucun diamant en pierre ordinaire. Pas d'émeraude, pas de gravier, pas de terre, pas de granite, diorite ni andésite.

Les minerais des mods arrivent par leurs propres biome modifiers : environ 45 ciblent `#minecraft:is_overworld` (seul ou combiné par `or` ou `and`), d'autres passent par des étiquettes propres (`#mekanism:spawn_ores`, qui contient `is_overworld`, ou `#malum:has_*`). Leur répartition n'est pas réglée ici. L'échantillon montre des dizaines de minerais de mods (étain, uranium, zinc, osmium, etc.) en grande quantité à toutes les hauteurs : à rééquilibrer dans un chapitre dédié si l'ère 0 doit rester plus pauvre.

`gscore:regolith_stone` est dans `#minecraft:stone_ore_replaceables` et `#minecraft:base_stone_overworld` (étiquettes optionnelles : le datapack ne casse pas si le mod est absent). Les veines de pierre décoratives de Create (calcaire, crimsite, etc.) apparaissent donc aussi dans la pierre d'Ysora. `gscore:regolith` et la pierre pavée sont ajoutés à `#minecraft:overworld_carver_replaceables` : les grottes entaillent le régolithe sans laisser de toit flottant.

## Structures vanilla

Les structures vanilla restent exclues d'Ysora. Les ruines et donjons ajoutés sont réglés séparément dans `docs/monde/structures.md`.

| Structure | Choix | Justification |
|---|---|---|
| Villages, avant-postes, épaves, temples, igloos, ruines océaniques, monuments, manoirs, puits du désert, portails en ruine, ruines de sentier | aucune | aucun biome d'Ysora n'est listé dans leurs étiquettes |
| Mines abandonnées | aucune | boiserie et rails sont des traces de vie, et les coffres donnent du fer et des outils qui court-circuitent l'ère 0 |
| Cités antiques | aucune | exigent un biome `deep_dark` qu'Ysora n'a pas |
| Salles d'épreuve (trial chambers) | aucune pour l'instant | le butin (clés, coffres de vault, mace) casserait l'économie des ères 0 à 2. À réactiver plus tard en ajoutant les biomes à `has_structure/trial_chambers`, ou à remplacer par les ruines d'Architectes |
| Forteresses (strongholds) | supprimées | le tag vanilla ne contenait que `#minecraft:is_overworld` : ajouter nos biomes à `is_overworld` les aurait créées. L'End passe par les Portes des Architectes (ère 5), pas par un portail de forteresse. Le fichier remplace (`replace: true`) le tag par une liste vide |

Analyse des 66 structures déclarées dans les jars de mods : seules deux atteignent `#minecraft:is_overworld` (par une étiquette) et apparaissent donc :
- AE2 : météorites (`ae2:has_meteorites`). Elles collent à l'ère 0 (pluies de météorites), mais leur butin est à contrôler.
- Malum : puits des pleurs (`malum:has_weeping_well`).

Correctif du 2026-12-04 : Moog's Voyager Structures (58 structures, dont fermes, maisons et campements avec villageois) visait `#c:is_overworld`, qui contient les biomes d'Ysora, et Mowzie's Mobs avait trois structures de peuplades sur une étiquette partagée. Elles sont retirées d'Ysora par des fichiers de structure `biomes: #gscore:no_structure` (voir `docs/monde/structures.md`). La seule vie de surface est la colonie sous dôme de gscore et les trois villages de gscore (troglodyte, grand dôme, galeries), tous sous air (`docs/monde/civilisations.md`).

Les autres structures de mods (Twilight Forest, Cataclysm, Iron's Spells, Ars Elemental, etc.) utilisent des étiquettes de biomes propres qui ne contiennent pas `is_overworld` : elles n'apparaissent pas. PneumaticCraft pose aussi ses lacs de pétrole (surface et profondeur) par `is_overworld`, ce qui est voulu.

Les ruines retenues pour Ysora utilisent des étiquettes de biome dédiées, jamais une étiquette générique de l'overworld. Les structures habitées, les mines avec bois et les avant-postes restent exclues. Les chambres Wrought et trois arènes de Bosses'Rise sont les exceptions de combat des ères 3 et 4. La liste, les ères, la densité et le butin sont documentés dans `docs/monde/structures.md`.

## Réglages modifiables

Un seul script (hors dépôt, `G:\dev-tmp\galactic\worldgen\gen_ysora.py`) a généré ces fichiers à partir de constantes. Pour ajuster à la main, les valeurs sont répétées à plusieurs endroits, il faut les changer ensemble :

| Réglage | Valeur | À modifier dans |
|---|---|---|
| Bord de cratère (début du biome) | 0,36 | `normal.json` et `dimension/overworld.json` (`temperature` de `crater_fields`, et borne haute de la plage `temperature` des autres biomes), `crater_offset.json` (premier point moins 0,04), `noise_settings/ysora.json` (règle de surface des cratères) |
| Fond de cratère | 0,50 | `crater_offset.json`, règle de surface |
| Profondeur des cratères | -0,18 | `crater_offset.json` |
| Fréquence des cratères | `firstOctave` -7 | `noise/ysora_crater.json` (-6 : cratères deux fois plus petits et plus nombreux) |
| Largeur des canyons | 0,03 / 0,10 / 0,055 | `canyon_offset.json` (fond et parois), `normal.json` et `dimension/overworld.json` (biome `dead_canyons`) |
| Profondeur des canyons | -0,26 | `canyon_offset.json` |
| Hauteur et début des plateaux | +0,20 dès 0,22 | `plateau_offset.json`, biome `basalt_highlands` (continentalité ≥ 0,25) dans `normal.json` et `dimension/overworld.json` |
| Part de glace | humidité ≥ 0,20 | `normal.json` et `dimension/overworld.json` (biomes `regolith_ice_plains` et `regolith_plains`) ; plus le seuil est haut, plus la glace est rare |
| Couverture de glace | seuils de bruit 0,05 (tassée) et 0,50 (bleue) | règle de surface dans `noise_settings/ysora.json` |
| Épaisseur de régolithe | 2 à 4 | `stone_depth` (offset 1, plage secondaire 3) dans la règle de surface |
| Minerais | voir tableau | `placed_feature/ore_*.json` (`count`, `rarity_filter`, `height_range`) |
| Niveau de la mer | -64 | `noise_settings/ysora.json` |

`normal.json` et `dimension/overworld.json` doivent rester identiques pour l'overworld.

## Vérification

Serveur de test (NeoForge 21.1.268, mods verrouillés du pack plus `gscore-0.2.0.jar`), graine fixe `ysora-1`, monde neuf, via `tools/packtool.py boot --fresh`.

- Démarrage sans erreur de worldgen ni de KubeJS (`kubejs_errors` : 0 et 0). Les 8 lignes ERROR du journal viennent d'autres mods (recettes de Malum, tables de butin d'ExtendedAE, Curios, chargement d'une classe client).
- `locate biome` trouve les 5 biomes : plaines au spawn, glace à 131 blocs, canyons à 71 blocs, cratères à 101 blocs, plateaux à 800 blocs.
- `locate structure` : stronghold, trial_chambers, mineshaft, ancient_city introuvables.
- Surface au spawn (48, 41) :
  - `execute in minecraft:overworld if block 48 67 41 gscore:regolith` : réussi ; idem à y=64 (4 blocs de régolithe).
  - `... 48 63 41 gscore:regolith_stone` : réussi.
  - `... 48 68 41 minecraft:air` : réussi.
  - `... 48 -40 41 minecraft:deepslate` : réussi.
  - `... 48 66 41 minecraft:water` : échoué (pas d'eau).
  - `... 48 60 41 gscore:regolith` : échoué (sous la couche, c'est de la pierre).
- Échantillon de 3637 chunks complets : 0 bloc d'eau, 0 bloc de lave au-dessus de y=-40, charbon et diamant conformes au tableau.
- `level.dat` d'un monde neuf contient `gscore:ysora` comme générateur de l'overworld.

Non vérifié :
- La création d'un monde en solo par l'écran de création du client (seul le serveur dédié a été testé).
- Les ajouts de créatures par biome modifier d'autres mods.
- Le rendu visuel (couleurs du ciel et du brouillard).

## Régénérer

`python tools/worldgen/gen_ysora.py` réécrit le datapack. Il lit les fichiers de génération vanilla extraits du jar serveur 1.21.1 (dossier `data/minecraft/worldgen`), chemin donné par la variable `GS_VANILLA_WORLDGEN`.
