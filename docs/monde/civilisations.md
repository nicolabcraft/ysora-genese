# Civilisations souterraines d'Ysora

Sous le régolithe d'Ysora vivent, ou ont vécu, des gens. Cinq structures enterrées et une colonie de surface sous dôme, dans le mod compagnon `gscore`. Leurs ids sont dans l'espace de noms `ysora:` (`ysora:survivor_shelter`...) : jeux de structures, étiquettes et gabarits sont dans `data/ysora/` du jar `gscore`, prolongent le récit des Architectes (`docs/01-concepts.md`) : des survivants et des Veilleurs qui gardent de l'air, des Dériveurs qui s'abritent dans la roche, et un caveau scellé des Architectes avec un boss. Le joueur les découvre en creusant ou en suivant la marque d'un puits d'accès à la surface.

Le monde est mort et sans air (`docs/monde/ysora.md`) : l'air respirable n'existe que dans les zones équipées. Ces structures sont les seuls endroits sans équipement où on peut respirer, et seulement pour les deux « bonnes ».

## Vue d'ensemble

| Id (`ysora:`) | Nom FR | Nom EN | Nature | Air | Ère visée | Boss | Marches du puits | Taille |
|---|---|---|---|---|---|---|---|---|
| `survivor_shelter` | Abri de survivants | Survivors' Shelter | bonne | respirable | 0 à 1 | aucun | 10 à 13 (+ 4 de rampe) | 15 x 8 x 15 |
| `watchers_hold` | Poste des Veilleurs | Watchers' Post | bonne | respirable | 1 à 2 | aucun | 12 à 15 | 23 x 9 x 15 |
| `drifter_den` | Antre des Dériveurs | Drifter Den | mauvaise | aucun | 1 à 2 | aucun | 10 à 13 (+ 5 de rampe) | 25 x 9 x 21 |
| `collapsed_works` | Chantier effondré des Architectes | Collapsed Works of the Architects | mauvaise | aucun | 2 à 3 | aucun | 10 à 13 (+ 5 de rampe) | 29 x 9 x 15 |
| `sealed_vault` | Caveau scellé des Architectes | Sealed Vault of the Architects | très mauvaise | aucun | 3 à 4 | `gscore:vault_warden` | 13 à 16 (+ 5 de rampe) | 27 x 14 x 27 |

**Profondeur.** La salle n'a plus de hauteur fixe : la surface d'Ysora va de y 40 à 110, et un puits de 80 marches était interminable. Le champ `steps_min`/`steps_max` du fichier de structure donne le nombre de marches du puits, et la salle est posée à autant de blocs sous la chambre d'entrée (la hauteur du sol est lue au pied du puits). Les salles sont donc à 15 à 20 blocs sous le sol, le puits fait 10 à 16 marches, plus 4 ou 5 de rampe pour les entrées en tranchée.

Les noms FR et EN sont dans `assets/gscore/lang/{fr_fr,en_us}.json`, clés `structure.ysora.<id>`.

## Densité

Placement `random_spread` (étape `underground_structures`), dans les cinq biomes d'Ysora (étiquette `ysora:has_civilization`). Un jeu de structures par nature, donc trois jeux indépendants :

| Jeu (`worldgen/structure_set/`) | Contenu (poids) | Espacement | Séparation | Distance moyenne entre deux |
|---|---|---|---|---|
| `civ_safe` | abri 3, poste 2 | 30 chunks | 12 | environ 480 blocs |
| `civ_hostile` | antre 3, chantier 2 | 24 chunks | 9 | environ 385 blocs |
| `civ_vault` | caveau 1 | 160 chunks | 80 | environ 2 560 blocs |

Un caveau tous les 2 500 blocs environ : on en rencontre un à plusieurs heures de marche, rarement par hasard. Le terrain d'Ysora est accidenté : pour chaque tentative, neuf sites sont essayés autour du milieu du chunk (décalés de 6 blocs) et celui dont le puits est le plus court l'emporte. Le toit de la salle reste sous le point le plus bas de l'emprise du gabarit (au moins 2 blocs de roche), donc sur une pente le puits s'allonge, de 8 marches au plus ; au-delà, la tentative est abandonnée (aucune structure dans cette case). `/place structure` ne peut pas essayer un autre chunk : à la main, le meilleur site est pris quelle que soit la longueur.

## L'air : comment c'est fait

Choix : l'air appartient à la structure, pas à une machine. Un distributeur d'oxygène d'Ad Astra a besoin d'énergie, de chunks chargés ensemble et de temps pour se remplir ; ici rien de tout cela.

- Les structures « bonnes » sont dans l'étiquette de structure `ysora:breathable` (`data/ysora/tags/worldgen/structure/breathable.json`).
- `OxygenRules.airAt` (appelée par le mixin sur `OxygenApi.hasOxygen(level, pos)`, donc par le souffle des joueurs, les plantes, les bouteilles et le HUD d'alarme) renvoie vrai quand le bloc est dans une pièce d'une structure de l'étiquette : les salles, le puits en colimaçon (3 x 3 autour du pilier, du sol de la salle au sol de la chambre d'entrée) et la partie close de l'entrée (le sas de l'abri, l'intérieur du kiosque, entre deux marqueurs `air` du gabarit). Le terrain autour, la tranchée de la rampe et le parvis n'ont pas d'air.
- Les structures « mauvaises » restent comme le reste de la planète : sans air, avec la réserve de souffle de `BreathSystem` puis les dégâts. Les monstres s'adaptent (règle de la faune adaptée), pas les joueurs ni les villageois.
- Limite connue : côté client, `getStructureWithPieceAt` n'existe pas. Les effets de gameplay et le HUD d'alarme viennent du serveur (l'état de souffle est synchronisé), mais un module client qui interrogerait `hasOxygen` sans le serveur ne verrait pas la zone.
- **Lumières.** La lanterne vanilla, la torche, le feu et les cultures sont dans l'étiquette `ad_astra:destroyed_in_space` : Ad Astra les détruit au tick aléatoire de la planète dès que le bloc et ses six voisins n'ont pas d'air (le dôme de secours perdait ses lanternes ainsi, avant que le joueur les remplace). Aucune structure n'en pose donc plus : les salles, entrées et dômes sont éclairés par des **lampes industrielles d'Ad Astra** posées sur un bloc plein (plafond ou sol), des lanternes marines (blocs pleins) et des lanternes d'âme, qui ne sont pas dans l'étiquette. Les lampes à poser sans appui sont à éviter : une lampe murale de l'ancien puits flottait au milieu du pilier.

Test serveur : `gscore oxygen at <x y z>` et `gscore oxygen entity <cibles>` (voir Vérification).

## Fonctionnement technique

| Élément | Rôle |
|---|---|
| `fr.galacticscience.gscore.civilization.CivilizationStructure` | type de structure `gscore:civilization` : place la salle pour que le puits ait `steps_min` à `steps_max` marches (sinon dans `[min_y, max_y]`), centre le gabarit sur le chunk, pose l'entrée de surface (`entrance`) et le puits en colimaçon qui les relie |
| `CivilizationPiece` | pièce gabarit NBT (`TemplateStructurePiece`), exécute les marqueurs DATA |
| `EntrancePiece` | pièce de l'entrée de surface (gabarit NBT `entrance_<style>` : blockhaus, kiosque, bouche de mine, escalier en ruine, porte monumentale) ; pose les portes coulissantes Ad Astra des marqueurs `door:<sens>`, remplace le verre par le verre clair, fonde les colonnes en porte-à-faux |
| `ShaftPiece` | pièce du puits d'accès : escalier en colimaçon (une marche par bloc de hauteur, autour d'un pilier central), doublé de pierre au-dessus du plafond de la salle ; bouchon d'obsidienne de 3 blocs pour le caveau |
| `CivilizationMobs` | ce que deviennent les marqueurs (monstres, marchands, boss, pupitre) |
| `VaultWarden` | entité du boss |
| `tools/worldgen/gen_civilisations.py` | génère les gabarits NBT, les JSON de worldgen, les tables de butin ; `--preview` dessine des vues isométriques dans `.maquettes/structures/` |

Les gabarits sont dans `data/ysora/structure/civilisations/*.nbt` (NBT gzip, DataVersion 3955). Chacun est une boîte pleine de deepslate dans laquelle les salles sont creusées : aucune grotte ne les ouvre. Les champs d'un fichier `worldgen/structure/<id>.json` : `template`, `steps_min` et `steps_max` (marches du puits ; l'ancienne fenêtre fixe `min_y`/`max_y` de la base reste possible quand `steps_max` est absent), `shaft` (le style du puits et de l'entrée : `bunker`, `kiosk`, `mine`, `ruin`, `gate`), `entrance` (le gabarit de l'entrée), plus `spawn_overrides` : vide pour les bonnes structures (aucun monstre ne naît dans leur volume), les monstres propres à la structure pour les autres.

Marqueurs DATA des gabarits (blocs de structure en mode DATA, métadonnée) :

| Marqueur | Effet |
|---|---|
| `shaft` | départ du puits d'accès (en haut du gabarit) |
| `boss` | le Gardien du Caveau |
| `echo` | Écho de pierre (husk équipé, 36 points de vie, ne laisse pas son équipement) |
| `drifter:pillager` / `drifter:vindicator` | Dériveur tireur (arbalète) ou brute (hache), équipés d'un casque |
| `mob:<id>` | n'importe quelle créature (squelette, araignée des cavernes) |
| `villager:survivor` / `villager:watcher` | marchand invulnérable, échanges finis (voir plus bas) |
| `villager:vanilla` | habitant sans métier, persistant : il prend le métier du premier poste de travail libre à portée (composteur, table de cartographie, pupitre, table de forge, établi de flèches...), comme un villageois ordinaire |
| `book:<id>:<direction>` | pupitre avec un livre signé dont les pages sont les clés `book.gscore.civ.<id>.1` et `.2` |

Régénérer : `python tools/worldgen/gen_civilisations.py` (réécrit gabarits, JSON et butin ; fichiers en fins de ligne LF, identiques d'un lancement à l'autre).

## Les cinq structures

### Abri de survivants (bonne, ère 0 à 1)

Une salle de 9 x 9 en béton gris à bande orange, trois lits, deux barils, un établi, un four, deux chaudrons d'eau, quatre lampes industrielles orange au plafond, un composteur et une table de cartographie. Trois survivants, un par lit, y échangent (voir marchands), et deux habitants sans métier en prennent un de Minecraft (fermier, cartographe). Butin modeste : `chests/civilization/shelter_stash` (coffre) et `shelter_barrel` (deux barils) : charbon, silex, ficelle, nuggets de fer, verre, ration de survie, ferraille de la Méridienne, spores de spiruline, glace de régolithe, une barre nutritive, rarement un filtre à charbon. Rien d'avant l'ère 1.

### Poste des Veilleurs (bonne, ère 1 à 2)

Une grande salle en briques de pierre (sol en damier de quartz), un dortoir de quatre lits à l'ouest, une citerne à l'est (bassin d'eau de 3 x 3 à fleur de sol, deux chaudrons), des bibliothèques, un pupitre avec le registre des Veilleurs (livre FR/EN), une table de cartographie, un établi de flèches, une table de forge, quatre Veilleurs marchands, un par lit, et trois habitants sans métier qui prennent un métier de Minecraft (bibliothécaire au pupitre, cartographe, archer, forgeron d'outils). Deux coffres `hold_cache` : fer, cuivre, charbon, papier, livres, fioles d'expérience, et, quand les mods sont là, de l'alliage d'andésite, du zinc et des pépites de laiton de Create, un filtre à charbon, de la glace de régolithe.

### Antre des Dériveurs (mauvaise, ère 1 à 2)

Une entrée de mine (voir Entrées), un couloir d'un bloc de large avec un **piège à flèches** (plaque de pression au sol, deux distributeurs de flèches dans les murs), une grotte irrégulière où campent cinq Dériveurs (trois tireurs, deux brutes) avec lits, coffre et barils, et au fond une alcôve à **sol de magma** dont un chemin de pierre permet de traverser, qui garde deux coffres. Butin correct : `den_loot` (fer, cuivre, flèches, poudre, os, nuggets d'or, arme ou casque) et `den_stash` (lingots d'or, fer, redstone, lapis, fioles d'expérience, rarement un diamant, une pomme d'or ou des perles, du laiton de Create et de l'acier d'Immersive Engineering si présents).

### Chantier effondré des Architectes (mauvaise, ère 2 à 3)

Une longue galerie de pierre noire fissurée de 23 blocs, colonnes dont certaines sont brisées, éboulis, un atelier abandonné (haut fourneau, établi de forgeron, meule, enclume), des lanternes d'âme et des grappes d'améthyste. Quatre Échos de pierre, deux squelettes, deux araignées des cavernes. Deux cloisons ne laissent qu'un passage d'un bloc, chacune avec sa plaque de pression et ses distributeurs de flèches (**deux pièges**). Trois coffres `works_cache` : redstone, lapis, or, améthyste, fioles d'expérience, acier d'Immersive Engineering, laiton de Create, osmium de Mekanism, diamants (1 à 2), éclats d'écho, perles, pommes d'or.

### Caveau scellé des Architectes (très très mauvaise, ère 3 à 4, boss)

- La porte monumentale ouvre sur un escalier en colimaçon qui s'arrête sur un **bouchon d'obsidienne** de 3 blocs d'épaisseur, juste au-dessus de la salle : il faut une pioche en diamant, donc l'ère 3.
- Une antichambre de colonnes avec le sceau des Architectes au sol (bloc gravé `gscore:silent_glyph`) et deux Échos de pierre.
- Un couloir avec **piège à flèches** (un passage d'un bloc, une plaque, deux distributeurs de douze flèches) puis un **sol de magma** avec une dalle de sûreté.
- La salle du Gardien : une estrade, quatre hautes colonnes, deux coffres `vault_cache`, trois Échos de pierre et le **Gardien du Caveau**.

Il est entièrement sans air : réserve de souffle limitée, bouteilles ou scaphandre, donc de quoi demander l'oxygène d'Ad Astra.

#### Le Gardien du Caveau (`gscore:vault_warden`)

Un husk des Architectes une fois et demie plus grand (attribut d'échelle), en armure de diamant, construit sur un husk vanilla (les réglages de mobs du pack et les mods qui réagissent aux husks continuent de s'appliquer), avec une barre de boss violette.

| Réglage | Valeur |
|---|---|
| Points de vie | 240 (soit 120 cœurs), plus 50 % par joueur supplémentaire à moins de 32 blocs au début du combat |
| Armure / robustesse | 8 / 2 plus l'équipement |
| Dégâts | 7 plus l'épée de fer |
| Résistance au recul | 0,9 |
| Ne disparaît jamais | oui |

Mécaniques :

1. **Pulsation de pierre** toutes les 10 secondes quand un joueur est à moins de 10 blocs : un anneau de fumée grandit pendant 1,25 s (le signal), puis 7 de dégâts, un recul et un ralentissement de 3 s aux joueurs au sol à moins de 6,5 blocs. Sauter l'évite.
2. **Réveil des Échos** à 66 % puis 33 % de points de vie : 2 à 4 Échos de pierre autour de lui, comme dans les ruines des Architectes (réglage `GUARDS_*` de `gscore-archives-server.toml`).
3. **Fureur** sous 33 % : plus rapide.

Butin du boss (`loot_table/entities/vault_warden.json`) : 2 à 3 **fragments d'Architecte** (`gscore:architect_fragment`), 2 à 4 diamants, 4 à 8 fioles d'expérience. Pourquoi cette ressource : les fragments sont le matériau de l'ère 5 (décodeur, Portes), déjà portés par les gardiens de Cataclysm (2 à 4 chacun) et par les ruines de surface (1 à 3). Le caveau en donne autant qu'un boss de l'ère 4 et pas plus : de quoi avancer les quêtes de fragment de l'ère 4 et la recherche, pas de quoi sauter l'ère 5, qui demande des fragments décodés (énergie, recherche) et d'autres matières. Le coffre du caveau ajoute 1 fragment, quelques gemmes et des perles.

## Colonie sous dôme (surface, bonne, ère 0 à 1)

Nicolas voulait que les villages d'Ysora soient sous des dômes : une planète morte sans air n'a pas de villageois à l'air libre (voir la section des structures exclues de `docs/monde/structures.md`). La **colonie sous dôme** (`ysora:domed_colony`, FR « Colonie sous dôme », EN « Domed Colony ») est le premier habitat de surface ; les trois villages plus bas en sont la suite.

| Élément | Valeur |
|---|---|
| Dôme | hémisphère de rayon 10 (environ 1 900 blocs d'air), côtes en béton blanc, verre clair entre les côtes, bas en béton orange, lanterne marine au sommet : le style du module de secours de l'épave (copié dans `colony/ColonyPiece`, `WreckBuilder` n'est pas touché) |
| Sas | tunnel blanc à toit orange, deux portes coulissantes Ad Astra 3 x 3 à 4 blocs l'une de l'autre, lampe orange, plaque devant la porte puis un chemin de 3 de large qui suit le sol |
| Ferme | cinq rangées de terre labourée humide : blé, carottes, pommes de terre, blé ; un canal d'eau au milieu ; un épouvantail (clôture, foin, citrouille sculptée) ; deux lampadaires |
| Vie | trois lits orange, une barrique de butin (`shelter_barrel`), des lampes industrielles orange d'Ad Astra (au sol, sur les lampadaires de béton orange, sous les côtes), des postes de travail de métiers de Minecraft : composteur, table de cartographie, pupitre, table de forge |
| Habitants | trois survivants (métier `gscore:survivor`, mêmes échanges que ceux de l'abri), invulnérables et persistants, plus trois habitants sans métier qui prennent celui d'un poste de travail du dôme |
| Air (machines) | un **récolteur stellaire** allumé avec un éclat d'étoile, un **collecteur d'oxygène** et un **distributeur d'oxygène** d'Ad Astra côte à côte contre le fond du dôme, et un petit chêne dont les feuilles ne tombent pas (environ 45 feuilles) qui nourrit le collecteur : la source visible et active, comme dans le module de secours. L'air du dôme reste celui de la structure : les machines n'en dépendent pas |
| Air | respirable dans tout l'hémisphère et dans le sas entre ses deux portes, à toute hauteur, jamais dehors ni sur la coque |
| Monstres | aucun ne naît dans le volume de la structure (`spawn_overrides`) |

**Placement.** Structure de surface, jeu `colonies` : `random_spread`, espacement 80 chunks, séparation 36, dans les cinq biomes d'Ysora (`ysora:has_civilization`). Une colonie est refusée dans sa case quand le sol sous le dôme varie de plus de 10 blocs (réglage `max_relief`) ou quand elle tombe à moins de 900 blocs de l'origine du monde (`min_origin_distance`), là où le naufrage de la Méridienne a son épave et son dôme de secours (au plus 600 blocs de l'origine). En pratique, une colonie tous les 1 300 à 2 500 blocs. Le site est le plus plat de neuf essais autour du milieu du chunk, le sol du dôme à la hauteur médiane du terrain, le sas tourné vers la pente la plus douce. Là où le terrain est creux, une fondation et une berge de quatre blocs comblent ; là où il est haut, le volume du dôme est creusé.

**Air.** Même idée que pour les civilisations enterrées (l'air appartient à la structure), mais en forme de dôme : l'étiquette de structure `ysora:breathable_domes` (qui contient `ysora:domed_colony`) est lue par `OxygenRules.inDome`, qui demande à la pièce (`ColonyPiece.hasAir`) si le bloc est dans l'hémisphère ou le sas. L'étiquette `ysora:breathable` des abris ne convient pas : elle s'arrête à y 16 et ouvre toute la boîte englobante, coins dehors compris.

**Comment l'air tient (en une phrase par structure).** L'air n'est pas une simulation de fuites : c'est une règle, `OxygenRules.airAt`, qui dit « respirable » pour tout bloc compris dans la salle, le puits et le sas de la structure, et « vide » partout ailleurs, roche et surface comprises. Abri et poste : le sas 7 x 7 de l'entrée, fermé par sa porte coulissante, le puits et la chambre sont un seul volume respirable, et c'est la porte qui sépare le vide de la surface de l'air du sas, donc il y a toujours une porte ou un sas entre l'air libre et la salle. Antre, chantier, caveau : aucun air, par choix (ce sont les mauvaises structures, on y entre en combinaison). Dôme : l'hémisphère et son sas à deux portes sont respirables, le reste est vide. Les portes ne sont donc que visuelles ; la garde du puits est la barrière de bois fermée au pied du puits des deux bonnes structures.

**Machines du dôme.** Chaque dôme porte un récolteur stellaire allumé, un collecteur d'oxygène et un distributeur d'oxygène d'Ad Astra, côte à côte contre le fond, et un petit chêne dont les feuilles ne tombent pas. Le distributeur inonde le dôme en zone `AirZones` (visible avec `gscore oxygen zones`) : les alarmes de pression y sont déjà coupées, la zone est la couche « équipement » posée par-dessus la règle de la structure.

**Fonctionnement technique.**

| Élément | Rôle |
|---|---|
| `colony.ColonyStructure` | type `ysora:domed_colony` : choisit le site, le sol, la façade du sas et le profil du chemin ; `afterPlace` enregistre le départ pour `/place structure` |
| `colony.ColonyPiece` | la pièce : chaque bloc est une fonction pure de la position, de la hauteur du sol, de la façade et du profil du chemin, donc chaque chunk dessine sa part sans dépendre des autres ; place la barrique et les survivants (`CivilizationMobs`, marqueur `villager:survivor`) une seule fois |
| `OxygenRules.inDome` | l'air du dôme |

Pour tester : `place structure ysora:domed_colony <x y z>` (après un `forceload add` et loin de l'origine), `locate structure ysora:domed_colony`, `gscore colony probe <x y z>` (une ligne `[GS-COLONY]` : centre, façade, air au sol, dans le sas, dehors, au-dessus, survivants, blocs comptés), `gscore oxygen at <x y z>`.

## Les trois villages (surface, bonne, ère 0 à 1)

Nicolas a choisi les trois maquettes, chacune avec un plan tiré au hasard : un **village troglodyte**, un **village sous grand dôme** et un **village des galeries**. Ils ajoutent de la vie à Ysora sans jamais la mettre à l'air libre (même règle que la colonie : une planète morte, donc de l'air tenu par la structure). La colonie sous dôme reste telle quelle.

| Village | FR / EN | Volume | Entrée |
|---|---|---|---|
| A | Village troglodyte / Troglodyte Village (`ysora:troglodyte_village`) | une caverne en forme de patate (ellipse de 18 à 27 sur 15 à 22 blocs de demi-axes, exposant de forme 2,2 à 3,0, hauteur 11 à 15) sous la colline, toit de roche d'au moins 5 blocs sous le point le plus bas du terrain | un colimaçon de pierre sous un sas de surface (porte coulissante Ad Astra), puis un tunnel vers la caverne |
| B | Village sous grand dôme / Domed Village (`ysora:dome_village`) | un dôme de rayon 15 à 21 (côtes en béton blanc, verre entre les côtes), une serre de rayon 7 à 11 reliée par un couloir de 4 à 8 blocs, un petit dôme-jardin de rayon 6 à 8 une fois sur deux | un sas à deux portes sur un côté tiré au hasard, un chemin qui suit le sol |
| C | Village des galeries / Gallery Village (`ysora:gallery_village`) | un petit dôme-serre (rayon 6 à 10) en surface, un colimaçon d'au moins 13 blocs, une galerie voûtée de 11 à 17 de large et 26 à 40 de long, avec une seconde branche une fois sur deux (14 à 24 blocs), des salles creusées dans la roche, des caves de cultures | un sas à deux portes sur le dôme |

**Ce qui change d'un village à l'autre.** Tout vient d'une graine tirée de la position (`VillagePlan` est une fonction pure de la graine, donc deux chunks dessinent la même chose et un même monde donne toujours le même village). Elle décide :
- la forme et la taille du volume (voir le tableau) ; le côté du sas ; le sens du colimaçon ; l'orientation et la longueur des branches ;
- les rues : un réseau de rues de 3 de large qui tournent (tronçons de 5 à 12 blocs, quarts de tour), des ruelles d'une case et des impasses, une placette avec fontaine ;
- les maisons : de 5 x 5 à 9 x 7, toit à deux pentes ou plat, porche, cheminée, fenêtres, orientées vers leur rue, avec deux palettes tirées au hasard par village parmi cinq palettes de pierre (A et C : pierre lisse et chêne noir, briques de pierre et épicéa, andésite polie, terre cuite blanche, béton gris clair à toit rouge) ou quatre palettes de coque (B : béton blanc, orange ou gris clair, pierre lisse) ; entre 5 et 9 par village de type A, 2 à 6 sous un dôme, 2 à 6 en galerie (maisons en façade, à l'écart, ou creusées dans la roche). Chaque maison est posée entière ou pas du tout (toute la zone doit être libre, avoir la hauteur du toit et être à l'intérieur du volume), et sa porte donne sur une rue ou sur un chemin d'une case relié à la rue la plus proche ;
- les champs (blé, carottes, pommes de terre, betteraves, un canal d'eau toutes les trois rangées, un composteur et son fermier, des lampes), un étang, des étals, de l'herbe, des arbres, des lampadaires, des petites scènes (table et chaise Macaw's, tonneaux, pots de fleurs, foin et citrouille, composteur) ;
- les villageois : de 6 à 17 par village (8 à 13 en moyenne). Deux à sept survivants (métier `gscore:survivor`, échanges du pack, invulnérables) et des habitants sans métier à qui un poste de travail tiré au hasard (composteur, table de cartographie, pupitre, table de forge, tonneau de pêche...) donne un métier vanilla.

**Coffre de rations.** Un seul coffre par village, dans la plus grande maison (la première bâtie à taille égale, ou la suivante si la première n'a pas de case libre), posé contre un mur, face vers la pièce, à trois cases au moins de la porte, jamais sur un lit ni une table (`VillageParts.stash`, appelé en dernier : il ne change rien au plan déjà dessiné). Il est rempli à la pose par `RandomizableContainer.setBlockEntityLootTable` avec la table `chests/civilization/village_stash`, par la seule pièce de chunk qui contient la case, avec une graine tirée de celle du village : même coffre pour un même monde. La sonde `/gscore village probe` donne sa position, son orientation, sa table et un tirage d'essai.

**Air.** Même mécanisme que la colonie, la structure possède son air : les trois structures sont dans l'étiquette `ysora:breathable_domes`, `OxygenRules.inDome` demande à la pièce (`VillagePiece.hasAir`) si le bloc est dans un des volumes du plan (caverne, puits, tunnel, dômes, couloirs, galerie, salles, caves), à toute hauteur, jamais dehors ni sur la coque. L'étiquette est la seule couche : pas de machines.

**Doublure des parois.** Les volumes creusés (caverne, tunnels, salles, caves, galerie) peuvent croiser une grotte naturelle de la planète ; un villageois qui y passe sort de l'air et meurt étouffé (« couldn't breathe anymore »). Après avoir dessiné le plan, `VillagePiece.seal` ferme, chunk par chunk, toute case voisine d'une case ouverte du plan (case vidée par le plan ou case d'un volume d'air sans bloc du plan) que le plan ne décide pas et qui n'est pas un bloc plein (air, fluide, plante, tapis de mousse) : elle devient de la roche régolithe. Un bloc qui tombe (le régolithe de la surface, le sable, le gravier) posé au-dessus d'une case ouverte est doublé de même : sinon il tombe dans la galerie et ouvre le plafond sur la grotte au-dessus. Rien ne change dans le plan ni l'apparence là où la roche est déjà pleine. `VillagePlan.hasAir` compte aussi toute case que le plan vide lui-même (salles creusées, puits de lumière).

**Chemin d'accès.** Le chemin de 3 de large part de la case qui suit la porte extérieure du sas et s'éloigne du village. Sa direction est l'indice du sens du sas dans `VillagePlan.HORIZONTAL` (nord, est, sud, ouest) : jusqu'ici c'était `get2DDataValue` (sud, ouest, nord, est), donc le chemin partait à l'envers et creusait son couloir de 4 de haut à travers le sas, la coque du dôme et la serre (le toit du sas et le verre disparaissaient, les villageois sortaient de l'air). Corrigé par `VillagePlan.horizontalIndex`.

**Monstres.** `spawn_overrides` vide pour la catégorie des monstres sur toute la boîte de chaque village : aucun ne naît dedans.

**Placement.** Un seul jeu `villages` (`random_spread`, espacement 100 chunks, séparation 44, une structure par case de 1 600 blocs), les trois structures de poids égal (1, 1, 1) : un type donné couvre un tiers des cases. Quand le type tiré est refusé dans la case (relief), le jeu essaie les deux autres. Refus : sol trop accidenté (`max_relief` 14 pour A, 13 pour B, 12 pour C, mesuré sur l'emprise de la surface : dôme pour B et C, champ de hauteurs de la caverne pour A) ; moins de 900 blocs de l'origine (`min_origin_distance`, là où l'épave de la Méridienne et son dôme de secours sont, au plus 600 blocs de l'origine) ; à moins de 5 chunks d'un site de `civ_hostile` (antres des Rôdeurs, chantiers effondrés : un Rôdeur voisin tuait les villageois d'un village chevauché, constaté en test), par `exclusion_zone`. Fréquence : au plus un village par case de 1 600 blocs, un type donné au plus un tiers des cases. Mesure de `locate structure` depuis l'origine sur 7 mondes d'essai : le village le plus proche, tous types confondus, à 965 à 2 038 blocs (médiane 1 205) ; par type, médiane et fourchette : troglodyte 2 200 (965 à 3 150), grand dôme 3 800 (1 650 à 7 700, le plus exigeant en sol plat), galeries 1 500 (1 000 à 3 150). La colonie sous dôme (jeu `colonies`, espacement 80) est plus fréquente : les villages sont plus rares et plus grands qu'elle.

**Où le plan est lu.** `VillageStructure.findGenerationPoint` lit la hauteur du sol en une grille de points (pas de 4 à 8) sur l'emprise du plan, choisit la hauteur médiane pour la surface et la plus basse pour la roche, calcule le profil du chemin d'accès de B et C (pente de 1 par bloc au plus), et refuse le site si le sol est trop accidenté ou s'il est trop près de l'origine. Pour `/place structure` (hauteur donnée par `Level`), ces deux refus sont levés.

**Fonctionnement technique** (paquet `village`).

| Élément | Rôle |
|---|---|
| `VillageStructure` | type `gscore:village`, champ `kind` (`cavern`, `dome`, `gallery`), `min_origin_distance`, `max_relief` ; `afterPlace` enregistre le départ pour `/place structure` |
| `VillagePiece` | la pièce : calcule le plan à la demande (`CavernVillage`, `DomeVillage` ou `GalleryVillage`, selon la graine), écrit chunk par chunk les fondations, les cellules « douces » (là où le terrain est remplaçable), les cellules dures, le butin du coffre et les villageois ; `hasAir` pour l'air ; `describe` pour le test |
| `VillagePlan` | le plan : cellules dures, douces, colonnes de fondation (26 blocs au plus), points d'apparition, volumes d'air (`hasAir`, `isOpen`, `isHard`), maisons meublées et case du coffre de rations |
| `Layout` | la grille d'occupation : placette, rues qui tournent et ruelles, maisons (en façade de rue ou à l'écart reliées par un chemin), champs |
| `VillageParts` | maisons, mobilier Macaw's, postes de travail, champs, fontaine, arbres, colimaçon, sas, dôme |

Pour tester : `place structure ysora:troglodyte_village|dome_village|gallery_village <x y z>` (après un `forceload add` autour, loin de l'origine), `locate structure ysora:<nom>`, `gscore village probe <x y z>` (une ligne `[GS-VILLAGE]` : type, graine, maisons, champs, villageois et métiers, vivants, air dedans, au-dessus et dehors, `sealed` (cases doublées par `seal`), `leak` (inondation depuis les points d'apparition par les cases sans collision : nombre de cases atteintes hors de l'air du plan, `0` pour un village fermé, puis les premières avec leur case d'origine), notes du plan ; écrit aussi `gs-village-<x>_<z>.txt`, la vue du dessus, et `gs-zones-<x>_<z>.txt`, la grille d'occupation, dans le dossier du serveur), `gscore dump <x y z> <rayon 1 à 40>` (écrit `gs-dump-<x>_<y>_<z>.txt` : une lettre par bloc sur cinq calques du bloc moins un au bloc plus trois, la légende, et les villageois vivants du carré avec leur air ; sert à voir ce qui entoure un villageois mort).

## Marchands

Les marchands (trois survivants dans l'abri, quatre Veilleurs dans le poste : un habitant par lit, marqueurs `villager:<survivor|watcher>` du gabarit) sont invulnérables, ne disparaissent pas et ont un nombre fini d'échanges (pas de restockage) : ils aident, ils ne remplacent pas une production. Un échange dont l'objet manque est ignoré (message `[GS-CIV]` dans le journal).

Les métiers `survivor` et `watcher` restent : ils portent les échanges de l'économie du pack (objets rares contre des objets du pack), ce qu'aucun métier de Minecraft ne fait. À côté, chaque abri, poste et dôme a des habitants sans métier (`villager:vanilla`) et des postes de travail de Minecraft (composteur, table de cartographie, pupitre, table de forge) : ils prennent un métier vanilla (fermier, cartographe, bibliothécaire, forgeron d'outils) avec ses échanges et son restockage habituels.

**Ils restent dans leur salle.** Un villageois monte les escaliers : laissés à eux-mêmes, les habitants montaient le colimaçon jusqu'à la surface (constaté sur un monde de test, trois Veilleurs au sommet du puits en deux minutes). Au pied du puits des deux structures habitées (`ShaftPiece.keepInhabitants`), la première marche a trois cases de plain-pied autour d'elle : celle de l'anneau est fermée par une **barrière de bois** (un villageois n'en ouvre pas, un joueur si), les deux autres par des barreaux de fer (abri) ou un muret de briques (poste), sur deux blocs de haut.

**Tenue.** Les marchands ne sont plus des villageois ordinaires. Deux métiers de villageois du mod, `gscore:survivor` et `gscore:watcher` (`ModProfessions`), n'ont aucun poste de travail et ne sont donnés que par les structures. Le client cherche leur peau par le nom du métier : `textures/entity/villager/profession/survivor.png` et `watcher.png` (64 x 64, au gabarit du villageois de Minecraft, avec un mcmeta `hat: full` qui cache la tête de base). Le survivant porte la combinaison usée de la Méridienne (blanc cassé, bande orange du fuselage, visière fêlée, bloc d'oxygène dans le dos, palette de la combinaison Ad Astra du joueur) ; le Veilleur porte une combinaison sombre gris-bleu avec un liseré bleu pâle lumineux et une capuche à fente. Noms affichés : « Survivant de la Méridienne » / « Meridian Survivor », « Veilleur » / « Watcher ». Les peaux sont dessinées par `tools/textures/gen_survivants.py` (aucune texture copiée). Un marchand déjà généré avant la 0.10.1 (toolsmith ou bibliothécaire au nom du mod) change de métier au chargement : pas besoin de nouveau monde. Les échanges ne changent pas.

| Marchand | Donne | Contre | Utilisations |
|---|---|---|---|
| Survivant | 2 rations de survie | 4 charbon | 6 |
| Survivant | 3 glaces de régolithe | 6 ferrailles de la Méridienne | 6 |
| Survivant | 2 spores de spiruline | 8 silex | 4 |
| Veilleur | 1 filtre à charbon | 6 charbon | 4 |
| Veilleur | 2 fioles d'expérience | 8 ferrailles de la Méridienne | 4 |
| Veilleur | 4 rations de survie | 3 lingots de fer | 4 |
| Veilleur | 2 spores de spiruline | 2 glaces de régolithe | 6 |
| Veilleur | 1 perle de l'Ender | 8 éclats d'améthyste | 2 |

## Butin par ère

| Table | Où | Ère | Contenu notable |
|---|---|---|---|
| `shelter_barrel` | abri (barils) | 0 | charbon, silex, algue séchée, spores, barre nutritive |
| `shelter_stash` | abri (coffre) | 0 à 1 | ration, charbon, silex, verre, nuggets de fer, ferraille, glace, filtre à charbon |
| `village_stash` | village (1 coffre par village) | 0 à 1 | 2 à 4 rations de survie, 2 à 3 tirages parmi charbon, silex, ficelle, nuggets de fer, pain, algue séchée, spores de spiruline |
| `hold_cache` | poste (2 coffres) | 1 à 2 | fer, cuivre, papier, livres, fioles ; Create : andésite, zinc, laiton |
| `den_loot` | antre (coffre, baril) | 1 à 2 | fer, cuivre, flèches, poudre, os, or ; hache, arbalète, bouclier, casque |
| `den_stash` | antre (2 coffres) | 2 | or, redstone, lapis, fioles ; laiton ; acier ; diamant rare |
| `works_cache` | chantier (3 coffres) | 2 à 3 | redstone, lapis, or, améthyste ; acier ; osmium ; diamant, écho, perles |
| `vault_cache` | caveau (2 coffres) | 3 à 4 | diamants, émeraudes, éclats d'écho, améthyste, perles, pomme d'or, osmium ; 1 fragment |
| `entities/vault_warden` | boss | 4 | 2 à 3 fragments d'Architecte, diamants, fioles |

Les objets des mods du pack et les objets `gscore:` définis par KubeJS passent par des sous-tables dans `chests/parts/` qui portent une condition `neoforge:item_exists` : une table ne casse pas si un mod est retiré, la part disparaît. Rien d'avant l'ère visée : pas de netherite, pas d'élytre, pas de gemmes de fin de partie, pas de composant d'ère.

## Entrées et puits d'accès

Chaque structure a, à la surface, une **entrée** propre (un gabarit NBT `entrance_<style>`, pièce `EntrancePiece`), et un **escalier en colimaçon** (`ShaftPiece`) qui relie le sol de l'entrée au sol de la salle. Plus d'échelle : l'escalier est un puits de 3 x 3 autour d'un pilier central, une marche (escalier demi-bloc) par bloc de hauteur, une marche par case de l'anneau, dans le sens des aiguilles d'une montre en descendant. Chaque marche a son dos (sa partie haute) du côté où le grimpeur marche en y entrant (le sens de l'arrivée depuis la marche d'en dessous), donc on monte en marchant, sans sauter, **coins compris** : l'ancienne orientation (dos tourné vers la marche suivante) faisait de chaque coin un mur de un bloc de haut pour qui arrive de côté (vérifié par une simulation de la physique du joueur, `python tools/worldgen/simulation_marche.py synth` : sans saut, l'ancienne orientation bloque au premier coin sur les quatre côtés de sortie, la nouvelle monte jusqu'en haut). Une lampe est incrustée dans le pilier tous les quatre à six blocs. Au-dessus du plafond de la salle, le puits est doublé d'un mur de 5 x 5 ; dans la salle, il est ouvert. Dans le sol de la chambre d'entrée, seules les premières marches restent ouvertes, le reste de l'anneau est couvert (on ne tombe pas dans le puits en tournant autour).

Le style de l'entrée est le champ `shaft` du fichier de structure (`entrance` donne le gabarit) :

| Structure | Style | L'entrée |
|---|---|---|
| Abri de survivants | `bunker` | blockhaus bas de plaques d'Ad Astra et de béton blanc, bande et bord orange, mât d'antenne ; une rampe d'escalier en tranchée descend vers un sas 7 x 7 fermé par une porte coulissante Ad Astra 3 x 3 (`iron_sliding_door`), sol en damier, tapis orange ; l'air de la chambre est respirable ; puits en plaques de fer, pilier de fer et lanternes marines |
| Poste des Veilleurs | `kiosk` | kiosque de verre clair (`connectedglass:clear_glass`) sur socle d'Ad Astra, piliers de fer, toit de verre à croisillon, coins orange, lampes industrielles bleu clair sous le croisillon, porte coulissante au sud ; le puits en briques de pierre part du milieu du kiosque ; l'air du kiosque est respirable |
| Antre des Dériveurs | `mine` | bouche de mine dans un tas de gravats : rampe en tranchée étayée de chêne noir, toiles, lanterne d'âme, crâne sur un piquet, baril ; puits d'ardoise des abîmes taillée et de chêne noir |
| Chantier effondré | `ruin` | escalier à ciel ouvert sous une arche brisée de pierre noire, pierre fissurée, éboulis ; puits de pierre noire |
| Caveau scellé | `gate` | porte monumentale : deux colonnes de six blocs à lanterne d'âme et un linteau portant le sceau des Architectes, un large escalier qui plonge ; le puits s'arrête sur un **bouchon d'obsidienne** de trois blocs d'épaisseur juste au-dessus de la salle |

Les portes coulissantes sont posées par le marqueur `door:<sens>` du gabarit (le contrôleur du bloc du bas au milieu), tournées avec l'entrée. Le verre des gabarits est du verre vanilla, remplacé à la pose par le verre clair de Connected Glass (voir plus bas). L'entrée est tournée au hasard et centrée au-dessus du puits ; son niveau de sol est celui de la surface du terrain à cet endroit, et les colonnes qui resteraient en l'air sur une pente reçoivent une fondation de pierre. La fondation part du bas du gabarit (le calque du marqueur `shaft`, le plus bas calque occupé) et jamais plus bas : la boîte de l'entrée descend de huit calques sous le sol, jusque dans la salle quand l'escalier est court (12 à 14 marches pour le kiosque du poste des Veilleurs), et la fondation, partie du plafond de la salle, la remplissait de régolithe (lits, air et cases d'apparition compris : les habitants sans métier du poste mouraient « suffocated in a wall » à leur naissance, constaté sur 3 postes sur 3 en test). Les marqueurs `air` et `shaft` d'une pièce de civilisation se lisent sur le gabarit entier, sans la boîte de découpe du chunk (`CivilizationPiece.markers`) : avant, le sas d'entrée n'avait pas d'air hors du chunk du marqueur.

## Verre

Tout le verre des structures de `gscore` est le **verre clair de Connected Glass** (`connectedglass:clear_glass`, panneau `clear_glass_pane`) : dôme de secours de l'épave (`WreckBuilder.domeSkinBlock`), colonie sous dôme (`ColonyPiece`), kiosque des Veilleurs. Connected Glass n'est pas une dépendance du mod : le bloc est cherché par son nom à la pose (`worldgen.StructureBlocks.glass()`), le verre vanilla sert de repli.

## Pièges

Seulement trois sortes, volontairement simples et lisibles :

- **Plaque et distributeurs** : une plaque de pression en pierre dans un passage d'un bloc, deux distributeurs de flèches dans les murs à côté (le joueur sur la plaque est dans la ligne de tir). Le distributeur n'a que 8 à 12 flèches.
- **Sol de magma** : des blocs de magma au sol avec un chemin de pierre ou de brique.
- **Toiles d'araignée** dans les couloirs.

## Intégration avec les autres lots

- Pour les quêtes (lot 4) : le boss est l'entité `gscore:vault_warden`, `locate structure ysora:sealed_vault` donne le caveau, les marchands sont des villageois nommés. L'objet du boss est `gscore:architect_fragment`.
- Pour les structures vanilla coupées (`docs/monde/ysora.md`) : ces structures ne touchent aucune étiquette vanilla `has_structure/*`.

## Vérification

Serveur de test de la base, monde neuf, port 25567 (`packtool boot --fresh`), gscore 0.10.0. Bilan du boot : démarré, 146 OK / 0 FAIL au `gs_check`, KubeJS 0 erreur, `invalid_items` vide, 3 erreurs de log connues (RuntimeDistCleaner `Button$OnPress`, `enderio:xpjuice`, `reliquary:xp_juice_still`).

Génération naturelle (`locate structure`, monde neuf) : les cinq sont trouvées.

```
The nearest ysora:survivor_shelter is at [-384, ~, -352] (598 blocks away)
The nearest ysora:watchers_hold is at [224, ~, 64] (205 blocks away)
The nearest ysora:drifter_den is at [-320, ~, 224] (365 blocks away)
The nearest ysora:collapsed_works is at [80, ~, 144] (80 blocks away)
The nearest ysora:sealed_vault is at [416, ~, 512] (578 blocks away)
```

Placement à la commande (`place structure`), sans erreur :

```
Generated structure "ysora:survivor_shelter" at 1200, -20, 1200
Generated structure "ysora:watchers_hold" at 1250, -20, 1200
Generated structure "ysora:drifter_den" at 1200, -20, 1250
Generated structure "ysora:collapsed_works" at 1250, -20, 1250
Generated structure "ysora:sealed_vault" at 1300, -20, 1225
```

Air (`gscore oxygen at`, à la position de chaque habitant) : les deux bonnes structures sont respirables, les trois autres non.

```
oxygen at 1210, -14, 1211: air=true  (marchand de l'abri de survivants)
oxygen at 1250, -20, 1209: air=true  (marchand du poste des Veilleurs)
oxygen at 1202, -17, 1262: air=false (Dériveur de l'antre)
oxygen at 1295, -22, 1222: air=false (Gardien du Caveau)
Warden of the Vault has the following entity data: 240.0f
```

Note : `/place structure` n'enregistre normalement pas de départ de structure dans les chunks, donc l'air respirable et les apparitions imposées ne s'appliquaient pas aux structures posées à la main. `CivilizationStructure.afterPlace` l'enregistre pour la commande (jamais pendant la génération naturelle, où le départ existe déjà).
