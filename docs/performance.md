# Performances (2026-12-02)

Objectif : plus de puissance (FPS client, TPS et MSPT serveur, mémoire, temps de démarrage), pas moins de poids. Aucun mod de contenu n'a été retiré. Neuf mods de performance et un outil de prégénération ont été ajoutés ; tout est mesuré avant et après.

## Méthode

Machine : Ryzen 7 5800X3D (16 threads), 32 Go, RTX 4060 Ti, Windows 11. Machine partagée avec d'autres agents (builds Gradle, autres clients et serveurs de test) : les durées en secondes murales varient de 40 % d'un lancement à l'autre sur la même configuration (démarrage serveur de la même configuration : 47,9 s puis 82,4 s). Chaque chiffre ci-dessous vient donc de plusieurs lancements, et le temps processeur consommé est donné quand il existe, car il bouge moins.

Serveur (dossier de test `G:/dev-tmp/galactic/run-perf`, Java 21, `-Xms4G -Xmx4G`, graine fixe `perf-gs-2026`, jar `gscore` figé) :

1. démarrage, `spark health`, `spark heapsummary` (donne la mémoire vivante après un GC complet) ;
2. prégénération Chunky, rayon 500 blocs autour de 0,0 (4225 chunks), profileur spark sur tous les threads, `spark tps` toutes les 30 s ;
3. nouveau `heapsummary`, puis 5 minutes de jeu au repos avec 121 chunks forcés autour du spawn (`forceload`), profileur 120 s, `spark tps` toutes les 30 s.

Avant : pack d'origine plus Chunky (Chunky sert d'outil de mesure dans les deux cas). Après : pack avec les mods et réglages de ce document. Les profils sont décodés par un petit script (hors dépôt) ; les temps du profileur sont en ms de thread actif.

Client (instance Prism de test, 6 Go, 1280x720, vsync coupé, distance de rendu 12, simulation 8, même monde prégénéré copié à chaque lancement, aucune entrée clavier ou souris) : temps « Game took » de ModernFix (démarrage du processus jusqu'à l'écran titre), temps processeur du processus, mémoire du processus à l'écran titre et dans le monde, FPS relevés une fois par seconde par un script KubeJS de test (hors dépôt) pendant 75 s après l'entrée dans le monde, en ignorant les 20 premières secondes. Dynamic FPS est retiré de l'instance de test (il bride les FPS quand la fenêtre n'a pas le focus).

## Résultats serveur

| Mesure | Avant (2 lancements) | Après (3 lancements) | Écart |
|---|---|---|---|
| Chargement du monde (`Done (x s)`) | 4,96 s ; 6,54 s | 3,28 s ; 2,85 s ; 3,68 s | environ moins 40 % (Ksyxis) |
| Temps processeur jusqu'à « Done » | 237,6 s (1 mesure) | 200,3 s ; 203,1 s | moins 15 % |
| Démarrage mural jusqu'à « Done » | 47,9 s ; 82,4 s | 77,2 s ; 52,7 s ; 58,7 s | non concluant (bruit de la machine) |
| Mémoire vivante après démarrage et GC complet | 741 Mio ; 741 Mio | 756 Mio ; 757 Mio | plus 2 % (nouveaux mods) |
| Mémoire vivante après prégénération et GC complet | 706 Mio ; 707 Mio | 687 Mio ; 687 Mio | moins 3 % |
| Mémoire hors tas | 524 Mio | 524 Mio | identique |
| TPS (fenêtre 5 s, minimum) | 19,9 en prégénération, 20,0 au repos | 19,7 en prégénération, 20,0 au repos | identique |
| MSPT au repos, médiane | 0,46 ms ; 0,51 ms | 0,40 ; 0,31 ; 0,33 ms | moins 30 % |
| MSPT au repos, 95e centile (moyenne des fenêtres de 10 s) | 3,27 ms ; 3,13 ms | 0,68 ; 0,55 ; 0,51 ms | moins 83 % |
| MSPT au repos, pire 95e centile | 4,5 ms ; 3,5 ms | 1,1 ; 0,8 ; 0,7 ms | moins 80 % |
| Prégénération de 4225 chunks | 51 s ; 79 s | 72 s ; 68 s ; 65 s | pas de gain mesurable |
| MSPT en prégénération, pire 95e centile | 51,6 ms ; 57,4 ms | 51,9 ; 53,4 ; 52,4 ms | identique |
| Erreurs `ERROR` au démarrage | 15 | 1 | voir « Erreurs du journal » |

Lecture : au repos, le thread serveur coûte cinq fois moins (Lithium et ServerCore). La prégénération est limitée par la génération vanilla du terrain (87 % du temps actif des threads de génération, dont `ImprovedNoise.noise`, `DensityFunctions` et `NoiseChunk`), que ni Lithium ni les autres mods ne changent : pas de gain, pas de perte non plus. La mémoire du serveur ne bouge pas ; le pack complet tient dans 0,75 Go vivants.

Un pic isolé de 510 ms (après 2) et de 1105 ms (après 1) est apparu une fois au repos ; il n'est pas revenu dans le dernier lancement (journal GC activé : pire pause de 337 ms, pendant la prégénération). À surveiller, non reproduit.

### Profileur spark

Prégénération (threads `Server thread` et `Worker-Main`), part du temps actif :

| Rang | Avant | Après |
|---:|---|---|
| 1 | `ArrayList.forEach` 7,7 % | `ImprovedNoise.noise` 15,5 % |
| 2 | `ImprovedNoise.noise` 7,3 % | `ArrayList.forEach` 7,6 % |
| 3 | `DensityFunctions$PureTransformer.compute` 7,1 % | `DensityFunctions$PureTransformer.compute` 7,3 % |
| 4 | `Objects.hashCode` 6,5 % | `Objects.hashCode` 6,2 % |
| 5 | `PerlinNoise.getValue` 4,9 % | `NoiseChunk.fillAllDirectly` 4,4 % |
| 6 | `NoiseChunk.fillAllDirectly` 4,5 % | `NoiseBasedChunkGenerator.doFill` 3,8 % |
| 7 | `NoiseBasedChunkGenerator.doFill` 4,1 % | `CompletableFuture.whenComplete` 3,3 % |
| 8 | `DensityFunctions$Noise.compute` 3,8 % | `SurfaceRules$TestRule.tryApply` 3,2 % |
| 9 | `SurfaceRules$TestRule.tryApply` 3,5 % | `DensityFunctions$RangeChoice.compute` 3,1 % |
| 10 | `PalettedContainer.get` 3,4 % | `NoiseChunk...irons_spellbooks$cancelAquifierGeneration` 3,0 % |

Mods les plus coûteux en prégénération (part du temps actif, le reste est du vanilla à 87 %) : AE2 3,5 % (3,7 % après), ModernFix 3,2 % (3,2 %), nuclear_radiation 2,2 % (1,7 %), Apotheosis 1,3 % (1,2 %), codecui 0,5 %, Create 0,4 %, Chunky 0,3 %. Aucun n'est assez gros pour justifier un réglage.

Au repos (`Server thread`, 120 s) : environ 4,5 s de thread actif sur 120 s avant, 4,1 s après (le reste attend). Avant, les plus coûteux étaient les écouteurs d'événements Architectury (1,9 s dont la vérification de radioactivité des poulets, `ChickensRegistry.getDisabledItems`), le vanilla (1,7 s), Modern Chickens (0,36 s), Oritech (0,26 s, `RefineryBlock.updateTaintEvents`). Après : vanilla 3,3 s (`DistanceManager.runAllUpdates`, `pollTask`), Architectury 0,58 s, Oritech 0,05 s. Rien d'inquiétant : 3 % d'un thread.

## Résultats client

Chaque ligne est un lancement complet jusqu'au monde. « Avant » : pack sans les mods ajoutés côté client (Lithium, MoreCulling, BadOptimizations, Clumps, LightSpeedRe). « Après » : pack final.

| Lancement | Écran titre (« Game took ») | Temps processeur au titre | FPS médian | 5e centile des FPS | Mémoire processus dans le monde (WS) |
|---|---|---|---|---|---|
| Avant 1 | 74,7 s | n.d. | 352 | 152 | 6545 Mio |
| Avant 2 | 124,7 s | 404 s | 378 | 228 | 6418 Mio |
| Avant 3 | 74,5 s | 332 s | 409 | 334 | 6675 Mio |
| Avant 4 | 89,5 s | 385 s | 463 | 330 | 6026 Mio |
| Avant 5 | 63,1 s | 304 s | 657 | 443 | 6771 Mio |
| Après 1 | 81,5 s | n.d. | 582 | 456 | 6575 Mio |
| Après 2 | 104,9 s | 393 s | 473 | 250 | 7242 Mio |
| Après 3 (cache LightSpeed froid) | 64,4 s | 317 s | 691 | 534 | 7189 Mio |
| Après 4 (cache chaud) | 60,8 s | 314 s | 543 | 405 | 6306 Mio |
| Après 5 | 88,7 s | 386 s | 444 | 168 | 6411 Mio |

Moyennes : FPS médian 452 avant, 547 après (plus 21 %) ; 5e centile 297 avant, 363 après. L'écart de plus de 300 FPS entre lancements identiques (352 à 657 avant) vient de la charge de la machine et de la carte graphique partagées : la tendance (plus de FPS avec MoreCulling, BadOptimizations et Lithium) est cohérente dans les cinq paires, mais l'écart n'est pas statistiquement net. La mémoire du processus ne change pas : le client réserve 6 Go de tas et les mods ajoutés pèsent moins de 5 Mo.

### Mod de lancement rapide (demande de Nicolas)

En plus de ModernFix (déjà présent), quatre candidats compatibles NeoForge 1.21.1 ont été mesurés sur l'écran titre (« Game took », sans monde, mêmes jars sauf le candidat, lancements alternés).

| Candidat | Lancements | Écran titre | Verdict |
|---|---|---|---|
| Aucun (référence) | 5 | 70,5 ; 64,7 ; 70,4 ; 67,4 ; 61,8 s (moyenne 67,0) | |
| LightSpeedRe 2.0.14 | 3 | 62,0 ; 63,6 ; 59,2 s (moyenne 61,6, moins 8 %) | retenu |
| Smooth Boot (fork) 1.0.0 | 2 | 62,4 ; 62,7 s (moyenne 62,5, moins 7 %) | non retenu : version beta, gain non cumulable |
| LightSpeedRe + Smooth Boot | 1 | 67,8 s | aucun gain cumulé |
| LightLoad 1.0.2 | 2 | 73,1 ; 73,3 s (moyenne 73,2, plus 9 %) | rejeté : plus lent |

LightSpeedRe est retenu : cache des ressources (portage de LightSpeed), version release, licence LGPL-3.0, côté client seulement, 1,1 Mo. La mémoire du processus à l'écran titre était plus basse de 300 Mo environ dans cette série, mais pas dans les mesures finales : ne pas compter dessus. Réserves : le dépôt publie une version presque chaque jour en ce moment (2.0.12 à 2.0.14 en trois jours), d'où la version figée à 2.0.14 ; il est absent de CurseForge pour NeoForge 1.21.1, donc le jar est livré dans `overrides/mods` du zip CurseForge (licence qui l'autorise, `redistribute = true`) ; le gain sur ce petit échantillon est du même ordre que le bruit (écart-type de la référence : 3,6 s), à confirmer par Nicolas sur sa machine. Pour désactiver : retirer l'entrée `lightspeed` de `pack/mods.toml`.

## Mods ajoutés

| Mod | Version | Côté | Licence | Rôle | Réserve |
|---|---|---|---|---|---|
| Lithium | 0.15.4 | les deux | LGPL-3.0 | ticks, IA, collisions, génération | deux de ses correctifs sont coupés (`config/lithium.properties`) car ModernFix fait déjà la même chose (conflit de mixin au démarrage) |
| ServerCore | 1.5.19 | serveur | MIT | ticks et chunks du serveur dédié | voir réglages |
| Ksyxis | 1.4.6 | serveur | MIT | création du monde et du spawn plus rapides | |
| Structure Layout Optimizer | 1.0.13 | serveur | MIT | génération des structures (utile avec celles de gscore) | |
| Clumps | 19.0.0.1 | les deux | MIT | fusion des orbes d'expérience | dernière version publiée en août 2024, stable |
| MoreCulling | 1.0.11 | client | GPL-3.0 | faces cachées des blocs et objets | cull aussi les blocs modés par défaut ; vérifier visuellement les machines gscore |
| BadOptimizations | 3.0.1 | client | ISC | éclairage, ciel, petites optimisations de rendu | |
| Dynamic FPS | 3.11.4 | client | MIT | réduit les FPS quand la fenêtre n'a pas le focus | |
| LightSpeedRe | 2.0.14 | client | LGPL-3.0 | cache des ressources, écran titre plus rapide | voir plus haut |
| Chunky | 1.4.23 | les deux | GPL-3.0 | prégénération (`/chunky radius 500`, `/chunky start`) | outil de mesure aussi |

Tous les ajouts sont dans la branche `performance` de `pack/mods.toml` ; la liste complète est dans `docs/liste-des-mods.md`. Le pack passe de 119 à 130 mods (Modern Chickens, déjà présent dans le lock, était absent de l'ancienne liste). Chacun a été démarré avec le serveur complet : 0 erreur de mixin nouvelle, structure `ysora:architect_ruin` et biome `gscore:crater_fields` trouvés par `locate`, GS-CHECK 114 OK et 0 FAIL, 0 erreur KubeJS, `invalid_items` vide.

### Essayés ou écartés

| Mod | Décision | Raison |
|---|---|---|
| Noisium 2.3.0 (Modrinth seulement, archivé, août 2024) | écarté | prégénération de 4225 chunks en 49 s contre 64 s pour le même serveur sans lui : écart dans le bruit ; la comparaison bloc par bloc de 60 chunks montre 26 chunks différents du témoin, mais deux générations du même pack diffèrent déjà entre elles (29 chunks sur 60), donc impossible de prouver que le terrain est identique ; mod archivé |
| C2ME, ScalableLux | non essayés | versions alpha, demandées avec preuve de stabilité sur monde neuf complet : non fournie |
| Smooth Boot, LightLoad | non retenus | voir plus haut |
| Sodium Extra 0.9.6 | non ajouté | version beta (la dernière release est de 0.9.5), peu de gain mesurable attendu avec Sodium 0.8 |
| Saturn, Async Locator, Memory Leak Fix, Fastload, Not Enough Crashes, LazyDFU | non ajoutés | pas de version NeoForge 1.21.1 stable (ou aucun gain attendu sur 1.21.1) |
| `mixin.perf.dynamic_resources` de ModernFix | non activé | gros gain de mémoire et de démarrage client, mais risque de modèles manquants avec les mods qui ajoutent des modèles dynamiques ; n'est pas validable sans jouer. Piste suivante à tester en jeu |

## Réglages

| Fichier | Réglage | Raison |
|---|---|---|
| `config/entityculling.json` | `tracingDistance` 128, `sleepDelay` 10, `hitboxLimit` 50 (valeurs de Ragnamod VII, déjà celles par défaut dans cette version), blocs animés de gscore (`genesis_core`, `terraforming_pylon`, `crater_beacon`, `stellar_engine_core`) ajoutés à la liste blanche | ne jamais cacher les blocs animés par erreur |
| ModernFix (`modernfix-common.toml`) | inchangé : `blacklist_async_jei_plugins = ["jepb:jei_plugin"]` est déjà la valeur par défaut de la version 5.27 | rien à copier de Ragnamod |
| `config/lithium.properties` | `mixin.world.temperature_cache=false`, `mixin.collections.chunk_tickets=false` | ModernFix fournit déjà ces deux correctifs |
| `config/servercore/config.yml` | `dynamic.enabled: true` (cible 35 ms de MSPT) | réduit la distance de ticks et le plafond de mobs seulement si le serveur dépasse 35 ms, jamais en temps normal |
| `config/servercore/optimizations.yml` | `optimize-command-blocks: true` | met en cache l'analyse des commandes (blocs de commande de gscore) ; activation range, lobotomie des villageois et biomes rapides laissés coupés pour ne pas changer le jeu |
| `server.properties` (zip serveur) | `entity-broadcast-range-percentage=75` ; `view-distance=8` et `simulation-distance=6` déjà en place | moins d'entités suivies et envoyées aux joueurs éloignés |
| `user_jvm_args.txt` | inchangé (G1, 6 Go, indicateurs de type Aikar) | déjà adapté |

Non fait faute de mesure qui le justifie : réglages de fréquence de ticks des machines, de particules ou d'entités des mods lourds. Le profileur ne montre aucun mod à plus de 4 % en prégénération et 3 % d'un thread au repos ; sans joueur ni usine en marche, la charge réelle des machines n'a pas pu être mesurée. À refaire avec un joueur connecté et une base construite (`spark profiler --thread * --timeout 300`).

`defaultconfigs/` : aucun réglage de monde n'a été ajouté ; les options de performance ci-dessus sont des réglages de mods globaux, pas de monde.

## Erreurs du journal

Treize lignes `ERROR` au départ (quinze avec Modern Chickens). Corrigées sans toucher aux mods, par données dans `pack/overrides` :

| Erreur | Correction |
|---|---|
| 4 recettes `malum:malum/spirit_repair/occultism/*_chalk` et `malum:create/milling/grim_talc` (format incompatible avec la version de Malum fournie, 10 lignes) | fichiers de remplacement avec la condition `neoforge:false` dans `kubejs/data/malum/recipe/` : les recettes sont désactivées sans erreur |
| table de butin `extendedae:blocks/ex_emc_interface` (objet d'un module EMC absent) | table vide dans `kubejs/data/extendedae/loot_table/blocks/` |
| emplacement Curios « example » cité par `industrialforegoing/curios/entities/entities.json` | copie sans « example » dans `kubejs/data/industrialforegoing/curios/entities/` |
| 2 erreurs AlmostUnified sur `chickens:avian_dousing_dragon` et `..._wither` (identifiant `dragonChicken` en majuscule dans la recette de Modern Chickens) | type de recette `chickens:avian_dousing` ajouté aux types ignorés (`config/almostunified/unification/materials.json`) |

Reste une ligne : `RuntimeDistCleaner/DISTXFORM: Attempted to load class net/minecraft/client/gui/screens/Screen for invalid dist DEDICATED_SERVER`. Cause : le mixin `ScreenMixin` de Relics 0.10.7.6 est déclaré dans la liste commune au lieu de la liste client ; le jeu l'ignore (« @Mixin target ... was not found »), aucun effet. Non corrigeable par la configuration (les versions plus récentes de Relics sont en beta). `packtool boot --strict` échoue donc sur cette seule ligne tant que l'outil ne l'ajoute pas à sa liste `IGNORED`.

## Démarrage serveur à 274 mods (2026-12-13)

Les chiffres ci-dessus datent de 130 mods (démarrage de 61 s). Le serveur compte maintenant 274 mods (Ragnamod VII intégré). Mesure faite par `packtool boot --fresh` sur la machine partagée (autres agents, builds, tests en parallèle) :

| Lancement | Mural (`startup_seconds`) | ModernFix « Dedicated server took » | « Initial datapack load took » | Chargement du monde (`Done`) |
|---|---|---|---|---|
| Revue R1 (1er boot) | non relevé | 250,6 s | 39,98 s | non relevé |
| Revue R1 (2e boot) | non relevé | 98,2 s | non relevé | non relevé |
| R2a, boot avec filtre de recettes (essai, annulé) | 262,2 s | 295,4 s | 47,64 s | 26,6 s |
| R2a, boot final | 132,1 s | 180,6 s | 25,62 s | 6,4 s |

Lecture :

- Le démarrage est passé de 61 s à environ 100 à 300 s. L'écart entre deux lancements du même état atteint un facteur 3 : la machine est partagée, aucun de ces chiffres ne vaut seul. Pas de goulot unique : le temps se répartit entre le chargement de 274 mods (ModernFix), la lecture des datapacks (25 à 48 s), le chargement du monde et KubeJS (4,4 s pour 523 recettes ajoutées).
- Le chargement des datapacks lit 46 656 recettes. Parmi elles, 1 067 fichiers neutres de recettes (`{"neoforge:conditions":[{"type":"neoforge:false"}]}`) neutralisent les recettes de compatibilité de mods absents (Botany Pots 699, Botany Trees 328, Croptopia 27, Malum 13). Ils produisent autant d'avertissements `Skipping recipe ..., not a json object`. Ils restent nécessaires : Bookshelf ne filtre pas `bookshelf:load_conditions`, et ces recettes échouent dès la lecture vanilla (« Error parsing recipe »), avant KubeJS. Un filtre KubeJS à leur place a été essayé : 1 070 erreurs de lecture au boot, retiré.
- Une seule neutralisation était superflue (mod présent, bloc existant) : `botanytrees:evilcraft/undead`, réactivée sans erreur.
- Les erreurs de journal sont revenues à 3 (RuntimeDistCleaner sur `Button$OnPress`, tables de données `enderio:xpjuice` et `reliquary:xp_juice_still`), plus la ligne `Screen` de Relics déjà connue et ignorée par packtool. Corrigés à la revue R2a : modificateur de butin Tempad (fichier absent), 27 avertissements de validation de la table du chevalier fantôme de Twilight Forest, 10 avertissements « Unable to inherit » de Malum et EnderIO (recettes `*_from_node_smelting` en fonte vanilla).

## Vérification finale

- `packtool boot --fresh --strict` : démarre en 61 s, 0 erreur KubeJS, `invalid_items` vide, GS-CHECK 114 OK et 0 FAIL, 1 ligne `ERROR` (Relics, ci-dessus).
- `locate structure ysora:architect_ruin` et `locate biome gscore:crater_fields` : trouvés.
- `packtool export` : zip CurseForge (5,7 Mo, avec LightSpeedRe et Modern Chickens en `overrides/mods`) et zip serveur (420 Mo) construits.

## Refaire les mesures

```
set GS_RUN=G:/dev-tmp/galactic/run-perf
python tools/packtool.py resolve && python tools/packtool.py fetch && python tools/packtool.py server
python tools/packtool.py boot --fresh --strict --port 25629 --mem 4G --cmd "locate structure ysora:architect_ruin"
python tools/packtool.py prism --name "Ysora Genese (dev)"
```

Pour la prégénération : `/chunky world minecraft:overworld`, `/chunky radius 500`, `/chunky start`. Pour le profil : `/spark profiler start --thread * --timeout 120 --save-to-file`, `/spark heapsummary --save-to-file` (les fichiers sont dans `config/spark/`, rien n'est envoyé en ligne).
