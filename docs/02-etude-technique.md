# Phase 2 : étude technique

Mesures faites le 2026-12-01 sur les API Modrinth et CurseForge (via cfwidget). Script : `F:\dev-tmp\galactic\study\matrix.py` (hors dépôt), résultats recopiés ici.

## Version de Minecraft et chargeur

Disponibilité NeoForge des mods structurants, par version de Minecraft :

| Mod | 1.21.1 | 1.21.10 / 1.21.11 | 26.1.2 | 26.2 / 26.3 |
|---|---|---|---|---|
| Create | oui | non | non | non |
| Mekanism | oui | non | non | non |
| Applied Energistics 2 | oui | non | oui | oui |
| KubeJS | oui | non | oui | non |
| Industrial Foregoing | oui | non | non | non |
| Draconic Evolution | oui | non | non | non |
| Ars Nouveau | oui | non | non | non |
| Ad Astra | oui | non | non | non |
| Custom Machinery | oui | non | non | non |
| Iron's Spells | oui | non | non | non |
| Mystical Agriculture (CurseForge) | oui (oct. 2026) | | | |
| NuclearCraft Neoteric | oui (nov. 2026) | | | |
| PneumaticCraft | oui (oct. 2026) | | | |

**Choix : Minecraft 1.21.1, NeoForge 21.1.268.**

- C'est la seule version où tout l'écosystème technique et magique existe. Les versions 26.x n'ont ni Create, ni Mekanism, ni la magie.
- FTB StoneBlock 4 tourne encore sur 1.21.1 / NeoForge en novembre 2026 : l'écosystème y est mûr et maintenu.
- Forge n'est plus le chargeur de référence en 1.21 ; NeoForge est celui des grands packs.
- Java 21.

Non retenus faute de version 1.21.1 NeoForge : Thermal Series, Botania, Blood Magic. Leur rôle est couvert par Immersive Engineering et Mekanism (machines), Ars Nouveau, Occultism et Malum (magie).

## Socle de personnalisation

| Besoin | Outil | Pourquoi |
|---|---|---|
| Recettes, objets, fluides, étapes | KubeJS 2101 + LootJS + MoreJS | standard des grands packs, rechargeable sans redémarrer |
| Recettes dans le monde | Lychee | début de partie sans machine (lâcher, frapper, jeter dans un fluide) |
| Machines propres au pack (prototypes) | Custom Machinery + addons Create et Mekanism | machines rapides à itérer en JSON avant une version Java |
| Mécaniques identitaires | mod compagnon `gscore` (Java, NeoForge) | Cœur de Genèse, état de la planète, effets sur le monde : impossible proprement en script |
| Quêtes | FTB Quests, générées depuis YAML (`tools/quests.py`) | 500 quêtes maintenables, FR et EN, identifiants stables |
| Unification | Almost Unified | un seul lingot par métal |
| Guides | Patchouli (journal de VESTA), FTB Quests | |
| Modèles et textures | Blockbench (MCP disponible), suite ArtCraft (TextureCraft, MaterialCraft, PhotoCraft), MCreator (MCP disponible) pour prototyper | |

## Chaîne de build

Tout passe par `tools/packtool.py` (Python 3.11, sans dépendance) :

```
python tools/packtool.py resolve   # mods.toml -> mods.lock.json (fichiers CurseForge exacts)
python tools/packtool.py fetch     # télécharge les jars (cache build/cache)
python tools/packtool.py deps      # dépendances obligatoires présentes, côté client et serveur
python tools/packtool.py server    # serveur de test dans run/server
python tools/packtool.py boot --fresh   # démarre, attend "Done", arrête, analyse les logs
python tools/packtool.py export    # zip CurseForge + zip serveur
python tools/packtool.py list      # docs/liste-des-mods.md
```

- Versions : quand un mod figure dans StoneBlock 4 1.24.2, on prend le même fichier (`tools/baseline-sb4.json`) : c'est une combinaison testée par FTB. Sinon, dernière release NeoForge 1.21.1.
- Un mod absent de CurseForge peut venir de Modrinth seulement si sa licence permet de le redistribuer (`redistribute = true`), car l'export CurseForge le met dans `overrides/mods`. Cas actuel : Common Storage Lib (MIT), exigé par Ad Astra.
- `GS_RUN=<dossier>` permet de lancer plusieurs serveurs de test sans conflit.

## Règles de stabilité

1. Aucun mod sans rôle dans la progression ou la stabilité (colonne « Rôle » de la liste).
2. Après chaque lot de mods : `deps` vert, puis `boot --fresh` sans plantage ni erreur KubeJS.
3. Mods client seulement marqués `side = "client"` : ils ne vont pas dans le zip serveur.
4. Monde de test neuf à chaque boot pour attraper les erreurs de génération.

## Performances visées

- 8 Go de mémoire recommandés côté client (comme StoneBlock 4), 6 Go pour le serveur de test.
- ModernFix, FerriteCore, AllTheLeaks partout ; Sodium, ImmediatelyFast, Entity Culling côté client.
- Spark pour profiler. Mesurer le temps de démarrage du serveur à chaque lot (champ `startup_seconds` de `build/boot-report.json`).
