# Structures et donjons d'Ysora

Les structures d'Ysora sont des vestiges sans habitants. Elles apparaissent dans l'overworld mort, puis les donjons vivants restent dans les dimensions ouvertes plus tard. Lootr donne un coffre par joueur. LootJS retire les raccourcis de fin de partie des tables des structures ajoutées.

| Structure | Mod | Dimension et biomes | Ère | Boss | Butin | Densité |
|---|---|---|---:|---|---|---|
| Temple abandonné | When Dungeons Arise | Ysora, hauts plateaux de basalte et canyons morts | 2 | non | ferraille de la Méridienne, récupération, aucun diamant | grande, environ 1 300 blocs |
| Asile de la Peste | When Dungeons Arise | Ysora, plaines de glace de régolithe | 3 | non | ferraille, composants communs, aucun équipement de fin | grande, environ 1 300 blocs |
| Ruines de château | Moog's Voyager Structures | Ysora, champs de cratères, hauts plateaux et canyons morts | 2 | non | rations, récupération | grande, environ 1 150 blocs |
| Ruines de statues | Moog's Voyager Structures | Ysora, champs de cratères, hauts plateaux et canyons morts | 1 | non | rations, récupération | grande, environ 1 100 blocs |
| Ruines terrestres | Repurposed Structures | Ysora, variantes selon plaine, glace, cratère, basalte et canyon | 1 | non | butin vanilla filtré, récupération | grande, environ 1 300 blocs |
| Donjon de squelettes | YUNG's Better Dungeons | Sous Ysora, champs de cratères et canyons morts | 3 | groupe de squelettes | barre nutritive, butin vanilla filtré | grande, environ 1 150 blocs |
| Chambre Wrought | Mowzie's Mobs | Sous Ysora, champs de cratères et canyons morts | 3 | Ferrous Wroughtnaut | cœur de fer et armature Wrought, sans Fragment d'Architecte | très grande, environ 1 500 blocs |
| Nid du ver des sables | Bosses'Rise | Ysora, champs de cratères | 4 | ver des sables | équipement du boss, non requis par le Cœur de Genèse | très grande, environ 1 500 blocs |
| Tour du dragon infernal | Bosses'Rise | Ysora, hauts plateaux de basalte | 4 | dragon infernal | équipement du boss, non requis par le Cœur de Genèse | très grande, environ 1 500 blocs |
| Repaire du yéti | Bosses'Rise | Ysora, plaines de glace de régolithe | 4 | yéti | équipement du boss, non requis par le Cœur de Genèse | très grande, environ 1 500 blocs |
| Arène du chevalier des Enfers | Bosses'Rise | Manteau, déchets du Nether | 4 | chevalier des Enfers | équipement du boss, coffres filtrés | très grande, environ 1 500 blocs |
| Colonie sous dôme | gscore | Ysora, les cinq biomes (sol assez plat, jamais près de l'origine) | 0 à 1 | non | une barrique de rations, charbon, silex ; 3 survivants qui échangent | rare, environ 1 300 à 2 500 blocs |
| Village troglodyte | gscore | Ysora, les cinq biomes (sol assez plat, jamais à moins de 900 blocs de l'origine) | 0 à 1 | non | un coffre de rations (`village_stash`) dans la plus grande maison ; 2 à 7 survivants qui échangent, récoltes des champs | rare, le plus proche à 2 200 blocs en médiane (965 à 3 150 sur 7 mondes d'essai) |
| Village sous grand dôme | gscore | Ysora, les cinq biomes (sol assez plat, jamais à moins de 900 blocs de l'origine) | 0 à 1 | non | un coffre de rations (`village_stash`) dans la plus grande maison ; survivants qui échangent, fermes et serres | rare, le plus proche à 3 800 blocs en médiane (1 650 à 7 700), le plus exigeant en sol plat |
| Village des galeries | gscore | Ysora, les cinq biomes (sol assez plat, jamais à moins de 900 blocs de l'origine) | 0 à 1 | non | un coffre de rations (`village_stash`) dans la plus grande maison ; survivants qui échangent, salles creusées dans la roche | rare, le plus proche à 1 500 blocs en médiane (1 000 à 3 150) |
| Ignis et Messager | Cataclysm | Manteau, déchets du Nether | 4 | oui | Fragments d'Architecte, matériaux de Résonance | structures propres au mod |
| Gardien de l'Ender | Cataclysm | Vide, hautes terres et terres médianes de l'End | 5 | oui | Fragments d'Architecte, matériaux de Résonance | structure propre au mod |

## Structures exclues d'Ysora

Les villages, tavernes, maisons, moulins, fermes, camps de pillards, navires et mines avec boiseries ne reçoivent aucun biome `gscore:*`. Le jeu ne les génère donc pas sur Ysora. When Dungeons Arise est réduit aux deux ruines listées dans sa structure majeure. Les autres structures restent hors des biomes d'Ysora.

**Correctif du 2026-12-04 (fermes à villageois à l'air libre).** Une capture montrait une ferme (palissade de rondins, blé, épouvantail citrouille, deux villageois fermiers) sur Ysora. Cause : Moog's Voyager Structures (MVS) déclare 58 de ses structures avec `"biomes": "#c:is_overworld"`, et cette étiquette contient les biomes d'Ysora (ils sont dans `#minecraft:is_overworld`). La ferme est `mvs:wooden_wheat_farm`. Les pièces de MVS génèrent aussi des villageois, vaches, cochons, moutons, chevaux, chats, renards, un marchand ambulant et des pillards. L'analyse précédente ne regardait que les étiquettes propres aux mods, pas les structures qui visent `#c:is_overworld` directement.

Retirées d'Ysora (59 fichiers dans `pack/overrides/kubejs/data/<mod>/worldgen/structure/`, `biomes` remplacé par l'étiquette vide `#gscore:no_structure`) :
- toutes les structures de MVS qui visaient `#c:is_overworld` : fermes, grange, moulin, silo à blé, maisons, étals, campements, puits, charrettes, banc, potence, enclos à chevaux, statue de villageois, tours, îles flottantes, cathédrale, etc. Les deux ruines gardées (`castle_ruins`, `statue_ruins`) ont leur propre étiquette ;
- trois structures de Mowzie's Mobs, qui partageaient l'étiquette de la chambre Wrought et n'étaient filtrées que par la config du mod : `monastery`, `umvuthana_grove` (village de la tribu des Umvuthana), `frostmaw_spawn`.

Aucune de ces structures n'avait de sens ailleurs : MVS ne vise que l'overworld, donc aucune autre dimension n'est touchée. Le script `tools/worldgen/gen_sans_vie.py` régénère les 59 fichiers depuis les jars (à relancer après une mise à jour de MVS ou de Mowzie's Mobs, car un nouveau fichier du jar serait sinon actif). Contrôle : `python tools/worldgen/gen_sans_vie.py` ne doit rien changer au dépôt.

Les seuls habitats sont maintenant la **colonie sous dôme** et les **trois villages** de gscore (troglodyte, grand dôme, galeries), tous sous air (voir `docs/monde/civilisations.md`).

## Butin et progression

LootJS retire diamants, équipement en diamant ou netherite, lingots et fragments de netherite, élytres, totems et carapaces de shulker des coffres des mods ajoutés, dont ceux de Bosses'Rise. Les récompenses propres ajoutées sont de la récupération de l'ère 0 ou des consommables déjà utiles à l'ère visée. Les Fragments d'Architecte restent réservés aux boss de Cataclysm et aux ruines de l'ère 5. Cataclysm ne déclare aucune structure de boss pour les lunes d'Ad Astra : les arènes sont donc uniquement dans le Manteau et le Vide.
