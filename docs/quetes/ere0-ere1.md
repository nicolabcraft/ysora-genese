# Quêtes des ères 0 et 1 : plan

Plan détaillé des chapitres « Ère 0 : Naufrage » et « Ère 1 : Atmosphère ». Le YAML est dans `quests-src/chapters/`. Chaque quête apprend un geste ou fait avancer l'histoire.

## Ce que le joueur doit comprendre à la fin de l'ère 0

- Ysora est morte : pas d'eau versable, pas de pluie, pas d'animaux, tempêtes solaires.
- Tout part du régolithe : tamis, creuset, marteau.
- L'eau vient de la glace de régolithe fondue dans un creuset en bois (sans chaleur).
- La nourriture vient de la spiruline cultivée en tonneau d'eau.
- Le Cœur de Genèse existe et attend le palier Atmosphère.

## Amorçage (récompense de la première quête)

La capsule de survie du joueur contient de quoi lancer la boucle sans tricher :
8 ferrailles de la Méridienne, 4 silex, 4 ficelles, 16 planches de chêne, 4 bûches de chêne, 8 bâtons, 3 rations de survie.
Sans cette caisse, le premier tamis (qui exige une plaque de coque) serait impossible.

## Ère 0 : Naufrage (`naufrage`, groupe Histoire)

| # | id | Titre FR | Tâche | Récompense | Dépend de |
|---|---|---|---|---|---|
| 1 | reveil | Réveil | coche | caisse d'amorçage (ci-dessus) | |
| 2 | regolithe | Poussière grise | 16 gscore:regolith | | reveil |
| 3 | pioche | Creuser | 1 pioche en bois | | reveil |
| 4 | pierre | La roche d'Ysora | 8 gscore:cobbled_regolith_stone | 4 ficelles | pioche |
| 5 | marteau | Réduire en poudre | 1 exdeorum:wooden_hammer | | pierre |
| 6 | plaque | Plaque de coque | 1 galactic:hull_plate | | reveil |
| 7 | tamis | Le tamis | 1 exdeorum:oak_sieve | | plaque |
| 8 | maille | Maille de ficelle | 1 exdeorum:string_mesh | | tamis |
| 9 | ferraille | Ce qu'il reste de la Méridienne | 16 galactic:meridian_scrap | | maille |
| 10 | glace | De la glace dans la poussière | 4 galactic:regolith_ice | | maille |
| 11 | creuset | Fondre la glace | 1 exdeorum:oak_crucible | | glace |
| 12 | eau | Premier litre | 1 seau d'eau (minecraft:water_bucket) | | creuset |
| 13 | tonneau | Le tonneau | 1 exdeorum:oak_barrel | | eau |
| 14 | spiruline | Une vie minuscule | 8 galactic:spirulina | 2 spores | tonneau, maille (spores) |
| 15 | barre | Ration maison | 4 galactic:nutrient_bar | | spiruline |
| 16 | compost | Du compost à la terre | 4 minecraft:dirt | | spiruline |
| 17 | arbre | Une serre de fortune | 16 bûches (#minecraft:logs) | | compost |
| 18 | fer | Le métal de l'épave | 4 lingots de fer | | ferraille |
| 19 | four | Le four | 1 minecraft:furnace | | pierre |
| 20 | verre | Verre de régolithe | 16 galactic:regolith_glass | | four |
| 21 | silex | Maille de silex | 1 exdeorum:flint_mesh | | fer |
| 22 | minerais | Les morceaux de minerai | 4 exdeorum:copper_ore_chunk, 4 exdeorum:iron_ore_chunk | | silex |
| 23 | filtre | Filtre à charbon | 2 galactic:carbon_filter | | arbre, ferraille |
| 24 | blindage | Blindage | 8 galactic:hull_plating | | plaque |
| 25 | signal | Le signal du cratère | coche (quand 24 et 20 sont faites) | 1 gscore:genesis_core | verre, blindage |
| 26 | coeur | Le Cœur de Genèse | poser et regarder le Cœur (observation du bloc gscore:genesis_core) | | signal |

Quête 26 ouvre le chapitre Ère 1. Textes de VESTA : le Cœur n'est pas humain, ses inscriptions sont antérieures à la colonie.

## Ère 1 : Atmosphère (`atmosphere`, groupe Histoire)

| # | id | Titre FR | Tâche | Dépend de |
|---|---|---|---|---|
| 1 | exigences | Ce que veut le Cœur | coche (lire l'explication du palier 1) | naufrage:coeur |
| 2 | andesite | Alliage d'andésite | 16 create:andesite_alloy | exigences |
| 3 | moulin | Le vent d'Ysora | 1 create:windmill_bearing et 8 create:white_sail | andesite |
| 4 | engrenages | Transmission | 16 create:cogwheel, 4 create:large_cogwheel | moulin |
| 5 | broyeur | Broyer le minerai | 2 create:crushing_wheel | engrenages, naufrage:minerais |
| 6 | zinc | Le zinc | 8 lingots de zinc (c:ingots/zinc) | broyeur |
| 7 | melangeur | Le mélangeur | 1 create:mechanical_mixer et 1 create:basin | engrenages |
| 8 | laiton | Laiton de fortune | 16 create:brass_ingot | melangeur, zinc |
| 9 | presse | La presse | 1 create:mechanical_press | engrenages |
| 10 | toles | Tôles de laiton | 16 create:brass_sheet | presse, laiton |
| 11 | deployeur | Le déployeur | 1 create:deployer | toles |
| 12 | tapis | Ligne d'assemblage | 16 create:belt_connector | engrenages |
| 13 | mecanisme | Mécanisme atmosphérique | 4 galactic:atmospheric_mechanism | deployeur, tapis, naufrage:filtre, naufrage:verre |
| 14 | palier1 | Atmosphère | progrès gscore:genesis/stage_1 | mecanisme |

Quête 14 récompense : un objet utile de l'ère 2 et le texte qui annonce la pluie (Hydrosphère). Optionnelles à ajouter plus tard : stockage (tiroirs), entonnoirs, automatisation du tamis (Ex Deorum mechanical sieve).
