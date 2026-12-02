# Générateur de quêtes

`tools/quests.py` transforme des fichiers YAML lisibles (`quests-src/`) en livre FTB Quests pour Minecraft 1.21.1, en français et en anglais. Seule dépendance : PyYAML.

```
python tools/quests.py build   # contrôle, vide puis réécrit pack/overrides/config/ftbquests/quests
python tools/quests.py check   # contrôles seulement, n'écrit rien
python tools/quests.py stats   # chapitres, quêtes, tâches et récompenses par type
python tools/quests.py style   # tableau de style par chapitre (voir « Contrôle de style »)
python tools/test_quests.py    # tests unitaires et contrôle de style du vrai livre
```

Options : `--src <dossier>` et `--out <dossier>` (par défaut `quests-src` et la sortie du pack).

**Ne jamais éditer la sortie à la main** : `build` supprime le dossier avant de l'écrire.

## Arborescence source

```
quests-src/
  book.yaml            titre du livre, icône par défaut, groupes de chapitres
  reward_tables/       tables de récompenses, un ou plusieurs fichiers .yaml (sous-dossiers permis)
  reward_tables.yaml   ancien emplacement, toujours lu (optionnel)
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
default_quest_shape: hexagon     # optionnel, forme des quêtes sans `shape` (défaut du livre : circle)
default_min_width: 250           # optionnel, largeur minimale du panneau d'une quête (250)
progression_mode: linear         # optionnel : default, flexible ou linear
hide_quest_details_until_startable: true   # optionnel, détails cachés tant que la quête n'est pas démarrable
images: [...]                    # optionnel, décors du chapitre (voir plus bas)
quests: [...]
```

### Images de chapitre

Décors posés sur la carte des quêtes (titre d'ère, schéma, portrait). Les coordonnées sont celles des quêtes.

```yaml
images:
  - image: "ftbquests:textures/shapes/hexagon/shape.png"   # ressource (ns:chemin), obligatoire
    x: -4            # obligatoire, centre ou coin comme dans FTB Quests
    y: 3.25          # obligatoire
    width: 3.5       # obligatoire, > 0
    height: 3.5      # obligatoire, > 0
    rotation: 45     # optionnel, degrés (0)
    order: -1        # optionnel, ordre d'empilement (négatif : derrière les quêtes)
    alpha: 60        # optionnel, 0 à 255
    color: 0         # optionnel, entier 0 à 16777215
    dependency: intro            # optionnel, id de quête (`chapitre:quete` ou local) : l'image suit sa visibilité
    url: "https://exemple.org"   # optionnel, clic sur l'image (écrit click_action open_uri)
```

Les textures du jeu (par exemple `ftbquests:textures/...`) sont acceptées. Pour les images du livre, les placer dans `pack/overrides/kubejs/assets/<ns>/textures/`. Id FTB de l'image : `@chapter:<chapitre>:image:<n>`.

## Quête

| Champ | Obligatoire | Notes |
|---|---|---|
| `id` | oui | unique dans le chapitre, a-z 0-9 _ |
| `title` | oui | `{fr, en}`, une ligne |
| `subtitle` | non | `{fr, en}` |
| `description` | non | `{fr, en}`, chaque langue = liste de lignes (`""` = ligne vide, `"{@pagebreak}"` = saut de page). Codes `&a`, `&r`... autorisés. Une ligne peut aussi être une image ou des segments cliquables (voir « Textes riches ») |
| `icon` | non | `ns:item` ou `{id, components}` |
| `x`, `y` | non | les deux ou aucun. Sans position : placement automatique en couches (x = profondeur de dépendance, y = lignes centrées) |
| `shape` | non | `circle`, `square`, `rsquare`, `diamond`, `hexagon`, `octagon`, `pentagon`, `heart`, `gear` ou `none` (sans cadre, seule l'icône reste : points d'ancrage) |
| `size` | non | nombre décimal > 0 (`0.75`, `1.5`, `2`) |
| `min_width` | non | largeur minimale du panneau, entier > 0 |
| `icon_scale` | non | échelle de l'icône, nombre > 0 |
| `dependencies` | non | liste d'ids locaux ou `chapitre:quete` |
| `dependency_requirement` | non | `all` (défaut) ou `one` |
| `optional` | non | quête facultative |
| `hide_until_deps_visible` | non | cachée tant que les dépendances ne sont pas visibles |
| `hide_until_deps_complete` | non | cachée tant que les dépendances ne sont pas terminées |
| `invisible` | non | quête invisible (ancre) ; `invisible_until_tasks: N` (entier >= 0) règle le nombre de tâches qui la révèlent |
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
| `filter` | `tag`, `items`, `mod`, `filter`, `count`, `consume` (voir « Filtres d'objets ») |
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
| `loot`, `choice`, `random`, `all_table` | `reward_table`* (id d'une table de `reward_tables/`). `loot` tire au sort, `random` donne une entrée au hasard, `choice` laisse choisir, `all_table` donne tout. `exclude_from_claim_all` vaut `true` par défaut pour ces quatre types (comme StoneBlock 4), `false` pour le retirer |
| `toast` | `description` (une ligne : texte brut ou clé de traduction), `title` (`{fr, en}`, titre de la bulle). Une bulle d'information, sans objet |
| forme courte `credits: N` | `- {credits: 5}` équivaut à `item: gscore:helion_credit, count: 5` ; accepte `auto`, `title`, `icon`... mais pas `type`, `item`, `count` |
| `stage` | `stage`* |
| `advancement` | `advancement`*, `criterion` |
| `custom` | `tags` (liste de chaînes lues par KubeJS) |

## Tables de récompenses

Fichiers `quests-src/reward_tables/**/*.yaml` : chaque clé de premier niveau est l'id d'une table (a-z 0-9 _, unique dans tout le livre). Un même fichier peut en contenir plusieurs.

```yaml
epaves:
  title: {fr: "Épaves", en: "Wrecks"}   # obligatoire, écrit dans les deux langues
  loot_size: 1                          # nombre de tirages (défaut 1)
  icon: minecraft:chest                 # optionnel
  use_title: true                       # optionnel : afficher le titre au lieu de l'objet
  hide_tooltip: false                   # optionnel
  rewards:
    - {item: minecraft:iron_ingot, count: 4, weight: 10}
    - {item: minecraft:bread, count: 2, random_bonus: 4, weight: 5}   # 2 à 6 pains
    - {credits: 3, weight: 20}                                         # 3 Crédits Hélion
    - {command: "/say bravo", silent: true, elevate_perms: true, weight: 1}
```

Chaque entrée a exactement un parmi `item`, `credits`, `command`. `weight` (> 0, défaut 1) est le poids du tirage. `components` écrit des composants de données comme pour une récompense.

Une quête appelle la table avec `{type: loot, reward_table: epaves}` (ou `choice`, `random`, `all_table`).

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
- identifiant de ressource invalide (`namespace:chemin` en minuscules), `reward_table` inconnue, forme ou mode de progression inconnu
- lien de quête inconnu dans un texte ou une image, `{@pagebreak}` en nombre différent entre les langues, couleur ou lien invalide dans un segment
- filtre sans `title` (hors tag unique), entrée de table sans `item`, `credits` ou `command`
- tiret cadratin ou demi-cadratin dans un texte
- collision d'identifiants

## Sortie

`data.snbt`, `chapter_groups.snbt`, `chapters/<id>.snbt`, `reward_tables/<ID>.snbt`, `lang/en_us.snbt`, `lang/fr_fr.snbt`. Les textes (titres, sous-titres, descriptions, titres de tâches et récompenses) ne sont que dans les fichiers de langue (`quest.<ID>.title`, `quest.<ID>.quest_subtitle`, `quest.<ID>.quest_desc`, `task.<ID>.title`...). `en_us` sert de langue de repli côté FTB.


## Filtres d'objets

Pour « n'importe quel bois », « n'importe quel minerai », deux écritures, toutes deux écrites comme dans StoneBlock 4 (objet `ftbfiltersystem:smart_filter` portant le composant `ftbfiltersystem:filter`) :

```yaml
tasks:
  - {type: item, item: "#c:ores", count: 4}        # raccourci : un seul tag
  - {type: filter, tag: "minecraft:logs", count: 4}  # idem, plus souple
  - type: filter                                    # plusieurs tags, objets ou un mod : `or(...)`
    tag: [c:ores, c:gems]
    items: [minecraft:stone]
    mod: ae2
    title: {fr: "Un minerai ou une gemme", en: "An ore or a gem"}
  - {type: filter, filter: "and(mod(ae2)not(item(ae2:drive)))", title: {fr: "...", en: "..."}}   # expression brute
```

Un filtre d'un seul tag reçoit le titre automatique « N'importe quel #tag » / « Any #tag » (écrit dans les fichiers de langue) ; tout autre filtre exige `title`. `filter` (expression brute) ne se combine pas avec `tag`, `items`, `mod`. Mod requis : FTB Filter System (déjà dans le pack).

## Textes riches

Dans une `description`, une ligne peut être :

- une chaîne : `"{@pagebreak}"` coupe la page (même nombre de coupures en français et en anglais, sinon erreur) ; `"{image:ns:chemin.png width:100 height:100 align:center}"` marche aussi tel quel ;
- une image : `{image: "ns:chemin.png", width: 80, height: 40, align: center}` (largeur et hauteur 100 par défaut, `align` : `left`, `center`, `right`) ;
- des segments de texte, liste de chaînes et de mappings, écrits en JSON comme StoneBlock 4 (`["", {"text": ...}]`) :

```yaml
- ["Voir ", {text: "le guide", color: aqua, underlined: true, url: "https://exemple.org", hover: "Ouvrir"}, " puis ",
   {text: "la suite", quest: "chapitre:quete"}, " ou ", {text: "tester", command: "/spawn", bold: true}]
```

Clés d'un segment : `text`*, `color` (nom Minecraft, `rainbow` ou `#RRGGBB`), `bold`, `italic`, `underlined`, `hover` (info-bulle), et au plus un parmi `url` (`http://` ou `https://`, ouvre le lien), `quest` (id de quête, `chapitre:quete` ou local : ouvre cette quête), `command` (commence par `/`, exécute la commande). Une quête inconnue est une erreur.

## Contrôle de style

`python tools/quests.py style` (et `python tools/test_quests.py`, qui l'affiche) mesure par chapitre : part de quêtes sans dépendance, part optionnelle, part de quêtes dont les récompenses sont seulement de l'XP, quêtes sans description, quêtes sans récompense. Cibles de l'étude de référence : sans dépendance au moins 10 %, optionnelles au moins 20 %, XP seule au plus 50 %. Une valeur hors cible porte une `*` : **avertissement seulement**. Une quête sans description ou sans récompense **fait échouer** le test (et la commande `style`).

## Quêtes répétables et tags

- `repeatable: true` sur une quête : elle se refait après avoir été rendue (contrats Hélion).
- Tâche `item` avec `item: "#c:ingots/steel"` : n'importe quel objet du tag compte. Le générateur écrit un filtre intelligent de FTB Filter System (`ftbfiltersystem:item_tag(...)`), mod présent dans le pack. Voir « Filtres d'objets » pour plusieurs tags, des objets ou un mod.

## Exemples vivants

Les trois quêtes `conseil_filtres`, `conseil_minerais` et `conseil_ancre` du chapitre `stockage` (avec `quests-src/reward_tables/conseils.yaml` et les réglages et images du début du chapitre) servent de preuve de chaque ajout : filtres, textes riches, pagebreak, images, forme `none`, quête invisible, quête cachée jusqu'à ses dépendances, récompenses `loot`, `choice`, `random`, `all_table`, `toast` et `credits`. À retirer quand le livre sera réécrit.
