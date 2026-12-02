<p align="center">
  <img src="docs/identite/apercu-fond-sombre.png" alt="Ysora : Genèse" width="480">
</p>

# Ysora : Genèse

*Ysora : Genèse* est un grand modpack moderne, inspiré de *Galactic Science* (1.7.10), pour **Minecraft 1.21.1, NeoForge 21.1.268**.

Le joueur se réveille dans l'épave du vaisseau-colonie *Méridienne*, sur Ysora, une planète morte. Il doit la terraformer palier par palier avec le **Cœur de Genèse** : chaque palier change vraiment les règles du monde (pluie, eau, vie, tempêtes solaires, Portes des Architectes).

## Contenu du dépôt

| Dossier | Rôle |
|---|---|
| `docs/` | conception : concepts, étude technique, architecture de la progression, plans de quêtes, monde, outils |
| `pack/pack.toml` | nom, version, versions de Minecraft et NeoForge |
| `pack/mods.toml` | liste source des mods, avec le rôle de chacun |
| `pack/mods.lock.json` | fichiers exacts (CurseForge, Modrinth) générés par `packtool resolve` |
| `pack/overrides/` | tout ce qui part dans l'instance : `config/`, `kubejs/` (objets, recettes, butin, datapack du monde) |
| `pack/server-overrides/` | réglages propres au serveur dédié |
| `quests-src/` | livre de quêtes en YAML (FR et EN), compilé vers FTB Quests |
| `companion-mod/` | mod Java `gscore` : planète, Cœur de Genèse, pylônes, épave, Portes |
| `docs/identite/` | logo et emblème (PNG et SVG), aperçus pour la page CurseForge |
| `tools/` | outils : build du pack, quêtes, textures, génération du monde, logo (`tools/identite/`) |

## Construire et tester

Prérequis : Python 3.11, Java 21. Les sorties lourdes peuvent aller sur un autre disque via `local.toml` (non versionné) :

```toml
build_dir = "G:/dev-tmp/galactic/build"
run_dir = "G:/dev-tmp/galactic/run"
```

```
python tools/packtool.py resolve       # mods.toml -> mods.lock.json
python tools/packtool.py fetch         # télécharge les jars
python tools/packtool.py deps          # dépendances obligatoires présentes
python tools/quests.py build           # quests-src -> FTB Quests
python tools/textures/gen_galactic.py  # textures des objets KubeJS
cd companion-mod && gradlew build      # mod gscore (voir companion-mod/README.md)
python tools/packtool.py server        # serveur de test
python tools/packtool.py boot --fresh  # démarre, arrête, analyse les journaux
python tools/packtool.py export        # zip CurseForge + zip serveur
```

`boot` échoue si le serveur ne démarre pas, plante ou si KubeJS signale une erreur. Rapport détaillé dans `<build_dir>/boot-report.json`.

## État

Voir `docs/etat.md`.

## Crédits et licence

Inspiré du modpack *Galactic Science* (Minecraft 1.7.10) de SirWill et Caithleen. Ce projet est une refonte de fan, indépendante et non officielle.

- Code (mod compagnon, scripts KubeJS, outils) : licence MIT, voir `LICENSE`.
- Textures, modèles, quêtes, textes et documentation : tous droits réservés, voir `LICENSE-ASSETS.md`. Exception : 24 textures d'objets dérivées de textures de mods du pack (3 d'Applied Energistics 2 en CC BY-NC-SA 3.0, les autres MIT ou CC0, ou anciens dessins du projet), créditées dans `docs/credits-textures.md`.
- Les mods tiers ne sont pas inclus dans ce dépôt et restent sous la licence de leurs auteurs.
