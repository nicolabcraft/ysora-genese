# Minerais des mods sur Ysora

Règle de conception (architecture, section 3) : à l'ère 0 le tamis est la source principale. Les minerais de mods ne sont plus en surface. Ils n'existent que dans la deepslate (y < 0), du plus courant (ères 1 à 3) au plus rare (ère 4 et au delà). Les minerais vanilla ne sont pas touchés.

## Mécanisme par mod

| Mod | Mécanisme | Fichier |
|---|---|---|
| Mekanism | config du mod | `config/Mekanism/world.toml` |
| NuclearCraft | config du mod (`max_height` >= -60) | `config/nuclearcraft/worldgen.toml` |
| Immersive Engineering | config du mod | `config/immersiveengineering-server.toml` (`[ores.*]`) |
| Create, Powah, Oritech, Occultism, Mystical Agriculture, Iron's Spells, Malum, Draconic Evolution | surcharge de placed feature | `kubejs/data/<mod>/worldgen/placed_feature/*.json` |
| AE2, Ad Astra, Twilight Forest, Ars Nouveau, Ars Elemental | rien à changer | |

Tout est généré par `python tools/worldgen/gen_minerais.py` (ne pas éditer à la main). Le sol d'Ysora est de la pierre régolithe, de la deepslate sous y=0.

## Règles par minerai

Hauteurs en y absolu. Fréquence : essais par chunk (veines) ou 1 chance sur N par chunk (rareté).

| Ère | Minerai | Hauteur | Fréquence | Pourquoi |
|---|---|---|---|---|
| 1 | Create zinc | -63 à -8 | 3 | laiton de l'ère Atmosphère |
| 2 | IE bauxite | -48 à -8 | 3 essais, taille 6 | aluminium |
| 2 | IE plomb | -64 à -8 | 4 essais, taille 8 | base industrielle |
| 2 | IE argent | -64 à -16 | 2 essais, taille 8 | plus rare que le plomb |
| 2 | IE nickel | -64 à -8 | 3 essais, taille 5 | |
| 2 | IE nickel profond | -64 à -24 | 3 essais, taille 6 | |
| 2 | IE uranium | -64 à -24 | 1 essai, taille 4 | tardif, rare |
| 3 | Mekanism étain | -64 à -8 | 5 (taille 4) + 3 (taille 9) | base de l'ère Biosphère |
| 3 | Mekanism plomb | -64 à -8 | 3, taille 8 | |
| 3 | Mekanism fluorite | -64 à -8 | 2 (taille 5) + 1 (taille 10) | |
| 3 | Mekanism osmium | -60 à -12 (moyen), -64 à -8 (petit) | 2 + 2, tailles 7 et 4 | veine haute supprimée |
| 3 | Mekanism uranium | -64 à -24 / -64 à -32 | 1 + 1, tailles 4 et 6 | tardif, rare |
| 3 | Occultisme argent | -60 à -12 | 3 | surface supprimée |
| 3 | Mystical Agriculture inferium / prospérité | -64 à -6 / -60 à -8 | 4 / 2 | |
| 4 | NuclearCraft lithium, étain, zinc, magnésium, bore, cobalt, plomb, argent | -60 à -8..-16 | 1 veine par chunk, taille 5 à 6 | ère Magnétosphère |
| 4 | NuclearCraft platine | -60 à -30 | 1, taille 3 | rare |
| 4 | NuclearCraft uranium, thorium | -60 à -24 / -30 | 1, taille 4 | rare |
| 4 | Powah uraninite faible / normale / dense | -64 à -24 / -30 / -40 | 1 sur 2 / 3 / 6 | plus c'est riche, plus c'est profond et rare |
| 4 | Oritech nickel | -64 à -8 | 2 | |
| 4 | Oritech platine | -60 à -24 | 1 sur 3 | |
| 4 | Oritech uranium (amas) | y bas 0 à 40 au dessus du fond | 1 sur 3 | |
| 4 | Malum quartz, quartz naturel, brillant, or cthonien, pierre d'âme | -64 à -8 (or -48 à -8) | 1 à 1 sur 4 | |
| 4 | Iron's Spells mithril | -63 à -38 | 2 | |
| 6 | Draconic Evolution draconium | -64 à -48 | 1 sur 24 | le plus rare |

NuclearCraft `wasteland_extra_veins_per_chunk` est à 0.

## Avant / après

Mesure sur un monde neuf, 750 chunks avant, 758 après, blocs de minerai de mod par chunk (surface = y >= 0, profondeur = y < 0).

| Mod | Surface avant | Surface après | Profondeur avant | Profondeur après |
|---|---|---|---|---|
| Mekanism | 92,40 | 1,38 | 137,00 | 65,22 |
| NuclearCraft | 84,48 | 0 | 90,61 | 17,08 |
| Mystical Agriculture | 47,05 | 0 | 70,05 | 28,04 |
| Create | 23,60 | 0 | 35,98 | 28,10 |
| Oritech | 16,32 | 0,04 | 62,18 | 34,69 |
| Immersive Engineering | 15,35 | 0 | 31,46 | 37,14 |
| Powah | 8,95 | 0 | 18,36 | 1,84 |
| Malum | 5,79 | 0 | 12,92 | 13,06 |
| Occultism | 4,79 | 0 | 46,24 | 22,17 |
| Iron's Spells | 0 | 0 | 2,36 | 0,78 |
| Draconic Evolution | 0 | 0 | 0,41 | 0,18 |

Le minerai vanilla est inchangé (écarts de graine seulement).

## Points ouverts

- Mekanism : environ 1,4 bloc d'uranium de pierre (`mekanism:uranium_ore`) par chunk apparaît entre y=2 et y=56, dans tous les biomes. Aucune surcharge de ce dépôt ni aucun autre mod ne le place. Cause non trouvée. Les autres minerais Mekanism sont bien sous terre.
- Immersive Engineering : la profondeur monte un peu (31 vers 37 par chunk), car la part de surface a été reportée dessous. À réduire si trop riche.
- Traces en deepslate d'Oritech uranium (y 32 à 64, quelques blocs) via l'amas d'environnement.

## Vérification

Serveur de test séparé : `GS_RUN=G:/dev-tmp/galactic/run-ores`, `python tools/packtool.py server`, puis `python tools/packtool.py boot --fresh --port 25601 --mem 3G --cmd "..."` (6 zones de 800 blocs, `forceload`). Comptage des blocs par tranche de 32 en lisant les fichiers region. Après : démarrage en 76 s, 0 erreur KubeJS, 0 erreur de génération. Le log contient 13 lignes ERROR qui existaient déjà avant (recettes Malum, loot ExtendedAE, slot Curios, RuntimeDistCleaner).
