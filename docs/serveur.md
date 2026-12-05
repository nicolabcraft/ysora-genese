# Guide serveur : Ysora : Genèse

Pour les hébergeurs et administrateurs. Minecraft 1.21.1, NeoForge 21.1.268, pack version 0.1.0-alpha. Résumé anglais en fin de document.

État honnête : le démarrage du pack complet sur serveur dédié a été prouvé par `packtool boot --fresh` (voir `docs/etat.md`). Les jalons du mod (Gardien du Cratère, Moteur Stellaire, Cœur du Silence) ont été testés sur serveur dédié par des scénarios automatiques. Aucun test avec de vrais joueurs, ni à plusieurs, n'a encore été fait.

## 1. Prérequis

- **Java 21** (JDK ou JRE), accessible par la commande `java`.
- **Mémoire.** Le fichier `user_jvm_args.txt` fourni réserve 6 Go (`-Xms6G -Xmx6G`). Selon ses commentaires, 6 Go conviennent jusqu'à 4 joueurs, et 8 à 10 Go au delà. La machine doit avoir plus de RAM que cette valeur, pour le système et le cache disque.
- Accès à Internet au premier lancement : le script télécharge l'installateur NeoForge depuis `maven.neoforged.net`. Sous Linux et macOS, `curl` doit être installé.

## 2. Installation depuis le zip serveur

Le zip serveur est produit par :

```
python tools/packtool.py export
```

Les sorties vont dans le dossier de build (`build/` par défaut, ou `build_dir` de `local.toml`) :
- `Ysora-Genese-0.1.0-alpha.zip` : pack client, format CurseForge ;
- `Ysora-Genese-0.1.0-alpha-server.zip` : pack serveur.

Contenu du zip serveur, tel que l'écrit `tools/packtool.py` :
- `mods/` : les mods des côtés `both` et `server`, plus le jar `gscore-*.jar` du mod maison ;
- `config/`, `kubejs/`, `defaultconfigs/` (ce dernier seulement s'il existe dans le pack) ;
- le contenu de `pack/server-overrides/` à la racine : `start.sh`, `start.bat`, `server.properties`, `user_jvm_args.txt`.

Les mods du côté `client` (7 sur 119) n'y sont pas. Le zip serveur ne contient ni NeoForge ni `eula.txt`.

Étapes :
1. Décompressez le zip dans un dossier vide, sur le serveur.
2. Lancez `start.sh` (Linux, macOS) ou `start.bat` (Windows). Le premier lancement installe NeoForge, puis s'arrête pour que vous acceptiez l'EULA.
3. Lisez https://aka.ms/MinecraftEULA, puis créez `eula.txt` avec la ligne `eula=true`.
4. Relancez le script. Le serveur démarre. Comptez entre 50 et 105 secondes pour le premier démarrage, mesuré sur le serveur de test.

Sous Linux, rendez le script exécutable : `chmod +x start.sh`.

## 3. Les scripts de démarrage

**`start.sh`.**
- Fixe `NEOFORGE_VERSION=21.1.268`.
- Si `libraries/net/neoforged/neoforge/21.1.268/unix_args.txt` est absent : télécharge l'installateur, lance `java -jar neoforge-installer.jar --install-server .`, puis supprime l'installateur et les scripts `run.sh` et `run.bat` générés.
- Si `eula.txt` est absent : affiche un message et s'arrête avec le code 1.
- Sinon : `exec java @user_jvm_args.txt @.../unix_args.txt nogui "$@"`. Vos arguments en plus sont transmis à NeoForge.

**`start.bat`.** Même logique pour Windows : l'installateur est téléchargé avec PowerShell, `win_args.txt` est utilisé, et la fenêtre reste ouverte à la fin (`pause`).

**`user_jvm_args.txt`.** Mémoire (6 Go fixes) et réglages G1GC : `-XX:+UseG1GC`, `-XX:MaxGCPauseMillis=200`, `-XX:G1HeapRegionSize=8M`, `-XX:G1NewSizePercent=30`, `-XX:G1MaxNewSizePercent=40`, `-XX:G1ReservePercent=20`, `-XX:InitiatingHeapOccupancyPercent=15`, plus `-XX:+ParallelRefProcEnabled` et `-XX:+DisableExplicitGC`. Pour plus de mémoire, changez `-Xms` et `-Xmx` ensemble.

## 4. Réglages de `server.properties` fournis

| Réglage | Valeur | Pourquoi |
|---|---|---|
| `motd` | texte du pack | nom affiché dans la liste des serveurs |
| `difficulty` | `normal` | difficulté de départ |
| `allow-flight` | `true` | évite les expulsions pour vol quand un mod le permet |
| `spawn-protection` | `0` | **important**, voir ci-dessous |
| `view-distance` | `8` | limite la charge de chunks envoyés |
| `simulation-distance` | `6` | limite le calcul des entités et des machines |
| `max-tick-time` | `-1` | désactive le chien de garde : un tick long ne tue pas le serveur |
| `enable-command-block` | `true` | autorise les blocs de commande |
| `sync-chunk-writes` | `false` | écriture des chunks plus rapide |
| `network-compression-threshold` | `256` | compression réseau |
| `level-type` | `minecraft:normal` | garde le préréglage « Par défaut », que le pack remplace par le monde d'Ysora |

**Pourquoi `spawn-protection=0`.** La valeur par défaut de Minecraft (16) empêche les joueurs qui ne sont pas opérateurs de casser et de poser des blocs autour du point d'apparition. Or l'épave de la Méridienne et sa capsule se trouvent là, et les premières quêtes se jouent au spawn. Gardez 0.

**À savoir sur `sync-chunk-writes=false`.** Les écritures de chunks ne sont pas synchrones : après un arrêt brutal, un peu de progression récente peut être perdue. Les sauvegardes régulières (section 6) couvrent ce risque.

## 5. Le mod gscore : configuration

Le mod maison (version 0.7.0) écrit cinq fichiers de configuration serveur dans `config/` (NeoForge 1.21.1 range les configurations serveur dans ce dossier, constaté sur les serveurs de test : `<monde>/serverconfig/` ne contient aucun fichier gscore). Éditez-les serveur arrêté.

| Fichier | Contenu |
|---|---|
| `gscore-server.toml` | effets du monde, pylônes, épave |
| `gscore-gate-server.toml` | Portes des Architectes |
| `gscore-boss-server.toml` | Gardien du Cratère |
| `gscore-engine-server.toml` | Moteur Stellaire |
| `gscore-silence-server.toml` | Cœur du Silence |
| `gscore-archives-server.toml` | Archives des Architectes : ruines, Décodeur, verrou d'artisanat |
| `gscore-oxygen-server.toml` | oxygène : collecteur, récolteur stellaire, respirabilité par palier |

Les sections ci-dessous donnent les clés et leurs valeurs par défaut, lues dans `companion-mod/README.md`.

### `gscore-server.toml`

Section `[effects]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `noRainBeforeHydrosphere` | `true` | pas de pluie avant le palier 2 |
| `bucketEvaporation` | `true` | l'eau d'un seau vidé s'évapore avant le palier 2 |
| `noAnimalsBeforeBiosphere` | `true` | pas d'animaux avant le palier 3 |
| `solarStorms` | `true` | tempêtes solaires avant le palier 4 |
| `solarStormAverageIntervalMinutes` | `30` | délai moyen entre deux tempêtes, de 1 à 1440 |

Section `[pylon]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `energyCapacity` | `50000` | tampon FE d'un pylône |
| `energyPerOperation` | `100` | FE par opération utile, 0 pour des pylônes gratuits |
| `operationIntervalTicks` | `20` | ticks entre deux opérations, de 1 à 1200 |
| `operationsPerRadius` | `10` | opérations pour gagner un bloc de rayon |
| `maxRadiusPerStage` | `[16, 24, 32, 48, 64, 96]` | rayon maximum aux paliers 1 à 6 |
| `forestPromotionChance` | `0.25` | chance qu'une prairie revisitée devienne forêt (palier 3 et plus) |

Section `[wreck]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `enabled` | `true` | construit l'épave et fixe le point d'apparition à la création d'un monde |

Section `[spawnZone]` :

| Clé | Défaut | Rôle |
|---|---|---|
| `radius` | `256` | rayon (0 à 2048) autour du point d'apparition, de l'épave et du dôme où aucune structure (de n'importe quel mod) n'est générée, sauf celles de l'étiquette `ysora:allowed_near_spawn`. 0 coupe la zone. Ne vaut que pour les chunks générés après le changement |
| `villageMinDistance` | `50` | les villages (vanilla et mods, étiquette `ysora:villages_near_spawn`) sont permis dans la zone, mais pas à moins de ce nombre de blocs du point d'apparition, de l'épave et du dôme. 0 : permis partout. Sans effet si `radius` vaut 0 |

### `gscore-gate-server.toml`, section `[gate]`

| Clé | Défaut | Rôle |
|---|---|---|
| `minStage` | `5` | palier pour ouvrir une Porte vers le Vide ou Sylve, de 1 à 6 |
| `netherMinStage` | `3` | palier pour ouvrir une Porte vers le Manteau |
| `energyPerActivation` | `1000000` | FE consommés par ouverture, 0 pour gratuit |
| `keyItem` | `""` | id d'objet de la clé consommée dans l'inventaire du joueur, vide pour aucune. Un id qui ne correspond à aucun objet garde les Portes fermées |
| `openSeconds` | `60` | durée d'ouverture, 0 pour rester ouverte. Les Portes de retour ne se ferment jamais |
| `teleportEntities` | `false` | laisse passer mobs et objets au sol (les joueurs passent toujours) |
| `returnGateSearchRadius` | `64` | une arrivée ne construit de Porte de retour que s'il n'y en a pas dans ce rayon |

Le pack ne fournit pas de fichier `gscore-gate-server.toml` : `keyItem` reste donc vide, et c'est voulu. La Clé de Porte (`gscore:gate_key`) n'est pas exigée à l'ouverture. Elle est consommée une fois, à la fabrication du contrôleur de Porte (recette de l'Ère 5, `kubejs/server_scripts/recipes/era5_eveil.js`). Ne la mettez dans `keyItem` que si vous voulez une clé par ouverture.

### `gscore-boss-server.toml`, section `[crater_guardian]`

| Clé | Défaut | Rôle |
|---|---|---|
| `minStage` | `3` | palier pour utiliser une Balise du Cratère, de 1 à 6 |
| `warningSeconds` | `5` | secondes entre le clic et l'arrivée du Gardien |
| `arenaRadius` | `12` | rayon de l'arène qui doit être libre autour de la Balise (5 blocs de haut) |
| `leashRadius` | `24` | le Gardien ne s'éloigne jamais de plus de ce rayon de la Balise |
| `health` | `400.0` | points de vie pour un joueur |
| `armor` | `12.0` | points d'armure |
| `extraPlayerHealth` | `0.5` | vie gagnée par joueur au delà du premier, en part de la vie de base |
| `shellDamageMultiplier` | `0.2` | part des dégâts subis en phase 1 quand les quatre piliers tiennent |
| `regenPerSecond` | `1.0` | vie régénérée par seconde en phase 3 sur du régolithe |
| `meleeDamage`, `slamDamage`, `throwDamage`, `lightningDamage`, `chargeDamage` | `12`, `16`, `9`, `14`, `20` | dégâts de chaque attaque |

Le Cœur de Gardien qu'il lâche est exigé par le palier 4 : si ce boss est impossible sur votre serveur, le palier 4 l'est aussi.

### `gscore-engine-server.toml` (Moteur Stellaire)

Chaque effet se coupe avec `enabled` de sa section, sans toucher aux autres.

| Section et clé | Défaut | Rôle |
|---|---|---|
| `[engine]` `minStage` | `6` | palier pour poser le Moteur et le faire marcher, de 1 à 6 |
| `[ring1]` `pylonRadiusMultiplier` | `1.5` | facteur sur le rayon maximum des pylônes, 1 à 4 |
| `[ring2]` `pylonSpeedMultiplier` | `2.0` | facteur sur les opérations par seconde d'un pylône, 1 à 8 |
| `[ring2]` `pylonEnergyCostMultiplier` | `0.5` | facteur sur les FE par opération, 0 à 1 |
| `[ring3]` `dayLengthMultiplier` | `2.0` | le jour dure autant de fois plus longtemps, 1 à 10 |
| `[ring3]` `fasterCrops`, `cropGrowthBonus`, `cropRadiusChunks` | `true`, `1.0`, `4` | cultures plus rapides dans les biomes terraformés, autour de chaque joueur |
| `[ring4]` `energyPerTick` | `100000` | FE produits par tick par le noyau, 0 à 100 000 000 |
| `[ring5]` `teleportEntities` | `false` | laisse passer mobs et objets au sol par la Faille |

Les exigences des cinq anneaux sont des datapacks : `kubejs/data/gscore/gscore/stellar_ring/1.json` à `5.json`. Énergie du pack : 500 millions, 1, 1, 2 et 2 milliards de FE. Durée du compte à rebours : 6 000, 9 000, 12 000, 18 000 et 24 000 ticks.

### `gscore-silence-server.toml` (Cœur du Silence)

| Section et clé | Défaut | Rôle |
|---|---|---|
| `[silence_heart]` `offeringItem` | `minecraft:nether_star` | objet que l'autel demande, un par invocation. Le pack met `gscore:synthesis_core`. Un id inconnu laisse l'autel muet |
| `[silence_heart]` `ritualSeconds` | `10` | durée de la mise en scène avant l'apparition |
| `[silence_heart]` `abandonSeconds` | `60` | secondes sans joueur vivant dans l'arène avant que le Cœur disparaisse (offrande perdue) |
| `[silence_heart]` `health` | `1500.0` | vie pour un joueur au niveau 0 (jauge plafonnée à 1024, dégâts réduits au dessus) |
| `[silence_heart]` `extraPlayerHealth` | `0.6` | vie gagnée par joueur au delà du premier |
| `[silence_heart]` `levelBonus` | `0.25` | vie et dégâts gagnés par niveau du Silence |
| `[phase1]` `relightSeconds`, `soloRelightSeconds`, `lanternHoldSeconds` | `8`, `4`, `30` | lanternes de la phase 1 |
| `[damage]` `orbDamage`, `pullDamage`, `beamDamage`, `fragmentDamage` | `14`, `18`, `12`, `14` | dégâts des attaques au niveau 0 |
| `[phase3]` `collapseIntervalSeconds`, `collapseBands` | `12`, `6` | effondrement de l'arène |
| `[phase3]` `voidFallDamage` | `10.0` | dégâts d'une chute dans le vide (jamais mortels) |
| `[phase3]` `shadowHealth`, `shadowDamage`, `shadowRespawnSeconds` | `40.0`, `6.0`, `30` | les ombres |
| `[rekindled]` `stopSolarStorms`, `cropGrowthMultiplier` | `true`, `2.0` | ce que la victoire change pour toujours |

Le fichier `gscore-silence-server.toml` du pack (offrande `gscore:synthesis_core`) est livré dans `config/`, là où NeoForge 1.21.1 lit les configurations serveur : après un démarrage, la valeur `offeringItem = "gscore:synthesis_core"` y est conservée (serveur de test).

**Combat final et chunks.** Pendant le combat du Cœur du Silence, le mod charge en force les 25 chunks de l'arène. Le combat se termine donc même si plus aucun joueur n'est connecté.

### Exigences des paliers (datapack)

Les exigences de chaque palier sont dans `kubejs/data/gscore/gscore/genesis_stage/1.json` à `6.json`. Chaque fichier donne `stage`, `items`, `energy` (FE) et `duration` (ticks de séquence). Le palier 4 exige un Cœur de Gardien (`gscore:guardian_core`), que seul le Gardien du Cratère lâche. Modifier ces fichiers change le coût des paliers. Valeurs actuelles du pack : énergie de 0, 100 000, 1 000 000, 10 000 000, 100 000 000 et 1 000 000 000 FE ; durée de 1 200, 2 400, 3 600, 6 000, 12 000 et 24 000 ticks.

## 6. Commandes `/gscore`

Permission de niveau 2. Les commandes `guardian`, `engine` et `silence` servent surtout aux tests et à réparer un combat bloqué : sur un serveur de jeu, `silence abort` et `silence build` sont les plus utiles.

| Commande | Effet |
|---|---|
| `/gscore stage get` | affiche le palier |
| `/gscore stage set <0-6>` | fixe le palier. Vers le bas, les progrès au dessus du palier sont retirés à tous les joueurs |
| `/gscore gate attune <x y z> <the_end\|twilight_forest\|the_nether>` | ouvre la Porte sans objet d'accord ni clé (palier, cadre, intérieur et énergie sont vérifiés) |
| `/gscore gate close <x y z>` | referme la Porte |
| `/gscore wreck place [x y z]` | construit l'épave à la position donnée. La console doit donner une position. À lancer sur un terrain nu |
| `/gscore guardian summon <x y z>` | invoque le Gardien du Cratère tout de suite, sans les conditions. Pour tester |
| `/gscore engine build <x y z> [anneaux]` | pose le Moteur Stellaire complet (0 à 5 anneaux, 5 par défaut). Mêmes refus qu'une vraie pose |
| `/gscore engine ring set <0-5>` | fixe le nombre d'anneaux activés |
| `/gscore engine status` | anneaux activés et valeur actuelle de chaque effet |
| `/gscore silence build` | construit ou répare l'arène du Silence |
| `/gscore silence summon [ritual]` | invoque le Cœur sans offrande, avec ou sans la mise en scène |
| `/gscore silence status` | combat en cours, niveau, état du Cœur |
| `/gscore silence level [set <n>]` | lit ou fixe le niveau du Silence |
| `/gscore silence lanterns <light\|dark>` | allume ou éteint les quatre lanternes |
| `/gscore silence attack <orbs\|pull\|beams\|fragments>` | lance une attaque du Cœur. Pour tester |
| `/gscore silence abort` | termine le combat sans victoire (ni butin, ni progrès) et répare l'arène |

## 7. Sauvegardes

Le pack inclut **FTB Backups 3** (`ftb-backups-3-21.1.5.jar`, côté serveur) pour les sauvegardes automatiques. Le dépôt ne fournit pas de configuration pour ce mod : ce sont ses réglages par défaut. Réglez la fréquence, le nombre de sauvegardes gardées et le dossier de destination dans sa configuration. Vérifiez qu'une sauvegarde existe et se restaure avant d'ouvrir le serveur au public.

Faites aussi une copie manuelle du dossier du monde avant chaque mise à jour du pack.

## 8. Performances

- `view-distance=8` et `simulation-distance=6` sont déjà bas. Baissez-les encore si le serveur peine.
- Le pack inclut ModernFix, FerriteCore, AllTheLeaks et Spark. Spark sert à mesurer : `/spark profiler start` lance un profil, dont le rapport montre les tâches coûteuses.
- Les pylônes de terraformation ne travaillent que sur des chunks chargés et ne chargent jamais de chunk. Pour réduire leur coût, augmentez `operationIntervalTicks` ou baissez `maxRadiusPerStage`.
- Le Moteur Stellaire accélère les pylônes à l'anneau 2 et produit 100 000 FE par tick à l'anneau 4. L'anneau 3 ajoute des ticks aléatoires aux cultures près des joueurs : réduisez `cropRadiusChunks` si cela pèse.
- Les machines (Create, Mekanism, AE2, etc.) sont la principale source de lag à grande échelle. Sur un serveur chargé, demandez aux joueurs de regrouper leurs usines.

## 9. Mettre le pack à jour

1. Arrêtez le serveur, faites une copie du dossier du monde.
2. Décompressez le nouveau zip serveur par dessus le dossier, en remplaçant `mods/`. Supprimez d'abord l'ancien contenu de `mods/` pour ne pas garder d'anciens jars.
3. `config/` et `kubejs/` sont remplacés par ceux du zip. Si vous avez modifié des fichiers à la main, reportez vos changements.
4. Les fichiers de `config/` que vous avez modifiés sont écrasés par ceux du zip : gardez une copie de vos réglages.
5. Relancez. Si la version de NeoForge change, adaptez `NEOFORGE_VERSION` dans le script : sans cela, il garde l'ancienne.

Un monde déjà créé garde son terrain et son épave. Le générateur d'Ysora est enregistré dans le monde.

## Summary in English

**Requirements.** Java 21. The supplied `user_jvm_args.txt` reserves 6 GB (fine up to 4 players, 8 to 10 GB beyond). Internet is needed on first launch to download the NeoForge 21.1.268 installer.

**Install.** Build the server zip with `python tools/packtool.py export`. Unzip it into an empty folder. Run `start.sh` (Linux, macOS) or `start.bat` (Windows). The first run installs NeoForge and stops until you write `eula=true` in `eula.txt`. Run it again to start the server. The server zip contains the 112 server-side mods plus the in-house `gscore` jar, the configs, the KubeJS scripts and the start scripts. It contains neither NeoForge nor `eula.txt`.

**server.properties.** `spawn-protection=0` is important: the starting wreck is at spawn, and non-operators could not build there otherwise. `view-distance=8` and `simulation-distance=6` keep the load down. `max-tick-time=-1` turns the watchdog off. `sync-chunk-writes=false` speeds up saves, with a small risk of losing recent progress after a crash.

**gscore config.** Five files in `config/` (NeoForge 1.21.1 keeps server configs there): `gscore-server.toml` (world effects, pylons, wreck), `gscore-gate-server.toml` (Gates of the Architects), `gscore-boss-server.toml` (Crater Guardian), `gscore-engine-server.toml` (Stellar Engine) and `gscore-silence-server.toml` (Heart of the Silence). Edit them with the server stopped. The key tables are in section 5 above. The pack ships a `gscore-silence-server.toml` that sets the altar offering to `gscore:synthesis_core`; it sits in `config/`, where NeoForge 1.21.1 reads it (value kept after a test server start). The Gate Key is consumed when the Gate controller is crafted, not when a Gate opens, so `keyItem` stays empty. Stage requirements are datapacks in `kubejs/data/gscore/gscore/genesis_stage/`.

**Commands.** `/gscore stage get|set`, `/gscore gate attune|close`, `/gscore wreck place`, plus `/gscore guardian summon`, `/gscore engine build|ring set|status` and `/gscore silence build|summon|status|level|lanterns|attack|abort` (mostly test tools; `silence abort` and `silence build` unstick a broken fight). All at permission level 2.

**Backups.** FTB Backups 3 is included, with default settings. Check that a backup is made and restores before going public.

**Performance.** Lower the view and simulation distances, use Spark to profile, and raise `operationIntervalTicks` to make pylons cheaper.

**Updating.** Back up the world, clear `mods/`, unzip the new server zip, merge any hand-edited configs, and adjust `NEOFORGE_VERSION` in the start script if NeoForge changed. Existing worlds keep their old terrain.

**Status.** The full pack boots on a dedicated server (proved by `packtool boot --fresh`). The three mod milestones (Crater Guardian, Stellar Engine, Heart of the Silence) were tested on a dedicated server by automated scenarios. No test with real players has been done yet.
