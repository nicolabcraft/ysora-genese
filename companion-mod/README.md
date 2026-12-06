# gscore, mod compagnon de Ysora : Genèse

Mod NeoForge 1.21.1 qui porte la mécanique centrale du pack : la terraformation d'Ysora en six paliers. Version 0.10.1 (apparition garantie hors de la pierre, tenues des PNJ survivants, civilisations souterraines, jalons 1 à 9, identité visuelle, nom Ysora : Genèse, écrans des machines en option A, faces configurables, intro du crash, voix de VESTA et annonceuse de bord). Il demande GeckoLib (même version que le pack, 4.9.3) et Ad Astra (1.16.26 ou plus, pour l'oxygène).

Il ne contient aucune recette. Le pack les écrit en KubeJS, et les exigences de chaque palier sont en datapack.

## Ce que fait le mod

- **État de la planète** : un palier de 0 à 6, mémorisé avec le monde principal (monde mort, atmosphère, hydrosphère, biosphère, magnétosphère, éveil, synthèse).
- **Cœur de Genèse** (`gscore:genesis_core`) : reçoit les objets et l'énergie du palier suivant (clic droit avec les objets, ou tuyaux et câbles). Quand tout est là, une séquence démarre, consomme tout et monte la planète d'un palier. Un seul Cœur par planète, et seulement dans le monde principal.
- **Pylônes de terraformation** (`gscore:terraforming_pylon`) : étendent la zone vivante autour de la base (voir plus bas).
- **Règles du monde** par palier, chacune désactivable : pas de pluie avant le palier 2, évaporation de l'eau du seau avant le palier 2, pas d'animaux avant le palier 3, tempêtes solaires avant le palier 4.
- **Progrès** `gscore:genesis/root` et `gscore:genesis/stage_1` à `stage_6` : accordés à tous les joueurs à chaque palier atteint, retirés si le palier redescend. FTB Quests et KubeJS les lisent comme n'importe quel progrès.
- **Portes des Architectes** (`gscore:gate_controller`, `gscore:gate_frame`) : multibloc qui s'active au palier 5 et mène au Vide, à Sylve et au Manteau (voir plus bas).
- **Épave de la Méridienne** : à la création d'un monde neuf, cratère, fuselage brisé, capsule cryogénique, poste de VESTA et barils de butin au point d'apparition, où tous les joueurs se réveillent (voir plus bas).
- **Gardien du Cratère** (`gscore:crater_guardian`) : premier boss du pack, invoqué par la **Balise du Cratère** (`gscore:crater_beacon`) à partir du palier 3. Il lâche le **Cœur de Gardien** (`gscore:guardian_core`) que le palier 4 exige (voir plus bas).
- **Moteur Stellaire** (`gscore:stellar_engine_core`) : infrastructure de fin de jeu au palier 6, cinq anneaux construits et activés l'un après l'autre, chacun avec un effet réel (voir plus bas).
- **Le Silence** (`gscore:silence`) : dimension finale que le dernier anneau ouvre par la Faille, avec son arène construite en code (voir plus bas).
- **Cœur du Silence** (`gscore:silence_heart`) : boss final d'équipe, invoqué à l'autel de l'arène du Silence avec une offrande. Le vaincre rallume l'étoile d'Ysora : c'est la vraie fin de l'histoire (voir plus bas).
- **Archives des Architectes** : ruines générées sur Ysora (`ysora:architect_ruin`) avec une épreuve de quatre glyphes, des Échos de pierre et une chambre au butin, **Décodeur** (`gscore:decoder`) qui transforme les fragments en recherches, et **recherches** (datapack) qui verrouillent réellement l'artisanat tant qu'on ne les connaît pas (voir plus bas).
- **Oxygène d'Ysora** : l'air du monde principal est irrespirable (Ad Astra). Le module de secours de l'épave est un **dôme de verre** sur un cadre blanc et orange, avec un petit sas à deux portes, deux petits chênes et deux parcelles d'herbe libres pour planter, un **Collecteur d'oxygène** (`gscore:oxygen_collector`, il fait de l'oxygène avec les feuilles), un distributeur d'Ad Astra et un **Récolteur stellaire** (`gscore:stellar_harvester`) qui brûle un **Éclat d'étoile** (`gscore:stellar_shard`). Sans air, une **réserve de souffle** de 20 s, l'alerte de VESTA et des sons remplacent les dégâts immédiats d'Ad Astra. L'air redevient respirable par palier (voir plus bas).
- **Civilisations souterraines** : cinq structures enterrées (`ysora:survivor_shelter`, `watchers_hold`, `drifter_den`, `collapsed_works`, `sealed_vault`), deux avec de l'air respirable, trois sans, la dernière gardée par le **Gardien du Caveau** (`gscore:vault_warden`). Chacune s'ouvre à la surface par une entrée à sa façon (blockhaus Ad Astra à porte coulissante, kiosque de verre, bouche de mine, escalier en ruine, porte monumentale) et un escalier en colimaçon descend jusqu'à la salle. Détail et chiffres : `docs/monde/civilisations.md`.
- **Colonie sous dôme** (`ysora:domed_colony`) : structure habitée de la surface d'Ysora, un dôme de verre de rayon 10 (style du module de secours) avec un sas à deux portes Ad Astra, une petite ferme sur terre et trois survivants (métier `gscore:survivor`). L'air est celui du dôme (`OxygenRules.inDome`, étiquette `ysora:breathable_domes`), jamais dehors. Commande de test : `/gscore colony probe <pos>`. Détail : `docs/monde/civilisations.md`.
- **Villages** (`ysora:troglodyte_village`, `ysora:dome_village`, `ysora:gallery_village`, FR Village troglodyte, Village sous grand dôme, Village des galeries) : trois villages habités, chacun au plan tiré au hasard d'une graine (nombre, place, orientation et taille des maisons, rues, champs, décor, métiers, forme du volume). Air par la structure (étiquette `ysora:breathable_domes`, `VillagePiece.hasAir`), pas de monstres dedans. Un seul jeu `villages` (espacement 100, séparation 44, poids 1/1/1), jamais à moins de 900 blocs de l'origine ni à moins de 5 chunks d'un site de `civ_hostile`. Un coffre de rations par village, dans la plus grande maison (table `chests/civilization/village_stash`, butin modeste de l'ère 0 à 1). Commande de test : `/gscore village probe <pos>` (donne aussi le coffre). Code : paquet `village`. Détail : `docs/monde/civilisations.md`.
- **Identité visuelle** : logo « Relief de régolithe », plaque Genèse, panorama de crépuscule, boutons de pierre, phrases jaunes du menu, et un écran titre à boutons d'aventure (voir plus bas).
- **Blocs d'Ysora** : `gscore:regolith`, `gscore:regolith_stone`, `gscore:cobbled_regolith_stone`.

## Le Cœur de Genèse

- Clic droit main vide : ouvre l'écran du Cœur (voir « Les écrans des machines »), qui montre le palier, ce qui manque pour le suivant, les effets en cours et la soute. Clic droit avec un objet que le palier suivant demande : il entre directement dans la soute.
- Comparateur : moitié pour la part livrée, moitié pour la séquence en cours, 15 une fois le palier 6 atteint.
- Poser un second Cœur est refusé avec un message (le premier est indiqué par ses coordonnées). Un Cœur posé par commande ou par structure est vérifié une tick plus tard : s'il est de trop, il se casse et lâche son objet.
- Casser le Cœur libère l'emplacement. Un Cœur dont le bloc a disparu sans passer par la casse (région supprimée) est oublié dès qu'on cherche à en poser un autre.
- Le Cœur ne se pose que dans l'overworld : ailleurs, la pose est refusée.

## Les pylônes de terraformation

Un pylône ne fonctionne que si la planète est au palier 1 ou plus. À chaque opération (toutes les `operationIntervalTicks` ticks) :

1. Il choisit une colonne au hasard dans son rayon courant, avec une répartition uniforme sur le disque. Une colonne dans un chunk non chargé est ignorée : le mod ne charge jamais de chunk.
2. Il réécrit le biome de la colonne, toutes les cellules 4x4x4 entre 8 blocs sous la surface et 16 blocs au dessus, puis envoie la mise à jour aux joueurs et marque le chunk à sauvegarder.
3. Il convertit le bloc de surface s'il est dans le tag `gscore:terraformable` (régolithe, pierre de régolithe, terre, terre stérile).

| Palier | Biome écrit | Surface |
|---|---|---|
| 1 et 2 | `gscore:terraformed_steppe` | régolithe en terre stérile (70 %) ou terre (30 %) |
| 3 et plus | `gscore:terraformed_meadow`, qui vieillit en `gscore:terraformed_forest` | herbe, avec parfois herbe courte et fleurs, et en forêt de rares pousses de chêne ou de bouleau |

- Le biome d'une colonne est sa seule mémoire : quand le palier monte, les colonnes déjà faites sont refaites au fil des visites. Une colonne de prairie revisitée a `forestPromotionChance` de passer en forêt.
- L'énergie (FE) n'est dépensée que pour une opération qui change vraiment quelque chose. Une colonne déjà finie est gratuite.
- Le rayon part de 3 blocs et grandit d'un bloc toutes les `operationsPerRadius` opérations, jusqu'au maximum du palier.
- Clic droit main vide : rayon courant et maximum, énergie, palier requis.
- Comparateur : rayon courant divisé par rayon maximum, de 0 à 15.
- Énergie : accepte des FE de tous les côtés, n'en rend jamais.
- La recette n'est pas fournie, elle est écrite dans le pack.

Les biomes `gscore:terraformed_*` sont des biomes complets du mod (spawns d'animaux de ferme dans la prairie et la forêt, ciel bleu, herbe sèche dans la steppe) et sont ajoutés au tag `minecraft:is_overworld`. Les animaux restent soumis à la règle du palier 3 (`gscore:needs_biosphere`) et l'eau du seau reste soumise à celle du palier 2, quel que soit le biome.

## Les Portes des Architectes

Les strongholds sont retirés du monde : sans Porte, le Vide (End) est inaccessible. Sylve (Twilight Forest) et le Manteau (Nether) y sont aussi accessibles, pour le lore.

**Le cadre.** Un contour vertical de 5 de large sur 6 de haut en `gscore:gate_frame`, coins compris, avec `gscore:gate_controller` au centre du bord inférieur. L'intérieur (3 x 4) reste vide. Le contrôleur reconnaît le cadre dans les deux orientations (axe X ou Z).

```
F F F F F
F . . . F
F . . . F
F . . . F
F . . . F
F F C F F      F = gate_frame, C = gate_controller
```

**L'ouverture.** Clic droit sur le contrôleur avec un objet d'accord. L'objet est consommé et fixe la destination :

| Destination | Objet d'accord par défaut | Tag d'objets (données du mod, un pack les remplace) |
|---|---|---|
| le Vide (`minecraft:the_end`) | `minecraft:ender_eye` | `gscore:gate_attunement/the_end` |
| Sylve (`twilightforest:twilight_forest`) | `minecraft:diamond` | `gscore:gate_attunement/twilight_forest` |
| le Manteau (`minecraft:the_nether`) | `minecraft:obsidian` | `gscore:gate_attunement/the_nether` |

Conditions, dans cet ordre, chacune avec son message traduit : la destination existe dans ce monde (Sylve n'existe que si Twilight Forest est installé), palier de la planète assez haut (5 par défaut, 3 pour le Manteau), cadre complet, intérieur vide, énergie du contrôleur (FE par câble ou tuyau, comme le Cœur), et la clé si le pack en configure une (prise dans l'inventaire du joueur). Un joueur en créatif n'use ni objet d'accord ni clé.

Main vide : l'état de la Porte. Accroupi, main vide, sur une Porte ouverte : la refermer.

**Porte ouverte.** L'intérieur se remplit de `gscore:gate_portal` (sans collision, particules, son) et le cadre s'allume. Un joueur qui y reste une seconde, ou une entité si `teleportEntities`, est emmené vers la destination par la mécanique de portail de Minecraft. La Porte se referme au bout de `openSeconds`, ou si le cadre est brisé.

**Arrivée.**
- Le Vide : plateforme d'obsidienne vanilla (obsidienne en 100, 48, 0, arrivée en 100, 49, 0), comme un portail de l'End, pour que le combat du dragon fonctionne.
- Les autres : coordonnées de la Porte mises à l'échelle (1 pour 8 pour le Manteau), puis premier sol sûr trouvé dans 16 blocs. Seuls les chunks de l'arrivée et de la Porte de retour sont chargés.
- Le Manteau a un plafond : la recherche du sol part de y = 32 (le niveau de la lave) et monte, pour prendre le sol sûr le plus bas au dessus de la lave et non le premier sous le plafond de roche.

**Retour.** À l'arrivée, si aucune Porte de retour n'existe à moins de `returnGateSearchRadius` blocs, le mod en construit une : plateforme si besoin, volume dégagé, cadre complet, contrôleur déjà accordé sur la dimension d'origine et ouvert pour toujours. Elle est à 3 blocs devant le point d'arrivée. Dans le Vide, elle prolonge la plateforme d'obsidienne. Entrer dans une Porte de retour ramène à la Porte d'origine de ce joueur (mémorisée par joueur), sinon à la Porte qui a fait construire celle-ci, sinon au spawn.

Les blocs du cadre, le contrôleur et le portail sont à l'épreuve du dragon et du wither (tags `minecraft:dragon_immune`, `minecraft:wither_immune`). Aucune recette n'est fournie : le pack les écrit.

## L'épave de la Méridienne

À la première création d'un monde, le mod construit l'épave du vaisseau-colonie près du point d'apparition. Tout est calculé en code à partir de la graine du monde, aucun fichier de structure n'est lu : le même monde donne toujours la même épave.

1. **Emplacement.** Le mod cherche l'endroit le plus plat (écart de hauteur sous une empreinte de 22 blocs de rayon) sur des anneaux de plus en plus larges autour du point d'apparition de Minecraft (72, puis 176, puis 384 blocs). Il lit d'abord les biomes, qui ne coûtent rien : une empreinte qui touche les Hauts plateaux de basalte ou les Canyons morts ne gagne que si aucun anneau n'offre autre chose (plaines de régolithe, champs de cratères, plaines de glace). Dans un monde où tout est plateau, la plus plate des moins pentues l'emporte. Le module de secours évite les mêmes biomes (60 points de pénalité par point d'échantillon).
2. **Cratère.** Cuvette de 2 à 3 blocs de profondeur et de 14 à 17 blocs de rayon (la coque est plus grande que l'ancienne), bord légèrement relevé, qui suit le relief au lieu de l'aplatir. Régolithe compacté, pierre pavée de régolithe, et près du centre du verre teinté et de l'obsidienne (vitrification).
3. **Fuselage.** Le paquebot colonial (72 x 28 x 24 blocs) est voxélisé à partir du modèle `assets/gscore/ship/meridienne.json`, le même fichier que celui que la cinématique dessine en vol (`ship/ShipModel`, lu des deux côtés). Deux tronçons : l'avant (nez, cabines, baie de la capsule, 43 blocs de long, extrémité arrachée dentée) et la poupe (tuyères, dérive, ailerons, 29 blocs, lancée sur le côté, tournée et roulée, extrémité avant arrachée), soit les 72 blocs du vaisseau (66 x 26 x 59 blocs d'emprise avec les ailerons, mesuré sur le monde de test). Coque creuse d'un bloc de peau (béton blanc avec bandes orange, plaques `gscore:hull_plating`, hublots en verre, dessous gris), rayon de 6 blocs, le sol est le plancher de l'intérieur (tout ce qui est creux sous 3,6 blocs de la quille). Brèches, suie, barres de fer arrachées sur les bords déchirés. Le module de secours n'est plus dans le berceau : il s'est détaché en vol (voir plus bas).
4. **Intérieur.** Sol en plaques de pierre lisse. Dans la baie ouverte de l'avant : la capsule cryogénique (socle de fer, lit de glace bleue, parois de verre bleuté, voyant lumineux, couvercle arraché appuyé sur le côté) et le poste de VESTA (lutrin face à la capsule, écran noir et cyan).
5. **Fondations.** Sous chaque bloc de coque et de sol, le vide est comblé de régolithe jusqu'au sol (au plus 14 blocs : un tronçon au bord d'une falaise reste en surplomb). Rien ne flotte sur une pente.
6. **Alentours.** Plaques de blindage, fragments orange, barres de fer tordues, éclats de verre teinté, taches de roche brûlée, et deux cheminées de béton avec un feu de camp allumé sur une botte de paille (colonne de fumée visible de loin, pas de bloc de feu, murs de deux blocs pour qu'on n'y marche pas par erreur).
7. **Module de secours.** Un dôme de verre (demi-sphère de 9,5 blocs de rayon, 9 blocs de haut au centre, 1773 cases d'air) posé sur le terrain libre le plus plat à 96 ou 112 blocs du centre (16 directions essayées), face à l'épave, avec des balises entre les deux (tous les 9 blocs : deux blocs de béton orange et une lampe industrielle orange d'Ad Astra, qui tient sans air), terrain nivelé (fondation en dessous, talus d'au plus 4 blocs, chemin d'approche qui suit le sol). Cadre : béton orange sur le premier rang, blanc sur le deuxième, nervures blanches, verre ailleurs, lanterne marine au sommet. **Sas** de 5 blocs de large à l'avant : une porte coulissante d'Ad Astra de 3 x 3 dans la coque (à 10 blocs du centre), une seconde à l'extérieur (à 14) (le volume reste très en dessous de la limite de 6000 cases, donc les deux portes tiennent ; sinon une seule). À l'intérieur, contre le mur ouest (à 8 blocs du centre) : le Récolteur stellaire chargé d'un Éclat d'étoile, le Collecteur d'oxygène, un Oxygen Distributor d'Ad Astra, le baril de butin garanti (combinaison complète, 2 pousses de chêne), un lit contre le mur est et des lumières. Deux **petits chênes** (4 troncs, houppier vanilla), plantés sur des carrés d'herbe 3 x 3 **au niveau du sol** : le premier, près du collecteur, donne l'air (refait avec un autre houppier jusqu'à voir au moins 50 feuilles depuis le collecteur), le second est pour le bois. Deux **parcelles libres** d'herbe 3 x 3 (de part et d'autre de l'allée, du côté du sas) restent nues : sous le sommet du dôme, un chêne vanilla y pousse à toutes ses hauteurs (tronc 4 à 6 et la colonne libre de 3 x 3 que le jeu vérifie au-dessus), avec une pousse du coffre ou de la poudre d'os. Tout est déterministe (même graine, même résultat). Les machines sont amorcées (oxygène, énergie) pour que la bulle tienne dès la première seconde. Si Ad Astra manque, il n'y a ni distributeur ni portes.
8. **Point d'apparition.** `setDefaultSpawnPos` à l'intérieur du dôme, devant le sas (la capsule du fuselage reste, brisée, avec le poste de VESTA), et gamerule `spawnRadius` à 0 : tous les joueurs se réveillent exactement là, dans une bulle d'air. Sans module (aucun emplacement), c'est la case devant le pied de la capsule, sous le ciel ouvert.

Si le pack n'a pas `gscore:hull_plating`, la coque et les débris passent en béton blanc.

**Apparition garantie.** Après la construction, la case de réveil et celle du dôme sont relues sur les vrais blocs (`WreckBuilder.standableFeet`) : deux cases d'air (rien qui collisionne, ni fluide, ni feu ni cactus) sur un sol plein qui n'est pas du magma. Sinon le mod prend la case la plus proche qui convient (8 blocs autour, 5 en hauteur, dans la coque ou à l'air libre), puis la surface de la colonne, et en dernier recours creuse une poche avec un sol en blindage. La même vérification a lieu à l'arrivée du joueur (`IntroSequence.arrive`) et à sa réapparition dans le dôme : un monde bâti par une ancienne version, ou un relief qui recouvre l'épave, ne met jamais le joueur dans la pierre.

**Rien n'est écrit avant la chute.** Avec l'intro active, le monde neuf ne reçoit d'abord que le plan (`WreckBuilder.buildDeferred`) : ni l'épave, ni le dôme de secours, ni les balises ne sont écrits. La cinématique montre la Méridienne (modèle texturé `ship/meridienne.json`, traînée de feu et de fumée) tomber sur un sol intact, avec le module de secours qui s'en détache et se pose sur un terrain nu. Deux paquets du client, deux écritures : `IntroNetwork.ModuleLanded` (2 ticks avant que le module touche le sol, tick 332 de la cinématique, ou dès qu'un saut passe ce moment) fait écrire **le dôme** (disque de 17 blocs autour de lui, sas, plateforme et chemin d'approche, balises de ce couloir, machines amorcées : `WreckLifecycle.completeDome`) ; `IntroNetwork.Impact` (tick 360) fait écrire **tout le reste** (cratère, deux tronçons, intérieur, feux, débris, balises, barils : `WreckLifecycle.completePending`, qui écrit d'abord le dôme s'il attend encore) puis place le joueur dans la coque (case relue sur les vrais blocs). Le module dessiné devient donc le dôme : il touche le sol, le dôme apparaît autour de lui, il disparaît 4 ticks plus tard. Fin de cinématique, délai de 50 s, déconnexion du joueur, arrivée d'un autre joueur, arrêt du serveur (monde rechargé pendant la cinématique) écrivent aussi les deux. La case d'apparition du dôme est relue sur les vrais blocs au moment de son écriture. Pendant l'attente le joueur reste au sol au-dessus de la case de réveil, immunisé. Si le serveur meurt avant l'écriture, le monde n'a ni épave ni dôme (le joueur qui arrive est alors replacé comme d'habitude). L'option cliente `[intro] shipModel` n'existe plus : la coque est toujours dessinée.

**Caméra de la cinématique.** `intro/CameraSite` (sans classe Minecraft, lu par le client et par la sonde du serveur) choisit le point de vue : un emplacement n'est pris que si les chunks de toutes les colonnes lues sont chargés (sinon la cinématique attend), l'oeil est 6 blocs au-dessus du plus haut sommet `MOTION_BLOCKING` dans 6 blocs autour, puis relevé tant que les 27 cases autour de lui contiennent un bloc. La même règle s'applique à chaque tick (`CameraSite.lift`) : ce qui apparaît ensuite (chunk tardif, cratère et coques écrits à l'impact) ne referme jamais la caméra sur du terrain. Sonde : `/gscore camera` (l'oeil du crash de ce monde avant et après l'écriture de l'épave) et `/gscore camera scan <n>` (n sites et caps au hasard, un tiers des chunks faits passer pour absents : ils ne doivent jamais être lus), une ligne `[GS-CAMERA]`.

**Feu.** Après le crash, des feux brûlent autour et sur les deux tronçons, dans leur creux (bout arraché, salle des machines, soute) et dans le cratère : un bloc de feu sur un bloc caché de netherrack ou de magma (la ligne `infiniburn` de la dimension), donc jamais de propagation à la coque (béton, fer, pierre ne brûlent pas) ni au mobilier (aucun bloc inflammable dans l'épave, aucun feu à moins de 2 cases d'un baril de butin). **Autour de la case de réveil** : on ouvre les yeux dans le feu. `WreckFire.placeNearWake` pose jusqu'à 6 feux (au moins 4 quand le terrain le permet) à 2 à 6 blocs de la case de réveil (dans le tronçon, le long des flancs, dans le cratère devant le bout arraché ; les cellules vues depuis les yeux du joueur et devant lui d'abord, réparties tout autour). Jamais sur la case de réveil ni sur les 8 cases autour, et jamais sur le chemin : le parcours est simulé au moment du plan, sur les blocs prévus, avec les règles de `walk_wreck.py` (pas de côté, une marche en montée, trois en chute, deux cases de haut, portes franchissables), jusqu'au module de secours ; toutes les variantes de plus court chemin comptent, et un feu reste à au moins 3 colonnes de chacune (deux cases libres de chaque côté). Plus loin, rien ne brûle à moins de 18 blocs de la case de réveil, ni dans la moitié du plan qui fait face au dôme (le chemin y passe, même si la coque et le cratère le font contourner), ni dans une bande de 15 blocs de chaque côté de la ligne vers le dôme : de 19 à 30 feux selon le monde, dont 6 près du réveil. Deux à quatre colonnes de fumée (feux de signalisation sur la paille, au nez et à la poupe). `WreckPlan.apply` écrit les feux après tous les autres blocs : le feu vérifie à la pose le bloc dessous (`FireBlock#onPlace`), et sur une dalle de plancher pas encore remplacée par son combustible il disparaissait. Ad Astra éteint pourtant tout feu et tout feu de camp en quelques secondes sur une planète sans air : `WreckFire.environmentTick` (écouteur d'`EnvironmentTickEvent`) épargne un feu qui brûle sur du combustible tant qu'il est jeune, puis l'éteint avec une chance sur quatre à chaque fois qu'Ad Astra le retrouve vieux (les autres repartent à zéro : quelques minutes en tout), et un feu de camp allumé sur la paille ou sur du combustible avec une chance sur 24 par passage. **Cette exemption ne vaut que dans la zone de l'épave** : le carré de 72 blocs de demi-côté autour du point d'impact (`WreckFire.ZONE_RADIUS`, lu dans `PlanetState`, monde principal seulement ; un monde sans épave n'épargne rien). Hors de la zone, la règle d'Ad Astra s'applique : tout feu s'éteint, même sur du netherrack ou du magma, et tout feu de camp aussi.

**Intérieur.** Les deux tronçons ne sont plus des tubes vides (`WreckInterior`). Tronçon avant, du bout arraché vers le nez : la salle des capsules (le poste de VESTA, la capsule du joueur, trois capsules vides par flanc, intactes ou brisées), jusqu'à quatre cabines derrière des cloisons blanches à plinthe orange (une porte chacune, lit, caisse, table, lampe au-dessus de la porte, allumée une fois sur deux), un salon avec ses tables et ses sièges (certains renversés) et le comptoir de la cuisine, le poste de pilotage (deux sièges, pupitre aux écrans éteints, radio d'Ad Astra). Tronçon arrière, de la poupe vers le bout arraché : la salle des machines (piliers de fer marqués, générateur, compresseur, câbles au pied des murs), la soute (conteneurs 2 x 2 x 1 ou 2, caisses, tonneaux de butin, filet de barres déchiré). Partout : câbles et lampes mortes pendus au plafond, débris au sol. Les barils de butin passent de sept à dix selon le monde (les trois tables existantes : cuisine, soute, laboratoire). L'allée centrale (1,9 bloc de part et d'autre de l'axe) ne reçoit que des choses qu'on enjambe, et rien ne remplace un bloc déjà planifié. L'espace praticable est celui du pont : au-delà de 3,8 blocs de l'axe la coque se courbe, le mobilier des flancs (jusqu'à 4,6 blocs) s'appuie donc sur la peau de la coque (`skinFloor`). Au démarrage du serveur la ligne `Meridian interior` donne ce qui a été posé (capsules, couchettes, tables, sièges, pupitre, machines, conteneurs). Contrôle sur les vrais blocs : `tools/ship/walk_wreck.py` (parcours simulé depuis la case de réveil jusqu'à la sortie, chaque baril et le pied du dôme ; feux à moins de 6 blocs de la case de réveil, feux sur la case de réveil et ses 8 voisines, distance des feux au chemin le plus court (sans tenir compte du feu), parcours qui garde une case libre autour de chaque feu ; comptes ; coupes en plan en PNG, dont une coupe agrandie autour de la case de réveil avec les feux marqués).

**Le module se détache.** Pendant la chute, au tick 166 de la cinématique (la même seconde 8,3 que l'explosion `boom_b` de `tools/crash/sequence.json`, donc aucun son de plus), le dôme de secours quitte le ventre du vaisseau (flash et gerbe d'étincelles), tombe seul, ouvre trois parachutes au tick 190 et se pose, rétrofusées allumées, sur le vrai dôme au tick 332, avant l'impact du vaisseau (tick 360). Le dôme n'existe pas encore : le module arrive sur un terrain nu, le serveur écrit le dôme à son toucher (voir plus haut) et le module disparaît 4 ticks plus tard. Le dessin est côté client (`IntroCinematic`, `CrashShipRenderer`) ; le serveur envoie seulement la position du dôme dans `IntroNetwork.Start`. Le roulis du vaisseau ne dépasse pas 0,75 degré par tick (34 degrés au plus, ondulation comprise), il arrive à plat sur le ventre. La caméra se place du côté opposé au dôme pour voir en même temps le vaisseau entier et la séparation.

**Une seule fois.** Le monde est marqué (`PlanetState`) dès le premier démarrage, que l'épave ait été construite ou non. Elle n'est jamais reconstruite, et n'est jamais ajoutée à un monde déjà joué (le temps de jeu doit être à 0).

**Butin.** Six barils, chacun avec une table de butin : cuisine `gscore:chests/meridian_galley` (deux barils : rations, algues séchées, pain, pommes de terre cuites, biscuits), soute `gscore:chests/meridian_cargo` (deux barils : ferraille, ficelle, silex, charbon, verre, parfois du blindage), laboratoire `gscore:chests/meridian_lab` (un baril : spores de spiruline, pousses de chêne, os, flacons, et toujours un seau), et le coffre du module `gscore:chests/meridian_locker` (garanti, toujours le même : casque, combinaison (pleine, 1000 unités d'oxygène), pantalon et bottes spatiaux d'Ad Astra, et 2 pousses de chêne ; le baril est dans le dôme). Aucun lingot de fer, aucun outil. Ces quantités complètent la caisse d'amorçage de la première quête sans la doubler.

Les tables nomment les objets du pack (espace `gscore`, comme le mod) seulement dans de petites tables `gscore:chests/parts/*`, chargées sous la condition NeoForge `neoforge:item_exists`. Sans le pack, ces tables n'existent pas et les tables principales les tirent à vide, sans erreur ni message. Un `minecraft:item` dont l'id n'existe pas ferait au contraire rejeter toute la table avec une erreur : c'est pourquoi le mod ne le fait jamais. Quand le pack n'a pas `gscore:hull_plating` pour les blocs, le mod le détecte au chargement et se replie sur le béton blanc.

Dans le pack, Lootr transforme ces barils en barils Lootr au chargement du chunk (butin séparé par joueur). Les tables restent celles du mod.

Sur un serveur dédié, le réglage `spawn-protection` de `server.properties` (16 par défaut) empêche les joueurs qui ne sont pas opérateurs de casser et de poser des blocs autour du point d'apparition, donc dans l'épave. Le mettre à 0.

## L'oxygène d'Ysora

Le jalon 9 appuie la survie sur le système d'oxygène d'**Ad Astra** (dépendance requise, `compileOnly` à la compilation depuis CurseMaven). Le mod ne code ni jauge, ni générateur, ni combinaison : il se branche sur ceux d'Ad Astra.

**Air irrespirable.** Le pack surcharge `data/ad_astra/planets/earth.json` (datapack KubeJS) avec `"oxygen": false` : le monde principal est sans air, gravité et température inchangées. Hors d'une bulle de distributeur et sans combinaison complète pleine d'oxygène, le mod remplace la règle d'Ad Astra (barre de bulles vidée d'un coup, puis 2 points de vie par seconde) par une **réserve de souffle** (voir « Le manque d'air »).

**Respirabilité par palier** (`OxygenRules`, dans le monde principal seulement, réglable dans `gscore-oxygen-server.toml`) :

| Cas | Respire ? |
|---|---|
| Dans la bulle d'un distributeur, ou combinaison complète avec de l'oxygène | oui (Ad Astra décide d'abord) |
| Palier 1 (Atmosphère) ou plus, dans un biome `gscore:terraformed_*` | oui |
| Palier 2 (Hydrosphère) ou plus | oui, partout |
| Faune sauvage (animaux apparus d'eux-mêmes, et toute créature qui n'est ni joueur, ni villageois, ni apprivoisée, ni tenue en laisse, ni d'élevage) | oui, partout |
| Joueurs, villageois (`AbstractVillager`), animaux apprivoisés (`TamableAnimal.isTame`, `AbstractHorse.isTamed`), créatures en laisse, animaux nés d'un élevage, poulets de l'espace de noms `chickens` ou de l'étiquette `gscore:livestock` | suivent la règle du joueur |

Les animaux sont marqués par une pièce jointe de données `gscore:origin` : sauvage (apparition naturelle, génération de chunk, structure, générateur) ou élevé (`BabyEntitySpawnEvent`, reproduction). Un animal sans marque (œuf d'apparition, commande, œuf de poule) est traité comme un animal d'élevage. La règle est branchée sur `AdAstraEvents.EntityOxygenEvent`.

**Mixin.** Une fois l'air respirable, Ad Astra continuerait de détruire feuilles, herbe et cultures à l'air libre, de bloquer l'apparition des animaux et de refuser torches et pousses. `AdAstraOxygenApiMixin` fait suivre au palier les réponses `OxygenApi.hasOxygen(Level)` et `hasOxygen(Level, BlockPos)` (même règle que ci-dessus). Sans effet hors du monde principal.

**Collecteur d'oxygène** (`gscore:oxygen_collector`). Compte les blocs de l'étiquette `#minecraft:leaves` (persistants ou non) dans un cube de 5 blocs de rayon (11 x 11 x 11), toutes les secondes. Il consomme 2 FE par tick quand il produit, et fait `0,025 mB x feuilles` de `ad_astra:oxygen` par tick : 0 feuille, 0 oxygène ; 40 feuilles, 1 mB par tick, ce que boit un distributeur dont la bulle fait moins de 1500 blocs. Réservoir interne de 2000 mB, tampon d'énergie de 2000 FE, il pousse jusqu'à 200 mB par tick dans tout voisin qui accepte l'oxygène (distributeur, chargeur, réservoir, tuyau). Clic droit : ouvre l'écran (feuilles vues, débit, réservoir, énergie). Sortie comparateur : remplissage du réservoir. Un chêne adulte bien feuillu donne 50 à 55 feuilles dans le cube.

**Récolteur stellaire** (`gscore:stellar_harvester`) et **Éclat d'étoile** (`gscore:stellar_shard`). Le récolteur contient un éclat (clic droit avec lui pour le charger, ou dans la fente de l'écran ; accroupi et clic droit à main nue pour le retirer, ou casser le bloc). Il alimente en FE, sans câble, toute machine qui accepte de l'énergie dans un cube de 4 blocs de rayon, jusqu'à 200 FE par tick en tout, et un câble d'un autre mod peut aussi en tirer. Il ne brûle que ce que les machines prennent. La barre de durabilité de l'éclat est l'énergie restante (2 800 000 FE au départ). À zéro, l'éclat devient un `gscore:dead_star_shard` (sans explosion). Pas de recette pour un éclat neuf au palier 0 : un dans l'épave, un en récompense de quête. Sortie comparateur : charge restante.

**Recette eau vers oxygène.** Ad Astra fait de l'oxygène avec de l'eau (`oxygen_loading`). Le pack la surcharge (`data/ad_astra/recipe/oxygen_loading/oxygen_from_oxygen_loading_water.json`) avec la condition `{"type": "gscore:stage_at_least", "stage": 2}` : elle n'existe qu'à partir de l'Hydrosphère, et l'arbre est la vraie source avant. La recette oxygène vers oxygène reste. Les données sont lues au chargement : quand le palier franchit un seuil demandé par une condition chargée (de 1 à 2, ou de 2 à 1, par exemple), le serveur recharge ses données tout seul (comme `/reload`, une ligne dans le journal), et une fois au démarrage d'un monde déjà au dessus d'un seuil.

**Module de secours** (voir « L'épave de la Méridienne »). Dôme de verre de 1773 cases d'air (limite du distributeur : 6000 ; mesuré : bulle de 1771 cases, portes fermées). Le distributeur d'Ad Astra exige un espace clos (`FloodFill3D.TEST_FULL_SEAL`) : une porte ordinaire, une barre de fer ou une clôture fuit, seule une porte coulissante d'Ad Astra ferme (fermée). Le sas a donc deux `ad_astra:iron_sliding_door` de 3 x 3 : la porte intérieure scelle la coque, l'extérieure retient l'air du sas quand la première s'ouvre.

**Le manque d'air** (alerte de VESTA). Les dégâts d'Ad Astra tombent une fois par seconde (`OxygenApiImpl.entityTick`). Un mixin (`AdAstraOxygenApiMixin`) les remplace sans toucher au reste d'Ad Astra (exemptions, combinaisons, bulles) :

- **Réserve de souffle** : 20 s par défaut (`reserveSeconds`). Elle baisse d'une seconde par passage d'Ad Astra sans air, et remonte en 4 s (`refillSeconds`) dès que l'air revient.
- **Étouffement** : réserve à zéro, dégâts de la source `ad_astra:oxygen` qui montent : 1 PV, puis +1 toutes les 5 s, au plus 4 PV par seconde. Mesuré : mort de 20 PV en environ 32 s après la réserve.
- **HUD** (client, `client.hud.VestaAlertHud`) : pas de jauge permanente. Sous la moitié de la réserve, une bannière blanche et orange tombe en haut de l'écran avec le compte à rebours, les bords de l'écran se voilent de brouillard, et les bulles vanilla restent cachées (elles sont pour l'eau). Avec une combinaison d'Ad Astra, la bannière suit aussi son réservoir (sous la moitié) avec la bouteille d'Ad Astra dessinée depuis ses propres sprites (`ad_astra:overlay/oxygen_tank_empty`, `ad_astra:textures/gui/sprites/overlay/oxygen_tank.png`) : rien n'est copié.
- **Sons** : souffle court qui s'accélère sous la moitié, halètement sous le quart, bip de VESTA, vraie suffocation, grande inspiration au retour de l'air. Sources dans `docs/credits-sons.md`, fichiers produits par `python tools/gen_oxygen_sounds.py`.
- **État** : pièce jointe `gscore:breath` synchronisée vers le joueur lui-même et enregistrée avec lui. `/gscore oxygen breath <cibles>` l'affiche.
- Coupe-circuit : `[breath] enabled = false` rend la règle d'Ad Astra telle quelle.

**Chiffres mesurés** (serveur de test, 20 ticks par seconde, chunks chargés de force) :

- Le distributeur de l'ancienne serre de l'épave (bulle de 1078 cases) tirait 21 FE par tick, le chargeur intégré environ 1,2 et le collecteur 2 quand il produit : le récolteur brûlait **23 FE par tick** en régime établi (deux fenêtres de 2420 ticks : 55 660 et 55 900 FE). Le dôme agrandi (bulle de 1771 cases mesurée, version 0.10.2) tire plus : le distributeur prend cases / 50 FE par tick (environ 35), d'où un récolteur à **environ 39 FE par tick** (`rate` du récolteur lu sur le serveur de test). La consommation d'oxygène reste de 1 mB par tick (palier de 1500 à 2999 cases).
- Avec l'ancien dôme (23 FE par tick), un éclat de 1 720 000 FE mourait après environ 73 000 ticks, soit 3,04 jours de jeu (une heure réelle). Le dôme agrandi tire environ 39 FE par tick : l'éclat neuf passe donc à 2 800 000 FE (réglable, `shardTotalEnergy`), soit environ 3 jours de jeu, en comptant le remplissage des tampons des machines (environ 50 000 FE, une fois). La bulle tient pendant tout ce temps, nuits comprises (rien ne dépend de l'heure), et s'éteint avec l'éclat.
- Arbre coupé (toutes les feuilles retirées d'un coup) : le collecteur voit 0 feuille et la bulle tient encore entre 6 700 et 9 000 ticks (5,6 à 7,5 minutes) sur les réserves (deux réservoirs de 3000 mB dans le distributeur, 2000 mB dans le collecteur), puis s'éteint. Si le joueur ne coupe que les troncs, les feuilles disparaissent à leur rythme vanilla. Sur le serveur de test sans joueur, les feuilles de distance 7 ne sont pas tombées en 23 000 ticks : à vérifier avec un vrai joueur.

**Alarme de zone d'air** (VESTA, côté base). Une zone est la pièce qu'un distributeur d'oxygène d'Ad Astra remplit. Un mixin (`OxygenDistributorMixin`) donne chaque distributeur à `oxygen.AirZones` une fois par seconde (au bout de son propre tick), qui garde un état par zone, avec trois alertes :

- **Fuite d'air** (rouge) : la pièce inondée par le distributeur atteint la limite de blocs d'Ad Astra (6000 par défaut, `maxDistributionBlocks`). Une pièce close est bien plus petite (le dôme : 1773 cases) : l'air sort par une porte ouverte ou une brèche (c'est aussi la condition où Ad Astra lance son tourbillon d'air). Elle se lève au plus 5 s après l'ouverture (Ad Astra recalcule la pièce toutes les 100 ticks) et s'éteint de même après la fermeture.
- **Oxygène épuisé** (rouge) : le distributeur a distribué de l'air puis s'est arrêté (plus d'oxygène dans son réservoir, plus d'énergie, ou coupé) : la pièce est redevenue sans air.
- **Oxygène bas** (orange) : le réservoir de distribution perd de l'oxygène (la production ne couvre pas la consommation) et, à ce rythme, serait vide dans moins de `alarm.lowSeconds` (120 s par défaut, retombe quand l'autonomie dépasse 1,5 fois ce seuil). Un réservoir qui tient (un collecteur qui suit) ne la lève jamais. Elle regarde le dernier tampon, celui du distributeur (2 réservoirs de 3000 mB, 1 mB par tick pour une bulle de moins de 1500 blocs, soit 150 s) : un grand stock en amont retarde l'alerte jusqu'à ce qu'il soit vide.

Les joueurs sont comparés une fois par seconde à la pièce que la zone avait quand elle tenait encore l'air (un cliché, puisqu'une zone sans air n'a plus de blocs) : celui qui y est reçoit l'alerte (la pire des zones). Rien n'est levé là où l'air est respirable de toute façon (palier de la planète, dôme de colonie, civilisation sûre), ni pour un distributeur qui n'a jamais tourné, qui est retiré ou dont le chunk est déchargé. L'air d'un dôme de colonie appartient à la structure, pas à une machine : pas de zone, pas d'alarme.

- **Lumières de la base** (ce sont elles qui clignotent, plus le contour de l'écran). Deux techniques ensemble, la même cadence (`oxygen.AlarmPulse`, lue dans le temps de jeu : 20 ticks en rouge, 48 en orange) :
  - **Bloc `gscore:alarm_lamp`** (Lampe d'alarme, gyrophare sur plaque, se pose sur toute face ; recette de l'ère 1 : 2 plaques de coque, verre de régolithe, 2 fer, redstone). Son `AlarmLampBlockEntity` (ticker serveur, rien à sauvegarder, pas de registre de lampes) demande toutes les 10 ticks à `AirZones.alertAround` l'alerte de la pièce où il se trouve (la lampe ou une des 6 cases voisines est dans le cliché de la pièce d'une zone), et pose l'état de bloc `mode` (idle, low, alert) et `lit` (moitié claire de la pulsation). Au repos : lentille sombre, pas de lumière. Fuite ou épuisé : rouge, lumière 15 puis 3 en alternance. Bas : orange, 13 puis 3. Vraie lumière de bloc, donc visible dans toute la pièce, sans joueur. `alarm.lampsBlink` = false : lumière fixe (serveurs sans clignotement). Posée par défaut : 4 lampes dans le dôme de secours (sous la coque, une par quart) et 2 sous les dômes de colonie (qui n'ont pas de zone d'air : elles y restent éteintes).
  - **Teinte de la lumière de la pièce, côté client** (`client.hud.AlarmLight` + `mixin.LightTextureMixin`) : tant que le joueur est dans une alerte, la table de lumière du jeu (la `LightTexture`, 16 x 16) est modifiée juste avant son envoi à la carte graphique et gonfle avec la même pulsation (un peu plus sombre dans la moitié sombre). Deux effets par pixel : ce qui est éclairé est teinté (vert et bleu baissent, la lumière blanche devient rouge ou orange) et une lumière rouge (ou orange) est ajoutée par-dessus, si bien qu'un coin sombre de la pièce rougeoie au sommet de la pulsation et retombe au noir en bas : toute la pièce clignote, avec ou sans lampes, dans toute base à distributeur. L'alarme personnelle (le joueur manque d'air) ne la coupe plus. Coupée par « Flashs d'alarme ». Le journal du client note `[GS-ALARM] room light tinted` et `back to normal` à chaque début et fin. Sodium, ImmediatelyFast et Iris sans pack de shaders lisent la même table (vérifié dans leurs jars : aucun ne touche à `LightTexture`). Avec un pack de shaders Iris, la table n'est plus fiable : un voile rouge (ou orange) très léger, 22 % au plus, couvre l'image avec la même pulsation (`AlarmLight.renderWash`).
  - **Écran d'oxygène** (`gscore:oxygen_screen`, voir plus bas) : le même rythme sur un écran mural.
- **Client** (`client.hud.AirAlarmHud`, paquet `air_alarm` envoyé seulement au changement d'état) : sirène de vaisseau sci-fi en boucle (`oxygen.zone_alarm`, une unité de 1,1 s rejouée à chaque pulsation, voir `tools/gen_zone_alarm_sounds.py`) ou trois bips doux (`oxygen.zone_warning`) répétés à chaque pulsation tant que l'alerte dure et coupés dès qu'elle finit, et une ligne de texte fixe sous la bannière de VESTA. L'ancienne lueur sur les bords de l'écran n'apparaît plus que si « Contour d'alarme » est coché (désactivé par défaut). Si l'alarme personnelle (`OxygenAlarmHud`, le joueur manque d'air lui-même) est levée, elle parle seule : l'alarme de zone ne garde que sa ligne de texte.
- **Écran d'oxygène** (`gscore:oxygen_screen`, « Écran d'oxygène » ; recette de l'ère 1 : 3 plaques de coque, verre de régolithe, 2 fer, 2 redstone, cuivre). Un écran mural plat (boîtier sombre, cadre laiton, bord cyan, vitre de 14 x 10 pixels) qui montre l'air de la pièce où il se trouve : l'oxygène qui reste dans le réservoir du distributeur de la zone, en pourcentage, une jauge de 10 cases et un mot (`OK`, `BAS`, `FUITE`, `VIDE`, `HORS ZONE`). Vert quand tout va bien ; orange quand l'oxygène baisse (alerte bas) ; rouge en cas de fuite ou de réserve vide, avec les mêmes 20 ticks de pulsation que les lampes et la lumière de la pièce (dans la moitié claire, la vitre se remplit de la couleur et les chiffres pâlissent ; dans la moitié sombre, vitre sombre et chiffres colorés). Il se pose sur un mur (les 4 orientations, le mur derrière doit être plein) ; visé sur le sol ou le plafond il prend le mur que le joueur regarde. Comme les lampes, il n'a besoin ni de joueur ni de câble : `OxygenScreenBlockEntity` (ticker serveur, une lecture toutes les 10 ticks via `AirZones.readingAround`, envoi au client seulement quand elle change, sauvée avec le bloc) et `client.hud.OxygenScreenRenderer` (rendu de bloc dynamique : le modèle JSON n'est que le boîtier, le rendu dessine les chiffres, la jauge et le clignotement avec le temps de jeu, texte et carrés en pleine luminosité). « Flashs d'alarme » coupé : la moitié sombre, fixe. La zone vient de la même source que les lampes (la pièce qui contient l'écran ou une des 6 cases autour) : `HORS ZONE` hors de toute pièce de distributeur. Lumière de bloc 5. Posé par défaut dans le dôme de secours (sur le blindage blanc du mur derrière les machines, à hauteur d'yeux, face au centre du dôme : `WreckBuilder.oxygenScreen`).
- **Voix** : VESTA dit `zone_leak`, `zone_low` ou `zone_out` (FR et EN, la voix de Nicolas, même filtre que les autres répliques) une fois au début de l'alerte, puis la répète toutes les `alarm.reminderSeconds` (90 s) tant qu'elle dure, jamais en boucle ; un temps d'attente de 45 s par réplique évite le bavardage si l'état clignote.
- **Réglages** : serveur, `gscore-oxygen-server.toml` section `alarm` (`enabled`, `lowSeconds`, `reminderSeconds`, `lampsBlink`). Client, dans Options > Musique et sons : « Flashs d'alarme » (coupe la teinte clignotante de la lumière et le contour, aussi la lueur de l'alarme personnelle, pour les joueurs sensibles ; le son et le texte restent ; les lampes sont des blocs du monde et continuent), « Contour d'alarme » (rend la lueur des bords de l'écran, désactivé par défaut) et « Alarme d'air » (coupe le son). `ClientConfig.ALARM_VIGNETTE` coupe toujours la lueur de l'alarme personnelle.
- **Test** : `/gscore oxygen zones` (une ligne `[GS-ZONES]` par zone : état, blocs inondés sur limite, taille de la pièce gardée, réservoir, perte par seconde, raison ; puis un joueur par alerte), `/gscore oxygen zones at <x y z>` (l'alerte que recevrait quelqu'un qui se tient là), `/gscore oxygen zones leave <mB>` (vide le réservoir de chaque distributeur surveillé jusqu'à ce montant), `/gscore oxygen dome doors [close | breach]` (ouvre ou ferme les deux portes du sas ; `breach` dégage aussi le terrain devant la porte extérieure : sur un relief où elle donne sur la roche, deux portes ouvertes ne fuient pas, la pièce inondée reste à 1807 cases). `/gscore oxygen screens [rayon]` (les écrans d'oxygène autour de l'appelant : orientation, ce que le bloc affiche, ce que disent les zones, ligne `[GS-SCREENS]` chacun). `/gscore oxygen lamps [rayon]` (les lampes d'alarme autour de l'appelant : orientation, `mode`, `lit`, lumière, alerte entendue, une ligne `[GS-LAMPS]` chacune). Chaque changement d'état d'une zone ou d'un joueur est dans le journal (`[GS-ALARM]`).

Ce qui exige un vrai joueur : voir et entendre l'alerte (bannière, brouillard, bouteille de la combinaison, sons), la combinaison portée (seuls `/gscore oxygen entity`, `/gscore oxygen breath` et les points de vie observés ont été vérifiés), l'ouverture animée des portes coulissantes et l'aspect du dôme.

## Le Gardien du Cratère

Le premier boss propre au pack. Son **Cœur de Gardien** est une exigence du palier 4 (le pack l'ajoute au Cœur de Genèse), et la Balise se fabrique avec une recette du pack.

### Pour les joueurs

**L'invoquer.** Poser la Balise du Cratère en terrain dégagé et faire un clic droit dessus. Il faut :
1. la planète au palier 3 ou plus ;
2. l'overworld, et le ciel ouvert au dessus de la Balise ;
3. une arène libre : aucun bloc gênant dans un rayon de 12 blocs, sur 5 blocs de haut au dessus de la Balise (herbes et fleurs ne comptent pas) ;
4. aucun autre Gardien en vie à proximité.

Si quelque chose manque, le chat le dit ligne par ligne et rien n'est dépensé. Sinon, la Balise s'allume : pendant 5 secondes, sons, colonne de lumière, cercle de lumière au bord de l'arène et colonnes de lumière à l'emplacement des piliers. Puis elle est consommée et le Gardien se dresse. Casser la Balise pendant ce temps annule tout. Si l'arène n'est plus libre à la dernière seconde, la Balise s'éteint sans être consommée.

**Le combat.** Il a environ 400 points de vie (200 coeurs), de l'armure, ne recule pas, ne disparaît jamais et ne sort pas de l'arène : à plus de 24 blocs de la Balise il revient, et s'il est coincé il est téléporté au centre. Une barre de boss s'affiche. Chaque attaque est annoncée par des particules au sol, un son et une animation.

| Phase | Vie | Ce qui se passe |
|---|---|---|
| 1 : la carapace | 100 à 66 % | Quatre piliers de régolithe sont dressés autour de l'arène. Tant qu'ils tiennent, le Gardien ne prend que 20 % des dégâts. **Chaque pilier brisé retire un quart de la carapace** (4 piliers : 20 %, 3 : 40 %, 2 : 60 %, 1 : 80 %, 0 : 100 %), avec un message et un son. Un pilier se brise à la pioche ou à l'explosif ; casser un seul de ses blocs fait s'effondrer toute la colonne. La barre de boss indique les piliers qui restent. Attaques : **frappe au sol** (cercle orange de 5 blocs pendant 1 seconde, puis dégâts et recul) et **jet de blocs** (les blocs éclatent à l'arrivée et laissent du régolithe friable qui disparaît seul au bout de quelques secondes). |
| 2 : la tempête locale | 66 à 33 % | **Éclairs** : des cercles de lumière cyan se posent sous les joueurs, la foudre tombe 1,5 seconde plus tard, il faut sortir du cercle. **Impulsion de cécité** : un anneau qui s'étend sur 14 blocs, cécité de 2,5 secondes. **Échos éteints** : 2 à 4 zombies (husks) surgissent quand il en reste peu. Ils disparaissent tous à sa mort. |
| 3 : la rage | sous 33 % | Il est plus rapide. **Charge** : une ligne orange au sol pendant 1,25 seconde, puis il fonce droit devant lui sur 16 blocs et frappe tout ce qu'il touche. Il garde la frappe au sol, les jets (trois blocs à la fois) et les éclairs. **Il régénère 1 point de vie par seconde tant qu'il touche du régolithe** (`gscore:regolith` ou `gscore:regolith_stone`). |

Un seul coup ne peut pas faire sauter une phase : la vie s'arrête au seuil de la phase en cours. Les phases ne reculent pas, même s'il se soigne.

**Préparer l'arène (phase 3).** Le sol d'Ysora est du régolithe : sans préparation, le Gardien se soigne en continu. Avant l'invocation, convertir le sol de l'arène (un pylône de terraformation au palier 1 ou plus transforme le régolithe en terre ou en herbe), ou, pendant le combat, l'attirer hors du régolithe. Les piliers et les blocs de jet ne comptent pas comme régolithe.

**Plusieurs joueurs.** Le Gardien gagne 50 % de points de vie de base par joueur au delà du premier présent dans l'arène (réglable). La vie est calculée à l'invocation, et augmentée (jamais réduite) si d'autres joueurs rejoignent le combat.

**Butin et progrès.** À sa mort il lâche toujours 1 Cœur de Gardien (table `gscore:entities/crater_guardian`), de l'expérience, et accorde le progrès `gscore:boss/crater_guardian` à tous les joueurs dans un rayon de 64 blocs (FTB Quests et KubeJS le lisent comme n'importe quel progrès).

### Pour les développeurs

- Entité `gscore:crater_guardian` (GeckoLib : `geo/entity/crater_guardian.geo.json`, `animations/entity/crater_guardian.animation.json` avec idle, walk, slam, throw, charge, cast et death, texture 64x64 et couche lumineuse `crater_guardian_glowing.png`). Chaque attaque est un objectif (`GuardianGoals`) : annonce, impact, récupération, délai de rechargement propre.
- Les piliers sont des colonnes de 4 blocs `gscore:regolith_pillar`. Le boss les surveille toutes les 5 ticks, garde leurs positions dans ses données et les piliers brisés dans un masque de bits.
- Serviteurs : des `minecraft:husk` nommés « Écho éteint », marqués par le tag `gscore_echo:<uuid du boss>`.
- `gscore:crumbling_regolith` : bloc sans butin qui se retire seul 4 à 7 secondes après sa pose (tick programmé).
- Tag de blocs `gscore:regolith_ground` : le sol qui soigne le boss en phase 3 (régolithe et pierre de régolithe), remplaçable par un datapack.
- Le journal du serveur trace le combat : éveil, piliers brisés, passages de phase, mort.

## Le Moteur Stellaire

L'étoile d'Ysora faiblit. Le Moteur Stellaire est la grande machine qui la rallume, et son dernier anneau ouvre la voie vers le Cœur du Silence. Il ne se pose qu'à partir du palier 6 (`minStage`), dans l'overworld, et il n'y en a qu'un par planète : la position est mémorisée avec l'état de la planète, comme celle du Cœur de Genèse. Une pose refusée se casse une tick plus tard et lâche son objet.

**La structure.** Le noyau (`gscore:stellar_engine_core`) est le bloc maître. Il est validé en code, à partir de ce schéma (le noyau est en C, les distances sont en blocs) :

| Partie | Forme |
|---|---|
| Socle | 9 x 9 de `gscore:stellar_casing`, un bloc sous le noyau (le noyau repose sur le bloc du milieu) |
| Pilastres | une colonne de 2 `gscore:stellar_casing` à chacun des quatre coins du contour de 7 x 7, du socle jusqu'à l'anneau 1 |
| Anneau n | le contour de 7 x 7 (24 blocs) de `gscore:stellar_ring`, à 1 + n blocs au dessus du noyau : l'anneau 1 à +2, l'anneau 5 à +6 |
| Faille | les 3 blocs au dessus du noyau, à laisser libres |

Les anneaux flottent l'un sur l'autre, donc le noyau reste accessible de tous les côtés et on se tient dessus pour entrer dans la Faille.

**Activer un anneau.** Seul l'anneau suivant compte : un anneau n'est pris en compte que si le précédent est activé, et que son contour est complet. Le noyau reçoit les objets de l'anneau par clic droit, par tuyau ou par câble, et l'énergie (FE) comme le Cœur de Genèse. Quand tout est livré et que l'anneau est construit, un compte à rebours démarre ; à la fin, tout est consommé et l'anneau s'allume. Les exigences viennent des fichiers `data/<ns>/gscore/stellar_ring/<n>.json` (même format que `genesis_stage`, avec `ring` de 1 à 5 à la place de `stage`). Celles du mod sont des valeurs provisoires en objets vanilla, le pack les remplace.

Clic droit main vide : le nombre d'anneaux en marche, le prochain anneau, les blocs de structure qui manquent (avec la position du premier), les objets et l'énergie qui manquent, ou le compte à rebours. Comparateur : de 0 à 15 selon les anneaux activés et le compte à rebours en cours, 15 une fois les cinq allumés.

**Les anneaux déjà activés sont gardés** dans l'état de la planète. Si un bloc de la structure disparaît, ou si la planète repasse sous le palier 6, les anneaux concernés s'éteignent et leurs effets s'arrêtent, mais rien n'est à livrer à nouveau : réparer suffit. Casser le noyau efface la Faille et libère l'emplacement.

**Les cinq effets.** Chacun est réel, a besoin de son anneau en marche et se désactive dans la configuration.

| Anneau | Effet |
|---|---|
| 1 | rayon maximum de tous les pylônes de terraformation multiplié par 1,5 |
| 2 | les pylônes font deux fois plus d'opérations par seconde et dépensent moitié moins d'énergie par opération |
| 3 | **Aube stellaire** : le cycle jour/nuit avance deux fois moins vite pendant le jour (le jour dure deux fois plus longtemps), et les cultures (tag `minecraft:crops`) des biomes terraformés poussent plus vite (ticks aléatoires supplémentaires près des joueurs et dans les chunks en forceload) |
| 4 | le noyau produit 100 000 FE par tick et l'offre à chacune de ses faces (les blocs voisins qui acceptent de l'énergie se remplissent seuls ; câbles et tuyaux peuvent aussi en tirer, un tampon garde 20 ticks de production) |
| 5 | **la Faille** : un portail `gscore:rift_portal` s'ouvre au dessus du noyau et mène à `gscore:silence`. Les joueurs passent après une seconde, les mobs et objets seulement si `teleportEntities` |

Les fluides ne servent à rien ici : les exigences sont des objets et de l'énergie.

## Le Silence

La dimension `gscore:silence` est dans les données du mod : un type de dimension sans ciel ni lumière (heure fixée à la nuit, effets sombres du Manteau), le biome `gscore:silence` (aucune apparition naturelle) et un générateur plat vide.

**L'arène.** Elle est construite en code, une seule fois, à la première arrivée (par la Faille, ou par n'importe quel autre moyen : téléportation, commande) ; `/gscore silence build` la répare. Elle est toujours la même :

- une plateforme circulaire de rayon 32 en `gscore:silent_stone`, dont le dessous se rétrécit en cône ;
- des motifs `gscore:silent_glyph` (pierre gravée d'un cyan éteint, très faible lumière) : un anneau autour de l'autel, un anneau en tirets, le bord et quatre rayons ;
- huit piliers de 12 blocs de haut à 22 blocs du centre, coiffés de glyphes ;
- au centre, l'autel `gscore:silence_altar` sur un socle de glyphes ;
- au sud, une arche de retour : deux montants, un linteau et la surface de la Faille (`gscore:rift_portal`), qui ramène à côté du noyau du Moteur, ou au point d'apparition de la planète s'il n'y a plus de Moteur. On arrive 5 blocs devant l'arche, face à l'autel.

Quatre des huit piliers (un sur deux) portent au sommet une **Lanterne stellaire** (`gscore:stellar_lantern`), éteinte au départ : elles servent à la phase 1 du combat.

Les blocs de la dimension sont incassables en survie (comme la bedrock) : l'arène est un combat de boss.

**Pour les développeurs.** `SilenceArena.altarPos(server)` donne la position de l'autel (`0, 65, 0` dans la dimension `SilenceArena.DIMENSION`), `SilenceArena.arrivalPos()` le point d'arrivée, `SilenceArena.ensureBuilt(level)` et `SilenceArena.build(level)` construisent (ou réparent) l'arène, lanternes comprises. Le boss final est invoqué depuis l'autel, voir la section suivante.

**Progrès.** `gscore:endgame/stellar_ring_1` à `stellar_ring_5` suivent les anneaux activés (accordés aux joueurs connectés et à la connexion, retirés si le nombre d'anneaux baisse, comme les progrès de palier) et `gscore:endgame/silence` est accordé à l'entrée dans la dimension.

## Le Cœur du Silence

Le boss final du pack. Le vaincre rallume l'étoile d'Ysora, ce qui clôt l'histoire, et le combat se rejoue ensuite à volonté.

### Pour les joueurs

**L'invoquer.** Dans l'arène du Silence, clic droit sur l'autel avec l'**offrande** (par défaut une étoile du Nether, le pack met la Synthèse). Une offrande est consommée à chaque invocation (pas en créatif). Pendant 10 secondes : l'autel boit l'offrande, la lumière s'éteint (effet d'obscurité, sons de battement qui s'accélère, spirale d'ombre vers l'autel), puis le Cœur apparaît. Un seul combat à la fois : pendant un combat ou une mise en scène, l'autel répond qu'il est occupé.

**Le Cœur.** Un cœur sombre de 4 blocs qui flotte au dessus de l'autel, avec trois anneaux qui tournent autour de lui. Il a 1500 points de vie (750 coeurs) au niveau 0, **+60 % par joueur de plus dans l'arène** (calculé à l'invocation, augmenté si d'autres joueurs arrivent), il ne quitte pas l'arène, ne disparaît pas, et ne craint ni les chutes, ni le feu, ni les perles d'Ender. Le jeu plafonne la jauge de vie d'une entité à 1024 : au dessus, la jauge reste à 1024 et les dégâts reçus sont réduits en proportion (la vie effective reste celle de la configuration, et `/gscore silence status` l'affiche). Une barre de boss indique la phase. Un seul coup ne peut pas faire sauter une phase.

| Phase | Vie | Ce qui se passe |
|---|---|---|
| 1 : Éclipse | 100 à 70 % | Les 4 lanternes des piliers sont éteintes. **Le Cœur est invulnérable tant qu'au moins une est éteinte** (un message dans la barre d'action le rappelle à qui le frappe). Pour allumer une lanterne, un joueur reste **8 secondes** dans son cercle de 3 blocs au sol (la barre d'action donne le pourcentage ; plusieurs joueurs dans le même cercle n'accélèrent pas : il faut se répartir ; seul dans l'arène, il ne faut que **4 secondes**). Une lanterne allumée **tient 30 secondes** : le Cœur la réteint ensuite, sauf si les quatre sont allumées en même temps, auquel cas elles restent allumées et le Cœur est à nu jusqu'à la fin de la phase. Attaque : des **orbes d'ombre** lents à tête chercheuse, qu'un coup (ou une flèche) détruit sans dégâts. |
| 2 : Gravité | 70 à 35 % | Les lanternes se consument. **Attraction** vers le centre (2,5 secondes d'avertissement, un anneau de particules qui se resserre, 3 secondes de traction, puis une explosion autour du Cœur). **Rayons** qui balaient l'arène : une ligne de particules rouges apparaît 1,5 seconde avant, puis les rayons tournent et blessent au contact (ils sont à hauteur de cheville : un saut passe au dessus). **Chute de fragments de vide** : des cercles rouges se posent au sol, l'impact tombe 1,8 seconde plus tard. Il garde les orbes. |
| 3 : Implosion | sous 35 % | Le bord de l'arène **s'effondre anneau par anneau** (6 anneaux de 3 blocs, un toutes les 12 secondes, chacun clignote 3 secondes avant de tomber ; la plateforme finit au rayon 14, les piliers gardent leur colonne). **Deux ombres** apparaissent : des copies affaiblies d'un joueur (même peau, même nom, même armure et même arme), qui reviennent par deux 30 secondes après la mort des deux. Il attaque plus vite (délais réduits de 40 %). Tous les blocs de l'arène sont **remis en place à la fin du combat, à sa victoire comme à l'abandon**. |

**Tomber dans le vide** (sous la plateforme) renvoie au point d'arrivée avec 10 points de dégâts, sans jamais tuer : il reste au moins un demi coeur.

**Abandon.** Si aucun joueur vivant n'est dans l'arène pendant **60 secondes**, le Cœur disparaît, l'arène est réparée et **l'offrande est perdue**.

**Victoire.**
- Le Cœur lâche toujours 1 **Cœur d'étoile** (`gscore:star_heart`, objet épique) et de l'expérience.
- Tous les joueurs de l'arène reçoivent le progrès `gscore:endgame/ending` (FTB Quests et KubeJS le lisent comme n'importe quel progrès).
- La planète retient `starRekindled` : **l'étoile est rallumée pour toujours**. Les tempêtes solaires ne reviennent plus, même si le palier est baissé à la main (réglable), et **la croissance des cultures de l'anneau 3 du Moteur Stellaire est doublée** (réglable : la croissance en plus que donne l'anneau est multipliée par 2).
- À la première victoire, **VESTA conclut l'histoire** devant tout le serveur : sept lignes, trois secondes d'écart (l'étoile rallumée, la flotte qui peut descendre, ce que deviennent les Échos). Les victoires suivantes n'envoient qu'une ligne.

**Après la fin.** Une nouvelle offrande relance le combat, plus dur : le **niveau du Silence** monte de 1 à chaque victoire, et chaque niveau ajoute **25 % de vie et de dégâts** au combat suivant (réglable). À partir de la deuxième victoire, le Cœur lâche aussi un **Trophée du Silence** (`gscore:silence_trophy`), bloc décoratif. Le niveau est mémorisé avec la planète et se lit avec `/gscore silence level`.

### Pour les développeurs

- Entité `gscore:silence_heart` (GeckoLib : `geo/entity/silence_heart.geo.json`, `animations/entity/silence_heart.animation.json` avec idle, cast et death, texture 64x64 et couche lumineuse `silence_heart_glowing.png`). Le combat est conduit par `SilenceHeart.customServerAiStep` (phases, lanternes, attaques, effondrement, abandon) ; `SilenceFight` tient la mise en scène de l'autel (dans l'état de la planète, un redémarrage ne la perd pas), le chargement forcé des 25 chunks de l'arène pendant le combat (le combat se termine même sans joueur) et la vérification qu'un combat marqué en cours a toujours son Cœur ; `SilenceVictory` applique la victoire.
- Autres entités : `gscore:shadow_orb` (orbe, détruit par un coup) et `gscore:silence_shadow` (ombre, copie un joueur).
- Les lanternes sont des blocs `gscore:stellar_lantern` (propriété `lit`), posés sur les piliers par `SilenceArena.build` et remis à leur place à l'invocation si elles manquent. `SilenceArena.collapseBand(level, anneau)` retire un anneau, `SilenceArena.build(level)` répare tout.
- L'état de la planète garde `starRekindled`, le niveau du Silence, les ticks de mise en scène restants et le drapeau « combat en cours ».
- Le journal du serveur trace le combat : éveil, lanternes allumées et éteintes, passages de phase, attaques, anneaux effondrés avec leur nombre de blocs, réparation de l'arène, chute dans le vide, mort, abandon.
- Butin : table `gscore:entities/silence_heart` (un Cœur d'étoile) ; le trophée est ajouté par le code après la première victoire.

## Les Archives des Architectes

Les Architectes ont laissé des archives sous le régolithe. Elles se trouvent dans des ruines à demi enterrées, gardées par une épreuve. Les fragments qu'on y trouve se décodent dans un Décodeur, et chaque décodage apprend une recherche : le pack peut verrouiller des recettes derrière.

### Les ruines

**Où.** Structure `ysora:architect_ruin`, dans les biomes de l'étiquette `ysora:has_architect_ruin` (par défaut les cinq biomes `gscore:*` d'Ysora, déclarés comme optionnels : sans le pack, aucune ruine n'apparaît). Espacement `random_spread` de 48 régions de chunks (une ruine tous les 768 blocs environ), séparation de 24, à l'étape `surface_structures` (`data/ysora/worldgen/structure_set/architect_ruins.json`). La salle est creusée de trois blocs sous la surface la plus basse des alentours : la moitié basse est dans le sol, le toit et le haut des murs dépassent. Tout est calculé en code (`RuinLayout`) à partir de la graine du monde et de la position : la même ruine donne toujours le même ordre et les mêmes fissures, et une limite de chunk ne change rien. `locate structure ysora:architect_ruin` la trouve.

**La salle.** 17 x 17 blocs en `gscore:silent_stone` et `gscore:silent_glyph` (incassables en survie, comme l'arène du Silence), quatre piliers, quatre lanternes d'âme, un toit éboulé par endroits, de la poussière de régolithe qui a coulé par l'entrée. L'entrée est au sud (avant rotation), au bout d'une rampe de pierre pavée de régolithe qui monte à la surface. Elle est tournée au hasard de 0, 90, 180 ou 270 degrés.

**L'épreuve.**
1. Un lutrin au milieu de la salle porte un livre signé. Page 1 : les quatre sceaux (cercle, triangle, croix, vague). Page 2 : l'ordre dans lequel les réveiller. Le livre est écrit avec des clés de traduction : chaque joueur le lit dans sa langue (français ou anglais, `book.gscore.ruin.*`).
2. Quatre `gscore:archive_glyph` sont gravés dans les murs est et ouest, chacun avec un des quatre symboles. L'ordre et la place des symboles changent d'une ruine à l'autre.
3. Un clic droit sur un glyphe le réveille. Dans le bon ordre, il s'allume. Cliquer deux fois de suite le glyphe qui vient de s'allumer ne fait rien.
4. **Une erreur** éteint tous les glyphes, remet l'épreuve à zéro et réveille 2 à 4 **Échos de pierre** autour de la dalle centrale (config `guardsMin`, `guardsMax`, pas plus de `guardsAroundLimit` en vie dans les 24 blocs).
5. **Le quatrième bon glyphe** allume les quatre pour de bon, retire les deux blocs gravés de la porte de la chambre, et change en poussière les Échos encore debout (`guardsCrumbleOnSolve`).
6. La dalle au centre du sol (`gscore:archive_core`) garde l'état : ordre, avancée, résolue ou non. Il est enregistré avec le chunk, donc **la ruine se souvient qu'elle est résolue** après un redémarrage. Clic droit sur la dalle : elle dit où en est l'épreuve.

**Les Échos de pierre.** Des zombies momifiés (`minecraft:husk`) renommés « Écho de pierre » (`entity.gscore.stone_echo`), 40 points de vie (`guardHealth`), résistants au recul, épée de pierre, casque de fer, plastron de fer ou de mailles. Ils ne lâchent pas leur équipement, portent l'étiquette `gscore_ruin_guard`, et ne disparaissent pas tout seuls. En difficulté paisible, les monstres ne vivent pas : pas d'Échos.

**La chambre.** Au fond de la salle, derrière un mur scellé (la porte fait deux blocs de haut) : un coffre de butin (`gscore:chests/architect_ruin`) et un `gscore:archive_terminal`.
- **Butin** : de 1 à 3 `gscore:architect_fragment` (dans la table `gscore:chests/parts/architect_fragment`, chargée seulement si l'objet existe, comme au jalon 3 : sans le pack elle est vide, sans erreur), 1 à 3 objets rares (diamant, émeraude, éclat d'écho, éclat d'améthyste, perle d'Ender, pomme dorée, fiole d'expérience, lapis) et du régolithe. Lootr le sépare par joueur.
- **Terminal** : un clic droit rejoue un Écho, un texte de lore traduit (`echo.gscore.0` à `8`, neuf textes). Le texte dépend de la position du terminal, deux ruines proches ne disent pas la même chose.

### Le Décodeur

`gscore:decoder` : un emplacement d'entrée, un emplacement de sortie, un tampon de FE (`energyCapacity`, `maxReceive`). Clic droit avec un objet à décoder : il va dans l'entrée. Clic droit main vide : ouvre l'écran (entrée, sortie, progression, énergie, dernière recherche obtenue). Tuyaux et trémies : l'entrée accepte les objets décodables (fente 0), la sortie se vide (fente 1) ; l'énergie se reçoit de tous les côtés.

**L'opérateur** est le dernier joueur qui a posé le Décodeur ou fait un clic droit dessus : c'est lui qui apprend la recherche (et son équipe avec lui, voir plus bas). Sans opérateur, le Décodeur attend.

Le décodage tire l'énergie régulièrement sur toute sa durée, puis consomme l'entrée, enseigne la recherche, rend les sorties (un objet qui ne rentre pas dans la fente de sortie tombe devant le bloc) et envoie un message à l'opérateur. **Si l'opérateur n'a plus rien à apprendre, rien n'est consommé** : le Décodeur attend.

Les décodages sont en datapack, `data/<ns>/gscore/decoding/<nom>.json` :

| Clé | Rôle |
|---|---|
| `input` | objet (`gscore:architect_fragment`) ou étiquette d'objets (`#ns:tag`), jamais résolu au chargement : un objet d'un mod absent ne casse rien |
| `count` | objets consommés par décodage, 1 par défaut |
| `energy` | FE pour tout le décodage, 20000 par défaut |
| `duration` | ticks, 200 par défaut |
| `research` | `random` (par défaut) : une recherche que l'opérateur ne connaît pas, dont le palier est atteint et dont les prérequis sont connus. Ou l'id d'une recherche précise |
| `outputs` | objets rendus (`item`, `count`) ; ceux qui n'existent pas sont ignorés |

Défaut du mod (`data/gscore/gscore/decoding/architect_fragment.json`) : `gscore:architect_fragment`, 20000 FE, 200 ticks, recherche au hasard, rend un `gscore:decoded_fragment` s'il existe. NBT du bloc (pour les tests avec `data merge block`) : `Input`, `Output` (objets), `Energy` (FE), `Progress` (ticks), `Operator` (UUID).

### Les recherches

Une recherche est un fichier `data/<ns>/gscore/research/<chemin>.json`, d'id `<ns>:<chemin>` :

```json
{ "min_stage": 3, "requires": ["gscore:resonance_basics"] }
```

`min_stage` (0 à 6, 0 par défaut) : palier de la planète à partir duquel le Décodeur peut la tirer. `requires` : recherches à connaître avant. Tout le reste se déduit de l'id, un pack écrit donc quatre choses par recherche :

| Quoi | Où |
|---|---|
| définition | `data/<ns>/gscore/research/<chemin>.json` |
| titre et description | lang : `research.<ns>.<chemin>.title` et `.description` (le `/` du chemin devient `.`) |
| progrès | `data/<ns>/advancement/research/<chemin>.json`, critère `known` (déclencheur `minecraft:impossible`). **Le pack doit l'écrire** : un mod ne peut pas ajouter un progrès à l'exécution. Sans lui, la recherche marche, mais FTB Quests et KubeJS ne peuvent pas la lire (`/gscore research list` le signale) |
| objets verrouillés | étiquette d'objets `data/<ns>/tags/item/requires_research/<chemin>.json` |

`python tools/gen_research.py` écrit ces quatre choses pour les six recherches du mod (`gscore:resonance_basics`, `architect_alloys`, `mantle_engineering`, `stellar_navigation`, `void_mechanics`, `stellar_synthesis`) et sert de modèle. Les progrès forment un arbre dans l'onglet « Recherches » (racine `gscore:research/root`, chaque recherche sous son premier prérequis). **Les six étiquettes du mod sont vides** : tant que le pack ne les remplit pas, rien n'est verrouillé.

**Qui connaît quoi.** Une recherche apprise est rangée sous la portée du joueur : son équipe FTB Teams s'il y en a une et si `shareInTeam` est vrai (une équipe de joueur seul a pour id celui du joueur), son propre id sinon. Un joueur connaît ce que sa portée connaît plus ce qu'il a appris lui-même. Quitter une équipe fait perdre ce que l'équipe seule avait appris. FTB Teams est lu par réflexion : il n'est pas requis, et un échec de lecture ne fait que repasser en recherche par joueur. Les données sont dans `data/gscore_research.dat` du monde principal. Chaque recherche connue accorde le progrès `<ns>:research/<chemin>` à tous les membres en ligne (et aux autres à la connexion), et il est retiré si la recherche est retirée.

**Le verrou d'artisanat.** Un objet de l'étiquette `<ns>:requires_research/<chemin>` ne peut pas être fabriqué tant que le joueur ne connaît pas la recherche `<ns>:<chemin>`. Un objet qui est dans plusieurs étiquettes demande toutes les recherches. La grille remplace, côté serveur, la fente de résultat vanilla (`ResultSlot`) par une fente qui montre un résultat vide, refuse le clic, le clic majuscule et les touches numériques, et dit au joueur (barre d'action) de quelle recherche il manque. Rien n'est modifié côté client, aucun mixin.

| Couvert | Non couvert |
|---|---|
| table d'artisanat, grille 2 x 2 de l'inventaire, et tout menu qui réutilise la fente de résultat vanilla exacte (`ResultSlot`) comme une table d'artisanat portable | les machines des autres mods (Create, Mekanism, Thermal, etc.), leurs recettes ne passent pas par cette fente |
| les recettes d'artisanat de tout mod, du moment qu'elles sortent par cette fente | le Crafter (bloc vanilla et automatique), les mods d'artisanat automatique, le tailleur de pierre, la table de forge, l'enclume, le four, la table de tissage |
| clic, clic majuscule, touche numérique | les objets donnés par commande, trouvés dans un coffre ou échangés : le verrou ne regarde que la fabrication |

Pour verrouiller ailleurs, le pack garde ses scripts KubeJS : il peut lire le même progrès (`advancement`) pour ses recettes de machines. Le verrou se coupe avec `craftLock = false`.

### Pour les développeurs

- Code dans `fr.galacticscience.gscore.archive` : `RuinLayout` (la salle), `ArchitectRuinStructure` et `ArchitectRuinPiece` (la structure, enregistrée dans `ModStructures`), `ArchiveCoreBlockEntity` (l'épreuve), `ArchiveGlyphBlock`, `ArchiveTerminalBlock`, `RuinGuards`, `DecoderBlock` et `DecoderBlockEntity`, `DecodingRegistry`, `ResearchRegistry`, `ResearchData`, `ResearchApi`, `TeamBridge`, `CraftingLock` et `LockedResultSlot`.
- `ResearchApi` (thread serveur, par identifiant de joueur : fonctionne pour un joueur hors ligne) : `known`, `isKnown`, `grant`, `revoke`, `canLearn`, `learnable`, `missingFor(serveur, joueur, objet)`.
- Les textures, modèles et états de blocs sont écrits par `python tools/gen_archive_textures.py` (Pillow requis). Les six recherches d'exemple, leurs progrès et leurs étiquettes par `python tools/gen_research.py`.
- Un glyphe ou un terminal posé à la main fonctionne sans ruine : le glyphe dort (« Ce glyphe est éteint »), le terminal parle.

## Civilisations souterraines

Type de structure `gscore:civilization` (`fr.galacticscience.gscore.civilization`) : un gabarit NBT (`data/ysora/structure/civilisations/*.nbt`, généré par `tools/worldgen/gen_civilisations.py`) enterré entre `min_y` et `max_y`, plus un puits d'accès à échelle jusqu'à la surface (`ShaftPiece`). Les marqueurs DATA des gabarits créent les monstres, les marchands, le boss et les pupitres (`CivilizationMobs`).

- Air : les structures de l'étiquette `ysora:breathable` sont respirables dans leurs salles, leur puits et la partie close de leur entrée (`OxygenRules.inBreathableStructure`), sans machine ni énergie, jamais dans le terrain autour. Les autres suivent la règle de la planète.
- Boss : `gscore:vault_warden`, un husk géant en armure avec barre de boss, pulsation de pierre, réveil des Échos à 66 % et 33 %, fureur sous 33 %. Il lâche 2 à 3 fragments d'Architecte.
- Espacement et biomes : `worldgen/structure_set/civ_*.json` et l'étiquette de biomes `ysora:has_civilization`.
- Pour tester : `place structure ysora:<id> <x y z>` (après un `forceload add`), `locate structure ysora:<id>`, `gscore oxygen at <x y z>`. `/place structure ysora:domed_colony` marche aussi près de l'origine (les limites de distance et de relief ne valent que pour la génération naturelle).

**Zone sans danger autour du départ.** Aucune structure, de ce mod ou d'un autre (donjons, forteresses, caveaux et leurs boss, Warden du Caveau compris), ne commence à moins de `[spawnZone] radius` blocs (256 par défaut, 0 pour couper) du point d'apparition du monde, de la case de réveil, du point d'impact ou du dôme de secours, sauf celles de l'étiquette `ysora:allowed_near_spawn` (abri, poste, colonie, portails en ruine, ruines de sentier ; l'étiquette se complète par datapack). Les villages (étiquette `ysora:villages_near_spawn` : `#minecraft:village`, qui contient les villages vanilla, Repurposed Structures et Oh The Biomes We've Gone, plus le village des marais de ce dernier, le village de friche de NuclearCraft et le village lunarien d'Ad Astra) sont autorisés dans la zone, mais aucun ne commence à moins de `[spawnZone] villageMinDistance` blocs (50 par défaut) des mêmes centres : pas collé au site d'atterrissage. Même mesure que le rayon (chunk de départ). Les villages hostiles (`dungeons_arise:bandit_village`, `dungeons_arise:mushroom_village` : spawners de bandits et de brutes de piglin) et les campements restent refusés dans les 256 blocs ; l'étiquette se complète par datapack. Le point d'apparition suit `/setworldspawn`. 256 blocs = 16 chunks, plus que les chunks chargés à la création du monde (environ 176 blocs) et que la distance de simulation. Un mixin (`ChunkGeneratorMixin`) refuse le départ de la structure dans `ChunkGenerator.tryGenerateStructure`, ce que le générateur sait déjà faire : un jeu de plusieurs structures retombe sur la suivante, et `locate` ne voit rien là. Le test porte sur le chunk où la structure commence, une très grande structure née dehors peut déborder. Un monde qui n'est pas encore initialisé (son premier chunk est généré pendant la recherche du spawn) refuse tout ce qui n'est pas autorisé. Ni `/place structure` ni ce qui existe déjà dans un monde n'est touché. À l'arrêt du serveur, le journal dit `[GS-SPAWNZONE] N structure starts refused around the spawn: id=n ...`.

## L'écran titre

Tout est dans le mod, sans pack de ressources à part ni FancyMenu.

- **Ressources** (`assets/minecraft/...`, elles remplacent celles de Minecraft) : logo `textures/gui/title/minecraft.png`, plaque `edition.png`, panorama `background/panorama_0..5.png` (0 avant, 1 droite, 2 arrière, 3 gauche, 4 haut, 5 bas), boutons `textures/gui/sprites/widget/button*.png` (ils valent pour tous les écrans du jeu), phrases jaunes `texts/splashes.txt` (30 lignes, en anglais seulement : Minecraft n'a qu'un fichier de phrases non traduit). Le `pack.png` du mod et son logo (`logo.png`, `logoFile`) sont l'emblème.
- **Code client** (`client/TitleScreenClient`, jamais chargé par un serveur dédié) : après la construction de l'écran titre, « Solo » devient « Commencer l'aventure » et « Multijoueur » « Rejoindre une colonie » (clés `gscore.title.*` en français et en anglais, les libellés de Minecraft ne changent pas ailleurs), Mods remonte d'un cran, un bouton « Site web » prend la place (ouvre https://nicolabcraft.xyz par l'écran de confirmation de lien de Minecraft), et Realms devient une icône de 20x20 à droite du bouton d'accessibilité, avec l'infobulle « Realms ».
- Les boutons sont trouvés par leur clé de traduction, jamais par rang : le bouton ajouté par un autre mod reste où il est. Si le bouton « Solo » est introuvable (écran remplacé par un autre mod), rien n'est touché.
- Réglage client `gscore-client.toml` : `[titleScreen] customButtons = false` rend les boutons et libellés de Minecraft. Le logo, le panorama et les textures de boutons restent ceux du mod.
- Le logo est généré par `python tools/identite/generer_identite.py` (`--ligne1`, `--ligne2`, `--edition` pour changer le texte). Il écrit dans `docs/identite/` (PNG et SVG de source pour la page CurseForge et le README) ; il reste à copier les PNG dans les ressources du mod (liste dans l'en-tête du script).

## API pour les autres mods et KubeJS

Classe `fr.galacticscience.gscore.api.GenesisApi` :

| Méthode | Rôle |
|---|---|
| `getStage(MinecraftServer)` | palier courant, de 0 à 6 (thread serveur) |
| `setStage(MinecraftServer, int)` | change le palier, annonce, accorde ou retire les progrès, poste l'événement. `IllegalArgumentException` hors de 0 à 6 |
| `isSolarStorm(MinecraftServer)` | vrai pendant une tempête solaire |
| `getStageUnsafe()` | palier depuis n'importe quel thread (génération des chunks) |

Événement `GenesisStageChangedEvent` sur `NeoForge.EVENT_BUS` : `getOldStage()`, `getNewStage()`, `getServer()`. Non annulable.

`GenesisStage` donne les bornes (`MIN`, `MAX`), les identifiants (`id`) et les noms traduits (`displayName`).

## Datapacks

| Chemin | Contenu |
|---|---|
| `data/<ns>/gscore/genesis_stage/<nom>.json` | exigence d'un palier : `stage` (1 à 6), `items` (liste de `ingredient` et `count`), `energy` (FE), `duration` (ticks de séquence). Les paliers du mod sont dans `data/gscore/gscore/genesis_stage/` et un pack les remplace en réutilisant le même chemin |
| `data/gscore/tags/block/terraformable.json` | blocs de surface que les pylônes convertissent |
| `data/gscore/tags/entity_type/needs_biosphere.json` | animaux absents avant le palier 3 |
| `data/gscore/tags/entity_type/livestock.json` | types d'entités toujours traités comme des animaux d'élevage pour l'oxygène (vide par défaut ; l'espace de noms `chickens` l'est déjà) |
| condition `gscore:stage_at_least` | `{"type": "gscore:stage_at_least", "stage": 2}` dans `neoforge:conditions` de toute donnée rechargeable : vraie à partir de ce palier (le serveur recharge ses données au franchissement) |
| `data/gscore/tags/item/gate_attunement/<destination>.json` | objets d'accord d'une Porte : `the_end`, `twilight_forest`, `the_nether` |
| `data/gscore/loot_table/chests/meridian_*.json` | tables de butin de l'épave (dont `meridian_locker`, le coffre du module de secours), et `chests/parts/*.json` pour les objets du pack (conditionnées par `neoforge:item_exists`) |
| `data/ysora/worldgen/biome/terraformed_*.json` | les trois biomes écrits par les pylônes |
| `data/gscore/advancement/genesis/` | progrès des paliers |
| `data/gscore/advancement/boss/crater_guardian.json` | progrès accordé à la mort du Gardien du Cratère |
| `data/gscore/loot_table/entities/crater_guardian.json` | butin du Gardien (un Cœur de Gardien) |
| `data/gscore/tags/block/regolith_ground.json` | sol qui soigne le Gardien en phase 3 |
| `data/<ns>/gscore/stellar_ring/<n>.json` | exigence d'un anneau du Moteur Stellaire : `ring` (1 à 5), `items` (liste de `ingredient` et `count`), `energy` (FE), `duration` (ticks de compte à rebours). Ceux du mod sont dans `data/gscore/gscore/stellar_ring/`, un pack les remplace en réutilisant le même chemin |
| `data/gscore/dimension_type/silence.json`, `data/gscore/dimension/silence.json`, `data/ysora/worldgen/biome/silence.json` | la dimension du Silence |
| `data/gscore/advancement/endgame/` | progrès des anneaux, de l'entrée dans le Silence et de la fin (`ending`, accordé à la victoire sur le Cœur du Silence) |
| `data/gscore/loot_table/entities/silence_heart.json` | butin du Cœur du Silence (un Cœur d'étoile) |
| `data/ysora/worldgen/structure/architect_ruin.json`, `structure_set/architect_ruins.json`, `data/gscore/tags/worldgen/biome/has_architect_ruin.json` | les ruines : biomes (étiquette, entrées optionnelles), espacement (48) et séparation (24) |
| `data/gscore/loot_table/chests/architect_ruin.json`, `chests/parts/architect_fragment.json` | butin du coffre des ruines, et ses fragments (condition `neoforge:item_exists`) |
| `data/<ns>/gscore/decoding/<nom>.json` | un décodage : `input`, `count`, `energy`, `duration`, `research`, `outputs` (voir « Le Décodeur ») |
| `data/<ns>/gscore/research/<chemin>.json` | une recherche : `min_stage`, `requires` (voir « Les recherches ») |
| `data/<ns>/tags/item/requires_research/<chemin>.json` | les objets qu'on ne fabrique pas sans la recherche `<ns>:<chemin>` (vides par défaut) |
| `data/<ns>/advancement/research/<chemin>.json` | le progrès accordé quand la recherche est connue (critère `known`) |

## Configuration

Fichier serveur `serverconfig/gscore-server.toml` du monde (copie par défaut dans `defaultconfigs/`).

Section `[effects]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `noRainBeforeHydrosphere` | `true` | pas de pluie avant le palier 2 |
| `bucketEvaporation` | `true` | l'eau d'un seau vidé s'évapore avant le palier 2 |
| `noAnimalsBeforeBiosphere` | `true` | pas d'apparition naturelle des animaux du tag avant le palier 3 |
| `solarStorms` | `true` | tempêtes solaires avant le palier 4 |
| `solarStormAverageIntervalMinutes` | `30` | délai moyen entre deux tempêtes, 1 à 1440 |

Section `[pylon]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `energyCapacity` | `50000` | taille du tampon FE d'un pylône |
| `energyPerOperation` | `100` | FE par opération qui change quelque chose, 0 pour des pylônes gratuits |
| `operationIntervalTicks` | `20` | ticks entre deux opérations, 1 à 1200 |
| `operationsPerRadius` | `10` | opérations pour gagner un bloc de rayon |
| `maxRadiusPerStage` | `[16, 24, 32, 48, 64, 96]` | rayon maximum aux paliers 1 à 6 |
| `forestPromotionChance` | `0.25` | chance qu'une colonne de prairie revisitée passe en forêt (palier 3 et plus) |

Fichier serveur `serverconfig/gscore-gate-server.toml` (Portes des Architectes), section `[gate]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `minStage` | `5` | palier pour ouvrir une Porte vers le Vide ou Sylve, 1 à 6 |
| `netherMinStage` | `3` | palier pour ouvrir une Porte vers le Manteau |
| `energyPerActivation` | `1000000` | FE que le contrôleur doit contenir et qui sont consommés, 0 pour gratuit |
| `keyItem` | `""` | id d'objet de la clé consommée dans l'inventaire du joueur (le pack met `gscore:gate_key`), vide pour aucune. Un id qui ne correspond à aucun objet garde les Portes fermées |
| `openSeconds` | `60` | durée d'ouverture, 0 pour rester ouverte jusqu'à fermeture à la main ou cadre brisé. Les Portes de retour ne se ferment jamais |
| `teleportEntities` | `false` | laisse passer mobs et objets au sol, les joueurs passent toujours |
| `returnGateSearchRadius` | `64` | une arrivée ne construit de Porte de retour que s'il n'y en a pas déjà une dans ce rayon (horizontal) |

Fichier serveur `serverconfig/gscore-engine-server.toml` (Moteur Stellaire). Chaque effet se coupe avec `enabled` de sa section, sans toucher aux autres.

| Section et clé | Défaut | Rôle |
|---|---|---|
| `[engine]` `minStage` | `6` | palier pour poser le Moteur et le faire marcher, 1 à 6 |
| `[ring1]` `enabled` | `true` | effet de l'anneau 1 |
| `[ring1]` `pylonRadiusMultiplier` | `1.5` | facteur sur le rayon maximum des pylônes, 1 à 4 |
| `[ring2]` `enabled` | `true` | effet de l'anneau 2 |
| `[ring2]` `pylonSpeedMultiplier` | `2.0` | facteur sur le nombre d'opérations par seconde d'un pylône, 1 à 8 |
| `[ring2]` `pylonEnergyCostMultiplier` | `0.5` | facteur sur les FE par opération, 0 à 1 |
| `[ring3]` `enabled` | `true` | jour plus long (overworld) |
| `[ring3]` `dayLengthMultiplier` | `2.0` | le cycle avance autant de fois moins vite pendant le jour, 1 à 10 |
| `[ring3]` `fasterCrops` | `true` | cultures plus rapides dans les biomes terraformés |
| `[ring3]` `cropGrowthBonus` | `1.0` | ticks aléatoires en plus, en part du rythme normal (1.0 : deux fois plus vite), 0 à 10 |
| `[ring3]` `cropRadiusChunks` | `4` | chunks autour de chaque joueur où les cultures ont le bonus, 1 à 8 |
| `[ring4]` `enabled` | `true` | production d'énergie |
| `[ring4]` `energyPerTick` | `100000` | FE produits par tick, 0 à 100 000 000 |
| `[ring5]` `enabled` | `true` | ouvre la Faille |
| `[ring5]` `teleportEntities` | `false` | laisse passer mobs et objets au sol, les joueurs passent toujours |

Fichier serveur `serverconfig/gscore-silence-server.toml` (Cœur du Silence).

| Section et clé | Défaut | Rôle |
|---|---|---|
| `[silence_heart]` `offeringItem` | `minecraft:nether_star` | id de l'objet que l'autel demande, un par invocation (le pack met `gscore:synthesis_core`). Un id inconnu laisse l'autel muet |
| `[silence_heart]` `ritualSeconds` | `10` | durée de la mise en scène entre l'offrande et l'apparition |
| `[silence_heart]` `abandonSeconds` | `60` | secondes sans joueur vivant dans l'arène avant que le Cœur disparaisse (offrande perdue) |
| `[silence_heart]` `health` | `1500.0` | points de vie effectifs pour un joueur au niveau 0 (jauge plafonnée à 1024, dégâts réduits au dessus) |
| `[silence_heart]` `extraPlayerHealth` | `0.6` | vie gagnée par joueur au delà du premier, en part de la vie de base |
| `[silence_heart]` `levelBonus` | `0.25` | vie et dégâts gagnés par niveau du Silence (+25 %) |
| `[phase1]` `relightSeconds` | `8` | secondes dans le cercle pour allumer une lanterne |
| `[phase1]` `soloRelightSeconds` | `4` | la même durée quand un seul joueur est dans l'arène |
| `[phase1]` `lanternHoldSeconds` | `30` | durée d'une lanterne allumée avant que le Cœur la réteigne (sauf si les quatre brûlent) |
| `[damage]` `orbDamage`, `pullDamage`, `beamDamage`, `fragmentDamage` | `14`, `18`, `12`, `14` | dégâts de chaque attaque au niveau 0 |
| `[phase3]` `collapseIntervalSeconds` | `12` | secondes entre deux effondrements de l'anneau de plateforme (4 à 120) |
| `[phase3]` `collapseBands` | `6` | nombre d'anneaux de 3 blocs qui s'effondrent, 0 à 8 |
| `[phase3]` `voidFallDamage` | `10.0` | dégâts d'une chute dans le vide (jamais mortels) |
| `[phase3]` `shadowHealth`, `shadowDamage` | `40.0`, `6.0` | vie et dégâts d'une ombre au niveau 0 |
| `[phase3]` `shadowRespawnSeconds` | `30` | délai avant deux nouvelles ombres quand les deux sont mortes, 0 pour une seule invocation |
| `[rekindled]` `stopSolarStorms` | `true` | plus aucune tempête solaire une fois l'étoile rallumée |
| `[rekindled]` `cropGrowthMultiplier` | `2.0` | facteur sur la croissance en plus de l'anneau 3 une fois l'étoile rallumée, 1.0 pour ne rien changer |

Section `[wreck]` (dans `gscore-server.toml`) :

| Clé | Défaut | Rôle |
|---|---|---|
| `enabled` | `true` | construit l'épave et fixe le point d'apparition à la création d'un monde. La commande `/gscore wreck place` marche dans tous les cas |

Section `[spawnZone]` (dans `gscore-server.toml`) :

| Clé | Défaut | Rôle |
|---|---|---|
| `radius` | `256` | rayon (0 à 2048) de la zone autour du départ où aucune structure n'est générée hors de l'étiquette `ysora:allowed_near_spawn`. 0 coupe la zone. Ne vaut que pour les chunks générés après le changement |
| `villageMinDistance` | `50` | distance minimale (0 à 2048) entre le départ d'un village (étiquette `ysora:villages_near_spawn`) et le point d'apparition, la case de réveil, le point d'impact ou le dôme. 0 : villages autorisés partout. Sans effet si `radius` vaut 0 |

Fichier serveur `serverconfig/gscore-boss-server.toml` (Gardien du Cratère), section `[crater_guardian]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `minStage` | `3` | palier pour utiliser une Balise, 1 à 6 |
| `warningSeconds` | `5` | secondes entre le clic et l'arrivée du Gardien |
| `arenaRadius` | `12` | rayon de l'arène qui doit être libre autour de la Balise (5 blocs de haut) |
| `leashRadius` | `24` | le Gardien ne s'éloigne jamais de plus de ce rayon de la Balise |
| `health` | `400.0` | points de vie pour un joueur |
| `armor` | `12.0` | points d'armure |
| `extraPlayerHealth` | `0.5` | vie gagnée par joueur au delà du premier, en part de la vie de base (0.5 : +50 %) |
| `shellDamageMultiplier` | `0.2` | part des dégâts subis en phase 1 quand les quatre piliers tiennent |
| `regenPerSecond` | `1.0` | vie régénérée par seconde en phase 3 sur du régolithe |
| `meleeDamage`, `slamDamage`, `throwDamage`, `lightningDamage`, `chargeDamage` | `12`, `16`, `9`, `14`, `20` | dégâts de chaque attaque |

### Archives des Architectes

Fichier serveur `gscore-archives-server.toml` (dans `serverconfig/` du monde, copie par défaut dans `defaultconfigs/`).

Section `[ruins]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `guardsMin` | `2` | Échos de pierre au moins, réveillés par une erreur |
| `guardsMax` | `4` | Échos de pierre au plus (jamais sous `guardsMin`) |
| `guardHealth` | `40.0` | points de vie d'un Écho |
| `guardsAroundLimit` | `8` | aucun nouvel Écho tant que ce nombre est en vie dans les 24 blocs |
| `guardsCrumbleOnSolve` | `true` | l'épreuve réussie change en poussière les Échos encore debout |

Section `[decoder]` : `energyCapacity` (`100000` FE), `maxReceive` (`5000` FE par tick).

Section `[research]` : `shareInTeam` (`true`) : avec FTB Teams, la recherche est connue de toute l'équipe ; `craftLock` (`true`) : `false` coupe entièrement le verrou d'artisanat.

La structure elle-même (espacement, biomes) se règle par datapack, pas par cette config.

### Oxygène

Fichier serveur `gscore-oxygen-server.toml` (au même endroit que les autres fichiers `gscore-*-server.toml`).

| Clé | Défaut | Rôle |
|---|---|---|
| `[air] stageEverywhere` | `2` | palier à partir duquel l'air est respirable partout dans le monde principal (7 coupe la règle) |
| `[air] stageTerraformed` | `1` | palier à partir duquel il l'est dans les biomes `gscore:terraformed_*` (7 coupe la règle) |
| `[air] wildlifeAdapted` | `true` | la faune sauvage respire partout ; `false` : elle suit la règle du joueur |
| `[collector] radius` | `5` | demi-côté du cube de feuilles vu par le collecteur |
| `[collector] oxygenPerLeafPerTick` | `0.025` | mB d'oxygène par feuille et par tick |
| `[collector] energyPerTick` | `2` | FE par tick en production |
| `[collector] tank` | `2000` | mB du réservoir interne |
| `[harvester] radius` | `4` | portée sans câble du récolteur stellaire |
| `[harvester] maxOutputPerTick` | `200` | FE par tick au plus, toutes machines ensemble |
| `[harvester] shardTotalEnergy` | `2800000` | FE d'un éclat neuf (environ 3 jours de jeu pour le dôme de l'épave) |
| `[breath] enabled` | `true` | `false` : retour à la règle d'Ad Astra (dégâts immédiats) |
| `[breath] reserveSeconds` | `20` | secondes de souffle sans air avant l'étouffement |
| `[breath] refillSeconds` | `4` | secondes pour refaire la réserve entière au retour de l'air |
| `[breath] damageStart` | `1.0` | PV par seconde au début de l'étouffement |
| `[breath] damageStepSeconds` | `5` | secondes entre deux paliers de dégâts |
| `[breath] damageStep` | `1.0` | PV de plus par palier |
| `[breath] damageMax` | `4.0` | PV par seconde au plus |

### Client

Fichier `gscore-client.toml` (dossier `config` du joueur, jamais créé par un serveur dédié).

| Clé | Défaut | Rôle |
|---|---|---|
| `[titleScreen] customButtons` | `true` | libellés d'aventure, bouton Site web et Realms en icône sur l'écran titre. `false` : boutons de Minecraft |
| `[intro] cinematic` | `true` | cinématique du crash à l'arrivée dans un nouveau monde |
| `[alarm] vignette` | `true` | lueur rouge au bord de l'écran quand l'air manque |
| `[blocks] blockAnimations` | `true` | ventilateur du Collecteur et cristal du Cœur animés |

Les réglages de son ne sont pas dans ce fichier, ni dans l'écran de configuration des mods : ils sont en bas de l'écran Options, Musique et sons de Minecraft (voix de VESTA, langue des voix, sous-titres des voix désactivés par défaut, alarme d'air), et gardés dans `config/gscore-sound.properties`.

Création de monde : seul l'onglet Jeu reste (nom, mode, difficulté, commandes), avec le champ de graine sous ses boutons. Les onglets Monde et Plus sont cachés, et l'avertissement « paramètres expérimentaux » reçoit oui tout seul.

## Commandes

Permission de niveau 2.

- `/gscore stage get` : affiche le palier.
- `/gscore gate attune <x y z> <the_end|twilight_forest|the_nether>` : ouvre la Porte comme un objet d'accord, sans l'objet ni la clé (palier, cadre, intérieur et énergie sont vérifiés).
- `/gscore gate close <x y z>` : referme la Porte.
- `/gscore stage set <0-6>` : fixe le palier. Vers le bas, les progrès au dessus du palier sont retirés à tous les joueurs, et à la connexion de ceux qui étaient absents.
- `/gscore guardian summon <x y z>` : fait ce que fait la Balise quand son compte à rebours se termine (piliers, vie selon les joueurs présents, barre de boss), tout de suite et sans les conditions. Refusée si un Gardien est déjà en vie à proximité. Pour tester.
- `/gscore engine build <x y z> [anneaux]` : pose le Moteur Stellaire complet (noyau, socle, pilastres et 0 à 5 anneaux, 5 par défaut) autour de la position du noyau, en dégageant le volume. Mêmes refus qu'une vraie pose (palier, overworld, un seul Moteur). Pour tester et pour les cartes.
- `/gscore engine ring set <0-5>` : fixe le nombre d'anneaux activés, comme s'ils avaient été livrés (les progrès suivent).
- `/gscore engine status` : anneaux activés et en marche, et ce que chaque effet vaut en ce moment (rayon et rythme des pylônes, jour, cultures, énergie, Faille).
- `/gscore silence build` : construit ou répare l'arène du Silence.
- `/gscore silence summon [ritual]` : invoque le Cœur tout de suite, sans offrande ni mise en scène ; avec `ritual`, joue la mise en scène de 10 secondes comme si l'offrande avait été faite. Refusée si un combat est en cours.
- `/gscore silence status` : combat en cours, niveau, étoile rallumée, et l'état du Cœur (vie, phase, lanternes, protection, anneaux effondrés, ombres).
- `/gscore silence level [set <n>]` : lit le niveau du Silence (et ce qu'il ajoute au prochain combat), ou le fixe.
- `/gscore silence lanterns <light|dark>` : allume toutes les lanternes, ou les éteint, comme si les joueurs l'avaient fait.
- `/gscore silence attack <orbs|pull|beams|fragments>` : lance une attaque du Cœur tout de suite, même sans joueur dans l'arène. Pour tester.
- `/gscore silence abort` : termine le combat sans victoire (ni butin, ni progrès) et répare l'arène.
- `/gscore oxygen at <x y z>` : si l'air est respirable à cet endroit selon Ad Astra (bulle, palier, biome), avec le palier et le biome. `/gscore oxygen entity <cibles>` : si chaque créature respire, si elle suit la règle du joueur et son marquage `gscore:origin` (0 inconnu, 1 sauvage, 2 élevé). `/gscore oxygen recipe <id>` : si une recette est chargée (vérifie la recette eau vers oxygène). `/gscore oxygen breath <cibles>` : réserve de souffle, étouffement, prochain dégât et points de vie. `/gscore oxygen zones [at <x y z> | leave <mB>]` : les zones d'air surveillées par l'alarme (voir « Alarme de zone d'air »). `/gscore oxygen lamps [rayon]` : les lampes d'alarme proches et leur état. `/gscore oxygen screens [rayon]` : les écrans d'oxygène proches, ce qu'ils affichent et ce que disent les zones. Pour tester.
- `/gscore wreck place [x y z]` : construit l'épave autour de la position du joueur ou donnée (la console doit donner une position), pour tester ou pour les cartes. Elle ne touche pas au point d'apparition du monde. À lancer sur un terrain nu : arbres et structures comptent comme sol.
- `/gscore wreck probe <x y z> [raw]` : test du départ d'un monde sur n'importe quel relief. Cherche le site près de `x y z` (sauf avec `raw`, qui bâtit à cet endroit), construit l'épave, vérifie la case de réveil, puis écrit une ligne `[GS-PROBE]` (site, biome, blocs sous les pieds, aux pieds et à la tête, ciel). Bâtit pour de vrai et n'enregistre rien dans l'état de la planète.
- `/gscore ruin place <x y z> [rotation 0 à 3]` : construit une ruine des Architectes dont `x y z` est le centre du sol de la salle (première case d'air au dessus du sol), tournée de 0, 90, 180 ou 270 degrés. Pour tester et pour les cartes.
- `/gscore ruin info <x y z>` : retrouve la dalle de la ruine à moins de 12 blocs (sur toute la hauteur) et affiche l'ordre des symboles, l'avancée, si elle est résolue, la position des glyphes (et leur symbole) et de la porte.
- `/gscore ruin press <x y z>` : active le glyphe à cette position comme un clic droit (la console n'est pas un joueur : pas de message à l'écran).
- `/gscore ruin solve <x y z>` : résout l'épreuve de la ruine proche.
- `/gscore research list` : les recherches définies (palier, prérequis, titre) et le nombre de celles qui n'ont pas de progrès. `/gscore research list <joueur>` : ce que ce joueur connaît et peut apprendre maintenant. `<joueur>` peut être un joueur hors ligne.
- `/gscore research grant|revoke <joueur> <id>` : accorde ou retire une recherche (à l'équipe s'il y en a une pour `grant`).
- `/gscore research crafttest <id>` : pour tester le verrou. Fabrique pour un faux joueur, dans une vraie table d'artisanat (4 planches de chêne, donc une table d'artisanat), d'abord sans la recherche, puis avec, et affiche ce que la fente de résultat montre et ce qu'un clic majuscule donne. L'étiquette de la recherche doit contenir `minecraft:crafting_table` pour que le test ait un sens.

## Construire le mod

Java 21, Gradle fourni (`gradlew`). GeckoLib est récupéré dans le dépôt Maven de GeckoLib (version `geckolib_version` de `gradle.properties`, la même que celle du pack) et déclaré dépendance requise dans `neoforge.mods.toml`. Ad Astra l'est de même (`adastra_version`), mais seulement en `compileOnly` depuis CurseMaven (`adastra_file_id` : le jar du pack, projet 635042). Le lancement `gradlew runServer` demande donc Ad Astra et ses bibliothèques dans le dossier `mods` du dossier d'exécution.

```
gradlew build
```

Le jar est dans `build/libs/gscore-<version>.jar`. Si le disque du projet manque de place, déplacer le dossier de build :

```
gradlew build -PbuildDirOverride=G:/dev-tmp/galactic/mod-build
```

puis copier le jar dans `companion-mod/build/libs/` : `python tools/packtool.py server` y prend les jars `gscore-*.jar` pour les mettre dans le serveur de test.

Les textures sont générées par `python tools/gen_textures.py` (Pillow requis), de façon déterministe. Celles des Portes (cadre, contrôleur, portail animé) le sont par `python tools/gen_gate_textures.py`.

Les textures, modèles et états de blocs de l'oxygène (collecteur, récolteur, éclats) sont écrits par `python tools/gen_oxygen_textures.py` (Pillow requis).

Les sons du manque d'air (`assets/gscore/sounds/oxygen/*.ogg`) sont produits par `python -P tools/gen_oxygen_sounds.py <dossier de travail>` (ffmpeg avec libvorbis et numpy requis, accès réseau pour les aperçus Freesound CC0). Sources et licences : `docs/credits-sons.md`.

Les textures du Moteur Stellaire et du Silence (dont la Faille animée) le sont par `python tools/gen_engine_textures.py`.

Les textures, modèles et états de blocs des Archives (glyphes, dalle, terminal, Décodeur) sont écrits par `python tools/gen_archive_textures.py` (Pillow requis). Les six recherches d'exemple (définition, progrès, étiquette vide, textes) par `python tools/gen_research.py`.

Le modèle, les animations et les textures du Cœur du Silence, de la lanterne, du trophée, du Cœur d'étoile et de l'orbe, leurs modèles et états de blocs, le butin et le progrès de fin sont générés par `python tools/gen_silence_heart.py` (Pillow requis), de façon déterministe.

Le modèle, les animations et les textures du Gardien, de la Balise, des piliers et du Cœur de Gardien sont générés par `python tools/gen_guardian.py` (Pillow requis), de façon déterministe : aucun fichier n'est téléchargé.

## Les écrans des machines

Quatre machines s'ouvrent par un clic droit (main vide, ou avec un objet que la machine ne prend pas) sur un écran à elles, au lieu des messages du chat. Le style est l'option A des maquettes, dans la grammaire d'Ad Astra : panneau graphite, afficheur vert suspendu au-dessus qui dit les chiffres clés (nom, valeur, état ; cyan pour le Cœur, la technologie des Architectes lue par un terminal humain), tube d'énergie bleu, voyant d'état dans l'afficheur. Textes en français et en anglais, police du jeu, infobulles sur chaque jauge.

| Machine | Écran |
|---|---|
| Récolteur stellaire | une fente d'éclat (seulement `gscore:stellar_shard`, un à la fois), un tube de production en FE par tick (sur le maximum configuré), le pourcentage d'énergie restante de l'éclat, et la durée restante en jours du jeu (heures sous un jour) au rythme actuel. Sans demande des machines : « aucune demande ». |
| Collecteur d'oxygène | aucune fente, un tube d'oxygène, un tube d'énergie, le débit en mB par seconde, les feuilles vues et l'état (en marche, aucune feuille, à l'arrêt, oxygène d'Ad Astra introuvable). |
| Décodeur | fente d'entrée (seulement ce qu'un décodage accepte), fente de sortie (rien n'y entre), flèche de progression, tube d'énergie, état, dernière recherche obtenue (gardée par le bloc). |
| Cœur de Genèse | trois onglets. **Palier** : les sept paliers, le palier actuel, ce que le suivant demande (objets livrés sur demandés, énergie, durée de la séquence) ; pendant la séquence, l'afficheur donne son avancement. **Effets** : pluie, eau du seau, animaux, tempêtes solaires, air respirable, portes, avec la valeur en vigueur (lue dans la configuration du serveur). **Soute** : les 36 emplacements du Cœur, qui n'acceptent que ce que le palier suivant demande, dans la quantité demandée, et ne rendent rien (le Cœur consomme tout à la séquence). Majuscule-clic dans l'inventaire y range ce qui manque. |

### Configuration des faces

Un onglet sur le bord gauche de l'écran (icône des six faces) ouvre une fenêtre de configuration, dans l'esprit de la configuration des côtés de Mekanism. La fenêtre se pose par-dessus la machine (156 x 140 pixels, centrée) ; ses commandes sont :

- **La croix du bloc** : une case de 22 pixels par face, dessus en haut, gauche, avant et droite au milieu, dessous en bas, arrière à côté du dessous. La couleur de la case est celle du mode, comme dans Mekanism : gris **fermée** (rien ne passe, aucune capacité), rouge **entrée**, bleu **sortie** (tuyaux et câbles peuvent prendre, et la machine éjecte seule), violet **les deux** (sans éjection automatique). Clic gauche : mode suivant ; clic droit : mode précédent ; Maj + clic : ferme la face. L'infobulle donne le nom de la face, son mode et le rappel des clics.
- **Les onglets à gauche de la fenêtre** : un par type de chose que la machine déplace (objets, fluides, énergie), en icônes (coffre, goutte, éclair).
- **Le bouton d'éjection automatique** (en haut à droite, seulement pour les objets et les fluides d'une machine qui peut éjecter) : actif par défaut, comme avant ; éteint, les faces en sortie restent ouvertes aux tuyaux mais la machine ne pousse plus rien d'elle-même. L'écran intérieur sous le titre dit « Éjection : oui » ou « Éjection : non ».
- **Le bouton de remise à zéro** (en bas à droite) : clic, ferme toutes les faces du type affiché ; Maj + clic, remet les réglages d'origine de la machine (modes par défaut et éjection active).
- Une légende des couleurs en bas de la fenêtre, limitée aux modes que la machine offre pour le type affiché. La croix de fermeture en haut à gauche, un nouveau clic sur l'onglet ou la touche Échap ferment la fenêtre.

Sur le Cœur de Genèse, la fenêtre démarre sous ses trois onglets, qui restent visibles et utilisables. Tant qu'elle est ouverte, rien de ce qu'elle recouvre (emplacements, jauges) ne réagit à la souris. Chaque machine n'offre que les modes qui ont un sens, et chaque face démarre sur le comportement d'avant : les tuyaux déjà posés marchent donc sans rien changer. Le configurateur de Mekanism ne marche pas sur ces machines.

Les sept icônes de la fenêtre (onglets, éjection, remise à zéro, fermeture) sont des textures de Mekanism (licence MIT), copiées du jar par `python tools/gen_side_icons.py <jar Mekanism>` dans `assets/gscore/textures/gui/side/` ; le cadre, les onglets, les cases et l'écran intérieur sont tracés par le code, avec la disposition, les tailles et les couleurs de mode de Mekanism. Source exacte de chaque texture et avis de licence : `docs/credits-interface.md`.

Les faces sont rangées par rapport à l'orientation du bloc (avant, droite, arrière, gauche, dessus, dessous) : le Décodeur, qui se tourne à la pose, garde sa configuration quand il est tourné ; les trois autres blocs n'ont pas d'orientation, leurs faces sont celles de la boussole (nord, est, sud, ouest). Un appelant sans côté (Jade, le balayage du récolteur, une commande) voit la machine sans restriction. Sauvegarde : clé NBT `Sides` du bloc (un entier de 13 bits par type : 2 bits par face, puis un bit « éjection éteinte » ; zéro veut dire éjection active) ; un bloc sauvé avant cette version garde les défauts et l'éjection. Côté code : paquet `side` (`SideMode`, `SideChannel`, `SideSpec` pour ce que chaque machine permet, `SideConfig`, `SideAccess` qui coupe les capacités selon la face et éjecte, `MachineSides` pour les défauts) ; le menu envoie la configuration par trois valeurs de données et reçoit les clics par `clickMenuButton` (identifiants de 0 à 35 pour passer une face au mode suivant ou précédent, 64 à 81 pour la mettre à zéro, 100 à 102 pour l'éjection, 110 à 112 pour tout fermer, 120 à 122 pour les réglages d'origine), sans paquet réseau en plus ; la fenêtre elle-même est `client/screen/SideWindow`.

Côté code : un `AbstractContainerMenu` et un `AbstractContainerScreen` par machine (paquets `menu` et `client.screen`), `MenuType` dans `registry/ModMenus`, écrans liés par `RegisterMenuScreensEvent`. Les valeurs voyagent par des fentes de données doublées (une fente de menu ne porte que 16 bits : `WideData` en coupe chaque valeur en deux). Deux petits paquets serveur vers client portent ce qu'une fente ne peut pas : le titre de la dernière recherche du Décodeur, et ce que le palier suivant demande (un datapack que le client n'a pas). Les fonds sont des textures de 256 x 256 dans `assets/gscore/textures/gui/container/` : l'écran occupe les 176 premiers pixels, les tubes, la flèche et les voyants sont découpés dans la zone libre à droite du même fichier. Les tuyaux et la logique des blocs n'ont pas changé : l'écran travaille sur ce que le bloc garde vraiment.

## Modèles 3D et animations des blocs

Les modèles à éléments (style Blockbench) des machines et des reliques sont écrits en dernier par `python tools/gen_models.py` (Pillow et numpy requis ; `--sheet planche.png` dessine une planche isométrique, `--check` contrôle les modèles : textures présentes, aucune face coplanaire entre deux éléments du même modèle, qui scintille en z-fighting, et aucun élément hors du bloc 0..16). Les machines humaines (Collecteur d'oxygène, Récolteur stellaire, Décodeur) ont la géométrie d'un caisson d'acier (cadre biseauté, couvercle à nervures, socle à fentes lumineuses, voyants) dans leurs propres couleurs : blanc et orange pour le Collecteur, pierre sombre, laiton et cyan pour le Décodeur, pierre et laiton pour le Récolteur. Les reliques des Architectes gardent leurs formes sculptées, sans socle commun.

Animations, toutes légères :
- Textures animées (`.png.mcmeta`, bandes verticales de 16 x 16) : écran du Décodeur allumé, écrans du terminal des Archives, touches du Décodeur, cristaux qui pulsent (Cœur de Genèse, Décodeur allumé, contrôleur de portail actif, balise active, lanterne allumée), éclat du Récolteur allumé. Elles font partie du pack de ressources du mod.
- Rendu par block entity (`fr.galacticscience.gscore.client.render`) : le ventilateur du Collecteur d'oxygène tourne tant qu'il produit (l'état est synchronisé aux clients), et le cristal du Cœur de Genèse tourne et flotte doucement. Les deux parties mobiles sont des modèles à part (`oxygen_collector_rotor`, `genesis_core_crystal`) que le modèle du bloc n'inclut pas ; les modèles d'objet (`oxygen_collector_item`, `genesis_core_item`) les contiennent. Rendu limité à 64 blocs ; `blockAnimations = false` dans `gscore-client.toml` les fige au repos (elles restent visibles).
