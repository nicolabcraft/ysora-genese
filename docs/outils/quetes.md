# Générateur de quêtes

`tools/quests.py` transforme des fichiers YAML lisibles (`quests-src/`) en livre FTB Quests pour Minecraft 1.21.1, en français et en anglais. Seule dépendance : PyYAML.

```
python tools/quests.py build   # contrôle, vide puis réécrit pack/overrides/config/ftbquests/quests
python tools/quests.py check   # contrôles seulement, n'écrit rien
python tools/quests.py stats   # chapitres, quêtes, tâches et récompenses par type
python tools/test_quests.py    # tests unitaires
```

Options : `--src <dossier>` et `--out <dossier>` (par défaut `quests-src` et la sortie du pack).

**Ne jamais éditer la sortie à la main** : `build` supprime le dossier avant de l'écrire.

## Arborescence source

```
quests-src/
  book.yaml            titre du livre, icône par défaut, groupes de chapitres
  reward_tables.yaml   tables de butin (optionnel)
  chapters/<id>.yaml   un fichier par chapitre, nommé comme son id
```

## book.yaml

```yaml
title: {fr: "Journal de VESTA", en: "VESTA Log"}
icon: gscore:regolith            # icône par défaut des chapitres sans icône
groups:                          # l'ordre de la liste est l'ordre dans le livre
  - id: genese
    title: {fr: "&6Genèse", en: "&6Genesis"}
settings: {}                     # optionnel : surcharge de data.snbt (ex. default_quest_shape: "square")
```

## Chapitre

```yaml
id: prologue                     # a-z 0-9 _ ; doit égaler le nom du fichier
group: genese                    # id d'un groupe de book.yaml
icon: minecraft:crafting_table   # optionnel
order: 0                         # optionnel, tri dans le groupe
title:    {fr: "...", en: "..."} # obligatoire
subtitle: {fr: "...", en: "..."} # optionnel
quests: [...]
```

## Quête

| Champ | Obligatoire | Notes |
|---|---|---|
| `id` | oui | unique dans le chapitre, a-z 0-9 _ |
| `title` | oui | `{fr, en}`, une ligne |
| `subtitle` | non | `{fr, en}` |
| `description` | non | `{fr, en}`, chaque langue = liste de paragraphes (`""` = ligne vide, `"{@pagebreak}"` = saut de page). Codes `&a`, `&r`... autorisés |
| `icon` | non | `ns:item` ou `{id, components}` |
| `x`, `y` | non | les deux ou aucun. Sans position : placement automatique en couches (x = profondeur de dépendance, y = lignes centrées) |
| `shape`, `size` | non | forme FTB (`circle`, `square`, `hexagon`, `gear`...) et taille |
| `dependencies` | non | liste d'ids locaux ou `chapitre:quete` |
| `dependency_requirement` | non | `all` (défaut) ou `one` |
| `optional` | non | quête facultative |
| `hide_until_deps_visible` | non | cachée tant que les dépendances ne sont pas visibles |
| `tasks` | oui | au moins une |
| `rewards` | non | |

Toute clé inconnue est une erreur (protège des fautes de frappe).

## Tâches

Champs communs : `type`, `title` (`{fr, en}`), `icon`, `optional`.

| type | champs |
|---|---|
| `item` | `item`*, `count`, `components` (alias `nbt`), `consume` |
| `checkmark` | aucun |
| `advancement` | `advancement`*, `criterion` |
| `kill` | `entity`*, `count` |
| `dimension` | `dimension`* |
| `structure` | `structure`* |
| `biome` | `biome`* (tag possible : `#ns:tag`) |
| `observation` | `to_observe`*, `observation_type` (défaut `block`), `observe_type` (0), `timer` (0) |
| `stat` | `stat`*, `value`* |
| `fluid` | `fluid`*, `amount` (mB, 1000) |
| `forge_energy` | `value`*, `max_input` |
| `location` | `dimension`*, `position`* `[x, y, z]`, `size` `[x, y, z]`, `ignore_dimension` |
| `stage` | `stage`*, `team` (écrit une tâche `gamestage`) |
| `custom` | `max_progress`, `check_timer` (validée par KubeJS) |

Minecraft 1.21 n'a plus de NBT d'objet : `components` écrit les composants de données. `nbt` est un simple alias.

## Récompenses

Champs communs : `type`, `title`, `icon`, `auto` (`enabled`, `disabled`, `invisible`, `no_toast`), `team_reward`, `exclude_from_claim_all`.

| type | champs |
|---|---|
| `item` | `item`*, `count`, `components`, `random_bonus` |
| `xp` | `amount`* (points) |
| `xp_levels` | `amount`* (niveaux) |
| `command` | `command`*, `player_command`, `elevate_perms` (niveau de permission 4), `silent` |
| `loot`, `choice`, `random` | `reward_table`* (id d'une table de `reward_tables.yaml`) |
| `stage` | `stage`* |
| `advancement` | `advancement`*, `criterion` |
| `custom` | `tags` (liste de chaînes lues par KubeJS) |

## reward_tables.yaml

```yaml
epaves:
  title: {fr: "Épaves", en: "Wrecks"}
  loot_size: 1
  icon: minecraft:chest            # optionnel
  rewards:
    - {item: minecraft:iron_ingot, count: 4, weight: 10}
```

## Identifiants stables

Chaque id FTB (16 caractères hexadécimaux en majuscules) est le début du SHA-1 du chemin lisible, sur 63 bits :

| Objet | Chemin hashé |
|---|---|
| groupe | `@group:<groupe>` |
| chapitre | `@chapter:<chapitre>` |
| quête | `<chapitre>:<quete>` |
| tâche | `<chapitre>:<quete>:task:<n>` |
| récompense | `<chapitre>:<quete>:reward:<n>` |
| table | `@table:<table>` (récompenses : `@table:<table>:reward:<n>`) |

Régénérer ne change donc aucun id tant que les ids lisibles et l'ordre des tâches et récompenses d'une quête restent les mêmes. **Renommer une quête, un chapitre, ou réordonner ses tâches change les ids et perd la progression des joueurs sur cet élément.** Deux chemins qui donnent le même id sont une erreur.

## Contrôles bloquants

Chaque erreur indique le fichier et la quête. `build` n'écrit rien si une erreur existe.

- id de chapitre, quête ou groupe en double ou mal formé ; fichier non nommé comme son id
- dépendance inconnue, auto-dépendance, cycle (y compris entre chapitres)
- texte manquant en français ou en anglais (titre de chapitre et de quête obligatoires)
- type de tâche ou de récompense inconnu, champ obligatoire absent, clé inconnue
- identifiant de ressource invalide (`namespace:chemin` en minuscules), `reward_table` inconnue
- tiret cadratin ou demi-cadratin dans un texte
- collision d'identifiants

## Sortie

`data.snbt`, `chapter_groups.snbt`, `chapters/<id>.snbt`, `reward_tables/<ID>.snbt`, `lang/en_us.snbt`, `lang/fr_fr.snbt`. Les textes (titres, sous-titres, descriptions, titres de tâches et récompenses) ne sont que dans les fichiers de langue (`quest.<ID>.title`, `quest.<ID>.quest_subtitle`, `quest.<ID>.quest_desc`, `task.<ID>.title`...). `en_us` sert de langue de repli côté FTB.


## Quêtes répétables et tags

- `repeatable: true` sur une quête : elle se refait après avoir été rendue (contrats Hélion).
- Tâche `item` avec `item: "#c:ingots/steel"` : n'importe quel objet du tag compte. Le générateur écrit un filtre intelligent de FTB Filter System (`item_tag(...)`), mod présent dans le pack.
